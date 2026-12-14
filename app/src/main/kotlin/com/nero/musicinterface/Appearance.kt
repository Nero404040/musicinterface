package com.nero.musicinterface

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Toda la apariencia del reproductor, parte por parte. Se guarda como JSON. Un «pack» es un
 * nombre más una Appearance completa: aplicarlo cambia todo de golpe.
 */
data class Appearance(
  val layout: Layout = Layout.ONE_UI,
  val background: Background = Background.BLUR_ART,
  /** Desenfoque del fondo, en dp (0–150). Solo en fondos con carátula. */
  val backgroundBlur: Int = 80,
  /** Oscurecido del fondo, en % (0–100). */
  val backgroundDim: Int = 60,
  val accent: AccentMode = AccentMode.AUTO,
  /** Color ARGB usado cuando accent = CUSTOM. */
  val accentColor: Long = 0xFF2F70FD,
  val seekBar: SeekBarStyle = SeekBarStyle.ONE_UI_WAVES,
  val buttons: ButtonStyle = ButtonStyle.GLASS_CIRCLE,
  val buttonSize: Scale = Scale.M,
  val titleSize: Scale = Scale.M,
  val font: FontChoice = FontChoice.DEFAULT,
  val textAlign: TextAlignChoice = TextAlignChoice.CENTER,
  /** Radio de las esquinas de tarjetas y portadas, en dp (0–48). */
  val cornerRadius: Int = 36,
  val glow: Boolean = true,
  val showHeader: Boolean = true,
  val showTimes: Boolean = true,
  val showExtras: Boolean = false,
  val showVolume: Boolean = false,
  /** Botones de la barra de arriba (la X para cerrar se queda siempre). */
  val showSleepButton: Boolean = true,
  val showQueueButton: Boolean = true,
  val showUnlockButton: Boolean = true,
  /** Interruptor general: si está apagado no hay ninguna animación. */
  val animations: Boolean = true,
  val animSpeed: Speed = Speed.NORMAL,
  val songTransition: SongTransition = SongTransition.SLIDE,
  val entrance: Entrance = Entrance.RISE,
  val coverMotion: CoverMotion = CoverMotion.NONE,
  val swipe: Boolean = true,
  /** Doble toque en la mitad izquierda/derecha de la pantalla: atrasa/adelanta. */
  val doubleTapSeek: Boolean = true,
  /** Segundos que salta el doble toque (5–30). */
  val seekSeconds: Int = 10,
  /** Piezas ocultas, en cualquier diseño. */
  val hidden: Set<Element> = emptySet(),
  /** Posición y tamaño de cada pieza en el diseño FREE (editor libre). */
  val free: Map<Element, Placement> = FreeDefaults,
  // --- Texto ---
  val titleColor: TextColor = TextColor.WHITE,
  val titleWeight: Weight = Weight.BOLD,
  /** Títulos largos se desplazan solos en vez de cortarse con «…». */
  val marquee: Boolean = true,
  /** Tiempo de la derecha como lo que queda (−01:23) en vez de la duración. */
  val showRemaining: Boolean = false,
  // --- Barra ---
  val seekThickness: Scale = Scale.M,
  // --- Fondo ---
  /** Partículas de los colores de la carátula flotando por encima del fondo. */
  val particles: Boolean = false,
  // --- Reloj ---
  val clock: ClockStyle = ClockStyle.NONE,
  // --- Gestos ---
  /** Tocar la portada pausa/reanuda. */
  val tapCoverToggle: Boolean = false,
  /** Deslizar hacia arriba abre la cola. */
  val swipeUpQueue: Boolean = true,
  /** Vibración suave al pulsar botones y en los gestos. */
  val haptics: Boolean = true,
  // --- Pantalla ---
  /** Mantener la pantalla encendida mientras suena con el reproductor abierto. */
  val keepScreenOn: Boolean = false,
  /** Atenuar el reproductor tras unos segundos en pausa (ahorra en AMOLED). */
  val dimWhenPaused: Boolean = false,
) {
  enum class TextColor(private val es: String, private val en: String) { WHITE("Blanco", "White"), ACCENT("Color de acento", "Accent color"), GRADIENT("Degradado de la carátula", "Cover gradient"); val label: String get() = tr(es, en); }
  enum class Weight(private val es: String, private val en: String) { LIGHT("Fina", "Light"), MEDIUM("Media", "Medium"), BOLD("Negrita", "Bold"), BLACK("Extra negrita", "Extra bold"); val label: String get() = tr(es, en); }
  enum class ClockStyle(private val es: String, private val en: String) {
    NONE("Sin reloj", "No clock"), SMALL("Pequeño", "Small"), BIG("Grande", "Large"), BIG_DATE("Grande con fecha", "Large with date"), THIN("Fino enorme", "Huge thin");
    val label: String get() = tr(es, en)
  }

  /** Cada pieza del reproductor que se puede ocultar o colocar a mano. */
  enum class Element(private val es: String, private val en: String) {
    HEADER("Salida de audio", "Audio output"),
    COVER("Portada", "Cover"),
    TITLE("Título", "Title"),
    ARTIST("Artista", "Artist"),
    PROGRESS("Barra de progreso", "Progress bar"),
    TIMES("Tiempos", "Times"),
    PREV("Anterior", "Previous"),
    PLAY("Play / pausa", "Play / pause"),
    NEXT("Siguiente", "Next"),
    EXTRA1("Botón izquierdo (Me gusta)", "Left button (Like)"),
    EXTRA2("Botón derecho (aleatorio)", "Right button (shuffle)"),
    EXTRAS_ROW("Más botones", "More buttons"),
    VOLUME("Volumen", "Volume");
    val label: String get() = tr(es, en)
  }

  /**
   * Dónde va una pieza en el diseño FREE, en fracciones del área del reproductor (debajo de la
   * barra de arriba): `x`,`y` = centro de la pieza (0–1); `width` = ancho (0.05–1); `scale` =
   * tamaño extra de botones y texto (0.5–2.5).
   */
  data class Placement(val x: Float, val y: Float, val width: Float, val scale: Float = 1f) {
    fun clamped() = Placement(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f), width.coerceIn(0.05f, 1f), scale.coerceIn(0.5f, 2.5f))
  }

  fun isShown(e: Element): Boolean = e !in hidden

  enum class Layout(private val es: String, private val esDesc: String, private val en: String, private val enDesc: String) {
    ONE_UI("Tarjeta One UI", "Como el reproductor de Samsung, en grande", "One UI card", "Like the Samsung player, but big"),
    FREE("Libre", "Cada pieza donde tú la pongas (editor libre)", "Free", "Every piece where you put it (free editor)"),
    DISC("Disco", "La portada en círculo, girando como un vinilo", "Disc", "Round cover spinning like a vinyl"),
    COVER("Portada grande", "La portada a toda anchura y los controles debajo", "Big cover", "Full-width cover with controls below"),
    GLASS("Cristal", "Tarjeta de cristal esmerilado sobre la portada", "Glass", "Frosted glass card over the cover"),
    IMMERSIVE("Inmersivo", "La portada ocupa todo y el texto va encima", "Immersive", "The cover fills everything, text on top"),
    CASSETTE("Casete", "Una cinta retro con las bobinas girando y la portada de etiqueta", "Cassette", "A retro tape with spinning reels and the cover as label"),
    RING("Anillo", "Portada redonda con el progreso en un anillo alrededor", "Ring", "Round cover with progress in a ring around it"),
    MINIMAL("Minimal", "Sin portada: tipografía grande y color", "Minimal", "No cover: big type and color"),
    VISUALIZER("Visualizador", "Barras de ecualizador animadas con los colores de la portada", "Visualizer", "Animated equalizer bars in the cover colors");
    val label: String get() = tr(es, en)
    val description: String get() = tr(esDesc, enDesc)
  }

  enum class Background(private val es: String, private val en: String) {
    BLUR_ART("Carátula difuminada", "Blurred cover"),
    ART_DIM("Carátula oscurecida", "Dimmed cover"),
    PALETTE_GRADIENT("Degradado de colores", "Color gradient"),
    AURORA("Aurora animada", "Animated aurora"),
    BLACK("Negro AMOLED", "AMOLED black"),
    MESH("Malla de color", "Color mesh"),
    STARS("Estrellas", "Stars"),
    WAVES("Olas", "Waves");
    val label: String get() = tr(es, en)
  }

  enum class AccentMode(private val es: String, private val en: String) { AUTO("De la carátula", "From the cover"), CUSTOM("Color fijo", "Fixed color"), WHITE("Blanco", "White"); val label: String get() = tr(es, en); }

  enum class SeekBarStyle(private val es: String, private val en: String) {
    ONE_UI_WAVES("One UI (jorobas de color)", "One UI (color humps)"),
    LINE("Línea simple", "Simple line"),
    SINE("Onda", "Wave"),
    BARS("Barras de audio", "Audio bars"),
    DOTS("Puntos", "Dots"),
    PILL("Píldora gruesa", "Thick pill"),
    SEGMENTS("Segmentos", "Segments");
    val label: String get() = tr(es, en)
  }

  enum class ButtonStyle(private val es: String, private val en: String) {
    GLASS_CIRCLE("Círculos de cristal", "Glass circles"),
    PLAIN("Solo iconos", "Icons only"),
    FILLED_ACCENT("Relleno de color", "Color fill"),
    ROUNDED_SQUARE("Cuadrados redondeados", "Rounded squares"),
    OUTLINE("Contorno", "Outline");
    val label: String get() = tr(es, en)
  }

  enum class Scale(private val es: String, val factor: Float, private val en: String) { S("Pequeño", 0.85f, "Small"), M("Normal", 1f, "Normal"), L("Grande", 1.2f, "Large"); val label: String get() = tr(es, en); }

  enum class FontChoice(private val es: String, private val en: String) { DEFAULT("Sistema", "System"), SERIF("Con serifa", "Serif"), MONO("Monoespaciada", "Monospace"), CONDENSED("Estrecha", "Condensed"), CURSIVE("Manuscrita", "Handwritten"); val label: String get() = tr(es, en); }

  enum class TextAlignChoice(private val es: String, private val en: String) { CENTER("Centrado", "Centered"), START("A la izquierda", "Left"); val label: String get() = tr(es, en); }

  enum class Speed(private val es: String, val factor: Float, private val en: String) { SLOW("Lenta", 0.6f, "Slow"), NORMAL("Normal", 1f, "Normal"), FAST("Rápida", 1.6f, "Fast"); val label: String get() = tr(es, en); }

  enum class SongTransition(private val es: String, private val en: String) {
    NONE("Ninguna", "None"), CROSSFADE("Fundido", "Crossfade"), SLIDE("Deslizar", "Slide"), SCALE("Zoom", "Zoom"), FLIP("Giro 3D", "3D flip"), BLUR("Desenfoque", "Blur");
    val label: String get() = tr(es, en)
  }

  enum class Entrance(private val es: String, private val en: String) { NONE("Ninguna", "None"), FADE("Aparecer", "Fade in"), RISE("Subir", "Rise"), ZOOM("Zoom", "Zoom"), BOUNCE("Rebote", "Bounce"); val label: String get() = tr(es, en); }

  enum class CoverMotion(private val es: String, private val en: String) {
    NONE("Quieta", "Still"), BREATHE("Respirar", "Breathe"), FLOAT("Flotar", "Float"), TILT("Balanceo", "Sway"), BEAT("Latido", "Heartbeat");
    val label: String get() = tr(es, en)
  }

  fun toJson(): JSONObject = JSONObject()
    .put("layout", layout.name).put("background", background.name)
    .put("backgroundBlur", backgroundBlur).put("backgroundDim", backgroundDim)
    .put("accent", accent.name).put("accentColor", accentColor)
    .put("seekBar", seekBar.name).put("buttons", buttons.name)
    .put("buttonSize", buttonSize.name).put("titleSize", titleSize.name)
    .put("font", font.name).put("textAlign", textAlign.name)
    .put("cornerRadius", cornerRadius).put("glow", glow)
    .put("showHeader", showHeader).put("showTimes", showTimes).put("showExtras", showExtras).put("showVolume", showVolume)
    .put("showSleepButton", showSleepButton).put("showQueueButton", showQueueButton).put("showUnlockButton", showUnlockButton)
    .put("animations", animations).put("animSpeed", animSpeed.name)
    .put("songTransition", songTransition.name).put("entrance", entrance.name).put("coverMotion", coverMotion.name)
    .put("swipe", swipe)
    .put("titleColor", titleColor.name).put("titleWeight", titleWeight.name).put("marquee", marquee)
    .put("showRemaining", showRemaining).put("seekThickness", seekThickness.name).put("particles", particles)
    .put("clock", clock.name).put("tapCoverToggle", tapCoverToggle).put("swipeUpQueue", swipeUpQueue)
    .put("haptics", haptics).put("keepScreenOn", keepScreenOn).put("dimWhenPaused", dimWhenPaused)
    .put("doubleTapSeek", doubleTapSeek).put("seekSeconds", seekSeconds)
    .put("hidden", JSONArray().also { arr -> hidden.forEach { arr.put(it.name) } })
    .put("free", JSONObject().also { o ->
      free.forEach { (e, pl) -> o.put(e.name, JSONObject().put("x", pl.x.toDouble()).put("y", pl.y.toDouble()).put("w", pl.width.toDouble()).put("s", pl.scale.toDouble())) }
    })

  companion object {
    private const val PREFS = "appearance"
    private const val KEY_CURRENT = "current"

    private inline fun <reified E : Enum<E>> JSONObject.enum(key: String, default: E): E =
      runCatching { enumValueOf<E>(getString(key)) }.getOrDefault(default)

    fun fromJson(o: JSONObject): Appearance {
      val d = Appearance()
      return Appearance(
        layout = o.enum("layout", d.layout),
        background = o.enum("background", d.background),
        backgroundBlur = o.optInt("backgroundBlur", d.backgroundBlur).coerceIn(0, 150),
        backgroundDim = o.optInt("backgroundDim", d.backgroundDim).coerceIn(0, 100),
        accent = o.enum("accent", d.accent),
        accentColor = o.optLong("accentColor", d.accentColor),
        seekBar = o.enum("seekBar", d.seekBar),
        buttons = o.enum("buttons", d.buttons),
        buttonSize = o.enum("buttonSize", d.buttonSize),
        titleSize = o.enum("titleSize", d.titleSize),
        font = o.enum("font", d.font),
        textAlign = o.enum("textAlign", d.textAlign),
        cornerRadius = o.optInt("cornerRadius", d.cornerRadius).coerceIn(0, 48),
        glow = o.optBoolean("glow", d.glow),
        showHeader = o.optBoolean("showHeader", d.showHeader),
        showTimes = o.optBoolean("showTimes", d.showTimes),
        showExtras = o.optBoolean("showExtras", d.showExtras),
        showVolume = o.optBoolean("showVolume", d.showVolume),
        showSleepButton = o.optBoolean("showSleepButton", d.showSleepButton),
        showQueueButton = o.optBoolean("showQueueButton", d.showQueueButton),
        showUnlockButton = o.optBoolean("showUnlockButton", d.showUnlockButton),
        animations = o.optBoolean("animations", d.animations),
        animSpeed = o.enum("animSpeed", d.animSpeed),
        songTransition = o.enum("songTransition", d.songTransition),
        entrance = o.enum("entrance", d.entrance),
        coverMotion = o.enum("coverMotion", d.coverMotion),
        swipe = o.optBoolean("swipe", d.swipe),
        doubleTapSeek = o.optBoolean("doubleTapSeek", d.doubleTapSeek),
        titleColor = o.enum("titleColor", d.titleColor),
        titleWeight = o.enum("titleWeight", d.titleWeight),
        marquee = o.optBoolean("marquee", d.marquee),
        showRemaining = o.optBoolean("showRemaining", d.showRemaining),
        seekThickness = o.enum("seekThickness", d.seekThickness),
        particles = o.optBoolean("particles", d.particles),
        clock = o.enum("clock", d.clock),
        tapCoverToggle = o.optBoolean("tapCoverToggle", d.tapCoverToggle),
        swipeUpQueue = o.optBoolean("swipeUpQueue", d.swipeUpQueue),
        haptics = o.optBoolean("haptics", d.haptics),
        keepScreenOn = o.optBoolean("keepScreenOn", d.keepScreenOn),
        dimWhenPaused = o.optBoolean("dimWhenPaused", d.dimWhenPaused),
        seekSeconds = o.optInt("seekSeconds", d.seekSeconds).coerceIn(5, 30),
        hidden = o.optJSONArray("hidden")?.let { arr ->
          (0 until arr.length()).mapNotNull { runCatching { Element.valueOf(arr.getString(it)) }.getOrNull() }.toSet()
        } ?: d.hidden,
        free = o.optJSONObject("free")?.let { fo ->
          FreeDefaults + Element.entries.mapNotNull { e ->
            fo.optJSONObject(e.name)?.let { p ->
              e to Placement(p.optDouble("x").toFloat(), p.optDouble("y").toFloat(), p.optDouble("w").toFloat(), p.optDouble("s", 1.0).toFloat()).clamped()
            }
          }.filter { (_, p) -> !p.x.isNaN() && !p.y.isNaN() && !p.width.isNaN() }
        } ?: d.free,
      )
    }

    fun load(context: Context): Appearance {
      val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
      val raw = prefs.getString(KEY_CURRENT, null) ?: return legacy(prefs)
      return runCatching { fromJson(JSONObject(raw)) }.getOrDefault(Appearance())
    }

    /** Ajustes de la primera versión (style/extras/volume), para no perder lo que ya elegiste. */
    private fun legacy(prefs: android.content.SharedPreferences): Appearance {
      val layout = when (prefs.getString("style", null)) {
        "VINYL" -> Layout.DISC
        "COVER" -> Layout.COVER
        else -> Layout.ONE_UI
      }
      return Appearance(layout = layout, showExtras = prefs.getBoolean("extras", false), showVolume = prefs.getBoolean("volume", false))
    }

    fun save(context: Context, a: Appearance) {
      context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_CURRENT, a.toJson().toString()).apply()
    }
  }
}

