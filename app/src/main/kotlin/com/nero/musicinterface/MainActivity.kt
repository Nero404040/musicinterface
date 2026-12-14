package com.nero.musicinterface

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nero.musicinterface.ui.ControlScreen

/**
 * Reproductor a pantalla completa. Se muestra encima de la pantalla de bloqueo (showWhenLocked):
 * si el modo está activo, el servicio lo deja preparado al apagar la pantalla. Mientras está abierto, los
 * toques van a sus botones y no al desbloqueo. Desde aquí solo se controla la música: todo lo
 * que lleva al resto del móvil (desbloquear, ajustes del permiso) pide el PIN.
 */
class MainActivity : ComponentActivity() {
  private lateinit var session: MusicSession
  private val keyguard by lazy { getSystemService(KeyguardManager::class.java) }
  private var isLocked by mutableStateOf(false)
  private var appearance by mutableStateOf(Appearance())
  // Si desbloqueas (huella, cara, PIN) con el reproductor delante, se quita y vas al móvil.
  private val unlocked = object : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
      if (intent.action == Intent.ACTION_USER_PRESENT) finish()
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setShowWhenLocked(true)
    enableEdgeToEdge()
    session = MusicSession(this)
    isOpen = true
    registerReceiver(unlocked, IntentFilter(Intent.ACTION_USER_PRESENT))
    setContent {
      ControlScreen(
        session = session,
        isLocked = isLocked,
        appearance = appearance,
        // En la pantalla de bloqueo, la X apaga el modo: no vuelve a salir hasta que lo actives
        // (ajustes rápidos o la app). Abierto desde los ajustes, solo cierra.
        onClose = { if (keyguard.isKeyguardLocked) LockMode.set(this, false); finish() },
        onUnlock = { dismissKeyguardThen { finish() } },
        onGrantAccess = { dismissKeyguardThen { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } },
      )
    }
  }

  override fun onStart() {
    super.onStart()
    // Borra la notificación que nos ha abierto (ver MediaListenerService).
    getSystemService(NotificationManager::class.java).cancel(MediaListenerService.LAUNCH_NOTIFICATION_ID)
    isLocked = keyguard.isKeyguardLocked
    appearance = Appearance.load(this)
    session.start()
  }

  override fun onStop() {
    // Si se va a segundo plano con la pantalla encendida (p. ej. tras «Ver cómo queda» y salir al
    // inicio), se cierra del todo: así el servicio puede volver a sacarlo la próxima vez. Si se
    // para porque se apaga la pantalla, se queda (y sigue ahí al encenderla, sin relanzarlo, que
    // es lo que encendía la pantalla sola).
    if (getSystemService(PowerManager::class.java).isInteractive && !isChangingConfigurations) finish()
    session.stop()
    super.onStop()
  }

  override fun onDestroy() {
    unregisterReceiver(unlocked)
    isOpen = false
    super.onDestroy()
  }

  companion object {
    /** Si está en pantalla, el servicio no vuelve a lanzarlo. */
    @Volatile var isOpen = false
      private set
  }

  private fun dismissKeyguardThen(action: () -> Unit) {
    if (keyguard.isKeyguardLocked) {
      keyguard.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
        override fun onDismissSucceeded() = action()
      })
    } else {
      action()
    }
  }
}
