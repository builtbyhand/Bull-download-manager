package com.mizan.bulldm.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Brand seed palette from spec 4.7
val LightPrimary = Color(0xFF9C4A1A)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFFFDBCB)
val LightOnPrimaryContainer = Color(0xFF341000)

val LightSecondary = Color(0xFF77574A)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFFFDBCF)
val LightOnSecondaryContainer = Color(0xFF2C160C)

val LightTertiary = Color(0xFF655F31)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFECE4AA)
val LightOnTertiaryContainer = Color(0xFF201C00)

val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF410002)

val LightBackground = Color(0xFFFFF8F5)
val LightOnBackground = Color(0xFF221A16)
val LightSurface = Color(0xFFFFF8F5)
val LightOnSurface = Color(0xFF221A16)
val LightSurfaceVariant = Color(0xFFF4DED5)
val LightOnSurfaceVariant = Color(0xFF52443D)
val LightOutline = Color(0xFF85736C)
val LightOutlineVariant = Color(0xFFD7C2B9)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFFFF1EB)
val LightSurfaceContainer = Color(0xFFFCEBE4)
val LightSurfaceContainerHigh = Color(0xFFF6E5DE)
val LightSurfaceContainerHighest = Color(0xFFF0DFD8)

val DarkPrimary = Color(0xFFFFB692)
val DarkOnPrimary = Color(0xFF552000)
val DarkPrimaryContainer = Color(0xFF7B3405)
val DarkOnPrimaryContainer = Color(0xFFFFDBCB)

val DarkSecondary = Color(0xFFE7BDAE)
val DarkOnSecondary = Color(0xFF442A1F)
val DarkSecondaryContainer = Color(0xFF5D4034)
val DarkOnSecondaryContainer = Color(0xFFFFDBCF)

val DarkTertiary = Color(0xFFD0C88F)
val DarkOnTertiary = Color(0xFF353107)
val DarkTertiaryContainer = Color(0xFF4C471C)
val DarkOnTertiaryContainer = Color(0xFFECE4AA)

val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)

val DarkBackground = Color(0xFF1A120E)
val DarkOnBackground = Color(0xFFF0DFD8)
val DarkSurface = Color(0xFF1A120E)
val DarkOnSurface = Color(0xFFF0DFD8)
val DarkSurfaceVariant = Color(0xFF52443D)
val DarkOnSurfaceVariant = Color(0xFFD7C2B9)
val DarkOutline = Color(0xFFA08D85)
val DarkOutlineVariant = Color(0xFF52443D)
val DarkSurfaceContainerLowest = Color(0xFF140D0A)
val DarkSurfaceContainerLow = Color(0xFF221A16)
val DarkSurfaceContainer = Color(0xFF271E1A)
val DarkSurfaceContainerHigh = Color(0xFF322824)
val DarkSurfaceContainerHighest = Color(0xFF3D332E)

val BullLightColorScheme: ColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
)

val BullDarkColorScheme: ColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
)
