package app.wifiscope.model

/** How good one channel looks right now. */
data class ChannelScore(
    val channel: Int,
    val apCount: Int,          // how many neighbouring APs overlap it
    val strongestRssi: Int?,   // loudest of those neighbours, or null if none
    val stars: Int,            // 1 (crowded) .. 5 (clear)
)

/**
 * Rates channels by how much *interference* they would get.
 *
 * Idea: every neighbouring AP whose spectrum overlaps a 20 MHz channel adds a
 * penalty. Loud neighbours count more than faint ones:
 *     weight = (rssi + 95) / 45, clamped to 0..1
 * so an AP at -50 dBm counts as 1.0 and one at -95 dBm counts as 0.
 * The total penalty is then bucketed into 1–5 stars.
 *
 * Your own connected AP is ignored — you're choosing where to *move* it.
 */
object ChannelRater {
    fun rate(band: WifiBand, accessPoints: List<AccessPoint>): List<ChannelScore> {
        val neighbours = accessPoints.filter { it.band == band && !it.isConnected }
        return band.candidateChannels.map { channel ->
            val center = band.frequencyOf(channel)
            val overlapping = neighbours.filter { it.overlaps(center - 10, center + 10) }
            val penalty = overlapping.sumOf { ((it.rssi + 95) / 45.0).coerceIn(0.0, 1.0) }
            ChannelScore(
                channel = channel,
                apCount = overlapping.size,
                strongestRssi = overlapping.maxOfOrNull { it.rssi },
                stars = starsFor(penalty),
            )
        }
    }

    /**
     * Picks up to 3 best channels. On 2.4 GHz only 1, 6 and 11 are recommended
     * because they're the only three that don't overlap each other.
     */
    fun recommend(band: WifiBand, scores: List<ChannelScore>): List<ChannelScore> {
        val pool = if (band == WifiBand.GHZ_2_4) scores.filter { it.channel in setOf(1, 6, 11) } else scores
        return pool
            .sortedWith(compareByDescending<ChannelScore> { it.stars }.thenBy { it.apCount }.thenBy { it.strongestRssi ?: -200 })
            .take(3)
    }

    internal fun starsFor(penalty: Double): Int =
        when {
            penalty < 0.25 -> 5
            penalty < 0.75 -> 4
            penalty < 1.5 -> 3
            penalty < 2.5 -> 2
            else -> 1
        }
}
