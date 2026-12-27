package com.example.data

import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class BidnexRepository(private val dao: BidnexDao) {
    val profiles: Flow<List<BrowserProfileEntity>> = dao.observeProfiles()
    val reports: Flow<List<QaReportEntity>> = dao.observeReports()
    val vpnServers: Flow<List<VpnServerEntity>> = dao.observeVpnServers()

    suspend fun getProfilesOnce(): List<BrowserProfileEntity> = dao.getProfilesOnce()

    suspend fun addProfile(profile: BrowserProfileEntity): Long = dao.insertProfile(profile)

    suspend fun addProfiles(list: List<BrowserProfileEntity>) = dao.insertProfiles(list)

    suspend fun updateProfile(profile: BrowserProfileEntity) = dao.updateProfile(profile)

    suspend fun deleteProfile(id: Long) = dao.deleteProfileById(id)

    suspend fun updateAllTargetUrls(url: String) = dao.updateAllTargetUrls(url)

    suspend fun addReport(report: QaReportEntity): Long = dao.insertReport(report)

    suspend fun clearReports() = dao.clearReports()

    suspend fun addVpnServer(server: VpnServerEntity): Long = dao.insertVpnServer(server)

    suspend fun updateVpnServer(server: VpnServerEntity) = dao.updateVpnServer(server)

    suspend fun deleteVpnServer(id: Long) = dao.deleteVpnServerById(id)

    suspend fun setConnectedVpnServer(serverId: Long?) {
        dao.disconnectAllVpnServers()
        if (serverId != null) {
            // Re-toggle happens via updateVpnServer by caller
        }
    }

    suspend fun exportProfilesJson(): String {
        val list = dao.getProfilesOnce()
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("name", p.name)
                    put("countryCode", p.countryCode)
                    put("countryName", p.countryName)
                    put("flagEmoji", p.flagEmoji)
                    put("deviceModel", p.deviceModel)
                    put("androidVersion", p.androidVersion)
                    put("ramGb", p.ramGb)
                    put("screenResolution", p.screenResolution)
                    put("macDisplayId", p.macDisplayId)
                    put("userAgent", p.userAgent)
                    put("language", p.language)
                    put("timezone", p.timezone)
                    put("canvasSeed", p.canvasSeed)
                    put("proxyRaw", p.proxyRaw)
                    put("proxyProtocol", p.proxyProtocol)
                    put("proxyHost", p.proxyHost)
                    put("proxyPort", p.proxyPort)
                    put("proxyUser", p.proxyUser)
                    put("proxyPass", p.proxyPass)
                    put("targetUrl", p.targetUrl)
                }
            )
        }
        return JSONObject().apply {
            put("suite", "BIDNEX V6.6")
            put("exportedAt", System.currentTimeMillis())
            put("profiles", arr)
        }.toString(2)
    }

    suspend fun importProfilesJson(rawJson: String): Result<Int> {
        return runCatching {
            val trimmed = rawJson.trim()
            val array = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                JSONObject(trimmed).getJSONArray("profiles")
            }
            val imported = mutableListOf<BrowserProfileEntity>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val country = ProfileCatalog.countries.firstOrNull {
                    it.code.equals(obj.optString("countryCode", "US"), ignoreCase = true)
                } ?: ProfileCatalog.countries.first()
                val device = ProfileCatalog.devices.firstOrNull {
                    it.model.equals(obj.optString("deviceModel", ""), ignoreCase = true)
                } ?: ProfileCatalog.devices.first()
                val host = obj.optString("proxyHost", "")
                val port = obj.optInt("proxyPort", 0)
                imported.add(
                    BrowserProfileEntity(
                        name = obj.optString("name", "Imported ${i + 1}"),
                        countryCode = obj.optString("countryCode", country.code),
                        countryName = obj.optString("countryName", country.name),
                        flagEmoji = obj.optString("flagEmoji", country.flag),
                        deviceModel = obj.optString("deviceModel", device.model),
                        androidVersion = obj.optString("androidVersion", device.androidVersion),
                        ramGb = obj.optInt("ramGb", device.ramGb),
                        screenResolution = obj.optString("screenResolution", device.screen),
                        macDisplayId = obj.optString("macDisplayId", ProfileCatalog.generateMacDisplayId()),
                        userAgent = obj.optString("userAgent", device.buildUserAgent()),
                        language = obj.optString("language", country.language),
                        timezone = obj.optString("timezone", country.timezone),
                        canvasSeed = obj.optString("canvasSeed", ProfileCatalog.generateCanvasSeed()),
                        proxyRaw = obj.optString("proxyRaw", if (host.isNotBlank() && port > 0) "$host:$port" else ""),
                        proxyProtocol = obj.optString("proxyProtocol", "HTTP"),
                        proxyHost = host,
                        proxyPort = port,
                        proxyUser = obj.optString("proxyUser", ""),
                        proxyPass = obj.optString("proxyPass", ""),
                        proxyStatus = if (host.isNotBlank() && port > 0) ProxyStatus.TESTING else ProxyStatus.DIRECT,
                        lastIp = if (host.isNotBlank()) "Checking..." else "Direct",
                        targetUrl = obj.optString("targetUrl", "https://example.com")
                    )
                )
            }
            if (imported.isNotEmpty()) {
                dao.insertProfiles(imported)
            }
            imported.size
        }
    }
}
