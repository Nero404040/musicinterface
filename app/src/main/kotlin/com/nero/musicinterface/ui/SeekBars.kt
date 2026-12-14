package com.nero.musicinterface.ui

import android.media.session.MediaController
import android.media.session.PlaybackState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.nero.musicinterface.Appearance
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val SeekTau = 6.2831855f

/** La barra de progreso con el estilo elegido (theme.a.seekBar). */
@Composable
internal fun SeekBar(p: Playback, modifier: Modifier = Modifier) {
  when (LocalPlayerTheme.current.a.seekBar) {
    Appearance.SeekBarStyle.ONE_UI_WAVES -> OneUiSeekBar(p, modifier)
    Appearance.SeekBarStyle.LINE -> SeekLineBar(p, modifier)
    Appearance.SeekBarStyle.SINE -> SeekSineBar(p, modifier)
    Appearance.SeekBarStyle.BARS -> SeekBarsBar(p, modifier)
    Appearance.SeekBarStyle.DOTS -> SeekDotsBar(p, modifier)
    Appearance.SeekBarStyle.PILL -> SeekPillBar(p, modifier)
    Appearance.SeekBarStyle.SEGMENTS -> SeekSegmentsBar(p, modifier)
  }
}

// ---------- Variantes de la barra de progreso ----------

/**
 * Línea limpia y gruesa: la parte escuchada en degradado hacia el acento, el resto en gris y un
 * pulgar blanco redondo que crece (y enseña un punto del acento) mientras se arrastra.
 */
@Composable
private fun SeekLineBar(p: Playback, modifier: Modifier) {
  val theme = LocalPlayerTheme.current
  val pressed = remember { mutableStateOf(false) }
  val grow by animateFloatAsState(if (pressed.value) 1f else 0f, tween(theme.ms(180)), label = "lineGrow")
  val k = theme.a.seekThickness.factor
  Canvas(modifier.seekInput(p).seekPressWatch(pressed)) {
    val track = (5f + 2f * grow).dp.toPx() * k
    val thumbR = (7f + 4f * grow).dp.toPx()
    val cy = size.height / 2
    val x = (size.width * p.fraction.coerceIn(0f, 1f)).coerceIn(track / 2, size.width - track / 2)

    // Resto de la línea
    drawLine(TrackRest, Offset(x, cy), Offset(size.width - track / 2, cy), track, StrokeCap.Round)
    // Parte escuchada (con halo suave si hay brillo)
    if (theme.a.glow) drawLine(theme.accent.copy(alpha = 0.22f), Offset(track / 2, cy), Offset(x, cy), track * 3f, StrokeCap.Round)
    drawLine(
      Brush.horizontalGradient(listOf(theme.waves.first(), theme.accent), startX = 0f, endX = max(x, 1f)),
      Offset(track / 2, cy), Offset(x, cy), track, StrokeCap.Round,
    )
    // Pulgar
    if (theme.a.glow) drawCircle(theme.accent.copy(alpha = 0.28f + 0.12f * grow), radius = thumbR * 1.9f, center = Offset(x, cy))
    drawCircle(Color.White, radius = thumbR, center = Offset(x, cy))
    if (grow > 0.01f) drawCircle(theme.accent, radius = thumbR * 0.45f * grow, center = Offset(x, cy))
  }
}

/**
 * Onda como la de Android 13+: la parte escuchada es una sinusoide que avanza mientras suena y
 * se aplana poco a poco al pausar; el resto es una línea plana. Pulgar en forma de pastilla.
 */
