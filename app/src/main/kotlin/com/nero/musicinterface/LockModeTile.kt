package com.nero.musicinterface

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Botón de los ajustes rápidos para activar o desactivar el modo pantalla de bloqueo. */
class LockModeTile : TileService() {
  override fun onStartListening() = refresh()

  override fun onClick() {
    LockMode.set(this, !LockMode.isOn(this))
    refresh()
  }

  private fun refresh() {
    val tile = qsTile ?: return
    val on = LockMode.isOn(this)
    tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
    tile.subtitle = if (on) tr("Activado", "On") else tr("Desactivado", "Off")
    tile.updateTile()
  }
}
