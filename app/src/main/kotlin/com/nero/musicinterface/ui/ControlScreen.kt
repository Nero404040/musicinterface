package com.nero.musicinterface.ui

import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.SystemClock
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.basicMarquee
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.scale
import com.nero.musicinterface.Appearance
import com.nero.musicinterface.MusicSession
import com.nero.musicinterface.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

internal val Muted = Color.White.copy(alpha = 0.62f)
internal val Glass = Color.White.copy(alpha = 0.13f)
internal val TrackRest = Color(0xFFA0A8B6).copy(alpha = 0.55f)

@Composable
fun ControlScreen(
  session: MusicSession,
  isLocked: Boolean,
  appearance: Appearance,
  onClose: () -> Unit,
  onUnlock: () -> Unit,
  onGrantAccess: () -> Unit,
) {
  val meta = session.metadata
  val art = remember(meta) { meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART) }
  val artImage = remember(art) { art?.asImageBitmap() }
  val palette = remember(art) { art?.let(::paletteFrom) ?: DefaultPalette }
  val theme = remember(appearance, palette) { PlayerTheme(appearance, palette) }
  var showQueue by remember { mutableStateOf(false) }

  val playing = session.playback?.state == PlaybackState.STATE_PLAYING
  val view = LocalView.current
  DisposableEffect(appearance.keepScreenOn, playing) {
    view.keepScreenOn = appearance.keepScreenOn && playing
    onDispose { view.keepScreenOn = false }
  }
  // Atenuar tras 8 s en pausa (si está activado); al volver a sonar o tocar, se ilumina.
  var dimmed by remember { mutableStateOf(false) }
  LaunchedEffect(appearance.dimWhenPaused, playing) {
    dimmed = false
    if (appearance.dimWhenPaused && !playing) { delay(8_000); dimmed = true }
  }
  val dimAlpha by animateFloatAsState(if (dimmed) 0.3f else 1f, tween(theme.ms(900).coerceAtLeast(1)), label = "dim")

  CompositionLocalProvider(LocalPlayerTheme provides theme) {
    Box(
      Modifier.fillMaxSize().background(Color.Black).graphicsLayer { alpha = dimAlpha }
        .pointerInput(dimmed) { if (dimmed) detectTapGestures { dimmed = false } }
    ) {
      PlayerBackground(artImage, session.playback?.state == PlaybackState.STATE_PLAYING)

      Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
        TopBar(isLocked, onUnlock, onClose, session.controller, onQueue = if (session.controller != null) ({ showQueue = true }) else null)
        PlayerClock()
        Box(
          Modifier.weight(1f).fillMaxWidth().playerGestures(session, onSwipeUp = { if (session.controller != null) showQueue = true }),
          contentAlignment = Alignment.Center,
        ) {
          when {
            !session.hasAccess -> Message(
              text = tr("Falta el permiso «Acceso a notificaciones».\nSin él no puedo ver ni mover la música.", "The «Notification access» permission is missing.\nWithout it I can't see or control the music."),
              action = if (isLocked) tr("Desbloquear y conceder", "Unlock and grant") else tr("Conceder permiso", "Grant permission"),
              onAction = onGrantAccess,
            )
            session.controller == null -> Message(text = tr("No hay ninguna app de música abierta.", "No music app is open."))
            else -> EntranceAnimation { Player(session, artImage) }
          }
        }
      }
      val controller = session.controller
      if (showQueue && controller != null) {
        QueueSheet(
          queue = session.queue,
          title = session.queueTitle,
          activeId = session.playback?.activeQueueItemId ?: -1L,
          controller = controller,
          onDismiss = { showQueue = false },
        )
      }
    }
  }
}

@Composable
private fun TopBar(isLocked: Boolean, onUnlock: () -> Unit, onClose: () -> Unit, controller: MediaController?, onQueue: (() -> Unit)?) {
  val a = LocalPlayerTheme.current.a
  Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
    if (isLocked && a.showUnlockButton) {
      Row(
        Modifier.clip(CircleShape).background(Glass).clickable(onClick = onUnlock).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Canvas(Modifier.size(14.dp)) { drawLock(Color.White) }
        Spacer(Modifier.size(8.dp))
        Text(tr("Desbloquear", "Unlock"), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
      }
    }
    Spacer(Modifier.weight(1f))
    if (controller != null && a.showSleepButton) {
      SleepTimerButton(controller)
      Spacer(Modifier.size(10.dp))
    }
    if (onQueue != null && a.showQueueButton) {
      QueueButton(onQueue)
      Spacer(Modifier.size(10.dp))
    }
    GlassButton(size = 44.dp, onClick = onClose) { Canvas(Modifier.size(14.dp)) { drawClose(Color.White) } }
  }
}

