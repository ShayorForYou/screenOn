package com.shayor.screenon.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColors = darkColorScheme(
    primary = Teal,
    onPrimary = Ink,
    primaryContainer = InkTint,
    onPrimaryContainer = TealBright,
    tertiary = TealBright,
    background = Ink,
    surface = Ink,
    onBackground = InkText,
    onSurface = InkText,
    onSurfaceVariant = InkMuted,
    surfaceContainer = InkRaised,
    surfaceContainerHigh = InkRaised,
    outline = InkLine,
    outlineVariant = InkLine,
)

private val LightColors = lightColorScheme(
    primary = DeepTeal,
    onPrimary = MistRaised,
    primaryContainer = MistTint,
    onPrimaryContainer = DeepTealDark,
    tertiary = DeepTealSoft,
    background = Mist,
    surface = Mist,
    onBackground = MistText,
    onSurface = MistText,
    onSurfaceVariant = MistMuted,
    surfaceContainer = MistRaised,
    surfaceContainerHigh = MistRaised,
    outline = MistLine,
    outlineVariant = MistLine,
)

/** Fixed ocean-teal palette (no wallpaper colours), light or dark. */
@Composable
fun ScreenonTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content,
    )
}
