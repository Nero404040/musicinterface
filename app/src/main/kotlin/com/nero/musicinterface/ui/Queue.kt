package com.nero.musicinterface.ui

import android.media.session.MediaController
import android.media.session.MediaSession
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nero.musicinterface.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

// Panel de la cola «Siguiente» que publica la app de música en su sesión multimedia.

/** Fondo del panel: casi negro, un pelín translúcido. */
private val QueueSheetBg = Color(0xFF14141A)

/** Botón de la barra superior que abre la cola. */
@Composable
internal fun QueueButton(onClick: () -> Unit) {
  val theme = LocalPlayerTheme.current
  val source = remember { MutableInteractionSource() }
  val pressed by source.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed && theme.animate) 0.86f else 1f,
    animationSpec = spring(dampingRatio = 0.45f, stiffness = 600f),
    label = "queueButtonScale",
  )
  Box(
    Modifier
      .size(44.dp)
      .graphicsLayer { scaleX = scale; scaleY = scale }
      .clip(CircleShape)
      .background(Glass)
      .clickable(interactionSource = source, indication = null, onClick = onClick)
      .semantics { contentDescription = tr("Cola de reproducción", "Queue") },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(Modifier.size(20.dp)) { drawQueueGlyph(Color.White) }
  }
}

/**
 * Panel a pantalla completa (encima del reproductor) con la cola del reproductor. Tocar una
 * canción la pone (skipToQueueItem). `activeId` es la que suena (PlaybackState.activeQueueItemId).
 */
