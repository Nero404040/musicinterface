package com.nero.musicinterface.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// ---------- Diseño: casete ----------

/** Proporción de la carcasa (ancho / alto). */
private const val CassetteRatio = 1.6f

/** Radios en fracción del alto de la carcasa: núcleo de la bobina y bobina llena. */
private const val CoreRadius = 0.085f
private const val FullRadius = 0.235f
private const val HubRadius = 0.075f

private val TapeBrown = Color(0xFF3B2A20)
private val TapeRing = Color(0xFF4C382B)
private val HubColor = Color(0xFFE6E2DA)
private val HoleColor = Color(0xFF0A0A0D)

/**
 * Casete retro dibujado a mano: carcasa oscura, etiqueta con la carátula y el título, ventana con
 * dos bobinas que giran mientras suena. La cinta pasa de la bobina izquierda a la derecha según
 * avanza la canción, y la bobina más llena gira más despacio (misma velocidad de cinta).
 */
@Composable
internal fun CassetteLayout(p: Playback, art: ImageBitmap?) {
  val theme = LocalPlayerTheme.current
  val fraction by animateFloatAsState(p.fraction.coerceIn(0f, 1f), tween(theme.ms(300)), label = "tape")
  val leftR = tapeRadius(1f - fraction)
  val rightR = tapeRadius(fraction)
  val leftAngle = rememberSpin(p.playing, reelSpeed(leftR))
  val rightAngle = rememberSpin(p.playing, reelSpeed(rightR))

  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    OutputHeader(p.controller)
    Spacer(Modifier.height(16.dp))
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(CassetteRatio).swipeToSkip(p).coverMotion(p.playing)) {
      val w = maxWidth
      val h = maxHeight
      val shellCorner = theme.corner.coerceAtMost(h * 0.1f)
      val shellShape = RoundedCornerShape(shellCorner)
      val labelCorner = (shellCorner * 0.5f).coerceAtLeast(4.dp)
      Box(Modifier.fillMaxSize().shadow(20.dp, shellShape).clip(shellShape)) {
        Canvas(Modifier.fillMaxSize()) { drawCassetteShell(shellCorner.toPx(), theme.accent) }

        // Etiqueta: la carátula hace de pegatina, con el título escrito encima
        Box(
          Modifier.offset(x = w * 0.06f, y = h * 0.07f).size(w * 0.88f, h * 0.58f)
            .clip(RoundedCornerShape(labelCorner)).background(Color(0xFF1C1C24))
        ) {
          Cover(art, p, Modifier.fillMaxSize())
          Box(
            Modifier.fillMaxSize().background(
              Brush.verticalGradient(0f to Color.Black.copy(0.6f), 0.35f to Color.Black.copy(0.15f), 1f to Color.Black.copy(0.4f))
            )
          )
          Row(Modifier.fillMaxWidth().height(h * 0.2f).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("A", color = theme.accent, fontSize = theme.title(17.sp), fontWeight = FontWeight.Black, fontFamily = theme.fontFamily)
            Spacer(Modifier.size(10.dp))
            Text(
              p.title, color = Color.White, fontSize = theme.title(15.sp), fontWeight = FontWeight.SemiBold, fontFamily = theme.fontFamily,
              maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            if (p.duration > 0) {
              Spacer(Modifier.size(8.dp))
              Text(formatTime(p.duration), color = Color.White.copy(0.75f), fontSize = 12.sp, fontFamily = theme.fontFamily)
            }
          }
        }

        Canvas(Modifier.fillMaxSize()) {
          drawCassetteFront(leftR, rightR, leftAngle, rightAngle, theme.accent, theme.waves)
        }
      }
    }
    Spacer(Modifier.height(22.dp))
    TitleBlock(p)
    Spacer(Modifier.height(10.dp))
    ProgressBlock(p)
    Spacer(Modifier.height(16.dp))
    ControlsRow(p)
  }
}

/** Radio de la bobina (fracción del alto) con `amount` de la cinta enrollada: el área es proporcional. */
private fun tapeRadius(amount: Float): Float =
  sqrt(CoreRadius * CoreRadius + (FullRadius * FullRadius - CoreRadius * CoreRadius) * amount.coerceIn(0f, 1f))

