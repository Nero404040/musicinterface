package com.nero.musicinterface.settings

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import com.nero.musicinterface.Appearance

// Colores de una «carátula» de mentira para los esquemas.
private val ArtA = Color(0xFFE2557A)
private val ArtB = Color(0xFF6C3FD8)
private val ArtBrushColors = listOf(ArtA, ArtB)

/** Acento que tendría el reproductor con esta apariencia (con AUTO, el de la carátula de mentira). */
internal fun previewAccent(a: Appearance): Color = when (a.accent) {
  Appearance.AccentMode.CUSTOM -> Color(a.accentColor)
  Appearance.AccentMode.WHITE -> Color.White
  Appearance.AccentMode.AUTO -> Color(0xFFFF7FA0)
}

/**
 * Esquema en miniatura del reproductor: fondo, forma del diseño, acento, alineación y esquinas.
 * Quien lo usa le da el tamaño y el recorte.
 */
@Composable
internal fun MiniPreview(a: Appearance, modifier: Modifier = Modifier) {
  val accent = previewAccent(a)
  Canvas(modifier) {
    drawBackgroundHint(a)
    drawLayoutHint(a, accent)
  }
}

private fun DrawScope.drawBackgroundHint(a: Appearance) {
  val w = size.width
  val h = size.height
  val dim = a.backgroundDim / 100f
  when (a.background) {
    Appearance.Background.BLUR_ART -> {
      drawRect(Brush.verticalGradient(listOf(ArtA.copy(alpha = 0.85f), ArtB.copy(alpha = 0.9f), Color(0xFF1A1030))))
      drawRect(Color.Black.copy(alpha = dim * 0.75f))
    }
    Appearance.Background.ART_DIM -> {
      drawRect(Brush.linearGradient(ArtBrushColors, Offset.Zero, Offset(w, h)))
      drawRect(Color.Black.copy(alpha = 0.35f + dim * 0.5f))
    }
    Appearance.Background.PALETTE_GRADIENT -> {
      drawRect(Brush.linearGradient(listOf(ArtA, ArtB, Color(0xFF14102A)), Offset.Zero, Offset(w * 0.4f, h)))
      drawRect(Color.Black.copy(alpha = dim * 0.6f))
    }
    Appearance.Background.AURORA -> {
      drawRect(Color(0xFF07070C))
      drawCircle(
        Brush.radialGradient(listOf(Color(0xAA2FE0A0), Color.Transparent), Offset(w * 0.2f, h * 0.25f), w * 0.8f),
        w * 0.8f, Offset(w * 0.2f, h * 0.25f),
      )
      drawCircle(
        Brush.radialGradient(listOf(Color(0xAA8A4DFF), Color.Transparent), Offset(w * 0.85f, h * 0.7f), w * 0.85f),
        w * 0.85f, Offset(w * 0.85f, h * 0.7f),
      )
      drawRect(Color.Black.copy(alpha = dim * 0.5f))
    }
    Appearance.Background.BLACK -> drawRect(Color.Black)
    Appearance.Background.MESH -> {
      drawRect(Color(0xFF120E22))
      listOf(
        Triple(ArtA, Offset(w * 0.15f, h * 0.15f), w * 0.9f),
        Triple(ArtB, Offset(w * 0.9f, h * 0.35f), w * 0.9f),
        Triple(Color(0xFF2FB8E0), Offset(w * 0.3f, h * 0.8f), w * 0.85f),
      ).forEach { (c, center, r) ->
        drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.75f), Color.Transparent), center, r), r, center)
      }
      drawRect(Color.Black.copy(alpha = dim * 0.5f))
    }
    Appearance.Background.STARS -> {
      drawRect(Brush.verticalGradient(listOf(Color(0xFF05050A), Color(0xFF14102A))))
      // Posiciones fijas para que el esquema no cambie en cada dibujado.
      StarSpots.forEach { (fx, fy, fr) -> drawCircle(Color.White.copy(alpha = 0.4f + fr * 0.5f), w * 0.006f * (1f + fr * 1.5f), Offset(w * fx, h * fy)) }
      drawRect(Color.Black.copy(alpha = dim * 0.3f))
    }
    Appearance.Background.WAVES -> {
      drawRect(Brush.verticalGradient(listOf(Color(0xFF0C0A1C), Color(0xFF1A1030))))
      listOf(0.62f to ArtB, 0.74f to ArtA, 0.86f to Color(0xFF8A4DFF)).forEach { (fy, c) ->
        val y = h * fy
        val amp = h * 0.03f
        val path = Path().apply {
          moveTo(0f, y)
          quadraticTo(w * 0.25f, y - amp, w * 0.5f, y)
          quadraticTo(w * 0.75f, y + amp, w, y)
          lineTo(w, h)
          lineTo(0f, h)
          close()
        }
        drawPath(path, c.copy(alpha = 0.45f))
      }
      drawRect(Color.Black.copy(alpha = dim * 0.4f))
    }
  }
  if (a.particles) {
    ParticleSpots.forEachIndexed { i, (fx, fy) ->
      drawCircle((if (i % 2 == 0) ArtA else ArtB).copy(alpha = 0.7f), w * 0.018f, Offset(w * fx, h * fy))
    }
  }
}

