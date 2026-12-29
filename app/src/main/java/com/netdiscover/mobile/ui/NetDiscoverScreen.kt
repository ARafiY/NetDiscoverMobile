package com.netdiscover.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.netdiscover.mobile.model.DiscoveredDevice
import com.netdiscover.mobile.model.ScanState
import com.netdiscover.mobile.ui.components.DeviceDetailSheet
import com.netdiscover.mobile.ui.components.OuiLookupDialog
import com.netdiscover.mobile.ui.theme.AccentAmber
import com.netdiscover.mobile.ui.theme.AccentCyan
import com.netdiscover.mobile.ui.theme.AccentGreen
import com.netdiscover.mobile.ui.theme.AccentGreenContainer
import com.netdiscover.mobile.ui.theme.AccentRed
import com.netdiscover.mobile.ui.theme.BgDark
import com.netdiscover.mobile.ui.theme.BorderDark
import com.netdiscover.mobile.ui.theme.SurfaceDark
import com.netdiscover.mobile.ui.theme.SurfaceVariantDark
import com.netdiscover.mobile.ui.theme.TextPrimary
import com.netdiscover.mobile.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetDiscoverScreen(
    state: ScanState,
    onRefreshNetwork: () -> Unit,
    onCidrChange: (String) -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectDevice: (String?) -> Unit,
    onScanDevicePorts: (String) -> Unit
) {
    var showOuiDialog by remember { mutableStateOf(false) }

    val filteredDevices = remember(state.devices, state.searchQuery) {
        val q = state.searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            state.devices
        } else {
            state.devices.filter { device ->
                device.ip.lowercase().contains(q) ||
                    (device.hostname?.lowercase()?.contains(q) == true) ||
                    (device.vendor?.lowercase()?.contains(q) == true) ||
                    (device.macAddress?.lowercase()?.contains(q) == true) ||
                    device.mdnsServices.any { it.lowercase().contains(q) } ||
                    device.openPorts.any { it.serviceName.lowercase().contains(q) || it.port.toString() == q }
            }
        }
    }

    Scaffold(
        containerColor = BgDark,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = null,
                            tint = AccentGreen,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "NetDiscover Mobile",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = if (state.networkInfo.isConnected) {
                                    "${state.networkInfo.interfaceName} • ${state.networkInfo.localIp}"
                                } else {
                                    "Bağlı ağ yok"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = TextSecondary
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showOuiDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Tag,
                            contentDescription = "OUI Sorgula",
                            tint = AccentCyan
                        )
                    }
                    IconButton(onClick = onRefreshNetwork) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Ağı Yenile",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Network control panel
            NetworkControlCard(
                state = state,
                onCidrChange = onCidrChange,
                onStartScan = onStartScan,
                onStopScan = onStopScan
            )

            // Error / Info messages
            state.errorMessage?.let { msg ->
                InfoBanner(text = msg, accentColor = AccentAmber)
            }

            if (state.arpRestrictedNote) {
                InfoBanner(
                    text = "Android 10+ güvenlik politikası nedeniyle root'suz uygulamalarda MAC/ARP tablosuna erişim sistem tarafından kısıtlanır. Cihazlar ICMP/TCP/mDNS/UPnP ile keşfedildi.",
                    accentColor = AccentCyan
                )
            }

            // Search bar & counter
            if (state.devices.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("IP, hostname, üretici veya port ara...", maxLines = 1) },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary)
                        },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Temizle")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentCyan,
                            unfocusedBorderColor = BorderDark,
                            focusedContainerColor = SurfaceDark,
                            unfocusedContainerColor = SurfaceDark
                        )
                    )
                    Text(
                        text = "${filteredDevices.size}\ncihaz",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        color = AccentGreen
                    )
                }
            }

            // Discovered devices list
            if (filteredDevices.isEmpty() && !state.isScanning) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = if (state.devices.isEmpty()) {
                                "Yerel ağdaki cihazları bulmak için Taramayı Başlat'a dokunun"
                            } else {
                                "Arama kriterine uyan cihaz bulunamadı"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filteredDevices, key = { it.ip }) { device ->
                        DeviceCard(
                            device = device,
                            onClick = { onSelectDevice(device.ip) }
                        )
                    }
                }
            }
        }
    }

    if (showOuiDialog) {
        OuiLookupDialog(onDismiss = { showOuiDialog = false })
    }

    state.selectedDevice?.let { selected ->
        DeviceDetailSheet(
            device = selected,
            isPortScanning = state.isPortScanningDevice,
            portScanProgress = state.portScanProgress,
            onStartPortScan = onScanDevicePorts,
            onDismiss = { onSelectDevice(null) }
        )
    }
}