@Composable
private fun Message(text: String, action: String? = null, onAction: () -> Unit = {}) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(text, color = Color.White, textAlign = TextAlign.Center, fontSize = 18.sp)
    if (action != null) {
      Spacer(Modifier.height(24.dp))
      Button(onClick = onAction) { Text(action) }
    }
  }
}

/** Estado de reproducción calculado para dibujar (posición en vivo, arrastre de la barra…). */
internal class Playback(
  val controller: MediaController,
  val title: String,
  val artist: String,
  val playing: Boolean,
  val duration: Long,
  val fraction: Float,
  val extras: List<PlaybackState.CustomAction>,
  val onDrag: (Float) -> Unit,
  val onSeek: (Float) -> Unit,
) {
  val controls: MediaController.TransportControls get() = controller.transportControls
  /** Cambia con cada canción: úsalo como clave de las transiciones entre canciones. */
  val songKey: String get() = "$title\u0000$artist"
  /** Texto de la canción, para pasarlo como clave a SongSwitch. */
  val text: SongText get() = SongText(title, artist)
}

internal data class SongText(val title: String, val artist: String)

/** Estado de reproducción en vivo de la sesión (o null si no hay reproductor). */
@Composable
internal fun rememberPlayback(session: MusicSession): Playback? {
  val controller = session.controller ?: return null
  val meta = session.metadata
  val state = session.playback
  val playing = state?.state == PlaybackState.STATE_PLAYING

  var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
  LaunchedEffect(controller) {
    while (true) { now = SystemClock.elapsedRealtime(); delay(250) }
  }
  val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0) ?: 0
  val position = state?.let {
    if (playing) it.position + ((now - it.lastPositionUpdateTime) * it.playbackSpeed).toLong() else it.position
  }?.coerceIn(0, if (duration > 0) duration else Long.MAX_VALUE) ?: 0
  var dragging by remember { mutableStateOf<Float?>(null) }
  val p = Playback(
    controller = controller,
    title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
    artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),
    playing = playing,
    duration = duration,
    fraction = dragging ?: if (duration > 0) position.toFloat() / duration else 0f,
    extras = state?.customActions.orEmpty(),
    onDrag = { dragging = it },
    onSeek = { controller.transportControls.seekTo((it * duration).toLong()); dragging = null },
  )
  return p
}

@Composable
private fun Player(session: MusicSession, art: ImageBitmap?) {
  val p = rememberPlayback(session) ?: return
  val controller = p.controller
  val theme = LocalPlayerTheme.current
  val shown = theme.a::isShown

  if (theme.a.layout == Appearance.Layout.FREE) {
    FreeLayout(p, art)
    return
  }
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    when (theme.a.layout) {
      Appearance.Layout.ONE_UI -> OneUiCard(p, art)
      Appearance.Layout.DISC -> DiscLayout(p, art)
      Appearance.Layout.COVER -> CoverLayout(p, art)
      Appearance.Layout.GLASS -> GlassLayout(p, art)
      Appearance.Layout.IMMERSIVE -> ImmersiveLayout(p, art)
      Appearance.Layout.CASSETTE -> CassetteLayout(p, art)
      Appearance.Layout.RING -> RingLayout(p, art)
      Appearance.Layout.MINIMAL -> MinimalLayout(p, art)
      Appearance.Layout.VISUALIZER -> VisualizerLayout(p, art)
      Appearance.Layout.FREE -> Unit
    }
    if (theme.a.showExtras && shown(Appearance.Element.EXTRAS_ROW) && p.extras.size > 2) {
      Spacer(Modifier.height(16.dp))
      Row(Modifier.clip(CircleShape).background(Glass).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        p.extras.drop(2).forEach { CustomActionButton(controller, it) }
      }
    }
    if (theme.a.showVolume && shown(Appearance.Element.VOLUME)) {
      Spacer(Modifier.height(16.dp))
      VolumeBar(controller)
    }
  }
}