/** Estrellas del esquema: x, y (fracciones) y brillo (0–1). */
private val StarSpots = listOf(
  Triple(0.12f, 0.08f, 0.9f), Triple(0.35f, 0.15f, 0.3f), Triple(0.7f, 0.06f, 0.6f), Triple(0.88f, 0.2f, 0.2f),
  Triple(0.2f, 0.32f, 0.5f), Triple(0.55f, 0.27f, 1f), Triple(0.82f, 0.42f, 0.4f), Triple(0.08f, 0.55f, 0.7f),
  Triple(0.45f, 0.5f, 0.2f), Triple(0.65f, 0.62f, 0.8f), Triple(0.28f, 0.72f, 0.3f), Triple(0.9f, 0.7f, 0.6f),
  Triple(0.15f, 0.88f, 0.4f), Triple(0.52f, 0.85f, 0.9f), Triple(0.78f, 0.93f, 0.3f),
)

/** Partículas del esquema (x, y en fracciones). */
private val ParticleSpots = listOf(0.18f to 0.22f, 0.8f to 0.12f, 0.62f to 0.48f, 0.1f to 0.66f, 0.88f to 0.78f, 0.4f to 0.9f)

private fun DrawScope.corner(a: Appearance, base: Float): CornerRadius {
  val r = base * (a.cornerRadius / 48f)
  return CornerRadius(r, r)
}

private fun DrawScope.artBrush(topLeft: Offset, sz: Size) =
  Brush.linearGradient(ArtBrushColors, topLeft, Offset(topLeft.x + sz.width, topLeft.y + sz.height))

/** Título, artista, barra de progreso y botones a partir de [top]. */
private fun DrawScope.infoBlock(a: Appearance, accent: Color, top: Float, left: Float = size.width * 0.12f) {
  val w = size.width
  val h = size.height
  val center = a.textAlign == Appearance.TextAlignChoice.CENTER
  val tScale = a.titleSize.factor
  val titleW = w * 0.52f * tScale
  val artistW = w * 0.34f
  val titleH = h * 0.032f * tScale
  val artistH = h * 0.022f
  fun x(lw: Float) = if (center) (w - lw) / 2f else left
  drawRoundRect(Color.White.copy(alpha = 0.92f), Offset(x(titleW), top), Size(titleW, titleH), CornerRadius(titleH / 2))
  drawRoundRect(Color.White.copy(alpha = 0.5f), Offset(x(artistW), top + titleH + h * 0.018f), Size(artistW, artistH), CornerRadius(artistH / 2))
  // Barra de progreso.
  val barY = top + titleH + artistH + h * 0.06f
  val barW = w * 0.76f
  val barX = (w - barW) / 2f
  val barH = h * 0.012f
  drawRoundRect(Color.White.copy(alpha = 0.22f), Offset(barX, barY), Size(barW, barH), CornerRadius(barH / 2))
  drawRoundRect(accent, Offset(barX, barY), Size(barW * 0.45f, barH), CornerRadius(barH / 2))
  // Botones.
  val by = barY + h * 0.085f
  val s = a.buttonSize.factor
  val small = w * 0.045f * s
  val big = w * 0.07f * s
  val mainColor = when (a.buttons) {
    Appearance.ButtonStyle.FILLED_ACCENT -> accent
    else -> Color.White.copy(alpha = 0.9f)
  }
  drawCircle(Color.White.copy(alpha = 0.5f), small, Offset(w * 0.28f, by))
  drawCircle(mainColor, big, Offset(w * 0.5f, by))
  drawCircle(Color.White.copy(alpha = 0.5f), small, Offset(w * 0.72f, by))
}

