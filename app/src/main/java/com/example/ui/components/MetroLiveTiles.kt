package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PhotoLibrary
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PinnedTileEntity
import com.example.model.ActiveNotificationSummary
import com.example.model.BatteryTelemetry
import com.example.model.ClockSnapshot
import com.example.model.GalleryPreset
import com.example.model.InstalledApp
import com.example.model.NetworkTelemetry
import com.example.model.StorageTelemetry
import com.example.model.TileKind
import com.example.model.TileSize
import com.example.ui.theme.MetroPureWhite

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
  tile: PinnedTileEntity,
  appInfo: InstalledApp?,
  notification: ActiveNotificationSummary?,
  clock: ClockSnapshot,
  battery: BatteryTelemetry,
  network: NetworkTelemetry,
  storage: StorageTelemetry,
  galleryPresets: List<GalleryPreset>,
  currentGalleryIndex: Int,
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
  onInspect: () -> Unit,
  onMoveEarlier: () -> Unit,
  onMoveLater: () -> Unit,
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
        showSmallLabels = showSmallLabels,
      )
      TileKind.CLOCK_CALENDAR -> ClockCalendarLiveTileContent(
        tile = tile,
        clock = clock,
        liveFlipCycle = liveFlipCycle,
        tileColor = tileColor,
        showSmallLabels = showSmallLabels,
      )
      TileKind.SYSTEM_STATS -> SystemStatsLiveTileContent(
        tile = tile,
        battery = battery,
        network = network,
        storage = storage,
        liveFlipCycle = liveFlipCycle,
        tileColor = tileColor,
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
        onUnpin = onUnpin,
        onCycleSize = onCycleSize,
        onInspect = onInspect,
        onMoveEarlier = onMoveEarlier,
        onMoveLater = onMoveLater,
        tileSize = tile.tileSize,
      )
    }
  }
}

@Composable
private fun LiveGalleryTileContent(
  tile: PinnedTileEntity,
  presets: List<GalleryPreset>,
  currentIndex: Int,
  showSmallLabels: Boolean,
) {
  val slide = presets.getOrNull(currentIndex) ?: presets.firstOrNull()
  Box(modifier = Modifier.fillMaxSize()) {
    if (slide != null) {
      AnimatedContent(
        targetState = slide,
        transitionSpec = {
          if (tile.enableLiveFlip) {
            (slideInVertically(tween(700)) { it / 2 } + fadeIn(tween(700))) togetherWith
              (slideOutVertically(tween(700)) { -it / 2 } + fadeOut(tween(500)))
          } else {
            fadeIn(tween(150)) togetherWith fadeOut(tween(150))
          }
        },
        label = "galleryLiveSlide",
      ) { preset ->
        Image(
          painter = painterResource(id = preset.drawableRes),
          contentDescription = preset.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)),
            )
          )
      )
      if (tile.tileSize != TileSize.SMALL) {
        Column(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(10.dp),
        ) {
          Text(
            text = slide.title,
            style = MaterialTheme.typography.titleMedium,
            color = MetroPureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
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
      Icon(
        imageVector = Icons.Filled.PhotoLibrary,
        contentDescription = tile.customLabel,
        tint = MetroPureWhite,
        modifier = Modifier
          .size(36.dp)
          .align(Alignment.Center),
      )
      TileBottomLabel(label = tile.customLabel)
    }
  }
}