// ---------- Diseño: tarjeta One UI 9 ----------

@Composable
internal fun OneUiCard(p: Playback, art: ImageBitmap?) {
  val theme = LocalPlayerTheme.current
  Box(Modifier.fillMaxWidth().aspectRatio(0.78f).swipeToSkip(p).coverMotion(p.playing).clip(theme.shape).background(Color(0xFF0B1424))) {
    Cover(art, p, Modifier.fillMaxSize())
    // Viñeta azul marino, como One UI
    Box(Modifier.fillMaxSize().background(Brush.radialGradient(0.35f to Color.Transparent, 1f to Color(0xFF0B1424).copy(0.85f))))
    Box(
      Modifier.fillMaxSize().background(
        Brush.verticalGradient(0f to Color(0xFF0B1424).copy(0.35f), 0.35f to Color.Transparent, 0.65f to Color(0xFF0B1424).copy(0.55f), 1f to Color(0xFF0B1424).copy(0.92f))
      )
    )
    Column(Modifier.fillMaxSize().padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 20.dp)) {
      OutputHeader(p.controller)
      Spacer(Modifier.weight(1f))
      TitleLine(p)
      Spacer(Modifier.height(12.dp))
      ProgressBlock(p)
      Spacer(Modifier.height(16.dp))
      ControlsRow(p)
    }
  }
}

// ---------- Diseño: disco (portada redonda girando) ----------

@Composable
internal fun DiscLayout(p: Playback, art: ImageBitmap?) {
  val angle = rememberSpin(p.playing, 40f)
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    OutputHeader(p.controller)
    Spacer(Modifier.height(18.dp))
    Box(Modifier.fillMaxWidth(0.88f).aspectRatio(1f).swipeToSkip(p).coverMotion(p.playing), contentAlignment = Alignment.Center) {
      Box(Modifier.fillMaxSize().shadow(24.dp, CircleShape).clip(CircleShape).rotate(angle).background(LocalPlayerTheme.current.accent)) {
        Cover(art, p, Modifier.fillMaxSize())
      }
      Box(Modifier.fillMaxSize().clip(CircleShape).background(Brush.radialGradient(0.8f to Color.Transparent, 1f to Color.Black.copy(0.25f))))
      Box(Modifier.size(22.dp).clip(CircleShape).background(Color.Black.copy(0.55f)))
      Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF0B0B0F)))
    }
    Spacer(Modifier.height(24.dp))
    TitleBlock(p)
    Spacer(Modifier.height(10.dp))
    ProgressBlock(p)
    Spacer(Modifier.height(16.dp))
    ControlsRow(p)
  }
}

// ---------- Diseño: portada grande ----------

@Composable
internal fun CoverLayout(p: Playback, art: ImageBitmap?) {
  val theme = LocalPlayerTheme.current
  Column {
    OutputHeader(p.controller)
    Spacer(Modifier.height(16.dp))
    Box(Modifier.fillMaxWidth().aspectRatio(1f).swipeToSkip(p).coverMotion(p.playing).clip(theme.shape).background(Color(0xFF1C1C24))) {
      Cover(art, p, Modifier.fillMaxSize())
    }
    Spacer(Modifier.height(22.dp))
    TitleBlock(p, titleSize = 26.sp, artistSize = 17.sp)
    Spacer(Modifier.height(10.dp))
    ProgressBlock(p)
    Spacer(Modifier.height(16.dp))
    ControlsRow(p)
  }
}

// ---------- Piezas comunes (todas leen LocalPlayerTheme) ----------

/**
 * La carátula, recortada a pantalla completa de `modifier`, con la transición entre canciones
 * elegida. No recorta ni da forma: eso lo pone quien la llama.
 */
