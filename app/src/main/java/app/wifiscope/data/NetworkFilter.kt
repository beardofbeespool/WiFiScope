package app.wifiscope.data

import app.wifiscope.model.AccessPoint
import app.wifiscope.model.Security
import app.wifiscope.model.SignalQuality
import app.wifiscope.model.WifiBand

/** What the user wants to see. Empty sets mean "no restriction". */
data class NetworkFilter(
    val query: String = "",
    val bands: Set<WifiBand> = emptySet(),
    val minQuality: SignalQuality = SignalQuality.POOR, // POOR = show everything
    val securities: Set<Security> = emptySet(),
) {
    val isActive: Boolean
        get() = query.isNotBlank() || bands.isNotEmpty() || minQuality != SignalQuality.POOR || securities.isNotEmpty()

    fun matches(ap: AccessPoint): Boolean =
        (query.isBlank() || ap.displayName.contains(query.trim(), ignoreCase = true) || ap.bssid.contains(query.trim(), ignoreCase = true)) &&
            (bands.isEmpty() || ap.band in bands) &&
            ap.rssi >= minQuality.minRssi &&
            (securities.isEmpty() || ap.security in securities)
}

fun List<AccessPoint>.sortedFor(order: SortOrder): List<AccessPoint> =
    when (order) {
        SortOrder.SIGNAL -> sortedByDescending { it.rssi }
        SortOrder.NAME -> sortedWith(compareBy<AccessPoint>({ it.ssid.isBlank() }, { it.ssid.lowercase() }).thenByDescending { it.rssi })
        SortOrder.CHANNEL -> sortedWith(compareBy<AccessPoint>({ it.band }, { it.channel }).thenByDescending { it.rssi })
    }
