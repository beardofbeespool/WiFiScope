package app.wifiscope.model

/** Wi-Fi generation, from Android's ScanResult.wifiStandard (Android 11+ only). */
enum class WifiStandard(val code: Int, val label: String) {
    WIFI_4(4, "Wi-Fi 4"),   // 802.11n
    WIFI_5(5, "Wi-Fi 5"),   // 802.11ac
    WIFI_6(6, "Wi-Fi 6"),   // 802.11ax
    WIFI_7(8, "Wi-Fi 7"),   // 802.11be
    ;

    companion object {
        fun fromCode(code: Int): WifiStandard? = entries.firstOrNull { it.code == code }
    }
}

/**
 * One radio we can hear. This is our own clean model, decoupled from Android's
 * ScanResult so the logic is easy to test on a plain JVM.
 */
data class AccessPoint(
    val ssid: String,              // network name; blank when hidden
    val bssid: String,             // the radio's MAC address — unique per AP
    val band: WifiBand,
    val primaryFrequency: Int,     // MHz
    val centerFrequency: Int,      // MHz, centre of the whole (possibly wide) channel
    val width: ChannelWidth,
    val rssi: Int,                 // dBm
    val security: Security,
    val capabilities: String,      // raw text from Android, shown in details
    val standard: WifiStandard?,
    val supportsRtt: Boolean,      // 802.11mc: can measure precise distance
    val isConnected: Boolean,
) {
    val displayName: String get() = ssid.ifBlank { "Hidden network" }
    val channel: Int get() = band.channelOf(primaryFrequency)
    val centerChannel: Int get() = band.channelOf(centerFrequency)
    val quality: SignalQuality get() = SignalQuality.from(rssi)
    val distanceMeters: Double get() = estimateDistanceMeters(primaryFrequency, rssi)

    /** Lowest and highest frequency this AP occupies. */
    val lowFrequency: Int get() = centerFrequency - width.mhz / 2
    val highFrequency: Int get() = centerFrequency + width.mhz / 2

    /** True if this AP's spectrum overlaps the given [from]..[to] MHz range. */
    fun overlaps(from: Int, to: Int): Boolean = lowFrequency < to && highFrequency > from

    /** "36" or, for wide channels, "36 (42)" — primary (centre). */
    val channelLabel: String
        get() = if (centerChannel != channel) "$channel ($centerChannel)" else "$channel"
}
