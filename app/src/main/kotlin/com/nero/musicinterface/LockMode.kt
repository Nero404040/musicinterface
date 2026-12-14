package com.nero.musicinterface

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.TileService

/** Interruptor del «modo pantalla de bloqueo»: si está activo, el reproductor sale al encender la pantalla. */
object LockMode {
  private const val PREFS = "lock_mode"
  private const val KEY = "enabled"

  fun isOn(context: Context): Boolean =
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)

  fun set(context: Context, on: Boolean) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply()
    // Que el botón de ajustes rápidos se actualice.
    TileService.requestListeningState(context, ComponentName(context, LockModeTile::class.java))
  }
}
