package com.netdiscover.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netdiscover.mobile.model.DiscoveredDevice
import com.netdiscover.mobile.ui.theme.AccentAmber
import com.netdiscover.mobile.ui.theme.AccentCyan
import com.netdiscover.mobile.ui.theme.AccentGreen
import com.netdiscover.mobile.ui.theme.AccentGreenContainer
import com.netdiscover.mobile.ui.theme.BorderDark
import com.netdiscover.mobile.ui.theme.SurfaceDark
import com.netdiscover.mobile.ui.theme.SurfaceVariantDark
import com.netdiscover.mobile.ui.theme.TextPrimary
import com.netdiscover.mobile.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DeviceDetailSheet(
    device: DiscoveredDevice,
    isPortScanning: Boolean,
    portScanProgress: Float,
    onStartPortScan: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = device.ip,
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = AccentGreen
                    )
                    Text(
                        text = device.hostname ?: "Hostname çözümlenemedi",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                if (device.pingMs != null) {
                    Text(
                        text = "${device.pingMs} ms",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = FontFamily.Monospace,
                        color = AccentCyan,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(SurfaceVariantDark)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            HorizontalDivider(color = BorderDark)

            // Hardware / Network details
            DetailRow(
                label = "MAC Adresi",
                value = device.macAddress ?: "Erişilemedi (Android 10+ root'suz kısıt)"
            )
            DetailRow(
                label = "Üretici (OUI / Akıllı Tahmin)",
                value = device.vendor ?: "Bilinmiyor"
            )
            DetailRow(
                label = "Keşif Yöntemleri",
                value = device.discoveryMethods.joinToString(", ") { it.label }.ifBlank { "-" }
            )

            // mDNS services
            if (device.mdnsServices.isNotEmpty()) {
                HorizontalDivider(color = BorderDark)
                Text(
                    text = "mDNS / Bonjour Servisleri",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AccentCyan
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    device.mdnsServices.forEach { svc ->
                        Text(
                            text = "• $svc",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = TextPrimary
                        )
                    }
                }
            }

            // UPnP / SSDP details
            device.ssdpInfo?.let { ssdp ->
                HorizontalDivider(color = BorderDark)
                Text(
                    text = "UPnP / SSDP Bilgisi",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AccentAmber
                )
                ssdp.friendlyName?.let { DetailRow("Cihaz Adı (XML)", it) }
                ssdp.manufacturer?.let { DetailRow("Üretici (XML)", it) }
                ssdp.modelName?.let { DetailRow("Model (XML)", it) }
                ssdp.modelNumber?.let { DetailRow("Model No (XML)", it) }
                ssdp.server?.let { DetailRow("Server", it) }
                ssdp.searchTarget?.let { DetailRow("ST", it) }
                ssdp.location?.let { DetailRow("Location", it) }
            }

            HorizontalDivider(color = BorderDark)

            // Port scanner section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = AccentGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Açık TCP Portları (${device.openPorts.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }

                Button(
                    onClick = { onStartPortScan(device.ip) },
                    enabled = !isPortScanning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentGreenContainer,
                        contentColor = AccentGreen
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Radar,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isPortScanning) "Taranıyor..." else "Port Tara")
                }
            }

            if (isPortScanning) {
                LinearProgressIndicator(
                    progress = { portScanProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = AccentGreen,
                    trackColor = SurfaceVariantDark
                )
            }

            if (device.openPorts.isEmpty() && !isPortScanning) {
                Text(
                    text = "Henüz açık port tespit edilmedi. Yaygın 27 portu taramak için 'Port Tara' butonuna dokunun.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else if (device.openPorts.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    device.openPorts.forEach { port ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(SurfaceVariantDark)
                                .border(1.dp, BorderDark, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${port.port} / ${port.serviceName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = AccentGreen
                            )
                            if (!port.banner.isNullOrBlank()) {
                                Text(
                                    text = port.banner,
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
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            color = TextPrimary
        )
    }
}
