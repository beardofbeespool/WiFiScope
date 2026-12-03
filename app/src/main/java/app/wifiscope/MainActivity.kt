package app.wifiscope

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.wifiscope.ui.MainViewModel
import app.wifiscope.ui.WifiScopeApp
import app.wifiscope.ui.permission.PermissionGate
import app.wifiscope.ui.theme.WifiScopeTheme

/**
 * The single Activity. In a Compose app the Activity is just a host:
 * setContent { } hands the whole screen to composable functions.
 */
class MainActivity : ComponentActivity() {
    // "by viewModels()" creates the ViewModel once and reuses it across rotations.
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge() // draw behind the status/navigation bars (modern Android look)
        super.onCreate(savedInstanceState)
        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            WifiScopeTheme(themeMode = settings.themeMode, dynamicColor = settings.dynamicColor) {
                PermissionGate {
                    WifiScopeApp(vm)
                }
            }
        }
    }
}
