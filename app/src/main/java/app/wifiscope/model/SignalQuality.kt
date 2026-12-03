package app.wifiscope.model

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow

/**
 * Signal strength is reported as RSSI in dBm — a negative number where closer to 0
 * is stronger. Rough real-world meaning:
 *   -50 or better  excellent   |  -60 good  |  -70 fair (fine for browsing)
 *   -80 weak (drop-outs)        |  below that, barely usable
 */
enum class SignalQuality(val label: String, val minRssi: Int, val bars: Int) {
    EXCELLENT("Excellent", -50, 4),
    GOOD("Good", -60, 3),
    FAIR("Fair", -70, 2),
    WEAK("Weak", -80, 1),
    POOR("Poor", Int.MIN_VALUE, 0),
    ;

    companion object {
        fun from(rssi: Int): SignalQuality = entries.first { rssi >= it.minRssi }
    }
}

/**
 * Rough distance estimate using the free-space path loss formula:
 *   distance(m) = 10 ^ ((27.55 - 20·log10(freq MHz) + |rssi|) / 20)
 * "Free space" means no walls, so indoors this is only a ballpark figure.
 */
fun estimateDistanceMeters(frequencyMhz: Int, rssi: Int): Double =
    10.0.pow((27.55 - 20 * log10(frequencyMhz.toDouble()) + abs(rssi)) / 20.0)
