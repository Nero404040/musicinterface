package com.nero.musicinterface.ui

import android.media.session.MediaController
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.nero.musicinterface.SleepTimer
import com.nero.musicinterface.tr
import kotlinx.coroutines.delay

/** Minutos que se ofrecen en el menú. */
private val SleepMinutes = listOf(5, 10, 15, 30, 45, 60, 90)

/** Fondo del menú: el mismo casi negro que el panel de la cola. */
private val SleepMenuBg = Color(0xFF14141A)

/** Botón de la barra de arriba (44 dp) para el temporizador de apagado. */
@Composable
internal fun SleepTimerButton(controller: MediaController) {
  val theme = LocalPlayerTheme.current
  val context = LocalContext.current
  val haptic = rememberHaptic()
  val source = remember { MutableInteractionSource() }
  val pressed by source.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed && theme.animate) 0.86f else 1f,
    animationSpec = spring(dampingRatio = 0.45f, stiffness = 600f),
    label = "sleepButtonScale",
  )

  val endsAt = SleepTimer.endsAt
  val endOfSong = SleepTimer.endOfSong
  val active = endsAt != null || endOfSong

  // Reloj interno para la cuenta atrás: medio segundo basta para minutos y anillo.
  var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
  LaunchedEffect(endsAt) {
    now = SystemClock.elapsedRealtime()
    while (endsAt != null) {
      delay(500)
      now = SystemClock.elapsedRealtime()
    }
  }
  val remaining = endsAt?.let { (it - now).coerceAtLeast(0L) }
  val total = SleepTimer.totalMs
  val fraction = if (remaining != null && total > 0L) (remaining.toFloat() / total).coerceIn(0f, 1f) else if (active) 1f else 0f
  val ring by animateFloatAsState(
    targetValue = fraction,
    animationSpec = tween(if (theme.animate) 500 else 0),
    label = "sleepRing",
  )
  val ringAlpha by animateFloatAsState(
    targetValue = if (active) 1f else 0f,
    animationSpec = tween(theme.ms(260)),
    label = "sleepRingAlpha",
  )

  val label: String? = when {
    remaining != null && remaining < 60_000L -> "${(remaining + 999L) / 1000L}s"
    remaining != null -> "${(remaining + 59_999L) / 60_000L}"
    endOfSong -> tr("fin", "end")
    else -> null
  }

  val menu = remember { MutableTransitionState(false) }

  Box(
    Modifier
      .size(44.dp)
      .graphicsLayer { scaleX = scale; scaleY = scale }
      .clip(CircleShape)
      .background(Glass)
      .clickable(interactionSource = source, indication = null) {
        haptic()
        // Solo abre: con el menú abierto, el toque fuera ya lo cierra (onDismissRequest).
        menu.targetState = true
      }
      .semantics {
        contentDescription = when {
          label == null -> tr("Temporizador de apagado", "Sleep timer")
          endOfSong && remaining == null -> tr("Temporizador: al acabar la canción", "Sleep timer: at end of song")
          else -> tr("Temporizador: quedan $label", "Sleep timer: $label left")
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    // Anillo de cuenta atrás alrededor del círculo.
    if (ringAlpha > 0f) {
      val accent = theme.accent
      Canvas(Modifier.size(44.dp)) {
        val w = 2.5.dp.toPx()
        val inset = w / 2f
        val arcSize = Size(size.width - w, size.height - w)
        drawArc(
          color = Color.White.copy(alpha = 0.16f * ringAlpha),
          startAngle = 0f, sweepAngle = 360f, useCenter = false,
          topLeft = Offset(inset, inset), size = arcSize, style = Stroke(w),
        )
        drawArc(
          color = accent.copy(alpha = ringAlpha),
          startAngle = -90f, sweepAngle = 360f * ring, useCenter = false,
          topLeft = Offset(inset, inset), size = arcSize, style = Stroke(w, cap = StrokeCap.Round),
        )
      }
    }
    if (label == null) {
      Canvas(Modifier.size(20.dp)) { drawSleepMoon(Color.White) }
    } else {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(12.dp)) { drawSleepMoon(Color.White) }
        Text(
          text = label,
          color = theme.accent,
          fontSize = 10.sp,
          lineHeight = 11.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
      }
    }

    if (menu.currentState || menu.targetState) {
      val offsetY = with(LocalDensity.current) { 52.dp.roundToPx() }
      Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(0, offsetY),
        onDismissRequest = { menu.targetState = false },
        properties = PopupProperties(focusable = true),
      ) {
        val origin = TransformOrigin(0.85f, 0f)
        AnimatedVisibility(
          visibleState = menu,
          enter = if (theme.animate) {
            scaleIn(spring(dampingRatio = 0.7f, stiffness = 500f), initialScale = 0.85f, transformOrigin = origin) +
              fadeIn(tween(theme.ms(160)))
          } else EnterTransition.None,
          exit = if (theme.animate) {
            scaleOut(tween(theme.ms(140)), targetScale = 0.9f, transformOrigin = origin) + fadeOut(tween(theme.ms(140)))
          } else ExitTransition.None,
        ) {
          SleepMenu(
            active = active,
            onMinutes = { m ->
              haptic()
              SleepTimer.start(context, m, controller)
              menu.targetState = false
            },
            onEndOfSong = {
              haptic()
              SleepTimer.startEndOfSong(context, controller)
              menu.targetState = false
            },
            onCancel = {
              haptic()
              SleepTimer.cancel()
              menu.targetState = false
            },
          )
        }
      }
    }
  }
}