@Composable
internal fun Cover(art: ImageBitmap?, p: Playback, modifier: Modifier = Modifier) {
  if (!LocalPlayerTheme.current.a.isShown(Appearance.Element.COVER)) { Box(modifier); return }
  SongSwitch(art, modifier.coverTap(p), swipeable = true) { art ->
    if (art != null) Image(art, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    else Box(Modifier.fillMaxSize().background(Color(0xFF1C1C24)))
  }
}

/** «Technics EAH-AZ100 …» y el icono de salida; al tocarlo, el selector de salida del sistema. No dibuja nada si showHeader está apagado. */
@Composable
internal fun OutputHeader(controller: MediaController) {
  val theme = LocalPlayerTheme.current
  if (!theme.a.showHeader || !theme.a.isShown(Appearance.Element.HEADER)) return
  val context = LocalContext.current
  // El selector de salida del sistema, pero para la app de música (no para esta app, que no suena).
  val openSwitcher = {
    runCatching {
      context.sendBroadcast(
        Intent("com.android.systemui.action.LAUNCH_MEDIA_OUTPUT_DIALOG")
          .setPackage("com.android.systemui")
          .putExtra("package_name", controller.packageName)
          .putExtra("key_media_session_token", controller.sessionToken)
      )
    }
  }
  Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(
      rememberOutputName(controller), color = Color.White.copy(0.92f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
      fontFamily = theme.fontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
    )
    Box(Modifier.size(40.dp).clip(CircleShape).clickable { openSwitcher() }, contentAlignment = Alignment.Center) {
      Canvas(Modifier.size(24.dp)) { drawOutput(Color.White) }
    }
  }
}

/** «◉ Título • Artista» en una línea, como One UI. */
@Composable
internal fun TitleLine(p: Playback) {
  val theme = LocalPlayerTheme.current
  val showTitle = theme.a.isShown(Appearance.Element.TITLE)
  val showArtist = theme.a.isShown(Appearance.Element.ARTIST)
  if (!showTitle && !showArtist) return
  SongSwitch(p.text, Modifier.fillMaxWidth()) { s ->
    Row(
      Modifier.fillMaxWidth(),
      horizontalArrangement = if (theme.textAlign == TextAlign.Center) Arrangement.Center else Arrangement.Start,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Canvas(Modifier.size(17.dp)) { drawPlayerBadge(Color.White) }
      Spacer(Modifier.size(8.dp))
      Text(
        listOfNotNull(s.title.takeIf { showTitle }, s.artist.takeIf { showArtist && it.isNotEmpty() }).joinToString("  •  "),
        style = theme.titleStyle, fontSize = theme.title(17.sp), fontWeight = theme.titleWeight, fontFamily = theme.fontFamily,
        maxLines = 1, overflow = if (theme.a.marquee) TextOverflow.Clip else TextOverflow.Ellipsis, modifier = Modifier.titleMarquee(),
      )
    }
  }
}

/** Título grande y artista debajo, con la fuente, tamaño y alineación elegidos. */
@Composable
internal fun TitleBlock(p: Playback, titleSize: TextUnit = 24.sp, artistSize: TextUnit = 16.sp, modifier: Modifier = Modifier) {
  val theme = LocalPlayerTheme.current
  val showTitle = theme.a.isShown(Appearance.Element.TITLE)
  val showArtist = theme.a.isShown(Appearance.Element.ARTIST)
  if (!showTitle && !showArtist) return
  SongSwitch(p.text, modifier.fillMaxWidth()) { s ->
    Column(
      Modifier.fillMaxWidth(),
      horizontalAlignment = if (theme.textAlign == TextAlign.Center) Alignment.CenterHorizontally else Alignment.Start,
    ) {
      if (showTitle) Text(
        s.title, style = theme.titleStyle, fontSize = theme.title(titleSize), fontWeight = theme.titleWeight, fontFamily = theme.fontFamily,
        textAlign = theme.textAlign, maxLines = 1, overflow = if (theme.a.marquee) TextOverflow.Clip else TextOverflow.Ellipsis,
        modifier = Modifier.titleMarquee(),
      )
      if (showArtist) Text(
        s.artist, color = Muted, fontSize = theme.title(artistSize), fontFamily = theme.fontFamily,
        textAlign = theme.textAlign, maxLines = 1, overflow = if (theme.a.marquee) TextOverflow.Clip else TextOverflow.Ellipsis,
        modifier = Modifier.titleMarquee(),
      )
    }
  }
}

/** La barra de progreso elegida y, si showTimes, los tiempos debajo. */
@Composable
internal fun ProgressBlock(p: Playback) {
  val theme = LocalPlayerTheme.current
  if (theme.a.isShown(Appearance.Element.PROGRESS)) SeekBar(p)
  if (theme.a.showTimes && theme.a.isShown(Appearance.Element.TIMES)) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
      Text(formatTime((p.fraction * p.duration).toLong()), color = Muted, fontSize = 14.sp, fontFamily = theme.fontFamily)
      Spacer(Modifier.weight(1f))
      Text(
        if (theme.a.showRemaining) "−" + formatTime(p.duration - (p.fraction * p.duration).toLong()) else formatTime(p.duration),
        color = Muted, fontSize = 14.sp, fontFamily = theme.fontFamily,
      )
    }
  }
}

