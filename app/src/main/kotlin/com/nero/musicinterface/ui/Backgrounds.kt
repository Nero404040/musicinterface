package com.nero.musicinterface.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nero.musicinterface.Appearance
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Fondo a pantalla completa según theme.a.background, backgroundBlur y backgroundDim. */
@Composable
internal fun PlayerBackground(art: ImageBitmap?, playing: Boolean) {
  val theme = LocalPlayerTheme.current
  Box(Modifier.fillMaxSize()) {
    when (theme.a.background) {
      Appearance.Background.BLUR_ART -> ArtLayer(art, theme.a.backgroundBlur.dp, playing)
      Appearance.Background.ART_DIM -> ArtLayer(art, 0.dp, playing)
      Appearance.Background.PALETTE_GRADIENT -> GradientLayer(playing)
      Appearance.Background.AURORA -> AuroraLayer(playing)
      Appearance.Background.BLACK -> Box(Modifier.fillMaxSize().background(Color.Black))
      Appearance.Background.MESH -> MeshLayer(playing)
      Appearance.Background.STARS -> StarsLayer(playing)
      Appearance.Background.WAVES -> WavesLayer(playing)
    }
    if (theme.a.particles) ParticlesOverlay(playing)
    DimOverlay(theme.a.backgroundDim)
  }
}

/** La carátula recortada a pantalla completa (con o sin desenfoque) y fundido al cambiar. */
@Composable
private fun ArtLayer(art: ImageBitmap?, blur: Dp, playing: Boolean) {
  val theme = LocalPlayerTheme.current
  Crossfade(targetState = art, animationSpec = tween(theme.ms(600)), label = "backgroundArt") { image ->
    if (image == null) {
      GradientLayer(playing)
    } else {
      Image(
        bitmap = image,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().then(if (blur > 0.dp) Modifier.blur(blur) else Modifier),
      )
    }
  }
}

/** Degradado diagonal que gira despacio con los colores del acento y la carátula, oscurecidos. */
@Composable
private fun GradientLayer(playing: Boolean) {
  val colors = backgroundColors().map { lerp(it, Color.Black, 0.5f) }
  val stops = colors + colors.first()
  val time = rememberDriftTime(playing)
  Canvas(Modifier.fillMaxSize()) {
    val t = time.value
    val w = size.width
    val h = size.height
    val angle = 0.785f + t * 0.12f
    val dx = cos(angle) * w * 0.6f
    val dy = sin(angle) * h * 0.6f
    val center = Offset(w / 2f, h / 2f)
    drawRect(Brush.linearGradient(stops, start = center - Offset(dx, dy), end = center + Offset(dx, dy)))
  }
}

/** Aurora: manchas grandes y suaves de color que flotan despacio sobre un fondo casi negro. */
@Composable
private fun AuroraLayer(playing: Boolean) {
  val colors = backgroundColors()
  val base = lerp(colors.first(), Color.Black, 0.88f)
  val time = rememberDriftTime(playing)
  Canvas(Modifier.fillMaxSize()) {
    val t = time.value
    val w = size.width
    val h = size.height
    val big = max(w, h)
    drawRect(base)
    for (i in 0 until 4) {
      val color = colors[i % colors.size]
      val phase = i * 1.7f
      val fx = 0.13f + i * 0.04f
      val fy = 0.09f + i * 0.035f
      val center = Offset(
        w * (0.5f + 0.38f * sin(t * fx + phase)),
        h * (0.45f + 0.32f * cos(t * fy + phase * 1.3f)),
      )
      val radius = big * (0.42f + 0.08f * sin(t * 0.21f + phase))
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(color.copy(alpha = 0.55f), color.copy(alpha = 0.18f), Color.Transparent),
          center = center,
          radius = radius,
        ),
        radius = radius,
        center = center,
        blendMode = BlendMode.Screen,
      )
    }
  }
}

private const val TWO_PI = (2.0 * PI).toFloat()

