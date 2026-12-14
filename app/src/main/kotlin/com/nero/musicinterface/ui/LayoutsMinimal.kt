package com.nero.musicinterface.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nero.musicinterface.tr
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin

// ---------- Diseño: minimal (sin portada, tipografía grande) ----------

@Composable
internal fun MinimalLayout(p: Playback, @Suppress("UNUSED_PARAMETER") art: ImageBitmap?) {
  val theme = LocalPlayerTheme.current
  val center = theme.textAlign == TextAlign.Center
  // Cuanto más largo el título, algo más pequeño, para que quepa en tres líneas sin agobiar.
  val base = when {
    p.title.length > 48 -> 34.sp
    p.title.length > 26 -> 40.sp
    else -> 46.sp
  }
  val titleSize = theme.title(base)

  Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
    // Ecualizador diminuto + salida de audio (o «Sonando ahora» si no hay cabecera).
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      MinimalEqGlyph(p.playing, Modifier.size(16.dp))
      Spacer(Modifier.width(12.dp))
      if (theme.a.showHeader) {
        Box(Modifier.weight(1f)) { OutputHeader(p.controller) }
      } else {
        Text(
          if (p.playing) tr("Sonando ahora", "Now playing") else tr("En pausa", "Paused"), color = Muted, fontSize = 14.sp,
          fontWeight = FontWeight.Medium, fontFamily = theme.fontFamily, modifier = Modifier.weight(1f),
        )
      }
    }

    Spacer(Modifier.height(44.dp))

    // Título enorme y artista en color de acento; deslizar cambia de canción.
    Box(Modifier.fillMaxWidth().swipeToSkip(p, shrinkWhenPaused = false)) {
      SongSwitch(p.text, Modifier.fillMaxWidth(), swipeable = true) { s ->
        Column(
          Modifier.fillMaxWidth(),
          horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start,
        ) {
          Text(
            s.title.ifEmpty { tr("Sin título", "Untitled") }, color = Color.White, fontSize = titleSize, lineHeight = titleSize * 1.08f,
            fontWeight = FontWeight.Bold, fontFamily = theme.fontFamily, letterSpacing = (-0.5).sp,
            textAlign = theme.textAlign, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(18.dp))
          Box(Modifier.width(36.dp).height(3.dp).clip(theme.shape).background(theme.accent.copy(alpha = 0.85f)))
          Spacer(Modifier.height(14.dp))
          Text(
            s.artist, color = theme.accent, fontSize = theme.title(20.sp), fontWeight = FontWeight.Medium,
            fontFamily = theme.fontFamily, textAlign = theme.textAlign, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }

    Spacer(Modifier.height(56.dp))
    ProgressBlock(p)
    Spacer(Modifier.height(22.dp))
    ControlsRow(p)
  }
}

/** Tres barritas de acento que botan mientras suena; en pausa se quedan bajitas. */
@Composable
private fun MinimalEqGlyph(playing: Boolean, modifier: Modifier = Modifier) {
  val theme = LocalPlayerTheme.current
  val time = rememberClock(playing)
  val level by animateFloatAsState(if (playing) 1f else 0f, tween(theme.ms(450)), label = "eqGlyph")
  Canvas(modifier) {
    val barW = size.width * 0.22f
    val gap = (size.width - barW * 3) / 2f
    for (k in 0..2) {
      val live = if (theme.animate) 0.3f + 0.7f * abs(sin(time * (4.2f + k * 1.35f) + k * 1.1f)) else if (k == 1) 0.75f else 0.5f
      val idle = 0.22f + 0.08f * k
      val h = size.height * (idle + (live - idle) * level).coerceIn(0.15f, 1f)
      drawRoundRect(
        theme.accent, Offset(k * (barW + gap), size.height - h), Size(barW, h), CornerRadius(barW / 2f),
      )
    }
  }
}

// ---------- Diseño: visualizador (portada pequeña y espectro animado) ----------

private const val VIZ_BARS = 40

@Composable
internal fun VisualizerLayout(p: Playback, art: ImageBitmap?) {
  val theme = LocalPlayerTheme.current
  val time = rememberClock(p.playing)
  val level by animateFloatAsState(if (p.playing) 1f else 0f, tween(theme.ms(700)), label = "vizLevel")
  val bass = if (theme.animate) vizBass(time) * level else 0f

  Column(Modifier.fillMaxWidth()) {
    OutputHeader(p.controller)
    Spacer(Modifier.height(8.dp))

    // Portada pequeña con un halo que late con el «bajo».
    Box(Modifier.fillMaxWidth().padding(vertical = 18.dp), contentAlignment = Alignment.Center) {
      if (theme.a.glow) {
        Canvas(Modifier.matchParentSize()) {
          val r = size.height * (0.62f + 0.1f * bass)
          drawCircle(
            Brush.radialGradient(
              0f to theme.accent.copy(alpha = 0.42f + 0.18f * bass),
              0.55f to theme.accent.copy(alpha = 0.12f),
              1f to Color.Transparent,
              center = center, radius = r,
            ),
            radius = r, center = center,
          )
        }
      }
      Box(
        Modifier.fillMaxWidth(0.45f).aspectRatio(1f).swipeToSkip(p).coverMotion(p.playing)
          .shadow(20.dp, theme.shape).clip(theme.shape).background(Color(0xFF1C1C24))
      ) {
        Cover(art, p, Modifier.fillMaxSize())
      }
    }

    VizSpectrum(time, level, bass, Modifier.fillMaxWidth().height(150.dp))

    Spacer(Modifier.height(10.dp))
    TitleBlock(p, titleSize = 26.sp, artistSize = 17.sp)
    Spacer(Modifier.height(10.dp))
    ProgressBlock(p)
    Spacer(Modifier.height(16.dp))
    ControlsRow(p)
  }
}

/**
 * Espectro falso pero creíble (sin Visualizer ni RECORD_AUDIO): barras simétricas cuyas alturas
 * mezclan senos a distintas velocidades, ruido suave por barra y un pulso de bajo en el centro.
 * Abajo, su reflejo difuminándose. En pausa bajan a un mínimo.
 */
@Composable
private fun VizSpectrum(time: Float, level: Float, bass: Float, modifier: Modifier = Modifier) {
  val theme = LocalPlayerTheme.current
  val half = listOf(theme.accent) + theme.waves.take(2)
  val colors = half + half.reversed().drop(1)
  Canvas(modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
    val n = VIZ_BARS
    val slot = size.width / n
    val barW = slot * 0.58f
    val baseline = size.height * 0.68f
    val gap = 2.dp.toPx()
    val maxUp = baseline - gap - 4.dp.toPx()
    val maxDown = size.height - baseline - gap
    val brush = Brush.horizontalGradient(colors, startX = 0f, endX = size.width)
    val radius = CornerRadius(barW / 2f)

    for (i in 0 until n) {
      // Simétrico: la barra i y la n-1-i son gemelas; el centro es el «bajo».
      val j = minOf(i, n - 1 - i)
      val d = 1f - j / ((n - 1) / 2f) // 1 en el centro, 0 en los bordes
      val h = vizBarHeight(j, d, time, bass, theme.animate)
      val idle = 0.045f + 0.02f * (0.5f + 0.5f * sin(j * 0.9f))
      val v = (idle + (h - idle) * level).coerceIn(0.03f, 1f)
      val up = (maxUp * v).coerceAtLeast(barW)
      val x = i * slot + (slot - barW) / 2f

      if (theme.a.glow) {
        val g = barW * 0.45f
        drawRoundRect(brush, Offset(x - g, baseline - gap - up - g), Size(barW + 2 * g, up + 2 * g), CornerRadius(barW), alpha = 0.16f)
      }
      drawRoundRect(brush, Offset(x, baseline - gap - up), Size(barW, up), radius)
      // Reflejo: más corto y translúcido.
      val down = (up * 0.55f).coerceAtMost(maxDown)
      drawRoundRect(brush, Offset(x, baseline + gap), Size(barW, down), radius, alpha = 0.32f)
    }
    // Funde el reflejo hacia abajo.
    drawRect(
      Brush.verticalGradient(0f to Color.Black, 1f to Color.Transparent, startY = baseline, endY = size.height),
      topLeft = Offset(0f, baseline), size = Size(size.width, size.height - baseline), blendMode = BlendMode.DstIn,
    )
  }
}

/** Altura (0–1) de una barra: envolvente + senos + ruido suave + pulso de bajo. */
private fun vizBarHeight(j: Int, d: Float, t: Float, bass: Float, animate: Boolean): Float {
  val env = 0.32f + 0.68f * d.pow(1.4f)
  if (!animate) return env * (0.55f + 0.25f * sin(j * 1.3f))
  val waves = 0.5f +
    0.24f * sin(t * 3.1f + j * 0.55f) +
    0.15f * sin(t * 5.3f - j * 1.31f + 0.7f) +
    0.09f * sin(t * 9.7f + j * 2.7f)
  val noise = vizNoise(j, t * (5.5f + (j % 4) * 0.8f))
  val kick = bass * d * d * 0.45f
  return (env * (0.5f * waves + 0.5f * noise) + kick).coerceIn(0.04f, 1f)
}

/** Golpe de bajo a ~114 ppm: picos marcados que decaen rápido. */
private fun vizBass(t: Float): Float {
  val phase = 0.5f + 0.5f * sin(t * 2f * PI.toFloat() * 1.9f)
  return phase.pow(8)
}

/** Ruido de valor 1D suavizado, distinto para cada barra. */
private fun vizNoise(j: Int, x: Float): Float {
  val i0 = floor(x)
  val f = x - i0
  return vizHash(j, i0) + (vizHash(j, i0 + 1f) - vizHash(j, i0)) * smooth(f)
}

private fun vizHash(j: Int, x: Float): Float {
  val s = sin(j * 12.9898f + x * 78.233f) * 43758.547f
  return s - floor(s)
}
