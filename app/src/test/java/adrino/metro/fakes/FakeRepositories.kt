package adrino.metro.fakes

import adrino.metro.domain.layout.MetroGridLayoutEngine
import adrino.metro.domain.model.ActiveNotificationSummary
import adrino.metro.domain.model.BatteryTelemetry
import adrino.metro.domain.model.ClockSnapshot
import adrino.metro.domain.model.GalleryPreset
import adrino.metro.domain.model.IconPackInfo
import adrino.metro.domain.model.InstalledApp
import adrino.metro.domain.model.MetroThemeMode
import adrino.metro.domain.model.NetworkTelemetry
import adrino.metro.domain.model.PinnedTile
import adrino.metro.domain.model.StorageTelemetry
import adrino.metro.domain.model.ThemePreferences
import adrino.metro.domain.model.TileKind
import adrino.metro.domain.model.TileSize
import adrino.metro.domain.repository.AppUsageRepository
import adrino.metro.domain.repository.GalleryMediaRepository
import adrino.metro.domain.repository.IconPackRepository
import adrino.metro.domain.repository.InstalledAppsRepository
import adrino.metro.domain.repository.NotificationRepository
import adrino.metro.domain.repository.SystemNavigator
import adrino.metro.domain.repository.SystemTelemetryRepository
import adrino.metro.domain.repository.ThemePreferencesRepository
import adrino.metro.domain.repository.TileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FakeTileRepository(initial: List<PinnedTile> = emptyList()) : TileRepository {
  private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L
  private val state = MutableStateFlow(initial)
  override val pinnedTiles: Flow<List<PinnedTile>> = state.asStateFlow()

  val currentTiles: List<PinnedTile> get() = state.value
  var seedCalls: Int = 0
  var compactCalls: Int = 0

  override suspend fun seedInitialLayoutIfEmpty(installedApps: List<InstalledApp>) {
    seedCalls++
    if (state.value.isNotEmpty()) return
    val seeded = mutableListOf(
      PinnedTile(id = nextId++, tileKind = TileKind.CLOCK_CALENDAR, customLabel = "Clock & Date", tileSize = TileSize.MEDIUM, sortOrder = 0),
      PinnedTile(id = nextId++, tileKind = TileKind.LIVE_GALLERY, customLabel = "Photos", tileSize = TileSize.WIDE, sortOrder = 1),
    )
    installedApps.take(2).forEachIndexed { i, app ->
      seeded += PinnedTile(
        id = nextId++,
        tileKind = TileKind.APP,
        packageName = app.packageName,
        activityName = app.activityName,
        customLabel = app.label,
        tileSize = TileSize.SMALL,
        sortOrder = 2 + i,
      )
    }
    state.value = seeded
  }

  override suspend fun pinApp(app: InstalledApp, size: TileSize) {
    val nextOrder = (state.value.maxOfOrNull { it.sortOrder } ?: -1) + 1
    state.update {
      it + PinnedTile(
        id = nextId++,
        tileKind = TileKind.APP,
        packageName = app.packageName,
        activityName = app.activityName,
        customLabel = app.label,
        tileSize = size,
        sortOrder = nextOrder,
      )
    }
  }

  override suspend fun pinSystemTile(kind: TileKind, label: String, size: TileSize) {
    val nextOrder = (state.value.maxOfOrNull { it.sortOrder } ?: -1) + 1
    state.update {
      it + PinnedTile(
        id = nextId++,
        tileKind = kind,
        customLabel = label,
        tileSize = size,
        sortOrder = nextOrder,
      )
    }
  }

  override suspend fun updateTile(tile: PinnedTile) {
    state.update { list -> list.map { if (it.id == tile.id) tile else it } }
  }

  override suspend fun setTileSize(tileId: Long, newSize: TileSize) {
    state.update { list ->
      list.map { if (it.id == tileId) it.copy(tileSize = newSize) else it }
    }
  }

  override suspend fun compactGrid() {
    compactCalls++
    state.update { MetroGridLayoutEngine.compactOrder(it) }
  }

  override suspend fun unpinTile(tileId: Long) {
    state.update { list -> list.filterNot { it.id == tileId } }
  }

  override suspend fun unpinPackage(packageName: String) {
    state.update { list -> list.filterNot { it.packageName == packageName } }
  }

  override suspend fun moveTileEarlier(tileId: Long) {
    state.update { list ->
      val mutable = list.sortedBy { it.sortOrder }.toMutableList()
      val idx = mutable.indexOfFirst { it.id == tileId }
      if (idx > 0) {
        val a = mutable[idx]
        val b = mutable[idx - 1]
        mutable[idx] = b.copy(sortOrder = a.sortOrder)
        mutable[idx - 1] = a.copy(sortOrder = b.sortOrder)
      }
      mutable.sortedBy { it.sortOrder }
    }
  }

  override suspend fun moveTileLater(tileId: Long) {
    state.update { list ->
      val mutable = list.sortedBy { it.sortOrder }.toMutableList()
      val idx = mutable.indexOfFirst { it.id == tileId }
      if (idx in 0 until mutable.lastIndex) {
        val a = mutable[idx]
        val b = mutable[idx + 1]
        mutable[idx] = b.copy(sortOrder = a.sortOrder)
        mutable[idx + 1] = a.copy(sortOrder = b.sortOrder)
      }
      mutable.sortedBy { it.sortOrder }
    }
  }

  override suspend fun resetDefaultLayout(installedApps: List<InstalledApp>) {
    state.value = emptyList()
    seedInitialLayoutIfEmpty(installedApps)
  }

  override suspend fun replaceAllTiles(tiles: List<PinnedTile>) {
    state.value = tiles.mapIndexed { idx, tile ->
      tile.copy(id = if (tile.id == 0L) nextId++ else tile.id, sortOrder = idx)
    }
  }
}

