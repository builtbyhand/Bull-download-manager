package com.mizan.bulldm.ui.theme

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

object BullMotion {
    val EmphasizedEaseOut = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    const val DurationShortMs = 150
    const val DurationPopMs = 160
    const val DurationMediumMs = 300
    const val DurationLongMs = 450
    const val DurationSplashExitMs = 240L
    const val DurationAmbientCycleMs = 6000

    val SharedAxisOffset = 30.dp

    fun <T> defaultSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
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
}

val LocalReduceMotion = staticCompositionLocalOf { false }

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
