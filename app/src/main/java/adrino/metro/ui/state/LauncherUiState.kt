package adrino.metro.ui.state

import android.graphics.Bitmap
import adrino.metro.domain.layout.MetroGridLayoutResult
import adrino.metro.domain.model.ActiveNotificationSummary
import adrino.metro.domain.model.AppUsageMetric
import adrino.metro.domain.model.BatteryTelemetry
import adrino.metro.domain.model.ClockSnapshot
import adrino.metro.domain.model.GalleryPreset
import adrino.metro.domain.model.IconPackInfo
import adrino.metro.domain.model.InstalledApp
import adrino.metro.domain.model.NetworkTelemetry
import adrino.metro.domain.model.PinnedTile
import adrino.metro.domain.model.StorageTelemetry
import adrino.metro.domain.model.ThemePreferences

data class LauncherOverlayState(
  val selectedEditTileId: Long? = null,
  val inspectingTileId: Long? = null,
  val appSearchQuery: String = "",
  val isJumpGridVisible: Boolean = false,
  val isGalleryViewerOpen: Boolean = false,
  val selectedGalleryIndex: Int = 0,
  val isSettingsOpen: Boolean = false,
  val isOnboardingForced: Boolean = false,
  val isNotificationAccessEnabled: Boolean = false,
  val isUsageAccessGranted: Boolean = false,
  val isDefaultLauncher: Boolean = false,
  val availableIconPacks: List<IconPackInfo> = emptyList(),
  val recentLaunchedPackages: List<String> = emptyList(),
)

data class LauncherUiState(
  val isLoading: Boolean = true,
  val pinnedTiles: List<PinnedTile> = emptyList(),
  val gridLayout: MetroGridLayoutResult = MetroGridLayoutResult(emptyList(), 0),
  val installedApps: List<InstalledApp> = emptyList(),
  val appsByPackage: Map<String, InstalledApp> = emptyMap(),
  val pinnedPackages: Set<String> = emptySet(),
  val themePreferences: ThemePreferences = ThemePreferences(),
  val clock: ClockSnapshot = ClockSnapshot(),
  val battery: BatteryTelemetry = BatteryTelemetry(),
  val network: NetworkTelemetry = NetworkTelemetry(),
  val storage: StorageTelemetry = StorageTelemetry(),
  val notificationsByPackage: Map<String, ActiveNotificationSummary> = emptyMap(),
  val rankedUsageApps: List<AppUsageMetric> = emptyList(),
  val galleryPresets: List<GalleryPreset> = emptyList(),
  val currentGalleryIndex: Int = 0,
  val liveFlipCycle: Int = 0,
  val activeAlbumArtPackage: String? = null,
  val activeAlbumArtBitmap: Bitmap? = null,
  val overlay: LauncherOverlayState = LauncherOverlayState(),
)
