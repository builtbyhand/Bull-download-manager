package com.mizan.bulldm.ui.theme

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.mizan.bulldm.core.model.AnimationMode

object BullMotion {
    val EmphasizedEaseOut = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    const val DurationReducedMs = 100
    const val DurationShortMs = 150
    const val DurationPopMs = 160
    const val DurationMediumMs = 300
    const val DurationLongMs = 450
    const val DurationShakeStepMs = 45
    const val DurationShimmerMs = 1200
    const val DurationSplashExitMs = 240L
    const val DurationAmbientCycleMs = 6000
    const val StaggerDelayMs = 25
    const val MaxStaggerItems = 8
    const val PressScaleDown = 0.96f

    val SharedAxisOffset = 30.dp

    fun <T> defaultSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    fun <T> gentleSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow,
    )

    fun <T> bouncySpring() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> containerTween(durationMs: Int = DurationMediumMs) = tween<T>(
        durationMillis = durationMs,
        easing = EmphasizedEaseOut,
    )

    fun <T> feedbackTween(durationMs: Int = DurationShortMs) = tween<T>(
        durationMillis = durationMs,
        easing = EmphasizedEaseOut,
    )

    fun <T> reducedFadeTween(animationMode: AnimationMode) = tween<T>(
        durationMillis = if (animationMode == AnimationMode.OFF) 0 else DurationReducedMs,
        easing = EmphasizedEaseOut,
    )

    fun slideTween() = tween<IntOffset>(
        durationMillis = DurationMediumMs,
        easing = EmphasizedEaseOut,
    )

    fun <T> popContainerTween() = tween<T>(
        durationMillis = DurationPopMs,
        easing = EmphasizedEaseOut,
    )

    fun popSlideTween() = tween<IntOffset>(
        durationMillis = DurationPopMs,
        easing = EmphasizedEaseOut,
    )

    fun sharedEnterTransition(
        reduceMotion: Boolean,
        animationMode: AnimationMode = AnimationMode.FULL,
    ): EnterTransition {
        if (reduceMotion) {
            return fadeIn(reducedFadeTween(animationMode))
        }
        return fadeIn(containerTween(240)) +
            slideInVertically(containerTween(240)) { it / 12 }
    }

    fun sharedExitTransition(
        reduceMotion: Boolean,
        animationMode: AnimationMode = AnimationMode.FULL,
    ): ExitTransition {
        if (reduceMotion) {
            return fadeOut(reducedFadeTween(animationMode))
        }
        return fadeOut(feedbackTween(DurationShortMs)) +
            slideOutVertically(feedbackTween(DurationShortMs)) { it / 12 }
    }

    fun sharedScrimEnterTransition(
        reduceMotion: Boolean,
        animationMode: AnimationMode = AnimationMode.FULL,
    ): EnterTransition = fadeIn(
        if (reduceMotion) reducedFadeTween(animationMode) else containerTween(220),
    )

    fun sharedScrimExitTransition(
        reduceMotion: Boolean,
        animationMode: AnimationMode = AnimationMode.FULL,
    ): ExitTransition = fadeOut(
        if (reduceMotion) reducedFadeTween(animationMode) else feedbackTween(DurationShortMs),
    )
}

val LocalReduceMotion = staticCompositionLocalOf { false }
val LocalAnimationMode = staticCompositionLocalOf { AnimationMode.FULL }

fun resolveAnimationMode(
    configuredMode: AnimationMode,
    systemReduceMotion: Boolean,
): AnimationMode = when (configuredMode) {
    AnimationMode.SYSTEM -> if (systemReduceMotion) AnimationMode.OFF else AnimationMode.FULL
    else -> configuredMode
}

@Composable
fun Modifier.pressScale(
    enabled: Boolean = true,
    interactionSource: InteractionSource? = null,
): Modifier {
    val reduceMotion = LocalReduceMotion.current
    if (reduceMotion || !enabled) return this

    val isPressed = if (interactionSource != null) {
        val collected by interactionSource.collectIsPressedAsState()
        collected
    } else {
        var pressed by remember { mutableStateOf(false) }
        val pointerModifier = this.pointerInput(enabled) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val anyPressed = event.changes.any { it.pressed }
                    if (anyPressed != pressed) {
                        pressed = anyPressed
                    }
                }
            }
        }
        val scale by animateFloatAsState(
            targetValue = if (pressed) BullMotion.PressScaleDown else 1f,
            animationSpec = BullMotion.snappySpring(),
            label = "press_scale",
        )
        return pointerModifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) BullMotion.PressScaleDown else 1f,
        animationSpec = BullMotion.snappySpring(),
        label = "press_scale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun rememberShimmerBrush(
    baseColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    highlightColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
): Brush {
    val reduceMotion = LocalReduceMotion.current
    if (reduceMotion) {
        return remember(baseColor) { SolidColor(baseColor) }
    }

    val transition = rememberInfiniteTransition(label = "shimmer")
    val offset by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = BullMotion.DurationShimmerMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_offset",
    )
    return Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset(offset - 300f, 0f),
        end = Offset(offset, 0f),
    )
}

@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    var reduceMotion by remember(context) {
        mutableStateOf(readReduceMotion(context.contentResolver))
    }

    DisposableEffect(context) {
        val resolver = context.contentResolver
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduceMotion = readReduceMotion(resolver)
            }
        }
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        resolver.registerContentObserver(uri, false, observer)
        onDispose {
            resolver.unregisterContentObserver(observer)
        }
    }

    return reduceMotion
}

private fun readReduceMotion(resolver: android.content.ContentResolver): Boolean {
    return Settings.Global.getFloat(
        resolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ) == 0f
}