/** Me gusta · anterior · pausa · siguiente · aleatorio: la fila de One UI, con el estilo de botón elegido. */
@Composable
internal fun ControlsRow(p: Playback) {
  val theme = LocalPlayerTheme.current
  val shown = theme.a::isShown
  val big = theme.button(62.dp)
  val anyHidden = listOf(Appearance.Element.PREV, Appearance.Element.PLAY, Appearance.Element.NEXT, Appearance.Element.EXTRA1, Appearance.Element.EXTRA2).any { !shown(it) }
  if (listOf(Appearance.Element.PREV, Appearance.Element.PLAY, Appearance.Element.NEXT, Appearance.Element.EXTRA1, Appearance.Element.EXTRA2).none(shown)) return
  Row(
    Modifier.fillMaxWidth(),
    horizontalArrangement = if (anyHidden) Arrangement.SpaceEvenly else Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (shown(Appearance.Element.EXTRA1)) ExtraButton(p, 0)
    if (shown(Appearance.Element.PREV)) PrevButton(p, big)
    if (shown(Appearance.Element.PLAY)) PlayButton(p, big)
    if (shown(Appearance.Element.NEXT)) NextButton(p, big)
    if (shown(Appearance.Element.EXTRA2)) ExtraButton(p, 1)
  }
}

/** Anterior, con el estilo de botón elegido. `size` ya escalado (theme.button). */
@Composable
internal fun PrevButton(p: Playback, size: Dp) {
  val nudge = rememberNudge()
  PlayerButton(size = size, onClick = { SkipSignal.previous(); nudge.kick(-1f); p.controls.skipToPrevious() }) {
    val c = buttonIconColor(false)
    Canvas(Modifier.size(size * 0.32f).graphicsLayer { translationX = nudge.value * size.toPx() * 0.14f }) { drawSkip(c, forward = false) }
  }
}

@Composable
internal fun PlayButton(p: Playback, size: Dp) {
  val theme = LocalPlayerTheme.current
  PlayerButton(size = size, onClick = { if (p.playing) p.controls.pause() else p.controls.play() }, emphasized = true) {
    val c = buttonIconColor(true)
    // El icono cambia girando un poco y con un rebote, en vez de solo fundirse.
    Crossfade(p.playing, animationSpec = tween(theme.ms(220)), label = "playPause") { isPlaying ->
      val pop = remember { Animatable(if (theme.animate) 0.6f else 1f) }
      LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 600f)) }
      Canvas(Modifier.size(size * 0.32f).graphicsLayer { scaleX = pop.value; scaleY = pop.value; rotationZ = (1f - pop.value) * if (isPlaying) 40f else -40f }) {
        if (isPlaying) drawPause(c) else drawPlay(c)
      }
    }
  }
}

@Composable
internal fun NextButton(p: Playback, size: Dp) {
  val nudge = rememberNudge()
  PlayerButton(size = size, onClick = { SkipSignal.next(); nudge.kick(1f); p.controls.skipToNext() }) {
    val c = buttonIconColor(false)
    Canvas(Modifier.size(size * 0.32f).graphicsLayer { translationX = nudge.value * size.toPx() * 0.14f }) { drawSkip(c, forward = true) }
  }
}

/** Pequeño empujón del icono hacia donde va (siguiente / anterior) y vuelta con muelle. */
internal class Nudge(private val anim: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>, private val scope: kotlinx.coroutines.CoroutineScope, private val enabled: Boolean) {
  val value: Float get() = anim.value
  fun kick(dir: Float) {
    if (!enabled) return
    scope.launch {
      anim.animateTo(dir, tween(90))
      anim.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 500f))
    }
  }
}

