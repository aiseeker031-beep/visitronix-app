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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CountryPreset
import com.example.data.ProfileCatalog
import com.example.data.PublicProxyItem
import com.example.data.VpnDirectoryProvider
import com.example.data.VpnServerEntity
import com.example.ui.components.GlowCard
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.CardDarkSurface
import com.example.ui.theme.DeepForestSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenContainer
import com.example.ui.theme.OnNeonGreen
import com.example.ui.theme.SignalRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.BidnexUiState

@Composable
fun VpnScreen(
    uiState: BidnexUiState,
    vpnServers: List<VpnServerEntity>,
    onAddVpnServer: (String, String, Int, String, CountryPreset, String) -> Unit,
    onToggleConnectServer: (VpnServerEntity) -> Unit,
    onApplyServerToAllProfiles: (VpnServerEntity) -> Unit,
    onDeleteServer: (VpnServerEntity) -> Unit,
    onOpenOfficialUrl: (String) -> Unit,
    onRefreshPublicProxies: () -> Unit,
    onTestPublicProxy: (PublicProxyItem) -> Unit,
    onApplyPublicProxy: (PublicProxyItem) -> Unit
) {
    var showAddServerDialog by remember { mutableStateOf(false) }
    var expandPublicProxyList by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("vpn_screen_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top VPN Server Card matching Page 10
        item {
            if (vpnServers.isEmpty()) {
                GlowCard(highlighted = true, contentPadding = PaddingValues(20.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = NeonGreen,
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No VPN Server Configured",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Currently, no VPN server is added in the app. You can use the free VPN providers below or add your own server from settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        NeonOutlinedButton(
                            text = "Add VPN Server",
                            icon = Icons.Default.Add,
                            borderColor = NeonGreen.copy(alpha = 0.8f),
                            contentColor = NeonGreen,
                            onClick = { showAddServerDialog = true },
                            testTagName = "btn_add_vpn_server"
                        )
                    }
                }
            } else {
                GlowCard(highlighted = true, contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.VpnLock,
                            contentDescription = null,
                            tint = NeonGreen,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Configured Servers (${vpnServers.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        NeonOutlinedButton(
                            text = "Add",
                            icon = Icons.Default.Add,
                            borderColor = NeonGreen,
                            contentColor = NeonGreen,
                            onClick = { showAddServerDialog = true },
                            testTagName = "btn_add_vpn_server"
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    vpnServers.forEachIndexed { idx, server ->
                        if (idx > 0) Spacer(modifier = Modifier.height(8.dp))
                        VpnServerRow(
                            server = server,
                            onToggle = { onToggleConnectServer(server) },
                            onApplyAll = { onApplyServerToAllProfiles(server) },
                            onDelete = { onDeleteServer(server) }
                        )
                    }
                }
            }
        }

        // FREE VPN DIRECTORY matching Page 10
        item {
            SectionHeader(
                title = "FREE VPN DIRECTORY",
                icon = Icons.Default.GridView,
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
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = NeonGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Official Providers",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            )
        }

        items(ProfileCatalog.vpnDirectory) { provider ->
            VpnProviderCard(
                provider = provider,
                onOpenOfficial = { onOpenOfficialUrl(provider.officialUrl) }
            )
        }

        // FREE PROXY LIST matching Page 10
        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionHeader(
                title = "FREE PROXY LIST",
                icon = Icons.Default.Layers,
                trailing = {
                    Surface(
                        onClick = {
                            expandPublicProxyList = true
                            onRefreshPublicProxies()
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = NeonGreenContainer,
                        border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_refresh_public_proxies")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = NeonGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Refresh List",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardDarkSurface,
                border = BorderStroke(1.dp, BorderEmerald),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        expandPublicProxyList = !expandPublicProxyList
                        if (expandPublicProxyList && uiState.publicProxies.isEmpty()) {
                            onRefreshPublicProxies()
                        }
                    }
                    .testTag("card_public_proxy_list")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NeonGreenContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ListAlt,
                            contentDescription = null,
                            tint = NeonGreen,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Public Proxy (HTTP/HTTPS/SOCKS)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Get free and public proxy lists from open sources.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = TextSecondary
                    )
                }
            }
        }

        if (expandPublicProxyList) {
            if (uiState.isLoadingPublicProxies) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = NeonGreen,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Fetching open-source public proxies...", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else if (uiState.publicProxyError != null) {
                item {
                    GlowCard {
                        Text(uiState.publicProxyError, color = SignalRed, style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else {
                items(uiState.publicProxies.take(15)) { item ->
                    PublicProxyRow(
                        item = item,
                        onPing = { onTestPublicProxy(item) },
                        onApply = { onApplyPublicProxy(item) }
                    )
                }
            }
        }
    }

    if (showAddServerDialog) {
        AddVpnServerDialog(
            onDismiss = { showAddServerDialog = false },
            onConfirm = { name, host, port, protocol, country, notes ->
                onAddVpnServer(name, host, port, protocol, country, notes)
                showAddServerDialog = false
            }
        )
    }
}

@Composable
private fun VpnServerRow(
    server: VpnServerEntity,
    onToggle: () -> Unit,
    onApplyAll: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF07130B),
        border = BorderStroke(1.dp, if (server.isConnected) NeonGreen else BorderEmerald),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${server.flagEmoji} ${server.name}",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${server.protocol} • ${server.host}:${server.port} • ${
                        if (server.latencyMs > 0) "${server.latencyMs}ms" else "untested"
                    }",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.5.sp,
                    color = if (server.isConnected) NeonGreen else TextSecondary
                )
                if (server.notes.isNotBlank()) {
                    Text(
                        text = server.notes,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.5.sp,
                        color = ElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onApplyAll) {
                Icon(
                    imageVector = Icons.Default.GroupAdd,
                    contentDescription = "Apply server to all profiles",
                    tint = ElectricCyan
                )
            }
            Switch(
                checked = server.isConnected,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = OnNeonGreen,
                    checkedTrackColor = NeonGreen
                )
            )
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete VPN server",
                    tint = SignalRed
                )
            }
        }
    }
}

