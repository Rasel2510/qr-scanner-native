package com.ayesha.qr.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.ayesha.qr.data.QrType

/** Muted, matching tones per QR type: slate blue, lavender, dusty rose, sage and sand. */
@Immutable
data class TypeColor(val container: Color, val content: Color)

@Composable
fun QrType.colors(): TypeColor {
    val dark = isSystemInDarkTheme()
    val (hue, lightInk, darkInk) = when (this) {
        QrType.Url -> Triple(Color(0xFF5B7FD6), Color(0xFF3F5FAF), Color(0xFFA9BEF2))
        QrType.Text -> Triple(Color(0xFF8A72D1), Color(0xFF6550AE), Color(0xFFC7B9F2))
        QrType.Email -> Triple(Color(0xFFD07A93), Color(0xFFA8566F), Color(0xFFF0B4C4))
        QrType.Phone -> Triple(Color(0xFF5FA48E), Color(0xFF3F7E6A), Color(0xFFA6D9C8))
        QrType.Wifi -> Triple(Color(0xFFD19A5B), Color(0xFF9A6A2E), Color(0xFFEECB9C))
    }
    return if (dark) TypeColor(hue.copy(alpha = 0.22f), darkInk) else TypeColor(hue.copy(alpha = 0.16f), lightInk)
}
