package com.nero.musicinterface.editor

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nero.musicinterface.Appearance.Element
import com.nero.musicinterface.Appearance.Placement
import com.nero.musicinterface.tr
import com.nero.musicinterface.ui.FreePiece
import com.nero.musicinterface.ui.FreePlaceholder
import com.nero.musicinterface.ui.LocalPlayerTheme
import com.nero.musicinterface.ui.Playback
import com.nero.musicinterface.ui.freeCenteredAt
import com.nero.musicinterface.ui.freeMeasureWidthPx
import kotlin.math.abs
import kotlin.math.roundToInt

/** Margen entre la pieza y su contorno, y radio del asa de tamaño. */
private val OutlinePad = 4.dp
private val HandleRadius = 8.dp

/**
 * El área del reproductor en modo edición: las piezas del diseño libre (de verdad, o de ejemplo
 * si no hay música), con su contorno, y una capa encima que se queda con todos los toques para
 * que no se active nada: arrastrar mueve, pellizcar o el asa de la esquina cambian el tamaño y
 * tocar elige la pieza.
 */
@Composable
internal fun EditorCanvas(state: EditorState, p: Playback?, art: ImageBitmap?) {
  val view = LocalView.current
  val accent = LocalPlayerTheme.current.accent
  BoxWithConstraints(Modifier.fillMaxSize()) {
    val wPx = constraints.maxWidth
    val hPx = if (constraints.hasBoundedHeight) constraints.maxHeight else wPx * 2
    val full = maxWidth

    if (state.grid) EditorGrid()

    Element.entries.forEach { e ->
      if (state.visible(e)) {
        key(e) { EditablePiece(e, state, p, art, wPx, hPx, full, accent) }
      }
    }

    EditorGuides(state, accent)

    // Capa de gestos: encima de las piezas, así sus botones y barras no reciben nada.
    Box(
      Modifier.fillMaxSize().pointerInput(state) {
        editorGestures(state) { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
      }
    )

    SelectionToolbar(state, accent)
  }
}

@Composable
private fun EditablePiece(
  e: Element,
  state: EditorState,
  p: Playback?,
  art: ImageBitmap?,
  wPx: Int,
  hPx: Int,
  full: Dp,
  accent: Color,
) {
  val target = state.placement(e)
  // Muelle: al imantar, deshacer o restablecer, la pieza salta con suavidad a su sitio.
  val motion = spring<Float>(dampingRatio = 0.72f, stiffness = 1400f)
  val x by animateFloatAsState(target.x, motion, label = "pieceX")
  val y by animateFloatAsState(target.y, motion, label = "pieceY")
  val width by animateFloatAsState(target.width, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium), label = "pieceW")
  val scale by animateFloatAsState(target.scale, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium), label = "pieceS")
  val shown = Placement(x, y, width, scale)

  Box(
    Modifier
      .freeCenteredAt({ Offset(x * wPx, y * hPx) }, freeMeasureWidthPx(e, width, wPx))
      .onSizeChanged { state.sizes[e] = it }
      .sizeIn(minWidth = 32.dp, minHeight = 24.dp),
    contentAlignment = Alignment.Center,
  ) {
    if (p != null && !(e == Element.EXTRAS_ROW && p.extras.size <= 2)) {
      FreePiece(e, p, art, shown, full * width)
    } else {
      FreePlaceholder(e, shown, full * width)
    }
    PieceOutline(e.label, selected = state.selected == e, accent = accent)
  }
}

