package app.wifiscope.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import app.wifiscope.model.AccessPoint
import app.wifiscope.model.ChannelWidth
import app.wifiscope.model.Security
import app.wifiscope.model.WifiBand
import app.wifiscope.model.WifiStandard
import app.wifiscope.model.centerFrequency
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Everything one read of the radio gives us. */
data class ScanSnapshot(
    val accessPoints: List<AccessPoint>,
    val timestampMillis: Long,
)

/**
 * Thin wrapper around Android's WifiManager.
 *
 * How Wi-Fi scanning works on Android:
 *  1. We *ask* for a scan with startScan(). Android may refuse — since Android 9 a
 *     foreground app is limited to 4 scans every 2 minutes ("scan throttling").
 *  2. When any scan finishes (ours, or one the system did), Android sends the
 *     SCAN_RESULTS_AVAILABLE broadcast.
 *  3. We then read wifiManager.scanResults, which is always the latest cached list.
 */
class WifiScanner(context: Context) {
    private val appContext = context.applicationContext
    // getSystemService can return null in theory (e.g. emulators without Wi-Fi), so we fail loudly.
    private val wifiManager: WifiManager = requireNotNull(appContext.getSystemService(WifiManager::class.java))
    private val locationManager: LocationManager = requireNotNull(appContext.getSystemService(LocationManager::class.java))

    val isWifiEnabled: Boolean get() = wifiManager.isWifiEnabled

    /** Many phones return no results while Location is switched off. */
    val isLocationEnabled: Boolean get() = LocationManagerCompat.isLocationEnabled(locationManager)

    fun supportedBands(): List<WifiBand> =
        buildList {
            add(WifiBand.GHZ_2_4)
            if (wifiManager.is5GHzBandSupported) add(WifiBand.GHZ_5)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wifiManager.is6GHzBandSupported) add(WifiBand.GHZ_6)
        }

    /** Asks Android for a fresh scan. Returns false if it was throttled/refused. */
    @Suppress("DEPRECATION") // still the only public way to trigger a scan
    fun requestScan(): Boolean = runCatching { wifiManager.startScan() }.getOrDefault(false)

    /**
     * A Flow that emits whenever new scan results are ready.
     * callbackFlow turns a classic callback (BroadcastReceiver) into a coroutine Flow;
     * awaitClose unregisters the receiver when nobody is collecting any more.
     */
    fun scanCompleted(): Flow<Unit> =
        callbackFlow {
            val receiver =
                object : BroadcastReceiver() {
                    override fun onReceive(context: Context, intent: Intent) {
                        trySend(Unit)
                    }
                }
            ContextCompat.registerReceiver(
                appContext,
                receiver,
                IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION),
                ContextCompat.RECEIVER_NOT_EXPORTED, // system broadcasts still arrive
            )
            awaitClose { appContext.unregisterReceiver(receiver) }
        }

    /** Reads the latest results Android has cached and converts them to our model. */
    @Suppress("MissingPermission") // the UI only starts scanning after permission is granted
    fun read(): ScanSnapshot {
        val connectedBssid = connectedBssid()
        val results = runCatching { wifiManager.scanResults }.getOrNull().orEmpty()
        return ScanSnapshot(
            accessPoints = results.mapNotNull { it.toAccessPoint(connectedBssid) },
            timestampMillis = System.currentTimeMillis(),
        )
    }

    @Suppress("DEPRECATION") // connectionInfo is deprecated but still works and is far simpler
    private fun connectedBssid(): String? =
        wifiManager.connectionInfo
            ?.bssid
            ?.lowercase()
            ?.takeIf { it != "02:00:00:00:00:00" } // placeholder Android returns without permission
}

/** Converts Android's ScanResult into our AccessPoint (null if band is unknown). */
@Suppress("DEPRECATION") // SSID/BSSID fields: replacements need API 33
internal fun ScanResult.toAccessPoint(connectedBssid: String?): AccessPoint? {
    val band = WifiBand.fromFrequency(frequency) ?: return null
    val width = ChannelWidth.fromCode(channelWidth)
    val bssidLower = BSSID.orEmpty().lowercase()
    return AccessPoint(
        ssid = SSID.orEmpty().removeSurrounding("\""),
        bssid = bssidLower,
        band = band,
        primaryFrequency = frequency,
        centerFrequency = centerFrequency(frequency, width, centerFreq0, centerFreq1),
        width = width,
        rssi = level,
        security = Security.fromCapabilities(capabilities.orEmpty()),
        capabilities = capabilities.orEmpty(),
        standard = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) WifiStandard.fromCode(wifiStandard) else null,
        supportsRtt = is80211mcResponder,
        isConnected = connectedBssid != null && bssidLower == connectedBssid,
    )
}