/** Menú compacto con los tiempos, «Fin de la canción» y, si hay uno puesto, cancelar. */
@Composable
private fun SleepMenu(active: Boolean, onMinutes: (Int) -> Unit, onEndOfSong: () -> Unit, onCancel: () -> Unit) {
  val theme = LocalPlayerTheme.current
  Column(
    Modifier
      .padding(top = 4.dp, end = 0.dp)
      .width(264.dp)
      .clip(RoundedCornerShape(24.dp))
      .background(SleepMenuBg.copy(alpha = 0.97f))
      .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
      .padding(14.dp),
  ) {
    Text(
      tr("Temporizador de apagado", "Sleep timer"),
      color = Color.White,
      fontSize = 15.sp,
      fontWeight = FontWeight.SemiBold,
      fontFamily = theme.fontFamily,
    )
    Spacer(Modifier.height(4.dp))
    Text(tr("Pausa la música pasado este tiempo", "Pauses the music after this time"), color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(12.dp))
    SleepMinutes.chunked(4).forEach { row ->
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        row.forEach { m ->
          SleepChip(text = "$m min", modifier = Modifier.weight(1f), onClick = { onMinutes(m) })
        }
        // Huecos para que la última fila mantenga el mismo ancho de chip.
        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
      }
      Spacer(Modifier.height(8.dp))
    }
    SleepChip(text = tr("Fin de la canción", "End of song"), modifier = Modifier.fillMaxWidth(), onClick = onEndOfSong)
    if (active) {
      Spacer(Modifier.height(8.dp))
      SleepChip(text = tr("Cancelar temporizador", "Cancel timer"), modifier = Modifier.fillMaxWidth(), danger = true, onClick = onCancel)
    }
  }
}

/** Píldora pulsable con rebote. */
@Composable
private fun SleepChip(text: String, modifier: Modifier = Modifier, danger: Boolean = false, onClick: () -> Unit) {
  val theme = LocalPlayerTheme.current
  val source = remember { MutableInteractionSource() }
  val pressed by source.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed && theme.animate) 0.9f else 1f,
    animationSpec = spring(dampingRatio = 0.45f, stiffness = 600f),
    label = "sleepChipScale",
  )
  val bg = if (danger) theme.accent.copy(alpha = 0.22f) else Glass.copy(alpha = if (pressed) 0.22f else Glass.alpha)
  Box(
    modifier
      .height(38.dp)
      .graphicsLayer { scaleX = scale; scaleY = scale }
      .clip(CircleShape)
      .background(bg)
      .clickable(interactionSource = source, indication = null, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = text,
      color = if (danger) theme.accent else Color.White,
      fontSize = 13.sp,
      fontWeight = FontWeight.Medium,
      textAlign = TextAlign.Center,
      maxLines = 1,
    )
  }
}

/** Luna creciente con dos estrellitas, dibujada a mano. */
private fun DrawScope.drawSleepMoon(c: Color) {
  val s = size.minDimension
  val r = s * 0.36f
  val center = Offset(s * 0.44f, s * 0.56f)
  val disc = Path().apply { addOval(Rect(center, r)) }
  val bite = Path().apply { addOval(Rect(Offset(center.x + r * 0.55f, center.y - r * 0.5f), r * 0.85f)) }
  val moon = Path().apply { op(disc, bite, PathOperation.Difference) }
  drawPath(moon, c)
  // Estrellitas.
  drawCircle(c, radius = s * 0.055f, center = Offset(s * 0.82f, s * 0.16f))
  drawCircle(c.copy(alpha = 0.75f), radius = s * 0.04f, center = Offset(s * 0.95f, s * 0.42f))
}
