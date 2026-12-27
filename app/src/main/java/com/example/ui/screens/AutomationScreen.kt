package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.HttpAuthHandler
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.AutomationMode
import com.example.ui.components.GlowCard
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.NeonSliderRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.BorderEmeraldBright
import com.example.ui.theme.CardDarkSurface
import com.example.ui.theme.CardElevatedSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenContainer
import com.example.ui.theme.SignalRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.BidnexUiState
import kotlin.math.roundToInt

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AutomationScreen(
    uiState: BidnexUiState,
    onUpdateTargetUrl: (String) -> Unit,
    onSelectMode: (AutomationMode) -> Unit,
    onSetConcurrent: (Int) -> Unit,
    onSetTimeout: (Int) -> Unit,
    onSetRetry: (Int) -> Unit,
    onSetScheduleInterval: (Int) -> Unit,
    onSetRounds: (Int) -> Unit,
    onSetRoundInterval: (Int) -> Unit,
    onStartQaCycle: () -> Unit,
    onStopQaCycle: () -> Unit,
    onOpenAutoEngine: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("automation_screen_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Target URL Bar + Auto Engine jump
        item {
            GlowCard(contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.globalTargetUrl,
                        onValueChange = onUpdateTargetUrl,
                        label = { Text("Target Website URL") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonGreen,
                            unfocusedBorderColor = BorderEmerald,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedLabelColor = NeonGreen,
                            unfocusedLabelColor = TextSecondary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("automation_target_url_input")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                NeonOutlinedButton(
                    text = "Open BIDNEX Auto Engine (Batch Queue)",
                    icon = Icons.Default.Layers,
                    borderColor = NeonGreen.copy(alpha = 0.55f),
                    contentColor = NeonGreen,
                    onClick = onOpenAutoEngine,
                    modifier = Modifier.fillMaxWidth(),
                    testTagName = "automation_open_auto_engine"
                )
            }
        }

        // MODE CHUNO Section matching Pages 3, 4, 6
        item {
            SectionHeader(
                title = "MODE CHUNO",
                icon = Icons.Default.Layers,
                trailing = {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CardDarkSurface,
                        border = BorderStroke(1.dp, BorderEmerald)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = NeonGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Website QA Tools",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            )
        }

        items(AutomationMode.entries) { mode ->
            val selected = mode == uiState.selectedMode
            AutomationModeRow(
                mode = mode,
                icon = modeIcon(mode),
                selected = selected,
                onClick = { onSelectMode(mode) }
            )
        }

        // TIMING + TABS SETTING matching Pages 3, 4, 6
        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionHeader(title = "TIMING + TABS SETTING", icon = Icons.Default.Tune)
            Spacer(modifier = Modifier.height(6.dp))
            GlowCard(contentPadding = PaddingValues(14.dp)) {
                NeonSliderRow(
                    label = "Ek saath tabs/checks",
                    value = uiState.concurrentChecks,
                    valueText = uiState.concurrentChecks.toString(),
                    range = 1..10,
                    onValueChange = onSetConcurrent,
                    icon = Icons.Default.Layers,
                    testTagName = "slider_concurrent"
                )
                NeonSliderRow(
                    label = "Page timeout (second)",
                    value = uiState.pageTimeoutSec,
                    valueText = uiState.pageTimeoutSec.toString(),
                    range = 5..60,
                    onValueChange = onSetTimeout,
                    icon = Icons.Default.Timer,
                    testTagName = "slider_timeout"
                )
                NeonSliderRow(
                    label = "Fail par retry",
                    value = uiState.failRetry,
                    valueText = uiState.failRetry.toString(),
                    range = 0..5,
                    onValueChange = onSetRetry,
                    icon = Icons.Default.Refresh,
                    testTagName = "slider_retry"
                )
                NeonSliderRow(
                    label = "Schedule interval (minute)",
                    value = uiState.scheduleIntervalMin,
                    valueText = uiState.scheduleIntervalMin.toString(),
                    range = 1..60,
                    onValueChange = onSetScheduleInterval,
                    icon = Icons.Default.EventRepeat,
                    testTagName = "slider_schedule_interval"
                )
            }
        }

        // ROUNDS + INTERVAL matching Page 5
        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionHeader(title = "ROUNDS + INTERVAL", icon = Icons.Default.Settings)
            Spacer(modifier = Modifier.height(6.dp))
            GlowCard(contentPadding = PaddingValues(14.dp)) {
                NeonSliderRow(
                    label = "Rounds (max 20)",
                    value = uiState.qaRounds,
                    valueText = uiState.qaRounds.toString(),
                    range = 1..20,
                    onValueChange = onSetRounds,
                    icon = Icons.Default.Layers,
                    testTagName = "slider_qa_rounds"
                )
                NeonSliderRow(
                    label = "Round ke beech interval (minute)",
                    value = uiState.qaRoundIntervalMin,
                    valueText = "${uiState.qaRoundIntervalMin} min",
                    range = 0..30,
                    onValueChange = onSetRoundInterval,
                    icon = Icons.Default.Schedule,
                    testTagName = "slider_round_interval"
                )
            }
        }

        // QA CYCLE START / STOP Buttons + Live Banner matching Page 5
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeonPrimaryButton(
                    text = if (uiState.qaRunning) "RUNNING..." else "QA CYCLE START",
                    icon = Icons.Default.PlayArrow,
                    enabled = !uiState.qaRunning,
                    onClick = onStartQaCycle,
                    modifier = Modifier.weight(1.35f),
                    testTagName = "btn_qa_cycle_start"
                )
                NeonOutlinedButton(
                    text = "STOP",
                    icon = Icons.Default.Stop,
                    borderColor = SignalRed.copy(alpha = 0.7f),
                    contentColor = SignalRed,
                    containerColor = Color(0xFF1A0A0D),
                    onClick = onStopQaCycle,
                    modifier = Modifier.weight(1f),
                    testTagName = "btn_qa_cycle_stop"
                )
            }
        }

        item {
            GlowCard(
                highlighted = uiState.qaRunning,
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = NeonGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.qaRunning || uiState.qaCurrentRound > 0) {
                            "Live: Round ${uiState.qaCurrentRound}/${uiState.qaRounds} • Profile ${uiState.qaCurrentProfileIndex}/${uiState.qaTotalProfilesInRun.coerceAtLeast(1)} • ${uiState.qaActiveProfileLabel}"
                        } else {
                            "Ready: ${uiState.selectedMode.badge} • ${uiState.qaRounds} rounds configured"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    StatusPill(
                        text = if (uiState.qaRunning) "LIVE" else "IDLE",
                        showDot = uiState.qaRunning
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LinearProgressIndicator(
                        progress = { uiState.qaProgress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = NeonGreen,
                        trackColor = BorderEmerald
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${(uiState.qaProgress * 100f).roundToInt()}%",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonGreen
                    )
                }
            }
        }

        // LIVE QA PAGE section matching Page 5
        item {
            SectionHeader(title = "LIVE QA PAGE", icon = Icons.Default.Computer)
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(CardDarkSurface, Color(0xFF06160B))
                        )
                    )
                    .border(1.2.dp, BorderEmeraldBright.copy(alpha = 0.65f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    uiState.qaRunning && uiState.selectedMode == AutomationMode.BROWSER_QA && uiState.qaLivePreviewUrl.isNotBlank() -> {
                        val previewProfile = uiState.qaActiveProfileForPreview
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    previewProfile?.let { settings.userAgentString = it.userAgent }
                                    webViewClient = object : WebViewClient() {
                                        override fun onReceivedHttpAuthRequest(
                                            view: WebView?,
                                            handler: HttpAuthHandler?,
                                            host: String?,
                                            realm: String?
                                        ) {
                                            if (previewProfile != null && previewProfile.proxyUser.isNotBlank()) {
                                                handler?.proceed(previewProfile.proxyUser, previewProfile.proxyPass)
                                            } else {
                                                handler?.cancel()
                                            }
                                        }

                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            super.onPageFinished(view, url)
                                            view?.evaluateJavascript(
                                                "window.scrollTo({top: document.body.scrollHeight * 0.5, behavior:'smooth'});",
                                                null
                                            )
                                        }
                                    }
                                    loadUrl(uiState.qaLivePreviewUrl)
                                }
                            },
                            update = { wv ->
                                previewProfile?.let { wv.settings.userAgentString = it.userAgent }
                                if (wv.url != uiState.qaLivePreviewUrl) {
                                    wv.loadUrl(uiState.qaLivePreviewUrl)
                                }
                            }
                        )
                    }
                    uiState.qaLatestReport != null -> {
                        val rep = uiState.qaLatestReport
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = rep.pageTitle.ifBlank { rep.targetUrl },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    text = if (rep.passed) "HTTP ${rep.httpStatus}" else "FAIL",
                                    color = if (rep.passed) NeonGreen else SignalRed
                                )
                            }
                            Text(
                                text = rep.targetUrl,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = rep.summary,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.5.sp,
                                color = NeonGreen
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Latency: ${rep.responseTimeMs}ms • DNS: ${rep.dnsResolvedIp.ifBlank { "Resolved" }} • SSL: ${if (rep.sslValid) "Valid TLS" else "Checked"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "Links: ${rep.totalLinks} (Broken: ${rep.brokenLinks}) • Images: ${rep.imageCount} • Forms: ${rep.formsCount} • Words: ${rep.wordCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    else -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Web,
                                contentDescription = null,
                                tint = NeonGreen,
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "QA run ke dauran yahan live page dikhega.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AutomationModeRow(
    mode: AutomationMode,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) CardElevatedSurface else CardDarkSurface,
        border = BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) NeonGreen else BorderEmerald
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("automation_mode_${mode.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Custom neon radio indicator
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .border(2.dp, if (selected) NeonGreen else TextSecondary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(NeonGreen)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) NeonGreenContainer else Color(0xFF0A170E))
                    .border(1.dp, if (selected) NeonGreen.copy(alpha = 0.6f) else BorderEmerald, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) NeonGreen else TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mode.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = mode.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = mode.badge,
                color = if (selected) NeonGreen else TextSecondary,
                containerColor = if (selected) NeonGreenContainer else Color(0xFF08140C)
            )
        }
    }
}

private fun modeIcon(mode: AutomationMode): ImageVector = when (mode) {
    AutomationMode.QUICK_CHECK -> Icons.Default.Bolt
    AutomationMode.DEEP_READER -> Icons.AutoMirrored.Filled.MenuBook
    AutomationMode.BROWSER_QA -> Icons.Default.Web
    AutomationMode.LINK_CHECKER -> Icons.Default.Link
    AutomationMode.FORM_TESTER -> Icons.Default.Checklist
    AutomationMode.WORKFLOW -> Icons.Default.AccountTree
    AutomationMode.SCHEDULED_MONITOR -> Icons.Default.EventRepeat
}
