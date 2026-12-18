package adrino.metro.domain.repository

import adrino.metro.domain.model.MetroThemeMode
import adrino.metro.domain.model.ThemePreferences
import kotlinx.coroutines.flow.Flow

interface ThemePreferencesRepository {
  val preferences: Flow<ThemePreferences>

  suspend fun setThemeMode(mode: MetroThemeMode)
  suspend fun setAccentColor(hex: Long)
  suspend fun setTileGapDp(gapDp: Int)
  suspend fun setShowSmallLabels(show: Boolean)
  suspend fun setSelectedIconPack(packageName: String?)
  suspend fun markDefaultsSeeded()
  suspend fun markDefaultLauncherPrompted()
  suspend fun setOnboardingCompleted(completed: Boolean)
  suspend fun addCustomGalleryPaths(newPaths: List<String>)
  suspend fun removeCustomGalleryPath(path: String)
  suspend fun setPinnedGallerySlideId(slideId: String?)
  suspend fun setGalleryTreeUri(uri: String?)
  suspend fun setUseAlbumArtAsBackdrop(enabled: Boolean)
  suspend fun setPinnedAlbumArtPackage(packageName: String?)
  suspend fun incrementAppLaunchCount(packageName: String)
}
