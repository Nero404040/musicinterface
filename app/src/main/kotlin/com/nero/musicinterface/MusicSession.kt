package com.nero.musicinterface

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat

/** Sigue la sesión multimedia del reproductor preferido y expone su estado a Compose. */
class MusicSession(private val context: Context) {
  private val manager = context.getSystemService(MediaSessionManager::class.java)
  private val listenerComponent = ComponentName(context, MediaListenerService::class.java)
  private val handler = Handler(Looper.getMainLooper())

  var hasAccess by mutableStateOf(false)
    private set
  var controller by mutableStateOf<MediaController?>(null)
    private set
  var metadata by mutableStateOf<MediaMetadata?>(null)
    private set
  var playback by mutableStateOf<PlaybackState?>(null)
    private set
  /** Cola del reproductor («Siguiente»: lo que viene; YT Music añade también relacionadas). */
  var queue by mutableStateOf<List<MediaSession.QueueItem>>(emptyList())
    private set
  var queueTitle by mutableStateOf<CharSequence?>(null)
    private set

  private val callback = object : MediaController.Callback() {
    override fun onMetadataChanged(m: MediaMetadata?) { metadata = m }
    override fun onPlaybackStateChanged(s: PlaybackState?) {
      playback = s
      // Si esta se pausa y otra app está sonando, pasamos a esa.
      if (s?.state != PlaybackState.STATE_PLAYING) repick()
    }
    override fun onQueueChanged(q: MutableList<MediaSession.QueueItem>?) { queue = q.orEmpty().toList() }
    override fun onQueueTitleChanged(t: CharSequence?) { queueTitle = t }
    override fun onSessionDestroyed() { bind(null) }
  }

  private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
    bind(Players.pick(list.orEmpty()))
  }

  private fun repick() {
    if (!hasAccess) return
    val list = runCatching { manager.getActiveSessions(listenerComponent) }.getOrNull() ?: return
    val best = Players.pick(list) ?: return
    if (best.playbackState?.state == PlaybackState.STATE_PLAYING) bind(best)
  }

  fun start() {
    hasAccess = NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
    if (!hasAccess) return
    try {
      manager.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent, handler)
      sessionsListener.onActiveSessionsChanged(manager.getActiveSessions(listenerComponent))
    } catch (_: SecurityException) {
      hasAccess = false
    }
  }

  fun stop() {
    runCatching { manager.removeOnActiveSessionsChangedListener(sessionsListener) }
    bind(null)
  }

  private fun bind(next: MediaController?) {
    if (next != null && next.sessionToken == controller?.sessionToken) return
    controller?.unregisterCallback(callback)
    controller = next
    metadata = next?.metadata
    playback = next?.playbackState
    queue = next?.queue.orEmpty().toList()
    queueTitle = next?.queueTitle
    next?.registerCallback(callback, handler)
  }
}
