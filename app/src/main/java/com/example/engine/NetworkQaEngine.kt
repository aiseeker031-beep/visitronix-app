package com.example.engine

import com.example.data.AutomationMode
import com.example.data.BrowserProfileEntity
import com.example.data.PublicProxyItem
import com.example.data.QaReportEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.Socket
import java.net.URL
import java.util.concurrent.TimeUnit
import javax.net.ssl.HttpsURLConnection

data class ProxyCheckResult(
    val isLive: Boolean,
    val resolvedIp: String,
    val latencyMs: Int,
    val detail: String
)

data class FingerprintCheckResult(
    val publicIp: String,
    val proxyRoute: String,
    val echoedUserAgent: String,
    val echoedLanguage: String,
    val latencyMs: Int,
    val success: Boolean,
    val note: String
)

class NetworkQaEngine {

    /**
     * Executes an OkHttp operation strictly routed through [upstreamProxy] when provided.
     * Supports HTTP, HTTPS, and SOCKS5 (with or without username/password authentication)
     * using an ephemeral LocalProxyBridge for SOCKS5 so auth & remote DNS work reliably.
     * Never silently falls back to Direct IP when [upstreamProxy] is non-null.
     */
    private inline fun <T> withRoutedClient(
        upstreamProxy: UpstreamProxyConfig?,
        timeoutSec: Int,
        block: (OkHttpClient) -> T
    ): T {
        var socksBridge: LocalProxyBridge? = null
        try {
            val builder = OkHttpClient.Builder()
                .connectTimeout(timeoutSec.toLong(), TimeUnit.SECONDS)
                .readTimeout(timeoutSec.toLong(), TimeUnit.SECONDS)
                .writeTimeout(timeoutSec.toLong(), TimeUnit.SECONDS)
                .followRedirects(true)

            if (upstreamProxy != null && upstreamProxy.host.isNotBlank() && upstreamProxy.port in 1..65535) {
                val isSocks = upstreamProxy.protocol.equals("SOCKS5", ignoreCase = true) ||
                    upstreamProxy.protocol.equals("SOCKS", ignoreCase = true)
                if (isSocks) {
                    val bridge = LocalProxyBridge()
                    bridge.setUpstream(upstreamProxy)
                    val localPort = bridge.ensureStarted()
                    socksBridge = bridge
                    builder.proxy(Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", localPort)))
                } else {
                    builder.proxy(
                        Proxy(Proxy.Type.HTTP, InetSocketAddress(upstreamProxy.host, upstreamProxy.port))
                    )
                    if (upstreamProxy.username.isNotBlank()) {
                        builder.proxyAuthenticator { _, response ->
                            if (response.request.header("Proxy-Authorization") != null) {
                                return@proxyAuthenticator null // Prevent infinite 407 loop
                            }
                            val cred = Credentials.basic(upstreamProxy.username, upstreamProxy.password)
                            response.request.newBuilder()
                                .header("Proxy-Authorization", cred)
                                .build()
                        }
                    }
                }
            }
            return block(builder.build())
        } finally {
            socksBridge?.stop()
        }
    }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "https://example.com"
        return if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    private fun resolvePublicIpWithClient(client: OkHttpClient, userAgent: String): Pair<Int, String> {
        val endpoints = listOf(
            "https://api.ipify.org?format=json",
            "https://icanhazip.com",
            "http://api.ipify.org?format=json"
        )
        var lastCode = 0
        var lastErr = "Unreachable"
        for (ep in endpoints) {
            try {
                val req = Request.Builder()
                    .url(ep)
                    .header("User-Agent", userAgent)
                    .build()
                client.newCall(req).execute().use { resp ->
                    lastCode = resp.code
                    val body = resp.body?.string()?.trim().orEmpty()
                    if (resp.isSuccessful && body.isNotBlank()) {
                        val ip = if (body.startsWith("{")) {
                            runCatching { JSONObject(body).optString("ip", "") }.getOrDefault("")
                        } else {
                            body.lineSequence().firstOrNull()?.trim().orEmpty()
                        }
                        if (ip.isNotBlank()) {
                            return resp.code to ip
                        }
                    } else if (resp.code == 407) {
                        return 407 to "Proxy Auth Required (407)"
                    } else {
                        lastErr = "HTTP ${resp.code}"
                    }
                }
            } catch (e: Exception) {
                lastErr = e.message?.take(64) ?: "Connection error"
            }
        }
        return lastCode to lastErr
    }

    suspend fun testProxyConnection(
        host: String,
        port: Int,
        protocol: String = "HTTP",
        user: String = "",
        pass: String = "",
        timeoutSec: Int = 10
    ): ProxyCheckResult = withContext(Dispatchers.IO) {
        if (host.isBlank() || port !in 1..65535) {
            return@withContext checkDirectPublicIp(timeoutSec)
        }
        val start = System.currentTimeMillis()
        val upstream = UpstreamProxyConfig(
            host = host.trim(),
            port = port,
            protocol = protocol.uppercase().ifBlank { "HTTP" },
            username = user,
            password = pass
        )
        try {
            withRoutedClient(upstream, timeoutSec) { client ->
                val (code, ipOrErr) = resolvePublicIpWithClient(
                    client,
                    "Mozilla/5.0 (Linux; Android 14) Chrome/131.0.0.0 Mobile"
                )
                val elapsed = (System.currentTimeMillis() - start).toInt()
                if (code in 200..299 && ipOrErr.isNotBlank()) {
                    ProxyCheckResult(
                        isLive = true,
                        resolvedIp = ipOrErr,
                        latencyMs = elapsed,
                        detail = "Verified exit IP via ${upstream.displayLabel()}"
                    )
                } else {
                    ProxyCheckResult(
                        isLive = false,
                        resolvedIp = if (code == 407) "Auth Failed" else "Dead",
                        latencyMs = elapsed,
                        detail = ipOrErr
                    )
                }
            }
        } catch (e: Exception) {
            ProxyCheckResult(
                isLive = false,
                resolvedIp = "Dead",
                latencyMs = (System.currentTimeMillis() - start).toInt(),
                detail = e.message?.take(72) ?: "Proxy connection failed"
            )
        }
    }

    suspend fun checkDirectPublicIp(timeoutSec: Int = 8): ProxyCheckResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        try {
            withRoutedClient(null, timeoutSec) { client ->
                val (code, ipOrErr) = resolvePublicIpWithClient(client, "BidnexSuite/6.6")
                val ms = (System.currentTimeMillis() - start).toInt()
                if (code in 200..299) {
                    return@withRoutedClient ProxyCheckResult(true, ipOrErr, ms, "Direct network active")
                }
                ProxyCheckResult(false, "Offline", ms, ipOrErr)
            }
        } catch (e: Exception) {
            ProxyCheckResult(
                isLive = false,
                resolvedIp = "Offline",
                latencyMs = (System.currentTimeMillis() - start).toInt(),
                detail = e.message?.take(64) ?: "No internet"
            )
        }
    }

