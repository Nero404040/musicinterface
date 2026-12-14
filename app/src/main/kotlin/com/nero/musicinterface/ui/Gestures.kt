package com.nero.musicinterface.ui

import android.media.MediaMetadata
import android.media.session.PlaybackState
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nero.musicinterface.MusicSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Ventana para encadenar toques extra tras un doble toque (cada uno suma otro salto). */
private const val SeekChainMs = 600L

/**
 * Gestos sobre toda el área del reproductor: doble toque a los lados (± segundos), deslizar arriba (cola).
 *
 * Solo atiende toques que no se han quedado los hijos (botones, barras, deslizar portadas…): el
 * padre recibe los eventos en la pasada Main después que ellos y aquí nunca se consume un «down».
 */
@Composable
internal fun Modifier.playerGestures(session: MusicSession, onSwipeUp: () -> Unit): Modifier {
  val theme = LocalPlayerTheme.current
  val themeNow by rememberUpdatedState(theme)
  val sessionNow by rememberUpdatedState(session)
  val swipeUp by rememberUpdatedState(onSwipeUp)
  val haptic by rememberUpdatedState(rememberHaptic())
  val scope = rememberCoroutineScope()
  val measurer = rememberTextMeasurer()

  // Estado del aviso visual: lado (-1 izquierda, 1 derecha, 0 nada), segundos acumulados y dónde se tocó.
  var overlaySide by remember { mutableIntStateOf(0) }
  var overlaySeconds by remember { mutableIntStateOf(0) }
  var overlayOrigin by remember { mutableStateOf(Offset.Zero) }
  val overlayAnim = remember { Animatable(1f) }
  val overlayJob = remember { arrayOfNulls<Job>(1) }

  if (!theme.a.doubleTapSeek && !theme.a.swipeUpQueue) return this

  val labelStyle = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = theme.fontFamily)

  fun showOverlay(side: Int, seconds: Int, origin: Offset) {
    overlaySide = side
    overlaySeconds = seconds
    overlayOrigin = origin
    val t = themeNow
    overlayJob[0]?.cancel()
    overlayJob[0] = scope.launch {
      if (t.animate) {
        overlayAnim.snapTo(0f)
        overlayAnim.animateTo(1f, tween(t.ms(700).coerceAtLeast(1), easing = LinearEasing))
      } else {
        // Sin animaciones: aparece tal cual y desaparece de golpe.
        overlayAnim.snapTo(0.4f)
        delay(700)
        overlayAnim.snapTo(1f)
      }
    }
  }

  return this
    .drawWithContent {
      drawContent()
      val t = overlayAnim.value
      val side = overlaySide
      if (side != 0 && t < 1f) {
        val sign = if (side > 0) "+" else "−"
        val label = measurer.measure(text = "$sign$overlaySeconds s", style = labelStyle)
        drawSeekBubble(side, t, overlayOrigin) { center, alpha ->
          drawText(
            label,
            topLeft = Offset(center.x - label.size.width / 2f, center.y + 14.dp.toPx()),
            alpha = alpha,
          )
        }
      }
    }
    .pointerInput(Unit) {
      // Memoria entre gestos (vive lo que vive este pointerInput).
      var pendingTime = 0L
      var pendingSide = 0
      var pendingPos = Offset.Zero
      var seekSide = 0
      var seekCount = 0
      var lastSeekTap = 0L
      var target = 0L

      fun onTap(pos: Offset, time: Long) {
        val a = themeNow.a
        if (!a.doubleTapSeek) return
        val side = if (pos.x < size.width / 2f) -1 else 1
        val chaining = seekSide != 0 && time - lastSeekTap <= SeekChainMs
        val isDouble = pendingTime != 0L && time - pendingTime <= viewConfiguration.doubleTapTimeoutMillis &&
          side == pendingSide && (pos - pendingPos).getDistance() < 120.dp.toPx()
        val s = sessionNow
        val duration = s.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0) ?: 0L
        val max = if (duration > 0) duration else Long.MAX_VALUE
        when {
          chaining && side == seekSide -> {
            // Toque extra encadenado: otro salto desde el último destino (el estado puede ir con retraso).
            seekCount++
            target = (target + side * a.seekSeconds * 1000L).coerceIn(0L, max)
          }
          chaining || isDouble -> {
            // Doble toque nuevo (o cambio de lado mientras se encadena): primer salto desde la posición actual.
            seekSide = side
            seekCount = 1
            target = (currentPosition(s) + side * a.seekSeconds * 1000L).coerceIn(0L, max)
          }
          else -> {
            pendingTime = time
            pendingSide = side
            pendingPos = pos
            return
          }
        }
        pendingTime = 0L
        lastSeekTap = time
        s.controller?.transportControls?.seekTo(target) ?: return
        haptic()
        showOverlay(side, seekCount * a.seekSeconds, pos)
      }

      awaitEachGesture {
        // requireUnconsumed: si un hijo ya se quedó el «down», el gesto no es nuestro. No lo consumimos.
        val down = awaitFirstDown(requireUnconsumed = true)
        val slop = viewConfiguration.touchSlop
        val swipeDistance = 56.dp.toPx()
        var maybeTap = true
        var maybeSwipe = themeNow.a.swipeUpQueue
        while (true) {
          val event = awaitPointerEvent()
          val change = event.changes.firstOrNull { it.id == down.id } ?: break
          // Un hijo (barra, deslizar portada, botón…) lo ha usado: no hacemos nada.
          if (change.isConsumed) break
          val delta = change.position - down.position
          if (delta.getDistance() > slop) maybeTap = false
          if (!change.pressed) {
            if (maybeTap && change.uptimeMillis - down.uptimeMillis <= viewConfiguration.longPressTimeoutMillis) {
              onTap(change.position, change.uptimeMillis)
            }
            break
          }
          // Si al pasar el umbral va más de lado que hacia arriba, no es abrir la cola.
          if (maybeSwipe && delta.getDistance() > slop && abs(delta.x) > abs(delta.y)) maybeSwipe = false
          if (maybeSwipe && delta.y < -swipeDistance && abs(delta.y) > abs(delta.x) * 1.2f) {
            change.consume()
            haptic()
            swipeUp()
            break
          }
          if (!maybeTap && !maybeSwipe) break
        }
      }
    }
}