@Composable
private fun SeekSineBar(p: Playback, modifier: Modifier) {
  val theme = LocalPlayerTheme.current
  val amp by animateFloatAsState(if (p.playing) 1f else 0f, tween(theme.ms(600)), label = "sineAmp")
  val time = rememberClock(p.playing)
  val pressed = remember { mutableStateOf(false) }
  val grow by animateFloatAsState(if (pressed.value) 1f else 0f, tween(theme.ms(180)), label = "sineGrow")
  val k = theme.a.seekThickness.factor
  Canvas(modifier.seekInput(p).seekPressWatch(pressed)) {
    val stroke = 4.dp.toPx() * k
    val wave = 4.dp.toPx() * amp
    val lambda = 30.dp.toPx()
    val gap = 5.dp.toPx()
    val thumbW = (4f + 2f * grow).dp.toPx()
    val thumbH = (18f + 6f * grow).dp.toPx()
    val cy = size.height / 2
    val x = (size.width * p.fraction.coerceIn(0f, 1f)).coerceIn(stroke / 2, size.width - stroke / 2)

    // Parte escuchada: la onda
    val end = x - gap
    if (end > stroke / 2) {
      val path = seekWavePath(stroke / 2, end, cy, wave, lambda, time * SeekTau * 0.8f)
      if (theme.a.glow) {
        drawPath(path, theme.accent.copy(alpha = 0.22f), style = Stroke(width = stroke * 3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
      }
      drawPath(
        path,
        Brush.horizontalGradient(listOf(theme.waves.first(), theme.accent), startX = 0f, endX = max(end, 1f)),
        style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
      )
    }
    // Resto plano
    val restStart = x + gap
    if (restStart < size.width - stroke / 2) {
      drawLine(TrackRest, Offset(restStart, cy), Offset(size.width - stroke / 2, cy), stroke, StrokeCap.Round)
    }
    // Pulgar en pastilla vertical
    val thumbColor = lerp(theme.accent, Color.White, 0.3f)
    if (theme.a.glow) {
      val gw = thumbW + 8.dp.toPx()
      val gh = thumbH + 8.dp.toPx()
      drawRoundRect(theme.accent.copy(alpha = 0.3f), Offset(x - gw / 2, cy - gh / 2), Size(gw, gh), CornerRadius(gw / 2))
    }
    drawRoundRect(thumbColor, Offset(x - thumbW / 2, cy - thumbH / 2), Size(thumbW, thumbH), CornerRadius(thumbW / 2))
  }
}

/**
 * Fila de barras de audio verticales que bailan mientras suena (y se quedan quietas al pausar).
 * Las escuchadas llevan el degradado del acento; el resto, apagadas. Una rayita blanca marca la
 * posición y crece al arrastrar.
 */
@Composable
private fun SeekBarsBar(p: Playback, modifier: Modifier) {
  val theme = LocalPlayerTheme.current
  val level by animateFloatAsState(if (p.playing) 1f else 0f, tween(theme.ms(500)), label = "barsLevel")
  val time = rememberClock(p.playing)
  val pressed = remember { mutableStateOf(false) }
  val grow by animateFloatAsState(if (pressed.value) 1f else 0f, tween(theme.ms(180)), label = "barsGrow")
  val k = theme.a.seekThickness.factor
  Canvas(modifier.seekInput(p).seekPressWatch(pressed)) {
    val barW = 3.dp.toPx()
    val step = 6.dp.toPx()
    val n = max(8, ((size.width + step - barW) / step).toInt())
    val total = n * step - (step - barW)
    val x0 = (size.width - total) / 2
    val maxH = 30.dp.toPx() * k
    val minH = 4.dp.toPx() * k
    val cy = size.height / 2
    val x = size.width * p.fraction.coerceIn(0f, 1f)
    val heights = FloatArray(n) { i ->
      val base = 0.3f + 0.7f * seekHash(i)
      val dance = abs(sin(time * (1.8f + 0.9f * seekHash(i + 31)) + i * 0.7f))
      val still = base * 0.7f
      val live = base * (0.35f + 0.65f * dance)
      minH + (maxH - minH) * (still + (live - still) * level)
    }

    // Todas las barras apagadas…
    for (i in 0 until n) {
      val h = heights[i]
      drawRoundRect(TrackRest, Offset(x0 + i * step, cy - h / 2), Size(barW, h), CornerRadius(barW / 2))
    }
    // …y encima, recortadas hasta la posición, las escuchadas con el degradado
    clipRect(right = x) {
      val brush = Brush.verticalGradient(
        listOf(theme.waves.first(), theme.accent, theme.waves.first()),
        startY = cy - maxH / 2, endY = cy + maxH / 2,
      )
      val halo = 2.dp.toPx()
      for (i in 0 until n) {
        val left = x0 + i * step
        if (left > x) break
        val h = heights[i]
        if (theme.a.glow) {
          drawRoundRect(
            theme.accent.copy(alpha = 0.2f), Offset(left - halo, cy - h / 2 - halo), Size(barW + halo * 2, h + halo * 2),
            CornerRadius(barW / 2 + halo),
          )
        }
        drawRoundRect(brush, Offset(left, cy - h / 2), Size(barW, h), CornerRadius(barW / 2))
      }
    }
    // Marca de posición
    val markW = (2f + 1.5f * grow).dp.toPx()
    val markH = min(maxH + (4f + 6f * grow).dp.toPx(), size.height)
    val mx = x.coerceIn(markW / 2, size.width - markW / 2)
    if (theme.a.glow) {
      drawRoundRect(theme.accent.copy(alpha = 0.35f), Offset(mx - markW * 1.5f, cy - markH / 2), Size(markW * 3f, markH), CornerRadius(markW * 1.5f))
    }
    drawRoundRect(Color.White, Offset(mx - markW / 2, cy - markH / 2), Size(markW, markH), CornerRadius(markW / 2))
  }
}

/**
 * Fila de puntos: los escuchados en el acento (con una ligera ola mientras suena), el resto en
 * gris, y el punto de cabeza más grande, latiendo mientras suena.
 */
@Composable
private fun SeekDotsBar(p: Playback, modifier: Modifier) {
  val theme = LocalPlayerTheme.current
  val level by animateFloatAsState(if (p.playing) 1f else 0f, tween(theme.ms(500)), label = "dotsLevel")
  val time = rememberClock(p.playing)
  val pressed = remember { mutableStateOf(false) }
  val grow by animateFloatAsState(if (pressed.value) 1f else 0f, tween(theme.ms(180)), label = "dotsGrow")
  val k = theme.a.seekThickness.factor
  Canvas(modifier.seekInput(p).seekPressWatch(pressed)) {
    val step = 12.dp.toPx()
    val n = max(6, (size.width / step).toInt())
    val spacing = size.width / n
    val r = 2.6.dp.toPx() * k
    val cy = size.height / 2
    val x = size.width * p.fraction.coerceIn(0f, 1f)
    val head = floor(x / spacing).toInt().coerceIn(0, n - 1)

    for (i in 0 until n) {
      val cx = spacing * (i + 0.5f)
      when {
        i < head -> {
          val t = if (head > 0) i.toFloat() / head else 1f
          val ripple = 1f + 0.18f * level * sin(time * 3f - i * 0.5f)
          drawCircle(lerp(theme.waves.first(), theme.accent, t), radius = r * ripple, center = Offset(cx, cy))
        }
        i > head -> drawCircle(TrackRest, radius = r * 0.85f, center = Offset(cx, cy))
      }
    }
    // Punto de cabeza
    val hx = spacing * (head + 0.5f)
    val pulse = 1f + level * 0.35f * (0.5f + 0.5f * sin(time * 5f))
    val hr = (4f + 2f * grow).dp.toPx() * k * pulse
    if (theme.a.glow) {
      drawCircle(theme.accent.copy(alpha = 0.12f), radius = hr * 3.2f, center = Offset(hx, cy))
      drawCircle(theme.accent.copy(alpha = 0.25f), radius = hr * 2.1f, center = Offset(hx, cy))
    }
    drawCircle(theme.accent, radius = hr, center = Offset(hx, cy))
    drawCircle(Color.White.copy(alpha = 0.9f), radius = hr * 0.4f, center = Offset(hx, cy))
  }
}

/**
 * Píldora gruesa y del todo redondeada, como la de la pantalla de bloqueo de iOS 16+: la parte
 * escuchada rellena con el acento (degradado suave desde waves[0]) y un brillo que la recorre
 * mientras suena. Sin pulgar: al pulsar o arrastrar, la píldora crece (con muelle) y se aclara.
 */
@Composable
private fun SeekPillBar(p: Playback, modifier: Modifier) {
  val theme = LocalPlayerTheme.current
  val k = theme.a.seekThickness.factor
  val pressed = remember { mutableStateOf(false) }
  val growSpec: AnimationSpec<Float> =
    if (theme.animate) spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow) else snap()
  val grow by animateFloatAsState(if (pressed.value) 1f else 0f, growSpec, label = "pillGrow")
  val level by animateFloatAsState(if (p.playing) 1f else 0f, tween(theme.ms(500)), label = "pillLevel")
  val time = rememberClock(p.playing)
  Canvas(modifier.seekInput(p).seekPressWatch(pressed)) {
    // El muelle puede pasarse un poco de 0–1: el alto lo admite, el color no.
    val bright = grow.coerceIn(0f, 1f)
    val h = (14f + 8f * grow).dp.toPx() * k
    val cy = size.height / 2
    val top = cy - h / 2
    val x = size.width * p.fraction.coerceIn(0f, 1f)
    val corner = CornerRadius(h / 2)

    // Halo detrás de la parte escuchada
    if (theme.a.glow && x > 0f) {
      val halo = 4.dp.toPx() * k
      drawRoundRect(
        theme.accent.copy(alpha = 0.16f + 0.14f * bright), Offset(0f, top - halo), Size(max(x, h), h + halo * 2),
        CornerRadius(h / 2 + halo),
      )
    }
    // Pista completa
    drawRoundRect(lerp(TrackRest, Color.White, 0.12f * bright), Offset(0f, top), Size(size.width, h), corner)
    // Relleno recortado por la forma de la píldora (borde derecho recto, como en iOS)
    val pill = Path().apply { addRoundRect(RoundRect(0f, top, size.width, top + h, corner)) }
    clipPath(pill) {
      clipRect(right = x) {
        drawRect(
          Brush.horizontalGradient(
            listOf(lerp(theme.waves.first(), Color.White, 0.2f * bright), lerp(theme.accent, Color.White, 0.2f * bright)),
            startX = 0f, endX = max(x, 1f),
          ),
          Offset(0f, top), Size(x, h),
        )
        // Brillo que recorre la parte escuchada mientras suena
        if (level > 0.01f && x > h) {
          val band = 36.dp.toPx()
          val travel = x + band * 2
          val c = -band + (time * 110.dp.toPx()) % travel
          drawRect(
            Brush.horizontalGradient(
              listOf(Color.Transparent, Color.White.copy(alpha = 0.26f * level), Color.Transparent),
              startX = c - band, endX = c + band,
            ),
            Offset(0f, top), Size(x, h),
          )
        }
        // Reflejo suave arriba
        drawRect(
          Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.Transparent), startY = top, endY = cy),
          Offset(0f, top), Size(x, h / 2),
        )
      }
    }
  }
}

