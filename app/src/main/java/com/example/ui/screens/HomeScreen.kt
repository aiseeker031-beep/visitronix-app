package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BrowserProfileEntity
import com.example.data.ProxyStatus
import com.example.data.QaReportEntity
import com.example.ui.components.BidnexLogoBadge
import com.example.ui.components.GlowCard
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.CardDarkSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenContainer
import com.example.ui.theme.OnNeonGreen
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import com.example.viewmodel.BidnexUiState

@Composable
fun HomeScreen(
    uiState: BidnexUiState,
    profiles: List<BrowserProfileEntity>,
    reports: List<QaReportEntity>,
    onRefreshTelemetry: () -> Unit,
    onStartAll: () -> Unit,
    onPauseLoad: () -> Unit,
    onStopAll: () -> Unit,
    onOpenVpn: () -> Unit,
    onOpenAutoEngine: () -> Unit,
    onOpenAutomation: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenMaxPlanDialog: () -> Unit,
    onOpenReportsDialog: () -> Unit
) {
    val proxyCount = profiles.count { it.proxyHost.isNotBlank() }
    val proxyLiveCount = profiles.count { it.proxyStatus == ProxyStatus.LIVE }
    val proxyDeadCount = profiles.count { it.proxyStatus == ProxyStatus.DEAD }
    val cookiesTotal = profiles.sumOf { it.cookiesCount }
    val autoTargetsOn = profiles.count { it.autoEnabled }
    val telemetry = uiState.telemetry

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Card matching Page 1/11
        item {
            GlowCard(
                highlighted = true,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BidnexLogoBadge(size = 46.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BIDNEX V6.6",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = stringResource(R.string.hero_plan_active),
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        onClick = onOpenMaxPlanDialog,
                        shape = RoundedCornerShape(20.dp),
                        color = NeonGreen,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 32.dp)
                            .testTag("hero_max_badge")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.hero_badge_max),
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                color = OnNeonGreen
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.hero_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    lineHeight = 17.sp
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroMiniStatTile(
                        icon = Icons.Default.Group,
                        value = profiles.size.toString(),
                        label = "Profiles",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenProfiles
                    )
                    HeroMiniStatTile(
                        icon = Icons.Default.Public,
                        value = proxyCount.toString(),
                        label = "Proxy wale",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenProfiles
                    )
                    HeroMiniStatTile(
                        icon = Icons.Default.VerifiedUser,
                        value = "v6.6.0",
                        label = "Version",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenMaxPlanDialog
                    )
                }
            }
        }

        // 6-Tile Live Stats Grid (2x3)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardStatTile(
                        icon = Icons.Default.Group,
                        iconTint = NeonGreen,
                        value = profiles.size.toString(),
                        label = "Profiles",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenProfiles
                    )
                    DashboardStatTile(
                        icon = Icons.Default.Public,
                        iconTint = ElectricCyan,
                        value = proxyLiveCount.toString(),
                        label = "Proxy LIVE",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenProfiles
                    )
                    DashboardStatTile(
                        icon = Icons.Default.CloudOff,
                        iconTint = SignalRed,
                        value = proxyDeadCount.toString(),
                        label = "Proxy DEAD",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenProfiles
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardStatTile(
                        icon = Icons.Default.Cookie,
                        iconTint = AmberGold,
                        value = cookiesTotal.toString(),
                        label = "Cookies saved",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenProfiles
                    )
                    DashboardStatTile(
                        icon = Icons.Default.WorkspacePremium,
                        iconTint = VioletAccent,
                        value = autoTargetsOn.toString(),
                        label = "Auto targets ON",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenAutoEngine
                    )
                    DashboardStatTile(
                        icon = Icons.Default.Description,
                        iconTint = NeonGreen,
                        value = reports.size.toString(),
                        label = "Test reports",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenReportsDialog
                    )
                }
            }
        }

        // Live Monitor — Phone System (asli)
        item {
            GlowCard(
                highlighted = false,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MonitorHeart,
                        contentDescription = null,
                        tint = NeonGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.live_monitor_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(
                        onClick = onRefreshTelemetry,
                        modifier = Modifier.testTag("refresh_telemetry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh_monitor),
                            tint = NeonGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${telemetry.ramSummary} • ${telemetry.cpuStatusText} • ${
                        if (telemetry.internetOk) "Internet OK (${telemetry.networkType})" else "Offline"
                    }",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = NeonGreen.copy(alpha = 0.92f)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Tabs: ${uiState.openTabProfileIds.size} • Profiles: ${profiles.size} • Plan MAX • ${telemetry.deviceModel} (Android ${telemetry.androidRelease})",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.5.sp,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeonPrimaryButton(
                        text = stringResource(R.string.action_start_all),
                        icon = Icons.Default.PlayArrow,
                        onClick = onStartAll,
                        modifier = Modifier.weight(1.1f),
                        testTagName = "home_start_all_button"
                    )
                    NeonOutlinedButton(
                        text = if (uiState.autoEnginePaused || uiState.qaPaused) "RESUME" else "PAUSE",
                        icon = Icons.Default.Pause,
                        onClick = onPauseLoad,
                        modifier = Modifier.weight(1f),
                        testTagName = "home_pause_button"
                    )
                    NeonOutlinedButton(
                        text = "STOP ALL",
                        icon = Icons.Default.Stop,
                        onClick = onStopAll,
                        borderColor = SignalRed.copy(alpha = 0.55f),
                        contentColor = SignalRed,
                        modifier = Modifier.weight(1f),
                        testTagName = "home_stop_all_button"
                    )
                }
            }
        }

        // Quick Access Tools Row (VPN Center, Monitor, Ad QA)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickShortcutCard(
                    icon = Icons.Default.VpnLock,
                    label = stringResource(R.string.quick_vpn_center),
                    modifier = Modifier.weight(1f),
                    testTagName = "quick_vpn_center",
                    onClick = onOpenVpn
                )
                QuickShortcutCard(
                    icon = Icons.Default.Memory,
                    label = stringResource(R.string.quick_monitor),
                    modifier = Modifier.weight(1f),
                    testTagName = "quick_monitor",
                    onClick = onOpenAutoEngine
                )
                QuickShortcutCard(
                    icon = Icons.Default.SmartToy,
                    label = stringResource(R.string.quick_ad_qa),
                    modifier = Modifier.weight(1f),
                    testTagName = "quick_ad_qa",
                    onClick = onOpenAutomation
                )
            }
        }

        // Active Run Banner or Recent Reports Summary
        item {
            SectionHeader(
                title = "RECENT QA ACTIVITY",
                icon = Icons.Default.Security,
                trailing = {
                    StatusPill(
                        text = if (uiState.qaRunning || uiState.autoEngineRunning) "LIVE" else "${reports.size} LOGS",
                        showDot = uiState.qaRunning || uiState.autoEngineRunning
                    )
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (reports.isEmpty()) {
                GlowCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = "No QA checks run yet. Tap START ALL or open Automation to run real website checks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            } else {
                GlowCard(contentPadding = PaddingValues(12.dp)) {
                    reports.take(3).forEachIndexed { idx, rep ->
                        if (idx > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF07120B))
                                .clickable { onOpenReportsDialog() }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${rep.profileName} • ${rep.modeName.replace("_", " ")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = rep.summary,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.5.sp,
                                    color = if (rep.passed) NeonGreen else SignalRed,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusPill(
                                text = if (rep.passed) "HTTP ${rep.httpStatus}" else "ERR",
                                color = if (rep.passed) NeonGreen else SignalRed,
                                containerColor = if (rep.passed) NeonGreenContainer else Color(0xFF2B0F15)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMiniStatTile(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 68.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF07130B),
        border = BorderStroke(1.dp, BorderEmerald)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NeonGreen,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = TextPrimary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 10.sp,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DashboardStatTile(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 82.dp),
        shape = RoundedCornerShape(14.dp),
        color = CardDarkSurface,
        border = BorderStroke(1.dp, BorderEmerald)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = TextPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 10.5.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickShortcutCard(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    testTagName: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .testTag(testTagName),
        shape = RoundedCornerShape(12.dp),
        color = CardDarkSurface,
        border = BorderStroke(1.dp, BorderEmerald)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NeonGreen,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
