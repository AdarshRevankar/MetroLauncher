package adrino.metro.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import adrino.metro.domain.model.GalleryPreset
import adrino.metro.ui.theme.MetroPureWhite
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val MetroEaseOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

@Composable
fun rememberGalleryFileImageBitmap(filePath: String?): ImageBitmap? {
  val bitmapState by produceState<ImageBitmap?>(initialValue = null, key1 = filePath) {
    value = if (filePath.isNullOrBlank()) {
      null
    } else {
      withContext(Dispatchers.IO) {
        runCatching {
          BitmapFactory.decodeFile(filePath)?.asImageBitmap()
        }.getOrNull()
      }
    }
  }
  return bitmapState
}

@Composable
fun rememberGalleryUriImageBitmap(uriString: String?, maxDimPx: Int = 1080): ImageBitmap? {
  val context = LocalContext.current
  val bitmapState by produceState<ImageBitmap?>(initialValue = null, key1 = uriString, key2 = maxDimPx) {
    value = if (uriString.isNullOrBlank()) {
      null
    } else {
      withContext(Dispatchers.IO) {
        runCatching {
          val uri = Uri.parse(uriString)
          val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
          context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
          }
          val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
          var sample = 1
          while (maxDim / sample > maxDimPx) {
            sample *= 2
          }
          val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
          context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)?.asImageBitmap()
          }
        }.getOrNull()
      }
    }
  }
  return bitmapState
}

@Composable
fun GallerySlideImage(
  preset: GalleryPreset,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
) {
  val customBitmap = rememberGalleryFileImageBitmap(preset.customFilePath)
  val uriBitmap = if (customBitmap == null) {
    rememberGalleryUriImageBitmap(preset.contentUriString)
  } else {
    null
  }
  when {
    customBitmap != null -> {
      Image(
        bitmap = customBitmap,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
      )
    }
    uriBitmap != null -> {
      Image(
        bitmap = uriBitmap,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
      )
    }
    preset.drawableRes != null -> {
      Image(
        painter = painterResource(id = preset.drawableRes),
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
      )
    }
    else -> {
      Box(modifier = modifier.background(Color(0xFF181C24)))
    }
  }
}

/**
 * Windows Phone 8.1 signature 3D press tilt effect:
 * Pressing near any edge or corner tilts the tile along that axis in 3D perspective
 * and compresses crisply, springing back on release without consuming clicks.
 */
fun Modifier.metroPressTilt(enabled: Boolean = true): Modifier = composed {
  if (!enabled) return@composed this

  var tileSize by remember { mutableStateOf(IntSize.Zero) }
  val rotX = remember { Animatable(0f) }
  val rotY = remember { Animatable(0f) }
  val scale = remember { Animatable(1f) }
  val scope = rememberCoroutineScope()

  this
    .onSizeChanged { tileSize = it }
    .pointerInput(Unit) {
      awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val w = tileSize.width.coerceAtLeast(1).toFloat()
        val h = tileSize.height.coerceAtLeast(1).toFloat()
        val normX = ((down.position.x / w) - 0.5f) * 2f
        val normY = ((down.position.y / h) - 0.5f) * 2f

        scope.launch {
          launch { rotY.animateTo(normX * 8.5f, tween(80, easing = MetroEaseOut)) }
          launch { rotX.animateTo(-normY * 8.5f, tween(80, easing = MetroEaseOut)) }
          launch { scale.animateTo(0.95f, tween(80, easing = MetroEaseOut)) }
        }

        waitForUpOrCancellation(pass = PointerEventPass.Initial)

        scope.launch {
          val springSpec = spring<Float>(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMedium,
          )
          launch { rotX.animateTo(0f, springSpec) }
          launch { rotY.animateTo(0f, springSpec) }
          launch { scale.animateTo(1f, springSpec) }
        }
      }
    }
    .graphicsLayer {
      cameraDistance = 13f * density
      rotationX = rotX.value
      rotationY = rotY.value
      scaleX = scale.value
      scaleY = scale.value
    }
}

