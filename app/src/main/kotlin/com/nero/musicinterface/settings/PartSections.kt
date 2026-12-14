package com.nero.musicinterface.settings

import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nero.musicinterface.Appearance
import com.nero.musicinterface.tr
import java.text.Normalizer
import kotlin.math.roundToInt

/** Cambia la apariencia y la guarda. */
internal typealias Edit = ((Appearance) -> Appearance) -> Unit

private val CondensedFamily = FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL))

private fun fontFamilyOf(f: Appearance.FontChoice): FontFamily = when (f) {
  Appearance.FontChoice.DEFAULT -> FontFamily.Default
  Appearance.FontChoice.SERIF -> FontFamily.Serif
  Appearance.FontChoice.MONO -> FontFamily.Monospace
  Appearance.FontChoice.CONDENSED -> CondensedFamily
  Appearance.FontChoice.CURSIVE -> FontFamily.Cursive
}

/** Colores de muestra para el acento fijo (ARGB). */
private val Swatches: List<Long> = listOf(
  0xFF2F70FD, 0xFF4FC3F7, 0xFF00BFA5, 0xFF43D17A,
  0xFFB2E05A, 0xFFFFD54F, 0xFFFFA040, 0xFFFF6B4A,
  0xFFFF4D6D, 0xFFFF6FB5, 0xFFD36BFF, 0xFF8C6CFF,
  0xFF5C6BC0, 0xFFA1887F, 0xFFB0BEC5, 0xFFFFFFFF,
)

private fun Color.toArgbLong(): Long = toArgb().toLong() and 0xFFFFFFFFL

private val ScaleLabels = mapOf(Appearance.Scale.S to "S", Appearance.Scale.M to "M", Appearance.Scale.L to "L")

/** Quita tildes y pasa a minúsculas, para que «diseno» encuentre «Diseño». */
private fun fold(s: String): String =
  Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

private val SeekSecondsOptions = listOf(5, 10, 15, 30)

private fun weightOf(w: Appearance.Weight): FontWeight = when (w) {
  Appearance.Weight.LIGHT -> FontWeight.Light
  Appearance.Weight.MEDIUM -> FontWeight.Medium
  Appearance.Weight.BOLD -> FontWeight.Bold
  Appearance.Weight.BLACK -> FontWeight.Black
}

/**
 * Todas las secciones de ajuste por partes. [edit] cambia y guarda al momento; [live] solo
 * actualiza la pantalla mientras arrastras un deslizador y [commit] guarda al soltarlo.
 * Con [query] solo quedan las secciones cuyo título u opciones lo contienen, ya abiertas.
 */