private fun DrawScope.drawLayoutHint(a: Appearance, accent: Color) {
  val w = size.width
  val h = size.height
  if (a.glow && a.layout != Appearance.Layout.MINIMAL) {
    drawCircle(
      Brush.radialGradient(listOf(accent.copy(alpha = 0.35f), Color.Transparent), Offset(w / 2, h * 0.36f), w * 0.55f),
      w * 0.55f, Offset(w / 2, h * 0.36f),
    )
  }
  when (a.layout) {
    Appearance.Layout.ONE_UI -> {
      val cardTl = Offset(w * 0.08f, h * 0.12f)
      val cardSz = Size(w * 0.84f, h * 0.8f)
      drawRoundRect(Color.White.copy(alpha = 0.10f), cardTl, cardSz, corner(a, w * 0.14f))
      val side = w * 0.56f
      val tl = Offset((w - side) / 2, h * 0.17f)
      drawRoundRect(artBrush(tl, Size(side, side)), tl, Size(side, side), corner(a, w * 0.1f))
      infoBlock(a, accent, tl.y + side + h * 0.05f)
    }
    Appearance.Layout.DISC -> {
      val r = w * 0.27f
      val c = Offset(w / 2, h * 0.3f)
      drawCircle(Brush.linearGradient(ArtBrushColors, Offset(c.x - r, c.y - r), Offset(c.x + r, c.y + r)), r, c)
      drawCircle(Color.Black.copy(alpha = 0.25f), r * 0.75f, c, style = Stroke(r * 0.04f))
      drawCircle(Color(0xFF0E0E12), r * 0.16f, c)
      infoBlock(a, accent, c.y + r + h * 0.07f)
    }
    Appearance.Layout.COVER -> {
      val side = w * 0.84f
      val tl = Offset((w - side) / 2, h * 0.08f)
      drawRoundRect(artBrush(tl, Size(side, side)), tl, Size(side, side), corner(a, w * 0.12f))
      infoBlock(a, accent, tl.y + side + h * 0.05f)
    }
    Appearance.Layout.GLASS -> {
      val side = w * 0.6f
      val tl = Offset((w - side) / 2, h * 0.1f)
      drawRoundRect(artBrush(tl, Size(side, side)), tl, Size(side, side), corner(a, w * 0.1f))
      val gTl = Offset(w * 0.06f, h * 0.44f)
      val gSz = Size(w * 0.88f, h * 0.5f)
      drawRoundRect(Color.White.copy(alpha = 0.14f), gTl, gSz, corner(a, w * 0.14f))
      drawRoundRect(Color.White.copy(alpha = 0.3f), gTl, gSz, corner(a, w * 0.14f), style = Stroke(w * 0.012f))
      infoBlock(a, accent, gTl.y + h * 0.06f)
    }
    Appearance.Layout.IMMERSIVE -> {
      drawRect(Brush.linearGradient(ArtBrushColors, Offset.Zero, Offset(w, h * 0.7f)))
      drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)), startY = h * 0.35f, endY = h))
      infoBlock(a, accent, h * 0.6f)
    }
    Appearance.Layout.CASSETTE -> {
      val tl = Offset(w * 0.1f, h * 0.14f)
      val sz = Size(w * 0.8f, w * 0.52f)
      drawRoundRect(Color(0xFF2B2B35), tl, sz, corner(a, w * 0.08f))
      val labelTl = Offset(tl.x + sz.width * 0.08f, tl.y + sz.height * 0.1f)
      val labelSz = Size(sz.width * 0.84f, sz.height * 0.42f)
      drawRoundRect(artBrush(labelTl, labelSz), labelTl, labelSz, CornerRadius(w * 0.02f))
      val reelY = tl.y + sz.height * 0.74f
      val rr = sz.width * 0.1f
      listOf(0.32f, 0.68f).forEach { fx ->
        val c = Offset(tl.x + sz.width * fx, reelY)
        drawCircle(Color(0xFFD9D9E0), rr, c)
        drawCircle(Color(0xFF2B2B35), rr * 0.45f, c)
      }
      infoBlock(a, accent, tl.y + sz.height + h * 0.08f)
    }
    Appearance.Layout.RING -> {
      val r = w * 0.22f
      val c = Offset(w / 2, h * 0.3f)
      drawCircle(Brush.linearGradient(ArtBrushColors, Offset(c.x - r, c.y - r), Offset(c.x + r, c.y + r)), r, c)
      val ringR = r + w * 0.07f
      val stroke = w * 0.035f
      drawCircle(Color.White.copy(alpha = 0.2f), ringR, c, style = Stroke(stroke))
      drawArc(
        accent, -90f, 220f, false,
        topLeft = Offset(c.x - ringR, c.y - ringR), size = Size(ringR * 2, ringR * 2),
        style = Stroke(stroke, cap = StrokeCap.Round),
      )
      infoBlock(a, accent, c.y + ringR + h * 0.07f)
    }
    Appearance.Layout.MINIMAL -> {
      val center = a.textAlign == Appearance.TextAlignChoice.CENTER
      val lh = h * 0.06f * a.titleSize.factor
      listOf(0.7f, 0.5f).forEachIndexed { i, f ->
        val lw = w * f
        val x = if (center) (w - lw) / 2 else w * 0.12f
        drawRoundRect(Color.White.copy(alpha = 0.92f), Offset(x, h * 0.22f + i * (lh + h * 0.03f)), Size(lw, lh), CornerRadius(lh * 0.3f))
      }
      val aw = w * 0.22f
      val ax = if (center) (w - aw) / 2 else w * 0.12f
      drawRoundRect(accent, Offset(ax, h * 0.42f), Size(aw, h * 0.02f), CornerRadius(h * 0.01f))
      infoBlock(a, accent, h * 0.56f)
    }
    Appearance.Layout.FREE -> drawFreeHint(a, accent)
    Appearance.Layout.VISUALIZER -> {
      val bars = listOf(0.35f, 0.7f, 0.5f, 0.9f, 0.6f, 0.8f, 0.4f, 0.65f, 0.3f)
      val bw = w * 0.06f
      val gap = (w * 0.8f - bw * bars.size) / (bars.size - 1)
      val base = h * 0.48f
      bars.forEachIndexed { i, f ->
        val bh = h * 0.3f * f
        val x = w * 0.1f + i * (bw + gap)
        val col = if (i % 2 == 0) accent else ArtA
        drawRoundRect(col, Offset(x, base - bh), Size(bw, bh), CornerRadius(bw / 2))
      }
      infoBlock(a, accent, h * 0.56f)
    }
  }
}