/**
 * Windows Phone 8.1 Live Tile vertical 3D flip container with subtle perspective shading.
 */
@Composable
fun MetroLiveFlipContainer(
  showBackFace: Boolean,
  modifier: Modifier = Modifier,
  frontFace: @Composable () -> Unit,
  backFace: @Composable () -> Unit,
) {
  val rotation by animateFloatAsState(
    targetValue = if (showBackFace) 180f else 0f,
    animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
    label = "liveTileFlip",
  )
  val faceAlpha = (abs(rotation - 90f) / 90f).coerceIn(0.45f, 1f)

  Box(
    modifier = modifier
      .fillMaxSize()
      .graphicsLayer {
        cameraDistance = 15f * density
        rotationX = rotation
        alpha = faceAlpha
      }
  ) {
    if (rotation <= 90f) {
      Box(modifier = Modifier.fillMaxSize()) {
        frontFace()
      }
    } else {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer { rotationX = 180f }
      ) {
        backFace()
      }
    }
  }
}

/**
 * Windows Phone 8.1 Edit Mode subtle floating wobble and focus dimming.
 */
fun Modifier.metroEditModeWobble(
  isEditMode: Boolean,
  isSelected: Boolean,
  seedOffset: Int,
): Modifier = composed {
  if (!isEditMode) return@composed this

  val infinite = rememberInfiniteTransition(label = "wobble")
  val phaseShift = (seedOffset % 5) * 0.45f
  val angle by infinite.animateFloat(
    initialValue = -1.1f + (phaseShift % 0.35f),
    targetValue = 1.1f - (phaseShift % 0.35f),
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 270 + (seedOffset % 3) * 40, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "wobbleAngle",
  )
  val scale by animateFloatAsState(
    targetValue = if (isSelected) 1.0f else 0.91f,
    animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
    label = "editScale",
  )
  val alpha by animateFloatAsState(
    targetValue = if (isSelected) 1f else 0.56f,
    animationSpec = tween(180),
    label = "editAlpha",
  )

  this.graphicsLayer {
    rotationZ = if (isSelected) 0f else angle
    scaleX = scale
    scaleY = scale
    this.alpha = alpha
  }
}

/**
 * Blurred scenic backdrop rendered behind Translucent Metro mode.
 */
@Composable
fun MetroTranslucentBackdrop(
  presets: List<GalleryPreset>,
  currentIndex: Int,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  val activePreset = presets.getOrNull(currentIndex) ?: presets.firstOrNull()
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xFF0A0C10)),
  ) {
    if (activePreset != null) {
      Crossfade(
        targetState = activePreset,
        animationSpec = tween(durationMillis = 900),
        label = "translucentBackdropFade",
      ) { preset ->
        GallerySlideImage(
          preset = preset,
          contentDescription = null,
          modifier = Modifier
            .fillMaxSize()
            .blur(28.dp),
        )
      }
    }
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = if (activePreset != null) {
              listOf(
                Color.Black.copy(alpha = 0.48f),
                accentColor.copy(alpha = 0.16f),
                Color.Black.copy(alpha = 0.62f),
              )
            } else {
              listOf(
                accentColor.copy(alpha = 0.28f),
                Color(0xFF0B0E14),
                accentColor.copy(alpha = 0.18f),
              )
            }
          )
        ),
    )
  }
}

/**
 * Full-screen atmospheric live homescreen wallpaper derived from active music album art.
 */