@Composable
internal fun CustomizeSections(
  a: Appearance,
  edit: Edit,
  live: Edit,
  commit: () -> Unit,
  query: String = "",
  openEditor: () -> Unit = {},
) {
  val q = fold(query.trim())
  val searching = q.isNotEmpty()
  fun shows(words: List<String>): Boolean = !searching || words.any { fold(it).contains(q) }

  // Palabras por las que se encuentra cada sección: su título y lo que se ve dentro.
  val kDesign = listOf(tr("Diseño", "Layout"), tr("Abrir editor libre", "Open free editor"), tr("Arrastra y coloca cada pieza", "Drag and place each piece")) +
    Appearance.Layout.entries.flatMap { listOf(it.label, it.description) }
  val kPieces = listOf(tr("Piezas", "Pieces"), tr("Mostrar todas", "Show all"), tr("Ocultar", "Hide")) + Appearance.Element.entries.map { it.label }
  val kBackground = listOf(tr("Fondo", "Background"), tr("Desenfoque", "Blur"), tr("Oscurecer", "Darken"), tr("Partículas", "Particles")) + Appearance.Background.entries.map { it.label }
  val kColor = listOf(tr("Color", "Color"), tr("Acento", "Accent"), tr("Tono", "Hue")) + Appearance.AccentMode.entries.map { it.label }
  val kSeek = listOf(tr("Barra de progreso", "Progress bar"), tr("Grosor", "Thickness")) + Appearance.SeekBarStyle.entries.map { it.label }
  val kButtons = listOf(tr("Botones", "Buttons"), tr("Estilo", "Style"), tr("Tamaño", "Size")) + Appearance.ButtonStyle.entries.map { it.label }
  val kText = listOf(
    tr("Texto", "Text"), tr("Fuente", "Font"), tr("Tamaño del título", "Title size"), tr("Alineación", "Alignment"), tr("Color del título", "Title color"), tr("Grosor del título", "Title weight"),
    tr("Desplazar títulos largos", "Scroll long titles"), tr("Tiempo restante", "Time remaining"),
  ) + Appearance.FontChoice.entries.map { it.label } + Appearance.TextAlignChoice.entries.map { it.label } +
    Appearance.TextColor.entries.map { it.label } + Appearance.Weight.entries.map { it.label }
  val kShape = listOf(tr("Forma", "Shape"), tr("Esquinas", "Corners"))
  val kClock = listOf(tr("Reloj", "Clock"), tr("Hora", "Time"), tr("Fecha", "Date")) + Appearance.ClockStyle.entries.map { it.label }
  val kElements = listOf(tr("Elementos", "Elements"), tr("Cabecera", "Header"), tr("Tiempos", "Times"), tr("Repetir y No me gusta", "Repeat and Dislike"), tr("Volumen", "Volume"), tr("Resplandor", "Glow"), tr("Temporizador luna", "Sleep timer moon"), tr("Cola", "Queue"), tr("Desbloquear", "Unlock"))
  val kGestures = listOf(
    tr("Gestos", "Gestures"), tr("Doble toque", "Double tap"), tr("Segundos", "Seconds"), tr("Deslizar para cambiar", "Swipe to change"), tr("Deslizar hacia arriba", "Swipe up"), tr("Cola", "Queue"),
    tr("Tocar la portada", "Tap the cover"), tr("Vibración", "Vibration"),
  )
  val kScreen = listOf(tr("Pantalla", "Screen"), tr("Mantener encendida", "Keep screen on"), tr("Atenuar en pausa", "Dim when paused"))
  val kAnim = listOf(tr("Animaciones", "Animations"), tr("Velocidad", "Speed"), tr("Al cambiar de canción", "On song change"), tr("Al aparecer", "On appear"), tr("Movimiento de la portada", "Cover motion")) +
    Appearance.Speed.entries.map { it.label } + Appearance.SongTransition.entries.map { it.label } +
    Appearance.Entrance.entries.map { it.label } + Appearance.CoverMotion.entries.map { it.label }

  val all = listOf(kDesign, kPieces, kBackground, kColor, kSeek, kButtons, kText, kShape, kClock, kElements, kGestures, kScreen, kAnim)
  val open = searching

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    if (searching && all.none { shows(it) }) {
      Text(
        tr("Ningún ajuste coincide con «${query.trim()}».", "No setting matches “${query.trim()}”."),
        color = TextLo,
        fontSize = 14.sp,
        modifier = Modifier.padding(vertical = 8.dp),
      )
    }

    if (shows(kDesign)) CollapsibleSection(tr("Diseño", "Layout"), a.layout.label, open) {
      Appearance.Layout.entries.forEach { l ->
        LayoutOption(a.copy(layout = l), selected = a.layout == l) { edit { it.copy(layout = l) } }
        if (l == Appearance.Layout.FREE) {
          // Al abrir el editor se pasa al diseño libre, que es el que se edita.
          FreeEditorButton {
            if (a.layout != Appearance.Layout.FREE) edit { it.copy(layout = Appearance.Layout.FREE) }
            openEditor()
          }
        }
      }
    }

    if (shows(kPieces)) {
      val hiddenCount = a.hidden.size
      CollapsibleSection(
        tr("Piezas", "Pieces"),
        when (hiddenCount) {
          0 -> tr("Todas a la vista", "All visible")
          1 -> tr("1 oculta", "1 hidden")
          else -> tr("$hiddenCount ocultas", "$hiddenCount hidden")
        },
        open,
      ) {
        Column {
          Appearance.Element.entries.forEach { e ->
            SwitchRow(e.label, null, a.isShown(e)) { v ->
              edit { it.copy(hidden = if (v) it.hidden - e else it.hidden + e) }
            }
          }
        }
        TextButton(onClick = { edit { it.copy(hidden = emptySet()) } }, enabled = hiddenCount > 0) {
          Text(tr("Mostrar todas", "Show all"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
      }
    }

    if (shows(kBackground)) CollapsibleSection(tr("Fondo", "Background"), a.background.label + (if (a.particles) tr(" · Partículas", " · Particles") else ""), open) {
      ChipRow(Appearance.Background.entries, a.background, { it.label }) { b -> edit { it.copy(background = b) } }
      val blurOn = a.background == Appearance.Background.BLUR_ART
      LabeledSlider(
        title = tr("Desenfoque", "Blur"),
        value = a.backgroundBlur,
        range = 0..150,
        unit = " dp",
        enabled = blurOn,
        hint = if (blurOn) null else tr("Solo con «${Appearance.Background.BLUR_ART.label}»", "Only with “${Appearance.Background.BLUR_ART.label}”"),
        onChange = { v -> live { it.copy(backgroundBlur = v) } },
        onDone = commit,
      )
      val dimOn = a.background != Appearance.Background.BLACK
      LabeledSlider(
        title = tr("Oscurecer", "Darken"),
        value = a.backgroundDim,
        range = 0..100,
        unit = " %",
        enabled = dimOn,
        hint = if (dimOn) null else tr("No se aplica al negro AMOLED", "Doesn't apply to AMOLED black"),
        onChange = { v -> live { it.copy(backgroundDim = v) } },
        onDone = commit,
      )
      SwitchRow(tr("Partículas", "Particles"), tr("Puntos de los colores de la carátula flotando", "Floating dots in the cover art's colors"), a.particles) { v -> edit { it.copy(particles = v) } }
    }

    if (shows(kColor)) CollapsibleSection(tr("Color", "Color"), a.accent.label, open) {
      ChipRow(Appearance.AccentMode.entries, a.accent, { it.label }) { m -> edit { it.copy(accent = m) } }
      AnimatedVisibility(
        visible = a.accent == Appearance.AccentMode.CUSTOM,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          SwatchGrid(a.accentColor) { c -> edit { it.copy(accent = Appearance.AccentMode.CUSTOM, accentColor = c) } }
          HueSlider(a.accentColor, onChange = { c -> live { it.copy(accentColor = c) } }, onDone = commit)
        }
      }
    }

    if (shows(kSeek)) CollapsibleSection(tr("Barra de progreso", "Progress bar"), "${a.seekBar.label} · ${a.seekThickness.label}", open) {
      Column {
        OptionLabel(tr("Estilo", "Style"))
        ChipRow(Appearance.SeekBarStyle.entries, a.seekBar, { it.label }) { s -> edit { it.copy(seekBar = s) } }
      }
      Column {
        OptionLabel(tr("Grosor", "Thickness"))
        ChipRow(Appearance.Scale.entries, a.seekThickness, { "${ScaleLabels[it]} · ${it.label}" }) { s -> edit { it.copy(seekThickness = s) } }
      }
    }

    if (shows(kButtons)) CollapsibleSection(tr("Botones", "Buttons"), "${a.buttons.label} · ${a.buttonSize.label}", open) {
      Column {
        OptionLabel(tr("Estilo", "Style"))
        ChipRow(Appearance.ButtonStyle.entries, a.buttons, { it.label }) { s -> edit { it.copy(buttons = s) } }
      }
      Column {
        OptionLabel(tr("Tamaño", "Size"))
        ChipRow(Appearance.Scale.entries, a.buttonSize, { "${ScaleLabels[it]} · ${it.label}" }) { s -> edit { it.copy(buttonSize = s) } }
      }
    }

    if (shows(kText)) CollapsibleSection(tr("Texto", "Text"), "${a.font.label} · ${a.titleWeight.label} · ${a.textAlign.label}", open) {
      Column {
        OptionLabel(tr("Fuente", "Font"))
        ChipRow(Appearance.FontChoice.entries, a.font, { it.label }, font = ::fontFamilyOf) { f -> edit { it.copy(font = f) } }
      }
      Column {
        OptionLabel(tr("Tamaño del título", "Title size"))
        ChipRow(Appearance.Scale.entries, a.titleSize, { "${ScaleLabels[it]} · ${it.label}" }) { s -> edit { it.copy(titleSize = s) } }
      }
      Column {
        OptionLabel(tr("Grosor del título", "Title weight"))
        ChipRow(Appearance.Weight.entries, a.titleWeight, { it.label }, weight = ::weightOf) { w -> edit { it.copy(titleWeight = w) } }
      }
      Column {
        OptionLabel(tr("Color del título", "Title color"))
        ChipRow(Appearance.TextColor.entries, a.titleColor, { it.label }) { c -> edit { it.copy(titleColor = c) } }
      }
      Column {
        OptionLabel(tr("Alineación", "Alignment"))
        ChipRow(Appearance.TextAlignChoice.entries, a.textAlign, { it.label }) { t -> edit { it.copy(textAlign = t) } }
      }
      Column {
        SwitchRow(tr("Desplazar títulos largos", "Scroll long titles"), tr("Se mueven solos en vez de cortarse con «…»", "They scroll on their own instead of being cut off with “…”"), a.marquee) { v -> edit { it.copy(marquee = v) } }
        SwitchRow(tr("Tiempo restante", "Time remaining"), tr("A la derecha, lo que queda (−01:23) en vez de la duración", "On the right, the time left (−01:23) instead of the length"), a.showRemaining) { v ->
          edit { it.copy(showRemaining = v) }
        }
      }
    }

    if (shows(kShape)) CollapsibleSection(tr("Forma", "Shape"), tr("Esquinas de ${a.cornerRadius} dp", "${a.cornerRadius} dp corners"), open) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
          LabeledSlider(
            title = tr("Esquinas", "Corners"),
            value = a.cornerRadius,
            range = 0..48,
            unit = " dp",
            onChange = { v -> live { it.copy(cornerRadius = v) } },
            onDone = commit,
          )
        }
        Spacer(Modifier.width(16.dp))
        // Muestra en vivo: un cuadrado de 96 dp con las esquinas elegidas.
        Box(
          Modifier
            .size(96.dp)
            .clip(RoundedCornerShape(a.cornerRadius.dp))
            .background(Brush.linearGradient(listOf(Color(0xFFE2557A), Color(0xFF6C3FD8)))),
        )
      }
    }

    if (shows(kClock)) CollapsibleSection(tr("Reloj", "Clock"), a.clock.label, open) {
      ChipRow(Appearance.ClockStyle.entries, a.clock, { it.label }) { c -> edit { it.copy(clock = c) } }
    }

    if (shows(kElements)) CollapsibleSection(tr("Elementos", "Elements"), tr("Qué se ve en el reproductor", "What the player shows"), open) {
      Column {
        SwitchRow(tr("Cabecera", "Header"), tr("Reproductor y salida de audio arriba", "Player and audio output at the top"), a.showHeader) { v -> edit { it.copy(showHeader = v) } }
        SwitchRow(tr("Tiempos", "Times"), tr("Transcurrido y total junto a la barra", "Elapsed and total next to the bar"), a.showTimes) { v -> edit { it.copy(showTimes = v) } }
        SwitchRow(tr("Repetir y No me gusta", "Repeat and Dislike"), tr("Botones extra debajo de los controles", "Extra buttons below the controls"), a.showExtras) { v -> edit { it.copy(showExtras = v) } }
        SwitchRow(tr("Volumen", "Volume"), tr("Barra de volumen debajo del reproductor", "Volume bar below the player"), a.showVolume) { v -> edit { it.copy(showVolume = v) } }
        SwitchRow(tr("Botón del temporizador", "Sleep timer button"), tr("La luna de arriba, para apagar la música al rato", "The moon at the top, to stop the music after a while"), a.showSleepButton) { v -> edit { it.copy(showSleepButton = v) } }
        SwitchRow(tr("Botón de la cola", "Queue button"), tr("Arriba; si lo quitas, desliza hacia arriba para ver la cola", "At the top; without it, swipe up to see the queue"), a.showQueueButton) { v -> edit { it.copy(showQueueButton = v) } }
        SwitchRow(tr("Botón Desbloquear", "Unlock button"), tr("Arriba a la izquierda; puedes desbloquear igual con la huella", "Top left; you can still unlock with your fingerprint"), a.showUnlockButton) { v -> edit { it.copy(showUnlockButton = v) } }
        SwitchRow(tr("Resplandor", "Glow"), tr("Halo de color detrás de la portada", "Colored halo behind the cover"), a.glow) { v -> edit { it.copy(glow = v) } }
      }
    }

    if (shows(kGestures)) CollapsibleSection(
      tr("Gestos", "Gestures"),
      if (a.doubleTapSeek) tr("Doble toque: ${a.seekSeconds} s", "Double tap: ${a.seekSeconds} s") else tr("Doble toque apagado", "Double tap off"),
      open,
    ) {
      Column {
        SwitchRow(tr("Doble toque para saltar", "Double tap to skip"), tr("A la izquierda atrasa; a la derecha adelanta", "Left side rewinds; right side skips ahead"), a.doubleTapSeek) { v ->
          edit { it.copy(doubleTapSeek = v) }
        }
        Spacer(Modifier.height(8.dp))
        OptionLabel(tr("Segundos por salto", "Seconds per skip"), enabled = a.doubleTapSeek)
        ChipRow(SeekSecondsOptions, a.seekSeconds, { "$it s" }, enabled = a.doubleTapSeek) { s -> edit { it.copy(seekSeconds = s) } }
      }
      Column {
        SwitchRow(tr("Deslizar para cambiar", "Swipe to change"), tr("Desliza la portada para pasar de canción", "Swipe the cover to change songs"), a.swipe) { v -> edit { it.copy(swipe = v) } }
        SwitchRow(tr("Deslizar hacia arriba", "Swipe up"), tr("Abre la cola de reproducción", "Opens the play queue"), a.swipeUpQueue) { v -> edit { it.copy(swipeUpQueue = v) } }
        SwitchRow(tr("Tocar la portada", "Tap the cover"), tr("Pausa o reanuda la música", "Pauses or resumes the music"), a.tapCoverToggle) { v -> edit { it.copy(tapCoverToggle = v) } }
        SwitchRow(tr("Vibración", "Vibration"), tr("Un toque suave al pulsar y en los gestos", "A soft buzz on taps and gestures"), a.haptics) { v -> edit { it.copy(haptics = v) } }
      }
    }

    if (shows(kScreen)) CollapsibleSection(
      tr("Pantalla", "Screen"),
      when {
        a.keepScreenOn && a.dimWhenPaused -> tr("Siempre encendida · Atenuar en pausa", "Always on · Dim when paused")
        a.keepScreenOn -> tr("Siempre encendida", "Always on")
        a.dimWhenPaused -> tr("Atenuar en pausa", "Dim when paused")
        else -> tr("Como el sistema", "Same as system")
      },
      open,
    ) {
      Column {
        SwitchRow(tr("Mantener encendida", "Keep screen on"), tr("La pantalla no se apaga mientras suena", "The screen stays on while music plays"), a.keepScreenOn) { v -> edit { it.copy(keepScreenOn = v) } }
        SwitchRow(tr("Atenuar en pausa", "Dim when paused"), tr("Baja el brillo tras unos segundos en pausa (ahorra en AMOLED)", "Lowers the brightness after a few seconds paused (saves power on AMOLED)"), a.dimWhenPaused) { v ->
          edit { it.copy(dimWhenPaused = v) }
        }
      }
    }

    if (shows(kAnim)) CollapsibleSection(
      tr("Animaciones", "Animations"),
      if (a.animations) "${a.animSpeed.label} · ${a.songTransition.label}" else tr("Desactivadas", "Off"),
      open,
    ) {
      SwitchRow(tr("Animaciones", "Animations"), tr("Si las apagas, todo queda quieto", "Turn them off and everything stays still"), a.animations) { v -> edit { it.copy(animations = v) } }
      val on = a.animations
      Column {
        OptionLabel(tr("Velocidad", "Speed"), enabled = on)
        ChipRow(Appearance.Speed.entries, a.animSpeed, { it.label }, enabled = on) { s -> edit { it.copy(animSpeed = s) } }
      }
      Column {
        OptionLabel(tr("Al cambiar de canción", "On song change"), enabled = on)
        ChipRow(Appearance.SongTransition.entries, a.songTransition, { it.label }, enabled = on) { s -> edit { it.copy(songTransition = s) } }
      }
      Column {
        OptionLabel(tr("Al aparecer", "On appear"), enabled = on)
        ChipRow(Appearance.Entrance.entries, a.entrance, { it.label }, enabled = on) { e -> edit { it.copy(entrance = e) } }
      }
      Column {
        OptionLabel(tr("Movimiento de la portada", "Cover motion"), enabled = on)
        ChipRow(Appearance.CoverMotion.entries, a.coverMotion, { it.label }, enabled = on) { m -> edit { it.copy(coverMotion = m) } }
      }
    }
  }
}

