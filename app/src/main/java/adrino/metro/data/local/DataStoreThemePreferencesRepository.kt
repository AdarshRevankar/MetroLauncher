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
import adrino.metro.domain.model.MetroAccents
import adrino.metro.domain.model.MetroThemeMode
import adrino.metro.domain.model.ThemePreferences
import adrino.metro.domain.repository.ThemePreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.metroPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "metro_theme_prefs")

class DataStoreThemePreferencesRepository(
  private val context: Context,
) : ThemePreferencesRepository {

  private object Keys {
    val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ACCENT_COLOR_HEX = longPreferencesKey("accent_color_hex")
    val TILE_GAP_DP = intPreferencesKey("tile_gap_dp")
    val SHOW_SMALL_LABELS = booleanPreferencesKey("show_small_labels")
    val SELECTED_ICON_PACK = stringPreferencesKey("selected_icon_pack")
    val HAS_SEEDED_DEFAULTS = booleanPreferencesKey("has_seeded_defaults")
    val HAS_PROMPTED_DEFAULT_LAUNCHER = booleanPreferencesKey("has_prompted_default_launcher")
    val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
    val CUSTOM_GALLERY_PATHS = stringPreferencesKey("custom_gallery_paths")
    val PINNED_GALLERY_SLIDE_ID = stringPreferencesKey("pinned_gallery_slide_id")
  }

  override val preferences: Flow<ThemePreferences> = context.metroPrefsDataStore.data.map { prefs ->
    val storedMode = prefs[Keys.THEME_MODE]?.let { raw ->
      runCatching { MetroThemeMode.valueOf(raw) }.getOrNull()
    }
    val resolvedMode = storedMode ?: if (prefs[Keys.IS_DARK_MODE] == false) {
      MetroThemeMode.LIGHT
    } else {
      MetroThemeMode.DARK
    }
    val customGallery = prefs[Keys.CUSTOM_GALLERY_PATHS]
      ?.split("|")
      ?.map { it.trim() }
      ?.filter { it.isNotEmpty() }
      ?: emptyList()

    ThemePreferences(
      themeMode = resolvedMode,
      accentColorHex = prefs[Keys.ACCENT_COLOR_HEX] ?: MetroAccents.defaultAccent.hex,
      tileGapDp = prefs[Keys.TILE_GAP_DP] ?: 8,
      showSmallTileLabels = prefs[Keys.SHOW_SMALL_LABELS] ?: false,
      selectedIconPackPackage = prefs[Keys.SELECTED_ICON_PACK]?.takeIf { it.isNotBlank() },
      hasSeededDefaults = prefs[Keys.HAS_SEEDED_DEFAULTS] ?: false,
      hasPromptedDefaultLauncher = prefs[Keys.HAS_PROMPTED_DEFAULT_LAUNCHER] ?: false,
      hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
      customGalleryPaths = customGallery,
      pinnedGallerySlideId = prefs[Keys.PINNED_GALLERY_SLIDE_ID]?.takeIf { it.isNotBlank() },
    )
  }

  override suspend fun setThemeMode(mode: MetroThemeMode) {
    context.metroPrefsDataStore.edit {
      it[Keys.THEME_MODE] = mode.name
      it[Keys.IS_DARK_MODE] = mode != MetroThemeMode.LIGHT
    }
  }

  override suspend fun setAccentColor(hex: Long) {
    context.metroPrefsDataStore.edit { it[Keys.ACCENT_COLOR_HEX] = hex }
  }

  override suspend fun setTileGapDp(gapDp: Int) {
    context.metroPrefsDataStore.edit { it[Keys.TILE_GAP_DP] = gapDp.coerceIn(4, 14) }
  }

  override suspend fun setShowSmallLabels(show: Boolean) {
    context.metroPrefsDataStore.edit { it[Keys.SHOW_SMALL_LABELS] = show }
  }

  override suspend fun setSelectedIconPack(packageName: String?) {
    context.metroPrefsDataStore.edit { prefs ->
      if (packageName.isNullOrBlank()) {
        prefs.remove(Keys.SELECTED_ICON_PACK)
      } else {
        prefs[Keys.SELECTED_ICON_PACK] = packageName
      }
    }
  }

  override suspend fun markDefaultsSeeded() {
    context.metroPrefsDataStore.edit { it[Keys.HAS_SEEDED_DEFAULTS] = true }
  }

  override suspend fun markDefaultLauncherPrompted() {
    context.metroPrefsDataStore.edit { it[Keys.HAS_PROMPTED_DEFAULT_LAUNCHER] = true }
  }

  override suspend fun setOnboardingCompleted(completed: Boolean) {
    context.metroPrefsDataStore.edit {
      it[Keys.HAS_COMPLETED_ONBOARDING] = completed
      if (completed) {
        it[Keys.HAS_PROMPTED_DEFAULT_LAUNCHER] = true
      }
    }
  }

  override suspend fun addCustomGalleryPaths(newPaths: List<String>) {
    if (newPaths.isEmpty()) return
    context.metroPrefsDataStore.edit { prefs ->
      val current = prefs[Keys.CUSTOM_GALLERY_PATHS]
        ?.split("|")
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?.toMutableList()
        ?: mutableListOf()
      newPaths.forEach { path ->
        if (path !in current) current.add(0, path)
      }
      prefs[Keys.CUSTOM_GALLERY_PATHS] = current.take(12).joinToString("|")
    }
  }

  override suspend fun removeCustomGalleryPath(path: String) {
    context.metroPrefsDataStore.edit { prefs ->
      val current = prefs[Keys.CUSTOM_GALLERY_PATHS]
        ?.split("|")
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() && it != path }
        ?: emptyList()
      if (current.isEmpty()) {
        prefs.remove(Keys.CUSTOM_GALLERY_PATHS)
      } else {
        prefs[Keys.CUSTOM_GALLERY_PATHS] = current.joinToString("|")
      }
    }
  }

  override suspend fun setPinnedGallerySlideId(slideId: String?) {
    context.metroPrefsDataStore.edit { prefs ->
      if (slideId.isNullOrBlank()) {
        prefs.remove(Keys.PINNED_GALLERY_SLIDE_ID)
      } else {
        prefs[Keys.PINNED_GALLERY_SLIDE_ID] = slideId
      }
    }
  }
}
