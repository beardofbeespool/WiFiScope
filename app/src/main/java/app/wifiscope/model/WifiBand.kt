package app.wifiscope.model

/**
 * The three Wi-Fi radio bands.
 *
 * Wi-Fi "channels" are just labels for frequencies. Each band has a simple formula:
 *   frequency (MHz) = base + channel * 5
 * so channel 6 on 2.4 GHz = 2407 + 6*5 = 2437 MHz.
 *
 * @param graphRange the frequency span (MHz) drawn on the channel graph's x-axis.
 * @param candidateChannels the 20 MHz channels we rate / label. (Real availability
 *        depends on your country; we show the commonly-used superset.)
 */
enum class WifiBand(
    val label: String,
    val frequencyRange: IntRange,
    val graphRange: IntRange,
    val candidateChannels: List<Int>,
) {
    GHZ_2_4(
        label = "2.4 GHz",
        frequencyRange = 2400..2500,
        graphRange = 2400..2496,
        candidateChannels = (1..13).toList(),
    ),
    GHZ_5(
        label = "5 GHz",
        frequencyRange = 4900..5900,
        graphRange = 5150..5895,
        candidateChannels = (36..64 step 4) + (100..144 step 4) + (149..177 step 4),
    ),
    GHZ_6(
        label = "6 GHz",
        frequencyRange = 5925..7125,
        graphRange = 5945..7125,
        candidateChannels = (1..233 step 4).toList(),
    ),
    ;

    /** Converts a frequency in MHz to this band's channel number. */
    fun channelOf(frequency: Int): Int =
        when (this) {
            GHZ_2_4 -> if (frequency == 2484) 14 else (frequency - 2407) / 5
            GHZ_5 -> (frequency - 5000) / 5
            GHZ_6 -> if (frequency == 5935) 2 else (frequency - 5950) / 5
        }

    /** The reverse: a channel number to its centre frequency in MHz. */
    fun frequencyOf(channel: Int): Int =
        when (this) {
            GHZ_2_4 -> if (channel == 14) 2484 else 2407 + channel * 5
            GHZ_5 -> 5000 + channel * 5
            GHZ_6 -> if (channel == 2) 5935 else 5950 + channel * 5
        }

    companion object {
        fun fromFrequency(frequency: Int): WifiBand? = entries.firstOrNull { frequency in it.frequencyRange }
    }
}
