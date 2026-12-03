package app.wifiscope.ui.graphs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import app.wifiscope.model.AccessPoint
import app.wifiscope.model.WifiBand
import app.wifiscope.ui.ScanUiState
import app.wifiscope.ui.components.CenteredMessage
import app.wifiscope.ui.components.ConnectedChoice
import app.wifiscope.ui.graphs.SignalScale.drawGrid
import app.wifiscope.ui.graphs.SignalScale.yFor
import app.wifiscope.ui.theme.isDarkTheme
import app.wifiscope.ui.theme.seriesColor

@Composable
fun ChannelGraphScreen(
    state: ScanUiState,
    band: WifiBand,
    bands: List<WifiBand>,
    onBandChange: (WifiBand) -> Unit,
    contentPadding: PaddingValues,
) {
    Column(Modifier.fillMaxSize().padding(contentPadding)) {
        ConnectedChoice(bands, band, { it.label }, onBandChange, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        val aps = state.visible.filter { it.band == band }
        if (aps.isEmpty()) {
            CenteredMessage("No ${band.label} networks", body = if (state.filter.isActive) "Your filter may be hiding some." else null, modifier = Modifier.weight(1f))
        } else {
            ChannelGraph(band, aps, Modifier.weight(1f).fillMaxWidth().padding(end = 8.dp))
            Text(
                "Each shape is one network: its width is the spectrum it uses, its height is signal strength." +
                    if (band != WifiBand.GHZ_2_4) " Scroll sideways to see all channels." else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
private fun ChannelGraph(band: WifiBand, aps: List<AccessPoint>, modifier: Modifier) {
    // PERFORMANCE: a bigger cache lets network-name labels be re-used across scans
    // instead of re-measuring the same text every few seconds.
    val measurer = rememberTextMeasurer(cacheSize = 64)
    val dark = isDarkTheme()
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val axisStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val nameStyle = MaterialTheme.typography.labelSmall
    // Draw weak signals first so strong ones end up on top.
    val ordered = aps.sortedBy { it.rssi }
    val first = band.graphRange.first
    val span = (band.graphRange.last - first).toFloat()

    Row(modifier) {
        SignalAxis()
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
            // 5 & 6 GHz cover hundreds of MHz — give each MHz at least 1.4dp and let it scroll.
            val graphWidth = max(maxWidth, (span * 1.4f).dp)
            Canvas(Modifier.horizontalScroll(rememberScrollState()).width(graphWidth).fillMaxHeight()) {
                fun x(freq: Int) = (freq - first) / span * size.width
                drawGrid(gridColor)

                // Channel numbers along the bottom, skipping any that would overlap.
                var lastLabelX = -1000f
                for (ch in band.candidateChannels) {
                    val cx = x(band.frequencyOf(ch))
                    if (cx - lastLabelX >= 26.dp.toPx()) {
                        drawLabel(measurer, "$ch", axisStyle, cx, size.height - SignalScale.BottomPadding.toPx() + 6.dp.toPx())
                        lastLabelX = cx
                    }
                }

                // One trapezoid per access point.
                val floor = yFor(SignalScale.MIN_DBM)
                for (ap in ordered) {
                    val color = seriesColor(ap.bssid, dark)
                    val ramp = minOf(5, ap.width.mhz / 4) // sloped sides, like a real spectrum mask
                    val top = yFor(ap.rssi)
                    val path =
                        Path().apply {
                            moveTo(x(ap.lowFrequency), floor)
                            lineTo(x(ap.lowFrequency + ramp), top)
                            lineTo(x(ap.highFrequency - ramp), top)
                            lineTo(x(ap.highFrequency), floor)
                        }
                    drawPath(path, color.copy(alpha = 0.16f))
                    drawPath(path, color, style = Stroke(width = (if (ap.isConnected) 3.5f else 2f).dp.toPx()))
                    drawLabel(
                        measurer,
                        ap.displayName,
                        nameStyle.copy(color = color),
                        x(ap.centerFrequency),
                        top - 16.dp.toPx(),
                    )
                }
                // Baseline
                drawLine(gridColor, Offset(0f, floor), Offset(size.width, floor), strokeWidth = 1.5.dp.toPx())
            }
        }
    }
}
