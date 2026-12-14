package com.nero.musicinterface.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nero.musicinterface.Appearance
import com.nero.musicinterface.Pack
import com.nero.musicinterface.tr

/** Lo que la pantalla muestra. */
internal data class SettingsState(
  val appearance: Appearance,
  val myPacks: List<Pack>,
  val builtInPacks: List<Pack>,
  val lockModeOn: Boolean,
  val hasAccess: Boolean,
  /** Permiso de notificaciones (Android 13+): sin él no puede abrir el reproductor al encender. */
  val notificationsOk: Boolean = true,
  /** Permiso de «pantalla completa» (Android 14+): es la vía para salir encima del bloqueo. */
  val fullScreenOk: Boolean = true,
)

/** Lo que la pantalla puede pedir; lo implementa SettingsActivity. */
internal class SettingsActions(
  /** Cambia y guarda al momento. */
  val edit: Edit,
  /** Solo actualiza la pantalla (mientras se arrastra un deslizador). */
  val live: Edit,
  /** Guarda lo que hay en pantalla. */
  val commit: () -> Unit,
  /** Aplica un pack entero y lo guarda. */
  val apply: (Appearance) -> Unit,
  val setLockMode: (Boolean) -> Unit,
  val grantAccess: () -> Unit,
  val grantNotifications: () -> Unit = {},
  val grantFullScreen: () -> Unit = {},
  val openPreview: () -> Unit,
  val savePack: (String) -> Unit,
  val renamePack: (String, String) -> Unit,
  val deletePack: (String) -> Unit,
  /** Abre el editor libre (arrastrar y colocar cada pieza). */
  val openEditor: () -> Unit = {},
)

@Composable
internal fun SettingsScreen(state: SettingsState, actions: SettingsActions, preview: @Composable (Modifier) -> Unit) {
  val a = state.appearance
  var confirmReset by remember { mutableStateOf(false) }
  val accent = MaterialTheme.colorScheme.primary

  var showPreview by rememberSaveable { mutableStateOf(true) }
  var query by rememberSaveable { mutableStateOf("") }
  Column(Modifier.fillMaxSize().background(SettingsBg).systemBarsPadding()) {
  // Vista previa fija arriba: se ve cómo queda mientras cambias cosas abajo.
  AnimatedVisibility(showPreview) {
    preview(Modifier.fillMaxWidth().height(330.dp).padding(top = 10.dp, bottom = 6.dp))
  }
  Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
    TextButton(onClick = { showPreview = !showPreview }) {
      Text(if (showPreview) tr("Ocultar vista previa", "Hide preview") else tr("Mostrar vista previa", "Show preview"), color = TextLo, fontSize = 13.sp)
    }
  }
  Column(
    Modifier
      .fillMaxWidth()
      .weight(1f)
      .verticalScroll(rememberScrollState())
      .padding(vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    val side = Modifier.padding(horizontal = 20.dp)

    Row(side.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Text("Music Interface", color = TextHi, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
      TextButton(onClick = { confirmReset = true }) { Text(tr("Restablecer", "Reset"), color = TextLo, fontSize = 14.sp) }
    }

    if (state.hasAccess && !state.notificationsOk) {
      PermissionCard(side, tr("Falta un permiso", "Permission needed"), tr("Sin «Notificaciones» no puedo abrir el reproductor al encender la pantalla. No verás ninguna notificación: solo la uso un instante para abrirlo.", "Without “Notifications” I can't open the player when the screen turns on. You won't see any notification: I only use it for a moment to open the player."), tr("Permitir", "Allow"), actions.grantNotifications)
    }
    if (state.hasAccess && state.notificationsOk && !state.fullScreenOk) {
      PermissionCard(side, tr("Falta un permiso", "Permission needed"), tr("Activa «Notificaciones a pantalla completa» para que el reproductor salga encima de la pantalla de bloqueo.", "Turn on “Full-screen notifications” so the player shows up over the lock screen."), tr("Abrir ajuste", "Open setting"), actions.grantFullScreen)
    }
    if (!state.hasAccess) {
      Column(
        side
          .fillMaxWidth()
          .clip(RoundedCornerShape(22.dp))
          .background(Color(0xFF2A2116))
          .border(1.dp, Color(0xFF5A4220), RoundedCornerShape(22.dp))
          .padding(16.dp),
      ) {
        Text(tr("Falta un permiso", "Permission needed"), color = Color(0xFFFFC266), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(
          tr("Sin «Acceso a notificaciones» no puedo ver ni mover la música.", "Without “Notification access” I can't see or control your music."),
          color = TextHi,
          fontSize = 14.sp,
        )
        Spacer(Modifier.height(12.dp))
        Button(
          onClick = actions.grantAccess,
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFC266), contentColor = Color.Black),
        ) { Text(tr("Conceder permiso", "Grant permission"), fontWeight = FontWeight.SemiBold) }
      }
    }

    SettingsCard(side) {
      SwitchRow(
        tr("Música en bloqueo", "Music on lock screen"),
        tr("Sale al encender la pantalla con música puesta (YT Music, Spotify o cualquier app). La X del reproductor lo apaga; vuelve a activarlo aquí o en los ajustes rápidos.", "Shows up when you turn on the screen with music on (YT Music, Spotify or any app). The player's X turns it off; turn it back on here or in Quick Settings."),
        state.lockModeOn,
        onChange = actions.setLockMode,
      )
    }

    Button(
      onClick = actions.openPreview,
      modifier = side.fillMaxWidth().height(54.dp),
      shape = RoundedCornerShape(18.dp),
      colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = contentOn(accent)),
    ) { Text(tr("Ver cómo queda", "See how it looks"), fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }

    SectionTitle(tr("Packs", "Packs"), side)
    BuiltInPacksRow(state.builtInPacks, a, actions.apply)

    SectionTitle(tr("Mis estilos", "My styles"), side)
    Column(side) {
      MyStyles(
        packs = state.myPacks,
        current = a,
        onApply = actions.apply,
        onSave = actions.savePack,
        onRename = actions.renamePack,
        onDelete = actions.deletePack,
      )
    }

    SectionTitle(tr("Personalizar", "Customize"), side)
    SearchField(query, onChange = { query = it }, modifier = side)
    Column(side) {
      CustomizeSections(a, actions.edit, actions.live, actions.commit, query = query, openEditor = actions.openEditor)
    }

    Spacer(Modifier.height(24.dp))
  }
  }

  if (confirmReset) {
    AlertDialog(
      onDismissRequest = { confirmReset = false },
      title = { Text(tr("¿Restablecer la apariencia?", "Reset the appearance?")) },
      text = { Text(tr("Todo vuelve a como venía de serie. Tus estilos guardados no se tocan.", "Everything goes back to the defaults. Your saved styles stay as they are.")) },
      confirmButton = {
        TextButton(onClick = { actions.apply(Appearance()); confirmReset = false }) { Text(tr("Restablecer", "Reset")) }
      },
      dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(tr("Cancelar", "Cancel")) } },
    )
  }
}