@Composable
private fun ClockCalendarLiveTileContent(
  tile: PinnedTileEntity,
  clock: ClockSnapshot,
  liveFlipCycle: Int,
  tileColor: Color,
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
                  style = MaterialTheme.typography.displayMedium.copy(fontSize = 34.sp),
                  color = MetroPureWhite,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = clock.secondsFormatted,
                  style = MaterialTheme.typography.labelMedium,
                  color = MetroPureWhite.copy(alpha = 0.8f),
                  modifier = Modifier.padding(bottom = 6.dp),
                )
              }
              Text(
                text = clock.amPm,
                style = MaterialTheme.typography.labelMedium,
                color = MetroPureWhite.copy(alpha = 0.85f),
              )
            }
            Text(
              text = "${clock.dayOfWeek}, ${clock.monthDay}",
              style = MaterialTheme.typography.bodyMedium,
              color = MetroPureWhite,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.align(Alignment.BottomStart),
            )
          }
          TileSize.WIDE -> {
            Row(
              modifier = Modifier.fillMaxSize(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column {
                Row(verticalAlignment = Alignment.Bottom) {
                  Text(
                    text = clock.timeFormatted,
                    style = MaterialTheme.typography.displayLarge,
                    color = MetroPureWhite,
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
                )
              }
              Icon(
                imageVector = Icons.Filled.Schedule,
                contentDescription = tile.customLabel,
                tint = MetroPureWhite.copy(alpha = 0.35f),
                modifier = Modifier.size(56.dp),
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
  tile: PinnedTileEntity,
  battery: BatteryTelemetry,
  network: NetworkTelemetry,
  storage: StorageTelemetry,
  liveFlipCycle: Int,
  tileColor: Color,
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
              modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "${battery.levelPercent}%",
              style = MaterialTheme.typography.headlineLarge,
              color = MetroPureWhite,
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
  tile: PinnedTileEntity,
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
  tile: PinnedTileEntity,
  appInfo: InstalledApp?,
  notification: ActiveNotificationSummary?,
  liveFlipCycle: Int,
  tileColor: Color,
  showSmallLabels: Boolean,
) {
  val iconBitmap = rememberDrawableImageBitmap(appInfo?.icon, sizePx = 128)
  val hasNotifSnippet = notification != null &&
    (notification.latestTitle.isNotBlank() || notification.latestText.isNotBlank())
  val showNotifBackFace = tile.enableLiveFlip &&
    tile.tileSize != TileSize.SMALL &&
    hasNotifSnippet &&
    (liveFlipCycle % 2 == 1)

  val monoFilter = remember {
    // High-contrast monochrome white silhouette feel while preserving crisp alpha transparency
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
          TileSize.SMALL -> 36.dp
          TileSize.MEDIUM -> 52.dp
          TileSize.WIDE -> 60.dp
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
  onInspect: () -> Unit,
  onMoveEarlier: () -> Unit,
  onMoveLater: () -> Unit,
) {
  Box(modifier = Modifier.fillMaxSize()) {
    // Top-right: Unpin
    Box(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .size(34.dp)
        .background(Color.Black.copy(alpha = 0.78f))
        .border(1.dp, MetroPureWhite)
        .clickable(onClick = onUnpin)
        .testTag("tile_unpin_button"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Filled.Close,
        contentDescription = "Unpin tile",
        tint = MetroPureWhite,
        modifier = Modifier.size(18.dp),
      )
    }

    // Top-left: Customize Inspector
    Box(
      modifier = Modifier
        .align(Alignment.TopStart)
        .size(34.dp)
        .background(Color.Black.copy(alpha = 0.78f))
        .border(1.dp, MetroPureWhite)
        .clickable(onClick = onInspect)
        .testTag("tile_customize_button"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Filled.Edit,
        contentDescription = "Customize tile",
        tint = MetroPureWhite,
        modifier = Modifier.size(16.dp),
      )
    }

    // Bottom-right: Cycle Size (Small -> Medium -> Wide)
    Box(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .size(34.dp)
        .background(Color.Black.copy(alpha = 0.78f))
        .border(1.dp, MetroPureWhite)
        .clickable(onClick = onCycleSize)
        .testTag("tile_resize_button"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Filled.OpenInFull,
        contentDescription = "Resize tile (${tileSize.label})",
        tint = MetroPureWhite,
        modifier = Modifier.size(16.dp),
      )
    }

    // Bottom-left: Reorder arrows (shown on Medium & Wide; Small keeps clean corners)
    if (tileSize != TileSize.SMALL) {
      Row(
        modifier = Modifier
          .align(Alignment.BottomStart)
          .background(Color.Black.copy(alpha = 0.78f))
          .border(1.dp, MetroPureWhite),
      ) {
        Box(
          modifier = Modifier
            .size(34.dp)
            .clickable(onClick = onMoveEarlier)
            .testTag("tile_move_earlier_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Move tile earlier",
            tint = MetroPureWhite,
            modifier = Modifier.size(16.dp),
          )
        }
        Box(
          modifier = Modifier
            .size(34.dp)
            .clickable(onClick = onMoveLater)
            .testTag("tile_move_later_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = "Move tile later",
            tint = MetroPureWhite,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}
