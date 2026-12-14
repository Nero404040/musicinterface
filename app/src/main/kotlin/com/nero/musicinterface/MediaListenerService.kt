package com.nero.musicinterface

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.session.MediaSessionManager
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.util.Log

/**
 * Android solo deja leer y controlar las sesiones multimedia de otras apps a quien tiene
 * concedido el «Acceso a notificaciones», y ese permiso va ligado a un servicio de este tipo.
 * No leemos ni guardamos ninguna notificación.
 *
 * Como el sistema mantiene este servicio vivo, lo aprovechamos para vigilar el encendido de
 * pantalla: si el modo está activo y YT Music está abierto, abrimos el reproductor encima del bloqueo.
 */
class MediaListenerService : NotificationListenerService() {
  private var registered = false
  private val handler = Handler(Looper.getMainLooper())

  private val screenEvents = object : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
      when (intent.action) {
        // Lo abrimos al APAGAR la pantalla para que al encenderla ya esté ahí, sin retraso.
        Intent.ACTION_SCREEN_OFF -> maybeShowPlayer(requireLocked = false)
        // Por si al apagar no dio tiempo (p. ej. el modo se activó con la pantalla apagada).
        Intent.ACTION_SCREEN_ON -> maybeShowPlayer(requireLocked = true)
      }
    }
  }

  override fun onListenerConnected() {
    if (!registered) {
      registerReceiver(screenEvents, IntentFilter().apply {
        addAction(Intent.ACTION_SCREEN_OFF)
        addAction(Intent.ACTION_SCREEN_ON)
      })
      registered = true
    }
  }

  // Samsung a veces desconecta el servicio (ahorro de batería): pedimos que nos vuelva a conectar,
  // si no, dejaríamos de enterarnos del encendido de pantalla aunque el modo siga activo.
  override fun onListenerDisconnected() {
    unregister()
    runCatching { requestRebind(ComponentName(this, MediaListenerService::class.java)) }
  }

  override fun onDestroy() {
    unregister()
    super.onDestroy()
  }

  private fun unregister() {
    if (registered) {
      runCatching { unregisterReceiver(screenEvents) }
      registered = false
    }
  }

  private fun maybeShowPlayer(requireLocked: Boolean) {
    if (!LockMode.isOn(this) || MainActivity.isOpen || !isPlayerOpen()) return
    if (requireLocked && !getSystemService(KeyguardManager::class.java).isKeyguardLocked) return
    // Android no deja abrir pantallas desde segundo plano. La vía que permite es un «intent de
    // pantalla completa» (la que usan alarmas y llamadas): con el móvil bloqueado abre la
    // pantalla directamente. La notificación que lo lleva se borra en cuanto se abre.
    val notifications = getSystemService(NotificationManager::class.java)
    if (!notifications.canUseFullScreenIntent()) {
      Log.w(TAG, "Sin permiso de pantalla completa: no abro el reproductor")
      return
    }
    notifications.createNotificationChannel(
      NotificationChannel(CHANNEL, tr("Abrir reproductor en la pantalla de bloqueo", "Open the player on the lock screen"), NotificationManager.IMPORTANCE_HIGH).apply {
        setSound(null, null)
        enableVibration(false)
        setShowBadge(false)
      }
    )
    val open = PendingIntent.getActivity(
      this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
    val notification = Notification.Builder(this, CHANNEL)
      .setSmallIcon(R.drawable.ic_launcher_monochrome)
      .setContentTitle(getString(R.string.app_name))
      .setCategory(Notification.CATEGORY_TRANSPORT)
      .setFullScreenIntent(open, true)
      .setTimeoutAfter(5_000)
      .build()
    // Si quedó una anterior sin borrar, publicar otra con el mismo id sería solo una actualización
    // y el sistema no volvería a abrir la pantalla: la quitamos primero.
    handler.removeCallbacksAndMessages(null)
    notifications.cancel(LAUNCH_NOTIFICATION_ID)
    notifications.notify(LAUNCH_NOTIFICATION_ID, notification)
    // El sistema la publica de forma asíncrona: la borramos en cuanto ha hecho su trabajo.
    handler.postDelayed({ notifications.cancel(LAUNCH_NOTIFICATION_ID) }, 1_500)
  }

  /** El reproductor está abierto (sonando o en pausa). */
  private fun isPlayerOpen(): Boolean = try {
    val sessions = getSystemService(MediaSessionManager::class.java)
      .getActiveSessions(ComponentName(this, MediaListenerService::class.java))
    Players.pickPreferred(sessions) { it.packageName } != null
  } catch (_: SecurityException) {
    false
  }

  companion object {
    private const val TAG = "MusicInterface"
    private const val CHANNEL = "lockscreen_launch"
    const val LAUNCH_NOTIFICATION_ID = 1
  }
}
