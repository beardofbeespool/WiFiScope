package app.wifiscope.ui.networks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.wifiscope.model.AccessPoint
import app.wifiscope.ui.ScanUiState
import app.wifiscope.ui.components.CenteredMessage
import app.wifiscope.ui.components.SectionLabel
import app.wifiscope.ui.components.SignalBadge
import app.wifiscope.ui.components.StatusCard
import app.wifiscope.ui.components.segmentShape
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NetworksScreen(
    state: ScanUiState,
    onRefresh: () -> Unit,
    onOpen: (AccessPoint) -> Unit,
    onClearFilter: () -> Unit,
    contentPadding: PaddingValues,
) {
    val pullState = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = state.status.isRefreshing,
        onRefresh = onRefresh,
        state = pullState,
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        // The expressive variant shows the morphing-shape loader instead of a spinner.
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pullState,
                isRefreshing = state.status.isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
    ) {
        when {
            !state.status.wifiEnabled ->
                CenteredMessage("Wi-Fi is off", body = "Turn on Wi-Fi to see nearby networks.")
            !state.hasScanned ->
                CenteredMessage("Scanning…", loading = true)
            state.all.isEmpty() && !state.status.locationEnabled ->
                CenteredMessage("Location is off", body = "Android hides Wi-Fi scan results while Location is switched off.")
            state.visible.isEmpty() ->
                CenteredMessage(
                    title = if (state.filter.isActive) "No networks match your filter" else "No networks found",
                    actionLabel = if (state.filter.isActive) "Clear filter" else null,
                    onAction = onClearFilter,
                )
            else -> NetworkList(state, onOpen)
        }
    }
}

@Composable
private fun NetworkList(state: ScanUiState, onOpen: (AccessPoint) -> Unit) {
    // PERFORMANCE: split once per new scan result, not on every recomposition.
    val (connected, others) = remember(state.visible) { state.visible.partition { it.isConnected } }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (!state.status.locationEnabled) {
            item(contentType = "status") { StatusCard(Icons.Rounded.LocationOff, "Location is off", "Some phones return partial or stale results without it.", Modifier.padding(top = 8.dp)) }
        }
        if (state.status.throttled) {
            item(contentType = "status") {
                StatusCard(
                    Icons.Rounded.Speed,
                    "Scans are being throttled",
                    "Android allows 4 scans every 2 minutes. For live updates, turn off " +
                        "\"Wi-Fi scan throttling\" in Developer options.",
                    Modifier.padding(top = 8.dp),
                )
            }
        }
        if (connected.isNotEmpty()) {
            item(key = "h-connected", contentType = "header") { SectionLabel("Connected") }
            itemsIndexed(connected, key = { _, ap -> "c-" + ap.bssid }, contentType = { _, _ -> "ap" }) { i, ap ->
                AccessPointRow(ap, i, connected.size, highlighted = true, onClick = { onOpen(ap) })
            }
        }
        item(key = "h-nearby", contentType = "header") { SectionLabel("Nearby · ${others.size}") }
        // key = stable identity (BSSID): lets Compose keep your scroll position and animate
        // moves when the order changes. contentType = "all these rows look alike", so a row
        // scrolled off-screen is recycled for the next one instead of being rebuilt.
        itemsIndexed(others, key = { _, ap -> ap.bssid }, contentType = { _, _ -> "ap" }) { i, ap ->
            AccessPointRow(ap, i, others.size, highlighted = false, onClick = { onOpen(ap) }, modifier = Modifier.animateItem())
        }
    }
}

/** One network. Most important info first: name + signal; details as a compact second line. */
@Composable
private fun AccessPointRow(
    ap: AccessPoint,
    index: Int,
    count: Int,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = segmentShape(index, count),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            Modifier.clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SignalBadge(ap.rssi)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        ap.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (ap.ssid.isBlank()) FontWeight.Normal else FontWeight.Medium,
                        color = if (ap.ssid.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        if (ap.security.isWeak) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        contentDescription = ap.security.label,
                        modifier = Modifier.size(16.dp),
                        tint = if (ap.security.isWeak) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    listOfNotNull("Ch ${ap.channelLabel}", ap.band.label, ap.width.label, ap.standard?.label).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${ap.bssid} · ${ap.security.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                formatDistance(ap.distanceMeters),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

fun formatDistance(meters: Double): String =
    if (meters < 10) String.format(Locale.getDefault(), "~%.1f m", meters) else String.format(Locale.getDefault(), "~%.0f m", meters)