@Composable
internal fun QueueSheet(
  queue: List<MediaSession.QueueItem>,
  title: CharSequence?,
  activeId: Long,
  controller: MediaController,
  onDismiss: () -> Unit,
) {
  val theme = LocalPlayerTheme.current
  val scope = rememberCoroutineScope()
  val density = LocalDensity.current
  val currentOnDismiss by rememberUpdatedState(onDismiss)

  // 0 = fuera de pantalla, 1 = abierto.
  val enter = remember { Animatable(0f) }
  // Lo que el dedo ha bajado el panel, en píxeles (>= 0).
  var drag by remember { mutableFloatStateOf(0f) }
  var closing by remember { mutableStateOf(false) }
  val thresholdPx = with(density) { 120.dp.toPx() }

  fun dismiss() {
    if (closing) return
    closing = true
    scope.launch {
      if (theme.animate) enter.animateTo(0f, tween(theme.ms(260), easing = FastOutLinearInEasing))
      currentOnDismiss()
    }
  }

  suspend fun settle(velocity: Float) {
    if (drag > thresholdPx || velocity > 1800f) {
      dismiss()
    } else if (drag > 0f) {
      animate(drag, 0f, velocity, spring(dampingRatio = 0.75f, stiffness = 500f)) { v, _ -> drag = max(0f, v) }
    }
  }

  LaunchedEffect(Unit) {
    if (theme.animate) enter.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = 380f)) else enter.snapTo(1f)
  }

  BackHandler(enabled = !closing) { dismiss() }

  // Arrastrar la lista hacia abajo estando arriba del todo baja el panel; al soltar decide.
  val nested = remember {
    object : NestedScrollConnection {
      override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (drag > 0f && available.y < 0f) {
          val take = max(available.y, -drag)
          drag += take
          return Offset(0f, take)
        }
        return Offset.Zero
      }

      override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y > 0f && !closing) {
          drag += available.y
          return Offset(0f, available.y)
        }
        return Offset.Zero
      }

      override suspend fun onPreFling(available: Velocity): Velocity {
        if (drag > 0f) {
          settle(available.y)
          return available
        }
        return Velocity.Zero
      }
    }
  }

  // Filas: «Ya escuchadas», la que suena y «A continuación».
  val activeIndex = queue.indexOfFirst { it.queueId == activeId }
  val entries = remember(queue, activeIndex) { buildQueueEntries(queue, activeIndex) }
  val activeEntry = entries.indexOfFirst { it is QueueEntry.Song && it.kind == QueueRowKind.ACTIVE }
  val listState = rememberLazyListState(initialFirstVisibleItemIndex = (activeEntry - 1).coerceAtLeast(0))
  // Solo las filas que aparecen nada más abrir entran escalonadas; las demás, ya colocadas.
  val staggerUntil = remember { SystemClock.uptimeMillis() + 700L }

  // Si la canción cambia sola y queda fuera de la vista, la seguimos.
  LaunchedEffect(activeEntry) {
    if (activeEntry < 0) return@LaunchedEffect
    val visible = listState.layoutInfo.visibleItemsInfo
    if (visible.isNotEmpty() && visible.none { it.index == activeEntry }) {
      listState.animateScrollToItem((activeEntry - 1).coerceAtLeast(0))
    }
  }

  val sheetCorner = theme.corner.coerceIn(16.dp, 32.dp)
  val rowShape = RoundedCornerShape(theme.corner.coerceIn(8.dp, 20.dp))
  val thumbShape = RoundedCornerShape((theme.corner * 0.5f).coerceIn(4.dp, 12.dp))

  BoxWithConstraints(Modifier.fillMaxSize()) {
    val fullPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
    val maxSheet = maxHeight * 0.88f

    // Velo oscuro: tocarlo cierra.
    Box(
      Modifier
        .fillMaxSize()
        .graphicsLayer {
          val open = enter.value.coerceIn(0f, 1f)
          val dragFade = 1f - (drag / (fullPx * 0.7f)).coerceIn(0f, 1f)
          alpha = open * dragFade
        }
        .background(Color.Black.copy(alpha = 0.7f))
        .pointerInput(Unit) { detectTapGestures { dismiss() } },
    )

    Column(
      Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .heightIn(max = maxSheet)
        .graphicsLayer { translationY = max(0f, (1f - enter.value) * fullPx) + drag }
        .clip(RoundedCornerShape(topStart = sheetCorner, topEnd = sheetCorner))
        .background(QueueSheetBg)
        // Que los toques en huecos del panel no caigan al velo y lo cierren.
        .pointerInput(Unit) { detectTapGestures { } }
        .nestedScroll(nested)
        .navigationBarsPadding(),
    ) {
      // Asa y cabecera: se pueden arrastrar hacia abajo para cerrar.
      Column(
        Modifier
          .fillMaxWidth()
          .pointerInput(Unit) {
            detectVerticalDragGestures(
              onDragEnd = { scope.launch { settle(0f) } },
              onDragCancel = { scope.launch { settle(0f) } },
              onVerticalDrag = { change, dy ->
                if (!closing) {
                  change.consume()
                  drag = max(0f, drag + dy)
                }
              },
            )
          },
      ) {
        Box(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp), contentAlignment = Alignment.Center) {
          Box(Modifier.size(width = 40.dp, height = 4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.3f)))
        }
        Row(
          Modifier.fillMaxWidth().padding(start = 20.dp, end = 14.dp, top = 4.dp, bottom = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(Modifier.weight(1f)) {
            Text(
              title?.toString()?.takeIf { it.isNotBlank() } ?: tr("Siguiente", "Up next"),
              color = Color.White, fontSize = theme.title(20.sp), fontWeight = FontWeight.SemiBold,
              fontFamily = theme.fontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (queue.isNotEmpty()) {
              Text(
                if (queue.size == 1) tr("1 canción", "1 song") else tr("${queue.size} canciones", "${queue.size} songs"),
                color = Muted, fontSize = 13.sp, fontFamily = theme.fontFamily,
              )
            }
          }
          GlassButton(size = 36.dp, onClick = { dismiss() }) { Canvas(Modifier.size(12.dp)) { drawClose(Color.White) } }
        }
      }

      if (queue.isEmpty()) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp), contentAlignment = Alignment.Center) {
          Text(tr("Esta app no comparte su cola.", "This app doesn't share its queue."), color = Muted, fontSize = 15.sp, fontFamily = theme.fontFamily)
        }
      } else {
        LazyColumn(
          state = listState,
          modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
          contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 16.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          items(entries, key = { it.key }, contentType = { it is QueueEntry.Song }) { entry ->
            val lazyIndex = entries.indexOf(entry)
            val appear = rememberQueueAppear(
              order = (lazyIndex - listState.firstVisibleItemIndex).coerceIn(0, 12),
              enabled = theme.animate && SystemClock.uptimeMillis() < staggerUntil,
            )
            val rowModifier = Modifier
              .animateItem()
              .graphicsLayer {
                alpha = appear.value
                translationY = (1f - appear.value) * 24.dp.toPx()
              }
            when (entry) {
              is QueueEntry.Label -> Text(
                entry.text,
                modifier = rowModifier.padding(start = 12.dp, top = 14.dp, bottom = 6.dp),
                color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = theme.fontFamily,
              )
              is QueueEntry.Song -> QueueRow(
                item = entry.item,
                kind = entry.kind,
                shape = rowShape,
                thumbShape = thumbShape,
                modifier = rowModifier,
                onClick = { SkipSignal.next(); controller.transportControls.skipToQueueItem(entry.item.queueId) },
              )
            }
          }
        }
      }
    }
  }
}

