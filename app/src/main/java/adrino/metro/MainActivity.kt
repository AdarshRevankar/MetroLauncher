package adrino.metro

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect as AndroidRect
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import adrino.metro.model.MetroThemeMode
import adrino.metro.model.TileKind
import adrino.metro.ui.LauncherUiState
import adrino.metro.ui.LauncherViewModel
import adrino.metro.ui.components.MetroTileExpandLaunchOverlay
import adrino.metro.ui.components.MetroTranslucentBackdrop
import adrino.metro.ui.components.TileLaunchTransitionPayload
import adrino.metro.ui.screens.AllAppsScreen
import adrino.metro.ui.screens.GalleryViewerScreen
import adrino.metro.ui.screens.MetroSettingsScreen
import adrino.metro.ui.screens.StartScreen
import adrino.metro.ui.screens.TileInspectorScreen
import adrino.metro.ui.theme.MetroLauncherTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: LauncherViewModel = viewModel()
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
        )
      }
    }
  }
}

private fun Rect.toAndroidRect(): AndroidRect = AndroidRect(
  left.roundToInt(),
  top.roundToInt(),
  right.roundToInt(),
  bottom.roundToInt(),
)

private fun drawableToImageBitmap(drawable: android.graphics.drawable.Drawable?): ImageBitmap? {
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
) {
  val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
  val coroutineScope = rememberCoroutineScope()
  val context = LocalContext.current
  val rootView = LocalView.current
  var activeLaunchPayload by remember { mutableStateOf<TileLaunchTransitionPayload?>(null) }

  val defaultLauncherRequester = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
  ) {
    viewModel.refreshSystemState()
  }

  fun launchDefaultLauncherPicker() {
    val intent = viewModel.createDefaultLauncherRequestIntent()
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
  val accentColor = Color(uiState.themePreferences.accentColorHex)

  // Handle back from All Apps -> Start Screen, and from Edit Mode -> Normal Start
  BackHandler(enabled = uiState.overlay.selectedEditTileId != null && pagerState.currentPage == 0) {
    viewModel.exitEditMode()
  }
  BackHandler(enabled = pagerState.currentPage == 1) {
    coroutineScope.launch { pagerState.animateScrollToPage(0) }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(if (isTranslucent) Color(0xFF0A0C10) else MaterialTheme.colorScheme.background),
  ) {
    if (isTranslucent) {
      MetroTranslucentBackdrop(
        presets = uiState.galleryPresets,
        currentIndex = uiState.currentGalleryIndex,
        accentColor = accentColor,
      )
    }

    HorizontalPager(
      state = pagerState,
      userScrollEnabled = uiState.overlay.selectedEditTileId == null &&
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
                fallbackIcon = fallbackIcon,
                isExternalApp = isExternal,
                onCommitLaunch = {
                  viewModel.onTileTapped(tile, rootView, bounds.toAndroidRect())
                },
              )
            }
          },
          onTileLongPress = viewModel::onTileLongPressed,
          onCycleTileSize = viewModel::cycleTileSize,
          onUnpinTile = viewModel::unpinTile,
          onInspectTile = viewModel::openTileInspector,
          onMoveTileEarlier = viewModel::moveTileEarlier,
          onMoveTileLater = viewModel::moveTileLater,
          onExitEditMode = viewModel::exitEditMode,
          onOpenAllApps = {
            coroutineScope.launch { pagerState.animateScrollToPage(1) }
          },
          onOpenSettings = viewModel::openSettings,
        )
        1 -> AllAppsScreen(
          apps = uiState.installedApps,
          pinnedPackages = uiState.pinnedPackages,
          notificationsByPackage = uiState.notificationsByPackage,
          searchQuery = uiState.overlay.appSearchQuery,
          isJumpGridVisible = uiState.overlay.isJumpGridVisible,
          isTranslucentMode = isTranslucent,
          onSearchQueryChange = viewModel::updateSearchQuery,
          onShowJumpGrid = viewModel::showJumpGrid,
          onHideJumpGrid = viewModel::hideJumpGrid,
          onLaunchApp = { app, bounds ->
            activeLaunchPayload = TileLaunchTransitionPayload(
              startBounds = bounds,
              tileColor = accentColor,
              iconBitmap = drawableToImageBitmap(app.icon),
              fallbackIcon = Icons.Filled.Apps,
              isExternalApp = true,
              onCommitLaunch = {
                viewModel.launchApp(app, rootView, bounds.toAndroidRect())
              },
            )
          },
          onPinApp = { app, size ->
            viewModel.pinApp(app, size)
          },
          onUnpinApp = viewModel::unpinApp,
          onOpenAppInfo = viewModel::openAppInfo,
          onUninstallApp = viewModel::requestUninstall,
          onBackToStart = {
            coroutineScope.launch { pagerState.animateScrollToPage(0) }
          },
        )
      }
    }

    // Tile Customization Inspector Overlay (WP zoom-in transition)
    val inspectingTile = uiState.pinnedTiles.find { it.id == uiState.overlay.inspectingTileId }
    AnimatedVisibility(
      visible = inspectingTile != null,
      enter = scaleIn(initialScale = 0.88f, animationSpec = tween(240)) + fadeIn(tween(200)),
      exit = scaleOut(targetScale = 1.06f, animationSpec = tween(180)) + fadeOut(tween(180)),
    ) {
      if (inspectingTile != null) {
        TileInspectorScreen(
          tile = inspectingTile,
          globalAccentColor = accentColor,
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
          onDismiss = viewModel::closeTileInspector,
        )
      }
    }

    // Full-Screen Scenic Gallery Viewer Overlay (WP zoom-in transition)
    AnimatedVisibility(
      visible = uiState.overlay.isGalleryViewerOpen,
      enter = scaleIn(initialScale = 0.9f, animationSpec = tween(240)) + fadeIn(tween(220)),
      exit = scaleOut(targetScale = 1.05f, animationSpec = tween(180)) + fadeOut(tween(180)),
    ) {
      GalleryViewerScreen(
        presets = uiState.galleryPresets,
        initialIndex = uiState.overlay.selectedGalleryIndex,
        onClose = viewModel::closeGalleryViewer,
      )
    }

    // Metro Theme & Launcher Settings Overlay (WP zoom-in transition)
    AnimatedVisibility(
      visible = uiState.overlay.isSettingsOpen,
      enter = scaleIn(initialScale = 0.88f, animationSpec = tween(240)) + fadeIn(tween(220)),
      exit = scaleOut(targetScale = 1.06f, animationSpec = tween(180)) + fadeOut(tween(180)),
    ) {
      MetroSettingsScreen(
        preferences = uiState.themePreferences,
        availableIconPacks = uiState.overlay.availableIconPacks,
        isNotificationAccessEnabled = uiState.overlay.isNotificationAccessEnabled,
        isDefaultLauncher = uiState.overlay.isDefaultLauncher,
        onSetThemeMode = viewModel::setThemeMode,
        onSetAccentColor = viewModel::setAccentColor,
        onSetTileGapDp = viewModel::setTileGapDp,
        onSetShowSmallLabels = viewModel::setShowSmallLabels,
        onSelectIconPack = viewModel::setSelectedIconPack,
        onPinLiveTile = viewModel::pinSystemTile,
        onOpenNotificationSettings = viewModel::openNotificationListenerSettings,
        onOpenDefaultLauncherSettings = { launchDefaultLauncherPicker() },
        onResetLayout = viewModel::resetDefaultLayout,
        onClose = viewModel::closeSettings,
      )
    }

    // Windows Phone Tile-Expanding Launch Animation Overlay
    activeLaunchPayload?.let { payload ->
      MetroTileExpandLaunchOverlay(
        payload = payload,
        onAnimationFinished = { activeLaunchPayload = null },
      )
    }

    val shouldAskDefaultLauncher = !uiState.isLoading &&
      uiState.themePreferences.hasSeededDefaults &&
      !uiState.themePreferences.hasPromptedDefaultLauncher &&
      !uiState.overlay.isDefaultLauncher

    if (shouldAskDefaultLauncher) {
      DefaultLauncherPromptDialog(
        onSetDefault = {
          viewModel.dismissDefaultLauncherPrompt()
          launchDefaultLauncherPicker()
        },
        onDismiss = viewModel::dismissDefaultLauncherPrompt,
      )
    }
  }
}

@Composable
private fun DefaultLauncherPromptDialog(
  onSetDefault: () -> Unit,
  onDismiss: () -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier
        .fillMaxWidth()
        .border(2.dp, MaterialTheme.colorScheme.primary),
    ) {
      Column(modifier = Modifier.padding(22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(44.dp)
              .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Home,
              contentDescription = "Default Home Launcher",
              tint = Color.White,
              modifier = Modifier.size(24.dp),
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = "set as default home?",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text = "Make MetroTile your default launcher so pressing the Home button brings you right back to your Windows Phone 8.1 Start Screen.",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(22.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .border(1.5.dp, MaterialTheme.colorScheme.outline)
              .clickable(onClick = onDismiss)
              .testTag("default_launcher_not_now"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "not now",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Box(
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .background(MaterialTheme.colorScheme.primary)
              .clickable(onClick = onSetDefault)
              .testTag("default_launcher_set_default"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "set default",
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
            )
          }
        }
      }
    }
  }
}
