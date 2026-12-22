package com.ayesha.qr.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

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
    // Neutral like YouTube's dark mode: near-black and greys with no tint; the accent stays for actions.
    primary = Color(0xFFAAABF5),
    onPrimary = Color(0xFF20205E),
    primaryContainer = Color(0xFFF1F1F1),
    onPrimaryContainer = Color(0xFF0F0F0F),
    secondaryContainer = Color(0xFF272727),
    onSecondaryContainer = Color(0xFFF1F1F1),
    tertiary = Color(0xFFF0B4C4),
    background = Color(0xFF0F0F0F),
    onBackground = Color(0xFFF1F1F1),
    surface = Color(0xFF0F0F0F),
    onSurface = Color(0xFFF1F1F1),
    onSurfaceVariant = Color(0xFFAAAAAA),
    surfaceContainerLowest = Color(0xFF0F0F0F),
    surfaceContainerLow = Color(0xFF1A1A1A),
    surfaceContainer = Color(0xFF1F1F1F),
    surfaceContainerHigh = Color(0xFF272727),
    surfaceContainerHighest = Color(0xFF303030),
    outline = Color(0xFF4A4A4A),
    outlineVariant = Color(0xFF2A2A2A),
    error = Color(0xFFF2A0B3),
)

/** Bold, tightly set headings and firm labels give the plain screens a voice of their own. */
private val Type = Typography().run {
    copy(
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = (-0.6).sp),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
        bodyLarge = bodyLarge.copy(letterSpacing = 0.sp),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

@Composable
fun QrTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, typography = Type, content = content)
}
