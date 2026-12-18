package adrino.metro.ui

import android.app.Application
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.View
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import adrino.metro.data.local.MetroDatabase
import adrino.metro.data.local.MetroGridLayoutEngine
import adrino.metro.data.local.MetroGridLayoutResult
import adrino.metro.data.local.PinnedTileEntity
import adrino.metro.data.local.ThemePreferencesRepository
import adrino.metro.data.local.TileRepository
import adrino.metro.data.system.IconPackRepository
import adrino.metro.data.system.InstalledAppsRepository
import adrino.metro.data.system.NotificationLiveStore
import adrino.metro.data.system.SystemTelemetryRepository
import adrino.metro.model.ActiveNotificationSummary
import adrino.metro.model.BatteryTelemetry
import adrino.metro.model.ClockSnapshot
import adrino.metro.model.GalleryPreset
import adrino.metro.model.IconPackInfo
import adrino.metro.model.InstalledApp
import adrino.metro.model.MetroThemeMode
import adrino.metro.model.NetworkTelemetry
import adrino.metro.model.StorageTelemetry
import adrino.metro.model.ThemePreferences
import adrino.metro.model.TileKind
import adrino.metro.model.TileSize
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
  val isDefaultLauncher: Boolean = false,
  val availableIconPacks: List<IconPackInfo> = emptyList(),
  val recentLaunchedPackages: List<String> = emptyList(),
)

data class LauncherUiState(
  val isLoading: Boolean = true,
  val pinnedTiles: List<PinnedTileEntity> = emptyList(),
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
  val galleryPresets: List<GalleryPreset> = emptyList(),
  val currentGalleryIndex: Int = 0,
  val liveFlipCycle: Int = 0,
  val overlay: LauncherOverlayState = LauncherOverlayState(),
)

private data class TelemetryBundle(
  val clock: ClockSnapshot,
  val battery: BatteryTelemetry,
  val network: NetworkTelemetry,
  val storage: StorageTelemetry,
  val notifications: Map<String, ActiveNotificationSummary>,
)

