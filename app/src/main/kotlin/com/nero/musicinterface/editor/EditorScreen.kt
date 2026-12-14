package com.nero.musicinterface.editor

import android.media.MediaMetadata
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nero.musicinterface.Appearance
import com.nero.musicinterface.Appearance.Element
import com.nero.musicinterface.FreeDefaults
import com.nero.musicinterface.MusicSession
import com.nero.musicinterface.tr
import com.nero.musicinterface.ui.DefaultPalette
import com.nero.musicinterface.ui.LocalPlayerTheme
import com.nero.musicinterface.ui.PlayerBackground
import com.nero.musicinterface.ui.PlayerClock
import com.nero.musicinterface.ui.PlayerTheme
import com.nero.musicinterface.ui.paletteFrom
import com.nero.musicinterface.ui.rememberPlayback

private val PanelBg = Color(0xF2141419)
private val PanelLine = Color(0xFF2E2E3A)
private val PanelText = Color(0xFFF2F2F5)
private val PanelTextLo = Color(0xFF9A9AA6)

/**
 * Editor del diseño libre a pantalla completa: el fondo y el hueco de la barra de arriba como
 * en el reproductor, las piezas en modo edición y un panel abajo para ocultar/mostrar piezas.
 * `onSave` recibe la apariencia ya con layout = FREE.
 */
@Composable
internal fun EditorScreen(
  session: MusicSession,
  initial: Appearance,
  onSave: (Appearance) -> Unit,
  onCancel: () -> Unit,
) {
  val state = rememberSaveable(saver = EditorStateSaver) { EditorState(initial) }
  val a = state.appearance
  val meta = session.metadata
  val artBitmap = remember(meta) { meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART) }
  val art = remember(artBitmap) { artBitmap?.asImageBitmap() }
  val palette = remember(artBitmap) { artBitmap?.let(::paletteFrom) ?: DefaultPalette }
  // El tema no depende de las posiciones: así arrastrar no redibuja todo el reproductor.
  val look = remember(a) { a.copy(free = FreeDefaults) }
  val theme = remember(look, palette) { PlayerTheme(look, palette) }
  val p = rememberPlayback(session)

  var confirmExit by remember { mutableStateOf(false) }
  val exit: () -> Unit = {
    if (state.dirty) confirmExit = true else onCancel()
  }
  BackHandler {
    if (state.selected != null) state.selected = null else exit()
  }

  // Sin MaterialTheme alrededor de las piezas: así el texto mide lo mismo que en el reproductor.
  CompositionLocalProvider(LocalPlayerTheme provides theme) {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
      PlayerBackground(art, p?.playing == true)

      // Mismos márgenes y barra de 56 dp que el reproductor: las piezas quedan donde quedarán.
      Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
        EditorTopBar(
          state = state,
          onCancel = exit,
          onSave = { onSave(state.appearance.copy(layout = Appearance.Layout.FREE)) },
        )
        PlayerClock()
        Box(Modifier.weight(1f).fillMaxWidth()) {
          EditorCanvas(state, p, art)
          if (p == null) {
            NoMusicHint(
              if (session.hasAccess) tr("Abre YT Music para editar con tu canción", "Open YT Music to edit with your song")
              else tr(
                "Abre YT Music para editar con tu canción\n(falta el permiso «Acceso a notificaciones»)",
                "Open YT Music to edit with your song\n(missing the \"Notification access\" permission)",
              ),
              Modifier.align(Alignment.TopCenter).padding(top = 44.dp),
            )
          }
        }
      }

      EditorPanel(state, Modifier.align(Alignment.BottomCenter))

      if (confirmExit) {
        MaterialTheme(colorScheme = darkColorScheme(primary = theme.accent)) {
          AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text(tr("¿Salir sin guardar?", "Leave without saving?")) },
            text = { Text(tr("Los cambios del diseño libre se perderán.", "Your free layout changes will be lost.")) },
            confirmButton = { TextButton(onClick = { confirmExit = false; onCancel() }) { Text(tr("Salir sin guardar", "Leave without saving")) } },
            dismissButton = { TextButton(onClick = { confirmExit = false }) { Text(tr("Seguir editando", "Keep editing")) } },
          )
        }
      }
    }
  }
}

@Composable
private fun NoMusicHint(text: String, modifier: Modifier = Modifier) {
  Text(
    text, color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center,
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(Color.Black.copy(alpha = 0.6f))
      .padding(horizontal = 14.dp, vertical = 8.dp),
  )
}

