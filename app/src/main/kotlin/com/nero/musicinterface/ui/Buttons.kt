package com.nero.musicinterface.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nero.musicinterface.Appearance

/** Botón de transporte con el estilo elegido (theme.a.buttons). `emphasized` = el de play/pausa. */
@Composable
internal fun PlayerButton(size: Dp, onClick: () -> Unit, emphasized: Boolean = false, content: @Composable () -> Unit) {
  val theme = LocalPlayerTheme.current
  val style = theme.a.buttons
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val haptic = rememberHaptic()

  // Pulsación con muelle: encoge un poco y rebota al soltar. Sin animaciones, se queda quieto.
  val scale by animateFloatAsState(
    targetValue = if (pressed && theme.animate) 0.88f else 1f,
    animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
    label = "pressScale",
  )
  // Brillo suave al pulsar (sustituye al ripple).
  val highlight by animateFloatAsState(
    targetValue = if (pressed) 1f else 0f,
    animationSpec = tween(theme.ms(140)),
    label = "pressHighlight",
  )

  val filled = style == Appearance.ButtonStyle.FILLED_ACCENT && emphasized
  val finalSize = if (filled) size * 1.12f else size
  val shape: Shape = if (style == Appearance.ButtonStyle.ROUNDED_SQUARE) RoundedCornerShape(30) else CircleShape

  val background: Color = when {
    filled -> theme.accent
    style == Appearance.ButtonStyle.PLAIN -> Color.White.copy(alpha = 0.14f * highlight)
    style == Appearance.ButtonStyle.OUTLINE -> Color.White.copy(alpha = 0.12f * highlight)
    else -> Glass.copy(alpha = Glass.alpha + 0.08f * highlight)
  }

  var modifier = Modifier
    .size(finalSize)
    .graphicsLayer {
      scaleX = scale
      scaleY = scale
    }
  if (filled && theme.a.glow) {
    modifier = modifier.shadow(
      elevation = 18.dp,
      shape = shape,
      clip = false,
      ambientColor = theme.accent,
      spotColor = theme.accent,
    )
  }
  modifier = modifier.clip(shape).background(background)
  if (style == Appearance.ButtonStyle.OUTLINE) {
    val stroke = if (emphasized) theme.accent else Color.White.copy(alpha = 0.7f)
    modifier = modifier.border(if (emphasized) 2.dp else 1.5.dp, stroke, shape)
  }
  modifier = modifier.clickable(
    interactionSource = interaction,
    indication = null,
    role = Role.Button,
    onClick = { haptic(); onClick() },
  )

  Box(modifier, contentAlignment = Alignment.Center) { content() }
}

/** Color del icono dentro de un PlayerButton. */
@Composable
internal fun buttonIconColor(emphasized: Boolean): Color {
  val theme = LocalPlayerTheme.current
  return if (emphasized && theme.a.buttons == Appearance.ButtonStyle.FILLED_ACCENT) theme.onAccent else Color.White
}
