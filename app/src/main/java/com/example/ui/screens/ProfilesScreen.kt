package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BrowserProfileEntity
import com.example.data.CountryPreset
import com.example.data.DevicePreset
import com.example.data.ProfileCatalog
import com.example.data.ProxyStatus
import com.example.engine.ProxyCheckResult
import com.example.ui.components.BidnexLogoBadge
import com.example.ui.components.GlowCard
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
import com.example.ui.theme.OnNeonGreen
import com.example.ui.theme.SignalRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun ProfilesScreen(
    profiles: List<BrowserProfileEntity>,
    globalTargetUrl: String,
    inlineProxyResult: ProxyCheckResult?,
    isTestingInlineProxy: Boolean,
    onCreateSingle: (String, String, CountryPreset, DevicePreset) -> Unit,
    onCreateMultiple: (Int) -> Unit,
    onBulkPasteProxies: (String) -> Unit,
    onTestInlineProxy: (String) -> Unit,
    onClearInlineProxyTest: () -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onOpenReports: () -> Unit,
    onOpenTargetInAll: (String) -> Unit,
    onToggleAutoEnabled: (BrowserProfileEntity, Boolean) -> Unit,
    onTestProfileProxy: (BrowserProfileEntity) -> Unit,
    onInspectFingerprint: (BrowserProfileEntity) -> Unit,
    onLaunchInBrowser: (BrowserProfileEntity) -> Unit,
    onDeleteProfile: (BrowserProfileEntity) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showMultiDialog by remember { mutableStateOf(false) }
    var showBulkProxyDialog by remember { mutableStateOf(false) }
    var showImportExportDialog by remember { mutableStateOf(false) }
    var showTargetLinkDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("profiles_screen_list"),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Management Card matching Page 2/11
            item {
                GlowCard(highlighted = true, contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BidnexLogoBadge(size = 42.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Multiple Profiles — ${profiles.size} bane hain",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Har profile alag phone model, Android version, proxy, cookies aur pehchan. 50 tab tak list me khulenge.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeonPrimaryButton(
                            text = "Ek Profile",
                            icon = Icons.Default.PersonAdd,
                            onClick = {
                                onClearInlineProxyTest()
                                showCreateDialog = true
                            },
                            modifier = Modifier.weight(1f),
                            testTagName = "btn_ek_profile"
                        )
                        NeonOutlinedButton(
                            text = "Multiple Banao",
                            icon = Icons.Default.GroupAdd,
                            onClick = { showMultiDialog = true },
                            modifier = Modifier.weight(1f),
                            testTagName = "btn_multiple_banao"
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    NeonOutlinedButton(
                        text = "Bulk Proxy Paste Karo — Sari Profile Ek Saath",
                        icon = Icons.Default.ContentPaste,
                        onClick = { showBulkProxyDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "btn_bulk_proxy_paste"
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeonOutlinedButton(
                            text = "Import / Export",
                            icon = Icons.Default.SwapVert,
                            onClick = { showImportExportDialog = true },
                            modifier = Modifier.weight(1f),
                            testTagName = "btn_import_export"
                        )
                        NeonOutlinedButton(
                            text = "Settings / Reports",
                            icon = Icons.Default.Settings,
                            onClick = onOpenReports,
                            modifier = Modifier.weight(1f),
                            testTagName = "btn_settings_reports"
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    NeonPrimaryButton(
                        text = "TARGET LINK SAB PROFILE ME KHOLO (${profiles.size})",
                        icon = Icons.Default.PlayArrow,
                        onClick = { showTargetLinkDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "btn_open_target_all_profiles"
                    )
                }
            }

            if (profiles.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 44.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Group,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.profiles_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.profiles_empty_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(profiles, key = { it.id }) { profile ->
                    ProfileItemCard(
                        profile = profile,
                        onToggleAuto = { onToggleAutoEnabled(profile, it) },
                        onTestProxy = { onTestProfileProxy(profile) },
                        onInspectFingerprint = { onInspectFingerprint(profile) },
                        onLaunchBrowser = { onLaunchInBrowser(profile) },
                        onDelete = { onDeleteProfile(profile) }
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                onClearInlineProxyTest()
                showCreateDialog = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("fab_add_profile"),
            containerColor = NeonGreen,
            contentColor = OnNeonGreen,
            shape = RoundedCornerShape(16.dp),
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("Profile", fontWeight = FontWeight.ExtraBold) }
        )
    }

    if (showCreateDialog) {
        CreateProfileDialog(
            inlineProxyResult = inlineProxyResult,
            isTestingInlineProxy = isTestingInlineProxy,
            onTestProxy = onTestInlineProxy,
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, proxy, country, device ->
                onCreateSingle(name, proxy, country, device)
                showCreateDialog = false
            }
        )
    }

    if (showMultiDialog) {
        MultipleProfilesDialog(
            onDismiss = { showMultiDialog = false },
            onConfirm = { count ->
                onCreateMultiple(count)
                showMultiDialog = false
            }
        )
    }

    if (showBulkProxyDialog) {
        BulkProxyPasteDialog(
            onDismiss = { showBulkProxyDialog = false },
            onConfirm = { text ->
                onBulkPasteProxies(text)
                showBulkProxyDialog = false
            }
        )
    }

    if (showImportExportDialog) {
        ImportExportDialog(
            onExportJson = onExportJson,
            onImportJson = onImportJson,
            onDismiss = { showImportExportDialog = false }
        )
    }

    if (showTargetLinkDialog) {
        TargetLinkDialog(
            initialUrl = globalTargetUrl,
            profileCount = profiles.size,
            onDismiss = { showTargetLinkDialog = false },
            onConfirm = { url ->
                onOpenTargetInAll(url)
                showTargetLinkDialog = false
            }
        )
    }
}

@Composable
private fun ProfileItemCard(
    profile: BrowserProfileEntity,
    onToggleAuto: (Boolean) -> Unit,
    onTestProxy: () -> Unit,
    onInspectFingerprint: () -> Unit,
    onLaunchBrowser: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = when (profile.proxyStatus) {
        ProxyStatus.LIVE -> NeonGreen
        ProxyStatus.DEAD -> SignalRed
        ProxyStatus.TESTING -> AmberGold
        else -> ElectricCyan
    }

    GlowCard(contentPadding = PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Switch(
                checked = profile.autoEnabled,
                onCheckedChange = onToggleAuto,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = OnNeonGreen,
                    checkedTrackColor = NeonGreen,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = Color(0xFF142419)
                ),
                modifier = Modifier.testTag("profile_switch_${profile.id}")
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${profile.flagEmoji} ${profile.name}",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    StatusPill(
                        text = profile.proxyStatus,
                        color = statusColor,
                        containerColor = statusColor.copy(alpha = 0.14f),
                        showDot = true
                    )
                }
                Text(
                    text = "${profile.deviceModel} • Android ${profile.androidVersion} • ${profile.ramGb}GB RAM",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = buildString {
                            append(profile.proxyRaw.ifBlank { "Direct Connection" })
                            if (profile.lastLatencyMs > 0) append(" • ${profile.lastLatencyMs}ms")
                            if (profile.lastIp.isNotBlank() && profile.lastIp != "Direct") append(" • ${profile.lastIp}")
                        },
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.5.sp,
                        color = statusColor.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(
                    onClick = onLaunchBrowser,
                    modifier = Modifier.testTag("profile_open_browser_${profile.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = "Open in Browser",
                        tint = NeonGreen
                    )
                }
                IconButton(
                    onClick = onTestProxy,
                    modifier = Modifier.testTag("profile_test_proxy_${profile.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = stringResource(R.string.cd_test_proxy),
                        tint = ElectricCyan
                    )
                }
                IconButton(
                    onClick = onInspectFingerprint,
                    modifier = Modifier.testTag("profile_fingerprint_${profile.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = stringResource(R.string.cd_inspect_fingerprint),
                        tint = AmberGold
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("profile_delete_${profile.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_profile),
                    tint = SignalRed
                )
            }
        }
    }
}

@Composable
private fun CreateProfileDialog(
    inlineProxyResult: ProxyCheckResult?,
    isTestingInlineProxy: Boolean,
    onTestProxy: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (String, String, CountryPreset, DevicePreset) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var proxyInput by remember { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf(ProfileCatalog.countries.first()) }
    var selectedDevice by remember { mutableStateOf(ProfileCatalog.devices.first()) }
    var showCountryMenu by remember { mutableStateOf(false) }
    var showDeviceMenu by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NeonGreen,
        unfocusedBorderColor = BorderEmerald,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedLabelColor = NeonGreen,
        unfocusedLabelColor = TextSecondary
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepForestSurface,
        title = {
            Text("Create Profile", color = TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Profile Name") },
                    placeholder = { Text("US - Main 01") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_profile_name")
                )
                OutlinedTextField(
                    value = proxyInput,
                    onValueChange = { proxyInput = it },
                    label = { Text("Proxy (IP:Port:User:Pass — optional)") },
                    placeholder = { Text("185.199.108.133:8080:user:pass") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_profile_proxy")
                )
                // Country picker
                Box {
                    NeonOutlinedButton(
                        text = "${selectedCountry.flag} ${selectedCountry.name} (${selectedCountry.code})",
                        onClick = { showCountryMenu = true },
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "picker_country"
                    )
                    DropdownMenu(
                        expanded = showCountryMenu,
                        onDismissRequest = { showCountryMenu = false },
                        containerColor = CardDarkSurface
                    ) {
                        ProfileCatalog.countries.forEach { c ->
                            DropdownMenuItem(
                                text = { Text("${c.flag} ${c.name} • ${c.timezone}", color = TextPrimary) },
                                onClick = {
                                    selectedCountry = c
                                    showCountryMenu = false
                                }
                            )
                        }
                    }
                }
                // Device model picker
                Box {
                    NeonOutlinedButton(
                        text = "${selectedDevice.model} • Android ${selectedDevice.androidVersion}",
                        onClick = { showDeviceMenu = true },
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "picker_device"
                    )
                    DropdownMenu(
                        expanded = showDeviceMenu,
                        onDismissRequest = { showDeviceMenu = false },
                        containerColor = CardDarkSurface
                    ) {
                        ProfileCatalog.devices.forEach { d ->
                            DropdownMenuItem(
                                text = { Text("${d.model} (Android ${d.androidVersion}, ${d.ramGb}GB)", color = TextPrimary) },
                                onClick = {
                                    selectedDevice = d
                                    showDeviceMenu = false
                                }
                            )
                        }
                    }
                }

                NeonOutlinedButton(
                    text = if (isTestingInlineProxy) "Testing..." else "TEST PROXY",
                    icon = Icons.Default.Speed,
                    borderColor = NeonGreen.copy(alpha = 0.7f),
                    contentColor = NeonGreen,
                    onClick = { onTestProxy(proxyInput) },
                    enabled = !isTestingInlineProxy,
                    modifier = Modifier.fillMaxWidth(),
                    testTagName = "btn_test_inline_proxy"
                )

                if (isTestingInlineProxy) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = NeonGreen,
                            strokeWidth = 2.dp
                        )
                        Text("Checking connection & latency...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                } else if (inlineProxyResult != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (inlineProxyResult.isLive) NeonGreenContainer else Color(0xFF2B0F15),
                        border = BorderStroke(1.dp, if (inlineProxyResult.isLive) NeonGreen else SignalRed)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Proxy Status: ${if (inlineProxyResult.isLive) "LIVE" else "DEAD"}",
                                color = if (inlineProxyResult.isLive) NeonGreen else SignalRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "IP: ${inlineProxyResult.resolvedIp} • Latency: ${inlineProxyResult.latencyMs}ms",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = TextPrimary,
                                fontSize = 11.sp
                            )
                            Text(
                                text = inlineProxyResult.detail,
                                color = TextSecondary,
                                fontSize = 10.5.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            NeonPrimaryButton(
                text = "Create",
                onClick = { onConfirm(name, proxyInput, selectedCountry, selectedDevice) },
                testTagName = "confirm_create_profile"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun MultipleProfilesDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var count by remember { mutableIntStateOf(6) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepForestSurface,
        title = { Text("Multiple Profiles Banao", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Auto-generate isolated profiles with unique Android device models, User-Agents, timezones, and canvas seeds.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(3, 6, 10, 20).forEach { preset ->
                        val selected = count == preset
                        Surface(
                            onClick = { count = preset },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) NeonGreen else CardDarkSurface,
                            border = BorderStroke(1.dp, if (selected) NeonGreen else BorderEmerald)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$preset",
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) OnNeonGreen else TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            NeonPrimaryButton(
                text = "Create $count Profiles",
                onClick = { onConfirm(count) },
                testTagName = "confirm_create_multiple"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
private fun BulkProxyPasteDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepForestSurface,
        title = { Text("Bulk Proxy Paste", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Paste one proxy per line (host:port or host:port:user:pass). Proxies will be assigned to existing profiles or create new ones automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("proxy.example.net:3120\n198.51.100.12:8080:user:pass") },
                    minLines = 5,
                    maxLines = 8,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = BorderEmerald,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_bulk_proxies")
                )
            }
        },
        confirmButton = {
            NeonPrimaryButton(
                text = "Assign & Test",
                onClick = { onConfirm(text) },
                testTagName = "confirm_bulk_proxy"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
private fun ImportExportDialog(
    onExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var jsonText by remember { mutableStateOf("") }
    var exportedNotice by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepForestSurface,
        title = { Text("Import / Export Profiles", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NeonOutlinedButton(
                    text = "Export All Profiles to JSON & Copy",
                    onClick = {
                        scope.launch {
                            val exported = onExportJson()
                            jsonText = exported
                            clipboard.setText(AnnotatedString(exported))
                            exportedNotice = "Copied JSON to clipboard!"
                        }
                    },
                    borderColor = NeonGreen.copy(alpha = 0.6f),
                    contentColor = NeonGreen,
                    modifier = Modifier.fillMaxWidth(),
                    testTagName = "btn_export_json"
                )
                if (exportedNotice != null) {
                    Text(exportedNotice!!, style = MaterialTheme.typography.bodySmall, color = NeonGreen)
                }
                OutlinedTextField(
                    value = jsonText,
                    onValueChange = { jsonText = it },
                    label = { Text("JSON Data (paste here to import)") },
                    minLines = 5,
                    maxLines = 7,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = BorderEmerald,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            NeonPrimaryButton(
                text = "Import JSON",
                enabled = jsonText.isNotBlank(),
                onClick = {
                    onImportJson(jsonText)
                    onDismiss()
                },
                testTagName = "btn_import_json"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = TextSecondary) }
        }
    )
}

@Composable
private fun TargetLinkDialog(
    initialUrl: String,
    profileCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var url by remember { mutableStateOf(initialUrl) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepForestSurface,
        title = { Text("Target Link for All Profiles", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Open this target URL across all ${profileCount.coerceAtLeast(1)} profile tabs in Multi-Tab Browser.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Target URL") },
                    placeholder = { Text("https://example.com") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = BorderEmerald,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_target_link_all")
                )
            }
        },
        confirmButton = {
            NeonPrimaryButton(
                text = "Open in Browser",
                onClick = { onConfirm(url) },
                testTagName = "confirm_open_target_all"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
