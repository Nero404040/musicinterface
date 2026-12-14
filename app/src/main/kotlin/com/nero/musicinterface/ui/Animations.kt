package com.nero.musicinterface.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.withFrameNanos
import com.nero.musicinterface.Appearance
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

// ---------- Cambio de canción ----------

/**
 * Cambia el contenido con la transición theme.a.songTransition cuando cambia `key`.
 *
 * `content` recibe la clave que le toca dibujar: pasa en la clave los datos que se ven (texto,
 * carátula) y dibuja con ellos, así la canción que sale sigue enseñando lo suyo.
 */
@Composable
internal fun <T> SongSwitch(key: T, modifier: Modifier = Modifier, swipeable: Boolean = false, content: @Composable (T) -> Unit) {
  val theme = LocalPlayerTheme.current
  val kind = if (theme.animate) theme.a.songTransition else Appearance.SongTransition.NONE
  if (kind == Appearance.SongTransition.NONE) {
    Box(modifier, contentAlignment = Alignment.Center) { content(key) }
    return
  }
  val full = theme.ms(420).coerceAtLeast(1)
  val half = (full / 2).coerceAtLeast(1)
  val exit = (full * 0.6f).toInt().coerceAtLeast(1)

  AnimatedContent(
    targetState = key,
    modifier = modifier,
    transitionSpec = {
      // Si la canción la cambió el dedo deslizando esto mismo, el movimiento ya lo hizo swipeToSkip.
      val k = if (swipeable && SkipSignal.recentSwipe) Appearance.SongTransition.NONE else kind
      // Siguiente: entra por la derecha; anterior: por la izquierda.
      val dir = SkipSignal.direction
      val (enter, out) = when (k) {
        Appearance.SongTransition.CROSSFADE ->
          fadeIn(tween(full, easing = LinearOutSlowInEasing)) to
            fadeOut(tween(full, easing = FastOutLinearInEasing))
        Appearance.SongTransition.SLIDE ->
          (slideInHorizontally(tween(full, easing = FastOutSlowInEasing)) { it * dir } +
            fadeIn(tween(full, easing = LinearOutSlowInEasing))) to
            (slideOutHorizontally(tween(full, easing = FastOutSlowInEasing)) { -it * dir } +
              fadeOut(tween(exit, easing = FastOutLinearInEasing)))
        Appearance.SongTransition.SCALE ->
          (scaleIn(tween(full, easing = FastOutSlowInEasing), initialScale = 0.82f) +
            fadeIn(tween(full, easing = LinearOutSlowInEasing))) to
            (scaleOut(tween(full, easing = FastOutSlowInEasing), targetScale = 1.15f) +
              fadeOut(tween(exit, easing = FastOutLinearInEasing)))
        // El giro y el desenfoque se dibujan en songLayer; aquí solo se decide cuándo se ve cada cara.
        Appearance.SongTransition.FLIP ->
          fadeIn(tween(1, delayMillis = half)) to
            fadeOut(tween(1, delayMillis = (half - 1).coerceAtLeast(0)))
        Appearance.SongTransition.BLUR ->
          fadeIn(tween(full, easing = LinearOutSlowInEasing)) to
            fadeOut(tween(exit, easing = FastOutLinearInEasing))
        Appearance.SongTransition.NONE -> EnterTransition.None to ExitTransition.None
      }
      ContentTransform(enter, out, targetContentZIndex = 0f, sizeTransform = SizeTransform(clip = false))
    },
    contentAlignment = Alignment.Center,
    label = "songSwitch",
  ) { shown ->
    val layerKind = if (swipeable && SkipSignal.recentSwipe) Appearance.SongTransition.NONE else kind
    Box(songLayer(layerKind, full, half), contentAlignment = Alignment.Center, propagateMinConstraints = true) { content(shown) }
  }
}

/** Capa extra para las transiciones que no trae AnimatedContent (giro 3D y desenfoque). */
@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun AnimatedContentScope.songLayer(kind: Appearance.SongTransition, full: Int, half: Int): Modifier =
  when (kind) {
    Appearance.SongTransition.FLIP -> {
      // La cara vieja gira de 0 a -90° en la primera mitad; la nueva, de 90 a 0° en la segunda.
      val rotation = transition.animateFloat(
        transitionSpec = {
          if (EnterExitState.PreEnter isTransitioningTo EnterExitState.Visible) {
            tween(half, delayMillis = half, easing = LinearOutSlowInEasing)
          } else {
            tween(half, easing = FastOutLinearInEasing)
          }
        },
        label = "flip",
      ) { state ->
        when (state) {
          EnterExitState.PreEnter -> 90f
          EnterExitState.Visible -> 0f
          EnterExitState.PostExit -> -90f
        }
      }
      Modifier.graphicsLayer {
        rotationY = rotation.value
        cameraDistance = 12f * density
      }
    }
    Appearance.SongTransition.BLUR -> {
      val radius = transition.animateFloat(
        transitionSpec = { tween(full, easing = FastOutSlowInEasing) },
        label = "blur",
      ) { state -> if (state == EnterExitState.Visible) 0f else 18f }
      Modifier.blur(radius.value.dp, BlurredEdgeTreatment.Unbounded)
    }
    else -> Modifier
  }

// ---------- Movimiento de la portada ----------

