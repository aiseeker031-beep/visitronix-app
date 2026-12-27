package com.example.engine

import okhttp3.Credentials
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.nio.charset.StandardCharsets
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

data class UpstreamProxyConfig(
    val host: String,
    val port: Int,
    val protocol: String = "HTTP", // HTTP, HTTPS, SOCKS5
    val username: String = "",
    val password: String = ""
) {
    fun displayLabel(): String {
        val proto = protocol.uppercase().ifBlank { "HTTP" }
        return "$proto://$host:$port"
    }
}

/**
 * Real local loopback HTTP/HTTPS CONNECT proxy server (127.0.0.1:<ephemeralPort>).
 * Bridges Chromium WebView traffic cleanly to any upstream HTTP/HTTPS or SOCKS5 proxy
 * (with or without username/password authentication) and fails closed (502) instead of
 * ever leaking the device's direct IP when the upstream proxy fails.
 */
class LocalProxyBridge {
    private val upstreamRef = AtomicReference<UpstreamProxyConfig?>(null)
    private val running = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null
    private val workerPool: ExecutorService = Executors.newCachedThreadPool()

    @Volatile
    var listeningPort: Int = -1
        private set

    fun setUpstream(config: UpstreamProxyConfig?) {
        upstreamRef.set(config)
    }

    fun getUpstream(): UpstreamProxyConfig? = upstreamRef.get()

    @Synchronized
    fun ensureStarted(): Int {
        if (running.get() && listeningPort > 0 && serverSocket?.isClosed == false) {
            return listeningPort
        }
        val socket = ServerSocket(0, 64, InetAddress.getByName("127.0.0.1"))
        serverSocket = socket
        listeningPort = socket.localPort
        running.set(true)

        acceptThread = Thread({
            while (running.get() && !socket.isClosed) {
                try {
                    val client = socket.accept()
                    workerPool.execute { handleClient(client) }
                } catch (_: IOException) {
                    if (!running.get()) break
                }
            }
        }, "BidnexProxyBridge-Accept").apply {
            isDaemon = true
            start()
        }
        return listeningPort
    }

    @Synchronized
    fun stop() {
        running.set(false)
        listeningPort = -1
        runCatching { serverSocket?.close() }
        serverSocket = null
        acceptThread = null
    }

    private fun handleClient(client: Socket) {
        client.use { clientSock ->
            clientSock.soTimeout = 30_000
            val clientIn = BufferedInputStream(clientSock.getInputStream())
            val clientOut = clientSock.getOutputStream()

            val headerBytes = readHttpHeaders(clientIn) ?: return
            val headerText = String(headerBytes, StandardCharsets.ISO_8859_1)
            val lines = headerText.split("\r\n")
            if (lines.isEmpty()) return
            val requestLine = lines[0]
            val parts = requestLine.split(" ")
            if (parts.size < 3) {
                sendError(clientOut, 400, "Bad Request")
                return
            }

            val method = parts[0].uppercase()
            val target = parts[1]
            val httpVersion = parts[2]
            val upstream = upstreamRef.get()

            if (upstream == null || upstream.host.isBlank() || upstream.port !in 1..65535) {
                sendError(clientOut, 502, "No Upstream Proxy Configured")
                return
            }

            try {
                if (method == "CONNECT") {
                    handleConnectTunnel(clientSock, clientIn, clientOut, target, upstream)
                } else {
                    handlePlainHttp(clientSock, clientIn, clientOut, method, target, httpVersion, lines, upstream)
                }
            } catch (e: Exception) {
                runCatching {
                    sendError(clientOut, 502, "Proxy Relay Error: ${e.message?.take(60) ?: "unreachable"}")
                }
            }
        }
    }

