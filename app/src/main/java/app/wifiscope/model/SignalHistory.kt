package app.wifiscope.model

/**
 * Remembers the last [capacity] RSSI readings for every BSSID, for the time graph.
 *
 * All lists are kept the same length ([sampleCount]) so index i means "the same
 * scan" across every AP. A null entry means "not heard in that scan".
 * It's immutable: record() returns a *new* history, which plays nicely with Compose.
 */
data class SignalHistory(
    val series: Map<String, List<Int?>> = emptyMap(),
    val sampleCount: Int = 0,
    val capacity: Int = 60,
) {
    fun record(accessPoints: List<AccessPoint>): SignalHistory {
        val now = accessPoints.associate { it.bssid to it.rssi }
        val next =
            (series.keys + now.keys).associateWith { bssid ->
                val old = series[bssid] ?: List(sampleCount) { null } // pad newcomers so indexes line up
                (old + now[bssid]).takeLast(capacity)
            }.filterValues { samples -> samples.any { it != null } } // forget APs gone for the whole window
        return copy(series = next, sampleCount = minOf(sampleCount + 1, capacity))
    }
}