    suspend fun testTcpServerLatency(host: String, port: Int): Int = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 3500)
            }
            (System.currentTimeMillis() - start).toInt().coerceAtLeast(1)
        } catch (_: Exception) {
            -1
        }
    }

    suspend fun runFingerprintTest(
        profile: BrowserProfileEntity,
        effectiveProxy: UpstreamProxyConfig?
    ): FingerprintCheckResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val routeLabel = effectiveProxy?.displayLabel() ?: "Direct Connection"
        try {
            withRoutedClient(effectiveProxy, 12) { client ->
                val (ipCode, ipOrErr) = resolvePublicIpWithClient(client, profile.userAgent)
                if (ipCode !in 200..299) {
                    return@withRoutedClient FingerprintCheckResult(
                        publicIp = "Proxy Failed",
                        proxyRoute = routeLabel,
                        echoedUserAgent = profile.userAgent,
                        echoedLanguage = profile.language,
                        latencyMs = (System.currentTimeMillis() - start).toInt(),
                        success = false,
                        note = "Route failed via $routeLabel: $ipOrErr"
                    )
                }

                var echoedUa = profile.userAgent
                var echoedLang = profile.language
                runCatching {
                    val req = Request.Builder()
                        .url("https://httpbin.org/headers")
                        .header("User-Agent", profile.userAgent)
                        .header("Accept-Language", profile.language)
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val headersObj = JSONObject(resp.body?.string().orEmpty()).optJSONObject("headers")
                            echoedUa = headersObj?.optString("User-Agent", profile.userAgent) ?: profile.userAgent
                            echoedLang = headersObj?.optString("Accept-Language", profile.language) ?: profile.language
                        }
                    }
                }

                FingerprintCheckResult(
                    publicIp = ipOrErr,
                    proxyRoute = routeLabel,
                    echoedUserAgent = echoedUa,
                    echoedLanguage = echoedLang,
                    latencyMs = (System.currentTimeMillis() - start).toInt(),
                    success = true,
                    note = "Exit IP $ipOrErr verified via $routeLabel"
                )
            }
        } catch (e: Exception) {
            FingerprintCheckResult(
                publicIp = "Error",
                proxyRoute = routeLabel,
                echoedUserAgent = profile.userAgent,
                echoedLanguage = profile.language,
                latencyMs = (System.currentTimeMillis() - start).toInt(),
                success = false,
                note = "Proxy error: ${e.message?.take(60) ?: "unreachable"}"
            )
        }
    }

    suspend fun fetchPublicProxies(): Result<List<PublicProxyItem>> = withContext(Dispatchers.IO) {
        runCatching {
            withRoutedClient(null, 10) { client ->
                val list = mutableListOf<PublicProxyItem>()
                val req = Request.Builder()
                    .url("https://api.proxyscrape.com/v2/?request=displayproxies&protocol=http&timeout=4000&country=all&ssl=all&anonymity=all")
                    .header("User-Agent", "BidnexSuite/6.6")
                    .build()

                runCatching {
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            resp.body?.string().orEmpty()
                                .lineSequence()
                                .map { it.trim() }
                                .filter { it.contains(":") }
                                .take(25)
                                .forEach { line ->
                                    val parts = line.split(":")
                                    val port = parts.getOrNull(1)?.toIntOrNull()
                                    if (parts[0].isNotBlank() && port != null && port in 1..65535) {
                                        list.add(
                                            PublicProxyItem(
                                                host = parts[0],
                                                port = port,
                                                protocol = "HTTP",
                                                country = "Public"
                                            )
                                        )
                                    }
                                }
                        }
                    }
                }

                if (list.isEmpty()) {
                    val geoReq = Request.Builder()
                        .url("https://proxylist.geonode.com/api/proxy-list?limit=20&page=1&sort_by=lastChecked&sort_type=desc")
                        .build()
                    client.newCall(geoReq).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val data = JSONObject(resp.body?.string().orEmpty()).optJSONArray("data")
                            if (data != null) {
                                for (i in 0 until data.length()) {
                                    val item = data.getJSONObject(i)
                                    val ip = item.optString("ip")
                                    val port = item.optString("port").toIntOrNull() ?: continue
                                    val proto = item.optJSONArray("protocols")?.optString(0)?.uppercase() ?: "HTTP"
                                    val cc = item.optString("country", "INTL")
                                    val latency = item.optInt("latency", -1)
                                    list.add(
                                        PublicProxyItem(
                                            host = ip,
                                            port = port,
                                            protocol = proto,
                                            country = cc,
                                            latencyMs = latency,
                                            status = if (latency in 1..2000) "LIVE" else "UNCHECKED"
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                list
            }
        }
    }

    suspend fun runQaCheck(
        urlRaw: String,
        mode: AutomationMode,
        profile: BrowserProfileEntity?,
        effectiveProxy: UpstreamProxyConfig?,
        timeoutSec: Int,
        retries: Int
    ): QaReportEntity = withContext(Dispatchers.IO) {
        val url = normalizeUrl(urlRaw)
        val profileName = profile?.name ?: "Default Profile"

        var lastError = ""
        var httpCode = 0
        var elapsedMs = 0L
        var html = ""
        var dnsIp = ""
        var sslValid = false

        val host = runCatching { URL(url).host }.getOrDefault("")
        if (host.isNotBlank() && effectiveProxy == null) {
            dnsIp = runCatching { InetAddress.getByName(host).hostAddress ?: "" }.getOrDefault("")
        } else if (effectiveProxy != null) {
            dnsIp = "via ${effectiveProxy.host}"
        }

        if (url.startsWith("https://", ignoreCase = true) && effectiveProxy == null &&
            (mode == AutomationMode.WORKFLOW || mode == AutomationMode.QUICK_CHECK)
        ) {
            sslValid = runCatching {
                val conn = URL(url).openConnection() as HttpsURLConnection
                conn.connectTimeout = (timeoutSec * 1000).coerceAtMost(8000)
                conn.readTimeout = 6000
                conn.requestMethod = "HEAD"
                conn.connect()
                val certs = conn.serverCertificates
                conn.disconnect()
                certs.isNotEmpty()
            }.getOrDefault(false)
        }

        var brokenLinks = 0
        var totalLinks = 0

        withRoutedClient(effectiveProxy, timeoutSec) { client ->
            val maxAttempts = (retries + 1).coerceIn(1, 6)
            for (attempt in 1..maxAttempts) {
                val start = System.currentTimeMillis()
                try {
                    val req = Request.Builder()
                        .url(url)
                        .header("User-Agent", profile?.userAgent ?: "Mozilla/5.0 (Linux; Android 14) Chrome/131.0.0.0 Mobile")
                        .header("Accept-Language", profile?.language ?: "en-US")
                        .build()
                    client.newCall(req).execute().use { resp ->
                        httpCode = resp.code
                        elapsedMs = System.currentTimeMillis() - start
                        if (resp.handshake != null) {
                            sslValid = true
                        }
                        if (mode != AutomationMode.QUICK_CHECK) {
                            html = resp.body?.string().orEmpty().take(180_000)
                        } else {
                            resp.body?.close()
                        }
                        if (resp.isSuccessful) {
                            lastError = ""
                            break
                        } else {
                            lastError = "HTTP $httpCode"
                        }
                    }
                } catch (e: Exception) {
                    elapsedMs = System.currentTimeMillis() - start
                    lastError = e.message?.take(80) ?: "Request failed"
                }
            }

            val hrefMatches = Regex("href\\s*=\\s*[\"'](https?://[^\"'#>\\s]+)[\"']", RegexOption.IGNORE_CASE)
                .findAll(html)
                .map { it.groupValues[1] }
                .distinct()
                .toList()
            totalLinks = hrefMatches.size

            if ((mode == AutomationMode.LINK_CHECKER || mode == AutomationMode.WORKFLOW) && hrefMatches.isNotEmpty()) {
                hrefMatches.take(8).forEach { linkUrl ->
                    val ok = runCatching {
                        val req = Request.Builder().url(linkUrl).head().build()
                        client.newCall(req).execute().use { it.code < 400 }
                    }.getOrDefault(false)
                    if (!ok) brokenLinks++
                }
            }
        }

        val title = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.getOrNull(1)
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            .orEmpty()
            .ifBlank { host.ifBlank { url } }

        val imgCount = Regex("<img\\b", RegexOption.IGNORE_CASE).findAll(html).count()
        val formsCount = Regex("<form\\b", RegexOption.IGNORE_CASE).findAll(html).count()
        val inputsCount = Regex("<(input|textarea|select)\\b", RegexOption.IGNORE_CASE).findAll(html).count()
        val textOnly = html
            .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<[^>]+>"), " ")
            .trim()
        val wordCount = if (textOnly.isBlank()) 0 else textOnly.split(Regex("\\s+")).size

        val passed = httpCode in 200..399
        val routeTag = effectiveProxy?.displayLabel() ?: "Direct"
        val summary = when (mode) {
            AutomationMode.QUICK_CHECK ->
                if (passed) "OK • HTTP $httpCode • ${elapsedMs}ms • $routeTag" else "FAIL • $lastError (${elapsedMs}ms) • $routeTag"
            AutomationMode.DEEP_READER ->
                "Title: ${title.take(32)} • $wordCount words • $imgCount imgs • HTTP $httpCode"
            AutomationMode.BROWSER_QA ->
                "WebView QA • HTTP $httpCode • ${elapsedMs}ms • $routeTag"
            AutomationMode.LINK_CHECKER ->
                "Checked ${totalLinks.coerceAtMost(8)}/$totalLinks links • $brokenLinks broken • HTTP $httpCode"
            AutomationMode.FORM_TESTER ->
                "Found $formsCount forms, $inputsCount fields • HTTP $httpCode • ${elapsedMs}ms"
            AutomationMode.WORKFLOW ->
                "HTTP $httpCode • DNS ${dnsIp.ifBlank { "N/A" }} • SSL ${if (sslValid) "VALID" else "N/A"} • $brokenLinks broken • $formsCount forms"
            AutomationMode.SCHEDULED_MONITOR ->
                "Monitor tick • HTTP $httpCode • ${elapsedMs}ms • ${if (passed) "UP" else "DOWN"} ($routeTag)"
        }

        QaReportEntity(
            modeName = mode.name,
            targetUrl = url,
            profileName = profileName,
            httpStatus = httpCode,
            responseTimeMs = elapsedMs,
            pageTitle = title,
            wordCount = wordCount,
            imageCount = imgCount,
            totalLinks = totalLinks,
            brokenLinks = brokenLinks,
            formsCount = formsCount,
            inputsCount = inputsCount,
            sslValid = sslValid,
            dnsResolvedIp = dnsIp,
            summary = summary,
            passed = passed
        )
    }
}
