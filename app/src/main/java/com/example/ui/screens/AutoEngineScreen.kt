package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BrowserProfileEntity
import com.example.ui.components.GlowCard
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.CardDarkSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.OnNeonGreen
import com.example.ui.theme.SignalRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.BidnexUiState
import com.example.viewmodel.LiveProfileCardStatus

@Composable
fun AutoEngineScreen(
    uiState: BidnexUiState,
    profiles: List<BrowserProfileEntity>,
    onBack: () -> Unit,
    onToggleEnabled: (BrowserProfileEntity, Boolean) -> Unit,
    onToggleSelected: (BrowserProfileEntity, Boolean) -> Unit,
    onSetConcurrency: (Int) -> Unit,
    onStartAll: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onCreateProfilesQuick: () -> Unit
) {
    BackHandler { onBack() }

    var concurrencyMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("auto_engine_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (profiles.isEmpty()) {
            item {
                GlowCard(highlighted = true) {
                    Text(
                        text = "No profiles configured yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Generate sample browser profiles to test the live BIDNEX Auto Engine queue.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    NeonPrimaryButton(
                        text = "Quick-Create 6 Profiles",
                        onClick = onCreateProfilesQuick,
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "auto_engine_quick_create"
                    )
                }
            }
        } else {
            items(profiles, key = { it.id }) { profile ->
                AutoEngineProfileRow(
                    profile = profile,
                    onToggleEnabled = { onToggleEnabled(profile, it) },
                    onToggleSelected = { onToggleSelected(profile, it) }
                )
            }
        }

        // SETTINGS Section matching Page 7
        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionHeader(title = "SETTINGS", icon = Icons.Default.Settings)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Ek saath kitne (RAM ke hisaab se)",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardDarkSurface,
                    border = BorderStroke(1.dp, BorderEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { concurrencyMenuExpanded = true }
                        .testTag("auto_engine_concurrency_dropdown")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = null,
                            tint = NeonGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = uiState.autoEngineConcurrency.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = TextSecondary
                        )
                    }
                }
                DropdownMenu(
                    expanded = concurrencyMenuExpanded,
                    onDismissRequest = { concurrencyMenuExpanded = false },
                    containerColor = CardDarkSurface
                ) {
                    (1..5).forEach { level ->
                        DropdownMenuItem(
                            text = { Text("$level concurrent check(s)", color = TextPrimary) },
                            onClick = {
                                onSetConcurrency(level)
                                concurrencyMenuExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF0A140E),
                border = BorderStroke(1.dp, BorderEmerald)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = NeonGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Scroll QA Browser Mode Menu me hai. Button/form click automation yahan nahi hai taaki galti se ad/purchase/third-party click na ho.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // MASTER CONTROL Section
        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionHeader(title = "MASTER CONTROL", icon = Icons.Default.Tune)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeonPrimaryButton(
                    text = "START ALL",
                    icon = Icons.Default.PlayArrow,
                    onClick = onStartAll,
                    modifier = Modifier.weight(1.2f),
                    testTagName = "engine_start_all"
                )
                NeonOutlinedButton(
                    text = if (uiState.autoEnginePaused) "RESUME" else "PAUSE",
                    icon = Icons.Default.Pause,
                    onClick = onPause,
                    modifier = Modifier.weight(1f),
                    testTagName = "engine_pause"
                )
                NeonOutlinedButton(
                    text = "STOP",
                    icon = Icons.Default.Stop,
                    onClick = onStop,
                    modifier = Modifier.weight(1f),
                    testTagName = "engine_stop"
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { uiState.autoEngineProgress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = NeonGreen,
                trackColor = BorderEmerald
            )
        }

        // LIVE PROFILE CARDS Section
        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionHeader(title = "LIVE PROFILE CARDS", icon = Icons.Default.Computer)
            Spacer(modifier = Modifier.height(6.dp))
            GlowCard(contentPadding = PaddingValues(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = null,
                        tint = NeonGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Queue: ${profiles.count { it.autoEnabled }} profile • concurrency setting ${uiState.autoEngineConcurrency} (Android WebView ek hai, isliye jaanch ek-ek karke sachhi chalegi)",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        items(uiState.liveProfileCards, key = { it.profileId }) { card ->
            LiveExecutionCardRow(card = card)
        }
    }
}

@Composable
private fun AutoEngineProfileRow(
    profile: BrowserProfileEntity,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleSelected: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardDarkSurface,
        border = BorderStroke(1.dp, BorderEmerald),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (profile.autoEnabled) NeonGreen else TextMuted)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = profile.autoEnabled,
                onCheckedChange = onToggleEnabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = OnNeonGreen,
                    checkedTrackColor = NeonGreen,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = Color(0xFF142419)
                )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${profile.flagEmoji} ${profile.name}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${profile.deviceModel} • Android ${profile.androidVersion}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (profile.autoEnabled) NeonGreen else TextMuted)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "${profile.proxyRaw.ifBlank { "direct.local" }} • ${if (profile.autoEnabled) "ON" else "OFF"}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.5.sp,
                        color = if (profile.autoEnabled) NeonGreen else TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Checkbox(
                checked = profile.isSelectedForBatch,
                onCheckedChange = onToggleSelected,
                colors = CheckboxDefaults.colors(
                    checkedColor = NeonGreen,
                    uncheckedColor = TextSecondary,
                    checkmarkColor = OnNeonGreen
                )
            )
        }
    }
}

@Composable
private fun LiveExecutionCardRow(card: LiveProfileCardStatus) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CardDarkSurface,
        border = BorderStroke(
            1.dp,
            when (card.state) {
                "OK" -> NeonGreen.copy(alpha = 0.5f)
                "FAIL" -> SignalRed.copy(alpha = 0.5f)
                else -> BorderEmerald
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (card.state) {
                "OK" -> Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = NeonGreen,
                    modifier = Modifier.size(20.dp)
                )
                "FAIL" -> Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = SignalRed,
                    modifier = Modifier.size(20.dp)
                )
                else -> Icon(
                    imageVector = Icons.Default.Computer,
                    contentDescription = null,
                    tint = NeonGreen,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${card.profileName} ${card.flagEmoji}",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = card.detail,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.5.sp,
                    color = when (card.state) {
                        "OK" -> NeonGreen
                        "FAIL" -> SignalRed
                        else -> TextSecondary
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (card.state == "RUNNING") {
                Spacer(modifier = Modifier.width(8.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = NeonGreen,
                    strokeWidth = 2.dp
                )
            }
        }
    }
}
