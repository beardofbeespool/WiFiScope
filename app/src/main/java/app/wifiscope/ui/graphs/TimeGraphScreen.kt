package app.wifiscope.ui.graphs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.wifiscope.model.AccessPoint
import app.wifiscope.model.WifiBand
import app.wifiscope.ui.ScanUiState
import app.wifiscope.ui.components.CenteredMessage
import app.wifiscope.ui.components.ConnectedChoice
import app.wifiscope.ui.components.segmentShape
import app.wifiscope.ui.graphs.SignalScale.drawGrid
import app.wifiscope.ui.graphs.SignalScale.yFor
import app.wifiscope.ui.theme.isDarkTheme
import app.wifiscope.ui.theme.seriesColor

/**
 * Signal strength over the last scans. Handy for walking around to find dead spots:
 * tap a network in the legend to highlight its line.
 */
@Composable
fun TimeGraphScreen(
    state: ScanUiState,
    band: WifiBand,
    bands: List<WifiBand>,
    onBandChange: (WifiBand) -> Unit,
    highlighted: String?,
    onHighlight: (String?) -> Unit,
    contentPadding: PaddingValues,
) {
    Column(Modifier.fillMaxSize().padding(contentPadding)) {
        ConnectedChoice(bands, band, { it.label }, onBandChange, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        val aps = state.visible.filter { it.band == band }
        if (aps.isEmpty()) {
            CenteredMessage("No ${band.label} networks", modifier = Modifier.weight(1f))
            return@Column
        }
        val dark = isDarkTheme()
        val gridColor = MaterialTheme.colorScheme.outlineVariant
        val history = state.history
        val active = highlighted?.takeIf { id -> aps.any { it.bssid == id } }

        Row(Modifier.weight(1f).fillMaxWidth().padding(end = 16.dp)) {
            SignalAxis()
            Canvas(Modifier.weight(1f).fillMaxHeight()) {
                drawGrid(gridColor)
                val slots = (history.capacity - 1).coerceAtLeast(1)
                val step = size.width / slots
                // Draw the highlighted line last so it sits on top.
                for (ap in aps.sortedBy { it.bssid == active }) {
                    val samples = history.series[ap.bssid] ?: continue
                    val offset = history.capacity - samples.size // newest sample is at the right edge
                    val color = seriesColor(ap.bssid, dark).let { if (active != null && ap.bssid != active) it.copy(alpha = 0.25f) else it }
                    val path = Path()
                    var penDown = false
                    samples.forEachIndexed { i, rssi ->
                        if (rssi == null) {
                            penDown = false // gap: AP not heard in this scan
                        } else {
                            val p = Offset((offset + i) * step, yFor(rssi))
                            if (penDown) path.lineTo(p.x, p.y) else path.moveTo(p.x, p.y)
                            penDown = true
                            drawCircle(color, radius = 2.dp.toPx(), center = p)
                        }
                    }
                    val width = if (ap.bssid == active) 4.dp else 2.dp
                    drawPath(path, color, style = Stroke(width.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
        Text(
            "Last ${history.capacity} scans · newest on the right · tap a network to highlight it",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        Legend(aps, active, onHighlight, dark, Modifier.weight(0.8f))
    }
}

@Composable
private fun Legend(
    aps: List<AccessPoint>,
    active: String?,
    onHighlight: (String?) -> Unit,
    dark: Boolean,
    modifier: Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        itemsIndexed(aps, key = { _, ap -> ap.bssid }, contentType = { _, _ -> "legend" }) { i, ap ->
            val selected = ap.bssid == active
            Surface(
                shape = segmentShape(i, aps.size),
                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier
                        .clickable { onHighlight(if (selected) null else ap.bssid) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(12.dp).background(seriesColor(ap.bssid, dark), CircleShape))
                    Spacer(Modifier.width(12.dp))
                    Text(ap.displayName, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("ch ${ap.channel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(12.dp))
                    Text("${ap.rssi} dBm", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
