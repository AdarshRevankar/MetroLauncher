package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MetroGridLayoutEngine
import com.example.data.local.PinnedTileEntity
import com.example.model.MetroThemeMode
import com.example.ui.LauncherUiState
import com.example.ui.components.MetroTileCard

@Composable
fun StartScreen(
  uiState: LauncherUiState,
  onTileTap: (PinnedTileEntity, Rect) -> Unit,
  onTileLongPress: (Long) -> Unit,
  onCycleTileSize: (PinnedTileEntity) -> Unit,
  onUnpinTile: (Long) -> Unit,
  onInspectTile: (Long) -> Unit,
  onMoveTileEarlier: (Long) -> Unit,
  onMoveTileLater: (Long) -> Unit,
  onExitEditMode: () -> Unit,
  onOpenAllApps: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isEditMode = uiState.overlay.selectedEditTileId != null
  val gap = uiState.themePreferences.tileGapDp.dp
  val scrollState = rememberScrollState()
  val bgInteraction = remember { MutableInteractionSource() }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .clickable(
        interactionSource = bgInteraction,
        indication = null,
        enabled = isEditMode,
        onClick = onExitEditMode,
      )
      .verticalScroll(scrollState)
      .padding(horizontal = 16.dp),
  ) {
    Spacer(modifier = Modifier.height(10.dp))

    // Edit mode header banner or subtle Metro status strip
    if (isEditMode) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "edit start tiles",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Row(
          modifier = Modifier
            .border(1.5.dp, MaterialTheme.colorScheme.onBackground)
            .clickable(onClick = onExitEditMode)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("done_edit_button"),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = stringResource(R.string.done),
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.done),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
      }
    }

    // 4-Column Windows Phone 8.1 Metro Grid
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 560.dp)
        .align(Alignment.CenterHorizontally),
    ) {
      val totalWidth = maxWidth
      val colCount = MetroGridLayoutEngine.COLUMNS
      val unitSize = (totalWidth - gap * (colCount - 1)) / colCount
      val totalRows = uiState.gridLayout.totalRows
      val totalHeight = if (totalRows > 0) {
        unitSize * totalRows + gap * (totalRows - 1)
      } else {
        160.dp
      }

      if (uiState.gridLayout.placedTiles.isEmpty() && !uiState.isLoading) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline)
            .clickable(onClick = onOpenAllApps)
            .padding(20.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "No tiles pinned yet. Swipe left or tap 'all apps' to pin apps to Start.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(totalHeight),
        ) {
          uiState.gridLayout.placedTiles.forEach { placed ->
            val tile = placed.tile
            val w = unitSize * tile.tileSize.cols + gap * (tile.tileSize.cols - 1)
            val h = unitSize * tile.tileSize.rows + gap * (tile.tileSize.rows - 1)
            val x = (unitSize + gap) * placed.col
            val y = (unitSize + gap) * placed.row

            val appInfo = tile.packageName?.let { uiState.appsByPackage[it] }
            val notif = tile.packageName?.let { uiState.notificationsByPackage[it] }

            MetroTileCard(
              tile = tile,
              appInfo = appInfo,
              notification = notif,
              clock = uiState.clock,
              battery = uiState.battery,
              network = uiState.network,
              storage = uiState.storage,
              galleryPresets = uiState.galleryPresets,
              currentGalleryIndex = uiState.currentGalleryIndex,
              liveFlipCycle = uiState.liveFlipCycle,
              globalAccentColor = MaterialTheme.colorScheme.primary,
              showSmallLabels = uiState.themePreferences.showSmallTileLabels,
              isTranslucentMode = uiState.themePreferences.themeMode == MetroThemeMode.TRANSLUCENT,
              isEditMode = isEditMode,
              isSelectedInEdit = uiState.overlay.selectedEditTileId == tile.id,
              onTap = { bounds -> onTileTap(tile, bounds) },
              onLongPress = { onTileLongPress(tile.id) },
              onCycleSize = { onCycleTileSize(tile) },
              onUnpin = { onUnpinTile(tile.id) },
              onInspect = { onInspectTile(tile.id) },
              onMoveEarlier = { onMoveTileEarlier(tile.id) },
              onMoveLater = { onMoveTileLater(tile.id) },
              modifier = Modifier
                .offset(x = x, y = y)
                .size(width = w, height = h),
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(22.dp))

    // Classic WP 8.1 Start Screen Footer: Theme button (left) + All Apps Arrow Circle (right)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 560.dp)
        .align(Alignment.CenterHorizontally)
        .navigationBarsPadding()
        .padding(bottom = 24.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier
          .clickable(onClick = onOpenSettings)
          .padding(vertical = 8.dp, horizontal = 4.dp)
          .testTag("start_theme_settings_button"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.Palette,
          contentDescription = stringResource(R.string.settings_title),
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "theme & tiles",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      Row(
        modifier = Modifier
          .clickable(onClick = onOpenAllApps)
          .padding(vertical = 4.dp)
          .testTag("start_all_apps_button"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.all_apps_button),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .border(2.dp, MaterialTheme.colorScheme.onBackground, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = stringResource(R.string.all_apps_button),
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }
  }
}
