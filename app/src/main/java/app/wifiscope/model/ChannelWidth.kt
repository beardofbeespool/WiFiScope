package app.wifiscope.model

import kotlin.math.abs

/**
 * How much spectrum an access point occupies. Wider = faster, but more likely to
 * collide with neighbours. [code] matches Android's ScanResult.CHANNEL_WIDTH_* constants.
 */
enum class ChannelWidth(val code: Int, val mhz: Int, val label: String) {
    MHZ_20(0, 20, "20 MHz"),
    MHZ_40(1, 40, "40 MHz"),
    MHZ_80(2, 80, "80 MHz"),
    MHZ_160(3, 160, "160 MHz"),
    MHZ_80_PLUS_80(4, 80, "80+80 MHz"),
    MHZ_320(5, 320, "320 MHz"),
    ;

    companion object {
        fun fromCode(code: Int): ChannelWidth = entries.firstOrNull { it.code == code } ?: MHZ_20
    }
}

/**
 * Works out the centre of the block of spectrum an AP is using.
 *
 * Android gives us the *primary* frequency plus up to two "centre" hints
 * (centerFreq0/centerFreq1), but drivers fill those in inconsistently. So we try the
 * candidates in order and only accept one that actually lies within half a channel
 * width of the primary frequency — otherwise we fall back to the primary.
 */
fun centerFrequency(primary: Int, width: ChannelWidth, center0: Int, center1: Int): Int {
    val candidates =
        when (width) {
            ChannelWidth.MHZ_20 -> emptyList()
            ChannelWidth.MHZ_40, ChannelWidth.MHZ_80, ChannelWidth.MHZ_80_PLUS_80 -> listOf(center0)
            ChannelWidth.MHZ_160, ChannelWidth.MHZ_320 -> listOf(center1, center0)
        }
    val half = width.mhz / 2
    return candidates.firstOrNull { it > 0 && abs(it - primary) < half } ?: primary
}