    private fun handleConnectTunnel(
        clientSock: Socket,
        clientIn: InputStream,
        clientOut: OutputStream,
        authority: String,
        upstream: UpstreamProxyConfig
    ) {
        val (targetHost, targetPort) = parseHostPort(authority, 443)
        if (targetHost.isBlank()) {
            sendError(clientOut, 400, "Invalid CONNECT target")
            return
        }

        val upstreamSocket = Socket()
        upstreamSocket.use { remote ->
            remote.connect(InetSocketAddress(upstream.host, upstream.port), 12_000)
            remote.soTimeout = 45_000

            if (upstream.protocol.equals("SOCKS5", ignoreCase = true) ||
                upstream.protocol.equals("SOCKS", ignoreCase = true)
            ) {
                performSocks5Handshake(remote, targetHost, targetPort, upstream.username, upstream.password)
                clientOut.write("HTTP/1.1 200 Connection Established\r\n\r\n".toByteArray(StandardCharsets.ISO_8859_1))
                clientOut.flush()
                relayBidirectional(clientSock, clientIn, clientOut, remote, remote.getInputStream(), remote.getOutputStream())
            } else {
                val remoteOut = remote.getOutputStream()
                val remoteIn = BufferedInputStream(remote.getInputStream())

                val reqBuilder = StringBuilder()
                reqBuilder.append("CONNECT ").append(targetHost).append(":").append(targetPort).append(" HTTP/1.1\r\n")
                reqBuilder.append("Host: ").append(targetHost).append(":").append(targetPort).append("\r\n")
                reqBuilder.append("Proxy-Connection: Keep-Alive\r\n")
                if (upstream.username.isNotBlank()) {
                    reqBuilder.append("Proxy-Authorization: ")
                        .append(Credentials.basic(upstream.username, upstream.password, StandardCharsets.UTF_8))
                        .append("\r\n")
                }
                reqBuilder.append("\r\n")
                remoteOut.write(reqBuilder.toString().toByteArray(StandardCharsets.ISO_8859_1))
                remoteOut.flush()

                val respHeaders = readHttpHeaders(remoteIn)
                    ?: throw IOException("Upstream proxy closed connection during CONNECT")
                val respFirstLine = String(respHeaders, StandardCharsets.ISO_8859_1).substringBefore("\r\n")
                val statusCode = respFirstLine.split(" ").getOrNull(1)?.toIntOrNull() ?: 502

                if (statusCode in 200..299) {
                    clientOut.write("HTTP/1.1 200 Connection Established\r\n\r\n".toByteArray(StandardCharsets.ISO_8859_1))
                    clientOut.flush()
                    relayBidirectional(clientSock, clientIn, clientOut, remote, remoteIn, remoteOut)
                } else {
                    clientOut.write(respHeaders)
                    clientOut.flush()
                }
            }
        }
    }

    private fun handlePlainHttp(
        clientSock: Socket,
        clientIn: InputStream,
        clientOut: OutputStream,
        method: String,
        target: String,
        httpVersion: String,
        lines: List<String>,
        upstream: UpstreamProxyConfig
    ) {
        val remoteSocket = Socket()
        remoteSocket.use { remote ->
            remote.connect(InetSocketAddress(upstream.host, upstream.port), 12_000)
            remote.soTimeout = 45_000

            val isSocks5 = upstream.protocol.equals("SOCKS5", ignoreCase = true) ||
                upstream.protocol.equals("SOCKS", ignoreCase = true)

            if (isSocks5) {
                val uri = URI(target)
                val host = uri.host ?: extractHostHeader(lines)
                val port = if (uri.port > 0) uri.port else 80
                val pathAndQuery = buildString {
                    append(uri.rawPath?.ifEmpty { "/" } ?: "/")
                    if (!uri.rawQuery.isNullOrEmpty()) append("?").append(uri.rawQuery)
                }
                performSocks5Handshake(remote, host, port, upstream.username, upstream.password)

                val reqBuilder = StringBuilder()
                reqBuilder.append(method).append(" ").append(pathAndQuery).append(" ").append(httpVersion).append("\r\n")
                for (i in 1 until lines.size) {
                    val line = lines[i]
                    if (line.isBlank()) continue
                    if (line.startsWith("Proxy-", ignoreCase = true) || line.startsWith("Connection:", ignoreCase = true)) {
                        continue
                    }
                    reqBuilder.append(line).append("\r\n")
                }
                reqBuilder.append("Connection: close\r\n\r\n")
                val remoteOut = remote.getOutputStream()
                remoteOut.write(reqBuilder.toString().toByteArray(StandardCharsets.ISO_8859_1))
                remoteOut.flush()
                relayBidirectional(clientSock, clientIn, clientOut, remote, remote.getInputStream(), remoteOut)
            } else {
                val reqBuilder = StringBuilder()
                reqBuilder.append(method).append(" ").append(target).append(" ").append(httpVersion).append("\r\n")
                for (i in 1 until lines.size) {
                    val line = lines[i]
                    if (line.isBlank()) continue
                    if (line.startsWith("Proxy-Authorization:", ignoreCase = true) ||
                        line.startsWith("Proxy-Connection:", ignoreCase = true) ||
                        line.startsWith("Connection:", ignoreCase = true)
                    ) {
                        continue
                    }
                    reqBuilder.append(line).append("\r\n")
                }
                if (upstream.username.isNotBlank()) {
                    reqBuilder.append("Proxy-Authorization: ")
                        .append(Credentials.basic(upstream.username, upstream.password, StandardCharsets.UTF_8))
                        .append("\r\n")
                }
                reqBuilder.append("Proxy-Connection: close\r\n")
                reqBuilder.append("Connection: close\r\n\r\n")

                val remoteOut = remote.getOutputStream()
                remoteOut.write(reqBuilder.toString().toByteArray(StandardCharsets.ISO_8859_1))
                remoteOut.flush()
                relayBidirectional(clientSock, clientIn, clientOut, remote, remote.getInputStream(), remoteOut)
            }
        }
    }

