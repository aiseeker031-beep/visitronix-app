package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.random.Random

@Entity(tableName = "browser_profiles")
data class BrowserProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val countryCode: String,
    val countryName: String,
    val flagEmoji: String,
    val deviceModel: String,
    val androidVersion: String,
    val ramGb: Int,
    val screenResolution: String,
    val macDisplayId: String,
    val userAgent: String,
    val language: String,
    val timezone: String,
    val canvasSeed: String,
    val proxyRaw: String = "",
    val proxyProtocol: String = "HTTP",
    val proxyHost: String = "",
    val proxyPort: Int = 0,
    val proxyUser: String = "",
    val proxyPass: String = "",
    val proxyStatus: String = ProxyStatus.DIRECT,
    val proxyError: String = "",
    val lastIp: String = "Direct",
    val lastLatencyMs: Int = 0,
    val cookiesCount: Int = 0,
    val autoEnabled: Boolean = true,
    val isSelectedForBatch: Boolean = true,
    val targetUrl: String = "https://example.com",
    val createdAt: Long = System.currentTimeMillis()
)

object ProxyStatus {
    const val DIRECT = "DIRECT"
    const val LIVE = "LIVE"
    const val DEAD = "DEAD"
    const val TESTING = "TESTING"
}

@Entity(tableName = "qa_reports")
data class QaReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val modeName: String,
    val targetUrl: String,
    val profileName: String,
    val httpStatus: Int,
    val responseTimeMs: Long,
    val pageTitle: String,
    val wordCount: Int,
    val imageCount: Int,
    val totalLinks: Int,
    val brokenLinks: Int,
    val formsCount: Int,
    val inputsCount: Int,
    val sslValid: Boolean,
    val dnsResolvedIp: String,
    val summary: String,
    val passed: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "vpn_servers")
data class VpnServerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val host: String,
    val port: Int,
    val protocol: String,
    val countryCode: String,
    val flagEmoji: String,
    val latencyMs: Int = 0,
    val isConnected: Boolean = false,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

enum class AutomationMode(
    val title: String,
    val subtitle: String,
    val badge: String
) {
    QUICK_CHECK(
        title = "Quick Check — status + response time",
        subtitle = "URL ko fast check karo, status aur response time ke saath.",
        badge = "FAST"
    ),
    DEEP_READER(
        title = "Deep Reader — content, title, images analysis",
        subtitle = "Page ka content, title, images aur structure analyze karo.",
        badge = "READ"
    ),
    BROWSER_QA(
        title = "Browser QA — WebView me kholo, scroll/back/forward test",
        subtitle = "Real browser jaisa test — scroll, back, forward, load check.",
        badge = "QA"
    ),
    LINK_CHECKER(
        title = "Link Checker — broken links dhundho",
        subtitle = "Page ke saare links check karo, broken links report ke saath.",
        badge = "LINK"
    ),
    FORM_TESTER(
        title = "Form Tester — forms/fields/validation check",
        subtitle = "Forms, input fields aur validation ka test karo.",
        badge = "FORM"
    ),
    WORKFLOW(
        title = "Workflow — Quick + Links + Forms + SSL/DNS sab",
        subtitle = "Complete workflow test — page, links, forms, SSL/DNS.",
        badge = "FLOW"
    ),
    SCHEDULED_MONITOR(
        title = "Scheduled Monitor — app khula rehte time-time par check",
        subtitle = "Set kiye gaye interval par automatic website monitoring.",
        badge = "AUTO"
    )
}

data class DevicePreset(
    val model: String,
    val androidVersion: String,
    val buildCode: String,
    val ramGb: Int,
    val screen: String,
    val chromeVersion: String
) {
    fun buildUserAgent(): String =
        "Mozilla/5.0 (Linux; Android $androidVersion; $buildCode) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$chromeVersion Mobile Safari/537.36"
}

data class CountryPreset(
    val code: String,
    val name: String,
    val flag: String,
    val language: String,
    val timezone: String
)

