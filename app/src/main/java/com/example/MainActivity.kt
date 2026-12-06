package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.LauncherUiState
import com.example.ui.LauncherViewModel
import com.example.ui.screens.AllAppsScreen
import com.example.ui.screens.GalleryViewerScreen
import com.example.ui.screens.MetroSettingsScreen
import com.example.ui.screens.StartScreen
import com.example.ui.screens.TileInspectorScreen
import com.example.ui.theme.MetroLauncherTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: LauncherViewModel = viewModel()
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()

      val isDark = uiState.themePreferences.isDarkMode
      LaunchedEffect(isDark) {
        val barStyle = if (isDark) {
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
        darkTheme = uiState.themePreferences.isDarkMode,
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

@Composable
private fun MetroLauncherRoot(
  uiState: LauncherUiState,
  viewModel: LauncherViewModel,
) {
  val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
  val coroutineScope = rememberCoroutineScope()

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
      .background(MaterialTheme.colorScheme.background),
  ) {
    HorizontalPager(
      state = pagerState,
      userScrollEnabled = uiState.overlay.selectedEditTileId == null &&
        uiState.overlay.inspectingTileId == null &&
        !uiState.overlay.isGalleryViewerOpen &&
        !uiState.overlay.isSettingsOpen,
      modifier = Modifier.fillMaxSize(),
    ) { page ->
      when (page) {
        0 -> StartScreen(
          uiState = uiState,
          onTileTap = viewModel::onTileTapped,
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
          onSearchQueryChange = viewModel::updateSearchQuery,
          onShowJumpGrid = viewModel::showJumpGrid,
          onHideJumpGrid = viewModel::hideJumpGrid,
          onLaunchApp = viewModel::launchApp,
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

    // Tile Customization Inspector Overlay
    val inspectingTile = uiState.pinnedTiles.find { it.id == uiState.overlay.inspectingTileId }
    AnimatedVisibility(
      visible = inspectingTile != null,
      enter = slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(220)),
      exit = slideOutHorizontally(tween(220)) { it / 3 } + fadeOut(tween(180)),
    ) {
      if (inspectingTile != null) {
        TileInspectorScreen(
          tile = inspectingTile,
          globalAccentColor = Color(uiState.themePreferences.accentColorHex),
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

    // Full-Screen Scenic Gallery Viewer Overlay
    AnimatedVisibility(
      visible = uiState.overlay.isGalleryViewerOpen,
      enter = fadeIn(tween(240)),
      exit = fadeOut(tween(200)),
    ) {
      GalleryViewerScreen(
        presets = uiState.galleryPresets,
        initialIndex = uiState.overlay.selectedGalleryIndex,
        onClose = viewModel::closeGalleryViewer,
      )
    }

    // Metro Theme & Launcher Settings Overlay
    AnimatedVisibility(
      visible = uiState.overlay.isSettingsOpen,
      enter = slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(220)),
      exit = slideOutHorizontally(tween(220)) { it / 3 } + fadeOut(tween(180)),
    ) {
      MetroSettingsScreen(
        preferences = uiState.themePreferences,
        isNotificationAccessEnabled = uiState.overlay.isNotificationAccessEnabled,
        onSetDarkMode = viewModel::setDarkMode,
        onSetAccentColor = viewModel::setAccentColor,
        onSetTileGapDp = viewModel::setTileGapDp,
        onSetShowSmallLabels = viewModel::setShowSmallLabels,
        onPinLiveTile = viewModel::pinSystemTile,
        onOpenNotificationSettings = viewModel::openNotificationListenerSettings,
        onOpenDefaultLauncherSettings = viewModel::openDefaultLauncherSettings,
        onResetLayout = viewModel::resetDefaultLayout,
        onClose = viewModel::closeSettings,
      )
    }
  }
}
