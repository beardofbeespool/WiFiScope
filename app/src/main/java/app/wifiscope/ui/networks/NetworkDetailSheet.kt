package app.wifiscope.ui.networks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import app.wifiscope.model.AccessPoint
import app.wifiscope.ui.components.SignalBadge
import app.wifiscope.ui.components.segmentShape

/** Bottom sheet with every detail we know about one access point. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkDetailSheet(
    ap: AccessPoint,
    onDismiss: () -> Unit,
    onShowInTimeGraph: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SignalBadge(ap.rssi)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(ap.displayName, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "${ap.quality.label} signal" + if (ap.isConnected) " · Connected" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.size(16.dp))

            val rows =
                listOfNotNull(
                    "BSSID (MAC)" to ap.bssid,
                    "Signal" to "${ap.rssi} dBm",
                    "Band" to ap.band.label,
                    "Channel" to if (ap.centerChannel != ap.channel) "${ap.channel} (centre ${ap.centerChannel})" else "${ap.channel}",
                    "Width" to ap.width.label,
                    "Frequency" to "${ap.primaryFrequency} MHz  (${ap.lowFrequency}–${ap.highFrequency})",
                    "Security" to ap.security.label,
                    ap.standard?.let { "Standard" to it.label },
                    "Est. distance" to formatDistance(ap.distanceMeters) + " (free-space estimate)",
                    "802.11mc / RTT" to if (ap.supportsRtt) "Supported" else "No",
                    "Capabilities" to ap.capabilities.ifBlank { "—" },
                )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                rows.forEachIndexed { i, (label, value) ->
                    Surface(shape = segmentShape(i, rows.size), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(label, Modifier.width(120.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                value,
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = if (label == "BSSID (MAC)" || label == "Capabilities") FontFamily.Monospace else null,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.size(16.dp))
            Button(onClick = onShowInTimeGraph, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Timeline, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Track in time graph")
            }
            Spacer(Modifier.size(16.dp))
        }
    }
}