/** Colocación inicial del diseño FREE: parecida a «Portada grande». */
val FreeDefaults: Map<Appearance.Element, Appearance.Placement> =
  mapOf(
    Appearance.Element.HEADER to Appearance.Placement(0.5f, 0.03f, 1f),
    Appearance.Element.COVER to Appearance.Placement(0.5f, 0.33f, 0.86f),
    Appearance.Element.TITLE to Appearance.Placement(0.5f, 0.66f, 1f),
    Appearance.Element.ARTIST to Appearance.Placement(0.5f, 0.705f, 1f),
    Appearance.Element.PROGRESS to Appearance.Placement(0.5f, 0.77f, 1f),
    Appearance.Element.TIMES to Appearance.Placement(0.5f, 0.81f, 1f),
    Appearance.Element.EXTRA1 to Appearance.Placement(0.07f, 0.89f, 0.12f),
    Appearance.Element.PREV to Appearance.Placement(0.29f, 0.89f, 0.16f),
    Appearance.Element.PLAY to Appearance.Placement(0.5f, 0.89f, 0.16f),
    Appearance.Element.NEXT to Appearance.Placement(0.71f, 0.89f, 0.16f),
    Appearance.Element.EXTRA2 to Appearance.Placement(0.93f, 0.89f, 0.12f),
    Appearance.Element.EXTRAS_ROW to Appearance.Placement(0.5f, 0.95f, 0.6f),
    Appearance.Element.VOLUME to Appearance.Placement(0.5f, 0.99f, 1f),
  )