/** Número de segmentos de la barra SEGMENTS (fijo, para saber cuál toca sin medir). */
private const val SeekSegmentCount = 28

/**
 * Fila de segmentos cortos y redondeados: los escuchados con el degradado de la carátula, el
 * actual latiendo (y llenándose poco a poco) y el resto apagados. Cada segmento da un saltito
 * al pasar la cabeza por él.
 */
@Composable
private fun SeekSegmentsBar(p: Playback, modifier: Modifier) {
  val theme = LocalPlayerTheme.current
  val k = theme.a.seekThickness.factor
  val level by animateFloatAsState(if (p.playing) 1f else 0f, tween(theme.ms(500)), label = "segLevel")
  val time = rememberClock(p.playing)
  val pressed = remember { mutableStateOf(false) }
  val grow by animateFloatAsState(if (pressed.value) 1f else 0f, tween(theme.ms(180)), label = "segGrow")
  val n = SeekSegmentCount
  val frac = p.fraction.coerceIn(0f, 1f)
  val head = (frac * n).toInt().coerceIn(0, n - 1)

  // Saltito del segmento que se acaba de completar
  val pop = remember { Animatable(0f) }
  val popIndex = remember { mutableIntStateOf(-1) }
  val lastHead = remember { intArrayOf(head) }
  val animate = theme.animate
  LaunchedEffect(head) {
    val prev = lastHead[0]
    lastHead[0] = head
    if (head > prev && animate) {
      popIndex.intValue = head - 1
      pop.snapTo(1f)
      pop.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessLow))
    }
  }

  Canvas(modifier.seekInput(p).seekPressWatch(pressed)) {
    val gap = 3.dp.toPx()
    val segW = ((size.width - gap * (n - 1)) / n).coerceAtLeast(1f)
    val segH = (8f + 3f * grow).dp.toPx() * k
    val cy = size.height / 2
    val localT = (frac * n - head).coerceIn(0f, 1f)
    val brush = Brush.horizontalGradient(
      listOf(theme.waves.first(), theme.accent, theme.waves.last()), startX = 0f, endX = size.width,
    )
    val popValue = pop.value
    val popAt = popIndex.intValue
    val halo = 2.dp.toPx() * k

    for (i in 0 until n) {
      val cx = i * (segW + gap) + segW / 2
      val s = when (i) {
        popAt -> 1f + 0.5f * popValue
        head -> 1f + 0.2f * level * (0.5f + 0.5f * sin(time * 5f)) + 0.15f * grow
        else -> 1f
      }
      // Crecen sobre todo a lo alto, para no comerse los huecos
      val w = segW * (1f + (s - 1f) * 0.3f)
      val h = segH * s
      val topLeft = Offset(cx - w / 2, cy - h / 2)
      val segSize = Size(w, h)
      val corner = CornerRadius(min(w, h) / 2)
      when {
        i < head -> {
          if (theme.a.glow) {
            drawRoundRect(
              theme.accent.copy(alpha = 0.18f), Offset(topLeft.x - halo, topLeft.y - halo), Size(w + halo * 2, h + halo * 2),
              CornerRadius(min(w, h) / 2 + halo),
            )
          }
          drawRoundRect(brush, topLeft, segSize, corner)
        }
        i == head -> {
          if (theme.a.glow) {
            val a = 0.2f + 0.15f * level * (0.5f + 0.5f * sin(time * 5f))
            drawRoundRect(
              theme.accent.copy(alpha = a), Offset(topLeft.x - halo * 1.5f, topLeft.y - halo * 1.5f),
              Size(w + halo * 3, h + halo * 3), CornerRadius(min(w, h) / 2 + halo * 1.5f),
            )
          }
          drawRoundRect(TrackRest, topLeft, segSize, corner)
          clipRect(left = topLeft.x, right = topLeft.x + w * localT) {
            drawRoundRect(brush, topLeft, segSize, corner)
          }
        }
        else -> drawRoundRect(TrackRest, topLeft, segSize, corner)
      }
    }
  }
}

