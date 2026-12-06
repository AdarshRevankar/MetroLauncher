package com.example.ui.components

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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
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
        val normX = ((down.position.x / w) - 0.5f) * 2f // -1 (left) .. +1 (right)
        val normY = ((down.position.y / h) - 0.5f) * 2f // -1 (top) .. +1 (bottom)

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
 * Flips smoothly around the X axis between front and back faces.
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
