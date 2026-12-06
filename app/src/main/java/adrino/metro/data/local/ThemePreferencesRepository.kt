package adrino.metro.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import adrino.metro.model.MetroAccents
import adrino.metro.model.MetroThemeMode
import adrino.metro.model.ThemePreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.metroPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "metro_theme_prefs")

class ThemePreferencesRepository(private val context: Context) {
  private object Keys {
    val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ACCENT_COLOR_HEX = longPreferencesKey("accent_color_hex")
    val TILE_GAP_DP = intPreferencesKey("tile_gap_dp")
    val SHOW_SMALL_LABELS = booleanPreferencesKey("show_small_labels")
    val SELECTED_ICON_PACK = stringPreferencesKey("selected_icon_pack")
    val HAS_SEEDED_DEFAULTS = booleanPreferencesKey("has_seeded_defaults")
    val HAS_PROMPTED_DEFAULT_LAUNCHER = booleanPreferencesKey("has_prompted_default_launcher")
  }

  val preferences: Flow<ThemePreferences> = context.metroPrefsDataStore.data.map { prefs ->
    val storedMode = prefs[Keys.THEME_MODE]?.let { raw ->
      runCatching { MetroThemeMode.valueOf(raw) }.getOrNull()
    }
    val resolvedMode = storedMode ?: if (prefs[Keys.IS_DARK_MODE] == false) {
      MetroThemeMode.LIGHT
    } else {
      MetroThemeMode.DARK
    }

    ThemePreferences(
      themeMode = resolvedMode,
      accentColorHex = prefs[Keys.ACCENT_COLOR_HEX] ?: MetroAccents.defaultAccent.hex,
      tileGapDp = prefs[Keys.TILE_GAP_DP] ?: 8,
      showSmallTileLabels = prefs[Keys.SHOW_SMALL_LABELS] ?: false,
      selectedIconPackPackage = prefs[Keys.SELECTED_ICON_PACK]?.takeIf { it.isNotBlank() },
      hasSeededDefaults = prefs[Keys.HAS_SEEDED_DEFAULTS] ?: false,
      hasPromptedDefaultLauncher = prefs[Keys.HAS_PROMPTED_DEFAULT_LAUNCHER] ?: false,
    )
  }

  suspend fun setThemeMode(mode: MetroThemeMode) {
    context.metroPrefsDataStore.edit {
      it[Keys.THEME_MODE] = mode.name
      it[Keys.IS_DARK_MODE] = mode != MetroThemeMode.LIGHT
    }
  }

  suspend fun setAccentColor(hex: Long) {
    context.metroPrefsDataStore.edit { it[Keys.ACCENT_COLOR_HEX] = hex }
  }

  suspend fun setTileGapDp(gapDp: Int) {
    context.metroPrefsDataStore.edit { it[Keys.TILE_GAP_DP] = gapDp.coerceIn(4, 14) }
  }

  suspend fun setShowSmallLabels(show: Boolean) {
    context.metroPrefsDataStore.edit { it[Keys.SHOW_SMALL_LABELS] = show }
  }

  suspend fun setSelectedIconPack(packageName: String?) {
    context.metroPrefsDataStore.edit { prefs ->
      if (packageName.isNullOrBlank()) {
        prefs.remove(Keys.SELECTED_ICON_PACK)
      } else {
        prefs[Keys.SELECTED_ICON_PACK] = packageName
      }
    }
  }

  suspend fun markDefaultsSeeded() {
    context.metroPrefsDataStore.edit { it[Keys.HAS_SEEDED_DEFAULTS] = true }
  }

  suspend fun markDefaultLauncherPrompted() {
    context.metroPrefsDataStore.edit { it[Keys.HAS_PROMPTED_DEFAULT_LAUNCHER] = true }
  }
}
