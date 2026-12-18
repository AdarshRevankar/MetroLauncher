package adrino.metro

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import adrino.metro.di.AppContainer
import adrino.metro.di.LauncherViewModelFactory
import adrino.metro.domain.model.MetroThemeMode
import adrino.metro.domain.model.TileKind
import adrino.metro.ui.components.MetroAlbumArtBackdrop
import adrino.metro.ui.components.MetroEaseOut
import adrino.metro.ui.components.MetroTileExpandLaunchOverlay
import adrino.metro.ui.components.MetroTranslucentBackdrop
import adrino.metro.ui.components.TileLaunchTransitionPayload
import adrino.metro.ui.feature.allapps.AllAppsScreen
import adrino.metro.ui.feature.gallery.GalleryViewerScreen
import adrino.metro.ui.feature.inspector.TileInspectorScreen
import adrino.metro.ui.feature.onboarding.MetroOnboardingScreen
import adrino.metro.ui.feature.settings.MetroSettingsScreen
import adrino.metro.ui.feature.start.StartScreen
import adrino.metro.ui.state.LauncherUiState
import adrino.metro.ui.theme.MetroLauncherTheme
import adrino.metro.ui.viewmodel.LauncherViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val container = (application as MetroApplication).appContainer
    val viewModelFactory = LauncherViewModelFactory(container)

    setContent {
      val viewModel: LauncherViewModel = viewModel(factory = viewModelFactory)
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()

      val isLight = uiState.themePreferences.isLightTheme
      LaunchedEffect(isLight) {
        val barStyle = if (!isLight) {
          SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
          SystemBarStyle.light(
            android.graphics.Color.TRANSPARENT,
            android.graphics.Color.TRANSPARENT,
          )
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
      }

      val lifecycleOwner = LocalLifecycleOwner.current
      DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
          if (event == Lifecycle.Event.ON_RESUME) {
            viewModel.refreshSystemState()
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
      }

      MetroLauncherTheme(
        themeMode = uiState.themePreferences.themeMode,
        accentColorHex = uiState.themePreferences.accentColorHex,
      ) {
        MetroLauncherRoot(
          uiState = uiState,
          viewModel = viewModel,
          container = container,
        )
      }
    }
  }
}

private fun drawableToImageBitmap(drawable: Drawable?): ImageBitmap? {
  if (drawable == null) return null
  return runCatching {
    val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceIn(48, 128) ?: 128
    val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceIn(48, 128) ?: 128
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    bmp.asImageBitmap()
  }.getOrNull()
}