@Composable
internal fun rememberNudge(): Nudge {
  val anim = remember { Animatable(0f) }
  val scope = rememberCoroutineScope()
  val enabled = LocalPlayerTheme.current.animate
  return remember(enabled) { Nudge(anim, scope, enabled) }
}

/** Botón extra del reproductor nº `index` (0 = Me gusta, 1 = aleatorio…), o un hueco si no lo hay. */
@Composable
internal fun ExtraButton(p: Playback, index: Int) {
  p.extras.getOrNull(index)?.let { CustomActionButton(p.controller, it) } ?: Spacer(Modifier.size(48.dp))
}

/**
 * Barra de progreso de One UI 9: línea gruesa del color de acento, encima de la parte escuchada
 * unas «jorobas» translúcidas con los colores secundarios que se mueven mientras suena y se
 * estrechan a cero en los extremos; pulgar del acento con anillo blanco y brillo; un hueco y el
 * resto de la línea en gris.
 */
@Composable
internal fun OneUiSeekBar(p: Playback, modifier: Modifier = Modifier) {
  val theme = LocalPlayerTheme.current
  val level by animateFloatAsState(if (p.playing) 1f else 0.25f, tween(theme.ms(500)), label = "level")
  val time = rememberClock(p.playing)
  Canvas(modifier.seekInput(p)) {
    val track = 5.dp.toPx()
    val thumbR = 9.dp.toPx()
    val ring = 2.2.dp.toPx()
    val gap = 4.dp.toPx()
    val cy = size.height - thumbR - 2.dp.toPx()
    val x = (size.width * p.fraction.coerceIn(0f, 1f)).coerceIn(thumbR, size.width - thumbR)
    val top = cy - track / 2

    // Jorobas sobre la parte escuchada
    val end = x - thumbR * 0.6f
    if (end > 8.dp.toPx()) {
      val maxH = 17.dp.toPx() * level
      val humps = listOf(0.14f, 0.30f, 0.44f, 0.58f, 0.72f, 0.86f)
      humps.forEachIndexed { i, u ->
        val c = end * u
        val w = end * (0.10f + 0.03f * (i % 3))
        val pulse = if (theme.animate) 0.45f + 0.55f * abs(sin(time * (1.3f + 0.37f * i) + i * 1.7f)) else 0.75f
        val taper = smooth(u / 0.18f) * smooth((1f - u) / 0.18f)
        val h = maxH * pulse * taper
        if (h < 0.5f) return@forEachIndexed
        val color = theme.waves[i % theme.waves.size]
        val path = Path().apply {
          moveTo(0f, top)
          var px = 0f
          while (px <= end) {
            val d = (px - c) / w
            lineTo(px, top - h * exp(-d * d * 1.6f))
            px += 2f
          }
          lineTo(end, top); close()
        }
        drawPath(path, Brush.verticalGradient(listOf(color.copy(alpha = 0.75f), lerp(color, Color.White, 0.6f).copy(alpha = 0.55f)), startY = top - h, endY = top))
      }
    }

    // Línea escuchada, hueco y resto
    drawLine(theme.accent, Offset(track / 2, cy), Offset(x, cy), track, StrokeCap.Round)
    val restStart = x + thumbR + gap + track / 2
    if (restStart < size.width - track / 2) {
      drawLine(TrackRest, Offset(restStart, cy), Offset(size.width - track / 2, cy), track, StrokeCap.Round)
    }
    // Pulgar con brillo y anillo blanco
    if (theme.a.glow) drawCircle(theme.accent.copy(alpha = 0.35f), radius = thumbR + 5.dp.toPx(), center = Offset(x, cy))
    drawCircle(Color.White, radius = thumbR, center = Offset(x, cy))
    drawCircle(theme.accent, radius = thumbR - ring, center = Offset(x, cy))
  }
}

/**
 * Tamaño (toda la anchura, 44 dp de alto) y gestos de una barra de progreso: tocar salta ahí,
 * arrastrar mueve la posición y al soltar se busca. Úsalo en todas las variantes de barra.
 */
