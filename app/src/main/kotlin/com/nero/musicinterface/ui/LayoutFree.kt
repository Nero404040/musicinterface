package com.nero.musicinterface.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nero.musicinterface.Appearance
import com.nero.musicinterface.FreeDefaults
import com.nero.musicinterface.tr
import kotlin.math.roundToInt

/**
 * Diseño FREE: cada pieza en la posición de theme.a.free (centro en x·ancho, y·alto), solo las
 * que se ven. Ocupa todo el sitio que le dé su padre.
 */
@Composable
internal fun FreeLayout(p: Playback, art: ImageBitmap?) {
  val a = LocalPlayerTheme.current.a
  BoxWithConstraints(Modifier.fillMaxSize()) {
    val wPx = constraints.maxWidth
    val hPx = if (constraints.hasBoundedHeight) constraints.maxHeight else wPx * 2
    val full = maxWidth
    Appearance.Element.entries.forEach { e ->
      val visible = a.isFreeVisible(e) && !(e == Appearance.Element.EXTRAS_ROW && p.extras.size <= 2)
      if (visible) {
        key(e) {
          val pl = (a.free[e] ?: FreeDefaults[e] ?: Appearance.Placement(0.5f, 0.5f, 0.5f)).clamped()
          Box(
            Modifier.freeCenteredAt({ Offset(pl.x * wPx, pl.y * hPx) }, freeMeasureWidthPx(e, pl.width, wPx)),
            contentAlignment = Alignment.Center,
          ) {
            FreePiece(e, p, art, pl, full * pl.width)
          }
        }
      }
    }
  }
}

/** Piezas que son botones: su tamaño sale de `scale`; el ancho no las encoge. */
internal val Appearance.Element.isFreeButton: Boolean
  get() = this == Appearance.Element.PREV || this == Appearance.Element.PLAY || this == Appearance.Element.NEXT ||
    this == Appearance.Element.EXTRA1 || this == Appearance.Element.EXTRA2

/** ¿Se dibuja la pieza en el diseño FREE? (no oculta y con su interruptor general encendido). */
internal fun Appearance.isFreeVisible(e: Appearance.Element): Boolean = isShown(e) && when (e) {
  Appearance.Element.HEADER -> showHeader
  Appearance.Element.TIMES -> showTimes
  Appearance.Element.EXTRAS_ROW -> showExtras
  Appearance.Element.VOLUME -> showVolume
  else -> true
}

/** Ancho máximo (px) con el que se mide una pieza: el suyo, o todo el ancho si es un botón. */
internal fun freeMeasureWidthPx(e: Appearance.Element, widthFraction: Float, parentWidthPx: Int): Int =
  if (e.isFreeButton) parentWidthPx else (widthFraction * parentWidthPx).roundToInt().coerceAtLeast(1)

/**
 * Mide el contenido con como mucho `maxWidthPx` de ancho y lo coloca con su centro en `center()`
 * (px, relativo al padre). Ocupa todo el padre; el contenido se dibuja solo en su sitio.
 * `center` se lee al colocar: si lee estado animado, solo se recoloca, no se recompone.
 */
internal fun Modifier.freeCenteredAt(center: () -> Offset, maxWidthPx: Int): Modifier = layout { measurable, constraints ->
  val maxH = if (constraints.hasBoundedHeight) constraints.maxHeight else Constraints.Infinity
  val placeable = measurable.measure(Constraints(minWidth = 0, maxWidth = maxWidthPx.coerceAtLeast(0), minHeight = 0, maxHeight = maxH))
  val w = if (constraints.hasBoundedWidth) constraints.maxWidth else placeable.width
  val h = if (constraints.hasBoundedHeight) constraints.maxHeight else placeable.height
  layout(w, h) {
    val c = center()
    placeable.place((c.x - placeable.width / 2f).roundToInt(), (c.y - placeable.height / 2f).roundToInt())
  }
}

/** Escala el contenido (medido a su tamaño natural) y ocupa el tamaño ya escalado. */
private fun Modifier.freeScaled(s: Float): Modifier = layout { measurable, _ ->
  val placeable = measurable.measure(Constraints())
  val w = (placeable.width * s).roundToInt()
  val h = (placeable.height * s).roundToInt()
  layout(w, h) {
    placeable.placeWithLayer((w - placeable.width) / 2, (h - placeable.height) / 2) {
      scaleX = s
      scaleY = s
    }
  }
}

/**
 * Una pieza del diseño FREE, tal cual se ve en el reproductor (sin colocar: lo coloca quien la
 * llama). `width` = ancho de la pieza; `placement.scale` agranda botones y texto. La usa también
 * el editor para dibujar exactamente lo mismo.
 */
