package com.ayesha.qr.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Minimal: neutral greys, one blue accent, light or dark with the system. */
private val Light = lightColorScheme(
    primary = Color(0xFF1F5EFF),
    onPrimary = Color.White,
    secondaryContainer = Color(0xFFE6EDFF),
    onSecondaryContainer = Color(0xFF1F5EFF),
    background = Color(0xFFF7F7F8),
    onBackground = Color(0xFF111113),
    surface = Color(0xFFF7F7F8),
    onSurface = Color(0xFF111113),
    onSurfaceVariant = Color(0xFF5F6168),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF0F0F2),
    surfaceContainerHighest = Color(0xFFE9E9EC),
    outline = Color(0xFFC9C9CF),
    outlineVariant = Color(0xFFE4E4E7),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF86A6FF),
    onPrimary = Color(0xFF0B1A3D),
    secondaryContainer = Color(0xFF1D2948),
    onSecondaryContainer = Color(0xFFBFD0FF),
    background = Color(0xFF0E0E10),
    onBackground = Color(0xFFEDEDEF),
    surface = Color(0xFF0E0E10),
    onSurface = Color(0xFFEDEDEF),
    onSurfaceVariant = Color(0xFFA1A1AA),
    surfaceContainerLowest = Color(0xFF131315),
    surfaceContainerLow = Color(0xFF18181B),
    surfaceContainer = Color(0xFF18181B),
    surfaceContainerHigh = Color(0xFF222226),
    surfaceContainerHighest = Color(0xFF2A2A2E),
    outline = Color(0xFF45454B),
    outlineVariant = Color(0xFF2A2A2E),
)

@Composable
fun QrTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
