package app.wifiscope.data

import android.content.Context
import android.content.Intent
import app.wifiscope.model.AccessPoint
import java.util.Locale

/** Builds a CSV (spreadsheet-friendly text) of the current scan. */
fun List<AccessPoint>.toCsv(): String =
    buildString {
        appendLine("ssid,bssid,rssi_dbm,band,channel,center_channel,width,security,standard,distance_m,connected")
        for (ap in this@toCsv) {
            val ssid = "\"" + ap.ssid.replace("\"", "\"\"") + "\""
            appendLine(
                listOf(
                    ssid, ap.bssid, ap.rssi, ap.band.label, ap.channel, ap.centerChannel, ap.width.label,
                    ap.security.label, ap.standard?.label.orEmpty(),
                    String.format(Locale.US, "%.1f", ap.distanceMeters), ap.isConnected,
                ).joinToString(","),
            )
        }
    }

/** Opens Android's share sheet so the user can send the CSV anywhere. */
fun Context.shareText(subject: String, text: String) {
    val send =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
    startActivity(Intent.createChooser(send, subject).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