class FakeThemePreferencesRepository(
  initial: ThemePreferences = ThemePreferences(),
) : ThemePreferencesRepository {
  val state = MutableStateFlow(initial)
  override val preferences: Flow<ThemePreferences> = state.asStateFlow()

  override suspend fun setThemeMode(mode: MetroThemeMode) {
    state.update { it.copy(themeMode = mode) }
  }

  override suspend fun setAccentColor(hex: Long) {
    state.update { it.copy(accentColorHex = hex) }
  }

  override suspend fun setTileGapDp(gapDp: Int) {
    state.update { it.copy(tileGapDp = gapDp.coerceIn(4, 14)) }
  }

  override suspend fun setShowSmallLabels(show: Boolean) {
    state.update { it.copy(showSmallTileLabels = show) }
  }

  override suspend fun setSelectedIconPack(packageName: String?) {
    state.update { it.copy(selectedIconPackPackage = packageName?.takeIf { p -> p.isNotBlank() }) }
  }

  override suspend fun markDefaultsSeeded() {
    state.update { it.copy(hasSeededDefaults = true) }
  }

  override suspend fun markDefaultLauncherPrompted() {
    state.update { it.copy(hasPromptedDefaultLauncher = true) }
  }

  override suspend fun setOnboardingCompleted(completed: Boolean) {
    state.update {
      it.copy(
        hasCompletedOnboarding = completed,
        hasPromptedDefaultLauncher = if (completed) true else it.hasPromptedDefaultLauncher,
      )
    }
  }

  override suspend fun addCustomGalleryPaths(newPaths: List<String>) {
    state.update { prefs ->
      val current = prefs.customGalleryPaths.toMutableList()
      newPaths.forEach { if (it !in current) current.add(0, it) }
      prefs.copy(customGalleryPaths = current.take(12))
    }
  }

  override suspend fun removeCustomGalleryPath(path: String) {
    state.update { prefs ->
      prefs.copy(customGalleryPaths = prefs.customGalleryPaths.filterNot { it == path })
    }
  }

  override suspend fun setPinnedGallerySlideId(slideId: String?) {
    state.update { it.copy(pinnedGallerySlideId = slideId?.takeIf { id -> id.isNotBlank() }) }
  }

  override suspend fun setGalleryTreeUri(uri: String?) {
    state.update { it.copy(galleryTreeUri = uri?.takeIf { u -> u.isNotBlank() }) }
  }

  override suspend fun setUseAlbumArtAsBackdrop(enabled: Boolean) {
    state.update { it.copy(useAlbumArtAsBackdrop = enabled) }
  }

  override suspend fun setPinnedAlbumArtPackage(packageName: String?) {
    state.update { it.copy(pinnedAlbumArtPackage = packageName?.takeIf { p -> p.isNotBlank() }) }
  }

  override suspend fun incrementAppLaunchCount(packageName: String) {
    state.update { prefs ->
      val next = prefs.appLaunchCounts.toMutableMap()
      next[packageName] = (next[packageName] ?: 0) + 1
      prefs.copy(appLaunchCounts = next)
    }
  }
}

class FakeInstalledAppsRepository(
  initialApps: List<InstalledApp> = emptyList(),
) : InstalledAppsRepository {
  var backingApps: List<InstalledApp> = initialApps
  private val _apps = MutableStateFlow(initialApps)
  override val apps: Flow<List<InstalledApp>> = _apps.asStateFlow()

  val packageChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
  val launchedPackages = mutableListOf<String>()
  val infoPackages = mutableListOf<String>()
  val uninstallPackages = mutableListOf<String>()
  var launchResult: Boolean = true

  override suspend fun refreshInstalledApps(): List<InstalledApp> {
    _apps.value = backingApps
    return backingApps
  }

  override fun observePackageChanges(): Flow<Unit> = packageChanges

  override fun launchApp(packageName: String, activityName: String?): Boolean {
    if (launchResult) launchedPackages += packageName
    return launchResult
  }

  override fun openAppInfo(packageName: String) {
    infoPackages += packageName
  }

  override fun requestUninstall(packageName: String) {
    uninstallPackages += packageName
  }
}