@Composable
private fun NetworkControlCard(
    state: ScanState,
    onCidrChange: (String) -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricChip(label = "YEREL IP", value = state.networkInfo.localIp.ifBlank { "-" })
                MetricChip(label = "AĞ GEÇİDİ", value = state.networkInfo.gatewayIp ?: "-")
                MetricChip(label = "BULUNAN", value = "${state.devices.size}")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = state.customCidr,
                    onValueChange = onCidrChange,
                    label = { Text("Hedef Alt Ağ (CIDR)") },
                    placeholder = { Text("192.168.1.0/24") },
                    singleLine = true,
                    enabled = !state.isScanning,
                    modifier = Modifier.weight(1f),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentGreen,
                        unfocusedBorderColor = BorderDark
                    )
                )

                Button(
                    onClick = if (state.isScanning) onStopScan else onStartScan,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isScanning) AccentRed else AccentGreen,
                        contentColor = Color(0xFF041409)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(
                        imageVector = if (state.isScanning) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (state.isScanning) "Durdur" else "Tara",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (state.isScanning || state.totalCount > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = AccentGreen,
                        trackColor = SurfaceVariantDark
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (state.isScanning) "Ağ taranıyor..." else "Tarama tamamlandı",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.isScanning) AccentGreen else TextSecondary
                        )
                        Text(
                            text = "${state.scannedCount} / ${state.totalCount} IP",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricChip(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
    }
}

@Composable
private fun InfoBanner(text: String, accentColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceDark)
            .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeviceCard(
    device: DiscoveredDevice,
    onClick: () -> Unit
) {
    val icon = when {
        device.isGateway -> Icons.Default.Router
        device.isLocalDevice -> Icons.Default.Smartphone
        else -> Icons.Default.Devices
    }
    val iconTint = when {
        device.isGateway -> AccentAmber
        device.isLocalDevice -> AccentCyan
        else -> AccentGreen
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderDark, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(SurfaceVariantDark),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = device.ip,
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (device.isGateway) {
                            SmallBadge("Router", AccentAmber)
                        }
                        if (device.isLocalDevice) {
                            SmallBadge("Bu Cihaz", AccentCyan)
                        }
                        if (device.pingMs != null) {
                            SmallBadge("${device.pingMs} ms", AccentGreen)
                        }
                    }
                }

                val subtitle = buildString {
                    device.hostname?.let { append(it) }
                    device.vendor?.let {
                        if (isNotEmpty()) append(" • ")
                        append(it)
                    }
                    if (isEmpty()) {
                        append(device.ssdpInfo?.server ?: "Aktif Ağ Cihazı")
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (device.macAddress != null) {
                    Text(
                        text = "MAC: ${device.macAddress}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = AccentCyan
                    )
                }

                if (device.openPorts.isNotEmpty() || device.mdnsServices.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        device.openPorts.take(5).forEach { port ->
                            SmallBadge("${port.port}/${port.serviceName}", AccentGreen)
                        }
                        if (device.mdnsServices.isNotEmpty()) {
                            SmallBadge("mDNS (${device.mdnsServices.size})", AccentCyan)
                        }
                        if (device.ssdpInfo != null) {
                            SmallBadge("UPnP", AccentAmber)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallBadge(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontFamily = FontFamily.Monospace,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}