/** Grados por segundo de una bobina de radio `r`; redondeado para no reiniciar el giro a cada momento. */
private fun reelSpeed(r: Float): Float = ((90f * FullRadius / r) / 15f).roundToInt() * 15f

/** Carcasa: degradado oscuro, borde fino, franjas de acento en los laterales y estrías de agarre. */
private fun DrawScope.drawCassetteShell(cornerPx: Float, accent: Color) {
  val w = size.width
  val h = size.height
  drawRect(Brush.verticalGradient(listOf(Color(0xFF25252C), Color(0xFF131317))))
  val sw = 1.5.dp.toPx()
  drawRoundRect(
    Color.White.copy(0.09f), Offset(sw / 2, sw / 2), Size(w - sw, h - sw),
    CornerRadius((cornerPx - sw / 2).coerceAtLeast(0f)), style = Stroke(sw),
  )
  // Franjas de acento a los lados, bajo la etiqueta
  drawRect(accent.copy(0.9f), Offset(0f, h * 0.70f), Size(w * 0.16f, h * 0.022f))
  drawRect(accent.copy(0.9f), Offset(w * 0.84f, h * 0.70f), Size(w * 0.16f, h * 0.022f))
  // Estrías de agarre
  val ridge = Color.White.copy(0.07f)
  for (i in 0 until 4) {
    val y = h * (0.78f + i * 0.04f)
    drawLine(ridge, Offset(w * 0.07f, y), Offset(w * 0.15f, y), 1.5.dp.toPx(), StrokeCap.Round)
    drawLine(ridge, Offset(w * 0.85f, y), Offset(w * 0.93f, y), 1.5.dp.toPx(), StrokeCap.Round)
  }
}

/** Lo que va encima de la etiqueta: franjas, ventana con bobinas, zona del cabezal y tornillos. */
private fun DrawScope.drawCassetteFront(
  leftR: Float, rightR: Float, leftAngle: Float, rightAngle: Float, accent: Color, waves: List<Color>,
) {
  val w = size.width
  val h = size.height

  // Franjas de color al pie de la etiqueta
  val stripes = listOf(accent, waves.getOrElse(0) { accent }, waves.getOrElse(2) { accent })
  stripes.forEachIndexed { i, c ->
    drawRect(c.copy(alpha = 0.9f), Offset(w * 0.08f, h * (0.575f + i * 0.025f)), Size(w * 0.84f, h * 0.016f))
  }

  // Ventana
  val win = Rect(w * 0.22f, h * 0.29f, w * 0.78f, h * 0.55f)
  val winR = CornerRadius(win.height / 2f)
  drawRoundRect(Color(0xE60C0C10), win.topLeft, win.size, winR)
  val lc = Offset(w * 0.345f, h * 0.42f)
  val rc = Offset(w * 0.655f, h * 0.42f)
  val winPath = Path().apply { addRoundRect(RoundRect(win, winR)) }
  clipPath(winPath) {
    drawTapePack(lc, leftR * h, HubRadius * h)
    drawTapePack(rc, rightR * h, HubRadius * h)
    // Reflejo del plástico
    val glare = Path().apply {
      moveTo(win.left + win.width * 0.18f, win.top); lineTo(win.left + win.width * 0.30f, win.top)
      lineTo(win.left + win.width * 0.16f, win.bottom); lineTo(win.left + win.width * 0.04f, win.bottom); close()
    }
    drawPath(glare, Color.White.copy(0.07f))
  }
  drawRoundRect(Color.White.copy(0.22f), win.topLeft, win.size, winR, style = Stroke(1.2.dp.toPx()))
  drawHub(lc, HubRadius * h, leftAngle)
  drawHub(rc, HubRadius * h, rightAngle)

  // Zona del cabezal (trapecio inferior) con la cinta a la vista
  val head = Path().apply {
    moveTo(w * 0.19f, h); lineTo(w * 0.25f, h * 0.77f); lineTo(w * 0.75f, h * 0.77f); lineTo(w * 0.81f, h); close()
  }
  drawPath(head, Color(0xFF202027))
  drawPath(head, Color.White.copy(0.07f), style = Stroke(1.dp.toPx()))
  drawLine(TapeBrown, Offset(w * 0.215f, h * 0.955f), Offset(w * 0.785f, h * 0.955f), 2.5.dp.toPx())
  listOf(0.3f, 0.7f).forEach { drawCircle(HoleColor, h * 0.032f, Offset(w * it, h * 0.87f)) }
  listOf(0.43f, 0.57f).forEach {
    drawRoundRect(HoleColor, Offset(w * it - h * 0.02f, h * 0.85f), Size(h * 0.04f, h * 0.05f), CornerRadius(h * 0.01f))
  }

  // Tornillos
  val sr = h * 0.02f
  drawScrew(Offset(w * 0.03f, h * 0.045f), sr, 20f)
  drawScrew(Offset(w * 0.97f, h * 0.045f), sr, 65f)
  drawScrew(Offset(w * 0.03f, h * 0.955f), sr, 110f)
  drawScrew(Offset(w * 0.97f, h * 0.955f), sr, 35f)
  drawScrew(Offset(w * 0.5f, h * 0.855f), sr, 0f)
}