/** Diseño libre: cada pieza visible donde diga su colocación en [Appearance.free]. */
private fun DrawScope.drawFreeHint(a: Appearance, accent: Color) {
  val w = size.width
  // Como en el reproductor: las piezas van debajo de la barra de arriba.
  val top = size.height * 0.06f
  val h = size.height - top
  val center = a.textAlign == Appearance.TextAlignChoice.CENTER
  // La portada primero, para que el resto quede encima.
  val order = Appearance.Element.entries.sortedBy { if (it == Appearance.Element.COVER) 0 else 1 }
  for (e in order) {
    if (!a.isShown(e)) continue
    if (e == Appearance.Element.HEADER && !a.showHeader) continue
    if (e == Appearance.Element.TIMES && !a.showTimes) continue
    if (e == Appearance.Element.EXTRAS_ROW && !a.showExtras) continue
    if (e == Appearance.Element.VOLUME && !a.showVolume) continue
    val p = a.free[e] ?: continue
    val cx = w * p.x
    val cy = top + h * p.y
    val pw = w * p.width
    fun pill(width: Float, height: Float, color: Color) {
      val x = if (center) cx - width / 2 else cx - pw / 2
      drawRoundRect(color, Offset(x, cy - height / 2), Size(width, height), CornerRadius(height / 2))
    }
    when (e) {
      Appearance.Element.COVER -> {
        val side = minOf(pw, h * 0.6f)
        val tl = Offset(cx - side / 2, cy - side / 2)
        drawRoundRect(artBrush(tl, Size(side, side)), tl, Size(side, side), corner(a, side * 0.16f))
      }
      Appearance.Element.HEADER -> pill(pw * 0.4f, h * 0.018f, Color.White.copy(alpha = 0.35f))
      Appearance.Element.TITLE -> pill(pw * 0.6f * a.titleSize.factor * p.scale, h * 0.03f * a.titleSize.factor * p.scale, Color.White.copy(alpha = 0.92f))
      Appearance.Element.ARTIST -> pill(pw * 0.4f * p.scale, h * 0.02f * p.scale, Color.White.copy(alpha = 0.5f))
      Appearance.Element.PROGRESS -> {
        val bw = pw * 0.88f
        val bh = h * 0.012f * a.seekThickness.factor
        val tl = Offset(cx - bw / 2, cy - bh / 2)
        drawRoundRect(Color.White.copy(alpha = 0.22f), tl, Size(bw, bh), CornerRadius(bh / 2))
        drawRoundRect(accent, tl, Size(bw * 0.45f, bh), CornerRadius(bh / 2))
      }
      Appearance.Element.TIMES -> {
        val tw = pw * 0.12f
        val th = h * 0.014f
        val bw = pw * 0.88f
        drawRoundRect(Color.White.copy(alpha = 0.4f), Offset(cx - bw / 2, cy - th / 2), Size(tw, th), CornerRadius(th / 2))
        drawRoundRect(Color.White.copy(alpha = 0.4f), Offset(cx + bw / 2 - tw, cy - th / 2), Size(tw, th), CornerRadius(th / 2))
      }
      Appearance.Element.PLAY -> {
        val color = if (a.buttons == Appearance.ButtonStyle.FILLED_ACCENT) accent else Color.White.copy(alpha = 0.9f)
        drawCircle(color, pw * 0.4f * a.buttonSize.factor * p.scale, Offset(cx, cy))
      }
      Appearance.Element.PREV, Appearance.Element.NEXT ->
        drawCircle(Color.White.copy(alpha = 0.55f), pw * 0.3f * a.buttonSize.factor * p.scale, Offset(cx, cy))
      Appearance.Element.EXTRA1, Appearance.Element.EXTRA2 ->
        drawCircle(Color.White.copy(alpha = 0.35f), pw * 0.3f * a.buttonSize.factor * p.scale, Offset(cx, cy))
      Appearance.Element.EXTRAS_ROW -> listOf(-0.3f, 0f, 0.3f).forEach { fx ->
        drawCircle(Color.White.copy(alpha = 0.35f), w * 0.02f * p.scale, Offset(cx + pw * fx, cy))
      }
      Appearance.Element.VOLUME -> {
        val bw = pw * 0.8f
        val bh = h * 0.008f
        val tl = Offset(cx - bw / 2, cy - bh / 2)
        drawRoundRect(Color.White.copy(alpha = 0.22f), tl, Size(bw, bh), CornerRadius(bh / 2))
        drawRoundRect(Color.White.copy(alpha = 0.7f), tl, Size(bw * 0.6f, bh), CornerRadius(bh / 2))
      }
    }
  }
}
