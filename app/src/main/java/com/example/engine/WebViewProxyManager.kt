package com.example.engine

import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.concurrent.Executor
import kotlin.coroutines.resume

data class WebViewProxyApplyResult(
    val applied: Boolean,
    val isProxied: Boolean,
    val summary: String,
    val error: String? = null
)

/**
 * Coordinates AndroidX WebKit ProxyController with LocalProxyBridge so Android WebView
 * genuinely routes 100% of HTTP/HTTPS/WebSocket traffic through the active profile's proxy
 * (including HTTP/HTTPS/SOCKS5 and authenticated proxies), or clears override for Direct mode.
 */
object WebViewProxyManager {
    private val bridge = LocalProxyBridge()
    private val directExecutor = Executor { runnable -> runnable.run() }

    @Volatile
    private var currentConfig: UpstreamProxyConfig? = null

    fun currentUpstream(): UpstreamProxyConfig? = currentConfig

    fun isProxyOverrideSupported(): Boolean =
        runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE) }.getOrDefault(false)

    suspend fun applyProxy(config: UpstreamProxyConfig?): WebViewProxyApplyResult =
        withContext(Dispatchers.Main.immediate) {
            if (!isProxyOverrideSupported()) {
                return@withContext WebViewProxyApplyResult(
                    applied = false,
                    isProxied = false,
                    summary = "WebView ProxyOverride unsupported on this Android WebView version",
                    error = "Update Android System WebView to enable per-profile proxy routing"
                )
            }

            if (config == null || config.host.isBlank() || config.port !in 1..65535) {
                currentConfig = null
                bridge.setUpstream(null)
                val cleared = clearOverrideSuspend()
                return@withContext WebViewProxyApplyResult(
                    applied = cleared,
                    isProxied = false,
                    summary = "Direct Connection (No Proxy)"
                )
            }

            val localPort = withContext(Dispatchers.IO) {
                bridge.setUpstream(config)
                bridge.ensureStarted()
            }
            currentConfig = config

            // Route ALL WebView traffic through our local authenticated/SOCKS5-capable relay.
            // Do NOT add addDirect() so a dead proxy fails closed instead of leaking real IP!
            val proxyConfig = ProxyConfig.Builder()
                .addProxyRule("http://127.0.0.1:$localPort")
                .build()

            val ok = setOverrideSuspend(proxyConfig)
            if (ok) {
                WebViewProxyApplyResult(
                    applied = true,
                    isProxied = true,
                    summary = "Proxy Active: ${config.displayLabel()}"
                )
            } else {
                WebViewProxyApplyResult(
                    applied = false,
                    isProxied = false,
                    summary = "Failed to bind WebView proxy",
                    error = "ProxyController rejected override"
                )
            }
        }

    private suspend fun setOverrideSuspend(proxyConfig: ProxyConfig): Boolean =
        suspendCancellableCoroutine { cont ->
            try {
                ProxyController.getInstance().setProxyOverride(
                    proxyConfig,
                    directExecutor
                ) {
                    if (cont.isActive) cont.resume(true)
                }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(false)
            }
        }

    private suspend fun clearOverrideSuspend(): Boolean =
        suspendCancellableCoroutine { cont ->
            try {
                ProxyController.getInstance().clearProxyOverride(directExecutor) {
                    if (cont.isActive) cont.resume(true)
                }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(false)
            }
        }

    fun shutdown() {
        currentConfig = null
        bridge.setUpstream(null)
        bridge.stop()
    }
}