    /**
     * Full RFC 1928 + RFC 1929 SOCKS5 client handshake with remote DNS resolution (ATYP=0x03).
     */
    private fun performSocks5Handshake(
        remote: Socket,
        targetHost: String,
        targetPort: Int,
        username: String,
        password: String
    ) {
        val out = remote.getOutputStream()
        val inp = remote.getInputStream()

        // 1. Greeting
        if (username.isNotBlank()) {
            out.write(byteArrayOf(0x05, 0x02, 0x00, 0x02))
        } else {
            out.write(byteArrayOf(0x05, 0x01, 0x00))
        }
        out.flush()

        val ver = inp.read()
        val method = inp.read()
        if (ver != 0x05) throw IOException("Invalid SOCKS5 version reply: $ver")

        // 2. Optional RFC 1929 Username/Password authentication
        when (method) {
            0x00 -> Unit // No auth required
            0x02 -> {
                val uBytes = username.toByteArray(StandardCharsets.UTF_8)
                val pBytes = password.toByteArray(StandardCharsets.UTF_8)
                val authBuf = ByteArray(3 + uBytes.size + pBytes.size)
                authBuf[0] = 0x01
                authBuf[1] = uBytes.size.toByte()
                System.arraycopy(uBytes, 0, authBuf, 2, uBytes.size)
                authBuf[2 + uBytes.size] = pBytes.size.toByte()
                System.arraycopy(pBytes, 0, authBuf, 3 + uBytes.size, pBytes.size)
                out.write(authBuf)
                out.flush()
                val authVer = inp.read()
                val authStatus = inp.read()
                if (authVer != 0x01 || authStatus != 0x00) {
                    throw IOException("SOCKS5 authentication failed (status=$authStatus)")
                }
            }
            else -> throw IOException("SOCKS5 auth method unsupported: $method")
        }

        // 3. CONNECT request using ATYP=0x03 (domain name) to avoid local DNS leaks
        val hostBytes = targetHost.toByteArray(StandardCharsets.UTF_8)
        if (hostBytes.size > 255) throw IOException("Target hostname too long for SOCKS5")
        val req = ByteArray(7 + hostBytes.size)
        req[0] = 0x05 // VER
        req[1] = 0x01 // CMD = CONNECT
        req[2] = 0x00 // RSV
        req[3] = 0x03 // ATYP = DOMAINNAME
        req[4] = hostBytes.size.toByte()
        System.arraycopy(hostBytes, 0, req, 5, hostBytes.size)
        req[5 + hostBytes.size] = ((targetPort shr 8) and 0xFF).toByte()
        req[6 + hostBytes.size] = (targetPort and 0xFF).toByte()
        out.write(req)
        out.flush()

        // 4. Read CONNECT reply
        val replyHead = readExact(inp, 4)
        if (replyHead[0].toInt() != 0x05 || replyHead[1].toInt() != 0x00) {
            throw IOException("SOCKS5 CONNECT rejected (rep=${replyHead[1].toInt() and 0xFF})")
        }
        when (replyHead[3].toInt() and 0xFF) {
            0x01 -> readExact(inp, 4 + 2) // IPv4 + port
            0x03 -> {
                val domainLen = inp.read()
                if (domainLen < 0) throw EOFException("Unexpected EOF reading SOCKS5 domain length")
                readExact(inp, domainLen + 2)
            }
            0x04 -> readExact(inp, 16 + 2) // IPv6 + port
            else -> throw IOException("Unknown SOCKS5 reply ATYP")
        }
    }

