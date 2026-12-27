package com.example

import com.example.data.ProfileCatalog
import com.example.engine.LocalProxyBridge
import com.example.engine.UpstreamProxyConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class ProxyEngineUnitTest {

    @Test
    fun parseProxyString_supportsAllSchemesAndAuthFormats() {
        val p1 = ProfileCatalog.parseProxyString("proxy.smartproxy.net:3120:alice:secret")
        assertNotNull(p1)
        assertEquals("HTTP", p1!!.protocol)
        assertEquals("proxy.smartproxy.net", p1.host)
        assertEquals(3120, p1.port)
        assertEquals("alice", p1.user)
        assertEquals("secret", p1.pass)

        val p2 = ProfileCatalog.parseProxyString("socks5://bob:pw123@10.0.0.5:1080")
        assertNotNull(p2)
        assertEquals("SOCKS5", p2!!.protocol)
        assertEquals("10.0.0.5", p2.host)
        assertEquals(1080, p2.port)
        assertEquals("bob", p2.user)
        assertEquals("pw123", p2.pass)

        val p3 = ProfileCatalog.parseProxyString("198.51.100.2:8080", defaultProtocol = "SOCKS5")
        assertNotNull(p3)
        assertEquals("SOCKS5", p3!!.protocol)
        assertEquals("198.51.100.2", p3.host)
        assertEquals(8080, p3.port)
    }

    @Test
    fun localProxyBridge_failsClosedWith502WhenNoUpstream() {
        val bridge = LocalProxyBridge()
        try {
            val port = bridge.ensureStarted()
            Socket("127.0.0.1", port).use { s ->
                s.soTimeout = 3000
                s.getOutputStream().write(
                    "CONNECT whatismyip.com:443 HTTP/1.1\r\nHost: whatismyip.com:443\r\n\r\n"
                        .toByteArray(StandardCharsets.ISO_8859_1)
                )
                s.getOutputStream().flush()
                val statusLine = BufferedReader(InputStreamReader(s.getInputStream())).readLine()
                assertTrue("Expected 502 fail-closed response, got: $statusLine", statusLine.contains("502"))
            }
        } finally {
            bridge.stop()
        }
    }

    @Test
    fun localProxyBridge_forwardsConnectWithBasicAuthToUpstream() {
        val capturedRequest = AtomicReference<String>("")
        val upstreamServer = ServerSocket(0, 8, InetAddress.getByName("127.0.0.1"))
        val latch = CountDownLatch(1)

        val serverThread = Thread {
            upstreamServer.use { srv ->
                srv.accept().use { remote ->
                    val reader = BufferedReader(InputStreamReader(remote.getInputStream(), StandardCharsets.ISO_8859_1))
                    val sb = StringBuilder()
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        sb.append(line).append("\n")
                    }
                    capturedRequest.set(sb.toString())
                    remote.getOutputStream().write("HTTP/1.1 200 Connection Established\r\n\r\n".toByteArray())
                    remote.getOutputStream().write("TUNNEL_OK".toByteArray())
                    remote.getOutputStream().flush()
                    latch.countDown()
                }
            }
        }.apply { start() }

        val bridge = LocalProxyBridge()
        try {
            bridge.setUpstream(
                UpstreamProxyConfig(
                    host = "127.0.0.1",
                    port = upstreamServer.localPort,
                    protocol = "HTTP",
                    username = "user1",
                    password = "pass1"
                )
            )
            val bridgePort = bridge.ensureStarted()
            Socket("127.0.0.1", bridgePort).use { client ->
                client.soTimeout = 4000
                client.getOutputStream().write(
                    "CONNECT whatismyip.com:443 HTTP/1.1\r\nHost: whatismyip.com:443\r\n\r\n"
                        .toByteArray(StandardCharsets.ISO_8859_1)
                )
                client.getOutputStream().flush()

                val inp = client.getInputStream()
                val buf = ByteArray(1024)
                val read = inp.read(buf)
                val response = String(buf, 0, read.coerceAtLeast(0), StandardCharsets.ISO_8859_1)
                assertTrue("Expected 200 Connection Established, got: $response", response.contains("200"))
            }
            assertTrue(latch.await(3, TimeUnit.SECONDS))
            val req = capturedRequest.get()
            assertTrue("Expected CONNECT forwarded to upstream, got:\n$req", req.contains("CONNECT whatismyip.com:443"))
            assertTrue("Expected Proxy-Authorization header, got:\n$req", req.contains("Proxy-Authorization: Basic"))
        } finally {
            bridge.stop()
            runCatching { upstreamServer.close() }
            serverThread.join(1000)
        }
    }
}
