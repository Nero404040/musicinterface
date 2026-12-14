package com.nero.musicinterface

/** Reproductores que la app sabe controlar, por orden de preferencia. */
object Players {
  val PACKAGES = listOf(
    "app.revanced.android.apps.youtube.music",
    "com.google.android.apps.youtube.music",
  )

  /** Devuelve la sesión del reproductor preferido, o null si no hay ninguno de la lista. */
  fun <T> pickPreferred(sessions: List<T>, packageOf: (T) -> String): T? =
    PACKAGES.firstNotNullOfOrNull { pkg -> sessions.firstOrNull { packageOf(it) == pkg } }
}