class FakeIconPackRepository(
  var packs: List<IconPackInfo> = emptyList(),
) : IconPackRepository {
  var lastAppliedPackage: String? = null

  override suspend fun discoverIconPacks(): List<IconPackInfo> = packs

  override suspend fun applyIconPack(apps: List<InstalledApp>, packageName: String?): List<InstalledApp> {
    lastAppliedPackage = packageName
    return apps
  }
}

class FakeSystemTelemetryRepository : SystemTelemetryRepository {
  val clockFlow = MutableStateFlow(ClockSnapshot("09:42", "15", "AM", "Friday", "December 18", "2026", "18"))
  val batteryFlow = MutableStateFlow(BatteryTelemetry(82, false, 29.5f))
  val networkFlow = MutableStateFlow(NetworkTelemetry(true, "Wi-Fi", "Connected"))
  val storageFlow = MutableStateFlow(StorageTelemetry(64.5f, 128f, 50))

  override fun observeClock(): Flow<ClockSnapshot> = clockFlow
  override fun observeBattery(): Flow<BatteryTelemetry> = batteryFlow
  override fun observeNetwork(): Flow<NetworkTelemetry> = networkFlow
  override fun observeStorage(): Flow<StorageTelemetry> = storageFlow
}

class FakeNotificationRepository(
  var accessEnabled: Boolean = false,
) : NotificationRepository {
  val notificationsFlow = MutableStateFlow<Map<String, ActiveNotificationSummary>>(emptyMap())
  override val notificationsByPackage: Flow<Map<String, ActiveNotificationSummary>> = notificationsFlow
  override fun isAccessEnabled(): Boolean = accessEnabled
}

class FakeGalleryMediaRepository : GalleryMediaRepository {
  val existingFiles = mutableSetOf<String>()
  val deletedFiles = mutableListOf<String>()
  val liveFolderFlow = MutableStateFlow<List<GalleryPreset>>(emptyList())
  var persistedTreeUri: String? = null
  var releasedTreeUri: String? = null
  var nextImportedPaths: List<String> = emptyList()

  override fun exists(path: String): Boolean = path in existingFiles

  override suspend fun importPhotos(uriStrings: List<String>): List<String> {
    val imported = nextImportedPaths.ifEmpty {
      uriStrings.mapIndexed { i, _ -> "/files/gallery/imported_$i.jpg" }
    }
    existingFiles.addAll(imported)
    return imported
  }

  override suspend fun deletePhoto(path: String): Boolean {
    deletedFiles += path
    return existingFiles.remove(path)
  }

  override fun observeLiveFolderImages(treeUriString: String?): Flow<List<GalleryPreset>> =
    if (treeUriString.isNullOrBlank()) MutableStateFlow(emptyList()) else liveFolderFlow

  override fun persistTreePermission(treeUriString: String): Boolean {
    persistedTreeUri = treeUriString
    return true
  }

  override fun releaseTreePermission(treeUriString: String) {
    releasedTreeUri = treeUriString
  }
}

class FakeAppUsageRepository(
  var accessGranted: Boolean = false,
  var metrics: Map<String, Pair<Long, Long>> = emptyMap(),
) : AppUsageRepository {
  override fun isUsageAccessGranted(): Boolean = accessGranted
  override suspend fun getWeeklyUsageMetrics(): Map<String, Pair<Long, Long>> =
    if (accessGranted) metrics else emptyMap()
}

class FakeSystemNavigator(
  var defaultLauncher: Boolean = false,
  var clockOpens: Boolean = true,
  var batteryOpens: Boolean = true,
) : SystemNavigator {
  var clockCalls = 0
  var batteryCalls = 0
  var notificationSettingsCalls = 0
  var galleryAppCalls = 0
  var usageSettingsCalls = 0
  val openedUrls = mutableListOf<String>()

  override fun isDefaultLauncher(): Boolean = defaultLauncher

  override fun openClockOrCalendar(): Boolean {
    clockCalls++
    return clockOpens
  }

  override fun openBatterySettings(): Boolean {
    batteryCalls++
    return batteryOpens
  }

  override fun openNotificationListenerSettings() {
    notificationSettingsCalls++
  }

  override fun openGalleryApp(): Boolean {
    galleryAppCalls++
    return true
  }

  override fun openUsageAccessSettings(): Boolean {
    usageSettingsCalls++
    return true
  }

  override fun openUrl(url: String): Boolean {
    openedUrls += url
    return true
  }
}
