package com.nero.musicinterface.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

// Colores de la pantalla de ajustes.
internal val SettingsBg = Color(0xFF0E0E12)
internal val CardBg = Color(0xFF17171E)
internal val CardBgHi = Color(0xFF23232D)
internal val TextHi = Color(0xFFF2F2F5)
internal val TextLo = Color(0xFF9A9AA6)
internal val LineColor = Color(0xFF2E2E3A)
internal val SettingsDefaultAccent = Color(0xFF2F70FD)

internal fun contentOn(c: Color): Color = if (c.luminance() > 0.55f) Color.Black else Color.White

/** Tema oscuro de los ajustes; el acento cambia con una transición suave. */
@Composable
internal fun SettingsTheme(accent: Color, content: @Composable () -> Unit) {
  val a by animateColorAsState(accent, tween(400), label = "acento")
  MaterialTheme(
    colorScheme = darkColorScheme(
      primary = a,
      onPrimary = contentOn(a),
      secondary = a,
      onSecondary = contentOn(a),
      background = SettingsBg,
      onBackground = TextHi,
      surface = CardBg,
      onSurface = TextHi,
      surfaceVariant = CardBgHi,
      onSurfaceVariant = TextLo,
      surfaceContainerHigh = CardBgHi,
      surfaceContainerHighest = CardBgHi,
      outline = LineColor,
    ),
    content = content,
  )
}

@Composable
internal fun SectionTitle(text: String, modifier: Modifier = Modifier) {
  Text(
    text,
    color = TextHi,
    fontSize = 20.sp,
    fontWeight = FontWeight.Bold,
    modifier = modifier.padding(top = 14.dp, bottom = 2.dp),
  )
}

@Composable
internal fun SettingsCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
  Column(
    modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(CardBg).padding(16.dp),
    content = content,
  )
}

