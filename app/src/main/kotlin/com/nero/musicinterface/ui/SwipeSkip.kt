package com.nero.musicinterface.ui

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.sign

/**
 * Hacia dónde fue el último cambio de canción (1 siguiente, -1 anterior) y si fue deslizando.
 * Lo leen las transiciones (SongSwitch) para entrar por el lado correcto y para no animar dos
 * veces lo que ya movió el dedo.
 */
internal object SkipSignal {
  var direction = 1
    private set
  private var swipedAt = 0L

  fun next() { direction = 1 }
  fun previous() { direction = -1 }
  fun swiped(dir: Int) { direction = dir; swipedAt = SystemClock.uptimeMillis() }

  /** El cambio en curso lo hizo el dedo (hace menos de 2 s). */
  val recentSwipe: Boolean get() = SystemClock.uptimeMillis() - swipedAt < 2_000
}

/**
 * Deslizar a los lados para cambiar de canción, como pasar una carta: lo arrastrado sigue al dedo,
 * y al soltar con fuerza o pasada la cuarta parte sale volando por ese lado; la canción nueva entra
 * por el contrario en cuanto el reproductor la publica. Si no llega, vuelve a su sitio con un muelle.
 *
 * El gesto se decide al pasar el umbral de arrastre: si va más en vertical que en horizontal no lo
 * tocamos, así deslizar hacia arriba (abrir la cola) funciona también empezando sobre la portada.
 * [shrinkWhenPaused]: la carátula se encoge un poco en pausa y vuelve a su tamaño al sonar.
 */
@Composable
internal fun Modifier.swipeToSkip(p: Playback, shrinkWhenPaused: Boolean = true): Modifier {
  val theme = LocalPlayerTheme.current
  val themeNow by rememberUpdatedState(theme)
  val current by rememberUpdatedState(p)
  val haptic by rememberUpdatedState(rememberHaptic())
  val offset = remember { Animatable(0f) }
  val scope = rememberCoroutineScope()
  val paused by animateFloatAsState(
    if (shrinkWhenPaused && theme.animate && !p.playing) 0.9f else 1f,
    spring(dampingRatio = 0.62f, stiffness = 260f),
    label = "pausedScale",
  )
  if (!theme.a.swipe) return this.graphicsLayer { scaleX = paused; scaleY = paused }

  return this
    .graphicsLayer {
      val w = size.width.coerceAtLeast(1f)
      val f = (abs(offset.value) / w).coerceIn(0f, 1.5f)
      translationX = offset.value
      rotationZ = offset.value / w * 8f
      val s = paused * (1f - 0.06f * f.coerceAtMost(1f))
      scaleX = s
      scaleY = s
      alpha = 1f - (f * 0.7f).coerceIn(0f, 0.85f)
    }
    .pointerInput(Unit) {
      awaitEachGesture {
        // No consumimos el «down»: la portada (tocar) y el área (doble toque, deslizar arriba) siguen viéndolo.
        val down = awaitFirstDown(requireUnconsumed = false)
        val slop = viewConfiguration.touchSlop
        val tracker = VelocityTracker()
        tracker.addPosition(down.uptimeMillis, down.position)
        var dragging = false
        var total = androidx.compose.ui.geometry.Offset.Zero
        while (true) {
          val event = awaitPointerEvent()
          val change = event.changes.firstOrNull { it.id == down.id } ?: break
          if (!dragging && change.isConsumed) break
          tracker.addPosition(change.uptimeMillis, change.position)
          val d = change.positionChange()
          total += d
          if (!dragging) {
            if (total.getDistance() > slop) {
              // Más vertical que horizontal: no es nuestro (cola, scroll…).
              if (abs(total.y) >= abs(total.x)) break
              dragging = true
            } else if (!change.pressed) break
            else continue
          }
          if (!change.pressed) {
            settle(tracker.calculateVelocity().x, offset, size.width.toFloat(), scope, themeNow, { current }, haptic)
            break
          }
          change.consume()
          scope.launch { offset.snapTo(offset.value + d.x) }
        }
        if (!dragging && offset.value != 0f) scope.launch { offset.animateTo(0f, spring()) }
      }
    }
}

/** Al soltar: cambia de canción (sale volando y entra la nueva por el otro lado) o vuelve a su sitio. */
private fun settle(
  velocity: Float,
  offset: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
  width: Float,
  scope: kotlinx.coroutines.CoroutineScope,
  theme: PlayerTheme,
  playback: () -> Playback,
  haptic: () -> Unit,
) {
  val x = offset.value
  val fling = abs(velocity) > 1100f && sign(velocity) == sign(x) && abs(x) > width * 0.06f
  if (!fling && abs(x) < width * 0.25f) {
    scope.launch { offset.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 420f), initialVelocity = velocity) }
    return
  }
  // Hacia la izquierda, la siguiente; hacia la derecha, la anterior.
  val dir = if (x < 0) 1 else -1
  val p = playback()
  val before = p.songKey
  haptic()
  SkipSignal.swiped(dir)
  scope.launch {
    if (theme.animate) offset.animateTo(-dir * width * 1.25f, tween(theme.ms(170).coerceAtLeast(1), easing = FastOutLinearInEasing))
    if (dir > 0) p.controls.skipToNext() else p.controls.skipToPrevious()
    // Esperamos a que el reproductor publique la canción nueva (o como mucho 1,5 s).
    withTimeoutOrNull(1_500) { snapshotFlow { playback().songKey }.first { it != before } }
    if (theme.animate) {
      offset.snapTo(dir * width * 0.55f)
      offset.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 380f))
    } else {
      offset.snapTo(0f)
    }
  }
}
