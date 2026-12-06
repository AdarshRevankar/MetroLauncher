package adrino.metro.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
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
import adrino.metro.model.GalleryPreset
import adrino.metro.ui.theme.MetroPureWhite
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Windows Phone 8.1 signature 3D press tilt effect:
 * Pressing near any edge or corner tilts the tile along that axis in 3D perspective
 * and compresses slightly, springing crisply back on release without consuming clicks.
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
          launch { rotY.animateTo(normX * 7f, tween(90)) }
          launch { rotX.animateTo(-normY * 7f, tween(90)) }
          launch { scale.animateTo(0.955f, tween(90)) }
        }

        waitForUpOrCancellation(pass = PointerEventPass.Initial)

        scope.launch {
          val springSpec = spring<Float>(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
          )
          launch { rotX.animateTo(0f, springSpec) }
          launch { rotY.animateTo(0f, springSpec) }
          launch { scale.animateTo(1f, springSpec) }
        }
      }
    }
    .graphicsLayer {
      cameraDistance = 12f * density
      rotationX = rotX.value
      rotationY = rotY.value
      scaleX = scale.value
      scaleY = scale.value
    }
}

/**
 * Windows Phone 8.1 Live Tile vertical 3D flip container.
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
    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
    label = "liveTileFlip",
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .graphicsLayer {
        cameraDistance = 14f * density
        rotationX = rotation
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
    initialValue = -1.2f + (phaseShift % 0.4f),
    targetValue = 1.2f - (phaseShift % 0.4f),
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 260 + (seedOffset % 3) * 45, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "wobbleAngle",
  )
  val scale by animateFloatAsState(
    targetValue = if (isSelected) 1.0f else 0.91f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "editScale",
  )
  val alpha by animateFloatAsState(
    targetValue = if (isSelected) 1f else 0.58f,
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
        Image(
          painter = painterResource(id = preset.drawableRes),
          contentDescription = null,
          contentScale = ContentScale.Crop,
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
            colors = listOf(
              Color.Black.copy(alpha = 0.48f),
              accentColor.copy(alpha = 0.16f),
              Color.Black.copy(alpha = 0.62f),
            )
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
  val fallbackIcon: ImageVector? = null,
  val isExternalApp: Boolean = false,
  val onCommitLaunch: () -> Unit,
)

/**
 * Windows Phone-style app launch animation:
 * Expands the tapped tile from its exact grid coordinates to full screen while zooming
 * the tile icon outward, then triggers the target screen or app launch seamlessly.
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
      animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
    )
    payload.onCommitLaunch()
    if (!payload.isExternalApp) {
      delay(90L)
      onAnimationFinished()
    } else {
      // Safety fallback in case the external launch keeps this activity visible
      delay(650L)
      onAnimationFinished()
    }
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.42f * progress.value)),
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
    val iconScale = 1f + (0.75f * t)
    val overlayAlpha = if (!payload.isExternalApp && t > 0.85f) {
      1f - ((t - 0.85f) / 0.15f) * 0.35f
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

private fun lerp(start: Float, stop: Float, fraction: Float): Float =
  start + (stop - start) * fraction
