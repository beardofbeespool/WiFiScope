package app.wifiscope.ui.filter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.wifiscope.data.NetworkFilter
import app.wifiscope.model.Security
import app.wifiscope.model.SignalQuality
import app.wifiscope.model.WifiBand
import app.wifiscope.ui.components.ConnectedChoice
import app.wifiscope.ui.components.SectionLabel

/** Filters apply instantly as you tap — no "Apply" step needed. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FilterSheet(
    filter: NetworkFilter,
    bands: List<WifiBand>,
    onChange: (NetworkFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
        ) {
            Text("Filter networks", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.size(12.dp))
            OutlinedTextField(
                value = filter.query,
                onValueChange = { onChange(filter.copy(query = it)) },
                label = { Text("Name or MAC address") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (bands.size > 1) {
                SectionLabel("Band")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    bands.forEach { band ->
                        FilterChip(
                            selected = band in filter.bands,
                            onClick = { onChange(filter.copy(bands = filter.bands.toggle(band))) },
                            label = { Text(band.label) },
                        )
                    }
                }
            }

            SectionLabel("Minimum signal")
            ConnectedChoice(
                options = listOf(SignalQuality.POOR, SignalQuality.WEAK, SignalQuality.FAIR, SignalQuality.GOOD),
                selected = filter.minQuality,
                label = { if (it == SignalQuality.POOR) "Any" else it.label + "+" },
                onSelect = { onChange(filter.copy(minQuality = it)) },
            )

            SectionLabel("Security")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Security.entries.forEach { sec ->
                    FilterChip(
                        selected = sec in filter.securities,
                        onClick = { onChange(filter.copy(securities = filter.securities.toggle(sec))) },
                        label = { Text(sec.label) },
                    )
                }
            }

            Spacer(Modifier.size(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { onChange(NetworkFilter()) }, enabled = filter.isActive) { Text("Reset") }
                Button(onClick = onDismiss) { Text("Done") }
            }
            Spacer(Modifier.size(16.dp))
        }
    }
}

private fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item
