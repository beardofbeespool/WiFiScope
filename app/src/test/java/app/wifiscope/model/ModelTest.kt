package app.wifiscope.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Plain JVM unit tests (no phone needed): run with ./gradlew test
 * They pin down the Wi-Fi maths so later refactors can't silently break it.
 */
class ModelTest {
    private fun ap(
        bssid: String,
        freq: Int,
        rssi: Int,
        width: ChannelWidth = ChannelWidth.MHZ_20,
        center: Int = freq,
        connected: Boolean = false,
    ) = AccessPoint(
        ssid = bssid, bssid = bssid, band = WifiBand.fromFrequency(freq)!!,
        primaryFrequency = freq, centerFrequency = center, width = width, rssi = rssi,
        security = Security.WPA2, capabilities = "", standard = null, supportsRtt = false, isConnected = connected,
    )

    @Test fun `channel and frequency convert both ways`() {
        assertEquals(1, WifiBand.GHZ_2_4.channelOf(2412))
        assertEquals(6, WifiBand.GHZ_2_4.channelOf(2437))
        assertEquals(14, WifiBand.GHZ_2_4.channelOf(2484))
        assertEquals(36, WifiBand.GHZ_5.channelOf(5180))
        assertEquals(1, WifiBand.GHZ_6.channelOf(5955))
        for (band in WifiBand.entries) {
            for (ch in band.candidateChannels) assertEquals(ch, band.channelOf(band.frequencyOf(ch)))
        }
    }

    @Test fun `band is found from frequency`() {
        assertEquals(WifiBand.GHZ_2_4, WifiBand.fromFrequency(2437))
        assertEquals(WifiBand.GHZ_5, WifiBand.fromFrequency(5745))
        assertEquals(WifiBand.GHZ_6, WifiBand.fromFrequency(6115))
        assertNull(WifiBand.fromFrequency(60_000))
    }

    @Test fun `centre frequency uses hints only when plausible`() {
        // 80 MHz on ch 36 → centre ch 42 (5210)
        assertEquals(5210, centerFrequency(5180, ChannelWidth.MHZ_80, 5210, 0))
        // 160 MHz: some drivers put the 160 centre in center1
        assertEquals(5250, centerFrequency(5180, ChannelWidth.MHZ_160, 5210, 5250))
        // ...others put it in center0 and leave center1 empty
        assertEquals(5250, centerFrequency(5180, ChannelWidth.MHZ_160, 5250, 0))
        // nonsense hint is ignored
        assertEquals(5180, centerFrequency(5180, ChannelWidth.MHZ_80, 2412, 0))
        assertEquals(2437, centerFrequency(2437, ChannelWidth.MHZ_20, 2447, 0))
    }

    @Test fun `security picks the strongest advertised`() {
        assertEquals(Security.WPA3, Security.fromCapabilities("[WPA2-PSK-CCMP][RSN-SAE-CCMP][ESS]"))
        assertEquals(Security.WPA2, Security.fromCapabilities("[RSN-PSK-CCMP][ESS][WPS]"))
        assertEquals(Security.WPA, Security.fromCapabilities("[WPA-PSK-TKIP][ESS]"))
        assertEquals(Security.WEP, Security.fromCapabilities("[WEP][ESS]"))
        assertEquals(Security.OPEN, Security.fromCapabilities("[ESS]"))
    }

    @Test fun `signal quality thresholds`() {
        assertEquals(SignalQuality.EXCELLENT, SignalQuality.from(-45))
        assertEquals(SignalQuality.GOOD, SignalQuality.from(-60))
        assertEquals(SignalQuality.FAIR, SignalQuality.from(-67))
        assertEquals(SignalQuality.WEAK, SignalQuality.from(-75))
        assertEquals(SignalQuality.POOR, SignalQuality.from(-90))
    }

    @Test fun `distance grows as signal weakens`() {
        val near = estimateDistanceMeters(2437, -40)
        val far = estimateDistanceMeters(2437, -70)
        assertTrue(far > near)
        assertEquals(0.97, near, 0.05) // -40 dBm at 2.4 GHz ≈ 1 m in free space
    }

    @Test fun `overlap respects channel width`() {
        val wide = ap("a", 5180, -50, ChannelWidth.MHZ_80, center = 5210) // covers 5170..5250
        assertTrue(wide.overlaps(5230, 5250))   // ch 48
        assertFalse(wide.overlaps(5250, 5270))  // ch 52 just touches the edge → no overlap
        assertEquals("36 (42)", wide.channelLabel)
    }

    @Test fun `rating prefers clear channels and ignores your own AP`() {
        val aps =
            listOf(
                ap("n1", 2412, -45), // loud neighbour on ch 1
                ap("n2", 2462, -88), // faint neighbour on ch 11
                ap("me", 2437, -30, connected = true), // our own router on ch 6 — ignored
            )
        val scores = ChannelRater.rate(WifiBand.GHZ_2_4, aps).associateBy { it.channel }
        assertEquals(5, scores.getValue(6).stars)
        assertTrue(scores.getValue(1).stars < scores.getValue(11).stars)
        // 2.4 GHz recommendations only ever include 1, 6, 11
        val best = ChannelRater.recommend(WifiBand.GHZ_2_4, scores.values.toList())
        assertEquals(listOf(6, 11, 1), best.map { it.channel })
    }

    @Test fun `history keeps series aligned and drops vanished APs`() {
        var h = SignalHistory(capacity = 3)
        h = h.record(listOf(ap("a", 2412, -50)))
        h = h.record(listOf(ap("a", 2412, -52), ap("b", 2437, -70)))
        assertEquals(listOf(-50, -52), h.series["a"])
        assertEquals(listOf(null, -70), h.series["b"]) // padded so index 1 = same scan
        h = h.record(emptyList())
        h = h.record(emptyList())
        h = h.record(emptyList())
        assertTrue(h.series.isEmpty()) // nobody heard for the whole window
        assertEquals(3, h.sampleCount)
    }
}
