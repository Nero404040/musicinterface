package com.nero.musicinterface

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.app.NotificationManagerCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.nero.musicinterface.settings.MiniPreview
import com.nero.musicinterface.settings.SettingsActions
import com.nero.musicinterface.ui.PlayerPreview
import com.nero.musicinterface.settings.SettingsDefaultAccent
import com.nero.musicinterface.settings.SettingsScreen
import com.nero.musicinterface.settings.SettingsState
import com.nero.musicinterface.settings.SettingsTheme

/** Lo que se abre desde el icono de la app (con el móvil desbloqueado): modo, packs y apariencia. */
class SettingsActivity : ComponentActivity() {
  private var modeOn by mutableStateOf(false)
  private var appearance by mutableStateOf(Appearance())
  private var hasAccess by mutableStateOf(false)
  private var notificationsOk by mutableStateOf(true)
  private var fullScreenOk by mutableStateOf(true)
  private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { notificationsOk = it }
  private var myPacks by mutableStateOf(emptyList<Pack>())
  /** La música que suena, para la vista previa en vivo. */
  private val session by lazy { MusicSession(this) }

  private val actions = SettingsActions(
    edit = { change -> update(change(appearance)) },
    live = { change -> appearance = change(appearance) },
    commit = { Appearance.save(this, appearance) },
    apply = { a -> update(a) },
    setLockMode = { on ->
      modeOn = on
      LockMode.set(this, on)
    },
    grantAccess = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
    grantNotifications = {
      if (Build.VERSION.SDK_INT >= 33) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    },
    grantFullScreen = {
      runCatching {
        startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:$packageName")))
      }.onFailure { startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)) }
    },
    openPreview = { startActivity(Intent(this, MainActivity::class.java)) },
    openEditor = { startActivity(Intent(this, EditorActivity::class.java)) },
    savePack = { name ->
      PackStore.save(this, name, appearance)
      myPacks = PackStore.mine(this)
    },
    renamePack = { old, new ->
      PackStore.rename(this, old, new)
      myPacks = PackStore.mine(this)
    },
    deletePack = { name ->
      PackStore.delete(this, name)
      myPacks = PackStore.mine(this)
    },
  )

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val a = appearance
      val accent = if (a.accent == Appearance.AccentMode.CUSTOM) Color(a.accentColor) else SettingsDefaultAccent
      SettingsTheme(accent) {
        SettingsScreen(
          state = SettingsState(
            appearance = a,
            myPacks = myPacks,
            builtInPacks = BuiltInPacks.all,
            lockModeOn = modeOn,
            hasAccess = hasAccess,
            notificationsOk = notificationsOk,
            fullScreenOk = fullScreenOk,
          ),
          actions = actions,
          preview = { m ->
            if (session.controller != null) {
              PlayerPreview(session, a, onTap = actions.openPreview, modifier = m)
            } else {
              Box(m, contentAlignment = Alignment.Center) {
                MiniPreview(a, Modifier.fillMaxHeight().aspectRatio(0.47f))
              }
            }
          },
        )
      }
    }
  }

  // Al volver de la vista previa, del permiso o de los ajustes rápidos, se recarga todo.
  override fun onResume() {
    super.onResume()
    modeOn = LockMode.isOn(this)
    appearance = Appearance.load(this)
    myPacks = PackStore.mine(this)
    hasAccess = NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName)
    notificationsOk = Build.VERSION.SDK_INT < 33 ||
      checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    fullScreenOk = Build.VERSION.SDK_INT < 34 || getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
    session.start()
  }

  override fun onPause() {
    super.onPause()
    session.stop()
  }

  private fun update(a: Appearance) {
    appearance = a
    Appearance.save(this, a)
  }
}