/** Contorno discontinuo (continuo y con asa si está elegida) y etiqueta con el nombre. */
@Composable
private fun BoxScope.PieceOutline(label: String, selected: Boolean, accent: Color) {
  val strength by animateFloatAsState(if (selected) 1f else 0f, tween(220), label = "outline")
  Canvas(Modifier.matchParentSize()) {
    val pad = OutlinePad.toPx()
    val tl = Offset(-pad, -pad)
    val sz = Size(size.width + 2 * pad, size.height + 2 * pad)
    val r = CornerRadius(10.dp.toPx())
    val dash = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()), 0f)
    if (strength > 0f) drawRoundRect(accent.copy(alpha = 0.14f * strength), tl, sz, r)
    if (strength < 1f) {
      drawRoundRect(accent.copy(alpha = 0.75f * (1f - strength)), tl, sz, r, style = Stroke(width = 1.5.dp.toPx(), pathEffect = dash))
    }
    if (strength > 0f) {
      drawRoundRect(accent.copy(alpha = strength), tl, sz, r, style = Stroke(width = 2.dp.toPx()))
      val c = Offset(size.width + pad, size.height + pad)
      drawCircle(Color.White.copy(alpha = strength), radius = HandleRadius.toPx(), center = c)
      drawCircle(accent.copy(alpha = strength), radius = HandleRadius.toPx() - 2.5.dp.toPx(), center = c)
    }
  }
  Box(Modifier.align(Alignment.TopStart).floatAbove(OutlinePad + 3.dp)) {
    Text(
      label,
      color = if (selected) Color.White else Color.White.copy(alpha = 0.85f),
      fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
      modifier = Modifier
        .clip(RoundedCornerShape(6.dp))
        .background(if (selected) accent else Color.Black.copy(alpha = 0.55f))
        .padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}

/** Coloca el contenido justo encima de la esquina superior izquierda sin ocupar sitio. */
private fun Modifier.floatAbove(gap: Dp): Modifier = layout { measurable, _ ->
  val placeable = measurable.measure(Constraints())
  layout(0, 0) { placeable.place(-OutlinePad.roundToPx(), -placeable.height - gap.roundToPx()) }
}

/** Cuadrícula tenue de 8 columnas (celdas cuadradas) y la línea central algo más marcada. */
@Composable
private fun EditorGrid() {
  Canvas(Modifier.fillMaxSize()) {
    val step = size.width / 8f
    if (step <= 0f) return@Canvas
    val line = Color.White.copy(alpha = 0.08f)
    for (k in 1 until 8) {
      val gx = step * k
      drawLine(if (k == 4) Color.White.copy(alpha = 0.16f) else line, Offset(gx, 0f), Offset(gx, size.height), 1.dp.toPx())
    }
    var gy = step
    while (gy < size.height) {
      drawLine(line, Offset(0f, gy), Offset(size.width, gy), 1.dp.toPx())
      gy += step
    }
  }
}

/** Guías del imán mientras se arrastra (se desvanecen en su sitio al soltar). */
@Composable
private fun EditorGuides(state: EditorState, accent: Color) {
  val gx = state.guideX
  val gy = state.guideY
  val alpha by animateFloatAsState(if (gx != null || gy != null) 1f else 0f, tween(120), label = "guides")
  val last = remember { arrayOfNulls<Float>(2) }
  if (gx != null || gy != null) {
    last[0] = gx
    last[1] = gy
  }
  val lx = last[0]
  val ly = last[1]
  Canvas(Modifier.fillMaxSize()) {
    if (alpha <= 0f) return@Canvas
    val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f)
    val c = accent.copy(alpha = alpha)
    if (lx != null) drawLine(c, Offset(lx, 0f), Offset(lx, size.height), 1.5.dp.toPx(), pathEffect = dash)
    if (ly != null) drawLine(c, Offset(0f, ly), Offset(size.width, ly), 1.5.dp.toPx(), pathEffect = dash)
  }
}

/** Barra flotante sobre la pieza elegida: ocultar, más grande, más pequeño, centrar. */
@Composable
private fun SelectionToolbar(state: EditorState, accent: Color) {
  val sel = state.selected
  // La última elegida, para que la barra se desvanezca en su sitio al soltarla.
  val last = remember { arrayOfNulls<Element>(1) }
  if (sel != null) last[0] = sel
  val piece = last[0] ?: return
  AnimatedVisibility(
    visible = sel != null && state.dragging == null,
    enter = fadeIn(tween(160)) + scaleIn(tween(160), initialScale = 0.9f),
    exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.9f),
    modifier = Modifier.layout { measurable, constraints ->
      val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
      val w = constraints.maxWidth.toFloat()
      val h = constraints.maxHeight.toFloat()
      val r = state.rectOf(piece, w, h, 48.dp.toPx())
      val gap = (OutlinePad + 22.dp).toPx()
      val px = (r.center.x - placeable.width / 2f).coerceIn(0f, (w - placeable.width).coerceAtLeast(0f))
      var py = r.top - gap - placeable.height
      if (py < 0f) py = r.bottom + OutlinePad.toPx() + HandleRadius.toPx() + 10.dp.toPx()
      py = py.coerceIn(0f, (h - placeable.height).coerceAtLeast(0f))
      layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(px.roundToInt(), py.roundToInt()) }
    },
    label = "toolbar",
  ) {
    Row(
      Modifier
        .clip(RoundedCornerShape(16.dp))
        .background(Color(0xF01A1A22))
        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
        .padding(horizontal = 4.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ToolbarAction(tr("Ocultar", "Hide"), Color(0xFFFF8A80)) { state.setShown(piece, false) }
      ToolbarDivider()
      ToolbarAction(tr("Más grande", "Bigger"), accent) { state.resize(piece, 1.1f) }
      ToolbarDivider()
      ToolbarAction(tr("Más pequeño", "Smaller"), accent) { state.resize(piece, 1f / 1.1f) }
      ToolbarDivider()
      ToolbarAction(tr("Centrar", "Center"), accent) { state.centerHorizontally(piece) }
    }
  }
}

