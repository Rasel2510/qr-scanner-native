package com.ayesha.qr.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.ayesha.qr.data.ThemeMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * One calm family: a soft indigo accent on a faintly lavender ground, white cards for contrast,
 * and muted companions for the QR types (TypeColors) at the same strength, so nothing shouts.
 * Light or dark with the system.
 */
private val Light = lightColorScheme(
    // Warm off-white and charcoal, no blue: the mirror of dark mode's near-black and white. The
    // QR type colours are the only colour.
    primary = Color(0xFF26231F),
    onPrimary = Color(0xFFFBF8F3),
    primaryContainer = Color(0xFF26231F),
    onPrimaryContainer = Color(0xFFFBF8F3),
    secondaryContainer = Color(0xFFF2ECDF),
    onSecondaryContainer = Color(0xFF26231F),
    tertiary = Color(0xFFA8566F),
    background = Color(0xFFFAF6EC),
    onBackground = Color(0xFF221F1B),
    surface = Color(0xFFFAF6EC),
    onSurface = Color(0xFF221F1B),
    onSurfaceVariant = Color(0xFF6E6860),
    surfaceContainerLowest = Color(0xFFFFFDF7),
    surfaceContainerLow = Color(0xFFFFFCF4),
    surfaceContainer = Color(0xFFFFFCF4),
    surfaceContainerHigh = Color(0xFFF2ECDF),
    surfaceContainerHighest = Color(0xFFEAE3D4),
    outline = Color(0xFFC8C1B6),
    outlineVariant = Color(0xFFE8E0D0),
    error = Color(0xFFC2415D),
)

private val Dark = darkColorScheme(
    // Neutral like YouTube's dark mode: near-black and greys with no tint; the accent stays for actions.
    // The accent too: white, like YouTube's own controls. No blue anywhere in dark mode.
    primary = Color(0xFFF1F1F1),
    onPrimary = Color(0xFF0F0F0F),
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
fun QrTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDark provides dark) {
        MaterialTheme(colorScheme = if (dark) Dark else Light, typography = Type, content = content)
    }
}

/** Whether the app is drawn dark: the chosen mode, not only the phone's. */
val LocalDark = staticCompositionLocalOf { false }

/** The current theme mode and how to move to the next one, for the switch in the headers. */
class ThemeControl(val mode: ThemeMode, val cycle: () -> Unit)

val LocalThemeControl = staticCompositionLocalOf<ThemeControl?> { null }

/** Sun, moon or auto: cycles System, Light and Dark. */
@Composable
fun ThemeButton() {
    val control = LocalThemeControl.current ?: return
    val (icon, label) = when (control.mode) {
        ThemeMode.System -> Icons.Rounded.BrightnessAuto to "Theme: follows the phone. Switch to light"
        ThemeMode.Light -> Icons.Rounded.LightMode to "Theme: light. Switch to dark"
        ThemeMode.Dark -> Icons.Rounded.DarkMode to "Theme: dark. Follow the phone"
    }
    IconButton(onClick = control.cycle) { Icon(icon, label, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
}
