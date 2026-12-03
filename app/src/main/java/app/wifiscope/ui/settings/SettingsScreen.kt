package app.wifiscope.ui.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.wifiscope.data.AppSettings
import app.wifiscope.data.SortOrder
import app.wifiscope.data.ThemeMode
import app.wifiscope.ui.components.ConnectedChoice
import app.wifiscope.ui.components.SectionLabel
import app.wifiscope.ui.components.segmentShape
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onScanInterval: (Int) -> Unit,
    onSortOrder: (SortOrder) -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
    onKeepScreenOn: (Boolean) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            SectionLabel("Scanning")
            // SliderState holds the thumb position while dragging. We only save when the
            // finger lifts (onValueChangeFinished), avoiding a disk write per pixel.
            // steps = 27 → 29 stops between 2 and 30, i.e. whole seconds.
            val slider = remember(settings.scanIntervalSeconds) {
                SliderState(value = settings.scanIntervalSeconds.toFloat(), steps = 27, trackRange = 2f..30f)
            }
            Group(segmentShape(0, 2)) {
                Text("Scan every ${slider.value.roundToInt()} s", style = MaterialTheme.typography.titleSmall)
                Slider(
                    state = slider,
                    onValueChange = { slider.value = it },
                    onValueChangeFinished = { onScanInterval(slider.value.roundToInt()) },
                )
                Text(
                    "Android limits apps to 4 scans per 2 minutes. Faster intervals only help if " +
                        "\"Wi-Fi scan throttling\" is off in Developer options.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SwitchRow("Keep screen on", "Useful while walking around to find dead spots", settings.keepScreenOn, onKeepScreenOn, segmentShape(1, 2))

            SectionLabel("Networks list")
            Group(segmentShape(0, 1)) {
                Text("Sort by", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.size(8.dp))
                ConnectedChoice(SortOrder.entries, settings.sortOrder, { it.label }, onSortOrder)
            }

            SectionLabel("Appearance")
            val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            val appearanceCount = if (dynamicAvailable) 2 else 1
            Group(segmentShape(0, appearanceCount)) {
                Text("Theme", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.size(8.dp))
                ConnectedChoice(ThemeMode.entries, settings.themeMode, { it.label }, onThemeMode)
            }
            if (dynamicAvailable) {
                SwitchRow("Dynamic color", "Use colors from your wallpaper", settings.dynamicColor, onDynamicColor, segmentShape(1, 2))
            }

            SectionLabel("About")
            val context = LocalContext.current
            val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() }
            Group(segmentShape(0, 1)) {
                Text("WiFi Scope ${version.orEmpty()}", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Distances are free-space estimates and will read long indoors. " +
                        "Channel availability varies by country; all common channels are shown.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.size(24.dp))
        }
    }
}

@Composable
private fun Group(shape: Shape, content: @Composable () -> Unit) {
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit, shape: Shape) {
    Surface(
        checked = checked,
        onCheckedChange = onChange,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = null) // the whole row is the click target
        }
    }
}