@Composable
private fun ToolbarAction(text: String, color: Color, onClick: () -> Unit) {
  Text(
    text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1,
    modifier = Modifier
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .background(color.copy(alpha = 0.16f))
      .padding(horizontal = 9.dp, vertical = 8.dp),
  )
}

@Composable
private fun ToolbarDivider() {
  Box(Modifier.padding(horizontal = 2.dp).width(1.dp).height(18.dp).background(Color.White.copy(alpha = 0.1f)))
}

/**
 * Gestos del editor sobre toda el área: un dedo arrastra la pieza que toques (con imán), dos
 * dedos la cambian de tamaño, el asa de la esquina de la elegida también, y un toque elige (o
 * suelta, si tocas fuera). Arrastrar en un hueco mueve la que esté elegida.
 */
private suspend fun PointerInputScope.editorGestures(state: EditorState, tick: () -> Unit) {
  awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false)
    val w = size.width.toFloat()
    val h = size.height.toFloat()
    val fallback = 48.dp.toPx()
    val minTouch = 44.dp.toPx()
    val threshold = 8.dp.toPx()
    val pad = OutlinePad.toPx()
    val slop = viewConfiguration.touchSlop

    val sel = state.selected?.takeIf { state.visible(it) }
    val onHandle = sel != null && run {
      val r = state.rectOf(sel, w, h, fallback)
      (down.position - Offset(r.right + pad, r.bottom + pad)).getDistance() <= 26.dp.toPx()
    }
    val hit = if (onHandle) sel else state.hitTest(down.position, w, h, fallback, minTouch)
    // Arrastrar en un hueco mueve la pieza elegida (útil si queda tapada por el panel).
    val target: Element? = hit ?: sel
    var started = false
    var pendingPan = Offset.Zero
    var pendingZoom = 1f
    var startPl: Placement? = null
    var pivot = Offset.Zero
    var handleStartDist = 1f
    var center = Offset.Zero
    var lastGuideX: Float? = null
    var lastGuideY: Float? = null

    while (true) {
      val event = awaitPointerEvent()
      val pointers = event.changes.count { it.pressed }
      if (pointers == 0) break
      val t = target ?: continue
      val pan = event.calculatePan()
      val zoom = event.calculateZoom()

      var justStarted = false
      if (!started) {
        pendingPan += pan
        pendingZoom *= zoom
        if (pendingPan.getDistance() < slop && abs(1f - pendingZoom) < 0.03f) continue
        started = true
        justStarted = true
        state.checkpoint()
        state.selected = t
        state.dragging = t
        val pl = state.placement(t)
        startPl = pl
        pivot = Offset(pl.x * w, pl.y * h)
        handleStartDist = (down.position - pivot).getDistance().coerceAtLeast(1f)
        center = pivot + pendingPan
      }

      if (onHandle) {
        val s0 = startPl ?: state.placement(t)
        val pos = (event.changes.firstOrNull { it.id == down.id } ?: event.changes.first()).position
        val f = ((pos - pivot).getDistance() / handleStartDist).coerceIn(0.2f, 5f)
        state.place(t, s0.copy(width = s0.width * f, scale = s0.scale * f))
      } else {
        if (pointers > 1 && zoom != 1f) {
          val cur = state.placement(t)
          state.place(t, cur.copy(width = cur.width * zoom, scale = cur.scale * zoom))
        }
        if (!justStarted) center += pan
        val snap = state.snap(t, center, w, h, threshold, fallback)
        val cur = state.placement(t)
        state.place(t, cur.copy(x = snap.center.x / w, y = snap.center.y / h))
        // Un toque de vibración cada vez que engancha una guía nueva.
        val newX = snap.guideX != null && snap.guideX != lastGuideX
        val newY = snap.guideY != null && snap.guideY != lastGuideY
        if (newX || newY) tick()
        lastGuideX = snap.guideX
        lastGuideY = snap.guideY
        state.guideX = snap.guideX
        state.guideY = snap.guideY
      }
      event.changes.forEach { if (it.positionChanged()) it.consume() }
    }

    if (!started) state.selected = hit
    state.dragging = null
    state.guideX = null
    state.guideY = null
  }
}