private data class TickerBundle(
  val tick: Int,
  val flipCycle: Int,
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

  private val db = MetroDatabase.getInstance(application)
  private val tileRepo = TileRepository(db.pinnedTileDao())
  private val themeRepo = ThemePreferencesRepository(application)
  private val appsRepo = InstalledAppsRepository(application)
  private val iconPackRepo = IconPackRepository(application)
  private val telemetryRepo = SystemTelemetryRepository(application)

  private val overlayState = MutableStateFlow(
    LauncherOverlayState(
      isNotificationAccessEnabled = NotificationLiveStore.isAccessEnabled(application),
      isDefaultLauncher = isAppDefaultLauncher(application),
    )
  )

  private val manualGalleryIndex = MutableStateFlow<Int?>(null)
  private var manualHoldUntilMs: Long = 0L

  private val tickerFlow = flow {
    var tick = 0
    while (true) {
      if (manualGalleryIndex.value != null && System.currentTimeMillis() > manualHoldUntilMs) {
        manualGalleryIndex.value = null
      }
      emit(TickerBundle(tick = tick, flipCycle = tick))
      delay(4500L)
      tick++
    }
  }

  private val telemetryFlow = combine(
    telemetryRepo.observeClock(),
    telemetryRepo.observeBattery(),
    telemetryRepo.observeNetwork(),
    telemetryRepo.observeStorage(),
    NotificationLiveStore.notificationsByPackage,
  ) { clock, battery, network, storage, notifications ->
    TelemetryBundle(clock, battery, network, storage, notifications)
  }

  private val resolvedAppsFlow = combine(
    appsRepo.apps,
    themeRepo.preferences.map { it.selectedIconPackPackage }.distinctUntilChanged(),
  ) { rawApps, packPkg ->
    val pack = iconPackRepo.getLoadedIconPack(packPkg)
    if (pack == null) {
      rawApps
    } else {
      withContext(Dispatchers.IO) {
        rawApps.map { app ->
          app.copy(
            icon = iconPackRepo.resolveIcon(
              packageName = app.packageName,
              activityName = app.activityName,
              fallbackIcon = app.icon,
              pack = pack,
            )
          )
        }
      }
    }
  }

  private val tickerWithManualFlow = combine(
    tickerFlow,
    manualGalleryIndex,
  ) { ticker, manual ->
    ticker to manual
  }

  val uiState: StateFlow<LauncherUiState> = combine(
    tileRepo.pinnedTiles,
    resolvedAppsFlow,
    themeRepo.preferences,
    telemetryFlow,
    combine(tickerWithManualFlow, overlayState) { t, o -> t to o },
  ) { tiles, apps, prefs, telemetry, (tickerPair, overlay) ->
    val (ticker, manualIdx) = tickerPair
    val byPkg = apps.associateBy { it.packageName }
    val pinnedPkgs = tiles.mapNotNull { it.packageName }.toSet()

    val customSlides = prefs.customGalleryPaths.mapIndexedNotNull { idx, path ->
      val f = File(path)
      if (f.exists()) {
        GalleryPreset(
          id = "custom_${f.name}",
          title = "personal photo ${idx + 1}",
          location = "Device Gallery",
          drawableRes = null,
          customFilePath = path,
        )
      } else {
        null
      }
    }
    val allSlides = customSlides + telemetryRepo.galleryPresets
    val pinnedSlideIndex = prefs.pinnedGallerySlideId?.let { pinnedId ->
      allSlides.indexOfFirst { it.id == pinnedId }.takeIf { it >= 0 }
    }
    val resolvedGalleryIndex = when {
      allSlides.isEmpty() -> 0
      manualIdx != null -> ((manualIdx % allSlides.size) + allSlides.size) % allSlides.size
      pinnedSlideIndex != null -> pinnedSlideIndex
      else -> ticker.tick % allSlides.size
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
      galleryPresets = allSlides,
      currentGalleryIndex = resolvedGalleryIndex,
      liveFlipCycle = ticker.flipCycle,
      overlay = overlay,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = LauncherUiState(galleryPresets = telemetryRepo.galleryPresets),
  )

  init {
    viewModelScope.launch {
      val apps = appsRepo.refreshInstalledApps()
      tileRepo.seedInitialLayoutIfEmpty(apps)
      themeRepo.markDefaultsSeeded()
      val packs = iconPackRepo.discoverIconPacks()
      overlayState.update { it.copy(availableIconPacks = packs) }
    }
    viewModelScope.launch {
      appsRepo.observePackageChanges().collect {
        val updatedApps = appsRepo.refreshInstalledApps()
        val packs = iconPackRepo.discoverIconPacks()
        overlayState.update { it.copy(availableIconPacks = packs) }
        val installedSet = updatedApps.map { it.packageName }.toSet()
        val currentTiles = uiState.value.pinnedTiles
        currentTiles
          .filter { it.tileKind == TileKind.APP && it.packageName != null && it.packageName !in installedSet }
          .forEach { removed -> tileRepo.unpinTile(removed.id) }
      }
    }
  }

  fun refreshSystemState() {
    val app = getApplication<Application>()
    overlayState.update {
      it.copy(
        isNotificationAccessEnabled = NotificationLiveStore.isAccessEnabled(app),
        isDefaultLauncher = isAppDefaultLauncher(app),
      )
    }
    viewModelScope.launch {
      appsRepo.refreshInstalledApps()
      val packs = iconPackRepo.discoverIconPacks()
      overlayState.update { it.copy(availableIconPacks = packs) }
    }
  }

  private fun recordRecentLaunch(packageName: String) {
    overlayState.update { state ->
      val next = (listOf(packageName) + state.recentLaunchedPackages.filterNot { it == packageName }).take(8)
      state.copy(recentLaunchedPackages = next)
    }
  }

  fun onTileTapped(
    tile: PinnedTileEntity,
    sourceView: View? = null,
    launchBounds: Rect? = null,
  ) {
    if (overlayState.value.selectedEditTileId != null) {
      overlayState.update { it.copy(selectedEditTileId = tile.id) }
      return
    }
    when (tile.tileKind) {
      TileKind.APP -> {
        val pkg = tile.packageName ?: return
        if (appsRepo.launchApp(pkg, tile.activityName, sourceView, launchBounds)) {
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
      TileKind.CLOCK_CALENDAR -> {
        val clockIntent = Intent(Intent.ACTION_MAIN).apply {
          addCategory(Intent.CATEGORY_APP_CALENDAR)
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
        }
        val launched = runCatching {
          getApplication<Application>().startActivity(clockIntent)
          true
        }.getOrDefault(false)
        if (!launched) {
          val alarmIntent = Intent("android.intent.action.SHOW_ALARMS").apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
          }
          runCatching { getApplication<Application>().startActivity(alarmIntent) }
        }
      }
      TileKind.SYSTEM_STATS -> {
        val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
        }
        val launched = runCatching {
          getApplication<Application>().startActivity(intent)
          true
        }.getOrDefault(false)
        if (!launched) {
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

  fun cycleTileSize(tile: PinnedTileEntity) {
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
    tile: PinnedTileEntity,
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

  fun launchApp(
    app: InstalledApp,
    sourceView: View? = null,
    launchBounds: Rect? = null,
  ) {
    if (appsRepo.launchApp(app.packageName, app.activityName, sourceView, launchBounds)) {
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
    manualHoldUntilMs = System.currentTimeMillis() + 14_000L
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

  fun importGalleryPhotos(uris: List<Uri>) {
    if (uris.isEmpty()) return
    val app = getApplication<Application>()
    viewModelScope.launch(Dispatchers.IO) {
      val galleryDir = File(app.filesDir, "gallery").apply { mkdirs() }
      val savedPaths = mutableListOf<String>()
      uris.take(8).forEachIndexed { index, uri ->
        runCatching {
          val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
          app.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
          }
          val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
          var sampleSize = 1
          while (maxDim / sampleSize > 1080) {
            sampleSize *= 2
          }
          val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
          val decoded = app.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
          }
          if (decoded != null) {
            val outFile = File(galleryDir, "metro_${System.currentTimeMillis()}_$index.jpg")
            FileOutputStream(outFile).use { fos ->
              decoded.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            decoded.recycle()
            savedPaths += outFile.absolutePath
          }
        }
      }
      if (savedPaths.isNotEmpty()) {
        themeRepo.addCustomGalleryPaths(savedPaths)
        manualHoldUntilMs = System.currentTimeMillis() + 12_000L
        manualGalleryIndex.value = 0
      }
    }
  }

  fun removeCustomGalleryPhoto(path: String) {
    viewModelScope.launch(Dispatchers.IO) {
      runCatching { File(path).delete() }
      themeRepo.removeCustomGalleryPath(path)
      val pinned = uiState.value.themePreferences.pinnedGallerySlideId
      if (pinned != null && pinned == "custom_${File(path).name}") {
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

  fun setSelectedIconPack(packageName: String?) {
    viewModelScope.launch { themeRepo.setSelectedIconPack(packageName) }
  }

  fun resetDefaultLayout() {
    viewModelScope.launch {
      val apps = appsRepo.refreshInstalledApps()
      tileRepo.resetDefaultLayout(apps)
    }
  }

  fun openNotificationListenerSettings() {
    runCatching {
      val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      getApplication<Application>().startActivity(intent)
    }
  }

  fun createDefaultLauncherRequestIntent(): Intent {
    val app = getApplication<Application>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = app.getSystemService(RoleManager::class.java)
      if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
        return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
      }
    }
    return Intent(Settings.ACTION_HOME_SETTINGS)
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

  private fun isAppDefaultLauncher(app: Application): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = app.getSystemService(RoleManager::class.java)
      if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
        return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
      }
    }
    val homeIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_HOME)
    }
    val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      app.packageManager.resolveActivity(
        homeIntent,
        PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
      )
    } else {
      @Suppress("DEPRECATION")
      app.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
    }
    return resolved?.activityInfo?.packageName == app.packageName
  }
}