// ---------- Volumen ----------

/** Barra de volumen del reproductor, a juego con el estilo de la barra de progreso. */
@Composable
internal fun VolumeBar(controller: MediaController) {
  val theme = LocalPlayerTheme.current
  var maxVol by remember(controller) { mutableIntStateOf(controller.playbackInfo?.maxVolume ?: 0) }
  var vol by remember(controller) { mutableIntStateOf(controller.playbackInfo?.currentVolume ?: 0) }
  var playing by remember(controller) { mutableStateOf(controller.playbackState?.state == PlaybackState.STATE_PLAYING) }
  LaunchedEffect(controller) {
    while (true) {
      controller.playbackInfo?.let { maxVol = it.maxVolume; vol = it.currentVolume }
      playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
      delay(500)
    }
  }
  val style = theme.a.seekBar
  val time = rememberClock(playing && style == Appearance.SeekBarStyle.SINE)
  val amp by animateFloatAsState(if (playing) 1f else 0.35f, tween(theme.ms(600)), label = "volAmp")
  val target = if (maxVol > 0) (vol.toFloat() / maxVol).coerceIn(0f, 1f) else 0f
  val f by animateFloatAsState(target, tween(theme.ms(160)), label = "volFraction")
  if (maxVol <= 0) return

  // Fija el volumen según la fracción tocada; solo llama al sistema si cambia.
  fun setFromFraction(fraction: Float) {
    val m = maxVol
    if (m <= 0) return
    val v = Math.round(fraction.coerceIn(0f, 1f) * m)
    if (v != vol) {
      vol = v
      controller.setVolumeTo(v, 0)
    }
  }

  Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
    Canvas(Modifier.size(16.dp)) { drawSpeaker(Muted) }
    Spacer(Modifier.size(12.dp))
    Canvas(
      Modifier
        .weight(1f)
        .height(32.dp)
        .pointerInput(controller) {
          detectTapGestures { setFromFraction(it.x / size.width.coerceAtLeast(1)) }
        }
        .pointerInput(controller) {
          detectHorizontalDragGestures(
            onDragStart = { setFromFraction(it.x / size.width.coerceAtLeast(1)) },
            onHorizontalDrag = { change, _ ->
              change.consume()
              setFromFraction(change.position.x / size.width.coerceAtLeast(1))
            },
          )
        }
    ) {
      drawVolumeTrack(style, f, theme, time, amp)
    }
    Spacer(Modifier.size(12.dp))
    Canvas(Modifier.size(22.dp)) {
      val s = size.width
      scale(0.72f, pivot = Offset(0f, size.height / 2)) { drawSpeaker(Muted) }
      drawArc(
        Muted, -50f, 100f, false, Offset(s * 0.28f, s * 0.2f), Size(s * 0.6f, s * 0.6f),
        style = Stroke(width = s * 0.09f, cap = StrokeCap.Round),
      )
    }
  }
}