@Composable
fun MetroAlbumArtBackdrop(
  albumArt: Bitmap?,
  accentColor: Color,
  isLightTheme: Boolean,
  modifier: Modifier = Modifier,
) {
  if (albumArt == null || albumArt.isRecycled) return
  val imageBitmap = remember(albumArt) { albumArt.asImageBitmap() }
  Box(modifier = modifier.fillMaxSize()) {
    Crossfade(
      targetState = imageBitmap,
      animationSpec = tween(durationMillis = 750),
      label = "albumArtWallpaperFade",
    ) { bmp ->
      Image(
        bitmap = bmp,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .blur(32.dp),
      )
    }
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = if (isLightTheme) {
              listOf(
                Color.White.copy(alpha = 0.72f),
                accentColor.copy(alpha = 0.12f),
                Color.White.copy(alpha = 0.80f),
              )
            } else {
              listOf(
                Color.Black.copy(alpha = 0.56f),
                accentColor.copy(alpha = 0.14f),
                Color.Black.copy(alpha = 0.74f),
              )
            }
          )
        ),
    )
  }
}

data class TileLaunchTransitionPayload(
  val id: Long = System.nanoTime(),
  val startBounds: Rect,
  val tileColor: Color,
  val iconBitmap: ImageBitmap? = null,
  val albumArtBitmap: ImageBitmap? = null,
  val fallbackIcon: ImageVector? = null,
  val isExternalApp: Boolean = false,
  val onCommitLaunch: () -> Unit,
)

/**
 * Windows Phone-style app launch animation:
 * Rapidly expands the tapped tile from its grid bounds to full screen while zooming
 * its emblem/album art, then opens the target app with system animations suppressed.
 */
@Composable
fun MetroTileExpandLaunchOverlay(
  payload: TileLaunchTransitionPayload,
  onAnimationFinished: () -> Unit,
) {
  val progress = remember(payload.id) { Animatable(0f) }
  val density = LocalDensity.current

  LaunchedEffect(payload.id) {
    progress.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 220, easing = MetroEaseOut),
    )
    payload.onCommitLaunch()
    if (!payload.isExternalApp) {
      delay(70L)
      onAnimationFinished()
    } else {
      // Safety fallback in case target activity fails to cover or stays transparent
      delay(480L)
      onAnimationFinished()
    }
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.48f * progress.value)),
  ) {
    val fullWidthPx = with(density) { maxWidth.toPx() }
    val fullHeightPx = with(density) { maxHeight.toPx() }
    val start = payload.startBounds
    val t = progress.value

    val curLeft = lerp(start.left, 0f, t)
    val curTop = lerp(start.top, 0f, t)
    val curWidth = lerp(start.width.coerceAtLeast(1f), fullWidthPx, t)
    val curHeight = lerp(start.height.coerceAtLeast(1f), fullHeightPx, t)

    val widthDp = with(density) { curWidth.toDp() }
    val heightDp = with(density) { curHeight.toDp() }
    val iconScale = 1f + (0.65f * t)
    val overlayAlpha = if (!payload.isExternalApp && t > 0.85f) {
      1f - ((t - 0.85f) / 0.15f) * 0.4f
    } else {
      1f
    }

    Box(
      modifier = Modifier
        .offset { IntOffset(curLeft.roundToInt(), curTop.roundToInt()) }
        .size(width = widthDp, height = heightDp)
        .graphicsLayer { alpha = overlayAlpha }
        .background(payload.tileColor),
      contentAlignment = Alignment.Center,
    ) {
      if (payload.albumArtBitmap != null) {
        Image(
          bitmap = payload.albumArtBitmap,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
              alpha = 1f - (t * 0.35f)
              val bgScale = 1f + (0.12f * t)
              scaleX = bgScale
              scaleY = bgScale
            },
        )
      } else {
        val iconMod = Modifier
          .size(56.dp)
          .graphicsLayer {
            scaleX = iconScale
            scaleY = iconScale
          }
        if (payload.iconBitmap != null) {
          Image(
            bitmap = payload.iconBitmap,
            contentDescription = null,
            modifier = iconMod,
          )
        } else {
          Icon(
            imageVector = payload.fallbackIcon ?: Icons.Filled.Apps,
            contentDescription = null,
            tint = MetroPureWhite,
            modifier = iconMod,
          )
        }
      }
    }
  }
}

private fun lerp(start: Float, stop: Float, fraction: Float): Float =
  start + (stop - start) * fraction
