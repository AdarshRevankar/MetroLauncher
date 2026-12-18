package adrino.metro.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import adrino.metro.domain.model.ActiveNotificationSummary
import adrino.metro.domain.model.BatteryTelemetry
import adrino.metro.domain.model.ClockSnapshot
import adrino.metro.domain.model.GalleryPreset
import adrino.metro.domain.model.InstalledApp
import adrino.metro.domain.model.MediaPlaybackSummary
import adrino.metro.domain.model.NetworkTelemetry
import adrino.metro.domain.model.PinnedTile
import adrino.metro.domain.model.StorageTelemetry
import adrino.metro.domain.model.TileKind
import adrino.metro.domain.model.TileSize
import adrino.metro.ui.theme.MetroPureWhite

@Composable
fun rememberDrawableImageBitmap(drawable: Drawable?, sizePx: Int = 128): ImageBitmap? {
  return remember(drawable, sizePx) {
    drawable?.let { d ->
      runCatching {
        val w = d.intrinsicWidth.takeIf { it > 0 } ?: sizePx
        val h = d.intrinsicHeight.takeIf { it > 0 } ?: sizePx
        val clampedW = w.coerceIn(48, sizePx)
        val clampedH = h.coerceIn(48, sizePx)
        val bitmap = Bitmap.createBitmap(clampedW, clampedH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        d.setBounds(0, 0, canvas.width, canvas.height)
        d.draw(canvas)
        bitmap.asImageBitmap()
      }.getOrNull()
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MetroTileCard(
  tile: PinnedTile,
  appInfo: InstalledApp?,
  notification: ActiveNotificationSummary?,
  clock: ClockSnapshot,
  battery: BatteryTelemetry,
  network: NetworkTelemetry,
  storage: StorageTelemetry,
  galleryPresets: List<GalleryPreset>,
  currentGalleryIndex: Int,
  pinnedGallerySlideId: String?,
  liveFlipCycle: Int,
  globalAccentColor: Color,
  showSmallLabels: Boolean,
  isTranslucentMode: Boolean,
  isEditMode: Boolean,
  isSelectedInEdit: Boolean,
  onTap: (Rect) -> Unit,
  onLongPress: () -> Unit,
  onCycleSize: () -> Unit,
  onUnpin: () -> Unit,
  onStepGalleryPreview: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val baseColor = tile.accentColorHex?.let { Color(it) } ?: globalAccentColor
  val tileColor = if (isTranslucentMode) baseColor.copy(alpha = 0.62f) else baseColor
  var tileBounds by remember { mutableStateOf(Rect.Zero) }
  val borderModifier = when {
    isSelectedInEdit -> Modifier.border(2.dp, MetroPureWhite)
    isTranslucentMode -> Modifier.border(1.dp, MetroPureWhite.copy(alpha = 0.24f))
    else -> Modifier
  }

  Box(
    modifier = modifier
      .onGloballyPositioned { coords -> tileBounds = coords.boundsInRoot() }
      .metroEditModeWobble(
        isEditMode = isEditMode,
        isSelected = isSelectedInEdit,
        seedOffset = tile.id.toInt(),
      )
      .metroPressTilt(enabled = !isEditMode)
      .then(borderModifier)
      .background(if (tile.tileKind == TileKind.LIVE_GALLERY) baseColor else tileColor)
      .clipToBounds()
      .combinedClickable(
        onClick = { onTap(tileBounds) },
        onLongClick = onLongPress,
      )
      .testTag("metro_tile_${tile.id}"),
  ) {
    when (tile.tileKind) {
      TileKind.LIVE_GALLERY -> LiveGalleryTileContent(
        tile = tile,
        presets = galleryPresets,
        currentIndex = currentGalleryIndex,
        isPinnedSlide = pinnedGallerySlideId != null,
        liveFlipCycle = liveFlipCycle,
        showSmallLabels = showSmallLabels,
        isEditMode = isEditMode,
        onStepPreview = onStepGalleryPreview,
      )
      TileKind.CLOCK_CALENDAR -> ClockCalendarLiveTileContent(
        tile = tile,
        clock = clock,
        liveFlipCycle = liveFlipCycle,
        showSmallLabels = showSmallLabels,
      )
      TileKind.SYSTEM_STATS -> SystemStatsLiveTileContent(
        tile = tile,
        battery = battery,
        network = network,
        storage = storage,
        liveFlipCycle = liveFlipCycle,
        showSmallLabels = showSmallLabels,
      )
      TileKind.LAUNCHER_SETTINGS -> SettingsTileContent(
        tile = tile,
        showSmallLabels = showSmallLabels,
      )
      TileKind.APP -> AppLiveTileContent(
        tile = tile,
        appInfo = appInfo,
        notification = notification,
        liveFlipCycle = liveFlipCycle,
        tileColor = tileColor,
        showSmallLabels = showSmallLabels,
      )
    }

    if (isSelectedInEdit) {
      EditTileOverlayControls(
        tileSize = tile.tileSize,
        onUnpin = onUnpin,
        onCycleSize = onCycleSize,
      )
    }
  }
}

@Composable
private fun LiveGalleryTileContent(
  tile: PinnedTile,
  presets: List<GalleryPreset>,
  currentIndex: Int,
  isPinnedSlide: Boolean,
  liveFlipCycle: Int,
  showSmallLabels: Boolean,
  isEditMode: Boolean,
  onStepPreview: (Int) -> Unit,
) {
  val slide = presets.getOrNull(currentIndex) ?: presets.firstOrNull()
  val showMosaicBack = tile.enableLiveFlip &&
    tile.tileSize != TileSize.SMALL &&
    presets.size >= 4 &&
    !isPinnedSlide &&
    (liveFlipCycle % 4 == 3)

  val infinite = rememberInfiniteTransition(label = "galleryKenBurns")
  val kenBurnsScale by infinite.animateFloat(
    initialValue = 1.0f,
    targetValue = 1.07f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 6500, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "kenBurnsScale",
  )

  MetroLiveFlipContainer(
    showBackFace = showMosaicBack,
    frontFace = {
      Box(modifier = Modifier.fillMaxSize()) {
        if (slide != null) {
          AnimatedContent(
            targetState = slide,
            transitionSpec = {
              if (tile.enableLiveFlip) {
                (slideInVertically(tween(650)) { it / 2 } + fadeIn(tween(650))) togetherWith
                  (slideOutVertically(tween(650)) { -it / 2 } + fadeOut(tween(450)))
              } else {
                fadeIn(tween(150)) togetherWith fadeOut(tween(150))
              }
            },
            label = "galleryLiveSlide",
          ) { preset ->
            GallerySlideImage(
              preset = preset,
              contentDescription = preset.title,
              modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                  if (tile.enableLiveFlip) {
                    scaleX = kenBurnsScale
                    scaleY = kenBurnsScale
                  }
                },
            )
          }
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(
                    Color.Black.copy(alpha = 0.25f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.68f),
                  ),
                )
              )
          )

          if ((tile.tileSize == TileSize.WIDE || tile.tileSize == TileSize.FULL) && !isEditMode && presets.size > 1) {
            // Interactive inline live tile gallery preview controls on Wide/Full tiles with 48dp touch targets
            Row(
              modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .background(Color.Black.copy(alpha = 0.55f))
                .border(1.dp, MetroPureWhite.copy(alpha = 0.3f)),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier
                  .size(48.dp)
                  .clickable { onStepPreview(-1) }
                  .testTag("gallery_tile_prev"),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                  contentDescription = "Previous photo",
                  tint = MetroPureWhite,
                  modifier = Modifier.size(20.dp),
                )
              }
              Text(
                text = "${currentIndex + 1}/${presets.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MetroPureWhite,
                modifier = Modifier.padding(horizontal = 4.dp),
              )
              Box(
                modifier = Modifier
                  .size(48.dp)
                  .clickable { onStepPreview(1) }
                  .testTag("gallery_tile_next"),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                  contentDescription = "Next photo",
                  tint = MetroPureWhite,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }

          if (tile.tileSize != TileSize.SMALL) {
            Column(
              modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                if (isPinnedSlide) {
                  Icon(
                    imageVector = Icons.Filled.PushPin,
                    contentDescription = "Pinned preview",
                    tint = MetroPureWhite,
                    modifier = Modifier
                      .size(13.dp)
                      .padding(end = 3.dp),
                  )
                }
                Text(
                  text = slide.title,
                  style = MaterialTheme.typography.titleMedium,
                  color = MetroPureWhite,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = "${tile.customLabel} • ${slide.location}",
                style = MaterialTheme.typography.labelSmall,
                color = MetroPureWhite.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          } else if (showSmallLabels) {
            TileBottomLabel(label = tile.customLabel)
          }
        } else {
          // Clean WP 8.1 empty state — zero hardcoded dummy images
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(if (tile.tileSize == TileSize.SMALL) 6.dp else 12.dp),
          ) {
            if (tile.tileSize == TileSize.WIDE || tile.tileSize == TileSize.FULL) {
              Row(
                modifier = Modifier.align(Alignment.CenterStart),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.PhotoLibrary,
                  contentDescription = tile.customLabel,
                  tint = MetroPureWhite,
                  modifier = Modifier.size(38.dp),
                )
                Column {
                  Text(
                    text = tile.customLabel.lowercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MetroPureWhite,
                  )
                  Text(
                    text = "Tap to connect your gallery folder or pick photos",
                    style = MaterialTheme.typography.labelSmall,
                    color = MetroPureWhite.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            } else {
              Icon(
                imageVector = Icons.Filled.PhotoLibrary,
                contentDescription = tile.customLabel,
                tint = MetroPureWhite,
                modifier = Modifier
                  .size(if (tile.tileSize == TileSize.SMALL) 24.dp else 32.dp)
                  .align(Alignment.Center),
              )
              if (tile.tileSize != TileSize.SMALL || showSmallLabels) {
                TileBottomLabel(label = tile.customLabel)
              }
            }
          }
        }
      }
    },
    backFace = {
      val mosaicItems = presets.take(4)
      Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
          Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            mosaicItems.getOrNull(0)?.let { p ->
              GallerySlideImage(p, p.title, modifier = Modifier.weight(1f).fillMaxHeight())
            }
            mosaicItems.getOrNull(1)?.let { p ->
              GallerySlideImage(p, p.title, modifier = Modifier.weight(1f).fillMaxHeight())
            }
          }
          Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            mosaicItems.getOrNull(2)?.let { p ->
              GallerySlideImage(p, p.title, modifier = Modifier.weight(1f).fillMaxHeight())
            }
            mosaicItems.getOrNull(3)?.let { p ->
              GallerySlideImage(p, p.title, modifier = Modifier.weight(1f).fillMaxHeight())
            }
          }
        }
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.36f))
            .padding(10.dp),
        ) {
          Text(
            text = "${tile.customLabel} • ${presets.size} photos",
            style = MaterialTheme.typography.titleMedium,
            color = MetroPureWhite,
            modifier = Modifier.align(Alignment.BottomStart),
          )
        }
      }
    },
  )
}