@Composable
internal fun Modifier.seekInput(p: Playback): Modifier {
  val width = remember { floatArrayOf(1f) }
  var dragFraction by remember { mutableFloatStateOf(0f) }
  val drag by rememberUpdatedState(p.onDrag)
  val seek by rememberUpdatedState(p.onSeek)
  var m = this.fillMaxWidth().height(44.dp).onSizeChanged { width[0] = it.width.toFloat().coerceAtLeast(1f) }
  if (p.duration > 0) {
    m = m
      .pointerInput(Unit) { detectTapGestures { seek((it.x / width[0]).coerceIn(0f, 1f)) } }
      .pointerInput(Unit) {
        detectHorizontalDragGestures(
          onDragStart = { dragFraction = (it.x / width[0]).coerceIn(0f, 1f); drag(dragFraction) },
          onHorizontalDrag = { change, _ -> dragFraction = (change.position.x / width[0]).coerceIn(0f, 1f); drag(dragFraction) },
          onDragEnd = { seek(dragFraction) },
          onDragCancel = { seek(dragFraction) },
        )
      }
  }
  return m
}

/** Títulos largos desplazándose solos si theme.a.marquee (y hay animaciones). Úsalo en cualquier texto de una línea. */
@Composable
internal fun Modifier.titleMarquee(): Modifier {
  val theme = LocalPlayerTheme.current
  return if (theme.a.marquee && theme.animate) this.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1500) else this
}

internal fun smooth(v: Float): Float {
  val t = v.coerceIn(0f, 1f)
  return t * t * (3 - 2 * t)
}

@Composable
internal fun GlassButton(size: Dp, onClick: () -> Unit, content: @Composable () -> Unit) {
  Box(Modifier.size(size).clip(CircleShape).background(Glass).clickable(onClick = onClick), contentAlignment = Alignment.Center) { content() }
}

/** Botones extra que publica el reproductor (Me gusta, aleatorio, repetir…), con sus propios iconos. */
@Composable
internal fun CustomActionButton(controller: MediaController, action: PlaybackState.CustomAction) {
  val context = LocalContext.current
  val icon = remember(controller.packageName, action.icon) {
    runCatching {
      context.packageManager.getResourcesForApplication(controller.packageName).getDrawable(action.icon, null)
        .toBitmap(96, 96).asImageBitmap()
    }.getOrNull()
  }
  Box(
    Modifier.size(48.dp).clip(CircleShape).clickable { controller.transportControls.sendCustomAction(action, null) },
    contentAlignment = Alignment.Center,
  ) {
    if (icon != null) {
      Image(icon, contentDescription = action.name.toString(), colorFilter = ColorFilter.tint(Color.White), modifier = Modifier.size(26.dp))
    } else {
      Text(action.name.toString().take(2), color = Color.White)
    }
  }
}

/** Nombre del dispositivo por el que suena (auriculares, altavoz…), como One UI. */
@Composable
internal fun rememberOutputName(controller: MediaController): String {
  val context = LocalContext.current
  return remember(controller) {
    val outputs = setOf(
      AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER,
      AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_USB_HEADSET,
    )
    context.getSystemService(AudioManager::class.java).getDevices(AudioManager.GET_DEVICES_OUTPUTS)
      .firstOrNull { it.type in outputs }?.productName?.toString()?.takeIf { it.isNotBlank() } ?: tr("Este teléfono", "This phone")
  }
}

internal fun formatTime(ms: Long): String {
  val s = ms / 1000
  return "%02d:%02d".format(s / 60, s % 60)
}

internal fun DrawScope.drawPlay(c: Color) {
  val p = Path().apply {
    moveTo(size.width * 0.2f, size.height * 0.05f); lineTo(size.width * 0.95f, size.height / 2); lineTo(size.width * 0.2f, size.height * 0.95f); close()
  }
  drawPath(p, c)
}

internal fun DrawScope.drawPause(c: Color) {
  val w = size.width * 0.22f
  drawRoundRect(c, Offset(size.width * 0.18f, 0f), Size(w, size.height), CornerRadius(w / 2.2f))
  drawRoundRect(c, Offset(size.width * 0.6f, 0f), Size(w, size.height), CornerRadius(w / 2.2f))
}

