package app.wifiscope.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark") }

enum class SortOrder(val label: String) { SIGNAL("Signal"), NAME("Name"), CHANNEL("Channel") }

data class AppSettings(
    val scanIntervalSeconds: Int = 5,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val keepScreenOn: Boolean = false,
    val sortOrder: SortOrder = SortOrder.SIGNAL,
)

// DataStore = Android's modern key/value storage (replaces SharedPreferences).
// "by preferencesDataStore" creates exactly one instance per app.
private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {
    private val store = context.applicationContext.dataStore

    private object Keys {
        val interval = intPreferencesKey("scan_interval")
        val theme = stringPreferencesKey("theme")
        val dynamic = booleanPreferencesKey("dynamic_color")
        val screenOn = booleanPreferencesKey("keep_screen_on")
        val sort = stringPreferencesKey("sort")
    }

    /** A Flow re-emits whenever any setting changes, so the UI updates live. */
    val settings: Flow<AppSettings> =
        store.data.map { p ->
            val d = AppSettings()
            AppSettings(
                scanIntervalSeconds = p[Keys.interval] ?: d.scanIntervalSeconds,
                themeMode = p[Keys.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: d.themeMode,
                dynamicColor = p[Keys.dynamic] ?: d.dynamicColor,
                keepScreenOn = p[Keys.screenOn] ?: d.keepScreenOn,
                sortOrder = p[Keys.sort]?.let { runCatching { SortOrder.valueOf(it) }.getOrNull() } ?: d.sortOrder,
            )
        }

    suspend fun setScanInterval(seconds: Int) = set(Keys.interval, seconds)
    suspend fun setThemeMode(mode: ThemeMode) = set(Keys.theme, mode.name)
    suspend fun setDynamicColor(enabled: Boolean) = set(Keys.dynamic, enabled)
    suspend fun setKeepScreenOn(enabled: Boolean) = set(Keys.screenOn, enabled)
    suspend fun setSortOrder(order: SortOrder) = set(Keys.sort, order.name)

    private suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        store.edit { it[key] = value }
    }
}