/** Posición actual, como en rememberPlayback: la última conocida más lo que ha sonado desde entonces. */
private fun currentPosition(session: MusicSession): Long {
  val st = session.playback ?: return 0L
  return if (st.state == PlaybackState.STATE_PLAYING) {
    st.position + ((SystemClock.elapsedRealtime() - st.lastPositionUpdateTime) * st.playbackSpeed).toLong()
  } else {
    st.position
  }
}

/**
 * Burbuja de salto en un lado: semicírculo blanco que crece desde el borde, onda donde se tocó y
 * dos chevrones que se iluminan en secuencia. `t` va de 0 (recién tocado) a 1 (ya invisible).
 * `extra` dibuja lo que va debajo de los chevrones (el texto), con el centro y la opacidad.
 */
private fun DrawScope.drawSeekBubble(side: Int, t: Float, origin: Offset, extra: DrawScope.(Offset, Float) -> Unit) {
  val w = size.width
  val h = size.height
  val alpha = if (t < 0.55f) 1f else (1f - (t - 0.55f) / 0.45f).coerceIn(0f, 1f)
  val grow = FastOutSlowInEasing.transform((t / 0.35f).coerceIn(0f, 1f))
  val forward = side > 0
  clipRect {
    // Semicírculo desde el borde.
    val radius = maxOf(h * 0.62f, w * 0.5f)
    val reach = w * (0.30f + 0.10f * grow)
    val cx = if (forward) w - reach + radius else reach - radius
    drawCircle(Color.White.copy(alpha = 0.12f * alpha), radius, Offset(cx, h / 2f))
    // Onda en el punto tocado.
    drawCircle(Color.White.copy(alpha = 0.10f * alpha * (1f - grow * 0.6f)), w * 0.22f * grow, origin)

    // Chevrones (» o «) que se encienden uno tras otro hacia fuera.
    val center = Offset(if (forward) w * 0.82f else w * 0.18f, h / 2f - 8.dp.toPx())
    val cw = 8.dp.toPx()
    val ch = 8.dp.toPx()
    val gap = 7.dp.toPx()
    val x0 = center.x - (cw * 2 + gap) / 2f
    val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    for (i in 0..1) {
      val order = if (forward) i else 1 - i
      val phase = t * 3f - order * 0.4f
      val wave = 1f - abs((((phase % 1f) + 1f) % 1f) * 2f - 1f)
      val x = x0 + i * (cw + gap)
      val path = Path().apply {
        if (forward) {
          moveTo(x, center.y - ch); lineTo(x + cw, center.y); lineTo(x, center.y + ch)
        } else {
          moveTo(x + cw, center.y - ch); lineTo(x, center.y); lineTo(x + cw, center.y + ch)
        }
      }
      drawPath(path, Color.White, alpha = (0.35f + 0.65f * wave) * alpha, style = stroke)
    }
    extra(center, alpha)
  }
}