@Composable
internal fun FreePiece(e: Appearance.Element, p: Playback, art: ImageBitmap?, placement: Appearance.Placement, width: Dp) {
  val theme = LocalPlayerTheme.current
  val s = placement.scale
  val m = Modifier.width(width)
  val overflow = if (theme.a.marquee) TextOverflow.Clip else TextOverflow.Ellipsis
  when (e) {
    Appearance.Element.HEADER -> Box(m) { OutputHeader(p.controller) }
    Appearance.Element.COVER -> Box(
      m.aspectRatio(1f).swipeToSkip(p).coverMotion(p.playing).clip(theme.shape).background(Color(0xFF1C1C24))
    ) {
      Cover(art, p, Modifier.fillMaxSize())
    }
    Appearance.Element.TITLE -> SongSwitch(p.title, m) { t ->
      Text(
        t, style = theme.titleStyle, fontSize = theme.title(24.sp) * s, fontWeight = theme.titleWeight, fontFamily = theme.fontFamily,
        textAlign = theme.textAlign, maxLines = 1, overflow = overflow, modifier = Modifier.fillMaxWidth().titleMarquee(),
      )
    }
    Appearance.Element.ARTIST -> SongSwitch(p.artist, m) { t ->
      Text(
        t, color = Muted, fontSize = theme.title(16.sp) * s, fontFamily = theme.fontFamily,
        textAlign = theme.textAlign, maxLines = 1, overflow = overflow, modifier = Modifier.fillMaxWidth().titleMarquee(),
      )
    }
    Appearance.Element.PROGRESS -> Box(m) { SeekBar(p) }
    Appearance.Element.TIMES -> Row(m.padding(horizontal = 2.dp)) {
      val elapsed = (p.fraction * p.duration).toLong()
      Text(formatTime(elapsed), color = Muted, fontSize = 14.sp * s, fontFamily = theme.fontFamily)
      Spacer(Modifier.weight(1f))
      Text(
        if (theme.a.showRemaining) "−" + formatTime(p.duration - elapsed) else formatTime(p.duration),
        color = Muted, fontSize = 14.sp * s, fontFamily = theme.fontFamily,
      )
    }
    Appearance.Element.PREV -> PrevButton(p, theme.button(62.dp) * s)
    Appearance.Element.PLAY -> PlayButton(p, theme.button(62.dp) * s)
    Appearance.Element.NEXT -> NextButton(p, theme.button(62.dp) * s)
    Appearance.Element.EXTRA1 -> Box(Modifier.freeScaled(s)) { ExtraButton(p, 0) }
    Appearance.Element.EXTRA2 -> Box(Modifier.freeScaled(s)) { ExtraButton(p, 1) }
    Appearance.Element.EXTRAS_ROW -> Box(Modifier.freeScaled(s)) {
      Row(Modifier.clip(CircleShape).background(Glass).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        p.extras.drop(2).forEach { CustomActionButton(p.controller, it) }
      }
    }
    Appearance.Element.VOLUME -> Box(m) { VolumeBar(p.controller) }
  }
}

/**
 * Lo mismo que FreePiece pero sin música (para el editor cuando YT Music no está abierto): un
 * ejemplo con el mismo tamaño y estilo, que no hace nada al tocarlo.
 */