@Composable
private fun ClockCalendarLiveTileContent(
  tile: PinnedTile,
  clock: ClockSnapshot,
  liveFlipCycle: Int,
  showSmallLabels: Boolean,
) {
  val showBack = tile.enableLiveFlip && tile.tileSize != TileSize.SMALL && (liveFlipCycle % 3 == 2)

  MetroLiveFlipContainer(
    showBackFace = showBack,
    frontFace = {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(if (tile.tileSize == TileSize.SMALL) 6.dp else 10.dp),
      ) {
        when (tile.tileSize) {
          TileSize.SMALL -> {
            Column(
              modifier = Modifier.align(Alignment.Center),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = clock.timeFormatted,
                style = MaterialTheme.typography.titleMedium,
                color = MetroPureWhite,
              )
              if (showSmallLabels) {
                Text(
                  text = clock.dayNumber,
                  style = MaterialTheme.typography.labelSmall,
                  color = MetroPureWhite.copy(alpha = 0.85f),
                )
              }
            }
          }
          TileSize.MEDIUM -> {
            Column(modifier = Modifier.align(Alignment.TopStart)) {
              Row(verticalAlignment = Alignment.Bottom) {
                Text(
                  text = clock.timeFormatted,
                  style = MaterialTheme.typography.displayMedium.copy(fontSize = 26.sp),
                  color = MetroPureWhite,
                  maxLines = 1,
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                  text = clock.secondsFormatted,
                  style = MaterialTheme.typography.labelSmall,
                  color = MetroPureWhite.copy(alpha = 0.8f),
                  modifier = Modifier.padding(bottom = 3.dp),
                )
              }
              Text(
                text = clock.amPm,
                style = MaterialTheme.typography.labelSmall,
                color = MetroPureWhite.copy(alpha = 0.85f),
              )
            }
            Text(
              text = "${clock.dayOfWeek.take(3)}, ${clock.monthDay}",
              style = MaterialTheme.typography.labelSmall,
              color = MetroPureWhite,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.align(Alignment.BottomStart),
            )
          }
          TileSize.WIDE, TileSize.FULL -> {
            Row(
              modifier = Modifier.fillMaxSize(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column {
                Row(verticalAlignment = Alignment.Bottom) {
                  Text(
                    text = clock.timeFormatted,
                    style = MaterialTheme.typography.displayLarge.copy(
                      fontSize = if (tile.tileSize == TileSize.FULL) 46.sp else 38.sp,
                    ),
                    color = MetroPureWhite,
                    maxLines = 1,
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "${clock.secondsFormatted} ${clock.amPm}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MetroPureWhite.copy(alpha = 0.85f),
                    modifier = Modifier.padding(bottom = 8.dp),
                  )
                }
                Text(
                  text = "${clock.dayOfWeek} • ${clock.monthDay}, ${clock.year}",
                  style = MaterialTheme.typography.bodyLarge,
                  color = MetroPureWhite.copy(alpha = 0.92f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Icon(
                imageVector = Icons.Filled.Schedule,
                contentDescription = tile.customLabel,
                tint = MetroPureWhite.copy(alpha = 0.35f),
                modifier = Modifier.size(if (tile.tileSize == TileSize.FULL) 56.dp else 44.dp),
              )
            }
          }
        }
      }
    },
    backFace = {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.14f))
          .padding(10.dp),
      ) {
        Column(modifier = Modifier.align(Alignment.TopStart)) {
          Text(
            text = clock.dayNumber,
            style = MaterialTheme.typography.displayLarge,
            color = MetroPureWhite,
          )
          Text(
            text = clock.dayOfWeek.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MetroPureWhite.copy(alpha = 0.9f),
          )
        }
        Text(
          text = "${clock.monthDay} ${clock.year}",
          style = MaterialTheme.typography.bodyMedium,
          color = MetroPureWhite,
          modifier = Modifier.align(Alignment.BottomStart),
        )
      }
    },
  )
}

