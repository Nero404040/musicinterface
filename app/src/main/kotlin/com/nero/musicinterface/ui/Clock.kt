package com.nero.musicinterface.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.nero.musicinterface.Appearance
import com.nero.musicinterface.isSpanish
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Formato de la fecha en el idioma del dispositivo: «lunes, 14 de diciembre» en español,
 * «Monday, December 14» en inglés. Se calcula cada vez por si cambia el idioma.
 */
private fun clockDateFormat(): DateTimeFormatter {
  val locale = Locale.getDefault()
  return DateTimeFormatter.ofPattern(if (isSpanish) "EEEE, d 'de' MMMM" else "EEEE, MMMM d", locale)
}
private val Clock24Format: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val Clock12Format: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm")

/** Reloj encima del reproductor según theme.a.clock (nada si NONE). */
@Composable
internal fun PlayerClock() {
  val theme = LocalPlayerTheme.current
  val style = theme.a.clock
  if (style == Appearance.ClockStyle.NONE) return

  val context = LocalContext.current
  val tick = rememberMinuteTick(context)
  val now = remember(tick) { LocalDateTime.now() }
  val is24 = remember(tick) { DateFormat.is24HourFormat(context) }
  val time = now.format(if (is24) Clock24Format else Clock12Format)

  val (size, weight) = when (style) {
    Appearance.ClockStyle.SMALL -> 28.sp to FontWeight.Medium
    Appearance.ClockStyle.BIG, Appearance.ClockStyle.BIG_DATE -> 72.sp to FontWeight.Bold
    else -> 110.sp to FontWeight.Thin
  }
  val centered = theme.textAlign == TextAlign.Center
  val textStyle = TextStyle(
    color = Color.White,
    fontSize = size,
    fontWeight = weight,
    fontFamily = theme.fontFamily,
    lineHeight = size,
    // Cifras de ancho fijo: el reloj no baila al cambiar de minuto.
    fontFeatureSettings = "tnum",
  )

  Column(
    Modifier.fillMaxWidth().padding(vertical = 4.dp),
    horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
  ) {
    ClockDigits(time, textStyle, theme.animate, theme.ms(320))
    if (style == Appearance.ClockStyle.BIG_DATE) {
      val date = now.format(clockDateFormat())
      Text(
        text = date,
        style = TextStyle(
          color = lerp(theme.accent, Color.White, 0.3f),
          fontSize = 18.sp,
          fontWeight = FontWeight.Medium,
          fontFamily = theme.fontFamily,
          textAlign = theme.textAlign,
        ),
      )
    }
  }
}

/** Las cifras de la hora; con animaciones, cada una baja deslizándose cuando cambia. */
@Composable
private fun ClockDigits(time: String, style: TextStyle, animate: Boolean, durationMs: Int) {
  if (!animate) {
    Text(time, style = style)
    return
  }
  Row {
    val chars = time.toCharArray()
    chars.forEachIndexed { index, ch ->
      // Clave contada desde la derecha: si pasa de «9:59» a «10:00», los minutos no se recolocan.
      key(chars.size - index) {
        AnimatedContent(
          targetState = ch,
          transitionSpec = {
            (slideInVertically(tween(durationMs)) { -it / 2 } + fadeIn(tween(durationMs)))
              .togetherWith(slideOutVertically(tween(durationMs)) { it / 2 } + fadeOut(tween(durationMs)))
              .using(SizeTransform(clip = true))
          },
          label = "clockDigit",
        ) { c -> Text(c.toString(), style = style) }
      }
    }
  }
}

/**
 * Número que sube en cada cambio de minuto. Espera justo hasta el siguiente minuto y además
 * escucha los avisos del sistema (tic de minuto, cambio de hora o zona y encendido de pantalla),
 * por si la espera se ha retrasado con el móvil dormido.
 */
@Composable
private fun rememberMinuteTick(context: Context): Int {
  var tick by remember { mutableIntStateOf(0) }
  DisposableEffect(context) {
    val receiver = object : BroadcastReceiver() {
      override fun onReceive(c: Context, intent: Intent) { tick++ }
    }
    val filter = IntentFilter().apply {
      addAction(Intent.ACTION_TIME_TICK)
      addAction(Intent.ACTION_TIME_CHANGED)
      addAction(Intent.ACTION_TIMEZONE_CHANGED)
      addAction(Intent.ACTION_SCREEN_ON)
    }
    ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    onDispose { runCatching { context.unregisterReceiver(receiver) } }
  }
  LaunchedEffect(tick) {
    val t = java.time.LocalTime.now()
    val untilNext = (60 - t.second) * 1000L - t.nano / 1_000_000
    delay(untilNext.coerceAtLeast(1L) + 30L)
    tick++
  }
  return tick
}
