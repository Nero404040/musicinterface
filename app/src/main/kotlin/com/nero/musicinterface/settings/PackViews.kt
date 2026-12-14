package com.nero.musicinterface.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nero.musicinterface.Appearance
import com.nero.musicinterface.Pack
import com.nero.musicinterface.tr

private const val MAX_NAME = 40

/** Packs de serie en una tira horizontal. Tocar uno lo aplica entero. */
@Composable
internal fun BuiltInPacksRow(packs: List<Pack>, current: Appearance, onApply: (Appearance) -> Unit) {
  LazyRow(
    Modifier.fillMaxWidth(),
    contentPadding = PaddingValues(horizontal = 20.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    items(packs) { pack ->
      PackCard(pack, selected = pack.appearance == current) { onApply(pack.appearance) }
    }
  }
}

@Composable
private fun PackCard(pack: Pack, selected: Boolean, onClick: () -> Unit) {
  val accent = MaterialTheme.colorScheme.primary
  val border by animateColorAsState(if (selected) accent else Color.Transparent, label = "bordePack")
  val scale by animateFloatAsState(
    if (selected) 1f else 0.96f,
    spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "escalaPack",
  )
  val shape = RoundedCornerShape(22.dp)
  Column(
    Modifier
      .width(150.dp)
      .graphicsLayer { scaleX = scale; scaleY = scale }
      .clip(shape)
      .background(CardBg)
      .border(2.dp, border, shape)
      .clickable(onClick = onClick)
      .padding(10.dp),
  ) {
    Box {
      MiniPreview(pack.appearance, Modifier.fillMaxWidth().aspectRatio(0.66f).clip(RoundedCornerShape(16.dp)))
      androidx.compose.animation.AnimatedVisibility(
        visible = selected,
        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
        enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)) + fadeIn(),
        exit = scaleOut() + fadeOut(),
      ) { CheckBadge() }
    }
    Spacer(Modifier.height(10.dp))
    Text(pack.name, color = TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Box(Modifier.height(34.dp)) {
      Text(pack.description, color = TextLo, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
  }
}

/** Tus estilos guardados: tocar aplica; con botones para renombrar y borrar. */
@Composable
internal fun MyStyles(
  packs: List<Pack>,
  current: Appearance,
  onApply: (Appearance) -> Unit,
  onSave: (String) -> Unit,
  onRename: (String, String) -> Unit,
  onDelete: (String) -> Unit,
) {
  var saving by remember { mutableStateOf(false) }
  var renaming by remember { mutableStateOf<String?>(null) }
  var deleting by remember { mutableStateOf<String?>(null) }
  val names = packs.map { it.name }.toSet()

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    if (packs.isEmpty()) {
      SettingsCard {
        Text(tr("Aún no tienes estilos guardados.", "You don't have any saved styles yet."), color = TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(tr("Ajusta el reproductor a tu gusto y guárdalo para volver a él cuando quieras.", "Set up the player the way you like and save it to come back to it any time."), color = TextLo, fontSize = 13.sp)
      }
    }
    packs.forEach { pack ->
      MyStyleRow(
        pack = pack,
        selected = pack.appearance == current,
        onApply = { onApply(pack.appearance) },
        onRename = { renaming = pack.name },
        onDelete = { deleting = pack.name },
      )
    }
    Button(
      onClick = { saving = true },
      modifier = Modifier.fillMaxWidth().height(50.dp),
      shape = RoundedCornerShape(16.dp),
      colors = ButtonDefaults.buttonColors(containerColor = CardBgHi, contentColor = TextHi),
    ) { Text(tr("Guardar estilo actual", "Save current style"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
  }

  if (saving) {
    NameDialog(
      title = tr("Guardar estilo", "Save style"),
      initial = "",
      confirmLabel = tr("Guardar", "Save"),
      taken = names,
      replaceIfTaken = true,
      onDismiss = { saving = false },
      onConfirm = { onSave(it); saving = false },
    )
  }
  renaming?.let { old ->
    NameDialog(
      title = tr("Cambiar nombre", "Rename"),
      initial = old,
      confirmLabel = tr("Cambiar", "Rename"),
      taken = names - old,
      replaceIfTaken = false,
      onDismiss = { renaming = null },
      onConfirm = { if (it != old) onRename(old, it); renaming = null },
    )
  }
  deleting?.let { name ->
    AlertDialog(
      onDismissRequest = { deleting = null },
      title = { Text(tr("¿Borrar «$name»?", "Delete “$name”?")) },
      text = { Text(tr("No se puede deshacer.", "This can't be undone.")) },
      confirmButton = {
        TextButton(onClick = { onDelete(name); deleting = null }) { Text(tr("Borrar", "Delete"), color = Color(0xFFFF6B6B)) }
      },
      dismissButton = { TextButton(onClick = { deleting = null }) { Text(tr("Cancelar", "Cancel")) } },
    )
  }
}

@Composable
private fun MyStyleRow(pack: Pack, selected: Boolean, onApply: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) {
  val accent = MaterialTheme.colorScheme.primary
  val border by animateColorAsState(if (selected) accent else Color.Transparent, label = "bordeEstilo")
  val shape = RoundedCornerShape(20.dp)
  Row(
    Modifier
      .fillMaxWidth()
      .clip(shape)
      .background(CardBg)
      .border(2.dp, border, shape)
      .clickable(onClick = onApply)
      .padding(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    MiniPreview(pack.appearance, Modifier.width(44.dp).height(66.dp).clip(RoundedCornerShape(10.dp)))
    Spacer(Modifier.width(12.dp))
    Column(Modifier.weight(1f)) {
      Text(pack.name, color = TextHi, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Text(if (selected) tr("En uso", "In use") else tr("Toca para aplicar", "Tap to apply"), color = if (selected) accent else TextLo, fontSize = 13.sp)
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        SmallAction(tr("Renombrar", "Rename"), TextLo, onRename)
        SmallAction(tr("Borrar", "Delete"), Color(0xFFFF6B6B), onDelete)
      }
    }
    AnimatedVisibility(
      visible = selected,
      enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
      exit = scaleOut() + fadeOut(),
    ) { CheckBadge(Modifier.padding(start = 8.dp)) }
  }
}

@Composable
private fun SmallAction(text: String, color: Color, onClick: () -> Unit) {
  Box(
    Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 6.dp),
  ) { Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
}

/**
 * Pide un nombre. Si ya existe: con [replaceIfTaken] avisa de que se sustituirá; si no, no deja
 * confirmar.
 */
@Composable
private fun NameDialog(
  title: String,
  initial: String,
  confirmLabel: String,
  taken: Set<String>,
  replaceIfTaken: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var field by remember { mutableStateOf(TextFieldValue(initial, TextRange(0, initial.length))) }
  val name = field.text.trim()
  val clash = name in taken
  val canConfirm = name.isNotEmpty() && (!clash || replaceIfTaken)
  val accent = MaterialTheme.colorScheme.primary

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column {
        OutlinedTextField(
          value = field,
          onValueChange = { field = if (it.text.length <= MAX_NAME) it else it.copy(text = it.text.take(MAX_NAME), selection = TextRange(MAX_NAME)) },
          singleLine = true,
          label = { Text(tr("Nombre", "Name")) },
          modifier = Modifier.fillMaxWidth(),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = accent,
            focusedLabelColor = accent,
            cursorColor = accent,
            unfocusedBorderColor = LineColor,
          ),
        )
        if (clash) {
          Spacer(Modifier.size(8.dp))
          Text(
            if (replaceIfTaken) tr("Ya tienes un estilo con este nombre: se sustituirá.", "You already have a style with this name: it will be replaced.") else tr("Ya tienes otro estilo con este nombre.", "You already have another style with this name."),
            color = Color(0xFFFFB44D),
            fontSize = 13.sp,
          )
        }
      }
    },
    confirmButton = {
      TextButton(onClick = { onConfirm(name) }, enabled = canConfirm) {
        Text(if (clash && replaceIfTaken) tr("Sustituir", "Replace") else confirmLabel)
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancelar", "Cancel")) } },
  )
}