/** Parámetros fijos de los puntos de la malla: frecuencias y fases de sus curvas de Lissajous. */
private object MeshSpec {
  const val POINTS = 5
  val fx = floatArrayOf(0.11f, 0.083f, 0.137f, 0.067f, 0.097f)
  val fy = floatArrayOf(0.073f, 0.121f, 0.059f, 0.109f, 0.089f)
  val px = floatArrayOf(0f, 1.9f, 3.7f, 5.1f, 2.6f)
  val py = floatArrayOf(1.3f, 4.2f, 0.4f, 2.9f, 5.6f)
  val radius = floatArrayOf(0.62f, 0.55f, 0.58f, 0.5f, 0.66f)
}

/**
 * Malla de color: cinco focos grandes y difusos (acento, ondas y paleta) que recorren curvas de
 * Lissajous lentas y se suman con Screen sobre una base oscura. Los pinceles se crean una vez por
 * tamaño, centrados en el origen, y se trasladan al dibujar: nada se reserva en cada fotograma.
 */
@Composable
private fun MeshLayer(playing: Boolean) {
  val colors = backgroundColors()
  val time = rememberDriftTime(playing)
  Spacer(
    Modifier.fillMaxSize().drawWithCache {
      val w = size.width
      val h = size.height
      val big = max(w, h)
      val base = lerp(colors.first(), Color.Black, 0.86f)
      val brushes = Array(MeshSpec.POINTS) { i ->
        val c = if (i < colors.size) colors[i] else lerp(colors[i % colors.size], colors[(i + 1) % colors.size], 0.5f)
        Brush.radialGradient(
          colors = listOf(c.copy(alpha = 0.6f), c.copy(alpha = 0.3f), c.copy(alpha = 0.08f), Color.Transparent),
          center = Offset.Zero,
          radius = big * MeshSpec.radius[i],
        )
      }
      val vignette = Brush.radialGradient(
        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)),
        center = Offset(w / 2f, h / 2f),
        radius = big * 0.85f,
      )
      onDrawBehind {
        val t = time.value
        drawRect(base)
        for (i in 0 until MeshSpec.POINTS) {
          val cx = w * (0.5f + 0.42f * sin(t * MeshSpec.fx[i] + MeshSpec.px[i]))
          val cy = h * (0.5f + 0.42f * sin(t * MeshSpec.fy[i] + MeshSpec.py[i]))
          translate(cx, cy) {
            drawCircle(brushes[i], radius = big * MeshSpec.radius[i], center = Offset.Zero, blendMode = BlendMode.Screen)
          }
        }
        drawRect(vignette)
      }
    },
  )
}

/** Estrellas precalculadas (posición 0–1, radio en dp, fase y ritmo de parpadeo, profundidad). */
private class StarField(n: Int) {
  val count = n
  val x = FloatArray(n)
  val y = FloatArray(n)
  val r = FloatArray(n)
  val phase = FloatArray(n)
  val freq = FloatArray(n)
  val depth = FloatArray(n)
  val tinted = BooleanArray(n)

  init {
    val rnd = Random(20261214)
    for (i in 0 until n) {
      x[i] = rnd.nextFloat()
      y[i] = rnd.nextFloat()
      val s = rnd.nextFloat()
      r[i] = 0.4f + 1.5f * s * s * s
      phase[i] = rnd.nextFloat() * TWO_PI
      freq[i] = 0.6f + rnd.nextFloat() * 2f
      depth[i] = 0.25f + 0.75f * rnd.nextFloat()
      tinted[i] = rnd.nextFloat() < 0.25f
    }
  }
}

/** Número pseudoaleatorio estable entre 0 y 1 para un entero (para las estrellas fugaces). */
private fun hash01(n: Int): Float {
  val v = sin(n * 12.9898f) * 43758.547f
  return v - floor(v)
}

/**
 * Espacio profundo: degradado oscuro, una nebulosa tenue del color de acento, unas 150 estrellas
 * que parpadean y se desplazan con paralaje y, mientras suena, alguna estrella fugaz.
 */