/** Movimiento continuo de la portada mientras suena (theme.a.coverMotion). */
@Composable
internal fun Modifier.coverMotion(playing: Boolean): Modifier {
  val theme = LocalPlayerTheme.current
  val kind = theme.a.coverMotion
  if (!theme.animate || kind == Appearance.CoverMotion.NONE) return this

  // Reloj propio que devuelve State: se lee dentro de graphicsLayer y así solo se redibuja la
  // capa, sin recomponer todo el diseño en cada fotograma.
  val time = rememberMotionTime(playing, theme.speed)
  // Al pausar, el movimiento se apaga suavemente hasta quedar en reposo.
  val amount = animateFloatAsState(
    targetValue = if (playing) 1f else 0f,
    animationSpec = tween(theme.ms(700).coerceAtLeast(1), easing = FastOutSlowInEasing),
    label = "coverMotion",
  )

  return this.graphicsLayer {
    val t = time.value
    val a = amount.value
    when (kind) {
      Appearance.CoverMotion.BREATHE -> {
        // Ciclo de 4 s: 1 → 1,04 → 1.
        val s = 1f + 0.04f * a * (0.5f - 0.5f * cos(2f * PI.toFloat() * t / 4f))
        scaleX = s
        scaleY = s
      }
      Appearance.CoverMotion.FLOAT -> {
        // Sube y baja unos dp; al subir crece un pelo, como si se acercara.
        val w = sin(2f * PI.toFloat() * t / 3.2f)
        translationY = -7.dp.toPx() * a * w
        val s = 1f + 0.012f * a * w
        scaleX = s
        scaleY = s
      }
      Appearance.CoverMotion.TILT -> {
        val ph = 2f * PI.toFloat() * t / 5f
        rotationZ = 2.5f * a * sin(ph)
        rotationY = 7f * a * sin(ph + PI.toFloat() / 2f)
        cameraDistance = 12f * density
      }
      Appearance.CoverMotion.BEAT -> {
        // Latido «pum-pum» una vez por segundo: dos golpes seguidos (unos 2 por segundo).
        val p = t - kotlin.math.floor(t)
        val s = 1f + a * (0.045f * pulse(p, 0.08f) + 0.028f * pulse(p, 0.30f))
        scaleX = s
        scaleY = s
      }
      Appearance.CoverMotion.NONE -> Unit
    }
  }
}

/** Campana estrecha centrada en `center` (golpe del latido). */
private fun pulse(x: Float, center: Float): Float {
  val d = (x - center) / 0.055f
  return exp(-d * d)
}

/** Segundos que lleva sonando (ya multiplicados por la velocidad), como State para leerlo en capas. */
@Composable
private fun rememberMotionTime(running: Boolean, speed: Float): State<Float> {
  val time = remember { mutableFloatStateOf(0f) }
  LaunchedEffect(running, speed) {
    var last = 0L
    while (running && speed > 0f) {
      withFrameNanos { now ->
        if (last != 0L) time.floatValue += (now - last) / 1_000_000_000f * speed
        last = now
      }
    }
  }
  return time
}

// ---------- Entrada del reproductor ----------

/** Animación de entrada del reproductor (theme.a.entrance), una vez al aparecer. */
@Composable
internal fun EntranceAnimation(content: @Composable () -> Unit) {
  val theme = LocalPlayerTheme.current
  // Se decide al aparecer: cambiar el ajuste después no la repite.
  val kind = remember { if (theme.animate) theme.a.entrance else Appearance.Entrance.NONE }
  val progress = remember { Animatable(if (kind == Appearance.Entrance.NONE) 1f else 0f) }

  LaunchedEffect(Unit) {
    when (kind) {
      Appearance.Entrance.NONE -> Unit
      Appearance.Entrance.BOUNCE -> {
        // Rigidez escalada con la velocidad al cuadrado (la duración va con 1/√rigidez).
        val sp = theme.speed.coerceAtLeast(0.1f)
        progress.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow * 1.6f * sp * sp))
      }
      Appearance.Entrance.FADE -> progress.animateTo(1f, tween(theme.ms(380).coerceAtLeast(1), easing = LinearOutSlowInEasing))
      Appearance.Entrance.RISE -> progress.animateTo(1f, tween(theme.ms(480).coerceAtLeast(1), easing = FastOutSlowInEasing))
      Appearance.Entrance.ZOOM -> progress.animateTo(1f, tween(theme.ms(420).coerceAtLeast(1), easing = FastOutSlowInEasing))
    }
  }

  Box(
    Modifier.graphicsLayer {
      val p = progress.value
      when (kind) {
        Appearance.Entrance.NONE -> Unit
        Appearance.Entrance.FADE -> alpha = p
        Appearance.Entrance.RISE -> {
          alpha = p.coerceIn(0f, 1f)
          translationY = (1f - p) * 60.dp.toPx()
        }
        Appearance.Entrance.ZOOM -> {
          alpha = p.coerceIn(0f, 1f)
          val s = 0.85f + 0.15f * p
          scaleX = s
          scaleY = s
        }
        Appearance.Entrance.BOUNCE -> {
          // El muelle se pasa de 1 y vuelve: crece de más y se asienta.
          alpha = (p / 0.35f).coerceIn(0f, 1f)
          val s = 0.8f + 0.2f * p
          scaleX = s
          scaleY = s
          translationY = (1f - p) * 80.dp.toPx()
        }
      }
    },
    contentAlignment = Alignment.Center,
    propagateMinConstraints = true,
  ) { content() }
}
