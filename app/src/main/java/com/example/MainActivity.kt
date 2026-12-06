package com.example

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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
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
  val context = LocalContext.current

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
        isDefaultLauncher = uiState.overlay.isDefaultLauncher,
        onSetDarkMode = viewModel::setDarkMode,
        onSetAccentColor = viewModel::setAccentColor,
        onSetTileGapDp = viewModel::setTileGapDp,
        onSetShowSmallLabels = viewModel::setShowSmallLabels,
        onPinLiveTile = viewModel::pinSystemTile,
        onOpenNotificationSettings = viewModel::openNotificationListenerSettings,
        onOpenDefaultLauncherSettings = { launchDefaultLauncherPicker() },
        onResetLayout = viewModel::resetDefaultLayout,
        onClose = viewModel::closeSettings,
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
