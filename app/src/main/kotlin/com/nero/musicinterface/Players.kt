package com.nero.musicinterface

/**
 * Qué reproductor controlar. Vale cualquier app con sesión multimedia (YT Music, Spotify, Apple
 * Music, Deezer…). Manda la que está sonando; si suenan o están en pausa varias, gana la de la
 * lista de preferidas y, si no, la más reciente (el sistema da las sesiones en ese orden).
 */
object Players {
  /** Preferidas, por orden. */
  val PREFERRED = listOf(
    "app.revanced.android.apps.youtube.music",
    "com.google.android.apps.youtube.music",
    "com.spotify.music",
  )

  /** Sesiones que no son un reproductor: llamadas, el móvil o reloj remoto por Bluetooth y esta app. */
  private val IGNORED = setOf(
    "com.android.server.telecom",
    "com.android.bluetooth",
    "com.nero.musicinterface",
  )

  /**
   * Devuelve la sesión que se debe controlar, o null si no hay ningún reproductor.
   * [hasMedia] descarta sesiones sin canción (apps que dejan la sesión abierta sin nada cargado).
   */
  fun <T> pickPreferred(
    sessions: List<T>,
    packageOf: (T) -> String,
    isPlaying: (T) -> Boolean = { false },
    hasMedia: (T) -> Boolean = { true },
  ): T? {
    val players = sessions.filter { packageOf(it) !in IGNORED && hasMedia(it) }
    fun best(list: List<T>): T? =
      PREFERRED.firstNotNullOfOrNull { pkg -> list.firstOrNull { packageOf(it) == pkg } } ?: list.firstOrNull()
    return best(players.filter(isPlaying)) ?: best(players)
  }
}

/** [Players.pickPreferred] para las sesiones del sistema. */
fun Players.pick(sessions: List<android.media.session.MediaController>): android.media.session.MediaController? =
  pickPreferred(
    sessions,
    packageOf = { it.packageName },
    isPlaying = { it.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING },
    hasMedia = { it.metadata != null },
  )