@Composable
private fun SystemStatsLiveTileContent(
  tile: PinnedTile,
  battery: BatteryTelemetry,
  network: NetworkTelemetry,
  storage: StorageTelemetry,
  liveFlipCycle: Int,
  showSmallLabels: Boolean,
) {
  val showBack = tile.enableLiveFlip && tile.tileSize != TileSize.SMALL && (liveFlipCycle % 2 == 1)

  MetroLiveFlipContainer(
    showBackFace = showBack,
    frontFace = {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(if (tile.tileSize == TileSize.SMALL) 6.dp else 10.dp),
      ) {
        if (tile.tileSize == TileSize.SMALL) {
          Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = if (battery.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
              contentDescription = tile.customLabel,
              tint = MetroPureWhite,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = "${battery.levelPercent}%",
              style = MaterialTheme.typography.labelMedium,
              color = MetroPureWhite,
            )
          }
          if (showSmallLabels) TileBottomLabel(tile.customLabel)
        } else {
          Row(
            modifier = Modifier.align(Alignment.TopStart),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = if (battery.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
              contentDescription = "Battery",
              tint = MetroPureWhite,
              modifier = Modifier.size(if (tile.tileSize == TileSize.MEDIUM) 22.dp else 28.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "${battery.levelPercent}%",
              style = if (tile.tileSize == TileSize.MEDIUM) {
                MaterialTheme.typography.headlineMedium
              } else {
                MaterialTheme.typography.headlineLarge
              },
              color = MetroPureWhite,
              maxLines = 1,
            )
          }
          Column(modifier = Modifier.align(Alignment.BottomStart)) {
            Text(
              text = if (battery.isCharging) "Charging • ${network.transportLabel}" else "${network.transportLabel} • ${network.detailLabel}",
              style = MaterialTheme.typography.bodyMedium,
              color = MetroPureWhite.copy(alpha = 0.92f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = tile.customLabel,
              style = MaterialTheme.typography.labelSmall,
              color = MetroPureWhite.copy(alpha = 0.8f),
            )
          }
        }
      }
    },
    backFace = {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.14f))
          .padding(10.dp),
      ) {
        Row(
          modifier = Modifier.align(Alignment.TopStart),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Filled.Storage,
            contentDescription = "Storage",
            tint = MetroPureWhite,
            modifier = Modifier.size(24.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = String.format("%.1f GB free", storage.freeGb),
            style = MaterialTheme.typography.titleLarge,
            color = MetroPureWhite,
          )
        }
        Row(
          modifier = Modifier.align(Alignment.BottomStart),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = if (network.isConnected) Icons.Filled.Wifi else Icons.Filled.WifiOff,
            contentDescription = network.transportLabel,
            tint = MetroPureWhite,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "${storage.usedPercent}% used • ${network.transportLabel}",
            style = MaterialTheme.typography.bodyMedium,
            color = MetroPureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    },
  )
}

