package app.wifiscope.ui.rating

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.wifiscope.model.ChannelRater
import app.wifiscope.model.ChannelScore
import app.wifiscope.model.WifiBand
import app.wifiscope.ui.ScanUiState
import app.wifiscope.ui.components.ConnectedChoice
import app.wifiscope.ui.components.SectionLabel
import app.wifiscope.ui.components.segmentShape

/** Answers "which channel should I put my router on?" */
@Composable
fun ChannelRatingScreen(
    state: ScanUiState,
    band: WifiBand,
    bands: List<WifiBand>,
    onBandChange: (WifiBand) -> Unit,
    contentPadding: PaddingValues,
) {
    // remember(...) recomputes only when the scan results or band change.
    val scores = remember(state.all, band) { ChannelRater.rate(band, state.all) }
    val best = remember(scores, band) { ChannelRater.recommend(band, scores) }
    val neighbours = state.all.count { it.band == band && !it.isConnected }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item { ConnectedChoice(bands, band, { it.label }, onBandChange, Modifier.padding(vertical = 8.dp)) }
        item { Recommendation(best, neighbours, band) }
        item { SectionLabel("All channels") }
        itemsIndexed(scores, key = { _, s -> s.channel }, contentType = { _, _ -> "channel" }) { i, score ->
            ChannelRow(score, segmentShapeIndex = i, count = scores.size)
        }
    }
}

@Composable
private fun Recommendation(best: List<ChannelScore>, neighbours: Int, band: WifiBand) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("Best channels", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.size(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                best.forEach { score ->
                    Box(
                        Modifier.size(64.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(Modifier.fillMaxSize(), shape = CircleShape, color = MaterialTheme.colorScheme.primary) {}
                        Text(
                            "${score.channel}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
            Spacer(Modifier.size(12.dp))
            val note = if (band == WifiBand.GHZ_2_4) " On 2.4 GHz only 1, 6 and 11 avoid overlapping each other." else ""
            Text(
                "Based on $neighbours nearby ${band.label} networks (your connected one is ignored).$note",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun ChannelRow(score: ChannelScore, segmentShapeIndex: Int, count: Int) {
    Surface(
        shape = segmentShape(segmentShapeIndex, count),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${score.channel}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.width(52.dp),
            )
            Column(Modifier.weight(1f)) {
                Stars(score.stars)
                Text(
                    when {
                        score.apCount == 0 -> "Clear"
                        else -> "${score.apCount} overlapping · loudest ${score.strongestRssi} dBm"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Stars(stars: Int) {
    Row(Modifier.clearAndSetSemantics { contentDescription = "$stars of 5 stars" }) {
        repeat(5) { i ->
            Icon(
                if (i < stars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (i < stars) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            )
        }
    }
}