private enum class QueueRowKind { PAST, ACTIVE, NEXT }

private sealed interface QueueEntry {
  val key: Any

  data class Label(val text: String, override val key: Any) : QueueEntry

  data class Song(val item: MediaSession.QueueItem, val kind: QueueRowKind, override val key: Any) : QueueEntry
}

private fun buildQueueEntries(queue: List<MediaSession.QueueItem>, activeIndex: Int): List<QueueEntry> = buildList {
  queue.forEachIndexed { i, item ->
    if (activeIndex > 0 && i == 0) add(QueueEntry.Label(tr("Ya escuchadas", "Played"), "label_past"))
    if (activeIndex >= 0 && i == activeIndex) add(QueueEntry.Label(tr("Sonando", "Now playing"), "label_now"))
    if (activeIndex >= 0 && i == activeIndex + 1) add(QueueEntry.Label(tr("A continuación", "Up next"), "label_next"))
    val kind = when {
      activeIndex < 0 -> QueueRowKind.NEXT
      i < activeIndex -> QueueRowKind.PAST
      i == activeIndex -> QueueRowKind.ACTIVE
      else -> QueueRowKind.NEXT
    }
    add(QueueEntry.Song(item, kind, "q_${i}_${item.queueId}"))
  }
}

/** Entrada escalonada (fundido y subida) de una fila al abrir el panel. */
@Composable
private fun rememberQueueAppear(order: Int, enabled: Boolean): Animatable<Float, AnimationVector1D> {
  val theme = LocalPlayerTheme.current
  val appear = remember { Animatable(if (enabled) 0f else 1f) }
  LaunchedEffect(Unit) {
    if (appear.value < 1f) {
      delay(order * theme.ms(40).toLong())
      appear.animateTo(1f, tween(theme.ms(320), easing = FastOutSlowInEasing))
    }
  }
  return appear
}

