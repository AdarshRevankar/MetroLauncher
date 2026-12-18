package adrino.metro.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import adrino.metro.domain.layout.MetroGridLayoutEngine
import adrino.metro.domain.model.ActiveNotificationSummary
import adrino.metro.domain.model.BatteryTelemetry
import adrino.metro.domain.model.ClockSnapshot
import adrino.metro.domain.model.GalleryPreset
import adrino.metro.domain.model.InstalledApp
import adrino.metro.domain.model.MetroThemeMode
import adrino.metro.domain.model.NetworkTelemetry
import adrino.metro.domain.model.PinnedTile
import adrino.metro.domain.model.StorageTelemetry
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
import adrino.metro.domain.usecase.BuildGallerySlidesUseCase
import adrino.metro.domain.usecase.SmartLayoutUseCase
import adrino.metro.ui.state.LauncherOverlayState
import adrino.metro.ui.state.LauncherUiState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class TelemetryBundle(
  val clock: ClockSnapshot,
  val battery: BatteryTelemetry,
  val network: NetworkTelemetry,
  val storage: StorageTelemetry,
  val notifications: Map<String, ActiveNotificationSummary>,
)

private data class DynamicInputBundle(
  val liveFolderSlides: List<GalleryPreset>,
  val usageSnapshot: Map<String, Pair<Long, Long>>,
  val tickerTick: Int,
  val flipCycle: Int,
  val manualGalleryIndex: Int?,
  val overlay: LauncherOverlayState,
)

