package com.example.engine

import android.content.Context
import android.net.Uri
import android.webkit.CookieManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.coroutines.resume

/**
 * Isolated per-profile cookie vault backed by SharedPreferences.
 * Snapshots cookies from WebView CookieManager before switching profiles, clears active cookies,
 * and restores the target profile's private cookie jar before loading the next page.
 */
class ProfileCookieVault(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("bidnex_cookie_vault", Context.MODE_PRIVATE)

    fun saveDomainCookie(profileId: Long, url: String): Int {
        val origin = extractOrigin(url) ?: return getTotalCookieCount(profileId)
        val raw = runCatching { CookieManager.getInstance().getCookie(origin).orEmpty() }.getOrDefault("")
        val map = loadProfileMap(profileId)
        if (raw.isNotBlank()) {
            map.put(origin, raw)
        }
        prefs.edit().putString(keyFor(profileId), map.toString()).apply()
        return countCookiesInMap(map)
    }

    fun getTotalCookieCount(profileId: Long): Int = countCookiesInMap(loadProfileMap(profileId))

    suspend fun switchProfileCookies(
        previousProfileId: Long?,
        previousUrl: String?,
        nextProfileId: Long
    ): Int = withContext(Dispatchers.Main.immediate) {
        val cm = runCatching { CookieManager.getInstance() }.getOrNull() ?: return@withContext 0

        // 1. Snapshot previous profile's cookies for all its tracked origins + current URL
        if (previousProfileId != null) {
            val prevMap = loadProfileMap(previousProfileId)
            previousUrl?.let { extractOrigin(it) }?.let { origin ->
                val raw = cm.getCookie(origin).orEmpty()
                if (raw.isNotBlank()) prevMap.put(origin, raw)
            }
            val keys = prevMap.keys()
            while (keys.hasNext()) {
                val origin = keys.next()
                val live = cm.getCookie(origin).orEmpty()
                if (live.isNotBlank()) prevMap.put(origin, live)
            }
            prefs.edit().putString(keyFor(previousProfileId), prevMap.toString()).apply()
        }

        // 2. Wipe live WebView CookieManager so no cookies bleed across profiles
        suspendCancellableCoroutine { cont ->
            cm.removeAllCookies {
                cm.flush()
                if (cont.isActive) cont.resume(Unit)
            }
        }

        // 3. Restore next profile's saved cookies
        val nextMap = loadProfileMap(nextProfileId)
        val nextKeys = nextMap.keys()
        while (nextKeys.hasNext()) {
            val origin = nextKeys.next()
            val cookieHeader = nextMap.optString(origin, "")
            cookieHeader.split(";")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .forEach { cookiePair ->
                    cm.setCookie(origin, cookiePair)
                }
        }
        cm.flush()
        countCookiesInMap(nextMap)
    }

    suspend fun clearProfileVault(profileId: Long, clearLiveManager: Boolean) =
        withContext(Dispatchers.Main.immediate) {
            prefs.edit().remove(keyFor(profileId)).apply()
            if (clearLiveManager) {
                val cm = runCatching { CookieManager.getInstance() }.getOrNull()
                if (cm != null) {
                    suspendCancellableCoroutine { cont ->
                        cm.removeAllCookies {
                            cm.flush()
                            if (cont.isActive) cont.resume(Unit)
                        }
                    }
                }
            }
        }

    private fun loadProfileMap(profileId: Long): JSONObject {
        val stored = prefs.getString(keyFor(profileId), null) ?: return JSONObject()
        return runCatching { JSONObject(stored) }.getOrDefault(JSONObject())
    }

    private fun countCookiesInMap(map: JSONObject): Int {
        var total = 0
        val keys = map.keys()
        while (keys.hasNext()) {
            val raw = map.optString(keys.next(), "")
            if (raw.isNotBlank()) {
                total += raw.split(";").count { it.isNotBlank() }
            }
        }
        return total
    }

    private fun extractOrigin(url: String): String? {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return null
        val scheme = uri.scheme ?: return null
        val host = uri.host ?: return null
        return "$scheme://$host"
    }

    private fun keyFor(profileId: Long): String = "profile_cookies_$profileId"
}
