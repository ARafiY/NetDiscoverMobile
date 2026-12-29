package com.netdiscover.mobile.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netdiscover.mobile.network.OuiVendorLookup
import com.netdiscover.mobile.ui.theme.AccentCyan
import com.netdiscover.mobile.ui.theme.AccentGreen
import com.netdiscover.mobile.ui.theme.TextSecondary

@Composable
fun OuiLookupDialog(onDismiss: () -> Unit) {
    var macInput by remember { mutableStateOf("") }
    val normalized = remember(macInput) { OuiVendorLookup.normalizeMac(macInput) }
    val vendor = remember(macInput) { OuiVendorLookup.lookupVendor(macInput) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "OUI / MAC Üretici Sorgula",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Herhangi bir MAC adresinin ilk 3 baytını veya tamamını girerek üretici bilgisini sorgulayabilirsiniz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = macInput,
                    onValueChange = { macInput = it },
                    label = { Text("MAC Adresi (örn. DC:A6:32)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (normalized != null) {
                    Text(
                        text = "Normalleştirilmiş: $normalized",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = AccentCyan
                    )
                    Text(
                        text = vendor ?: "Yerleşik veritabanında bulunamadı",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (vendor != null) AccentGreen else TextSecondary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat")
            }
        }
    )
}
