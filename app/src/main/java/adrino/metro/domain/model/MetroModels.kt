package adrino.metro.domain.model

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes

enum class TileKind {
  APP,
  LIVE_GALLERY,
  CLOCK_CALENDAR,
  SYSTEM_STATS,
  LAUNCHER_SETTINGS,
}

/**
 * Tile sizes mapped onto a 6-column Windows Phone 8.1 grid so users can place:
 * - 6 Small (1x1) tiles across
 * - 3 Medium (2x2) tiles side-by-side
 * - 1 Wide (4x2) + 1 Medium (2x2) side-by-side
 * - 1 Full (6x2) banner spanning the full row
 */
enum class TileSize(val cols: Int, val rows: Int, val label: String) {
  SMALL(1, 1, "Small"),
  MEDIUM(2, 2, "Medium"),
  WIDE(4, 2, "Wide"),
  FULL(6, 2, "Full");

  fun next(): TileSize = when (this) {
    SMALL -> MEDIUM
    MEDIUM -> WIDE
    WIDE -> FULL
    FULL -> SMALL
  }
}

enum class AppCategory(val label: String) {
  MUSIC_AUDIO("music & audio"),
  SOCIAL("social & messaging"),
  VIDEO_PHOTO("media & photo"),
  GAMES("games"),
  PRODUCTIVITY("productivity"),
  MAPS_TRAVEL("maps & travel"),
  TOOLS("tools & system"),
  OTHER("other apps"),
}

data class PinnedTile(
  val id: Long = 0L,
  val tileKind: TileKind,
  val packageName: String? = null,
  val activityName: String? = null,
  val customLabel: String,
  val tileSize: TileSize,
  val accentColorHex: Long? = null,
  val useMonochromeIcon: Boolean = true,
  val enableLiveFlip: Boolean = true,
  val sortOrder: Int,
)

data class MetroAccent(
  val name: String,
  val hex: Long,
)

object MetroAccents {
  val palette: List<MetroAccent> = listOf(
    MetroAccent("Cobalt", 0xFF0050EF),
    MetroAccent("Cyan", 0xFF1BA1E2),
    MetroAccent("Emerald", 0xFF008A00),
    MetroAccent("Teal", 0xFF00ABA9),
    MetroAccent("Crimson", 0xFFA20025),
    MetroAccent("Magenta", 0xFFD80073),
    MetroAccent("Amber", 0xFFF0A30A),
    MetroAccent("Orange", 0xFFFA6800),
    MetroAccent("Lime", 0xFFA4C400),
    MetroAccent("Indigo", 0xFF6A00FF),
    MetroAccent("Violet", 0xFFAA00FF),
    MetroAccent("Pink", 0xFFF472D0),
    MetroAccent("Steel", 0xFF647687),
    MetroAccent("Olive", 0xFF6D8764),
    MetroAccent("Sienna", 0xFFA0522D),
    MetroAccent("Mauve", 0xFF76608A),
  )

  val defaultAccent: MetroAccent = palette.first()
}

data class InstalledApp(
  val packageName: String,
  val activityName: String,
  val label: String,
  val icon: Drawable? = null,
  val category: AppCategory = AppCategory.OTHER,
) {
  val sectionKey: Char
    get() {
      val first = label.trim().firstOrNull()?.lowercaseChar() ?: '#'
      return if (first in 'a'..'z') first else '#'
    }
}

data class AppUsageMetric(
  val packageName: String,
  val foregroundTimeMs: Long = 0L,
  val lastTimeUsedMs: Long = 0L,
  val inAppLaunchCount: Int = 0,
  val usageScore: Int = 0,
  val tierLabel: String = "Light",
  val suggestedSize: TileSize = TileSize.SMALL,
) {
  val formattedForegroundTime: String
    get() {
      val totalMinutes = (foregroundTimeMs / 60_000L).toInt()
      if (totalMinutes <= 0) {
        return if (inAppLaunchCount > 0) "$inAppLaunchCount opens" else "Low activity"
      }
      val hours = totalMinutes / 60
      val mins = totalMinutes % 60
      return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
    }
}

data class MediaPlaybackSummary(
  val trackTitle: String,
  val artist: String,
  val albumTitle: String = "",
  val albumArt: Bitmap? = null,
  val isPlaying: Boolean = true,
)

data class ActiveNotificationSummary(
  val packageName: String,
  val count: Int,
  val latestTitle: String,
  val latestText: String,
  val mediaPlayback: MediaPlaybackSummary? = null,
)

data class BatteryTelemetry(
  val levelPercent: Int = 100,
  val isCharging: Boolean = false,
  val temperatureC: Float = 28.0f,
)

data class NetworkTelemetry(
  val isConnected: Boolean = false,
  val transportLabel: String = "Offline",
  val detailLabel: String = "No network",
)

data class StorageTelemetry(
  val freeGb: Float = 0f,
  val totalGb: Float = 0f,
  val usedPercent: Int = 0,
)

data class ClockSnapshot(
  val timeFormatted: String = "12:00",
  val secondsFormatted: String = "00",
  val amPm: String = "AM",
  val dayOfWeek: String = "Monday",
  val monthDay: String = "January 1",
  val year: String = "2026",
  val dayNumber: String = "1",
)

data class GalleryPreset(
  val id: String,
  val title: String,
  val location: String,
  @DrawableRes val drawableRes: Int? = null,
  val customFilePath: String? = null,
  val contentUriString: String? = null,
  val timestampMs: Long = 0L,
) {
  val isCustom: Boolean get() = !customFilePath.isNullOrBlank()
  val isLiveFolderItem: Boolean get() = !contentUriString.isNullOrBlank()
}

data class IconPackInfo(
  val packageName: String,
  val label: String,
  val icon: Drawable? = null,
)

enum class MetroThemeMode(val label: String) {
  DARK("dark"),
  LIGHT("light"),
  TRANSLUCENT("translucent"),
}

data class ThemePreferences(
  val themeMode: MetroThemeMode = MetroThemeMode.DARK,
  val accentColorHex: Long = MetroAccents.defaultAccent.hex,
  val tileGapDp: Int = 6,
  val showSmallTileLabels: Boolean = false,
  val selectedIconPackPackage: String? = null,
  val hasSeededDefaults: Boolean = false,
  val hasPromptedDefaultLauncher: Boolean = false,
  val hasCompletedOnboarding: Boolean = false,
  val customGalleryPaths: List<String> = emptyList(),
  val galleryTreeUri: String? = null,
  val pinnedGallerySlideId: String? = null,
  val useAlbumArtAsBackdrop: Boolean = true,
  val pinnedAlbumArtPackage: String? = null,
  val appLaunchCounts: Map<String, Int> = emptyMap(),
) {
  val isLightTheme: Boolean
    get() = themeMode == MetroThemeMode.LIGHT
}
