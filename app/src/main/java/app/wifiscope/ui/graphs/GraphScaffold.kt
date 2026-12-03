package app.wifiscope.ui.graphs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared vertical scale for both graphs: signal strength from -100 dBm (bottom)
 * to -20 dBm (top). Both the fixed y-axis and the (scrollable) plot use the same
 * padding, so the gridlines line up.
 */
object SignalScale {
    const val MIN_DBM = -100
    const val MAX_DBM = -20
    val TopPadding: Dp = 28.dp     // room for network name labels
    val BottomPadding: Dp = 28.dp  // room for channel numbers

    /** Converts a dBm value to a y pixel position inside a canvas of the given height. */
    fun DrawScope.yFor(dbm: Int): Float {
        val top = TopPadding.toPx()
        val plot = size.height - top - BottomPadding.toPx()
        val fraction = (MAX_DBM - dbm.coerceIn(MIN_DBM, MAX_DBM)).toFloat() / (MAX_DBM - MIN_DBM)
        return top + fraction * plot
    }

    /** Light horizontal gridlines every 10 dBm. */
    fun DrawScope.drawGrid(color: Color) {
        for (dbm in MIN_DBM..MAX_DBM step 10) {
            val y = yFor(dbm)
            drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
    }
}

/** Fixed column of dBm labels on the left of a graph. */
@Composable
fun SignalAxis(modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    Canvas(modifier.width(36.dp).fillMaxHeight()) {
        with(SignalScale) {
            for (dbm in SignalScale.MIN_DBM..SignalScale.MAX_DBM step 10) {
                val layout = measurer.measure("$dbm", style)
                drawText(layout, topLeft = Offset(size.width - layout.size.width - 4.dp.toPx(), yFor(dbm) - layout.size.height / 2f))
            }
        }
    }
}

/** Draws [text] centred horizontally on [x], kept inside the canvas. */
fun DrawScope.drawLabel(measurer: TextMeasurer, text: String, style: TextStyle, x: Float, y: Float) {
    val layout = measurer.measure(text, style, maxLines = 1)
    val left = (x - layout.size.width / 2f).coerceIn(0f, (size.width - layout.size.width).coerceAtLeast(0f))
    drawText(layout, topLeft = Offset(left, y))
}