/** Buscador de ajustes: deja solo las secciones que contienen el texto. */
@Composable
private fun SearchField(query: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
  val accent = MaterialTheme.colorScheme.primary
  OutlinedTextField(
    value = query,
    onValueChange = { onChange(it.take(40)) },
    singleLine = true,
    placeholder = { Text(tr("Buscar ajuste…", "Search settings…"), color = TextLo) },
    trailingIcon = {
      if (query.isNotEmpty()) TextButton(onClick = { onChange("") }) { Text(tr("Borrar", "Clear"), color = TextLo, fontSize = 13.sp) }
    },
    shape = RoundedCornerShape(18.dp),
    modifier = modifier.fillMaxWidth(),
    colors = OutlinedTextFieldDefaults.colors(
      focusedBorderColor = accent,
      cursorColor = accent,
      unfocusedBorderColor = LineColor,
      focusedContainerColor = CardBg,
      unfocusedContainerColor = CardBg,
      focusedTextColor = TextHi,
      unfocusedTextColor = TextHi,
    ),
  )
}

@Composable
private fun PermissionCard(modifier: Modifier, title: String, text: String, button: String, onClick: () -> Unit) {
  Column(
    modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .background(Color(0xFF2A2116))
      .border(1.dp, Color(0xFF5A4220), RoundedCornerShape(22.dp))
      .padding(16.dp),
  ) {
    Text(title, color = Color(0xFFFFC266), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    Text(text, color = TextHi, fontSize = 14.sp)
    Spacer(Modifier.height(12.dp))
    Button(
      onClick = onClick,
      shape = RoundedCornerShape(14.dp),
      colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFC266), contentColor = Color.Black),
    ) { Text(button, fontWeight = FontWeight.SemiBold) }
  }
}