@Composable
private fun StarsLayer(playing: Boolean) {
  val theme = LocalPlayerTheme.current
  val colors = backgroundColors()
  val field = remember { StarField(150) }
  val time = rememberDriftTime(playing)
  val animate = theme.animate
  Spacer(
    Modifier.fillMaxSize().drawWithCache {
      val w = size.width
      val h = size.height
      val big = max(w, h)
      val accent = colors.first()
      val second = colors[1 % colors.size]
      val sky = Brush.verticalGradient(
        listOf(Color(0xFF020308), lerp(accent, Color.Black, 0.93f), lerp(second, Color.Black, 0.86f)),
      )
      val nebulaA = Brush.radialGradient(
        colors = listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0.07f), Color.Transparent),
        center = Offset.Zero,
        radius = big * 0.5f,
      )
      val nebulaB = Brush.radialGradient(
        colors = listOf(second.copy(alpha = 0.14f), second.copy(alpha = 0.04f), Color.Transparent),
        center = Offset.Zero,
        radius = big * 0.38f,
      )
      val starColors = Array(field.count) { i -> if (field.tinted[i]) lerp(Color.White, accent, 0.4f) else Color.White }
      val dp = 1.dp.toPx()
      onDrawBehind {
        val t = time.value
        drawRect(sky)
        translate(w * (0.3f + 0.08f * sin(t * 0.031f)), h * (0.35f + 0.05f * cos(t * 0.027f))) {
          drawCircle(nebulaA, radius = big * 0.5f, center = Offset.Zero, blendMode = BlendMode.Screen)
        }
        translate(w * (0.72f + 0.06f * cos(t * 0.023f)), h * (0.6f + 0.06f * sin(t * 0.019f))) {
          drawCircle(nebulaB, radius = big * 0.38f, center = Offset.Zero, blendMode = BlendMode.Screen)
        }
        for (i in 0 until field.count) {
          val d = field.depth[i]
          val sx = (field.x[i] + t * 0.004f * d) % 1f
          val sy = (field.y[i] + t * 0.0015f * d) % 1f
          val center = Offset(sx * w, sy * h)
          val twinkle = 0.5f + 0.5f * sin(t * field.freq[i] + field.phase[i])
          val alpha = (0.2f + 0.8f * twinkle) * (0.45f + 0.55f * d)
          val radius = field.r[i] * dp * (0.6f + 0.4f * d)
          val color = starColors[i]
          if (field.r[i] > 1.1f) drawCircle(color, radius = radius * 3.2f, center = center, alpha = alpha * 0.12f)
          drawCircle(color, radius = radius, center = center, alpha = alpha)
        }
        if (animate && playing) {
          val period = 7f
          val shifted = t + 4f
          val cycle = floor(shifted / period).toInt()
          val local = shifted - cycle * period
          val duration = 1.1f
          if (local < duration && hash01(cycle * 5) > 0.3f) {
            val p = local / duration
            val dirX = if (hash01(cycle * 5 + 1) > 0.5f) 1f else -1f
            val angle = 0.3f + 0.35f * hash01(cycle * 5 + 2)
            val ux = cos(angle) * dirX
            val uy = sin(angle)
            val start = Offset(
              w * (if (dirX > 0f) 0.05f + 0.45f * hash01(cycle * 5 + 3) else 0.5f + 0.45f * hash01(cycle * 5 + 3)),
              h * (0.05f + 0.35f * hash01(cycle * 5 + 4)),
            )
            val travel = big * 0.5f * p
            val head = Offset(start.x + ux * travel, start.y + uy * travel)
            val fade = sin(p * PI.toFloat())
            val trail = big * 0.14f * fade
            val tail = Offset(head.x - ux * trail, head.y - uy * trail)
            drawLine(
              brush = Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.85f * fade)), start = tail, end = head),
              start = tail,
              end = head,
              strokeWidth = 1.6f * dp,
              cap = StrokeCap.Round,
            )
            drawCircle(Color.White, radius = 1.8f * dp, center = head, alpha = fade)
          }
        }
      }
    },
  )
}