@Composable
private fun VpnProviderCard(
    provider: VpnDirectoryProvider,
    onOpenOfficial: () -> Unit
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
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(provider.badgeColorHex).copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = provider.name.take(2).uppercase(),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(provider.badgeColorHex),
                    fontSize = 14.sp
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = provider.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = provider.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                onClick = onOpenOfficial,
                shape = RoundedCornerShape(20.dp),
                color = NeonGreenContainer,
                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.65f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("vpn_official_${provider.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        tint = NeonGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Official",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PublicProxyRow(
    item: PublicProxyItem,
    onPing: () -> Unit,
    onApply: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CardDarkSurface,
        border = BorderStroke(1.dp, BorderEmerald),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.host}:${item.port}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${item.protocol} • ${item.country}${if (item.latencyMs > 0) " • ${item.latencyMs}ms" else ""} • ${item.status}",
                    style = MaterialTheme.typography.bodySmall,
                    color = when (item.status) {
                        "LIVE" -> NeonGreen
                        "DEAD" -> SignalRed
                        else -> TextSecondary
                    }
                )
            }
            IconButton(onClick = onPing) {
                Icon(
                    imageVector = Icons.Default.Speed,
                    contentDescription = "Test proxy exit IP",
                    tint = ElectricCyan
                )
            }
            Surface(
                onClick = onApply,
                shape = RoundedCornerShape(16.dp),
                color = NeonGreenContainer,
                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.7f)),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    text = "Assign",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonGreen,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun AddVpnServerDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Int, String, CountryPreset, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var portStr by remember { mutableStateOf("8080") }
    var protocol by remember { mutableStateOf("HTTP") }
    var selectedCountry by remember { mutableStateOf(ProfileCatalog.countries.first()) }
    var notes by remember { mutableStateOf("") }
    var showCountryMenu by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NeonGreen,
        unfocusedBorderColor = BorderEmerald,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepForestSurface,
        title = { Text("Add VPN / Proxy Server", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Server Label") },
                    placeholder = { Text("US Residential Gateway") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("Host / IP") },
                    placeholder = { Text("proxy.example.net") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = portStr,
                        onValueChange = { portStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Port") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = protocol,
                        onValueChange = { protocol = it.uppercase() },
                        label = { Text("Protocol") },
                        placeholder = { Text("HTTP / SOCKS5") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
                Box {
                    NeonOutlinedButton(
                        text = "${selectedCountry.flag} ${selectedCountry.name}",
                        onClick = { showCountryMenu = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(
                        expanded = showCountryMenu,
                        onDismissRequest = { showCountryMenu = false },
                        containerColor = CardDarkSurface
                    ) {
                        ProfileCatalog.countries.forEach { c ->
                            DropdownMenuItem(
                                text = { Text("${c.flag} ${c.name}", color = TextPrimary) },
                                onClick = {
                                    selectedCountry = c
                                    showCountryMenu = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            NeonPrimaryButton(
                text = "Save & Ping",
                enabled = host.isNotBlank() && (portStr.toIntOrNull() ?: 0) in 1..65535,
                onClick = {
                    onConfirm(
                        name,
                        host,
                        portStr.toIntOrNull() ?: 8080,
                        protocol.ifBlank { "HTTP" },
                        selectedCountry,
                        notes
                    )
                },
                testTagName = "confirm_add_vpn_server"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
