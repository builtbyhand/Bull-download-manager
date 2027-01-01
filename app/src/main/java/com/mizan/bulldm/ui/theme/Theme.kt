package com.mizan.bulldm.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.mizan.bulldm.core.model.AccentColor
import com.mizan.bulldm.core.model.AnimationMode

@Composable
fun BullTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    accentColor: AccentColor = AccentColor.TERRACOTTA,
    animationMode: AnimationMode = AnimationMode.SYSTEM,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val targetScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> colorSchemeFor(accentColor, darkTheme)
    }

    val systemReduceMotion = rememberReduceMotion()
    val effectiveAnimationMode = resolveAnimationMode(animationMode, systemReduceMotion)
    val reduceMotion = effectiveAnimationMode != AnimationMode.FULL
    val colorScheme = if (reduceMotion) {
        targetScheme
    } else {
        animateColorScheme(targetScheme)
    }

    CompositionLocalProvider(
        LocalReduceMotion provides reduceMotion,
        LocalAnimationMode provides effectiveAnimationMode,
        LocalHapticsEnabled provides hapticsEnabled,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BullTypography,
            shapes = BullShapes,
            content = content,
        )
    }
}

@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    val spec = BullMotion.containerTween<Color>()
    val primary by animateColorAsState(target.primary, spec, label = "c_primary")
    val onPrimary by animateColorAsState(target.onPrimary, spec, label = "c_onPrimary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "c_primaryContainer")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "c_onPrimaryContainer")
    val secondary by animateColorAsState(target.secondary, spec, label = "c_secondary")
    val onSecondary by animateColorAsState(target.onSecondary, spec, label = "c_onSecondary")
    val secondaryContainer by animateColorAsState(target.secondaryContainer, spec, label = "c_secondaryContainer")
    val onSecondaryContainer by animateColorAsState(target.onSecondaryContainer, spec, label = "c_onSecondaryContainer")
    val tertiary by animateColorAsState(target.tertiary, spec, label = "c_tertiary")
    val onTertiary by animateColorAsState(target.onTertiary, spec, label = "c_onTertiary")
    val background by animateColorAsState(target.background, spec, label = "c_background")
    val onBackground by animateColorAsState(target.onBackground, spec, label = "c_onBackground")
    val surface by animateColorAsState(target.surface, spec, label = "c_surface")
    val onSurface by animateColorAsState(target.onSurface, spec, label = "c_onSurface")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, spec, label = "c_surfaceVariant")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, spec, label = "c_onSurfaceVariant")
    val surfaceContainerLowest by animateColorAsState(target.surfaceContainerLowest, spec, label = "c_scLowest")
    val surfaceContainerLow by animateColorAsState(target.surfaceContainerLow, spec, label = "c_scLow")
    val surfaceContainer by animateColorAsState(target.surfaceContainer, spec, label = "c_sc")
    val surfaceContainerHigh by animateColorAsState(target.surfaceContainerHigh, spec, label = "c_scHigh")
    val surfaceContainerHighest by animateColorAsState(target.surfaceContainerHighest, spec, label = "c_scHighest")
    val outline by animateColorAsState(target.outline, spec, label = "c_outline")
    val outlineVariant by animateColorAsState(target.outlineVariant, spec, label = "c_outlineVariant")

    return target.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        outline = outline,
        outlineVariant = outlineVariant,
    )
}