internal fun DrawScope.drawSkip(c: Color, forward: Boolean) {
  val bar = size.width * 0.16f
  val tri = Path().apply {
    if (forward) {
      moveTo(size.width * 0.05f, size.height * 0.08f); lineTo(size.width - bar * 1.3f, size.height / 2); lineTo(size.width * 0.05f, size.height * 0.92f)
    } else {
      moveTo(size.width * 0.95f, size.height * 0.08f); lineTo(bar * 1.3f, size.height / 2); lineTo(size.width * 0.95f, size.height * 0.92f)
    }
    close()
  }
  drawPath(tri, c)
  drawRoundRect(c, Offset(if (forward) size.width - bar else 0f, size.height * 0.04f), Size(bar, size.height * 0.92f), CornerRadius(bar / 2.5f))
}

internal fun DrawScope.drawSpeaker(c: Color) {
  val p = Path().apply {
    moveTo(0f, size.height * 0.35f); lineTo(size.width * 0.3f, size.height * 0.35f); lineTo(size.width * 0.65f, 0f)
    lineTo(size.width * 0.65f, size.height); lineTo(size.width * 0.3f, size.height * 0.65f); lineTo(0f, size.height * 0.65f); close()
  }
  drawPath(p, c)
}

/** Icono de salida de audio de One UI: triángulo y dos arcos. */
internal fun DrawScope.drawOutput(c: Color) {
  val s = size.width
  val sw = s * 0.085f
  val tri = Path().apply { moveTo(s * 0.08f, s * 0.32f); lineTo(s * 0.08f, s * 0.68f); lineTo(s * 0.42f, s * 0.5f); close() }
  drawPath(tri, c)
  drawArc(c, -90f, 180f, false, Offset(s * 0.32f, s * 0.16f), Size(s * 0.6f, s * 0.68f), style = Stroke(sw, cap = StrokeCap.Round))
  drawArc(c, -90f, 180f, false, Offset(s * 0.46f, s * 0.36f), Size(s * 0.26f, s * 0.28f), style = Stroke(sw, cap = StrokeCap.Round))
}

/** Icono redondo del reproductor delante del título. */
internal fun DrawScope.drawPlayerBadge(c: Color) {
  val r = size.minDimension / 2
  drawCircle(c, radius = r - size.width * 0.06f, style = Stroke(size.width * 0.12f))
  drawCircle(c, radius = r * 0.55f, style = Stroke(size.width * 0.09f))
  val tri = Path().apply {
    moveTo(size.width * 0.44f, size.height * 0.38f); lineTo(size.width * 0.64f, size.height * 0.5f); lineTo(size.width * 0.44f, size.height * 0.62f); close()
  }
  drawPath(tri, c)
}

internal fun DrawScope.drawLock(c: Color) {
  val s = size.width
  drawRoundRect(c, Offset(s * 0.1f, s * 0.45f), Size(s * 0.8f, s * 0.55f), CornerRadius(s * 0.12f))
  drawArc(c, 180f, 180f, false, Offset(s * 0.25f, s * 0.05f), Size(s * 0.5f, s * 0.6f), style = Stroke(s * 0.13f))
}

internal fun DrawScope.drawClose(c: Color) {
  val sw = size.width * 0.16f
  drawLine(c, Offset.Zero, Offset(size.width, size.height), sw, StrokeCap.Round)
  drawLine(c, Offset(size.width, 0f), Offset(0f, size.height), sw, StrokeCap.Round)
}

/**
 * El reproductor de verdad (con la canción que suena), en pequeño, para ver en los ajustes cómo
 * queda cada cambio al momento. No responde a toques: tocarlo llama a `onTap`.
 */
@Composable
internal fun PlayerPreview(session: MusicSession, appearance: Appearance, onTap: () -> Unit, modifier: Modifier = Modifier) {
  BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
    val virtualW = 400.dp
    val virtualH = 860.dp
    val s = minOf(maxWidth / virtualW, maxHeight / virtualH)
    val frame = RoundedCornerShape(36.dp * s)
    Box(Modifier.size(virtualW * s, virtualH * s).shadow(12.dp, frame).clip(frame).border(1.dp, Color.White.copy(0.14f), frame)) {
      Box(Modifier.requiredSize(virtualW, virtualH).graphicsLayer { scaleX = s; scaleY = s }) {
        ControlScreen(session, isLocked = true, appearance = appearance, onClose = {}, onUnlock = {}, onGrantAccess = {})
      }
      // Capa encima que se queda con los toques (para no mover la música sin querer al desplazarte).
      Box(Modifier.matchParentSize().clickable(onClick = onTap))
    }
  }
}
