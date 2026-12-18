package adrino.metro.ui.viewmodel

import adrino.metro.domain.model.AppCategory
import adrino.metro.domain.model.IconPackInfo
import adrino.metro.domain.model.InstalledApp
import adrino.metro.domain.model.MetroThemeMode
import adrino.metro.domain.model.TileKind
import adrino.metro.domain.model.TileSize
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
  fun `init seeds default tiles, marks defaults seeded, and discovers icon packs`() = runTest(mainDispatcher) {
    val vm = createViewModel()
    collectUiState(vm)
    advanceUntilIdle()

    assertEquals(1, tileRepo.seedCalls)
    assertTrue(vm.uiState.value.themePreferences.hasSeededDefaults)
    assertEquals(4, vm.uiState.value.pinnedTiles.size)
    assertEquals(listOf("Delta"), vm.uiState.value.overlay.availableIconPacks.map { it.label })
    assertTrue(vm.uiState.value.overlay.isNotificationAccessEnabled)
    assertTrue(vm.uiState.value.overlay.isDefaultLauncher)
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

    vm.setTileSize(pinnedNotes.id, TileSize.WIDE)
    advanceUntilIdle()
    assertEquals(TileSize.WIDE, vm.uiState.value.pinnedTiles.first { it.id == pinnedNotes.id }.tileSize)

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
  fun `tapping app tile launches app and tracks recency without duplicates`() = runTest(mainDispatcher) {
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
  }

  @Test
  fun `tapping system stats opens battery settings and falls back to settings when unavailable`() = runTest(mainDispatcher) {
    systemNavigator.batteryOpens = false
    val vm = createViewModel()
    collectUiState(vm)
    advanceUntilIdle()

    vm.onTileTapped(
      adrino.metro.domain.model.PinnedTile(
        id = 99L,
        tileKind = TileKind.SYSTEM_STATS,
        customLabel = "Device",
        tileSize = TileSize.MEDIUM,
        sortOrder = 99,
      )
    )
    advanceUntilIdle()

    assertEquals(1, systemNavigator.batteryCalls)
    assertTrue(vm.uiState.value.overlay.isSettingsOpen)
  }

  @Test
  fun `gallery import pin step and remove custom photo behave cleanly`() = runTest(mainDispatcher) {
    val vm = createViewModel()
    collectUiState(vm)
    advanceUntilIdle()

    galleryMediaRepo.nextImportedPaths = listOf("/files/gallery/trip.jpg")
    vm.importGalleryPhotos(listOf("content://media/picker/1"))
    advanceUntilIdle()

    assertEquals("custom_trip.jpg", vm.uiState.value.galleryPresets.first().id)
    assertEquals(0, vm.uiState.value.currentGalleryIndex)

    vm.setPinnedGallerySlide("custom_trip.jpg")
    advanceUntilIdle()
    assertEquals("custom_trip.jpg", vm.uiState.value.themePreferences.pinnedGallerySlideId)

    vm.stepGalleryPreview(1)
    advanceUntilIdle()
    assertEquals("alpine", vm.uiState.value.themePreferences.pinnedGallerySlideId)

    vm.setPinnedGallerySlide("custom_trip.jpg")
    advanceUntilIdle()
    vm.removeCustomGalleryPhoto("/files/gallery/trip.jpg")
    advanceUntilIdle()
    assertEquals(listOf("/files/gallery/trip.jpg"), galleryMediaRepo.deletedFiles)
    assertNull(vm.uiState.value.themePreferences.pinnedGallerySlideId)
  }

  @Test
  fun `theme mode accent icon pack and onboarding toggles update state`() = runTest(mainDispatcher) {
    val vm = createViewModel()
    collectUiState(vm)
    advanceUntilIdle()

    vm.setThemeMode(MetroThemeMode.TRANSLUCENT)
    vm.setAccentColor(0xFFA20025)
    vm.setTileGapDp(12)
    vm.setShowSmallLabels(true)
    vm.setSelectedIconPack("com.pack.delta")
    vm.completeOnboarding()
    advanceUntilIdle()

    val prefs = vm.uiState.value.themePreferences
    assertEquals(MetroThemeMode.TRANSLUCENT, prefs.themeMode)
    assertEquals(0xFFA20025, prefs.accentColorHex)
    assertEquals(12, prefs.tileGapDp)
    assertTrue(prefs.showSmallTileLabels)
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