/** Parámetros de las olas, de la del fondo (0) a la de delante. */
private object WaveSpec {
  const val COUNT = 4
  val base = floatArrayOf(0.6f, 0.67f, 0.74f, 0.82f)
  val amp = floatArrayOf(0.05f, 0.042f, 0.036f, 0.03f)
  val length = floatArrayOf(1.35f, 1.05f, 0.85f, 0.7f)
  val speed = floatArrayOf(0.35f, -0.5f, 0.7f, -0.95f)
  val phase = floatArrayOf(0f, 1.7f, 3.1f, 4.6f)
  val alpha = floatArrayOf(0.2f, 0.26f, 0.32f, 0.4f)
}

/**
 * Olas: varias ondas senoidales translúcidas en la mitad de abajo, cada una a su ritmo; crecen un
 * poco mientras suena. Los trazados se reutilizan en cada fotograma (reset), sin reservar nada.
 */
@Composable
private fun WavesLayer(playing: Boolean) {
  val theme = LocalPlayerTheme.current
  val colors = backgroundColors()
  val time = rememberDriftTime(playing)
  val amplitude = animateFloatAsState(
    targetValue = if (playing) 1f else 0.6f,
    animationSpec = tween(theme.ms(900)),
    label = "wavesAmplitude",
  )
  Spacer(
    Modifier.fillMaxSize().drawWithCache {
      val w = size.width
      val h = size.height
      val first = colors.first()
      val sky = Brush.verticalGradient(
        listOf(lerp(first, Color.Black, 0.94f), lerp(first, Color.Black, 0.88f), lerp(colors.last(), Color.Black, 0.78f)),
      )
      val glow = Brush.radialGradient(
        colors = listOf(first.copy(alpha = 0.2f), Color.Transparent),
        center = Offset(w / 2f, h),
        radius = max(w, h) * 0.7f,
      )
      val paths = Array(WaveSpec.COUNT) { Path() }
      val fills = Array(WaveSpec.COUNT) { i ->
        val c = colors[(WaveSpec.COUNT - 1 - i) % colors.size]
        val a = WaveSpec.alpha[i]
        Brush.verticalGradient(
          listOf(c.copy(alpha = a), c.copy(alpha = a * 0.35f)),
          startY = h * (WaveSpec.base[i] - WaveSpec.amp[i]),
          endY = h,
        )
      }
      val step = max(w / 56f, 4f)
      onDrawBehind {
        val t = time.value
        val grow = amplitude.value
        drawRect(sky)
        drawRect(glow)
        for (i in 0 until WaveSpec.COUNT) {
          val path = paths[i]
          path.reset()
          val baseY = h * WaveSpec.base[i]
          val a = h * WaveSpec.amp[i] * grow
          val k = TWO_PI / (w * WaveSpec.length[i])
          val ph = t * WaveSpec.speed[i] + WaveSpec.phase[i]
          path.moveTo(0f, h)
          var x = 0f
          while (true) {
            val y = baseY + a * sin(x * k + ph) + a * 0.35f * sin(x * k * 2.3f - ph * 0.7f + i)
            path.lineTo(x, y)
            if (x >= w) break
            x = min(x + step, w)
          }
          path.lineTo(w, h)
          path.close()
          drawPath(path, fills[i])
        }
      }
    },
  )
}

/** Partículas precalculadas: posición 0–1, radio en dp, subida (pantallas/s), vaivén y color. */
private class ParticleField(n: Int) {
  val count = n
  val x = FloatArray(n)
  val y = FloatArray(n)
  val r = FloatArray(n)
  val rise = FloatArray(n)
  val sway = FloatArray(n)
  val freq = FloatArray(n)
  val phase = FloatArray(n)
  val color = IntArray(n)

  init {
    val rnd = Random(4021)
    for (i in 0 until n) {
      x[i] = rnd.nextFloat()
      y[i] = rnd.nextFloat()
      r[i] = 1.5f + 2.5f * rnd.nextFloat()
      rise[i] = 0.012f + 0.025f * rnd.nextFloat()
      sway[i] = 0.008f + 0.025f * rnd.nextFloat()
      freq[i] = 0.3f + 0.6f * rnd.nextFloat()
      phase[i] = rnd.nextFloat() * TWO_PI
      color[i] = rnd.nextInt(1 shl 16)
    }
  }
}

