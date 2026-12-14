package com.nero.musicinterface

import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Temporizador de apagado: pausa la música pasados unos minutos o al terminar la canción.
 *
 * Vive en el proceso (no en la pantalla del reproductor): el servicio de escucha de notificaciones
 * lo mantiene vivo, así que sigue contando aunque se cierre el reproductor. Guarda su propio
 * MediaController hecho con el token de la sesión, independiente de la actividad.
 *
 * Todo se llama y se ejecuta en el hilo principal.
 */
object SleepTimer {
  /**
   * Momento (SystemClock.elapsedRealtime) en que se pausará; null si no hay cuenta atrás. En
   * «Fin de la canción» es null mientras está en pausa o si no se sabe la duración.
   */
  var endsAt by mutableStateOf<Long?>(null)
    private set

  /** Modo «Fin de la canción»: pausa al acabar la canción que suena. */
  var endOfSong by mutableStateOf(false)
    private set

  /** Duración total de la cuenta atrás actual, en ms (para el anillo de progreso). */
  var totalMs by mutableLongStateOf(0L)
    private set

  /** ¿Hay un temporizador puesto? */
  val active: Boolean get() = endsAt != null || endOfSong

  /** Margen para pausar justo antes de que empiece la siguiente canción. */
  private const val END_OF_SONG_EARLY_MS = 250L

  private val handler = Handler(Looper.getMainLooper())
  private var appContext: Context? = null
  private var token: MediaSession.Token? = null
  private var watched: MediaController? = null
  /** Identidad de la canción que sonaba al poner «Fin de la canción». */
  private var songKey: String? = null

  private val expire = Runnable { fire() }

  private val callback = object : MediaController.Callback() {
    override fun onMetadataChanged(metadata: MediaMetadata?) {
      if (!endOfSong) return
      val key = keyOf(metadata)
      // Otra canción: la anterior ya terminó (o la han cambiado), así que se pausa.
      if (key != null && songKey != null && key != songKey) fire()
      else if (songKey == null) songKey = key
    }

    override fun onPlaybackStateChanged(state: PlaybackState?) {
      if (endOfSong) scheduleEndOfSong(state, watched?.metadata)
    }

    override fun onSessionDestroyed() = cancel()
  }

  /** Pausa dentro de [minutes] minutos. */
  fun start(context: Context, minutes: Int, controller: MediaController) {
    if (minutes <= 0) return
    attach(context, controller)
    endOfSong = false
    songKey = null
    val ms = minutes * 60_000L
    totalMs = ms
    endsAt = SystemClock.elapsedRealtime() + ms
    handler.removeCallbacks(expire)
    handler.postDelayed(expire, ms)
  }

  /** Pausa al terminar la canción que suena ahora. */
  fun startEndOfSong(context: Context, controller: MediaController) {
    val ctl = attach(context, controller)
    endOfSong = true
    songKey = keyOf(ctl.metadata)
    scheduleEndOfSong(ctl.playbackState, ctl.metadata)
  }

  /** Quita el temporizador sin pausar. */
  fun cancel() {
    handler.removeCallbacks(expire)
    watched?.unregisterCallback(callback)
    watched = null
    token = null
    appContext = null
    songKey = null
    endsAt = null
    endOfSong = false
    totalMs = 0L
  }

  /** Ms que quedan (0 si ya debería haber saltado); null si no hay cuenta atrás. */
  fun remainingMs(now: Long = SystemClock.elapsedRealtime()): Long? = endsAt?.let { (it - now).coerceAtLeast(0L) }

  // --- Interno ---

  /** Se engancha a la sesión del controlador con un MediaController propio. */
  private fun attach(context: Context, controller: MediaController): MediaController {
    val app = context.applicationContext
    val newToken = controller.sessionToken
    val current = watched
    if (current != null && token == newToken) return current
    current?.unregisterCallback(callback)
    val own = runCatching { MediaController(app, newToken) }.getOrDefault(controller)
    own.registerCallback(callback, handler)
    appContext = app
    token = newToken
    watched = own
    return own
  }

  /** Recalcula cuándo acaba la canción según la posición y la duración actuales. */
  private fun scheduleEndOfSong(state: PlaybackState?, metadata: MediaMetadata?) {
    handler.removeCallbacks(expire)
    val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
    if (state == null || duration <= 0L) {
      endsAt = null
      totalMs = 0L
      return
    }
    val now = SystemClock.elapsedRealtime()
    val playing = state.state == PlaybackState.STATE_PLAYING
    var position = state.position
    if (playing && state.lastPositionUpdateTime > 0L) {
      position += ((now - state.lastPositionUpdateTime) * state.playbackSpeed).toLong()
    }
    val speed = if (state.playbackSpeed > 0f) state.playbackSpeed else 1f
    val remaining = (((duration - position).coerceAtLeast(0L)) / speed).toLong()
    totalMs = (duration / speed).toLong()
    // En pausa no hay cuenta atrás (la canción no avanza): se reprograma al volver a sonar.
    if (!playing) {
      endsAt = null
      return
    }
    endsAt = now + remaining
    handler.postDelayed(expire, (remaining - END_OF_SONG_EARLY_MS).coerceAtLeast(0L))
  }

  /** Pausa el reproductor y quita el temporizador. */
  private fun fire() {
    val ctl = watched ?: run {
      val app = appContext
      val t = token
      if (app != null && t != null) runCatching { MediaController(app, t) }.getOrNull() else null
    }
    runCatching { ctl?.transportControls?.pause() }
    cancel()
  }

  private fun keyOf(m: MediaMetadata?): String? {
    if (m == null) return null
    val id = m.getString(MediaMetadata.METADATA_KEY_MEDIA_ID)
    if (!id.isNullOrEmpty()) return "id:$id"
    val title = m.getString(MediaMetadata.METADATA_KEY_TITLE) ?: return null
    return "t:$title|${m.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()}"
  }
}