data class PublicProxyItem(
    val host: String,
    val port: Int,
    val protocol: String,
    val country: String,
    val latencyMs: Int = -1,
    val status: String = "UNCHECKED"
)

data class VpnDirectoryProvider(
    val name: String,
    val description: String,
    val officialUrl: String,
    val badgeColorHex: Long
)

object ProfileCatalog {
    val devices = listOf(
        DevicePreset("Infinix Note 40", "14", "X6853", 8, "1080x2436", "131.0.0.0"),
        DevicePreset("OnePlus 12", "14", "CPH2581", 12, "1440x3168", "132.0.0.0"),
        DevicePreset("iQOO Neo 9", "14", "I2304", 12, "1260x2800", "131.0.0.0"),
        DevicePreset("Google Pixel 8 Pro", "15", "Pixel 8 Pro", 12, "1344x2992", "133.0.0.0"),
        DevicePreset("Samsung Galaxy S24 Ultra", "14", "SM-S928B", 12, "1440x3120", "132.0.0.0"),
        DevicePreset("Nokia G21", "11", "Nokia G21", 4, "720x1600", "129.0.0.0"),
        DevicePreset("Xiaomi 14 Pro", "14", "23116PN5BC", 16, "1440x3200", "131.0.0.0"),
        DevicePreset("Nothing Phone (2a)", "14", "A142", 8, "1084x2412", "130.0.0.0"),
        DevicePreset("Realme GT 6", "14", "RMX3851", 12, "1264x2780", "132.0.0.0"),
        DevicePreset("Motorola Edge 50", "14", "XT2407-1", 8, "1220x2712", "131.0.0.0")
    )

    val countries = listOf(
        CountryPreset("US", "United States", "\uD83C\uDDFA\uD83C\uDDF8", "en-US", "America/Chicago"),
        CountryPreset("GB", "United Kingdom", "\uD83C\uDDEC\uD83C\uDDE7", "en-GB", "Europe/London"),
        CountryPreset("DE", "Germany", "\uD83C\uDDE9\uD83C\uDDEA", "de-DE", "Europe/Berlin"),
        CountryPreset("CA", "Canada", "\uD83C\uDDE8\uD83C\uDDE6", "en-CA", "America/Toronto"),
        CountryPreset("SG", "Singapore", "\uD83C\uDDF8\uD83C\uDDEC", "en-SG", "Asia/Singapore"),
        CountryPreset("NL", "Netherlands", "\uD83C\uDDF3\uD83C\uDDF1", "nl-NL", "Europe/Amsterdam"),
        CountryPreset("IN", "India", "\uD83C\uDDEE\uD83C\uDDF3", "en-IN", "Asia/Kolkata"),
        CountryPreset("JP", "Japan", "\uD83C\uDDEF\uD83C\uDDF5", "ja-JP", "Asia/Tokyo"),
        CountryPreset("FR", "France", "\uD83C\uDDEB\uD83C\uDDF7", "fr-FR", "Europe/Paris"),
        CountryPreset("AU", "Australia", "\uD83C\uDDE6\uD83C\uDDFA", "en-AU", "Australia/Sydney")
    )

    val vpnDirectory = listOf(
        VpnDirectoryProvider("ProtonVPN", "Free plan with limited servers", "https://protonvpn.com", 0xFF6D4AFF),
        VpnDirectoryProvider("Windscribe", "10 GB free data per month", "https://windscribe.com", 0xFF1AD6FF),
        VpnDirectoryProvider("TunnelBear", "Easy to use, free plan available", "https://www.tunnelbear.com", 0xFFFFB81C),
        VpnDirectoryProvider("hide.me", "Free plan with basic locations", "https://hide.me", 0xFF00D2B8)
    )