/** Hueco de la barra de arriba del reproductor: Cancelar, cuadrícula y Guardar. */
@Composable
private fun EditorTopBar(state: EditorState, onCancel: () -> Unit, onSave: () -> Unit) {
  val accent = LocalPlayerTheme.current.accent
  Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
    Pill(onClick = onCancel, background = Color.White.copy(alpha = 0.13f)) {
      Canvas(Modifier.size(12.dp)) { drawEditorClose(Color.White) }
      Spacer(Modifier.width(8.dp))
      Text(tr("Cancelar", "Cancel"), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
    Spacer(Modifier.weight(1f))
    val gridBg by animateColorAsState(
      if (state.grid) accent.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.13f), tween(200), label = "gridBg",
    )
    Pill(onClick = { state.grid = !state.grid }, background = gridBg) {
      Canvas(Modifier.size(16.dp)) { drawEditorGrid(Color.White) }
      Spacer(Modifier.width(8.dp))
      Text(tr("Cuadrícula", "Grid"), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
    Spacer(Modifier.width(8.dp))
    Pill(onClick = onSave, background = accent) {
      Text(tr("Guardar", "Save"), color = onColor(accent), fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
private fun Pill(onClick: () -> Unit, background: Color, enabled: Boolean = true, content: @Composable () -> Unit) {
  Row(
    Modifier
      .clip(CircleShape)
      .background(background)
      .clickable(enabled = enabled, onClick = onClick)
      .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
      .padding(horizontal = 14.dp, vertical = 9.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) { content() }
}

private fun onColor(c: Color): Color = if (0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue > 0.6f) Color.Black else Color.White

/**
 * Panel de abajo, plegable: Deshacer, Restablecer posiciones y la lista de piezas con su ojo
 * para mostrarlas u ocultarlas. Mientras arrastras se vuelve casi transparente.
 */
@Composable
private fun EditorPanel(state: EditorState, modifier: Modifier = Modifier) {
  val accent = LocalPlayerTheme.current.accent
  val fade by animateFloatAsState(if (state.dragging != null) 0.25f else 1f, tween(180), label = "panelFade")
  val chevron by animateFloatAsState(if (state.panelOpen) 0f else 180f, tween(250), label = "panelChevron")
  val shape = RoundedCornerShape(24.dp)
  Column(
    modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(horizontal = 10.dp, vertical = 8.dp)
      .graphicsLayer { alpha = fade }
      .clip(shape)
      .background(PanelBg)
      .border(1.dp, PanelLine, shape),
  ) {
    Row(
      Modifier.fillMaxWidth().padding(start = 6.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { state.panelOpen = !state.panelOpen }.padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Canvas(Modifier.size(14.dp).rotate(chevron)) { drawEditorChevronDown(PanelText) }
        Spacer(Modifier.width(10.dp))
        val shown = Element.entries.count { state.visible(it) }
        Text(
          tr("Piezas · $shown de ${Element.entries.size}", "Pieces · $shown of ${Element.entries.size}"), color = PanelText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
          maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
      }
      Pill(onClick = { state.undo() }, background = Color.White.copy(alpha = 0.08f), enabled = state.canUndo) {
        Canvas(Modifier.size(14.dp)) { drawEditorUndo(PanelText) }
        Spacer(Modifier.width(6.dp))
        Text(tr("Deshacer", "Undo"), color = PanelText, fontSize = 13.sp)
      }
    }
    AnimatedVisibility(
      visible = state.panelOpen,
      enter = expandVertically(tween(260)) + fadeIn(tween(200)),
      exit = shrinkVertically(tween(220)) + fadeOut(tween(160)),
    ) {
      Column(
        Modifier
          .fillMaxWidth()
          .heightIn(max = 236.dp)
          .verticalScroll(rememberScrollState())
          .padding(start = 10.dp, end = 10.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          tr(
            "Arrastra para mover · pellizca o usa la esquina para cambiar el tamaño · toca para elegir · arrastrar en un hueco mueve la elegida",
            "Drag to move · pinch or use the corner to resize · tap to select · drag on empty space to move the selected one",
          ),
          color = PanelTextLo, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        )
        Element.entries.chunked(2).forEach { pair ->
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            pair.forEach { e -> PieceRow(e, state, accent, Modifier.weight(1f)) }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
          }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
          Pill(onClick = { state.resetPositions() }, background = Color.White.copy(alpha = 0.08f)) {
            Text(tr("Restablecer posiciones", "Reset positions"), color = PanelText, fontSize = 13.sp, maxLines = 1)
          }
        }
      }
    }
  }
}

/** Una pieza en la lista: el ojo la muestra u oculta; tocar el nombre la elige (o la muestra si está oculta). */
@Composable
private fun PieceRow(e: Element, state: EditorState, accent: Color, modifier: Modifier = Modifier) {
  val visible = state.visible(e)
  val selected = state.selected == e
  val bg by animateColorAsState(
    when {
      selected -> accent.copy(alpha = 0.28f)
      visible -> Color.White.copy(alpha = 0.07f)
      else -> Color.White.copy(alpha = 0.03f)
    },
    tween(200), label = "pieceRowBg",
  )
  val contentAlpha by animateFloatAsState(if (visible) 1f else 0.4f, tween(200), label = "pieceRowAlpha")
  Row(
    modifier
      .clip(RoundedCornerShape(14.dp))
      .background(bg)
      .clickable { if (visible) state.selected = e else state.setShown(e, true) }
      .padding(end = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      Modifier.size(40.dp).clip(CircleShape).clickable { state.setShown(e, !visible) },
      contentAlignment = Alignment.Center,
    ) {
      Canvas(Modifier.size(20.dp).graphicsLayer { alpha = 0.4f + 0.6f * contentAlpha }) { drawEditorEye(PanelText, open = visible) }
    }
    Text(
      e.label, color = PanelText.copy(alpha = contentAlpha), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
  }
}

// ---------- Iconos del editor (dibujados, sin dependencia de iconos) ----------

private fun DrawScope.drawEditorClose(c: Color) {
  val sw = size.width * 0.16f
  drawLine(c, Offset.Zero, Offset(size.width, size.height), sw, StrokeCap.Round)
  drawLine(c, Offset(size.width, 0f), Offset(0f, size.height), sw, StrokeCap.Round)
}

private fun DrawScope.drawEditorGrid(c: Color) {
  val sw = size.width * 0.09f
  val s = size.width
  drawRoundRect(c, Offset(sw / 2, sw / 2), Size(s - sw, s - sw), androidx.compose.ui.geometry.CornerRadius(s * 0.15f), style = Stroke(sw))
  drawLine(c, Offset(s / 3, sw), Offset(s / 3, s - sw), sw)
  drawLine(c, Offset(2 * s / 3, sw), Offset(2 * s / 3, s - sw), sw)
  drawLine(c, Offset(sw, s / 3), Offset(s - sw, s / 3), sw)
  drawLine(c, Offset(sw, 2 * s / 3), Offset(s - sw, 2 * s / 3), sw)
}

private fun DrawScope.drawEditorChevronDown(c: Color) {
  val sw = size.width * 0.14f
  val s = size.width
  drawLine(c, Offset(s * 0.15f, s * 0.35f), Offset(s * 0.5f, s * 0.7f), sw, StrokeCap.Round)
  drawLine(c, Offset(s * 0.5f, s * 0.7f), Offset(s * 0.85f, s * 0.35f), sw, StrokeCap.Round)
}

private fun DrawScope.drawEditorUndo(c: Color) {
  val s = size.width
  val sw = s * 0.12f
  drawArc(c, 200f, 250f, false, Offset(s * 0.18f, s * 0.18f), Size(s * 0.7f, s * 0.7f), style = Stroke(sw, cap = StrokeCap.Round))
  val tip = Path().apply {
    moveTo(s * 0.02f, s * 0.28f); lineTo(s * 0.36f, s * 0.26f); lineTo(s * 0.16f, s * 0.58f); close()
  }
  drawPath(tip, c)
}

/** Ojo abierto (pieza visible) o tachado (oculta). */
private fun DrawScope.drawEditorEye(c: Color, open: Boolean) {
  val w = size.width
  val h = size.height
  val sw = w * 0.09f
  val lens = Path().apply {
    moveTo(w * 0.04f, h * 0.5f)
    quadraticTo(w * 0.5f, h * 0.02f, w * 0.96f, h * 0.5f)
    quadraticTo(w * 0.5f, h * 0.98f, w * 0.04f, h * 0.5f)
    close()
  }
  drawPath(lens, c, style = Stroke(sw))
  if (open) {
    drawCircle(c, radius = w * 0.15f, center = Offset(w / 2, h / 2))
  } else {
    drawLine(c, Offset(w * 0.12f, h * 0.12f), Offset(w * 0.88f, h * 0.88f), sw, StrokeCap.Round)
  }
}