/** Botón grande para abrir el editor libre. */
@Composable
private fun FreeEditorButton(onClick: () -> Unit) {
  val accent = MaterialTheme.colorScheme.primary
  Button(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 6.dp),
    shape = RoundedCornerShape(18.dp),
    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = contentOn(accent)),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(tr("Abrir editor libre", "Open free editor"), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
      Text(tr("Arrastra y coloca cada pieza", "Drag and place each piece"), fontSize = 13.sp, color = contentOn(accent).copy(alpha = 0.75f))
    }
  }
}

/** Opción de diseño: esquema, nombre y descripción. */
@Composable
private fun LayoutOption(preview: Appearance, selected: Boolean, onClick: () -> Unit) {
  val accent = MaterialTheme.colorScheme.primary
  val border by animateColorAsState(if (selected) accent else Color.Transparent, label = "bordeDiseño")
  val bg by animateColorAsState(if (selected) accent.copy(alpha = 0.10f) else CardBgHi, label = "fondoDiseño")
  val shape = RoundedCornerShape(18.dp)
  Row(
    Modifier
      .fillMaxWidth()
      .clip(shape)
      .background(bg)
      .border(2.dp, border, shape)
      .clickable(onClick = onClick)
      .padding(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    MiniPreview(preview, Modifier.width(48.dp).aspectRatio(0.66f).clip(RoundedCornerShape(10.dp)))
    Spacer(Modifier.width(14.dp))
    Column(Modifier.weight(1f)) {
      Text(preview.layout.label, color = TextHi, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
      Text(preview.layout.description, color = TextLo, fontSize = 13.sp)
    }
    AnimatedVisibility(visible = selected) { CheckBadge(Modifier.padding(start = 8.dp), size = 22) }
  }
}

/** Muestras de color en dos filas de ocho. */
@Composable
private fun SwatchGrid(current: Long, onPick: (Long) -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Swatches.chunked(8).forEach { row ->
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        row.forEach { c ->
          val selected = (c and 0xFFFFFFFFL) == (current and 0xFFFFFFFFL)
          Box(
            Modifier
              .size(32.dp)
              .clip(CircleShape)
              .clickable { onPick(c) }
              .border(if (selected) 3.dp else 1.dp, if (selected) TextHi else Color.White.copy(alpha = 0.12f), CircleShape)
              .padding(if (selected) 5.dp else 0.dp)
              .clip(CircleShape)
              .background(Color(c)),
          )
        }
      }
    }
  }
}