    private fun relayBidirectional(
        clientSock: Socket,
        clientIn: InputStream,
        clientOut: OutputStream,
        remoteSock: Socket,
        remoteIn: InputStream,
        remoteOut: OutputStream
    ) {
        val c2r = workerPool.submit {
            pump(clientIn, remoteOut)
            runCatching { remoteSock.shutdownOutput() }
        }
        val r2c = workerPool.submit {
            pump(remoteIn, clientOut)
            runCatching { clientSock.shutdownOutput() }
        }
        runCatching { c2r.get() }
        runCatching { r2c.get() }
    }

    private fun pump(src: InputStream, dst: OutputStream) {
        val buf = ByteArray(16 * 1024)
        try {
            while (true) {
                val read = src.read(buf)
                if (read <= 0) break
                dst.write(buf, 0, read)
                dst.flush()
            }
        } catch (_: IOException) {
            // Normal socket close / EOF
        }
    }

    private fun readHttpHeaders(inp: InputStream): ByteArray? {
        val baos = ByteArrayOutputStream()
        var state = 0
        while (baos.size() < 64 * 1024) {
            val b = inp.read()
            if (b == -1) return if (baos.size() == 0) null else baos.toByteArray()
            baos.write(b)
            state = when {
                state == 0 && b == '\r'.code -> 1
                state == 1 && b == '\n'.code -> 2
                state == 2 && b == '\r'.code -> 3
                state == 3 && b == '\n'.code -> return baos.toByteArray()
                b == '\r'.code -> 1
                else -> 0
            }
        }
        return baos.toByteArray()
    }

    private fun readExact(inp: InputStream, length: Int): ByteArray {
        val buf = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val r = inp.read(buf, offset, length - offset)
            if (r == -1) throw EOFException("Unexpected EOF reading $length bytes")
            offset += r
        }
        return buf
    }

    private fun parseHostPort(authority: String, defaultPort: Int): Pair<String, Int> {
        val cleaned = authority.trim()
        val lastColon = cleaned.lastIndexOf(':')
        return if (lastColon > 0 && lastColon < cleaned.length - 1) {
            val host = cleaned.substring(0, lastColon).trim('[', ']')
            val port = cleaned.substring(lastColon + 1).toIntOrNull() ?: defaultPort
            host to port
        } else {
            cleaned.trim('[', ']') to defaultPort
        }
    }

    private fun extractHostHeader(lines: List<String>): String {
        val hostLine = lines.firstOrNull { it.startsWith("Host:", ignoreCase = true) } ?: return ""
        return hostLine.substringAfter(":").trim().substringBefore(":")
    }

    private fun sendError(out: OutputStream, code: Int, message: String) {
        val body = "<html><body><h3>Bidnex Proxy $code</h3><p>$message</p></body></html>"
        val resp = "HTTP/1.1 $code $message\r\n" +
            "Content-Type: text/html; charset=utf-8\r\n" +
            "Content-Length: ${body.toByteArray().size}\r\n" +
            "Connection: close\r\n\r\n$body"
        out.write(resp.toByteArray(StandardCharsets.UTF_8))
        out.flush()
    }
}
