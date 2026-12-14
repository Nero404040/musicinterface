package com.nero.musicinterface.ui

import android.graphics.Bitmap
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.core.graphics.scale
import com.nero.musicinterface.Appearance

/** Colores sacados de la carátula: el principal (línea y pulgar) y los de las «jorobas». */
internal data class Palette(val primary: Color, val waves: List<Color>)

internal val DefaultPalette = Palette(Color(0xFF2F70FD), listOf(Color(0xFF728AFD), Color.White, Color(0xFFC9E6FF)))

/**
 * Lo que necesita cualquier pieza para dibujarse según la apariencia elegida. Se lee con
 * `LocalPlayerTheme.current` en cualquier composable del reproductor.
 */
internal class PlayerTheme(val a: Appearance, val palette: Palette) {
  /** Color de acento ya resuelto (de la carátula, fijo o blanco). */
  val accent: Color = when (a.accent) {
    Appearance.AccentMode.AUTO -> palette.primary
    Appearance.AccentMode.CUSTOM -> Color(a.accentColor.toInt())
    Appearance.AccentMode.WHITE -> Color.White
  }

  /** Colores secundarios a juego con el acento (para ondas, barras, auroras…). */
  val waves: List<Color> = when (a.accent) {
    Appearance.AccentMode.AUTO -> palette.waves
    else -> listOf(lerp(accent, Color.White, 0.25f), Color.White, lerp(accent, Color.White, 0.5f))
  }

  /** Color legible encima del acento (iconos sobre un botón relleno). */
  val onAccent: Color = if (accent.luminance() > 0.6f) Color.Black else Color.White

  val corner: Dp = a.cornerRadius.dp
  val shape = RoundedCornerShape(corner)

  val fontFamily: FontFamily = when (a.font) {
    Appearance.FontChoice.DEFAULT -> FontFamily.Default
    Appearance.FontChoice.SERIF -> FontFamily.Serif
    Appearance.FontChoice.MONO -> FontFamily.Monospace
    Appearance.FontChoice.CONDENSED -> FontFamily(android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.NORMAL))
    Appearance.FontChoice.CURSIVE -> FontFamily.Cursive
  }

  val titleWeight: FontWeight = when (a.titleWeight) {
    Appearance.Weight.LIGHT -> FontWeight.Light
    Appearance.Weight.MEDIUM -> FontWeight.Medium
    Appearance.Weight.BOLD -> FontWeight.Bold
    Appearance.Weight.BLACK -> FontWeight.Black
  }

  /** Estilo del título (color o degradado). Úsalo con `style =` y sin `color =`. */
  val titleStyle: TextStyle = when (a.titleColor) {
    Appearance.TextColor.WHITE -> TextStyle(color = Color.White)
    Appearance.TextColor.ACCENT -> TextStyle(color = accent)
    Appearance.TextColor.GRADIENT -> TextStyle(brush = Brush.horizontalGradient(listOf(accent) + waves.filter { it != Color.White }.ifEmpty { listOf(Color.White) }))
  }

  val textAlign: TextAlign = if (a.textAlign == Appearance.TextAlignChoice.CENTER) TextAlign.Center else TextAlign.Start

  /** ¿Hay que animar? (interruptor general). */
  val animate: Boolean get() = a.animations

  /** Multiplicador de velocidad de las animaciones; 0 si están apagadas. */
  val speed: Float get() = if (a.animations) a.animSpeed.factor else 0f

  /** Duración en ms ajustada a la velocidad elegida (0 si no hay animaciones). */
  fun ms(base: Int): Int = if (!a.animations) 0 else (base / a.animSpeed.factor).toInt()

  fun button(base: Dp): Dp = base * a.buttonSize.factor
  fun title(base: TextUnit): TextUnit = base * a.titleSize.factor
}

private fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

internal val LocalPlayerTheme = staticCompositionLocalOf { PlayerTheme(Appearance(), DefaultPalette) }

/**
 * Segundos que llevan sonando, para animaciones continuas (ondas, barras, auroras). Se para
 * cuando no suena o las animaciones están apagadas; ya tiene en cuenta la velocidad elegida.
 */
@Composable
internal fun rememberClock(running: Boolean): Float {
  val theme = LocalPlayerTheme.current
  var time by remember { mutableFloatStateOf(0f) }
  val speed = theme.speed
  LaunchedEffect(running, speed) {
    var last = 0L
    while (running && speed > 0f) {
      withFrameNanos { t -> if (last != 0L) time += (t - last) / 1_000_000_000f * speed; last = t }
    }
  }
  return time
}

/** Ángulo de giro (0–360) a tantos grados por segundo mientras `running`; para discos y bobinas. */
@Composable
internal fun rememberSpin(running: Boolean, degreesPerSecond: Float): Float {
  val theme = LocalPlayerTheme.current
  var angle by remember { mutableFloatStateOf(0f) }
  val speed = theme.speed
  LaunchedEffect(running, speed, degreesPerSecond) {
    var last = 0L
    while (running && speed > 0f) {
      withFrameNanos { t ->
        if (last != 0L) angle = (angle + (t - last) / 1_000_000_000f * degreesPerSecond * speed) % 360f
        last = t
      }
    }
  }
  return angle
}

/**
 * Paleta de la carátula: agrupa los píxeles vivos por tono y se queda con los dos tonos con más
 * peso. El principal va a la línea y al pulgar; las jorobas mezclan ambos con blanco.
 */
internal fun paletteFrom(bitmap: Bitmap): Palette {
  val small = bitmap.copy(Bitmap.Config.ARGB_8888, false).scale(40, 40)
  val bins = FloatArray(12)
  val sums = Array(12) { FloatArray(3) }
  val hsv = FloatArray(3)
  for (y in 0 until small.height) for (x in 0 until small.width) {
    android.graphics.Color.colorToHSV(small.getPixel(x, y), hsv)
    if (hsv[1] < 0.3f || hsv[2] < 0.3f) continue
    val b = ((hsv[0] / 30f).toInt()).coerceIn(0, 11)
    val wgt = hsv[1] * hsv[2]
    bins[b] += wgt
    sums[b][0] += hsv[0] * wgt; sums[b][1] += hsv[1] * wgt; sums[b][2] += hsv[2] * wgt
  }
  val order = bins.indices.sortedByDescending { bins[it] }.filter { bins[it] > 0f }
  if (order.isEmpty()) return DefaultPalette
  fun colorOf(b: Int, sat: Float, value: Float): Color {
    val w = bins[b]
    val h = floatArrayOf(sums[b][0] / w, (sums[b][1] / w).coerceIn(0.55f, sat), value)
    return Color(android.graphics.Color.HSVToColor(h))
  }
  val primary = colorOf(order[0], 0.85f, 0.98f)
  val second = order.getOrNull(1)?.let { colorOf(it, 0.8f, 0.95f) } ?: lerp(primary, Color.White, 0.3f)
  return Palette(primary, listOf(lerp(primary, Color.White, 0.25f), Color.White, second, lerp(second, Color.White, 0.4f)))
}