/** Etiqueta pequeña encima de un grupo de opciones. */
@Composable
internal fun OptionLabel(text: String, hint: String? = null, enabled: Boolean = true) {
  Column(Modifier.alpha(if (enabled) 1f else 0.4f).padding(bottom = 8.dp)) {
    Text(text, color = TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    if (hint != null) Text(hint, color = TextLo, fontSize = 12.sp)
  }
}

@Composable
internal fun Chip(
  text: String,
  selected: Boolean,
  enabled: Boolean = true,
  fontFamily: FontFamily? = null,
  fontWeight: FontWeight? = null,
  onClick: () -> Unit,
) {
  val accent = MaterialTheme.colorScheme.primary
  val bg by animateColorAsState(if (selected) accent.copy(alpha = 0.22f) else CardBgHi, label = "fondoChip")
  val border by animateColorAsState(if (selected) accent else Color.Transparent, label = "bordeChip")
  val shape = RoundedCornerShape(50)
  Box(
    Modifier
      .alpha(if (enabled) 1f else 0.38f)
      .clip(shape)
      .background(bg)
      .border(1.5.dp, border, shape)
      .clickable(enabled = enabled, onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 9.dp),
  ) {
    Text(
      text,
      color = if (selected) TextHi else TextLo,
      fontSize = 14.sp,
      fontWeight = fontWeight ?: if (selected) FontWeight.SemiBold else FontWeight.Medium,
      fontFamily = fontFamily,
      maxLines = 1,
    )
  }
}

/** Fila de chips que se desliza en horizontal si no caben. */
@Composable
internal fun <T> ChipRow(
  options: List<T>,
  selected: T,
  label: (T) -> String,
  enabled: Boolean = true,
  font: (T) -> FontFamily? = { null },
  weight: (T) -> FontWeight? = { null },
  onSelect: (T) -> Unit,
) {
  Row(
    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    options.forEach { o -> Chip(label(o), o == selected, enabled, font(o), weight(o)) { onSelect(o) } }
  }
}

@Composable
internal fun sliderColors() = SliderDefaults.colors(
  thumbColor = MaterialTheme.colorScheme.primary,
  activeTrackColor = MaterialTheme.colorScheme.primary,
  inactiveTrackColor = LineColor,
)

/** Deslizador con título y valor. [onChange] solo actualiza la pantalla; [onDone] guarda al soltar. */
@Composable
internal fun LabeledSlider(
  title: String,
  value: Int,
  range: IntRange,
  unit: String,
  enabled: Boolean = true,
  hint: String? = null,
  onChange: (Int) -> Unit,
  onDone: () -> Unit,
) {
  Column(Modifier.alpha(if (enabled) 1f else 0.4f)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Column(Modifier.weight(1f)) {
        Text(title, color = TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        if (hint != null) Text(hint, color = TextLo, fontSize = 12.sp)
      }
      Text("$value$unit", color = TextLo, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
    Slider(
      value = value.toFloat(),
      onValueChange = { onChange(it.roundToInt().coerceIn(range.first, range.last)) },
      valueRange = range.first.toFloat()..range.last.toFloat(),
      enabled = enabled,
      onValueChangeFinished = onDone,
      colors = sliderColors(),
    )
  }
}

/** Fila con interruptor; toda la fila se puede tocar. */
@Composable
internal fun SwitchRow(
  title: String,
  subtitle: String?,
  checked: Boolean,
  enabled: Boolean = true,
  onChange: (Boolean) -> Unit,
) {
  Row(
    Modifier
      .fillMaxWidth()
      .alpha(if (enabled) 1f else 0.4f)
      .clip(RoundedCornerShape(14.dp))
      .clickable(enabled = enabled) { onChange(!checked) }
      .padding(vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(Modifier.weight(1f)) {
      Text(title, color = TextHi, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
      if (subtitle != null) Text(subtitle, color = TextLo, fontSize = 13.sp)
    }
    Spacer(Modifier.width(12.dp))
    val accent = MaterialTheme.colorScheme.primary
    Switch(
      checked = checked,
      onCheckedChange = onChange,
      enabled = enabled,
      colors = SwitchDefaults.colors(
        checkedThumbColor = contentOn(accent),
        checkedTrackColor = accent,
        checkedBorderColor = accent,
        uncheckedThumbColor = TextLo,
        uncheckedTrackColor = CardBgHi,
        uncheckedBorderColor = LineColor,
      ),
    )
  }
}

/**
 * Tarjeta plegable: cabecera con título y valor actual; el contenido se despliega animado.
 * Con [forceOpen] (por ejemplo, mientras se busca) empieza abierta; al quitarlo vuelve a cerrarse.
 */
@Composable
internal fun CollapsibleSection(
  title: String,
  summary: String,
  forceOpen: Boolean = false,
  content: @Composable ColumnScope.() -> Unit,
) {
  var expanded by rememberSaveable(forceOpen) { mutableStateOf(forceOpen) }
  val angle by animateFloatAsState(
    if (expanded) 180f else 0f,
    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
    label = "flecha",
  )
  Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(CardBg)) {
    Row(
      Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(horizontal = 16.dp, vertical = 15.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(Modifier.weight(1f)) {
        Text(title, color = TextHi, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text(summary, color = TextLo, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      Spacer(Modifier.width(12.dp))
      Chevron(Modifier.size(14.dp).rotate(angle))
    }
    AnimatedVisibility(
      visible = expanded,
      enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
      exit = shrinkVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeOut(),
    ) {
      Column(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content,
      )
    }
  }
}

/** Flecha hacia abajo dibujada a mano (no usamos la librería de iconos). */
@Composable
internal fun Chevron(modifier: Modifier = Modifier, color: Color = TextLo) {
  Canvas(modifier) {
    val w = size.width
    val h = size.height
    val stroke = w * 0.16f
    drawLine(color, Offset(w * 0.1f, h * 0.32f), Offset(w * 0.5f, h * 0.72f), stroke, StrokeCap.Round)
    drawLine(color, Offset(w * 0.5f, h * 0.72f), Offset(w * 0.9f, h * 0.32f), stroke, StrokeCap.Round)
  }
}

/** Círculo de acento con una marca de «hecho». */
@Composable
internal fun CheckBadge(modifier: Modifier = Modifier, size: Int = 26) {
  val accent = MaterialTheme.colorScheme.primary
  val mark = contentOn(accent)
  Canvas(modifier.size(size.dp).clip(CircleShape)) {
    drawCircle(accent)
    val w = this.size.width
    val p = Path().apply {
      moveTo(w * 0.28f, w * 0.52f)
      lineTo(w * 0.44f, w * 0.67f)
      lineTo(w * 0.73f, w * 0.36f)
    }
    drawPath(p, mark, style = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
  }
}

@Composable
internal fun VSpace(dp: Int) = Spacer(Modifier.height(dp.dp))