/** Devuelve una función que da una vibración suave si theme.a.haptics está activo. */
@Composable
internal fun rememberHaptic(): () -> Unit {
  val view = LocalView.current
  val enabled = LocalPlayerTheme.current.a.haptics
  // Vibración del sistema a través de la vista: no necesita el permiso VIBRATE.
  return remember<() -> Unit>(view, enabled) {
    { if (enabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
  }
}

/** En la portada: tocar pausa/reanuda si theme.a.tapCoverToggle (si no, no hace nada). */
@Composable
internal fun Modifier.coverTap(p: Playback): Modifier {
  val theme = LocalPlayerTheme.current
  val themeNow by rememberUpdatedState(theme)
  val current by rememberUpdatedState(p)
  val haptic by rememberUpdatedState(rememberHaptic())
  val scope = rememberCoroutineScope()
  val flash = remember { Animatable(1f) }
  // Icono del destello: 1 = play, 2 = pausa.
  var glyph by remember { mutableIntStateOf(0) }
  val flashJob = remember { arrayOfNulls<Job>(1) }

  if (!theme.a.tapCoverToggle) return this

  return this
    .drawWithContent {
      drawContent()
      val t = flash.value
      if (glyph != 0 && t < 1f) {
        val alpha = if (t < 0.3f) 1f else (1f - (t - 0.3f) / 0.7f).coerceIn(0f, 1f)
        val r = 34.dp.toPx() * (0.85f + 0.3f * t)
        drawCircle(Color.Black.copy(alpha = 0.4f * alpha), r, center)
        drawCoverGlyph(glyph == 2, center, r * 0.42f, Color.White.copy(alpha = alpha))
      }
    }
    .pointerInput(Unit) {
      awaitEachGesture {
        // No consume el «down»: el deslizar horizontal de la portada (padre) sigue funcionando.
        val down = awaitFirstDown(requireUnconsumed = true)
        val slop = viewConfiguration.touchSlop
        while (true) {
          val event = awaitPointerEvent()
          val change = event.changes.firstOrNull { it.id == down.id } ?: break
          if (change.isConsumed) break
          // Si el dedo se mueve, es un arrastre: se lo dejamos al padre.
          if ((change.position - down.position).getDistance() > slop) break
          if (!change.pressed) {
            if (change.uptimeMillis - down.uptimeMillis <= viewConfiguration.longPressTimeoutMillis) {
              // Consumimos el «up» para que el doble toque del área no lo cuente como suyo.
              change.consume()
              val pl = current
              if (pl.playing) pl.controls.pause() else pl.controls.play()
              haptic()
              glyph = if (pl.playing) 2 else 1
              val t = themeNow
              flashJob[0]?.cancel()
              flashJob[0] = scope.launch {
                if (t.animate) {
                  flash.snapTo(0f)
                  flash.animateTo(1f, tween(t.ms(600).coerceAtLeast(1), easing = LinearEasing))
                } else {
                  flash.snapTo(0f)
                  delay(500)
                  flash.snapTo(1f)
                }
              }
            }
            break
          }
        }
      }
    }
}

/** Play (triángulo) o pausa (dos barras) centrado en `c`, dentro de un cuadrado de lado 2·`half`. */
private fun DrawScope.drawCoverGlyph(pause: Boolean, c: Offset, half: Float, color: Color) {
  if (pause) {
    val bw = half * 0.55f
    val corner = CornerRadius(bw / 2.2f)
    drawRoundRect(color, Offset(c.x - half * 0.75f, c.y - half), Size(bw, half * 2), corner)
    drawRoundRect(color, Offset(c.x + half * 0.2f, c.y - half), Size(bw, half * 2), corner)
  } else {
    val path = Path().apply {
      moveTo(c.x - half * 0.6f, c.y - half)
      lineTo(c.x + half, c.y)
      lineTo(c.x - half * 0.6f, c.y + half)
      close()
    }
    drawPath(path, color)
  }
}
