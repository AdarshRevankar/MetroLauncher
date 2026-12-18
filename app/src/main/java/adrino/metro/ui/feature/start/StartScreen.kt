package adrino.metro.ui.feature.start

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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import adrino.metro.R
import adrino.metro.domain.layout.MetroGridLayoutEngine
import adrino.metro.domain.model.MetroThemeMode
import adrino.metro.domain.model.PinnedTile
import adrino.metro.domain.model.TileSize
import adrino.metro.ui.components.MetroTileCard
import adrino.metro.ui.state.LauncherUiState

@Composable
fun StartScreen(
  uiState: LauncherUiState,
  onTileTap: (PinnedTile, Rect) -> Unit,
  onTileLongPress: (Long) -> Unit,
  onCycleTileSize: (PinnedTile) -> Unit,
  onSetTileSize: (Long, TileSize) -> Unit,
  onCompactGrid: () -> Unit,
  onUnpinTile: (Long) -> Unit,
  onInspectTile: (Long) -> Unit,
  onMoveTileEarlier: (Long) -> Unit,
  onMoveTileLater: (Long) -> Unit,
  onStepGalleryPreview: (Int) -> Unit,
  onToggleAlbumArtBackdrop: (String) -> Unit,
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
  val hasBackdrop = uiState.themePreferences.themeMode == MetroThemeMode.TRANSLUCENT ||
    uiState.activeAlbumArtBitmap != null

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(if (hasBackdrop) androidx.compose.ui.graphics.Color.Transparent else MaterialTheme.colorScheme.background),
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
        .padding(horizontal = 14.dp),
    ) {
      // Generous Windows Phone 8.1 top breathing space below status bar
      Spacer(modifier = Modifier.height(34.dp))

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

                val reflowSpec = spring<Dp>(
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
                  isTranslucentMode = hasBackdrop,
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

    AnimatedVisibility(
      visible = selectedEditTile != null,
      enter = slideInVertically(tween(220)) { it } + fadeIn(tween(200)),
      exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(160)),
      modifier = Modifier.align(Alignment.BottomCenter),
    ) {
      if (selectedEditTile != null) {
        val selectedPkg = selectedEditTile.packageName
        val hasArt = selectedPkg != null &&
          uiState.notificationsByPackage[selectedPkg]?.mediaPlayback?.albumArt != null
        val isPinnedBackdrop = selectedPkg != null &&
          uiState.themePreferences.useAlbumArtAsBackdrop &&
          uiState.themePreferences.pinnedAlbumArtPackage == selectedPkg
        TileEditControlBar(
          tile = selectedEditTile,
          hasLiveAlbumArt = hasArt,
          isAlbumArtPinned = isPinnedBackdrop,
          onToggleAlbumArtBackdrop = {
            if (selectedPkg != null) onToggleAlbumArtBackdrop(selectedPkg)
          },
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