    fun generateMacDisplayId(): String {
        val hex = "0123456789ABCDEF"
        val firstOctet = listOf("02", "06", "0A", "0E").random()
        val rest = (1..5).joinToString(":") {
            "${hex[Random.nextInt(16)]}${hex[Random.nextInt(16)]}"
        }
        return "$firstOctet:$rest"
    }

    fun generateCanvasSeed(): String {
        val chars = "0123456789abcdef"
        return "seed-" + (1..8).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }

    data class ParsedProxy(
        val raw: String,
        val protocol: String,
        val host: String,
        val port: Int,
        val user: String,
        val pass: String
    )

    fun parseProxyString(input: String, defaultProtocol: String = "HTTP"): ParsedProxy? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase()
        val protocol = when {
            lower.startsWith("socks5://") || lower.startsWith("socks5h://") -> "SOCKS5"
            lower.startsWith("socks4://") || lower.startsWith("socks://") -> "SOCKS5"
            lower.startsWith("https://") -> "HTTPS"
            lower.startsWith("http://") -> "HTTP"
            else -> defaultProtocol.uppercase().ifBlank { "HTTP" }
        }
        val cleaned = trimmed
            .replace(Regex("^(?i)(https?|socks5h?|socks4|socks)://"), "")
            .trim()
            .trimEnd('/')

        // Format: user:pass@host:port
        if (cleaned.contains("@")) {
            val atParts = cleaned.split("@", limit = 2)
            val cred = atParts[0].split(":", limit = 2)
            val hp = atParts[1].split(":", limit = 2)
            val port = hp.getOrNull(1)?.toIntOrNull() ?: return null
            if (hp[0].isBlank() || port !in 1..65535) return null
            return ParsedProxy(
                raw = "${hp[0]}:$port",
                protocol = protocol,
                host = hp[0],
                port = port,
                user = cred.getOrNull(0).orEmpty(),
                pass = cred.getOrNull(1).orEmpty()
            )
        }
        // Format: host:port or host:port:user:pass
        val parts = cleaned.split(":")
        if (parts.size < 2) return null
        val host = parts[0].trim()
        val port = parts[1].trim().toIntOrNull() ?: return null
        if (host.isBlank() || port !in 1..65535) return null
        val user = parts.getOrNull(2)?.trim().orEmpty()
        val pass = parts.getOrNull(3)?.trim().orEmpty()
        return ParsedProxy(
            raw = "$host:$port",
            protocol = protocol,
            host = host,
            port = port,
            user = user,
            pass = pass
        )
    }

    fun createRandomProfile(
        index: Int,
        customName: String? = null,
        country: CountryPreset = countries[index % countries.size],
        device: DevicePreset = devices[index % devices.size],
        proxyInput: String = "",
        proxyProtocol: String = "HTTP",
        targetUrl: String = "https://example.com"
    ): BrowserProfileEntity {
        val parsed = parseProxyString(proxyInput, proxyProtocol)
        return BrowserProfileEntity(
            name = customName?.takeIf { it.isNotBlank() } ?: "Profile $index",
            countryCode = country.code,
            countryName = country.name,
            flagEmoji = country.flag,
            deviceModel = device.model,
            androidVersion = device.androidVersion,
            ramGb = device.ramGb,
            screenResolution = device.screen,
            macDisplayId = generateMacDisplayId(),
            userAgent = device.buildUserAgent(),
            language = country.language,
            timezone = country.timezone,
            canvasSeed = generateCanvasSeed(),
            proxyRaw = parsed?.raw ?: "",
            proxyProtocol = parsed?.protocol ?: "HTTP",
            proxyHost = parsed?.host ?: "",
            proxyPort = parsed?.port ?: 0,
            proxyUser = parsed?.user ?: "",
            proxyPass = parsed?.pass ?: "",
            proxyStatus = if (parsed != null) ProxyStatus.TESTING else ProxyStatus.DIRECT,
            proxyError = "",
            lastIp = if (parsed != null) "Checking..." else "Direct",
            targetUrl = targetUrl
        )
    }
}