@Composable
private fun MetroLauncherRoot(
  uiState: LauncherUiState,
  viewModel: LauncherViewModel,
  container: AppContainer,
) {
  val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
  val coroutineScope = rememberCoroutineScope()
  val context = LocalContext.current
  var activeLaunchPayload by remember { mutableStateOf<TileLaunchTransitionPayload?>(null) }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        activeLaunchPayload = null
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val defaultLauncherRequester = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
  ) {
    viewModel.refreshSystemState()
  }

  fun launchDefaultLauncherPicker() {
    val intent = container.androidSystemNavigator.createDefaultLauncherRequestIntent()
    val launched = runCatching {
      defaultLauncherRequester.launch(intent)
      true
    }.getOrDefault(false)
    if (!launched) {
      runCatching {
        context.startActivity(android.content.Intent(Settings.ACTION_HOME_SETTINGS))
      }
    }
  }

  val isTranslucent = uiState.themePreferences.themeMode == MetroThemeMode.TRANSLUCENT
  val isLightTheme = uiState.themePreferences.isLightTheme
  val hasLiveAlbumArtBackdrop = uiState.activeAlbumArtBitmap != null &&
    uiState.themePreferences.useAlbumArtAsBackdrop
  val hasBackdrop = isTranslucent || hasLiveAlbumArtBackdrop
  val accentColor = Color(uiState.themePreferences.accentColorHex)
  val showOnboarding = !uiState.isLoading &&
    uiState.themePreferences.hasSeededDefaults &&
    (!uiState.themePreferences.hasCompletedOnboarding || uiState.overlay.isOnboardingForced)

  BackHandler(enabled = uiState.overlay.selectedEditTileId != null && pagerState.currentPage == 0 && !showOnboarding) {
    viewModel.exitEditMode()
  }
  BackHandler(enabled = pagerState.currentPage == 1 && !showOnboarding) {
    coroutineScope.launch { pagerState.animateScrollToPage(0) }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(if (isTranslucent) Color(0xFF0A0C10) else MaterialTheme.colorScheme.background),
  ) {
    when {
      hasLiveAlbumArtBackdrop -> {
        MetroAlbumArtBackdrop(
          albumArt = uiState.activeAlbumArtBitmap,
          accentColor = accentColor,
          isLightTheme = isLightTheme,
        )
      }
      isTranslucent -> {
        MetroTranslucentBackdrop(
          presets = uiState.galleryPresets,
          currentIndex = uiState.currentGalleryIndex,
          accentColor = accentColor,
        )
      }
    }

    HorizontalPager(
      state = pagerState,
      userScrollEnabled = !showOnboarding &&
        uiState.overlay.selectedEditTileId == null &&
        uiState.overlay.inspectingTileId == null &&
        !uiState.overlay.isGalleryViewerOpen &&
        !uiState.overlay.isSettingsOpen &&
        activeLaunchPayload == null,
      modifier = Modifier.fillMaxSize(),
    ) { page ->
      when (page) {
        0 -> StartScreen(
          uiState = uiState,
          onTileTap = { tile, bounds ->
            if (uiState.overlay.selectedEditTileId != null) {
              viewModel.onTileTapped(tile)
            } else {
              val tileColor = tile.accentColorHex?.let { Color(it) } ?: accentColor
              val appIcon = tile.packageName?.let { uiState.appsByPackage[it]?.icon }
              val mediaArt = tile.packageName?.let {
                uiState.notificationsByPackage[it]?.mediaPlayback?.albumArt?.asImageBitmap()
              }
              val fallbackIcon = when (tile.tileKind) {
                TileKind.LIVE_GALLERY -> Icons.Filled.PhotoLibrary
                TileKind.CLOCK_CALENDAR -> Icons.Filled.Schedule
                TileKind.SYSTEM_STATS -> Icons.Filled.Storage
                TileKind.LAUNCHER_SETTINGS -> Icons.Filled.Settings
                TileKind.APP -> Icons.Filled.Apps
              }
              val isExternal = tile.tileKind == TileKind.APP ||
                tile.tileKind == TileKind.CLOCK_CALENDAR ||
                tile.tileKind == TileKind.SYSTEM_STATS
              activeLaunchPayload = TileLaunchTransitionPayload(
                startBounds = bounds,
                tileColor = tileColor,
                iconBitmap = drawableToImageBitmap(appIcon),
                albumArtBitmap = mediaArt,
                fallbackIcon = fallbackIcon,
                isExternalApp = isExternal,
                onCommitLaunch = { viewModel.onTileTapped(tile) },
              )
            }
          },
          onTileLongPress = viewModel::onTileLongPressed,
          onCycleTileSize = viewModel::cycleTileSize,
          onSetTileSize = viewModel::setTileSize,
          onCompactGrid = viewModel::compactTileGrid,
          onUnpinTile = viewModel::unpinTile,
          onInspectTile = viewModel::openTileInspector,
          onMoveTileEarlier = viewModel::moveTileEarlier,
          onMoveTileLater = viewModel::moveTileLater,
          onStepGalleryPreview = viewModel::stepGalleryPreview,
          onToggleAlbumArtBackdrop = { pkg ->
            val currentPinned = uiState.themePreferences.pinnedAlbumArtPackage
            if (currentPinned == pkg && uiState.themePreferences.useAlbumArtAsBackdrop) {
              viewModel.setPinnedAlbumArtPackage(null)
            } else {
              viewModel.setPinnedAlbumArtPackage(pkg)
            }
          },
          onExitEditMode = viewModel::exitEditMode,
          onOpenAllApps = {
            coroutineScope.launch { pagerState.animateScrollToPage(1) }
          },
          onOpenSettings = viewModel::openSettings,
        )
        1 -> AllAppsScreen(
          apps = uiState.installedApps,
          pinnedPackages = uiState.pinnedPackages,
          recentLaunchedPackages = uiState.overlay.recentLaunchedPackages,
          notificationsByPackage = uiState.notificationsByPackage,
          searchQuery = uiState.overlay.appSearchQuery,
          isJumpGridVisible = uiState.overlay.isJumpGridVisible,
          isTranslucentMode = hasBackdrop,
          groupAppsUseCase = container.groupAppsUseCase,
          onSearchQueryChange = viewModel::updateSearchQuery,
          onShowJumpGrid = viewModel::showJumpGrid,
          onHideJumpGrid = viewModel::hideJumpGrid,
          onLaunchApp = { app, bounds ->
            val mediaArt = uiState.notificationsByPackage[app.packageName]
              ?.mediaPlayback
              ?.albumArt
              ?.asImageBitmap()
            activeLaunchPayload = TileLaunchTransitionPayload(
              startBounds = bounds,
              tileColor = accentColor,
              iconBitmap = drawableToImageBitmap(app.icon),
              albumArtBitmap = mediaArt,
              fallbackIcon = Icons.Filled.Apps,
              isExternalApp = true,
              onCommitLaunch = { viewModel.launchApp(app) },
            )
          },
          onPinApp = { app, size -> viewModel.pinApp(app, size) },
          onUnpinApp = viewModel::unpinApp,
          onOpenAppInfo = viewModel::openAppInfo,
          onUninstallApp = viewModel::requestUninstall,
          onBackToStart = {
            coroutineScope.launch { pagerState.animateScrollToPage(0) }
          },
        )
      }
    }

    val inspectingTile = uiState.pinnedTiles.find { it.id == uiState.overlay.inspectingTileId }
    AnimatedVisibility(
      visible = inspectingTile != null,
      enter = scaleIn(initialScale = 0.90f, animationSpec = tween(240, easing = MetroEaseOut)) +
        slideInHorizontally(tween(240, easing = MetroEaseOut)) { it / 12 } +
        fadeIn(tween(200)),
      exit = scaleOut(targetScale = 1.05f, animationSpec = tween(180)) + fadeOut(tween(170)),
    ) {
      if (inspectingTile != null) {
        val pkg = inspectingTile.packageName
        val hasArt = pkg != null &&
          uiState.notificationsByPackage[pkg]?.mediaPlayback?.albumArt != null
        val isPinnedArt = pkg != null &&
          uiState.themePreferences.useAlbumArtAsBackdrop &&
          uiState.themePreferences.pinnedAlbumArtPackage == pkg
        TileInspectorScreen(
          tile = inspectingTile,
          globalAccentColor = accentColor,
          hasLiveAlbumArt = hasArt,
          isAlbumArtPinnedAsBackdrop = isPinnedArt,
          onToggleAlbumArtBackdrop = {
            if (pkg != null) {
              viewModel.setPinnedAlbumArtPackage(if (isPinnedArt) null else pkg)
            }
          },
          onSave = { label, size, colorHex, mono, live ->
            viewModel.saveTileCustomization(
              tile = inspectingTile,
              customLabel = label,
              tileSize = size,
              accentColorHex = colorHex,
              useMonochromeIcon = mono,
              enableLiveFlip = live,
            )
          },
          onOpenGalleryEditor = {
            viewModel.closeTileInspector()
            viewModel.exitEditMode()
            viewModel.openGalleryViewer(uiState.currentGalleryIndex)
          },
          onDismiss = viewModel::closeTileInspector,
        )
      }
    }

    AnimatedVisibility(
      visible = uiState.overlay.isGalleryViewerOpen,
      enter = scaleIn(initialScale = 0.91f, animationSpec = tween(240, easing = MetroEaseOut)) + fadeIn(tween(220)),
      exit = scaleOut(targetScale = 1.05f, animationSpec = tween(180)) + fadeOut(tween(180)),
    ) {
      GalleryViewerScreen(
        presets = uiState.galleryPresets,
        initialIndex = uiState.overlay.selectedGalleryIndex,
        pinnedSlideId = uiState.themePreferences.pinnedGallerySlideId,
        linkedFolderUri = uiState.themePreferences.galleryTreeUri,
        onPinSlide = viewModel::setPinnedGallerySlide,
        onLinkGalleryFolder = viewModel::setGalleryTreeUri,
        onUnlinkGalleryFolder = viewModel::clearGalleryTreeUri,
        onOpenGalleryApp = viewModel::openGalleryApp,
        onAddCustomPhotos = viewModel::importGalleryPhotos,
        onRemoveCustomPhoto = viewModel::removeCustomGalleryPhoto,
        onClose = viewModel::closeGalleryViewer,
      )
    }

    AnimatedVisibility(
      visible = uiState.overlay.isSettingsOpen,
      enter = scaleIn(initialScale = 0.90f, animationSpec = tween(240, easing = MetroEaseOut)) +
        slideInHorizontally(tween(240, easing = MetroEaseOut)) { it / 10 } +
        fadeIn(tween(220)),
      exit = slideOutHorizontally(tween(180)) { it / 12 } + fadeOut(tween(180)),
    ) {
      MetroSettingsScreen(
        preferences = uiState.themePreferences,
        availableIconPacks = uiState.overlay.availableIconPacks,
        rankedUsageApps = uiState.rankedUsageApps,
        appsByPackage = uiState.appsByPackage,
        pinnedPackages = uiState.pinnedPackages,
        isNotificationAccessEnabled = uiState.overlay.isNotificationAccessEnabled,
        isUsageAccessGranted = uiState.overlay.isUsageAccessGranted,
        isDefaultLauncher = uiState.overlay.isDefaultLauncher,
        onSetThemeMode = viewModel::setThemeMode,
        onSetAccentColor = viewModel::setAccentColor,
        onSetTileGapDp = viewModel::setTileGapDp,
        onSetShowSmallLabels = viewModel::setShowSmallLabels,
        onSetUseAlbumArtAsBackdrop = viewModel::setUseAlbumArtAsBackdrop,
        onClearPinnedAlbumArt = { viewModel.setPinnedAlbumArtPackage(null) },
        onSelectIconPack = viewModel::setSelectedIconPack,
        onPinLiveTile = viewModel::pinSystemTile,
        onPinApp = viewModel::pinApp,
        onApplySmartUsageLayout = viewModel::applySmartUsageLayout,
        onApplySmartLayoutFromDefaults = viewModel::applySmartLayoutFromDefaults,
        onLinkGalleryFolder = viewModel::setGalleryTreeUri,
        onOpenGalleryApp = viewModel::openGalleryApp,
        onOpenGalleryViewer = {
          viewModel.closeSettings()
          viewModel.openGalleryViewer(uiState.currentGalleryIndex)
        },
        onOpenNotificationSettings = viewModel::openNotificationListenerSettings,
        onOpenUsageAccessSettings = viewModel::openUsageAccessSettings,
        onOpenDefaultLauncherSettings = { launchDefaultLauncherPicker() },
        onOpenGitHubReference = viewModel::openGitHubReference,
        onReplayOnboarding = viewModel::reopenOnboarding,
        onResetLayout = viewModel::resetDefaultLayout,
        onClose = viewModel::closeSettings,
      )
    }

    AnimatedVisibility(
      visible = showOnboarding,
      enter = fadeIn(tween(280)),
      exit = slideOutHorizontally(tween(260, easing = MetroEaseOut)) { -it / 4 } + fadeOut(tween(220)),
    ) {
      MetroOnboardingScreen(
        preferences = uiState.themePreferences,
        isNotificationAccessEnabled = uiState.overlay.isNotificationAccessEnabled,
        isDefaultLauncher = uiState.overlay.isDefaultLauncher,
        onSetThemeMode = viewModel::setThemeMode,
        onSetAccentColor = viewModel::setAccentColor,
        onOpenNotificationSettings = viewModel::openNotificationListenerSettings,
        onRequestDefaultLauncher = { launchDefaultLauncherPicker() },
        onFinishOnboarding = viewModel::completeOnboarding,
      )
    }

    activeLaunchPayload?.let { payload ->
      MetroTileExpandLaunchOverlay(
        payload = payload,
        onAnimationFinished = { activeLaunchPayload = null },
      )
    }
  }
}
