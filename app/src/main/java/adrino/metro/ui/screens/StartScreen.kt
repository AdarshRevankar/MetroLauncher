package adrino.metro.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import adrino.metro.R
import adrino.metro.data.local.MetroGridLayoutEngine
import adrino.metro.data.local.PinnedTileEntity
import adrino.metro.model.MetroThemeMode
import adrino.metro.model.TileSize
import adrino.metro.ui.LauncherUiState
import adrino.metro.ui.components.MetroTileCard
import adrino.metro.ui.theme.MetroPureWhite

@Composable
fun StartScreen(
  uiState: LauncherUiState,
  onTileTap: (PinnedTileEntity, Rect) -> Unit,
  onTileLongPress: (Long) -> Unit,
  onCycleTileSize: (PinnedTileEntity) -> Unit,
  onSetTileSize: (Long, TileSize) -> Unit,
  onCompactGrid: () -> Unit,
  onUnpinTile: (Long) -> Unit,
  onInspectTile: (Long) -> Unit,
  onMoveTileEarlier: (Long) -> Unit,
  onMoveTileLater: (Long) -> Unit,
  onStepGalleryPreview: (Int) -> Unit,
  onExitEditMode: () -> Unit,
  onOpenAllApps: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val selectedEditTile = uiState.pinnedTiles.find { it.id == uiState.overlay.selectedEditTileId }
  val isEditMode = selectedEditTile != null
  val gap = uiState.themePreferences.tileGapDp.dp
  val scrollState = rememberScrollState()
  val bgInteraction = remember { MutableInteractionSource() }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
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

      // Edit mode header banner with Pack Gaps + Done
      if (isEditMode) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "edit tiles",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier
                .height(48.dp)
                .border(1.5.dp, MaterialTheme.colorScheme.outline)
                .clickable(onClick = onCompactGrid)
                .padding(horizontal = 12.dp)
                .testTag("compact_grid_button"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.AutoAwesomeMosaic,
                contentDescription = "Pack grid gaps",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "pack gaps",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
            }
            Row(
              modifier = Modifier
                .height(48.dp)
                .border(1.5.dp, MaterialTheme.colorScheme.onBackground)
                .clickable(onClick = onExitEditMode)
                .padding(horizontal = 14.dp)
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
        val targetGridHeight = if (totalRows > 0) {
          unitSize * totalRows + gap * (totalRows - 1)
        } else {
          160.dp
        }
        val animatedGridHeight by animateDpAsState(
          targetValue = targetGridHeight,
          animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
          label = "gridTotalHeight",
        )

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
              .height(animatedGridHeight),
          ) {
            uiState.gridLayout.placedTiles.forEach { placed ->
              val tile = placed.tile
              key(tile.id) {
                val targetW = unitSize * tile.tileSize.cols + gap * (tile.tileSize.cols - 1)
                val targetH = unitSize * tile.tileSize.rows + gap * (tile.tileSize.rows - 1)
                val targetX = (unitSize + gap) * placed.col
                val targetY = (unitSize + gap) * placed.row

                val reflowSpec = spring<androidx.compose.ui.unit.Dp>(
                  dampingRatio = 0.82f,
                  stiffness = Spring.StiffnessMediumLow,
                )
                val animX by animateDpAsState(targetX, reflowSpec, label = "tileX")
                val animY by animateDpAsState(targetY, reflowSpec, label = "tileY")
                val animW by animateDpAsState(targetW, reflowSpec, label = "tileW")
                val animH by animateDpAsState(targetH, reflowSpec, label = "tileH")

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
                  pinnedGallerySlideId = uiState.themePreferences.pinnedGallerySlideId,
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
                  onStepGalleryPreview = onStepGalleryPreview,
                  modifier = Modifier
                    .offset(x = animX, y = animY)
                    .size(width = animW, height = animH),
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(if (isEditMode) 156.dp else 22.dp))

      // Classic WP 8.1 Start Screen Footer: Theme button (left) + All Apps Arrow Circle (right)
      if (!isEditMode) {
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

    // Floating Metro Tile Edit Action Bar for effortless Small/Medium/Wide resizing and reordering
    AnimatedVisibility(
      visible = selectedEditTile != null,
      enter = slideInVertically(tween(220)) { it } + fadeIn(tween(200)),
      exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(160)),
      modifier = Modifier.align(Alignment.BottomCenter),
    ) {
      if (selectedEditTile != null) {
        TileEditControlBar(
          tile = selectedEditTile,
          onSelectSize = { size -> onSetTileSize(selectedEditTile.id, size) },
          onMoveEarlier = { onMoveTileEarlier(selectedEditTile.id) },
          onMoveLater = { onMoveTileLater(selectedEditTile.id) },
          onCustomize = { onInspectTile(selectedEditTile.id) },
          onUnpin = { onUnpinTile(selectedEditTile.id) },
        )
      }
    }
  }
}

@Composable
private fun TileEditControlBar(
  tile: PinnedTileEntity,
  onSelectSize: (TileSize) -> Unit,
  onMoveEarlier: () -> Unit,
  onMoveLater: () -> Unit,
  onCustomize: () -> Unit,
  onUnpin: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(Color(0xF0111318))
      .border(1.dp, MaterialTheme.colorScheme.primary)
      .navigationBarsPadding()
      .padding(horizontal = 16.dp, vertical = 12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = tile.customLabel.lowercase(),
        style = MaterialTheme.typography.titleMedium,
        color = MetroPureWhite,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
          modifier = Modifier
            .size(48.dp)
            .border(1.dp, MetroPureWhite.copy(alpha = 0.4f))
            .clickable(onClick = onMoveEarlier)
            .testTag("edit_bar_move_earlier"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Move tile earlier",
            tint = MetroPureWhite,
            modifier = Modifier.size(18.dp),
          )
        }
        Box(
          modifier = Modifier
            .size(48.dp)
            .border(1.dp, MetroPureWhite.copy(alpha = 0.4f))
            .clickable(onClick = onMoveLater)
            .testTag("edit_bar_move_later"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = "Move tile later",
            tint = MetroPureWhite,
            modifier = Modifier.size(18.dp),
          )
        }
        Box(
          modifier = Modifier
            .size(48.dp)
            .border(1.dp, MetroPureWhite.copy(alpha = 0.4f))
            .clickable(onClick = onCustomize)
            .testTag("edit_bar_customize"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Edit,
            contentDescription = "Customize tile",
            tint = MetroPureWhite,
            modifier = Modifier.size(18.dp),
          )
        }
        Box(
          modifier = Modifier
            .size(48.dp)
            .background(Color(0xFFA20025))
            .clickable(onClick = onUnpin)
            .testTag("edit_bar_unpin"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Unpin tile",
            tint = MetroPureWhite,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Direct 1x1 / 2x2 / 4x2 size selector
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      TileSize.entries.forEach { size ->
        val active = tile.tileSize == size
        Box(
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .background(if (active) MaterialTheme.colorScheme.primary else Color(0xFF1D212B))
            .border(
              width = if (active) 2.dp else 1.dp,
              color = if (active) MetroPureWhite else MetroPureWhite.copy(alpha = 0.25f),
            )
            .clickable { onSelectSize(size) }
            .testTag("edit_bar_size_${size.name.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "${size.label.lowercase()} ${size.cols}x${size.rows}",
            style = MaterialTheme.typography.labelMedium,
            color = MetroPureWhite,
          )
        }
      }
    }
  }
}