/** Un conjunto de opciones con nombre. Los de serie vienen en BuiltInPacks; los tuyos, en PackStore. */
data class Pack(val name: String, val description: String, val appearance: Appearance, val builtIn: Boolean)

/** Tus estilos guardados. */
object PackStore {
  private const val PREFS = "packs"
  private const val KEY = "mine"

  fun mine(context: Context): List<Pack> {
    val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        Pack(o.getString("name"), tr("Guardado por ti", "Saved by you"), Appearance.fromJson(o.getJSONObject("appearance")), builtIn = false)
      }
    }.getOrDefault(emptyList())
  }

  private fun write(context: Context, packs: List<Pack>) {
    val arr = JSONArray()
    packs.forEach { arr.put(JSONObject().put("name", it.name).put("appearance", it.appearance.toJson())) }
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
  }

  /** Guarda (o sustituye, si ya hay uno con ese nombre). */
  fun save(context: Context, name: String, appearance: Appearance) {
    val clean = name.trim().take(40)
    if (clean.isEmpty()) return
    write(context, mine(context).filterNot { it.name == clean } + Pack(clean, tr("Guardado por ti", "Saved by you"), appearance, builtIn = false))
  }

  fun rename(context: Context, old: String, new: String) {
    val clean = new.trim().take(40)
    if (clean.isEmpty()) return
    write(context, mine(context).map { if (it.name == old) it.copy(name = clean) else it })
  }

  fun delete(context: Context, name: String) = write(context, mine(context).filterNot { it.name == name })
}