@Composable
private fun QueueRow(
  item: MediaSession.QueueItem,
  kind: QueueRowKind,
  shape: RoundedCornerShape,
  thumbShape: RoundedCornerShape,
  modifier: Modifier,
  onClick: () -> Unit,
) {
  val theme = LocalPlayerTheme.current
  val active = kind == QueueRowKind.ACTIVE
  val bg by animateColorAsState(
    targetValue = if (active) theme.accent.copy(alpha = 0.16f) else Color.Transparent,
    animationSpec = tween(theme.ms(280)),
    label = "queueRowBg",
  )
  val dim by animateFloatAsState(
    targetValue = if (kind == QueueRowKind.PAST) 0.5f else 1f,
    animationSpec = tween(theme.ms(280)),
    label = "queueRowDim",
  )
  val desc = item.description
  val art = rememberQueueArt(desc.iconBitmap, desc.iconUri)
  val titleText = desc.title?.toString()?.takeIf { it.isNotBlank() } ?: tr("Sin título", "Untitled")
  val subtitleText = desc.subtitle?.toString()?.takeIf { it.isNotBlank() }

  Row(
    modifier
      .fillMaxWidth()
      .clip(shape)
      .background(bg)
      .clickable(onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 8.dp)
      .graphicsLayer { alpha = dim },
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(Modifier.size(48.dp).clip(thumbShape), contentAlignment = Alignment.Center) {
      if (art != null) {
        Image(art, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
      } else {
        Box(Modifier.fillMaxSize().background(theme.accent.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
          Canvas(Modifier.size(22.dp)) { drawQueueNote(theme.accent) }
        }
      }
      if (active) {
        // Velo y ecualizador encima de la carátula de la que suena.
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
        QueueEqualizer(theme.accent, Modifier.size(18.dp))
      }
    }
    Spacer(Modifier.size(12.dp))
    Column(Modifier.weight(1f)) {
      Text(
        titleText,
        color = if (active) lerp(theme.accent, Color.White, 0.3f) else Color.White,
        fontSize = 15.sp,
        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
        fontFamily = theme.fontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis,
      )
      if (subtitleText != null) {
        Text(
          subtitleText, color = Muted, fontSize = 13.sp, fontFamily = theme.fontFamily,
          maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

/** Tres barras que bailan (quietas si las animaciones están apagadas). */
@Composable
private fun QueueEqualizer(color: Color, modifier: Modifier) {
  val t = rememberClock(running = true)
  Canvas(modifier) {
    val bw = size.width / 5f
    for (i in 0..2) {
      val f = if (t == 0f) {
        when (i) { 0 -> 0.55f; 1 -> 0.95f; else -> 0.7f }
      } else {
        0.3f + 0.7f * abs(sin(t * (3.1f + i * 1.3f) + i * 1.7f))
      }
      val h = size.height * f
      drawRoundRect(color, Offset(bw * (i * 2), size.height - h), Size(bw, h), CornerRadius(bw / 2f))
    }
  }
}

/** Icono de la cola: tres líneas y un triángulo de «play» abajo a la derecha. */
private fun DrawScope.drawQueueGlyph(c: Color) {
  val w = size.width
  val h = size.height
  val sw = w * 0.1f
  drawLine(c, Offset(w * 0.06f, h * 0.2f), Offset(w * 0.94f, h * 0.2f), sw, StrokeCap.Round)
  drawLine(c, Offset(w * 0.06f, h * 0.48f), Offset(w * 0.94f, h * 0.48f), sw, StrokeCap.Round)
  drawLine(c, Offset(w * 0.06f, h * 0.76f), Offset(w * 0.48f, h * 0.76f), sw, StrokeCap.Round)
  val tri = Path().apply {
    moveTo(w * 0.62f, h * 0.6f); lineTo(w * 0.98f, h * 0.79f); lineTo(w * 0.62f, h * 0.98f); close()
  }
  drawPath(tri, c)
}

/** Nota musical para las canciones sin carátula. */
private fun DrawScope.drawQueueNote(c: Color) {
  val s = size.width
  val sw = s * 0.1f
  drawCircle(c, radius = s * 0.17f, center = Offset(s * 0.33f, s * 0.76f))
  drawLine(c, Offset(s * 0.48f, s * 0.76f), Offset(s * 0.48f, s * 0.12f), sw, StrokeCap.Round)
  drawLine(c, Offset(s * 0.48f, s * 0.12f), Offset(s * 0.8f, s * 0.26f), sw, StrokeCap.Round)
}
