package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BrowserProfileEntity
import com.example.data.ProfileCatalog
import com.example.data.ProxyStatus
import com.example.ui.components.GlowCard
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BlueAccent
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
fun PrivacyScreen(
    uiState: BidnexUiState,
    profiles: List<BrowserProfileEntity>,
    onSelectProfile: (Long) -> Unit,
    onSetWebRtc: (Boolean) -> Unit,
    onSetTracker: (Boolean) -> Unit,
    onSetCanvasNoise: (Boolean) -> Unit,
    onSetAdsCount: (Boolean) -> Unit,
    onRunFingerprintTest: (BrowserProfileEntity) -> Unit,
    onRandomizeFingerprint: (BrowserProfileEntity) -> Unit,
    onClearCookies: (BrowserProfileEntity) -> Unit
) {
    val activeProfile = remember(uiState.selectedPrivacyProfileId, profiles) {
        profiles.firstOrNull { it.id == uiState.selectedPrivacyProfileId }
            ?: profiles.firstOrNull()
            ?: ProfileCatalog.createRandomProfile(index = 1, customName = "Default Profile")
    }

    val score = uiState.securityScore
    val protectionLabel = when {
        score >= 85 -> "High Protection"
        score >= 65 -> "Medium Protection"
        else -> "Basic Protection"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("privacy_screen_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Profile selector strip
        if (profiles.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(profiles, key = { it.id }) { p ->
                        val selected = p.id == activeProfile.id
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (selected) NeonGreenContainer else CardDarkSurface,
                            border = BorderStroke(1.dp, if (selected) NeonGreen else BorderEmerald),
                            modifier = Modifier
                                .clickable { onSelectProfile(p.id) }
                                .testTag("privacy_profile_chip_${p.id}")
                        ) {
                            Text(
                                text = "${p.flagEmoji} ${p.name}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) NeonGreen else TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Security Score Radial Gauge + Protection Toggles matching Page 11 Screen 5
        item {
            GlowCard(highlighted = true, contentPadding = PaddingValues(16.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier.size(136.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 11.dp.toPx()
                            val inset = strokeWidth / 2f
                            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                            drawArc(
                                color = BorderEmerald,
                                startAngle = 140f,
                                sweepAngle = 260f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = NeonGreen,
                                startAngle = 140f,
                                sweepAngle = 260f * (score / 100f),
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = NeonGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Security Score",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "$score/100",
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary
                            )
                        }
                    }
                    StatusPill(text = protectionLabel, showDot = true)
                }

                Spacer(modifier = Modifier.height(14.dp))
                PrivacyToggleRow(
                    title = "WebRTC Protection",
                    subtitle = "Prevent real IP leak hints in browser QA",
                    checked = uiState.webRtcProtection,
                    onCheckedChange = onSetWebRtc
                )
                PrivacyToggleRow(
                    title = "Tracker Protection",
                    subtitle = "Block common tracking scripts & analytics",
                    checked = uiState.trackerProtection,
                    onCheckedChange = onSetTracker
                )
                PrivacyToggleRow(
                    title = "Canvas Noise Mode",
                    subtitle = "Consistent profile seed (${activeProfile.canvasSeed})",
                    checked = uiState.canvasNoiseMode,
                    onCheckedChange = onSetCanvasNoise
                )
                PrivacyToggleRow(
                    title = "Ads Count Mode",
                    subtitle = "Inspect page ad visibility & layout behavior",
                    checked = uiState.adsCountMode,
                    onCheckedChange = onSetAdsCount
                )

                Spacer(modifier = Modifier.height(10.dp))
                NeonPrimaryButton(
                    text = if (uiState.isTestingFingerprint) "TESTING FINGERPRINT..." else "TEST FINGERPRINT",
                    icon = Icons.Default.PlayArrow,
                    enabled = !uiState.isTestingFingerprint,
                    onClick = { onRunFingerprintTest(activeProfile) },
                    modifier = Modifier.fillMaxWidth(),
                    testTagName = "btn_test_fingerprint"
                )

                if (uiState.isTestingFingerprint) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = NeonGreen,
                            strokeWidth = 2.dp
                        )
                        Text("Verifying live headers & IP...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                } else if (uiState.fingerprintResult != null) {
                    val res = uiState.fingerprintResult
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF07130B),
                        border = BorderStroke(1.dp, if (res.success) NeonGreen else AmberGold)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = res.note,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (res.success) NeonGreen else AmberGold
                            )
                            Text(
                                text = "Exit IP: ${res.publicIp} • ${res.latencyMs}ms",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = "Route: ${res.proxyRoute}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.5.sp,
                                color = ElectricCyan
                            )
                            Text(
                                text = "Echoed Language: ${res.echoedLanguage}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.5.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // DEVICE FINGERPRINT 9-Row Card matching Page 8
        item {
            SectionHeader(title = "DEVICE FINGERPRINT", icon = Icons.Default.Fingerprint)
            Spacer(modifier = Modifier.height(6.dp))
            GlowCard(highlighted = true, contentPadding = PaddingValues(14.dp)) {
                FingerprintDetailRow(
                    icon = Icons.Default.PhoneAndroid,
                    iconTint = BlueAccent,
                    label = "Device model (profile)",
                    value = "${activeProfile.deviceModel} • Android ${activeProfile.androidVersion} • ${activeProfile.ramGb}GB RAM"
                )
                FingerprintDivider()
                FingerprintDetailRow(
                    icon = Icons.Default.Router,
                    iconTint = VioletAccent,
                    label = "MAC Address (display identity)",
                    value = activeProfile.macDisplayId,
                    note = "Android app does not change the phone's real MAC address, it is the device's actual identity.",
                    monospaceValue = true
                )
                FingerprintDivider()
                FingerprintDetailRow(
                    icon = Icons.Default.Web,
                    iconTint = NeonGreen,
                    label = "User-Agent (browser identity)",
                    value = activeProfile.userAgent,
                    monospaceValue = true
                )
                FingerprintDivider()
                FingerprintDetailRow(
                    icon = Icons.Default.AspectRatio,
                    iconTint = VioletAccent,
                    label = "Screen (profile setting)",
                    value = activeProfile.screenResolution,
                    note = "This is the profile's screen setting. Android WebView may not change the real device screen size."
                )
                FingerprintDivider()
                FingerprintDetailRow(
                    icon = Icons.Default.Language,
                    iconTint = AmberGold,
                    label = "Language",
                    value = activeProfile.language,
                    note = "The page's language (JS level) will be shown as this."
                )
                FingerprintDivider()
                FingerprintDetailRow(
                    icon = Icons.Default.Schedule,
                    iconTint = ElectricCyan,
                    label = "Timezone",
                    value = activeProfile.timezone,
                    note = "The page's timezone (JS level). The device system timezone does not change."
                )
                FingerprintDivider()
                FingerprintDetailRow(
                    icon = Icons.Default.Brush,
                    iconTint = NeonGreen,
                    label = "Canvas",
                    value = if (uiState.canvasNoiseMode) "Noise mode (${activeProfile.canvasSeed})" else "Standard WebView",
                    note = "Android WebView does not change canvas engine level. Noise mode keeps a consistent profile identity, not a guarantee."
                )
                FingerprintDivider()
                FingerprintDetailRow(
                    icon = Icons.Default.LocationOn,
                    iconTint = SignalRed,
                    label = "Country / Proxy",
                    value = "${activeProfile.flagEmoji} ${activeProfile.countryName} • ${activeProfile.proxyRaw.ifBlank { "Direct Connection" }}",
                    note = "Last IP: ${activeProfile.lastIp} (${activeProfile.countryCode}) • ${activeProfile.proxyStatus}",
                    highlightNote = activeProfile.proxyStatus == ProxyStatus.LIVE
                )
                FingerprintDivider()
                FingerprintDetailRow(
                    icon = Icons.Default.Cookie,
                    iconTint = AmberGold,
                    label = "Cookies is profile me",
                    value = "${activeProfile.cookiesCount} cookies, separate vault"
                )
            }
        }

        // RANDOMIZE / SETTINGS section matching bottom of Page 8
        item {
            SectionHeader(title = "RANDOMIZE / SETTINGS", icon = Icons.Default.Settings)
            Spacer(modifier = Modifier.height(6.dp))
            GlowCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeonPrimaryButton(
                        text = "Randomize ID",
                        icon = Icons.Default.Casino,
                        enabled = profiles.isNotEmpty(),
                        onClick = { onRandomizeFingerprint(activeProfile) },
                        modifier = Modifier.weight(1f),
                        testTagName = "btn_randomize_fingerprint"
                    )
                    NeonOutlinedButton(
                        text = "Clear Cookies",
                        icon = Icons.Default.DeleteSweep,
                        borderColor = AmberGold.copy(alpha = 0.6f),
                        contentColor = AmberGold,
                        enabled = profiles.isNotEmpty(),
                        onClick = { onClearCookies(activeProfile) },
                        modifier = Modifier.weight(1f),
                        testTagName = "btn_clear_cookies"
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivacyToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnNeonGreen,
                checkedTrackColor = NeonGreen,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = Color(0xFF142419)
            )
        )
    }
}

@Composable
private fun FingerprintDetailRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    note: String? = null,
    monospaceValue: Boolean = false,
    highlightNote: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.14f))
                .border(1.dp, iconTint.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontFamily = if (monospaceValue) JetBrainsMonoFontFamily else MaterialTheme.typography.titleSmall.fontFamily,
                fontSize = if (monospaceValue) 11.5.sp else 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                lineHeight = 17.sp
            )
            if (!note.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 10.5.sp,
                    color = if (highlightNote) NeonGreen else TextMuted,
                    lineHeight = 14.sp
                )
            }
        }
    }
}

@Composable
private fun FingerprintDivider() {
    HorizontalDivider(
        color = BorderEmerald.copy(alpha = 0.55f),
        thickness = 1.dp,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}
