package adrino.metro.ui.viewmodel

import adrino.metro.domain.model.AppCategory
import adrino.metro.domain.model.GalleryPreset
import adrino.metro.domain.model.IconPackInfo
import adrino.metro.domain.model.InstalledApp
import adrino.metro.domain.model.MetroThemeMode
import adrino.metro.domain.model.TileKind
import adrino.metro.domain.model.TileSize
import adrino.metro.fakes.FakeAppUsageRepository
import adrino.metro.fakes.FakeGalleryMediaRepository
import adrino.metro.fakes.FakeIconPackRepository
import adrino.metro.fakes.FakeInstalledAppsRepository
import adrino.metro.fakes.FakeNotificationRepository
import adrino.metro.fakes.FakeSystemNavigator
import adrino.metro.fakes.FakeSystemTelemetryRepository
import adrino.metro.fakes.FakeThemePreferencesRepository
import adrino.metro.fakes.FakeTileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModelTest {

  private val mainDispatcher = StandardTestDispatcher()

  private lateinit var tileRepo: FakeTileRepository
  private lateinit var themeRepo: FakeThemePreferencesRepository
  private lateinit var appsRepo: FakeInstalledAppsRepository
  private lateinit var iconPackRepo: FakeIconPackRepository
  private lateinit var telemetryRepo: FakeSystemTelemetryRepository
  private lateinit var notificationRepo: FakeNotificationRepository
  private lateinit var galleryMediaRepo: FakeGalleryMediaRepository
  private lateinit var appUsageRepo: FakeAppUsageRepository
  private lateinit var systemNavigator: FakeSystemNavigator

  private val sampleApps = listOf(
    InstalledApp("com.spotify.music", "Main", "Spotify", category = AppCategory.MUSIC_AUDIO),
    InstalledApp("org.telegram.messenger", "Main", "Telegram", category = AppCategory.SOCIAL),
    InstalledApp("com.example.notes", "Main", "Notes", category = AppCategory.PRODUCTIVITY),
  )

  @Before
  fun setUp() {
    Dispatchers.setMain(mainDispatcher)
    tileRepo = FakeTileRepository()
    themeRepo = FakeThemePreferencesRepository()
    appsRepo = FakeInstalledAppsRepository(sampleApps)
    iconPackRepo = FakeIconPackRepository(listOf(IconPackInfo("com.pack.delta", "Delta")))
    telemetryRepo = FakeSystemTelemetryRepository()
    notificationRepo = FakeNotificationRepository(accessEnabled = true)
    galleryMediaRepo = FakeGalleryMediaRepository()
    appUsageRepo = FakeAppUsageRepository(
      accessGranted = true,
      metrics = mapOf("org.telegram.messenger" to (5_000_000L to 1000L)),
    )
    systemNavigator = FakeSystemNavigator(defaultLauncher = true)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  private fun createViewModel(clockMillis: () -> Long = { 1000L }): LauncherViewModel {
    return LauncherViewModel(
      tileRepo = tileRepo,
      themeRepo = themeRepo,
      appsRepo = appsRepo,
      iconPackRepo = iconPackRepo,
      telemetryRepo = telemetryRepo,
      notificationRepo = notificationRepo,
      galleryMediaRepo = galleryMediaRepo,
      appUsageRepo = appUsageRepo,
      systemNavigator = systemNavigator,
      ioDispatcher = mainDispatcher,
      currentTimeMillis = clockMillis,
      enableAutoTicker = false,
    )
  }

  private fun TestScope.collectUiState(vm: LauncherViewModel) =
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
      vm.uiState.collect {}
    }

  @Test
  fun `init seeds default tiles, discovers icon packs, and ranks apps by usage`() = runTest(mainDispatcher) {
    val vm = createViewModel()
    collectUiState(vm)
    advanceUntilIdle()

    assertEquals(1, tileRepo.seedCalls)
    assertTrue(vm.uiState.value.themePreferences.hasSeededDefaults)
    assertEquals(4, vm.uiState.value.pinnedTiles.size)
    assertEquals(listOf("Delta"), vm.uiState.value.overlay.availableIconPacks.map { it.label })
    assertTrue(vm.uiState.value.overlay.isNotificationAccessEnabled)
    assertTrue(vm.uiState.value.overlay.isUsageAccessGranted)
    assertTrue(vm.uiState.value.overlay.isDefaultLauncher)
    assertEquals("org.telegram.messenger", vm.uiState.value.rankedUsageApps.first().packageName)
  }

  @Test
  fun `pin resize compact customize and unpin tile flow works end to end`() = runTest(mainDispatcher) {
    val vm = createViewModel()
    collectUiState(vm)
    advanceUntilIdle()

    val notes = sampleApps[2]
    vm.pinApp(notes, TileSize.SMALL)
    advanceUntilIdle()

    val pinnedNotes = vm.uiState.value.pinnedTiles.first { it.packageName == notes.packageName }
    assertEquals(TileSize.SMALL, pinnedNotes.tileSize)

    vm.setTileSize(pinnedNotes.id, TileSize.FULL)
    advanceUntilIdle()
    assertEquals(TileSize.FULL, vm.uiState.value.pinnedTiles.first { it.id == pinnedNotes.id }.tileSize)

    vm.compactTileGrid()
    advanceUntilIdle()
    assertEquals(1, tileRepo.compactCalls)

    vm.saveTileCustomization(
      tile = vm.uiState.value.pinnedTiles.first { it.id == pinnedNotes.id },
      customLabel = "  Quick Notes  ",
      tileSize = TileSize.MEDIUM,
      accentColorHex = 0xFF00ABA9,
      useMonochromeIcon = true,
      enableLiveFlip = false,
    )
    advanceUntilIdle()
    val updated = vm.uiState.value.pinnedTiles.first { it.id == pinnedNotes.id }
    assertEquals("Quick Notes", updated.customLabel)
    assertEquals(TileSize.MEDIUM, updated.tileSize)
    assertEquals(0xFF00ABA9, updated.accentColorHex)
    assertTrue(updated.useMonochromeIcon)
    assertFalse(updated.enableLiveFlip)

    vm.onTileLongPressed(updated.id)
    advanceUntilIdle()
    assertEquals(updated.id, vm.uiState.value.overlay.selectedEditTileId)
    vm.unpinTile(updated.id)
    advanceUntilIdle()
    assertNull(vm.uiState.value.overlay.selectedEditTileId)
    assertFalse(vm.uiState.value.pinnedTiles.any { it.id == updated.id })
  }

  @Test
  fun `tapping app tile launches app and persists launch count without duplicates`() = runTest(mainDispatcher) {
    val vm = createViewModel()
    collectUiState(vm)
    advanceUntilIdle()

    val spotifyTile = vm.uiState.value.pinnedTiles.first { it.packageName == "com.spotify.music" }
    val telegramTile = vm.uiState.value.pinnedTiles.first { it.packageName == "org.telegram.messenger" }

    vm.onTileTapped(spotifyTile)
    vm.onTileTapped(telegramTile)
    vm.onTileTapped(spotifyTile)
    advanceUntilIdle()

    assertEquals(
      listOf("com.spotify.music", "org.telegram.messenger"),
      vm.uiState.value.overlay.recentLaunchedPackages,
    )
    assertEquals(2, vm.uiState.value.themePreferences.appLaunchCounts["com.spotify.music"])
    assertEquals(1, vm.uiState.value.themePreferences.appLaunchCounts["org.telegram.messenger"])
  }

  @Test
  fun `linking gallery folder streams live images and removes dummy presets`() = runTest(mainDispatcher) {
    val vm = createViewModel()
    collectUiState(vm)
    advanceUntilIdle()

    assertTrue(vm.uiState.value.galleryPresets.isEmpty())

    galleryMediaRepo.liveFolderFlow.value = listOf(
      GalleryPreset("live_1", "Sunset", "Camera", contentUriString = "content://tree/1", timestampMs = 500L),
    )
    vm.setGalleryTreeUri("content://com.android.externalstorage.documents/tree/primary%3ADCIM")
    advanceUntilIdle()

    assertEquals(
      "content://com.android.externalstorage.documents/tree/primary%3ADCIM",
      galleryMediaRepo.persistedTreeUri,
    )
    assertEquals(listOf("live_1"), vm.uiState.value.galleryPresets.map { it.id })

    galleryMediaRepo.nextImportedPaths = listOf("/files/gallery/trip.jpg")
    vm.importGalleryPhotos(listOf("content://media/picker/1"))
    advanceUntilIdle()

    assertEquals("custom_trip.jpg", vm.uiState.value.galleryPresets.first().id)
    assertEquals(0, vm.uiState.value.currentGalleryIndex)

    vm.setPinnedGallerySlide("custom_trip.jpg")
    advanceUntilIdle()
    vm.stepGalleryPreview(1)
    advanceUntilIdle()
    assertEquals("live_1", vm.uiState.value.themePreferences.pinnedGallerySlideId)

    vm.setPinnedGallerySlide("custom_trip.jpg")
    advanceUntilIdle()
    vm.removeCustomGalleryPhoto("/files/gallery/trip.jpg")
    advanceUntilIdle()
    assertEquals(listOf("/files/gallery/trip.jpg"), galleryMediaRepo.deletedFiles)
    assertNull(vm.uiState.value.themePreferences.pinnedGallerySlideId)
  }

  @Test
  fun `smart mosaic rebuilds top row with 3 medium tiles and opens github reference`() = runTest(mainDispatcher) {
    val vm = createViewModel()
    collectUiState(vm)
    advanceUntilIdle()

    vm.applySmartLayoutFromDefaults()
    advanceUntilIdle()

    val tiles = vm.uiState.value.pinnedTiles
    assertEquals(TileKind.CLOCK_CALENDAR, tiles[0].tileKind)
    assertEquals(TileSize.MEDIUM, tiles[0].tileSize)
    assertEquals("org.telegram.messenger", tiles[1].packageName)
    assertEquals(TileSize.MEDIUM, tiles[1].tileSize)
    assertEquals(TileSize.MEDIUM, tiles[2].tileSize)
    val galleryTile = tiles.first { it.tileKind == TileKind.LIVE_GALLERY }
    assertEquals(TileSize.FULL, galleryTile.tileSize)

    vm.openGitHubReference()
    vm.openGalleryApp()
    vm.openUsageAccessSettings()
    assertEquals(listOf(LauncherViewModel.GITHUB_REPO_URL), systemNavigator.openedUrls)
    assertEquals(1, systemNavigator.galleryAppCalls)
    assertEquals(1, systemNavigator.usageSettingsCalls)
  }

  @Test
  fun `theme mode accent album art backdrop icon pack and onboarding toggles update state`() = runTest(mainDispatcher) {
    val vm = createViewModel()
    collectUiState(vm)
    advanceUntilIdle()

    vm.setThemeMode(MetroThemeMode.TRANSLUCENT)
    vm.setAccentColor(0xFFA20025)
    vm.setTileGapDp(6)
    vm.setShowSmallLabels(true)
    vm.setUseAlbumArtAsBackdrop(false)
    vm.setPinnedAlbumArtPackage("com.spotify.music")
    vm.setSelectedIconPack("com.pack.delta")
    vm.completeOnboarding()
    advanceUntilIdle()

    val prefs = vm.uiState.value.themePreferences
    assertEquals(MetroThemeMode.TRANSLUCENT, prefs.themeMode)
    assertEquals(0xFFA20025, prefs.accentColorHex)
    assertEquals(6, prefs.tileGapDp)
    assertTrue(prefs.showSmallTileLabels)
    assertTrue(prefs.useAlbumArtAsBackdrop) // auto-enabled when pinning album art
    assertEquals("com.spotify.music", prefs.pinnedAlbumArtPackage)
    assertEquals("com.pack.delta", prefs.selectedIconPackPackage)
    assertEquals("com.pack.delta", iconPackRepo.lastAppliedPackage)
    assertTrue(prefs.hasCompletedOnboarding)
    assertFalse(vm.uiState.value.overlay.isOnboardingForced)

    vm.reopenOnboarding()
    advanceUntilIdle()
    assertTrue(vm.uiState.value.overlay.isOnboardingForced)
  }

  @Test
  fun `uninstalling an app removes its pinned tile on package change broadcast`() = runTest(mainDispatcher) {
    val vm = createViewModel()
    collectUiState(vm)
    advanceUntilIdle()

    assertTrue(vm.uiState.value.pinnedTiles.any { it.packageName == "org.telegram.messenger" })

    appsRepo.backingApps = sampleApps.filterNot { it.packageName == "org.telegram.messenger" }
    appsRepo.packageChanges.emit(Unit)
    advanceUntilIdle()

    assertFalse(vm.uiState.value.pinnedTiles.any { it.packageName == "org.telegram.messenger" })
  }
}