@Composable
private fun SettingsTileContent(
  tile: PinnedTile,
  showSmallLabels: Boolean,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(if (tile.tileSize == TileSize.SMALL) 6.dp else 10.dp),
  ) {
    Icon(
      imageVector = Icons.Filled.Settings,
      contentDescription = tile.customLabel,
      tint = MetroPureWhite,
      modifier = Modifier
        .size(if (tile.tileSize == TileSize.SMALL) 32.dp else 44.dp)
        .align(Alignment.Center),
    )
    if (tile.tileSize != TileSize.SMALL || showSmallLabels) {
      TileBottomLabel(label = tile.customLabel)
    }
  }
}

@Composable
private fun AppLiveTileContent(
  tile: PinnedTile,
  appInfo: InstalledApp?,
  notification: ActiveNotificationSummary?,
  liveFlipCycle: Int,
  tileColor: Color,
  showSmallLabels: Boolean,
) {
  val media = notification?.mediaPlayback
  if (media != null) {
    MediaAlbumArtTileContent(
      tile = tile,
      media = media,
      liveFlipCycle = liveFlipCycle,
      tileColor = tileColor,
    )
    return
  }

  val iconBitmap = rememberDrawableImageBitmap(appInfo?.icon, sizePx = 128)
  val hasNotifSnippet = notification != null &&
    (notification.latestTitle.isNotBlank() || notification.latestText.isNotBlank())
  val showNotifBackFace = tile.enableLiveFlip &&
    tile.tileSize != TileSize.SMALL &&
    hasNotifSnippet &&
    (liveFlipCycle % 2 == 1)

  val monoFilter = remember {
    val matrix = ColorMatrix().apply {
      setToSaturation(0f)
    }
    ColorFilter.colorMatrix(matrix)
  }

  MetroLiveFlipContainer(
    showBackFace = showNotifBackFace,
    frontFace = {
      Box(
        modifier = Modifier.fillMaxSize(),
      ) {
        val iconSize = when (tile.tileSize) {
          TileSize.SMALL -> 28.dp
          TileSize.MEDIUM -> 42.dp
          TileSize.WIDE -> 52.dp
          TileSize.FULL -> 60.dp
        }
        if (iconBitmap != null) {
          Image(
            bitmap = iconBitmap,
            contentDescription = tile.customLabel,
            colorFilter = if (tile.useMonochromeIcon) monoFilter else null,
            modifier = Modifier
              .size(iconSize)
              .align(Alignment.Center),
          )
        } else {
          Icon(
            imageVector = Icons.Filled.Apps,
            contentDescription = tile.customLabel,
            tint = MetroPureWhite,
            modifier = Modifier
              .size(iconSize * 0.75f)
              .align(Alignment.Center),
          )
        }

        if (notification != null && notification.count > 0) {
          Text(
            text = notification.count.toString(),
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              fontSize = if (tile.tileSize == TileSize.SMALL) 13.sp else 17.sp,
            ),
            color = MetroPureWhite,
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(horizontal = 8.dp, vertical = 6.dp),
          )
        }

        if (tile.tileSize != TileSize.SMALL || showSmallLabels) {
          TileBottomLabel(
            label = tile.customLabel,
            modifier = Modifier
              .align(Alignment.BottomStart)
              .padding(end = if (notification != null && notification.count > 0) 28.dp else 0.dp),
          )
        }
      }
    },
    backFace = {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.16f))
          .padding(10.dp),
      ) {
        Column(modifier = Modifier.align(Alignment.TopStart)) {
          Text(
            text = notification?.latestTitle?.ifBlank { tile.customLabel } ?: tile.customLabel,
            style = MaterialTheme.typography.titleMedium,
            color = MetroPureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = notification?.latestText.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = MetroPureWhite.copy(alpha = 0.9f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )
        }
        TileBottomLabel(
          label = "${notification?.count ?: 0} active",
          modifier = Modifier.align(Alignment.BottomStart),
        )
      }
    },
  )
}