/**
 * Unas 40 motas brillantes que suben despacio con un leve vaivén y vuelven a salir por abajo.
 * Van encima de cualquier fondo y debajo del velo; quietas si las animaciones están apagadas.
 */
@Composable
private fun ParticlesOverlay(playing: Boolean) {
  val colors = backgroundColors()
  val cores = remember(colors) { colors.map { lerp(it, Color.White, 0.5f) } }
  val field = remember { ParticleField(40) }
  val time = rememberDriftTime(playing)
  Spacer(
    Modifier.fillMaxSize().drawBehind {
      val t = time.value
      val w = size.width
      val h = size.height
      val dp = 1.dp.toPx()
      for (i in 0 until field.count) {
        val yy = field.y[i] - t * field.rise[i]
        val frac = yy - floor(yy)
        val wave = sin(t * field.freq[i] + field.phase[i])
        val center = Offset(
          (field.x[i] + field.sway[i] * wave) * w,
          (frac * 1.1f - 0.05f) * h,
        )
        val alpha = 0.6f + 0.3f * sin(t * field.freq[i] * 1.7f + field.phase[i])
        val radius = field.r[i] * dp
        val idx = field.color[i] % colors.size
        val c = colors[idx]
        drawCircle(c, radius = radius * 3.2f, center = center, alpha = alpha * 0.12f)
        drawCircle(c, radius = radius * 1.8f, center = center, alpha = alpha * 0.25f)
        drawCircle(cores[idx], radius = radius, center = center, alpha = alpha * 0.85f)
      }
    },
  )
}

/** Velo oscuro encima del fondo, más fuerte abajo; su fuerza es backgroundDim (%). */
@Composable
private fun DimOverlay(dimPercent: Int) {
  if (dimPercent <= 0) return
  val d = dimPercent / 100f
  Box(
    Modifier.fillMaxSize().background(
      Brush.verticalGradient(
        listOf(
          Color.Black.copy(alpha = (d * 0.7f).coerceIn(0f, 1f)),
          Color.Black.copy(alpha = (d * 0.85f).coerceIn(0f, 1f)),
          Color.Black.copy(alpha = (d * 1.15f).coerceIn(0f, 1f)),
        ),
      ),
    ),
  )
}

/** Colores vivos para degradados y auroras: acento, ondas y paleta, sin los casi blancos. */
@Composable
private fun backgroundColors(): List<Color> {
  val theme = LocalPlayerTheme.current
  return remember(theme) {
    val all = listOf(theme.accent) + theme.waves + theme.palette.primary + theme.palette.waves
    val vivid = all.filterNot { it.red > 0.88f && it.green > 0.88f && it.blue > 0.88f }.distinct().take(4)
    when (vivid.size) {
      0 -> listOf(DefaultPalette.primary, DefaultPalette.waves.first())
      1 -> listOf(vivid[0], lerp(vivid[0], Color.Black, 0.4f))
      else -> vivid
    }
  }
}

/**
 * Reloj del fondo, en segundos. Avanza a la velocidad elegida mientras suena y mucho más
 * despacio en pausa; quieto si las animaciones están apagadas. Se lee dentro del dibujo, así
 * que solo redibuja el Canvas (no recompone).
 */
@Composable
private fun rememberDriftTime(playing: Boolean): State<Float> {
  val theme = LocalPlayerTheme.current
  val time = remember { mutableFloatStateOf(0f) }
  val rate = theme.speed * (if (playing) 1f else 0.25f)
  LaunchedEffect(rate) {
    var last = 0L
    while (rate > 0f) {
      withFrameNanos { now ->
        if (last != 0L) time.floatValue += (now - last) / 1_000_000_000f * rate
        last = now
      }
    }
  }
  return time
}