/** Cinta enrollada: disco marrón con unos anillos finos. */
private fun DrawScope.drawTapePack(c: Offset, r: Float, core: Float) {
  drawCircle(TapeBrown, r, c)
  val ring = 1.dp.toPx()
  for (k in 1..3) {
    val rr = core + (r - core) * k / 4f
    if (rr > core + ring) drawCircle(TapeRing, rr, c, style = Stroke(ring))
  }
  drawCircle(Color.Black.copy(0.25f), r, c, style = Stroke(ring))
}

/** Eje de la bobina: aro claro con dientes que giran con `angle`. */
private fun DrawScope.drawHub(c: Offset, r: Float, angle: Float) {
  drawCircle(HubColor, r, c)
  drawCircle(HoleColor, r * 0.62f, c)
  rotate(angle, c) {
    for (i in 0 until 6) {
      rotate(i * 60f, c) {
        drawRect(HubColor, Offset(c.x - r * 0.09f, c.y - r * 0.62f), Size(r * 0.18f, r * 0.22f))
      }
    }
    for (i in 0 until 3) {
      rotate(i * 120f + 30f, c) { drawCircle(Color(0xFF8F8B84), r * 0.08f, Offset(c.x, c.y - r * 0.82f)) }
    }
  }
}

/** Tornillo de cabeza en cruz, con un poco de volumen. */
private fun DrawScope.drawScrew(c: Offset, r: Float, tilt: Float) {
  drawCircle(
    Brush.radialGradient(listOf(Color(0xFFBDBDC6), Color(0xFF52525B)), center = c - Offset(r * 0.3f, r * 0.3f), radius = r * 1.4f),
    r, c,
  )
  val slot = Color(0xFF24242A)
  rotate(tilt, c) {
    drawLine(slot, Offset(c.x - r * 0.65f, c.y), Offset(c.x + r * 0.65f, c.y), r * 0.26f, StrokeCap.Round)
    drawLine(slot, Offset(c.x, c.y - r * 0.65f), Offset(c.x, c.y + r * 0.65f), r * 0.26f, StrokeCap.Round)
  }
}

// ---------- Diseño: anillo (portada redonda con progreso circular) ----------

private val RingStroke = 9.dp
private val RingMargin = 16.dp
private val RingCoverInset = 30.dp
private val RingThumb = 9.dp

/**
 * Portada redonda rodeada por un anillo de progreso: arco del acento con degradado, resto en gris
 * y pulgar con pulso mientras suena. Tocar o arrastrar sobre el anillo busca en la canción.
 */