@Composable
internal fun FreePlaceholder(e: Appearance.Element, placement: Appearance.Placement, width: Dp) {
  val theme = LocalPlayerTheme.current
  val s = placement.scale
  val m = Modifier.width(width)
  when (e) {
    Appearance.Element.HEADER -> Row(m, verticalAlignment = Alignment.CenterVertically) {
      Text(
        tr("Este teléfono", "This phone"), color = Color.White.copy(0.92f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
        fontFamily = theme.fontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
      )
      Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(24.dp)) { drawOutput(Color.White) }
      }
    }
    Appearance.Element.COVER -> Box(
      m.aspectRatio(1f).clip(theme.shape)
        .background(Brush.linearGradient(listOf(theme.accent, theme.waves.firstOrNull() ?: theme.accent, Color(0xFF1C1C24)))),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(Modifier.fillMaxSize(0.26f)) { drawPlayerBadge(Color.White.copy(alpha = 0.75f)) }
    }
    Appearance.Element.TITLE -> Text(
      tr("Título de la canción", "Song title"), style = theme.titleStyle, fontSize = theme.title(24.sp) * s, fontWeight = theme.titleWeight,
      fontFamily = theme.fontFamily, textAlign = theme.textAlign, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = m,
    )
    Appearance.Element.ARTIST -> Text(
      tr("Artista", "Artist"), color = Muted, fontSize = theme.title(16.sp) * s, fontFamily = theme.fontFamily,
      textAlign = theme.textAlign, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = m,
    )
    Appearance.Element.PROGRESS -> Canvas(m.height(44.dp)) {
      val track = 5.dp.toPx()
      val thumbR = 9.dp.toPx()
      val cy = size.height - thumbR - 2.dp.toPx()
      val x = (size.width * 0.38f).coerceAtLeast(thumbR)
      drawLine(theme.accent, Offset(track / 2, cy), Offset(x, cy), track, StrokeCap.Round)
      val restStart = x + thumbR + 4.dp.toPx() + track / 2
      if (restStart < size.width - track / 2) {
        drawLine(TrackRest, Offset(restStart, cy), Offset(size.width - track / 2, cy), track, StrokeCap.Round)
      }
      drawCircle(Color.White, radius = thumbR, center = Offset(x, cy))
      drawCircle(theme.accent, radius = thumbR - 2.2.dp.toPx(), center = Offset(x, cy))
    }
    Appearance.Element.TIMES -> Row(m.padding(horizontal = 2.dp)) {
      Text("01:24", color = Muted, fontSize = 14.sp * s, fontFamily = theme.fontFamily)
      Spacer(Modifier.weight(1f))
      Text(if (theme.a.showRemaining) "−02:18" else "03:42", color = Muted, fontSize = 14.sp * s, fontFamily = theme.fontFamily)
    }
    Appearance.Element.PREV -> PlaceholderTransport(theme.button(62.dp) * s, emphasized = false) { c -> drawSkip(c, forward = false) }
    Appearance.Element.PLAY -> PlaceholderTransport(theme.button(62.dp) * s, emphasized = true) { c -> drawPause(c) }
    Appearance.Element.NEXT -> PlaceholderTransport(theme.button(62.dp) * s, emphasized = false) { c -> drawSkip(c, forward = true) }
    Appearance.Element.EXTRA1 -> Box(Modifier.freeScaled(s)) { PlaceholderExtra { drawFreeHeart(Color.White) } }
    Appearance.Element.EXTRA2 -> Box(Modifier.freeScaled(s)) { PlaceholderExtra { drawFreeShuffle(Color.White) } }
    Appearance.Element.EXTRAS_ROW -> Box(Modifier.freeScaled(s)) {
      Row(Modifier.clip(CircleShape).background(Glass).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(3) {
          Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.75f)))
          }
        }
      }
    }
    Appearance.Element.VOLUME -> Row(m.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
      Canvas(Modifier.size(16.dp)) { drawSpeaker(Muted) }
      Spacer(Modifier.size(12.dp))
      Canvas(Modifier.weight(1f).height(32.dp)) {
        val cy = size.height / 2
        val t = 4.dp.toPx()
        val x = size.width * 0.6f
        drawLine(TrackRest, Offset(t / 2, cy), Offset(size.width - t / 2, cy), t, StrokeCap.Round)
        drawLine(theme.accent, Offset(t / 2, cy), Offset(x, cy), t, StrokeCap.Round)
        drawCircle(Color.White, radius = 7.dp.toPx(), center = Offset(x, cy))
      }
      Spacer(Modifier.size(12.dp))
      Canvas(Modifier.size(22.dp)) { drawSpeaker(Muted) }
    }
  }
}

@Composable
private fun PlaceholderTransport(size: Dp, emphasized: Boolean, icon: DrawScope.(Color) -> Unit) {
  PlayerButton(size = size, onClick = {}, emphasized = emphasized) {
    val c = buttonIconColor(emphasized)
    Canvas(Modifier.size(size * 0.32f)) { icon(c) }
  }
}

@Composable
private fun PlaceholderExtra(icon: DrawScope.() -> Unit) {
  Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
    Canvas(Modifier.size(22.dp)) { icon() }
  }
}

/** Corazón de contorno («Me gusta») para los ejemplos sin música. */
private fun DrawScope.drawFreeHeart(c: Color) {
  val w = size.width
  val h = size.height
  val path = Path().apply {
    moveTo(w * 0.5f, h * 0.88f)
    cubicTo(w * 0.1f, h * 0.6f, w * 0.0f, h * 0.35f, w * 0.18f, h * 0.18f)
    cubicTo(w * 0.32f, h * 0.05f, w * 0.46f, h * 0.12f, w * 0.5f, h * 0.27f)
    cubicTo(w * 0.54f, h * 0.12f, w * 0.68f, h * 0.05f, w * 0.82f, h * 0.18f)
    cubicTo(w * 1.0f, h * 0.35f, w * 0.9f, h * 0.6f, w * 0.5f, h * 0.88f)
    close()
  }
  drawPath(path, c, style = Stroke(width = w * 0.09f))
}

/** Dos flechas cruzadas («aleatorio») para los ejemplos sin música. */
private fun DrawScope.drawFreeShuffle(c: Color) {
  val w = size.width
  val h = size.height
  val sw = w * 0.09f
  drawLine(c, Offset(w * 0.08f, h * 0.25f), Offset(w * 0.85f, h * 0.75f), sw, StrokeCap.Round)
  drawLine(c, Offset(w * 0.08f, h * 0.75f), Offset(w * 0.85f, h * 0.25f), sw, StrokeCap.Round)
  drawLine(c, Offset(w * 0.85f, h * 0.25f), Offset(w * 0.66f, h * 0.22f), sw, StrokeCap.Round)
  drawLine(c, Offset(w * 0.85f, h * 0.25f), Offset(w * 0.8f, h * 0.43f), sw, StrokeCap.Round)
  drawLine(c, Offset(w * 0.85f, h * 0.75f), Offset(w * 0.66f, h * 0.78f), sw, StrokeCap.Round)
  drawLine(c, Offset(w * 0.85f, h * 0.75f), Offset(w * 0.8f, h * 0.57f), sw, StrokeCap.Round)
}