@Composable
private fun MediaAlbumArtTileContent(
  tile: PinnedTile,
  media: MediaPlaybackSummary,
  liveFlipCycle: Int,
  tileColor: Color,
) {
  val artBitmap = remember(media.albumArt) { media.albumArt?.asImageBitmap() }
  val showBack = tile.enableLiveFlip &&
    tile.tileSize != TileSize.SMALL &&
    (liveFlipCycle % 2 == 1)

  MetroLiveFlipContainer(
    showBackFace = showBack,
    frontFace = {
      Box(modifier = Modifier.fillMaxSize()) {
        if (artBitmap != null) {
          AnimatedContent(
            targetState = artBitmap,
            transitionSpec = { fadeIn(tween(450)) togetherWith fadeOut(tween(450)) },
            label = "albumArtCrossfade",
          ) { bmp ->
            Image(
              bitmap = bmp,
              contentDescription = "${media.trackTitle} album cover",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          }
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(
                    Color.Black.copy(alpha = 0.18f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.78f),
                  )
                )
              )
          )
        } else {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(tileColor),
          ) {
            Icon(
              imageVector = Icons.Filled.MusicNote,
              contentDescription = media.trackTitle,
              tint = MetroPureWhite.copy(alpha = 0.35f),
              modifier = Modifier
                .size(if (tile.tileSize == TileSize.SMALL) 32.dp else 56.dp)
                .align(Alignment.Center),
            )
          }
        }

        // Play / Equalizer indicator in top-right corner
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(6.dp)
            .background(Color.Black.copy(alpha = 0.6f))
            .padding(horizontal = 5.dp, vertical = 3.dp),
        ) {
          Icon(
            imageVector = if (media.isPlaying) Icons.Filled.GraphicEq else Icons.Filled.Pause,
            contentDescription = if (media.isPlaying) "Playing" else "Paused",
            tint = MetroPureWhite,
            modifier = Modifier.size(14.dp),
          )
        }

        if (tile.tileSize != TileSize.SMALL) {
          Column(
            modifier = Modifier
              .align(Alignment.BottomStart)
              .padding(10.dp),
          ) {
            Text(
              text = media.trackTitle,
              style = MaterialTheme.typography.titleMedium,
              color = MetroPureWhite,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (media.artist.isNotBlank()) {
              Text(
                text = media.artist,
                style = MaterialTheme.typography.labelSmall,
                color = MetroPureWhite.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    },
    backFace = {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(tileColor),
      ) {
        if (artBitmap != null) {
          Image(
            bitmap = artBitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .fillMaxSize()
              .graphicsLayer { alpha = 0.25f },
          )
        }
        Column(
          modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .padding(10.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = if (media.isPlaying) "NOW PLAYING" else "PAUSED",
            style = MaterialTheme.typography.labelSmall,
            color = MetroPureWhite.copy(alpha = 0.85f),
          )
          Column {
            Text(
              text = media.trackTitle,
              style = MaterialTheme.typography.titleLarge,
              color = MetroPureWhite,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            if (media.artist.isNotBlank()) {
              Text(
                text = media.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MetroPureWhite.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Text(
            text = if (media.albumTitle.isNotBlank()) "${tile.customLabel} • ${media.albumTitle}" else tile.customLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MetroPureWhite.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    },
  )
}

@Composable
private fun TileBottomLabel(
  label: String,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 8.dp, vertical = 6.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MetroPureWhite,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.align(Alignment.BottomStart),
    )
  }
}

@Composable
private fun EditTileOverlayControls(
  tileSize: TileSize,
  onUnpin: () -> Unit,
  onCycleSize: () -> Unit,
) {
  Box(modifier = Modifier.fillMaxSize()) {
    // Top-right: Quick Unpin
    Box(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .size(32.dp)
        .background(Color.Black.copy(alpha = 0.82f))
        .border(1.dp, MetroPureWhite)
        .clickable(onClick = onUnpin)
        .testTag("tile_unpin_button"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Filled.Close,
        contentDescription = "Unpin tile",
        tint = MetroPureWhite,
        modifier = Modifier.size(16.dp),
      )
    }

    // Bottom-right on Medium/Wide: Quick Cycle Size badge (full size picker + move controls sit in the bottom Edit Bar)
    if (tileSize != TileSize.SMALL) {
      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .size(32.dp)
          .background(Color.Black.copy(alpha = 0.82f))
          .border(1.dp, MetroPureWhite)
          .clickable(onClick = onCycleSize)
          .testTag("tile_resize_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.OpenInFull,
          contentDescription = "Cycle tile size (${tileSize.label})",
          tint = MetroPureWhite,
          modifier = Modifier.size(15.dp),
        )
      }
    }
  }
}
