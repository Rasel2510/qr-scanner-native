package com.ayesha.qr.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * One calm family: a soft indigo accent on a faintly lavender ground, white cards for contrast,
 * and muted companions for the QR types (TypeColors) at the same strength, so nothing shouts.
 * Light or dark with the system.
 */
private val Light = lightColorScheme(
    primary = Color(0xFF5B5BD6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7E7FA),
    onPrimaryContainer = Color(0xFF34348F),
    secondaryContainer = Color(0xFFE7E7FA),
    onSecondaryContainer = Color(0xFF3F3FA6),
    tertiary = Color(0xFFD07A93),
    background = Color(0xFFF5F5FA),
    onBackground = Color(0xFF1C1C30),
    surface = Color(0xFFF5F5FA),
    onSurface = Color(0xFF1C1C30),
    onSurfaceVariant = Color(0xFF5F6079),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFEEEEF6),
    surfaceContainerHighest = Color(0xFFE6E6F1),
    outline = Color(0xFFBEBFD3),
    outlineVariant = Color(0xFFE3E3EE),
    error = Color(0xFFC2415D),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFAAABF5),
    onPrimary = Color(0xFF20205E),
    primaryContainer = Color(0xFF2D2E60),
    onPrimaryContainer = Color(0xFFE0E0FC),
    secondaryContainer = Color(0xFF2D2E60),
    onSecondaryContainer = Color(0xFFD4D5FB),
    tertiary = Color(0xFFF0B4C4),
    background = Color(0xFF111120),
    onBackground = Color(0xFFEDEDF7),
    surface = Color(0xFF111120),
    onSurface = Color(0xFFEDEDF7),
    onSurfaceVariant = Color(0xFFA7A8C1),
    surfaceContainerLowest = Color(0xFF151526),
    surfaceContainerLow = Color(0xFF1A1A2C),
    surfaceContainer = Color(0xFF1A1A2C),
    surfaceContainerHigh = Color(0xFF242439),
    surfaceContainerHighest = Color(0xFF2D2D44),
    outline = Color(0xFF4B4C67),
    outlineVariant = Color(0xFF2D2D44),
    error = Color(0xFFF2A0B3),
)

@Composable
fun QrTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
