package app.wifiscope.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.wifiscope.data.AppSettings
import app.wifiscope.data.NetworkFilter
import app.wifiscope.data.ScanSnapshot
import app.wifiscope.data.SettingsRepository
import app.wifiscope.data.SortOrder
import app.wifiscope.data.ThemeMode
import app.wifiscope.data.WifiScanner
import app.wifiscope.data.sortedFor
import app.wifiscope.data.toCsv
import app.wifiscope.model.AccessPoint
import app.wifiscope.model.SignalHistory
import app.wifiscope.model.WifiBand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Everything the screens need to draw, in one immutable object. */
data class ScanUiState(
    val all: List<AccessPoint> = emptyList(),     // every AP heard, sorted
    val visible: List<AccessPoint> = emptyList(), // after the user's filter
    val history: SignalHistory = SignalHistory(),
    val filter: NetworkFilter = NetworkFilter(),
    val hasScanned: Boolean = false,
    val status: ScanStatus = ScanStatus(),
)

data class ScanStatus(
    val isPaused: Boolean = false,
    val isRefreshing: Boolean = false,
    val throttled: Boolean = false,
    val wifiEnabled: Boolean = true,
    val locationEnabled: Boolean = true,
)

/**
 * The ViewModel outlives screen rotations, so scanning state isn't lost.
 * Pattern used: private MutableStateFlows hold raw state → combine() merges them
 * into one public StateFlow<ScanUiState> → Compose collects it and redraws.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val scanner = WifiScanner(application)
    private val settingsRepo = SettingsRepository(application)

    val supportedBands: List<WifiBand> = scanner.supportedBands()

    val settings: StateFlow<AppSettings> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val snapshot = MutableStateFlow<ScanSnapshot?>(null)
    private val history = MutableStateFlow(SignalHistory())
    private val filter = MutableStateFlow(NetworkFilter())
    private val status = MutableStateFlow(ScanStatus())

    val uiState: StateFlow<ScanUiState> =
        combine(snapshot, history, filter, status, settings) { snap, hist, f, st, s ->
            val all = snap?.accessPoints.orEmpty().sortedFor(s.sortOrder)
            ScanUiState(
                all = all,
                visible = all.filter(f::matches),
                history = hist,
                filter = f,
                hasScanned = snap != null,
                status = st,
            )
        }
            // PERFORMANCE: sorting/filtering runs on a background thread pool
            // (Dispatchers.Default), so it never competes with drawing frames on the main thread.
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScanUiState())

    // ---- Scan loop --------------------------------------------------------------

    private var inForeground = false
    private var scanJob: Job? = null

    /** Called by the UI when the app becomes visible / hidden. We never scan in the background. */
    fun setForeground(foreground: Boolean) {
        inForeground = foreground
        updateScanLoop()
    }

    fun togglePause() {
        status.update { it.copy(isPaused = !it.isPaused) }
        updateScanLoop()
    }

    private fun updateScanLoop() {
        val shouldRun = inForeground && !status.value.isPaused
        if (shouldRun && scanJob?.isActive != true) {
            scanJob = viewModelScope.launch { scanLoop() }
        } else if (!shouldRun) {
            scanJob?.cancel()
            scanJob = null
        }
    }

    private suspend fun scanLoop() =
        coroutineScope {
            // Child coroutine: refresh whenever Android says new results exist.
            launch { scanner.scanCompleted().collect { refresh() } }
            refresh() // show whatever is cached immediately
            while (isActive) {
                val accepted = scanner.requestScan()
                status.update { it.copy(throttled = !accepted) }
                delay(settings.value.scanIntervalSeconds * 1_000L)
            }
        }

    /** Pull-to-refresh: ask for a scan and wait (max 8 s) for the results. */
    fun refreshNow() {
        if (status.value.isRefreshing) return
        status.update { it.copy(isRefreshing = true) }
        viewModelScope.launch {
            val accepted = scanner.requestScan()
            status.update { it.copy(throttled = !accepted) }
            if (accepted) withTimeoutOrNull(8_000) { scanner.scanCompleted().first() } else delay(400)
            refresh()
        }
    }

    private suspend fun refresh() {
        // PERFORMANCE: reading scan results is a call into Android's Wi-Fi system service
        // (inter-process, can take several ms) — do it and the history maths on an IO thread
        // so a scan landing mid-scroll can't cause a dropped frame.
        val snap = withContext(Dispatchers.IO) { scanner.read() }
        val newHistory = withContext(Dispatchers.Default) { history.value.record(snap.accessPoints) }
        snapshot.value = snap
        history.value = newHistory
        status.update {
            it.copy(
                isRefreshing = false,
                wifiEnabled = scanner.isWifiEnabled,
                locationEnabled = scanner.isLocationEnabled,
            )
        }
    }

    // ---- User actions -----------------------------------------------------------

    fun updateFilter(newFilter: NetworkFilter) {
        filter.value = newFilter
    }

    fun exportCsv(): String = uiState.value.visible.toCsv()

    fun setScanInterval(seconds: Int) = viewModelScope.launch { settingsRepo.setScanInterval(seconds) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { settingsRepo.setDynamicColor(enabled) }
    fun setKeepScreenOn(enabled: Boolean) = viewModelScope.launch { settingsRepo.setKeepScreenOn(enabled) }
    fun setSortOrder(order: SortOrder) = viewModelScope.launch { settingsRepo.setSortOrder(order) }
}