/** Deslizador de tono sobre un arcoíris; conserva la saturación y el brillo del color actual. */
@Composable
private fun HueSlider(current: Long, onChange: (Long) -> Unit, onDone: () -> Unit) {
  val hsv = FloatArray(3)
  android.graphics.Color.colorToHSV(current.toInt(), hsv)
  // Con blancos o grises el tono no se notaría: se sube la saturación.
  val sat = if (hsv[1] < 0.25f) 0.75f else hsv[1]
  val value = if (hsv[2] < 0.45f) 0.9f else hsv[2]
  val rainbow = remember { (0..6).map { Color.hsv(it * 60f % 360f, 0.8f, 1f) } }
  Column {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(tr("Tono", "Hue"), color = TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
      Text("${hsv[0].roundToInt()}°", color = TextLo, fontSize = 14.sp)
    }
    Box(contentAlignment = Alignment.Center) {
      Box(
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp)
          .height(10.dp)
          .clip(RoundedCornerShape(50))
          .background(Brush.horizontalGradient(rainbow)),
      )
      Slider(
        value = hsv[0],
        onValueChange = { h -> onChange(Color.hsv(h.coerceIn(0f, 359.9f), sat, value).toArgbLong()) },
        valueRange = 0f..360f,
        onValueChangeFinished = onDone,
        colors = SliderDefaults.colors(
          thumbColor = Color(current),
          activeTrackColor = Color.Transparent,
          inactiveTrackColor = Color.Transparent,
          activeTickColor = Color.Transparent,
          inactiveTickColor = Color.Transparent,
        ),
      )
    }
  }
}
