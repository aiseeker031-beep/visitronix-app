package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.HttpAuthHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.BrowserProfileEntity
import com.example.data.VpnServerEntity
import com.example.engine.ProfileCookieVault
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.CardDarkSurface
import com.example.ui.theme.DeepForestSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenContainer
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SignalRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.BidnexUiState
import com.example.viewmodel.PageQaSnapshot
import org.json.JSONObject
import java.io.ByteArrayInputStream

private val TRACKER_DOMAINS = listOf(
    "doubleclick.net",
    "google-analytics.com",
    "googletagmanager.com",
    "googlesyndication.com",
    "connect.facebook.net",
    "hotjar.com",
    "mixpanel.com",
    "segment.io",
    "scorecardresearch.com",
    "taboola.com",
    "outbrain.com",
    "criteo.com",
    "adservice.google.com"
)

private fun buildFingerprintInjectionJs(
    language: String,
    timezone: String,
    canvasSeed: String,
    webRtcProtection: Boolean,
    canvasNoiseMode: Boolean
): String {
    val safeLang = language.replace("'", "")
    val safeTz = timezone.replace("'", "")
    val safeSeed = canvasSeed.replace("'", "")
    val seedHash = safeSeed.fold(17) { acc, ch -> (acc * 31 + ch.code) and 0xFF }.coerceAtLeast(1)
    return buildString {
        append("(function(){ try {")
        append("Object.defineProperty(navigator, 'language', { get: function(){ return '$safeLang'; }, configurable: true });")
        append("Object.defineProperty(navigator, 'languages', { get: function(){ return ['$safeLang', '${safeLang.substringBefore("-")}']; }, configurable: true });")
        append("if (window.Intl && Intl.DateTimeFormat) {")
        append("  var origResolved = Intl.DateTimeFormat.prototype.resolvedOptions;")
        append("  Intl.DateTimeFormat.prototype.resolvedOptions = function() {")
        append("    var res = origResolved.apply(this, arguments);")
        append("    try { res.timeZone = '$safeTz'; } catch(e) {}")
        append("    return res;")
        append("  };")
        append("}")
        if (webRtcProtection) {
            append("var blockRtc = function(){ throw new DOMException('WebRTC blocked by Bidnex Privacy', 'NotAllowedError'); };")
            append("window.RTCPeerConnection = blockRtc;")
            append("window.webkitRTCPeerConnection = blockRtc;")
            append("window.mozRTCPeerConnection = blockRtc;")
            append("if (navigator.mediaDevices) { navigator.mediaDevices.getUserMedia = function(){ return Promise.reject(new Error('Blocked')); }; }")
        }
        if (canvasNoiseMode) {
            append("window.__bidnexCanvasSeed = '$safeSeed';")
            append("if (CanvasRenderingContext2D && !CanvasRenderingContext2D.prototype.__bidnexPatched) {")
            append("  var origGetImg = CanvasRenderingContext2D.prototype.getImageData;")
            append("  CanvasRenderingContext2D.prototype.getImageData = function(x, y, w, h) {")
            append("    var data = origGetImg.apply(this, arguments);")
            append("    if (data && data.data && data.data.length > 4) { data.data[0] = (data.data[0] + ($seedHash % 3)) & 255; }")
            append("    return data;")
            append("  };")
            append("  CanvasRenderingContext2D.prototype.__bidnexPatched = true;")
            append("}")
        }
        append("} catch(e) {} })();")
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
    uiState: BidnexUiState,
    profiles: List<BrowserProfileEntity>,
    vpnServers: List<VpnServerEntity>,
    cookieVault: ProfileCookieVault,
    onBindWebViewProxy: suspend (BrowserProfileEntity?) -> Boolean,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
    onOpenProfileTab: (BrowserProfileEntity) -> Unit,
    onCreateQuickProfile: () -> Unit,
    onNavigateUrl: (String) -> Unit,
    onSendCommand: (String, String) -> Unit,
    onPageFinished: (Long?, String) -> Unit,
    onTrackerBlocked: () -> Unit,
    onPageQaCaptured: (PageQaSnapshot, String) -> Unit
) {
    val openTabs = remember(uiState.openTabProfileIds, profiles) {
        val mapped = uiState.openTabProfileIds.mapNotNull { id -> profiles.firstOrNull { it.id == id } }
        if (mapped.isNotEmpty()) mapped else profiles.take(3)
    }
    val activeProfile = remember(uiState.activeTabProfileId, openTabs) {
        openTabs.firstOrNull { it.id == uiState.activeTabProfileId } ?: openTabs.firstOrNull()
    }
    val activeVpn = remember(vpnServers) { vpnServers.firstOrNull { it.isConnected } }
    val activeUrl = activeProfile?.let { uiState.tabUrls[it.id] ?: it.targetUrl }
        ?: uiState.globalTargetUrl

    var urlInput by remember(activeUrl) { mutableStateOf(activeUrl) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var webErrorBanner by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var previousBoundProfileId by remember { mutableStateOf<Long?>(null) }
    var previousBoundUrl by remember { mutableStateOf<String?>(null) }
    var showPageQaDialog by remember { mutableStateOf(false) }
    var showTabPickerDialog by remember { mutableStateOf(false) }

    // Always keep up-to-date references for WebViewClient callbacks (prevents stale closure bug!)
    val currentProfileState by rememberUpdatedState(activeProfile)
    val currentWebRtcState by rememberUpdatedState(uiState.webRtcProtection)
    val currentTrackerState by rememberUpdatedState(uiState.trackerProtection)
    val currentCanvasState by rememberUpdatedState(uiState.canvasNoiseMode)
    val currentBlockedTrackers by rememberUpdatedState(uiState.blockedTrackersCount)
    val onPageFinishedState by rememberUpdatedState(onPageFinished)
    val onTrackerBlockedState by rememberUpdatedState(onTrackerBlocked)

    // Bind WebView ProxyController + isolated CookieVault BEFORE loading any page for active profile
    LaunchedEffect(
        webViewRef,
        activeProfile?.id,
        activeProfile?.proxyHost,
        activeProfile?.proxyPort,
        activeProfile?.proxyProtocol,
        activeProfile?.proxyUser,
        activeProfile?.proxyPass,
        activeProfile?.userAgent,
        activeVpn?.id,
        activeVpn?.isConnected
    ) {
        val wv = webViewRef ?: return@LaunchedEffect
        webErrorBanner = null
        val targetProfile = activeProfile
        val targetUrl = targetProfile?.let { uiState.tabUrls[it.id] ?: it.targetUrl }
            ?: uiState.globalTargetUrl

        // 1. Switch isolated cookies if profile changed
        if (targetProfile != null && previousBoundProfileId != targetProfile.id) {
            cookieVault.switchProfileCookies(
                previousProfileId = previousBoundProfileId,
                previousUrl = previousBoundUrl,
                nextProfileId = targetProfile.id
            )
            wv.clearCache(true)
            previousBoundProfileId = targetProfile.id
        }

        // 2. Apply real WebView ProxyController override (HTTP/HTTPS/SOCKS5 + Auth via LocalProxyBridge)
        //    and AWAIT completion before loading URL so zero requests leak over direct IP!
        onBindWebViewProxy(targetProfile)

        // 3. Apply profile's User-Agent & load with Accept-Language header
        val ua = targetProfile?.userAgent
            ?: "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        val lang = targetProfile?.language ?: "en-US"
        wv.settings.userAgentString = ua

        if (targetUrl.isNotBlank()) {
            previousBoundUrl = targetUrl
            urlInput = targetUrl
            wv.loadUrl(targetUrl, mapOf("Accept-Language" to lang))
        }
    }

    // Handle explicit browser toolbar / QA commands
    LaunchedEffect(uiState.browserCommand?.id) {
        val cmd = uiState.browserCommand ?: return@LaunchedEffect
        val wv = webViewRef ?: return@LaunchedEffect
        val profile = currentProfileState
        when (cmd.action) {
            "BACK" -> if (wv.canGoBack()) wv.goBack()
            "FORWARD" -> if (wv.canGoForward()) wv.goForward()
            "RELOAD" -> {
                webErrorBanner = null
                onBindWebViewProxy(profile)
                wv.reload()
            }
            "LOAD_URL" -> {
                if (cmd.payload.isNotBlank()) {
                    webErrorBanner = null
                    onBindWebViewProxy(profile)
                    val lang = profile?.language ?: "en-US"
                    previousBoundUrl = cmd.payload
                    urlInput = cmd.payload
                    wv.loadUrl(cmd.payload, mapOf("Accept-Language" to lang))
                }
            }
            "SCROLL_QA" -> {
                wv.evaluateJavascript(
                    """
                    (function(){
                        window.scrollTo({top: document.body.scrollHeight * 0.5, behavior: 'smooth'});
                        setTimeout(function(){ window.scrollTo({top: document.body.scrollHeight, behavior: 'smooth'}); }, 700);
                        setTimeout(function(){ window.scrollTo({top: 0, behavior: 'smooth'}); }, 1400);
                    })();
                    """.trimIndent(),
                    null
                )
            }
            "PAGE_QA" -> {
                wv.evaluateJavascript(
                    """
                    (function(){
                        var txt = (document.body && document.body.innerText) ? document.body.innerText.trim() : '';
                        var words = txt ? txt.split(/\s+/).length : 0;
                        return JSON.stringify({
                            title: document.title || '',
                            url: location.href || '',
                            links: document.querySelectorAll('a[href]').length,
                            images: document.querySelectorAll('img').length,
                            forms: document.querySelectorAll('form').length,
                            words: words,
                            scrollHeight: document.body ? document.body.scrollHeight : 0
                        });
                    })();
                    """.trimIndent()
                ) { raw ->
                    val cleaned = raw
                        ?.trim()
                        ?.removeSurrounding("\"")
                        ?.replace("\\\"", "\"")
                        ?.replace("\\\\", "\\")
                        .orEmpty()
                    val obj = runCatching { JSONObject(cleaned) }.getOrNull()
                    val cookieStr = runCatching {
                        CookieManager.getInstance().getCookie(wv.url ?: activeUrl).orEmpty()
                    }.getOrDefault("")
                    val cookieCount = if (cookieStr.isBlank()) 0 else cookieStr.split(";").count { it.isNotBlank() }
                    val snap = PageQaSnapshot(
                        url = obj?.optString("url", wv.url ?: activeUrl) ?: activeUrl,
                        title = obj?.optString("title", wv.title ?: "") ?: "",
                        linksCount = obj?.optInt("links", 0) ?: 0,
                        imagesCount = obj?.optInt("images", 0) ?: 0,
                        formsCount = obj?.optInt("forms", 0) ?: 0,
                        wordCount = obj?.optInt("words", 0) ?: 0,
                        cookiesCount = cookieCount,
                        scrollHeight = obj?.optInt("scrollHeight", 0) ?: 0,
                        blockedTrackers = currentBlockedTrackers,
                        checkedAt = System.currentTimeMillis()
                    )
                    onPageQaCaptured(snap, profile?.name ?: "Default Profile")
                    showPageQaDialog = true
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("browser_screen")
    ) {
        // 1. Multi-profile Tab Strip matching Page 9
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepForestSurface)
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(openTabs, key = { it.id }) { tabProfile ->
                val isActive = tabProfile.id == activeProfile?.id
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isActive) NeonGreenContainer else CardDarkSurface,
                    border = BorderStroke(
                        if (isActive) 1.3.dp else 1.dp,
                        if (isActive) NeonGreen else BorderEmerald
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clickable { onSelectTab(tabProfile.id) }
                        .testTag("browser_tab_${tabProfile.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${tabProfile.flagEmoji} ${tabProfile.name}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isActive) TextPrimary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable { onCloseTab(tabProfile.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cd_close_tab),
                                tint = if (isActive) NeonGreen else TextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
            item {
                Surface(
                    onClick = {
                        if (profiles.isEmpty()) onCreateQuickProfile() else showTabPickerDialog = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = CardDarkSurface,
                    border = BorderStroke(1.dp, BorderEmerald),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("browser_add_tab")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Open profile tab",
                            tint = NeonGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 2. Navigation Bar + Address Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepForestSurface)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onSendCommand("BACK", "") },
                modifier = Modifier.testTag("browser_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = { onSendCommand("FORWARD", "") },
                modifier = Modifier.testTag("browser_forward")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = stringResource(R.string.cd_forward),
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = { onSendCommand("RELOAD", "") },
                modifier = Modifier.testTag("browser_reload")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.cd_reload),
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF0A160E),
                border = BorderStroke(1.dp, BorderEmerald)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = NeonGreen,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    BasicTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = TextPrimary,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp
                        ),
                        cursorBrush = SolidColor(NeonGreen),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(
                            onGo = { onNavigateUrl(urlInput) }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("browser_url_input")
                    )
                }
            }

            IconButton(
                onClick = { showTabPickerDialog = true },
                modifier = Modifier.testTag("browser_tab_grid")
            ) {
                Icon(
                    imageVector = Icons.Default.GridView,
                    contentDescription = stringResource(R.string.cd_tab_grid),
                    tint = NeonGreen,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        // 3. Active Profile + Proxy Telemetry Strip with PAGE QA Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF061009))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (activeProfile != null) {
                    val proxyDesc = if (activeProfile.proxyRaw.isNotBlank()) {
                        "${activeProfile.proxyProtocol}://${activeProfile.proxyRaw}"
                    } else if (activeVpn != null) {
                        "VPN:${activeVpn.host}:${activeVpn.port}"
                    } else {
                        "Direct"
                    }
                    "${activeProfile.flagEmoji} ${activeProfile.name} | $proxyDesc | IP: ${activeProfile.lastIp}"
                } else {
                    "Direct Profile | IP: ${if (uiState.telemetry.internetOk) "Online" else "Offline"}"
                },
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = if (uiState.browserProxyActive) NeonGreen else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                onClick = { onSendCommand("PAGE_QA", "") },
                shape = RoundedCornerShape(16.dp),
                color = NeonGreenContainer,
                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.75f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("browser_page_qa_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = NeonGreen,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "PAGE QA",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonGreen
                    )
                }
            }
        }

        if (uiState.browserProxyError != null || webErrorBanner != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2B0F15))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = uiState.browserProxyError ?: webErrorBanner.orEmpty(),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = SignalRed,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (loadProgress in 1..99 || uiState.browserProxyBinding) {
            LinearProgressIndicator(
                progress = { if (uiState.browserProxyBinding) 0.35f else loadProgress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = NeonGreen,
                trackColor = Color.Transparent
            )
        }

        // 4. Real Android WebView Container (Proxy-bound + Cookie-isolated)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun onReceivedHttpAuthRequest(
                                view: WebView?,
                                handler: HttpAuthHandler?,
                                host: String?,
                                realm: String?
                            ) {
                                val prof = currentProfileState
                                if (prof != null && prof.proxyUser.isNotBlank()) {
                                    handler?.proceed(prof.proxyUser, prof.proxyPass)
                                } else {
                                    handler?.cancel()
                                }
                            }

                            override fun shouldInterceptRequest(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): WebResourceResponse? {
                                if (currentTrackerState) {
                                    val host = request?.url?.host?.lowercase().orEmpty()
                                    if (host.isNotBlank() && TRACKER_DOMAINS.any { host == it || host.endsWith(".$it") }) {
                                        onTrackerBlockedState()
                                        return WebResourceResponse(
                                            "text/plain",
                                            "UTF-8",
                                            ByteArrayInputStream(ByteArray(0))
                                        )
                                    }
                                }
                                return super.shouldInterceptRequest(view, request)
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                webErrorBanner = null
                                val prof = currentProfileState
                                val js = buildFingerprintInjectionJs(
                                    language = prof?.language ?: "en-US",
                                    timezone = prof?.timezone ?: "America/Chicago",
                                    canvasSeed = prof?.canvasSeed ?: "default",
                                    webRtcProtection = currentWebRtcState,
                                    canvasNoiseMode = currentCanvasState
                                )
                                view?.evaluateJavascript(js, null)
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val currentUrl = url ?: return
                                urlInput = currentUrl
                                val prof = currentProfileState
                                val js = buildFingerprintInjectionJs(
                                    language = prof?.language ?: "en-US",
                                    timezone = prof?.timezone ?: "America/Chicago",
                                    canvasSeed = prof?.canvasSeed ?: "default",
                                    webRtcProtection = currentWebRtcState,
                                    canvasNoiseMode = currentCanvasState
                                )
                                view?.evaluateJavascript(js, null)
                                onPageFinishedState(prof?.id, currentUrl)
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                super.onReceivedError(view, request, error)
                                if (request?.isForMainFrame == true) {
                                    val desc = error?.description?.toString().orEmpty()
                                    val prof = currentProfileState
                                    webErrorBanner = if (prof != null && prof.proxyHost.isNotBlank()) {
                                        "Proxy ${prof.proxyRaw} error ($desc) — blocked direct IP leak"
                                    } else {
                                        "Page load error: $desc"
                                    }
                                }
                            }
                        }
                        // Note: Do NOT call loadUrl() here! LaunchedEffect binds ProxyController +
                        // ProfileCookieVault first, then triggers loadUrl() with zero IP leak.
                        webViewRef = this
                    }
                },
                update = { wv ->
                    webViewRef = wv
                }
            )

            if (uiState.browserProxyBinding) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBlack.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = NeonGreen, strokeWidth = 2.5.dp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Binding profile proxy & cookie vault...",
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonGreen
                        )
                    }
                }
            }
        }

        // 5. Bottom Proxy Connected Status Strip + Instant Check IP button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF07160C))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Link,
                contentDescription = null,
                tint = if (uiState.browserProxyActive) NeonGreen else ElectricCyan,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = uiState.browserProxyStatus,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = if (uiState.browserProxyActive) NeonGreen else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                onClick = { onNavigateUrl("https://www.whatismyip.com") },
                shape = RoundedCornerShape(14.dp),
                color = CardDarkSurface,
                border = BorderStroke(1.dp, BorderEmerald),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("browser_check_ip_button")
            ) {
                Text(
                    text = "Check IP",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = ElectricCyan,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            StatusPill(
                text = when {
                    uiState.browserProxyBinding -> "BINDING"
                    uiState.browserProxyActive -> "PROXY ON"
                    uiState.telemetry.internetOk -> "DIRECT"
                    else -> "OFFLINE"
                },
                color = when {
                    uiState.browserProxyBinding -> AmberGold
                    uiState.browserProxyActive -> NeonGreen
                    uiState.telemetry.internetOk -> ElectricCyan
                    else -> SignalRed
                }
            )
        }
    }

    if (showPageQaDialog && uiState.activePageQa != null) {
        val qa = uiState.activePageQa
        AlertDialog(
            onDismissRequest = { showPageQaDialog = false },
            containerColor = DeepForestSurface,
            title = {
                Text("Page QA & Scroll Inspector", color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = qa.title.ifBlank { qa.url },
                        style = MaterialTheme.typography.titleSmall,
                        color = NeonGreen
                    )
                    Text(
                        text = qa.url,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.5.sp,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Proxy route: ${uiState.browserProxyStatus}", color = NeonGreen, style = MaterialTheme.typography.bodySmall)
                    Text("Words parsed: ${qa.wordCount}", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                    Text("Links detected: ${qa.linksCount}", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                    Text("Images detected: ${qa.imagesCount}", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                    Text("Forms detected: ${qa.formsCount}", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                    Text("Cookies in profile vault: ${qa.cookiesCount}", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                    Text("Trackers blocked: ${qa.blockedTrackers}", color = ElectricCyan, style = MaterialTheme.typography.bodySmall)
                    Text("Scroll height: ${qa.scrollHeight}px", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    NeonOutlinedButton(
                        text = "Run Scroll QA Test",
                        icon = Icons.Default.SwapVert,
                        borderColor = NeonGreen,
                        contentColor = NeonGreen,
                        onClick = {
                            onSendCommand("SCROLL_QA", "")
                            showPageQaDialog = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "btn_run_scroll_qa"
                    )
                }
            },
            confirmButton = {
                NeonPrimaryButton(
                    text = "Done",
                    onClick = { showPageQaDialog = false }
                )
            }
        )
    }

    if (showTabPickerDialog) {
        AlertDialog(
            onDismissRequest = { showTabPickerDialog = false },
            containerColor = DeepForestSurface,
            title = { Text("Open Profile Tab", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (profiles.isEmpty()) {
                        Text("No profiles created yet.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        NeonPrimaryButton(
                            text = "Create First Profile",
                            onClick = {
                                onCreateQuickProfile()
                                showTabPickerDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        profiles.take(12).forEach { p ->
                            val proxyNote = if (p.proxyRaw.isNotBlank()) " • ${p.proxyProtocol}://${p.proxyRaw}" else " • Direct"
                            NeonOutlinedButton(
                                text = "${p.flagEmoji} ${p.name}$proxyNote",
                                onClick = {
                                    onOpenProfileTab(p)
                                    showTabPickerDialog = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTabPickerDialog = false }) {
                    Text("Close", color = NeonGreen)
                }
            }
        )
    }
}