@Composable
internal fun RingLayout(p: Playback, art: ImageBitmap?) {
  val theme = LocalPlayerTheme.current
  var dragging by remember { mutableStateOf(false) }
  val animated by animateFloatAsState(p.fraction.coerceIn(0f, 1f), tween(theme.ms(300)), label = "ring")
  val sweep = if (dragging) p.fraction.coerceIn(0f, 1f) else animated
  val level by animateFloatAsState(if (p.playing && theme.animate) 1f else 0f, tween(theme.ms(400)), label = "ringPulse")
  val time = rememberClock(p.playing)
  val drag by rememberUpdatedState(p.onDrag)
  val seek by rememberUpdatedState(p.onSeek)
  val canSeek = p.duration > 0

  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    OutputHeader(p.controller)
    Spacer(Modifier.height(14.dp))
    Box(
      Modifier.fillMaxWidth(0.9f).aspectRatio(1f).pointerInput(canSeek) {
        if (!canSeek) return@pointerInput
        awaitEachGesture {
          // Pase inicial: si el dedo cae en el anillo, el gesto es nuestro y la portada no se desliza.
          val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
          val c = Offset(size.width / 2f, size.height / 2f)
          val half = size.width / 2f
          val dist = (down.position - c).getDistance()
          if (dist < half - RingCoverInset.toPx() || dist > half + 8.dp.toPx()) return@awaitEachGesture
          down.consume()
          var last = ringFraction(down.position, c)
          dragging = true
          drag(last)
          try {
            while (true) {
              val event = awaitPointerEvent(PointerEventPass.Initial)
              val change = event.changes.firstOrNull { it.id == down.id } ?: break
              if (!change.pressed) { change.consume(); break }
              var f = ringFraction(change.position, c)
              // Sin saltar de final a principio al cruzar las 12
              if (abs(f - last) > 0.5f) f = if (last > 0.5f) 1f else 0f
              last = f
              drag(f)
              change.consume()
            }
          } finally {
            seek(last)
            dragging = false
          }
        }
      },
      contentAlignment = Alignment.Center,
    ) {
      Canvas(Modifier.fillMaxSize()) {
        val stroke = RingStroke.toPx()
        val r = size.minDimension / 2f - RingMargin.toPx()
        val c = center
        val topLeft = Offset(c.x - r, c.y - r)
        val arc = Size(r * 2f, r * 2f)
        drawCircle(TrackRest, r, c, style = Stroke(stroke))
        val f = sweep.coerceIn(0f, 1f)
        if (f > 0.001f) {
          val stop = f.coerceAtMost(0.999f)
          val brush = Brush.sweepGradient(0f to theme.accent, stop to theme.waves.first(), 1f to theme.accent, center = c)
          rotate(-90f, c) {
            drawArc(brush, 0f, 360f * f, false, topLeft, arc, style = Stroke(stroke, cap = StrokeCap.Round))
          }
        }
        // Pulgar
        val a = Math.toRadians(360.0 * f - 90.0)
        val t = Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
        val thumbR = RingThumb.toPx()
        val pulse = (0.5f + 0.5f * sin(time * 3.2f)) * level
        val phase = (time * 0.8f) % 1f
        if (theme.a.glow) {
          drawCircle(theme.accent.copy(alpha = 0.28f + 0.17f * pulse), thumbR + (5f + 5f * pulse).dp.toPx(), t)
        }
        if (level > 0f) {
          drawCircle(
            theme.accent.copy(alpha = 0.6f * (1f - phase) * level), thumbR + 12.dp.toPx() * phase, t,
            style = Stroke(2.dp.toPx()),
          )
        }
        drawCircle(Color.White, thumbR, t)
        drawCircle(theme.accent, thumbR - 2.2.dp.toPx(), t)
      }
      Box(
        Modifier.fillMaxSize().padding(RingCoverInset).swipeToSkip(p).coverMotion(p.playing)
          .shadow(18.dp, CircleShape).clip(CircleShape).background(Color(0xFF1C1C24))
      ) {
        Cover(art, p, Modifier.fillMaxSize())
      }
    }
    if (theme.a.showTimes) {
      Spacer(Modifier.height(8.dp))
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          formatTime((p.fraction * p.duration).toLong()), color = Color.White, fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold, fontFamily = theme.fontFamily,
        )
        Text("  /  ", color = Muted, fontSize = 15.sp, fontFamily = theme.fontFamily)
        Text(formatTime(p.duration), color = Muted, fontSize = 15.sp, fontFamily = theme.fontFamily)
      }
    }
    Spacer(Modifier.height(18.dp))
    TitleBlock(p)
    Spacer(Modifier.height(18.dp))
    ControlsRow(p)
  }
}

/** Fracción (0–1) del anillo bajo `pos`, empezando arriba y en el sentido de las agujas del reloj. */
private fun ringFraction(pos: Offset, c: Offset): Float {
  val deg = Math.toDegrees(atan2((pos.y - c.y).toDouble(), (pos.x - c.x).toDouble())).toFloat()
  return (((deg + 90f) % 360f + 360f) % 360f) / 360f
}
