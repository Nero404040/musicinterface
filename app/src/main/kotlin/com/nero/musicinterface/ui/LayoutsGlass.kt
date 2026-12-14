package com.nero.musicinterface.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ---------- Diseño: cristal esmerilado ----------

/**
 * Tarjeta de cristal translúcido (relleno blanco suave, borde fino y sombra) con la carátula
 * mediana arriba, título, barra y controles. Mientras suena, un reflejo de luz cruza el cristal.
 */
@Composable
internal fun GlassLayout(p: Playback, art: ImageBitmap?) {
  val theme = LocalPlayerTheme.current
  val time = rememberClock(p.playing)
  val sheen by animateFloatAsState(if (p.playing && theme.animate) 1f else 0f, tween(theme.ms(600)), label = "glassSheen")
  Column(
    Modifier
      .fillMaxWidth()
      .shadow(20.dp, theme.shape, clip = false, ambientColor = Color.Black.copy(0.45f), spotColor = Color.Black.copy(0.45f))
      .clip(theme.shape)
      .background(Brush.verticalGradient(listOf(Color.White.copy(0.14f), Color.White.copy(0.10f))))
      .border(1.dp, Color.White.copy(0.2f), theme.shape)
      .drawBehind { if (sheen > 0.01f) drawGlassSheen(time, sheen) }
      .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    OutputHeader(p.controller)
    Spacer(Modifier.height(10.dp))
    val glowColor = if (theme.a.glow) theme.accent.copy(0.6f) else Color.Black.copy(0.5f)
    Box(
      Modifier
        .fillMaxWidth(0.74f)
        .aspectRatio(1f)
        .swipeToSkip(p)
        .coverMotion(p.playing)
        .shadow(16.dp, theme.shape, clip = false, ambientColor = glowColor, spotColor = glowColor)
        .clip(theme.shape)
        .background(Color(0xFF1C1C24)),
    ) {
      Cover(art, p, Modifier.fillMaxSize())
    }
    Spacer(Modifier.height(20.dp))
    TitleBlock(p)
    Spacer(Modifier.height(10.dp))
    ProgressBlock(p)
    Spacer(Modifier.height(14.dp))
    ControlsRow(p)
  }
}

/** Banda de luz diagonal que cruza la tarjeta y descansa un rato antes de volver a pasar. */
private fun DrawScope.drawGlassSheen(time: Float, strength: Float) {
  val period = 7f
  val phase = (time % period) / period
  val sweep = 0.45f // fracción del ciclo en la que el reflejo se mueve; el resto, en reposo
  if (phase > sweep) return
  val t = phase / sweep
  val band = size.width * 0.45f
  val cx = -band + t * (size.width + 2 * band)
  val peak = Color.White.copy(alpha = 0.10f * strength * sin(PI.toFloat() * t))
  drawRect(
    Brush.linearGradient(
      0f to Color.Transparent,
      0.5f to peak,
      1f to Color.Transparent,
      start = Offset(cx - band, 0f),
      end = Offset(cx + band, size.height * 0.4f),
    )
  )
}

// ---------- Diseño: inmersivo (carátula enorme con todo encima) ----------

/**
 * La carátula ocupa casi todo, con un degradado oscuro abajo; título, barra y controles van
 * encima de la parte baja de la imagen y la salida arriba. Mientras suena, zoom lento tipo
 * Ken Burns.
 */
@Composable
internal fun ImmersiveLayout(p: Playback, art: ImageBitmap?) {
  val theme = LocalPlayerTheme.current
  val time = rememberClock(p.playing)
  // Ciclo lento de ~24 s: acerca hasta 1,08 y vuelve, con una deriva suave de lado a lado.
  val zoom = if (theme.animate) (1f - cos(time * 2f * PI.toFloat() / 24f)) / 2f else 0f
  val driftX = if (theme.animate) sin(time * 2f * PI.toFloat() / 31f) else 0f
  val driftY = if (theme.animate) sin(time * 2f * PI.toFloat() / 37f + 1.3f) else 0f
  Box(
    Modifier
      .fillMaxWidth()
      .aspectRatio(0.62f)
      .swipeToSkip(p)
      .coverMotion(p.playing)
      .shadow(22.dp, theme.shape, clip = false, ambientColor = Color.Black.copy(0.5f), spotColor = Color.Black.copy(0.5f))
      .clip(theme.shape)
      .background(Color(0xFF0E0E14)),
  ) {
    Cover(
      art, p,
      Modifier.fillMaxSize().graphicsLayer {
        val s = 1f + 0.08f * zoom
        scaleX = s
        scaleY = s
        // Sin salirse del margen que deja el zoom, para no ver bordes.
        val maxX = size.width * (s - 1f) / 2f
        val maxY = size.height * (s - 1f) / 2f
        translationX = driftX * maxX * 0.8f
        translationY = driftY * maxY * 0.8f
      },
    )
    Box(
      Modifier.fillMaxSize().background(
        Brush.verticalGradient(
          0f to Color.Black.copy(0.45f),
          0.18f to Color.Transparent,
          0.42f to Color.Transparent,
          0.68f to Color.Black.copy(0.65f),
          1f to Color.Black.copy(0.92f),
        )
      )
    )
    Column(Modifier.fillMaxSize().padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 20.dp)) {
      OutputHeader(p.controller)
      Spacer(Modifier.weight(1f))
      TitleBlock(p, titleSize = 30.sp, artistSize = 18.sp)
      Spacer(Modifier.height(10.dp))
      ProgressBlock(p)
      Spacer(Modifier.height(14.dp))
      ControlsRow(p)
    }
  }
}
