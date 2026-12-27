package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.CardDarkSurface
import com.example.ui.theme.DeepForestSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenContainer
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.BidnexUiState
import com.example.viewmodel.PageQaSnapshot
import org.json.JSONObject

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
    uiState: BidnexUiState,
    profiles: List<BrowserProfileEntity>,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
    onOpenProfileTab: (BrowserProfileEntity) -> Unit,
    onCreateQuickProfile: () -> Unit,
    onNavigateUrl: (String) -> Unit,
    onSendCommand: (String, String) -> Unit,
    onPageFinished: (Long?, String, Int) -> Unit,
    onPageQaCaptured: (PageQaSnapshot, String) -> Unit
) {
    val openTabs = remember(uiState.openTabProfileIds, profiles) {
        val mapped = uiState.openTabProfileIds.mapNotNull { id -> profiles.firstOrNull { it.id == id } }
        if (mapped.isNotEmpty()) mapped else profiles.take(3)
    }
    val activeProfile = remember(uiState.activeTabProfileId, openTabs) {
        openTabs.firstOrNull { it.id == uiState.activeTabProfileId } ?: openTabs.firstOrNull()
    }
    val activeUrl = activeProfile?.let { uiState.tabUrls[it.id] ?: it.targetUrl }
        ?: uiState.globalTargetUrl

    var urlInput by remember(activeUrl) { mutableStateOf(activeUrl) }
    var loadProgress by remember { mutableIntStateOf(100) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var showPageQaDialog by remember { mutableStateOf(false) }
    var showTabPickerDialog by remember { mutableStateOf(false) }

    // Apply User-Agent and load URL when switching active profile
    LaunchedEffect(activeProfile?.id, activeProfile?.userAgent) {
        val wv = webViewRef ?: return@LaunchedEffect
        activeProfile?.let { profile ->
            wv.settings.userAgentString = profile.userAgent
            val desiredUrl = uiState.tabUrls[profile.id] ?: profile.targetUrl
            if (wv.url != desiredUrl && desiredUrl.isNotBlank()) {
                wv.loadUrl(desiredUrl)
            }
        }
    }

    // Handle explicit browser commands
    LaunchedEffect(uiState.browserCommand?.id) {
        val cmd = uiState.browserCommand ?: return@LaunchedEffect
        val wv = webViewRef ?: return@LaunchedEffect
        when (cmd.action) {
            "BACK" -> if (wv.canGoBack()) wv.goBack()
            "FORWARD" -> if (wv.canGoForward()) wv.goForward()
            "RELOAD" -> wv.reload()
            "LOAD_URL" -> if (cmd.payload.isNotBlank()) wv.loadUrl(cmd.payload)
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
                        checkedAt = System.currentTimeMillis()
                    )
                    onPageQaCaptured(snap, activeProfile?.name ?: "Default Profile")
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

            // SSL Lock + URL input pill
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
                    "${activeProfile.flagEmoji} ${activeProfile.name} | Proxy: ${
                        activeProfile.proxyRaw.ifBlank { "Direct" }
                    } | IP: ${activeProfile.lastIp}"
                } else {
                    "Direct Profile | IP: ${if (uiState.telemetry.internetOk) "Online" else "Offline"}"
                },
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = TextSecondary,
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

        if (loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = NeonGreen,
                trackColor = Color.Transparent
            )
        }

        // 4. Real Android WebView Container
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
                        activeProfile?.let { settings.userAgentString = it.userAgent }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val currentUrl = url ?: return
                                urlInput = currentUrl
                                // Apply JS-level language/timezone profile hints
                                val lang = activeProfile?.language ?: "en-US"
                                val seed = activeProfile?.canvasSeed ?: "default"
                                view?.evaluateJavascript(
                                    """
                                    (function(){
                                        try {
                                            Object.defineProperty(navigator, 'language', { get: function(){ return '$lang'; }, configurable: true });
                                            window.__bidnexCanvasSeed = '$seed';
                                        } catch(e) {}
                                    })();
                                    """.trimIndent(),
                                    null
                                )
                                val cookies = runCatching {
                                    CookieManager.getInstance().getCookie(currentUrl).orEmpty()
                                }.getOrDefault("")
                                val count = if (cookies.isBlank()) 0 else cookies.split(";").count { it.isNotBlank() }
                                onPageFinished(activeProfile?.id, currentUrl, count)
                            }
                        }
                        loadUrl(activeUrl)
                        webViewRef = this
                    }
                },
                update = { wv ->
                    webViewRef = wv
                }
            )
        }

        // 5. Bottom Proxy Connected Status Strip matching Page 9
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF07160C))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Link,
                contentDescription = null,
                tint = NeonGreen,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (activeProfile != null && activeProfile.proxyRaw.isNotBlank()) {
                    "Proxy Connected: ${activeProfile.proxyRaw} | IP: ${activeProfile.lastIp} (${activeProfile.countryCode})"
                } else {
                    "Direct Route: ${uiState.telemetry.networkType} | Profile: ${activeProfile?.name ?: "Default"}"
                },
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = if (uiState.telemetry.internetOk) "ONLINE" else "OFFLINE",
                color = if (uiState.telemetry.internetOk) NeonGreen else Color(0xFFFF4D5E)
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
                    Text("Words parsed: ${qa.wordCount}", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                    Text("Links detected: ${qa.linksCount}", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                    Text("Images detected: ${qa.imagesCount}", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                    Text("Forms detected: ${qa.formsCount}", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                    Text("Cookies in vault: ${qa.cookiesCount}", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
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
                            NeonOutlinedButton(
                                text = "${p.flagEmoji} ${p.name} • ${p.deviceModel}",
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
