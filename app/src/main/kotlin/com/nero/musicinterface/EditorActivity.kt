package com.nero.musicinterface

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.nero.musicinterface.editor.EditorScreen

/**
 * Editor del diseño libre (se abre desde los ajustes, con el móvil desbloqueado): mover cada pieza
 * arrastrando, cambiar su tamaño, ocultarla o mostrarla. Usa la canción que suena para que veas
 * cómo queda de verdad; sin música, piezas de ejemplo. «Guardar» deja el diseño en Libre.
 */
class EditorActivity : ComponentActivity() {
  private val session by lazy { MusicSession(this) }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val initial = Appearance.load(this)
    setContent {
      EditorScreen(
        session = session,
        initial = initial,
        onSave = { a ->
          Appearance.save(this, a.copy(layout = Appearance.Layout.FREE))
          setResult(RESULT_OK)
          finish()
        },
        onCancel = { finish() },
      )
    }
  }

  override fun onResume() {
    super.onResume()
    session.start()
  }

  override fun onPause() {
    super.onPause()
    session.stop()
  }

  companion object {
    /** Intent para abrir el editor (p. ej. desde los ajustes). */
    fun intent(context: Context): Intent = Intent(context, EditorActivity::class.java)
  }
}