@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModel(
  private val tileRepo: TileRepository,
  private val themeRepo: ThemePreferencesRepository,
  private val appsRepo: InstalledAppsRepository,
  private val iconPackRepo: IconPackRepository,
  private val telemetryRepo: SystemTelemetryRepository,
  private val notificationRepo: NotificationRepository,
  private val galleryMediaRepo: GalleryMediaRepository,
  private val appUsageRepo: AppUsageRepository,
  private val systemNavigator: SystemNavigator,
  private val buildGallerySlidesUseCase: BuildGallerySlidesUseCase = BuildGallerySlidesUseCase(),
  private val smartLayoutUseCase: SmartLayoutUseCase = SmartLayoutUseCase(),
  private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
  private val currentTimeMillis: () -> Long = { System.currentTimeMillis() },
  private val enableAutoTicker: Boolean = true,
) : ViewModel() {

  companion object {
    const val GITHUB_REPO_URL = "https://github.com/AdarshRevankar/MetroLauncher"
  }

  private val overlayState = MutableStateFlow(
    LauncherOverlayState(
      isNotificationAccessEnabled = notificationRepo.isAccessEnabled(),
      isUsageAccessGranted = appUsageRepo.isUsageAccessGranted(),
      isDefaultLauncher = systemNavigator.isDefaultLauncher(),
    )
  )

  private val usageMetricsSnapshot = MutableStateFlow<Map<String, Pair<Long, Long>>>(emptyMap())
  private val manualGalleryIndex = MutableStateFlow<Int?>(null)
  private var manualHoldUntilMs: Long = 0L

  private val tickerFlow = flow {
    if (!enableAutoTicker) {
      emit(0 to 0)
      return@flow
    }
    var tick = 0
    while (true) {
      if (manualGalleryIndex.value != null && currentTimeMillis() > manualHoldUntilMs) {
        manualGalleryIndex.value = null
      }
      emit(tick to tick)
      delay(4500L)
      tick++
    }
  }

  private val telemetryFlow = combine(
    telemetryRepo.observeClock(),
    telemetryRepo.observeBattery(),
    telemetryRepo.observeNetwork(),
    telemetryRepo.observeStorage(),
    notificationRepo.notificationsByPackage,
  ) { clock, battery, network, storage, notifications ->
    TelemetryBundle(clock, battery, network, storage, notifications)
  }

  private val resolvedAppsFlow = combine(
    appsRepo.apps,
    themeRepo.preferences.map { it.selectedIconPackPackage }.distinctUntilChanged(),
  ) { rawApps, packPkg ->
    iconPackRepo.applyIconPack(rawApps, packPkg)
  }

  private val liveFolderSlidesFlow = themeRepo.preferences
    .map { it.galleryTreeUri }
    .distinctUntilChanged()
    .flatMapLatest { treeUri ->
      galleryMediaRepo.observeLiveFolderImages(treeUri)
    }

  private val dynamicInputsFlow = combine(
    liveFolderSlidesFlow,
    usageMetricsSnapshot,
    tickerFlow,
    manualGalleryIndex,
    overlayState,
  ) { folderSlides, usage, (tick, flip), manualIdx, overlay ->
    DynamicInputBundle(
      liveFolderSlides = folderSlides,
      usageSnapshot = usage,
      tickerTick = tick,
      flipCycle = flip,
      manualGalleryIndex = manualIdx,
      overlay = overlay,
    )
  }

  val uiState: StateFlow<LauncherUiState> = combine(
    tileRepo.pinnedTiles,
    resolvedAppsFlow,
    themeRepo.preferences,
    telemetryFlow,
    dynamicInputsFlow,
  ) { tiles, apps, prefs, telemetry, dynamic ->
    val byPkg = apps.associateBy { it.packageName }
    val pinnedPkgs = tiles.mapNotNull { it.packageName }.toSet()

    val galleryState = buildGallerySlidesUseCase(
      customPaths = prefs.customGalleryPaths,
      liveFolderSlides = dynamic.liveFolderSlides,
      pinnedSlideId = prefs.pinnedGallerySlideId,
      manualIndex = dynamic.manualGalleryIndex,
      tickerTick = dynamic.tickerTick,
      fileExists = galleryMediaRepo::exists,
    )

    val fgByPkg = dynamic.usageSnapshot.mapValues { it.value.first }
    val lastUsedByPkg = dynamic.usageSnapshot.mapValues { it.value.second }
    val rankedUsage = smartLayoutUseCase.rankApps(
      apps = apps,
      foregroundTimeByPackage = fgByPkg,
      lastUsedByPackage = lastUsedByPkg,
      inAppLaunchCounts = prefs.appLaunchCounts,
      notificationsByPackage = telemetry.notifications,
    )

    val resolvedBackdropMedia = if (prefs.useAlbumArtAsBackdrop) {
      resolveBackdropMedia(telemetry.notifications, prefs.pinnedAlbumArtPackage)
    } else {
      null
    }

    LauncherUiState(
      isLoading = false,
      pinnedTiles = tiles,
      gridLayout = MetroGridLayoutEngine.layout(tiles),
      installedApps = apps,
      appsByPackage = byPkg,
      pinnedPackages = pinnedPkgs,
      themePreferences = prefs,
      clock = telemetry.clock,
      battery = telemetry.battery,
      network = telemetry.network,
      storage = telemetry.storage,
      notificationsByPackage = telemetry.notifications,
      rankedUsageApps = rankedUsage,
      galleryPresets = galleryState.slides,
      currentGalleryIndex = galleryState.activeIndex,
      liveFlipCycle = dynamic.flipCycle,
      activeAlbumArtPackage = resolvedBackdropMedia?.first,
      activeAlbumArtBitmap = resolvedBackdropMedia?.second,
      overlay = dynamic.overlay,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = LauncherUiState(),
  )

  init {
    viewModelScope.launch {
      val apps = appsRepo.refreshInstalledApps()
      tileRepo.seedInitialLayoutIfEmpty(apps)
      themeRepo.markDefaultsSeeded()
      val packs = iconPackRepo.discoverIconPacks()
      val usage = appUsageRepo.getWeeklyUsageMetrics()
      usageMetricsSnapshot.value = usage
      overlayState.update {
        it.copy(
          availableIconPacks = packs,
          isUsageAccessGranted = appUsageRepo.isUsageAccessGranted(),
        )
      }
    }
    viewModelScope.launch {
      appsRepo.observePackageChanges().collect {
        val updatedApps = appsRepo.refreshInstalledApps()
        val packs = iconPackRepo.discoverIconPacks()
        overlayState.update { it.copy(availableIconPacks = packs) }
        val installedSet = updatedApps.map { it.packageName }.toSet()
        uiState.value.pinnedTiles
          .filter { it.tileKind == TileKind.APP && it.packageName != null && it.packageName !in installedSet }
          .forEach { removed -> tileRepo.unpinTile(removed.id) }
      }
    }
  }

  private fun resolveBackdropMedia(
    notifications: Map<String, ActiveNotificationSummary>,
    pinnedPackage: String?,
  ): Pair<String, android.graphics.Bitmap>? {
    if (!pinnedPackage.isNullOrBlank()) {
      val pinnedBmp = notifications[pinnedPackage]?.mediaPlayback?.albumArt
      if (pinnedBmp != null && !pinnedBmp.isRecycled) {
        return pinnedPackage to pinnedBmp
      }
    }
    val playing = notifications.entries.firstOrNull { (_, summary) ->
      val media = summary.mediaPlayback
      media != null && media.isPlaying && media.albumArt != null && !media.albumArt.isRecycled
    }
    if (playing != null) {
      return playing.key to playing.value.mediaPlayback!!.albumArt!!
    }
    val anyArt = notifications.entries.firstOrNull { (_, summary) ->
      val bmp = summary.mediaPlayback?.albumArt
      bmp != null && !bmp.isRecycled
    }
    return anyArt?.let { it.key to it.value.mediaPlayback!!.albumArt!! }
  }

  fun refreshSystemState() {
    val usageGranted = appUsageRepo.isUsageAccessGranted()
    overlayState.update {
      it.copy(
        isNotificationAccessEnabled = notificationRepo.isAccessEnabled(),
        isUsageAccessGranted = usageGranted,
        isDefaultLauncher = systemNavigator.isDefaultLauncher(),
      )
    }
    viewModelScope.launch {
      appsRepo.refreshInstalledApps()
      val packs = iconPackRepo.discoverIconPacks()
      val usage = if (usageGranted) appUsageRepo.getWeeklyUsageMetrics() else emptyMap()
      usageMetricsSnapshot.value = usage
      overlayState.update { it.copy(availableIconPacks = packs) }
    }
  }

  private fun recordRecentLaunch(packageName: String) {
    overlayState.update { state ->
      val next = (listOf(packageName) + state.recentLaunchedPackages.filterNot { it == packageName }).take(8)
      state.copy(recentLaunchedPackages = next)
    }
    viewModelScope.launch {
      themeRepo.incrementAppLaunchCount(packageName)
    }
  }

  fun onTileTapped(tile: PinnedTile) {
    if (overlayState.value.selectedEditTileId != null) {
      overlayState.update { it.copy(selectedEditTileId = tile.id) }
      return
    }
    when (tile.tileKind) {
      TileKind.APP -> {
        val pkg = tile.packageName ?: return
        if (appsRepo.launchApp(pkg, tile.activityName)) {
          recordRecentLaunch(pkg)
        }
      }
      TileKind.LIVE_GALLERY -> {
        overlayState.update {
          it.copy(
            isGalleryViewerOpen = true,
            selectedGalleryIndex = uiState.value.currentGalleryIndex,
          )
        }
      }
      TileKind.CLOCK_CALENDAR -> systemNavigator.openClockOrCalendar()
      TileKind.SYSTEM_STATS -> {
        if (!systemNavigator.openBatterySettings()) {
          openSettings()
        }
      }
      TileKind.LAUNCHER_SETTINGS -> openSettings()
    }
  }

  fun onTileLongPressed(tileId: Long) {
    overlayState.update { it.copy(selectedEditTileId = tileId) }
  }

  fun exitEditMode() {
    overlayState.update { it.copy(selectedEditTileId = null, inspectingTileId = null) }
  }

  fun cycleTileSize(tile: PinnedTile) {
    viewModelScope.launch {
      tileRepo.updateTile(tile.copy(tileSize = tile.tileSize.next()))
    }
  }

  fun setTileSize(tileId: Long, size: TileSize) {
    viewModelScope.launch {
      tileRepo.setTileSize(tileId, size)
    }
  }

  fun compactTileGrid() {
    viewModelScope.launch {
      tileRepo.compactGrid()
    }
  }

  fun moveTileEarlier(tileId: Long) {
    viewModelScope.launch { tileRepo.moveTileEarlier(tileId) }
  }

  fun moveTileLater(tileId: Long) {
    viewModelScope.launch { tileRepo.moveTileLater(tileId) }
  }

  fun unpinTile(tileId: Long) {
    viewModelScope.launch {
      tileRepo.unpinTile(tileId)
      if (overlayState.value.selectedEditTileId == tileId) {
        overlayState.update { it.copy(selectedEditTileId = null, inspectingTileId = null) }
      }
    }
  }

  fun openTileInspector(tileId: Long) {
    overlayState.update { it.copy(inspectingTileId = tileId) }
  }

  fun closeTileInspector() {
    overlayState.update { it.copy(inspectingTileId = null) }
  }

  fun saveTileCustomization(
    tile: PinnedTile,
    customLabel: String,
    tileSize: TileSize,
    accentColorHex: Long?,
    useMonochromeIcon: Boolean,
    enableLiveFlip: Boolean,
  ) {
    viewModelScope.launch {
      tileRepo.updateTile(
        tile.copy(
          customLabel = customLabel.trim().ifEmpty { tile.customLabel },
          tileSize = tileSize,
          accentColorHex = accentColorHex,
          useMonochromeIcon = useMonochromeIcon,
          enableLiveFlip = enableLiveFlip,
        )
      )
      overlayState.update { it.copy(inspectingTileId = null) }
    }
  }

  fun pinApp(app: InstalledApp, size: TileSize) {
    viewModelScope.launch { tileRepo.pinApp(app, size) }
  }

  fun unpinApp(packageName: String) {
    viewModelScope.launch { tileRepo.unpinPackage(packageName) }
  }

  fun pinSystemTile(kind: TileKind, label: String, size: TileSize) {
    viewModelScope.launch { tileRepo.pinSystemTile(kind, label, size) }
  }

  fun launchApp(app: InstalledApp) {
    if (appsRepo.launchApp(app.packageName, app.activityName)) {
      recordRecentLaunch(app.packageName)
    }
  }

  fun openAppInfo(packageName: String) {
    appsRepo.openAppInfo(packageName)
  }

  fun requestUninstall(packageName: String) {
    appsRepo.requestUninstall(packageName)
  }

  fun updateSearchQuery(query: String) {
    overlayState.update { it.copy(appSearchQuery = query) }
  }

  fun showJumpGrid() {
    overlayState.update { it.copy(isJumpGridVisible = true) }
  }

  fun hideJumpGrid() {
    overlayState.update { it.copy(isJumpGridVisible = false) }
  }

  fun stepGalleryPreview(delta: Int) {
    val count = uiState.value.galleryPresets.size
    if (count <= 1) return
    val base = manualGalleryIndex.value ?: uiState.value.currentGalleryIndex
    val next = (((base + delta) % count) + count) % count
    manualHoldUntilMs = currentTimeMillis() + 14_000L
    manualGalleryIndex.value = next
    viewModelScope.launch {
      if (uiState.value.themePreferences.pinnedGallerySlideId != null) {
        themeRepo.setPinnedGallerySlideId(uiState.value.galleryPresets[next].id)
      }
    }
  }

  fun setPinnedGallerySlide(slideId: String?) {
    manualGalleryIndex.value = null
    viewModelScope.launch {
      themeRepo.setPinnedGallerySlideId(slideId)
    }
  }

  fun setGalleryTreeUri(treeUriString: String) {
    val previous = uiState.value.themePreferences.galleryTreeUri
    if (previous != null && previous != treeUriString) {
      galleryMediaRepo.releaseTreePermission(previous)
    }
    galleryMediaRepo.persistTreePermission(treeUriString)
    manualGalleryIndex.value = null
    viewModelScope.launch {
      themeRepo.setGalleryTreeUri(treeUriString)
    }
  }

  fun clearGalleryTreeUri() {
    val previous = uiState.value.themePreferences.galleryTreeUri
    if (previous != null) {
      galleryMediaRepo.releaseTreePermission(previous)
    }
    viewModelScope.launch {
      themeRepo.setGalleryTreeUri(null)
    }
  }

  fun openGalleryApp() {
    systemNavigator.openGalleryApp()
  }

  fun importGalleryPhotos(uriStrings: List<String>) {
    if (uriStrings.isEmpty()) return
    viewModelScope.launch(ioDispatcher) {
      val savedPaths = galleryMediaRepo.importPhotos(uriStrings)
      if (savedPaths.isNotEmpty()) {
        themeRepo.addCustomGalleryPaths(savedPaths)
        manualHoldUntilMs = currentTimeMillis() + 12_000L
        manualGalleryIndex.value = 0
      }
    }
  }

  fun removeCustomGalleryPhoto(path: String) {
    viewModelScope.launch(ioDispatcher) {
      galleryMediaRepo.deletePhoto(path)
      themeRepo.removeCustomGalleryPath(path)
      val fileName = path.substringAfterLast('/').substringAfterLast('\\')
      val pinned = uiState.value.themePreferences.pinnedGallerySlideId
      if (pinned != null && pinned == "custom_$fileName") {
        themeRepo.setPinnedGallerySlideId(null)
      }
    }
  }

  fun openGalleryViewer(index: Int) {
    val count = uiState.value.galleryPresets.size
    overlayState.update {
      it.copy(
        isGalleryViewerOpen = true,
        selectedGalleryIndex = index.coerceIn(0, (count - 1).coerceAtLeast(0)),
      )
    }
  }

  fun closeGalleryViewer() {
    overlayState.update { it.copy(isGalleryViewerOpen = false) }
  }

  fun openSettings() {
    overlayState.update { it.copy(isSettingsOpen = true, selectedEditTileId = null) }
  }

  fun closeSettings() {
    overlayState.update { it.copy(isSettingsOpen = false) }
  }

  fun setThemeMode(mode: MetroThemeMode) {
    viewModelScope.launch { themeRepo.setThemeMode(mode) }
  }

  fun setAccentColor(hex: Long) {
    viewModelScope.launch { themeRepo.setAccentColor(hex) }
  }

  fun setTileGapDp(gapDp: Int) {
    viewModelScope.launch { themeRepo.setTileGapDp(gapDp) }
  }

  fun setShowSmallLabels(show: Boolean) {
    viewModelScope.launch { themeRepo.setShowSmallLabels(show) }
  }

  fun setUseAlbumArtAsBackdrop(enabled: Boolean) {
    viewModelScope.launch { themeRepo.setUseAlbumArtAsBackdrop(enabled) }
  }

  fun setPinnedAlbumArtPackage(packageName: String?) {
    viewModelScope.launch {
      themeRepo.setPinnedAlbumArtPackage(packageName)
      if (!packageName.isNullOrBlank()) {
        themeRepo.setUseAlbumArtAsBackdrop(true)
      }
    }
  }

  fun setSelectedIconPack(packageName: String?) {
    viewModelScope.launch { themeRepo.setSelectedIconPack(packageName) }
  }

  fun applySmartUsageLayout() {
    viewModelScope.launch {
      val current = uiState.value.pinnedTiles
      val ranked = uiState.value.rankedUsageApps
      val updated = smartLayoutUseCase.resizeAndReorderExisting(current, ranked)
      if (updated.isNotEmpty()) {
        tileRepo.replaceAllTiles(updated)
      }
    }
  }

  fun applySmartLayoutFromDefaults() {
    viewModelScope.launch {
      val apps = uiState.value.installedApps.ifEmpty { appsRepo.refreshInstalledApps() }
      val ranked = uiState.value.rankedUsageApps
      val mosaic = smartLayoutUseCase.buildSmartMosaic(apps, ranked)
      if (mosaic.isNotEmpty()) {
        tileRepo.replaceAllTiles(mosaic)
      }
    }
  }

  fun resetDefaultLayout() {
    viewModelScope.launch {
      val apps = appsRepo.refreshInstalledApps()
      tileRepo.resetDefaultLayout(apps)
    }
  }

  fun openNotificationListenerSettings() {
    systemNavigator.openNotificationListenerSettings()
  }

  fun openUsageAccessSettings() {
    systemNavigator.openUsageAccessSettings()
  }

  fun openGitHubReference() {
    systemNavigator.openUrl(GITHUB_REPO_URL)
  }

  fun dismissDefaultLauncherPrompt() {
    viewModelScope.launch {
      themeRepo.markDefaultLauncherPrompted()
    }
  }

  fun completeOnboarding() {
    overlayState.update { it.copy(isOnboardingForced = false) }
    viewModelScope.launch {
      themeRepo.setOnboardingCompleted(true)
    }
  }

  fun reopenOnboarding() {
    overlayState.update { it.copy(isSettingsOpen = false, isOnboardingForced = true) }
  }
}
