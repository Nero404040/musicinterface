package com.nero.musicinterface.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntSize
import com.nero.musicinterface.Appearance
import com.nero.musicinterface.Appearance.Element
import com.nero.musicinterface.Appearance.Placement
import com.nero.musicinterface.FreeDefaults
import com.nero.musicinterface.ui.isFreeVisible
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round

/** Cuántos pasos guarda «Deshacer». */
private const val MaxUndo = 60

/** Resultado de imantar una pieza: centro final (px) y las guías que hay que pintar (o null). */
internal data class EditorSnap(val center: Offset, val guideX: Float?, val guideY: Float?)

/**
 * Todo lo que cambia mientras editas el diseño libre: la apariencia en curso, el historial para
 * deshacer, la pieza elegida, las guías de imán y el tamaño medido de cada pieza.
 */
internal class EditorState(val initial: Appearance, current: Appearance = initial) {
  var appearance by mutableStateOf(current)
  private val history = mutableStateListOf<Appearance>()
  val canUndo: Boolean get() = history.isNotEmpty()

  var selected by mutableStateOf<Element?>(null)
  /** Pieza que se está arrastrando o redimensionando ahora mismo. */
  var dragging by mutableStateOf<Element?>(null)
  var grid by mutableStateOf(false)
  var panelOpen by mutableStateOf(false)
  /** Guías visibles mientras se arrastra (px dentro del área del reproductor). */
  var guideX by mutableStateOf<Float?>(null)
  var guideY by mutableStateOf<Float?>(null)
  /** Tamaño medido (px) de cada pieza en pantalla. */
  val sizes = mutableStateMapOf<Element, IntSize>()

  val dirty: Boolean get() = appearance != initial

  fun placement(e: Element): Placement = appearance.free[e] ?: FreeDefaults[e] ?: Placement(0.5f, 0.5f, 0.5f)

  fun visible(e: Element): Boolean = appearance.isFreeVisible(e)

  /** Guarda el estado actual para poder deshacer el cambio que viene. */
  fun checkpoint() {
    if (history.lastOrNull() != appearance) history.add(appearance)
    while (history.size > MaxUndo) history.removeAt(0)
  }

  fun undo() {
    val last = history.removeLastOrNull() ?: return
    appearance = last
    if (selected?.let { !visible(it) } == true) selected = null
  }

  /** Cambia la colocación sin guardar paso de deshacer (para los gestos, que lo guardan al empezar). */
  fun place(e: Element, pl: Placement) {
    appearance = appearance.copy(free = appearance.free + (e to pl.clamped()))
  }

  fun resize(e: Element, factor: Float) {
    checkpoint()
    val pl = placement(e)
    place(e, pl.copy(width = pl.width * factor, scale = pl.scale * factor))
  }

  fun centerHorizontally(e: Element) {
    checkpoint()
    place(e, placement(e).copy(x = 0.5f))
  }

  /** Muestra u oculta una pieza. Al mostrarla enciende también su interruptor general (cabecera, tiempos…). */
  fun setShown(e: Element, show: Boolean) {
    checkpoint()
    val a = appearance
    appearance = if (show) {
      a.copy(
        hidden = a.hidden - e,
        showHeader = a.showHeader || e == Element.HEADER,
        showTimes = a.showTimes || e == Element.TIMES,
        showExtras = a.showExtras || e == Element.EXTRAS_ROW,
        showVolume = a.showVolume || e == Element.VOLUME,
      )
    } else {
      a.copy(hidden = a.hidden + e)
    }
    if (!show && selected == e) selected = null
  }

  fun resetPositions() {
    checkpoint()
    appearance = appearance.copy(free = FreeDefaults)
  }

  private fun sizeOf(e: Element, fallback: Float): Size =
    sizes[e]?.let { Size(it.width.toFloat(), it.height.toFloat()) } ?: Size(fallback, fallback)

  /** Rectángulo (px) de la pieza según su colocación guardada y su tamaño medido. */
  fun rectOf(e: Element, w: Float, h: Float, fallback: Float): Rect {
    val pl = placement(e)
    val s = sizeOf(e, fallback)
    return Rect(Offset(pl.x * w - s.width / 2f, pl.y * h - s.height / 2f), s)
  }

  /** Pieza bajo el dedo: primero la elegida, luego de arriba abajo. Las pequeñas tienen zona de toque mínima. */
  fun hitTest(pos: Offset, w: Float, h: Float, fallback: Float, minTouch: Float): Element? {
    val order = buildList {
      selected?.let { if (visible(it)) add(it) }
      Element.entries.asReversed().forEach { if (it != selected && visible(it)) add(it) }
    }
    return order.firstOrNull { e ->
      val r = rectOf(e, w, h, fallback)
      val hw = max(r.width, minTouch) / 2f
      val hh = max(r.height, minTouch) / 2f
      val c = r.center
      Rect(c.x - hw, c.y - hh, c.x + hw, c.y + hh).contains(pos)
    }
  }

  /**
   * Imanta el centro `raw` de la pieza `e`: a la línea central vertical y a los centros y bordes
   * de las demás piezas si están a menos de `threshold` px. Con la cuadrícula, el resto del
   * tiempo va a saltos de media celda (8 columnas, celdas cuadradas).
   */
  fun snap(e: Element, raw: Offset, w: Float, h: Float, threshold: Float, fallback: Float): EditorSnap {
    val me = sizeOf(e, fallback)
    val hw = me.width / 2f
    val hh = me.height / 2f
    // (centro al que saltar, línea guía que se pinta)
    val xs = ArrayList<Pair<Float, Float>>()
    val ys = ArrayList<Pair<Float, Float>>()
    xs += w / 2f to w / 2f
    for (o in Element.entries) {
      if (o == e || !visible(o)) continue
      val r = rectOf(o, w, h, fallback)
      xs += r.center.x to r.center.x
      xs += (r.left + hw) to r.left
      xs += (r.right - hw) to r.right
      ys += r.center.y to r.center.y
      ys += (r.top + hh) to r.top
      ys += (r.bottom - hh) to r.bottom
    }
    val bx = xs.minByOrNull { abs(it.first - raw.x) }?.takeIf { abs(it.first - raw.x) <= threshold }
    val by = ys.minByOrNull { abs(it.first - raw.y) }?.takeIf { abs(it.first - raw.y) <= threshold }
    var cx = bx?.first ?: raw.x
    var cy = by?.first ?: raw.y
    if (grid) {
      val step = w / 16f
      if (step > 0f) {
        if (bx == null) cx = round(raw.x / step) * step
        if (by == null) cy = round(raw.y / step) * step
      }
    }
    return EditorSnap(Offset(cx.coerceIn(0f, w), cy.coerceIn(0f, h)), bx?.second, by?.second)
  }
}

/** Sobrevive a girar la pantalla: guarda la apariencia de partida y la que estás editando. */
internal val EditorStateSaver = listSaver<EditorState, String>(
  save = { listOf(it.initial.toJson().toString(), it.appearance.toJson().toString()) },
  restore = { EditorState(Appearance.fromJson(JSONObject(it[0])), Appearance.fromJson(JSONObject(it[1]))) },
)
