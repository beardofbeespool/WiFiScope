package app.wifiscope.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.wifiscope.data.NetworkFilter
import app.wifiscope.data.shareText
import app.wifiscope.model.WifiBand
import app.wifiscope.ui.filter.FilterSheet
import app.wifiscope.ui.graphs.ChannelGraphScreen
import app.wifiscope.ui.graphs.TimeGraphScreen
import app.wifiscope.ui.networks.NetworkDetailSheet
import app.wifiscope.ui.networks.NetworksScreen
import app.wifiscope.ui.rating.ChannelRatingScreen
import app.wifiscope.ui.settings.SettingsScreen

/** The four main destinations, shown in the bottom navigation bar. */
enum class Tab(val label: String, val title: String, val icon: ImageVector) {
    NETWORKS("Networks", "Nearby networks", Icons.Rounded.Wifi),
    CHANNELS("Channels", "Channel graph", Icons.Rounded.BarChart),
    TIME("Time", "Signal over time", Icons.Rounded.Timeline),
    RATING("Rating", "Channel rating", Icons.Rounded.StarRate),
}

/**
 * Root of the UI. Navigation is just a [Tab] in a variable: for 4 flat tabs plus one
 * settings screen, a navigation library would add more complexity than it removes.
 * rememberSaveable keeps these values across rotation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WifiScopeApp(vm: MainViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var tab by rememberSaveable { mutableStateOf(Tab.NETWORKS) }
    var band by rememberSaveable { mutableStateOf(vm.supportedBands.first()) }
    var highlighted by rememberSaveable { mutableStateOf<String?>(null) }
    var detailBssid by rememberSaveable { mutableStateOf<String?>(null) }
    var showFilter by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }

    // Scan only while the app is visible (STARTED); stop when it goes to the background.
    LifecycleStartEffect(Unit) {
        vm.setForeground(true)
        onStopOrDispose { vm.setForeground(false) }
    }

    // "Keep screen on" — a View flag that stops the display from sleeping.
    val view = LocalView.current
    DisposableEffect(settings.keepScreenOn) {
        view.keepScreenOn = settings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    if (showSettings) {
        BackHandler { showSettings = false }
        SettingsScreen(
            settings = settings,
            onBack = { showSettings = false },
            onScanInterval = { vm.setScanInterval(it) },
            onSortOrder = { vm.setSortOrder(it) },
            onThemeMode = { vm.setThemeMode(it) },
            onDynamicColor = { vm.setDynamicColor(it) },
            onKeepScreenOn = { vm.setKeepScreenOn(it) },
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(tab.title)
                        val subtitle =
                            when {
                                state.status.isPaused -> "Paused"
                                !state.hasScanned -> "Scanning…"
                                state.filter.isActive -> "${state.visible.size} of ${state.all.size} networks"
                                else -> "${state.all.size} networks"
                            }
                        Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                actions = {
                    IconButton(onClick = { showFilter = true }) {
                        BadgedBox(badge = { if (state.filter.isActive) Badge() }) {
                            Icon(Icons.Rounded.FilterList, contentDescription = "Filter")
                        }
                    }
                    IconButton(onClick = vm::togglePause) {
                        if (state.status.isPaused) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume scanning")
                        } else {
                            Icon(Icons.Rounded.Pause, contentDescription = "Pause scanning")
                        }
                    }
                    IconButton(onClick = { menuOpen = true }) { Icon(Icons.Rounded.MoreVert, contentDescription = "More") }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Export as CSV") },
                            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                context.shareText("Wi-Fi scan", vm.exportCsv())
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Settings") },
                            leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                showSettings = true
                            },
                        )
                    }
                },
            )
        },
        bottomBar = {
            // M3 Expressive's shorter, flatter navigation bar.
            ShortNavigationBar {
                Tab.entries.forEach { t ->
                    ShortNavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = null) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
    ) { padding ->
        val bands = vm.supportedBands
        val onBand: (WifiBand) -> Unit = { band = it }
        when (tab) {
            Tab.NETWORKS ->
                NetworksScreen(
                    state = state,
                    onRefresh = vm::refreshNow,
                    onOpen = { detailBssid = it.bssid },
                    onClearFilter = { vm.updateFilter(NetworkFilter()) },
                    contentPadding = padding,
                )
            Tab.CHANNELS -> ChannelGraphScreen(state, band, bands, onBand, padding)
            Tab.TIME -> TimeGraphScreen(state, band, bands, onBand, highlighted, { highlighted = it }, padding)
            Tab.RATING -> ChannelRatingScreen(state, band, bands, onBand, padding)
        }
    }

    // Bottom sheets live outside the Scaffold so they overlay everything.
    state.all.firstOrNull { it.bssid == detailBssid }?.let { ap ->
        NetworkDetailSheet(
            ap = ap,
            onDismiss = { detailBssid = null },
            onShowInTimeGraph = {
                highlighted = ap.bssid
                band = ap.band
                tab = Tab.TIME
                detailBssid = null
            },
        )
    }
    if (showFilter) {
        FilterSheet(
            filter = state.filter,
            bands = vm.supportedBands,
            onChange = vm::updateFilter,
            onDismiss = { showFilter = false },
        )
    }
}