/** Dibuja la pista de volumen con el aspecto de la barra de progreso elegida. */
private fun DrawScope.drawVolumeTrack(style: Appearance.SeekBarStyle, f: Float, theme: PlayerTheme, time: Float, amp: Float) {
  val inset = 8.dp.toPx()
  val cy = size.height / 2
  val left = inset
  val right = size.width - inset
  val x = left + (right - left) * f.coerceIn(0f, 1f)
  val k = theme.a.seekThickness.factor
  when (style) {
    Appearance.SeekBarStyle.ONE_UI_WAVES, Appearance.SeekBarStyle.LINE -> {
      val track = 4.dp.toPx() * k
      val thumbR = if (style == Appearance.SeekBarStyle.LINE) 6.dp.toPx() else 7.dp.toPx()
      drawLine(TrackRest, Offset(x, cy), Offset(right, cy), track, StrokeCap.Round)
      drawLine(theme.accent, Offset(left, cy), Offset(x, cy), track, StrokeCap.Round)
      if (theme.a.glow) drawCircle(theme.accent.copy(alpha = 0.3f), radius = thumbR + 4.dp.toPx(), center = Offset(x, cy))
      drawCircle(Color.White, radius = thumbR, center = Offset(x, cy))
      if (style == Appearance.SeekBarStyle.ONE_UI_WAVES) {
        drawCircle(theme.accent, radius = thumbR - 2.dp.toPx(), center = Offset(x, cy))
      }
    }
    Appearance.SeekBarStyle.SINE -> {
      val stroke = 3.dp.toPx() * k
      val gap = 4.dp.toPx()
      val end = x - gap
      if (end > left) {
        val path = seekWavePath(left, end, cy, 2.5.dp.toPx() * amp, 18.dp.toPx(), time * SeekTau * 0.6f)
        if (theme.a.glow) drawPath(path, theme.accent.copy(alpha = 0.22f), style = Stroke(width = stroke * 3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, theme.accent, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
      }
      if (x + gap < right) drawLine(TrackRest, Offset(x + gap, cy), Offset(right, cy), stroke, StrokeCap.Round)
      val tw = 3.dp.toPx()
      val th = 14.dp.toPx()
      if (theme.a.glow) {
        drawRoundRect(theme.accent.copy(alpha = 0.3f), Offset(x - tw * 1.5f, cy - th / 2 - 2.dp.toPx()), Size(tw * 3f, th + 4.dp.toPx()), CornerRadius(tw * 1.5f))
      }
      drawRoundRect(lerp(theme.accent, Color.White, 0.3f), Offset(x - tw / 2, cy - th / 2), Size(tw, th), CornerRadius(tw / 2))
    }
    Appearance.SeekBarStyle.BARS -> {
      // Barritas que crecen hacia la derecha, como el icono de volumen
      val barW = 2.5.dp.toPx()
      val step = 5.dp.toPx()
      val n = max(6, ((right - left + step - barW) / step).toInt())
      val maxH = 20.dp.toPx() * k
      val minH = 4.dp.toPx() * k
      val bottom = cy + maxH / 2
      val heights = FloatArray(n) { i -> minH + (maxH - minH) * (i.toFloat() / (n - 1)) }
      for (i in 0 until n) {
        drawRoundRect(TrackRest, Offset(left + i * step, bottom - heights[i]), Size(barW, heights[i]), CornerRadius(barW / 2))
      }
      clipRect(right = x) {
        val brush = Brush.verticalGradient(listOf(theme.waves.first(), theme.accent), startY = bottom - maxH, endY = bottom)
        for (i in 0 until n) {
          val bx = left + i * step
          if (bx > x) break
          if (theme.a.glow) {
            val halo = 1.5.dp.toPx()
            drawRoundRect(
              theme.accent.copy(alpha = 0.2f), Offset(bx - halo, bottom - heights[i] - halo), Size(barW + halo * 2, heights[i] + halo * 2),
              CornerRadius(barW / 2 + halo),
            )
          }
          drawRoundRect(brush, Offset(bx, bottom - heights[i]), Size(barW, heights[i]), CornerRadius(barW / 2))
        }
      }
    }
    Appearance.SeekBarStyle.DOTS -> {
      val step = 10.dp.toPx()
      val n = max(5, ((right - left) / step).toInt() + 1)
      val spacing = (right - left) / (n - 1)
      val r = 2.4.dp.toPx() * k
      val head = Math.round((x - left) / spacing).coerceIn(0, n - 1)
      for (i in 0 until n) {
        val cx = left + spacing * i
        when {
          i < head -> drawCircle(lerp(theme.waves.first(), theme.accent, if (head > 0) i.toFloat() / head else 1f), radius = r, center = Offset(cx, cy))
          i > head -> drawCircle(TrackRest, radius = r * 0.85f, center = Offset(cx, cy))
        }
      }
      val hx = left + spacing * head
      val hr = 4.5.dp.toPx() * k
      if (theme.a.glow) drawCircle(theme.accent.copy(alpha = 0.25f), radius = hr * 2f, center = Offset(hx, cy))
      drawCircle(theme.accent, radius = hr, center = Offset(hx, cy))
      drawCircle(Color.White.copy(alpha = 0.9f), radius = hr * 0.4f, center = Offset(hx, cy))
    }
    Appearance.SeekBarStyle.PILL -> {
      val h = 10.dp.toPx() * k
      val top = cy - h / 2
      val corner = CornerRadius(h / 2)
      if (theme.a.glow && x > left) {
        val halo = 3.dp.toPx() * k
        drawRoundRect(
          theme.accent.copy(alpha = 0.18f), Offset(left, top - halo), Size(max(x - left, h), h + halo * 2),
          CornerRadius(h / 2 + halo),
        )
      }
      drawRoundRect(TrackRest, Offset(left, top), Size(right - left, h), corner)
      val pill = Path().apply { addRoundRect(RoundRect(left, top, right, top + h, corner)) }
      clipPath(pill) {
        clipRect(right = x) {
          drawRect(
            Brush.horizontalGradient(listOf(theme.waves.first(), theme.accent), startX = left, endX = max(x, left + 1f)),
            Offset(left, top), Size(x - left, h),
          )
        }
      }
    }
    Appearance.SeekBarStyle.SEGMENTS -> {
      val n = 16
      val gap = 3.dp.toPx()
      val segW = ((right - left - gap * (n - 1)) / n).coerceAtLeast(1f)
      val segH = 7.dp.toPx() * k
      val filled = f.coerceIn(0f, 1f) * n
      val brush = Brush.horizontalGradient(listOf(theme.waves.first(), theme.accent, theme.waves.last()), startX = left, endX = right)
      val corner = CornerRadius(min(segW, segH) / 2)
      for (i in 0 until n) {
        val topLeft = Offset(left + i * (segW + gap), cy - segH / 2)
        val segSize = Size(segW, segH)
        val part = (filled - i).coerceIn(0f, 1f)
        if (part < 1f) drawRoundRect(TrackRest, topLeft, segSize, corner)
        if (part > 0f) {
          if (theme.a.glow && part >= 1f) {
            val halo = 1.5.dp.toPx() * k
            drawRoundRect(
              theme.accent.copy(alpha = 0.18f), Offset(topLeft.x - halo, topLeft.y - halo), Size(segW + halo * 2, segH + halo * 2),
              CornerRadius(min(segW, segH) / 2 + halo),
            )
          }
          clipRect(left = topLeft.x, right = topLeft.x + segW * part) {
            drawRoundRect(brush, topLeft, segSize, corner)
          }
        }
      }
    }
  }
}

// ---------- Ayudantes ----------

/**
 * Onda sinusoidal entre `x0` y `x1` alrededor de `cy`, que se estrecha a cero en ambos extremos
 * para unirse sin saltos con la línea plana y con el pulgar.
 */
private fun seekWavePath(x0: Float, x1: Float, cy: Float, amplitude: Float, lambda: Float, phase: Float): Path {
  val taperLen = lambda * 0.5f
  return Path().apply {
    moveTo(x0, cy)
    var px = x0
    while (px < x1) {
      val taper = smooth((px - x0) / taperLen) * smooth((x1 - px) / taperLen)
      lineTo(px, cy + amplitude * taper * sin(SeekTau * (px - x0) / lambda - phase))
      px += 2f
    }
    lineTo(x1, cy)
  }
}

/** Número pseudoaleatorio estable (0–1) por índice, para que cada barra tenga su altura. */
private fun seekHash(i: Int): Float {
  val s = sin(i * 12.9898f + 1.3f) * 43758.547f
  return s - floor(s)
}

/**
 * Apunta en `state` si hay un dedo apoyado en la barra, sin consumir el gesto (lo siguen
 * gestionando `seekInput`). Sirve para agrandar el pulgar mientras se arrastra.
 */
private fun Modifier.seekPressWatch(state: MutableState<Boolean>): Modifier = pointerInput(state) {
  awaitPointerEventScope {
    while (true) {
      val event = awaitPointerEvent(PointerEventPass.Initial)
      val down = event.changes.any { it.pressed }
      if (state.value != down) state.value = down
    }
  }
}
