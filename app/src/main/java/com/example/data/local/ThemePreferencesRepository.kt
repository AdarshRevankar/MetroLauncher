package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.MetroAccents
import com.example.model.ThemePreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.metroPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "metro_theme_prefs")

class ThemePreferencesRepository(private val context: Context) {
  private object Keys {
    val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
    val ACCENT_COLOR_HEX = longPreferencesKey("accent_color_hex")
    val TILE_GAP_DP = intPreferencesKey("tile_gap_dp")
    val SHOW_SMALL_LABELS = booleanPreferencesKey("show_small_labels")
    val HAS_SEEDED_DEFAULTS = booleanPreferencesKey("has_seeded_defaults")
    val HAS_PROMPTED_DEFAULT_LAUNCHER = booleanPreferencesKey("has_prompted_default_launcher")
  }

  val preferences: Flow<ThemePreferences> = context.metroPrefsDataStore.data.map { prefs ->
    ThemePreferences(
      isDarkMode = prefs[Keys.IS_DARK_MODE] ?: true,
      accentColorHex = prefs[Keys.ACCENT_COLOR_HEX] ?: MetroAccents.defaultAccent.hex,
      tileGapDp = prefs[Keys.TILE_GAP_DP] ?: 8,
      showSmallTileLabels = prefs[Keys.SHOW_SMALL_LABELS] ?: false,
      hasSeededDefaults = prefs[Keys.HAS_SEEDED_DEFAULTS] ?: false,
      hasPromptedDefaultLauncher = prefs[Keys.HAS_PROMPTED_DEFAULT_LAUNCHER] ?: false,
    )
  }

  suspend fun setDarkMode(isDark: Boolean) {
    context.metroPrefsDataStore.edit { it[Keys.IS_DARK_MODE] = isDark }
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

  suspend fun markDefaultsSeeded() {
    context.metroPrefsDataStore.edit { it[Keys.HAS_SEEDED_DEFAULTS] = true }
  }

  suspend fun markDefaultLauncherPrompted() {
    context.metroPrefsDataStore.edit { it[Keys.HAS_PROMPTED_DEFAULT_LAUNCHER] = true }
  }
}
