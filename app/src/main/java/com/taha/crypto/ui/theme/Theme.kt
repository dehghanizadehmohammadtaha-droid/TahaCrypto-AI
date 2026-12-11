
package com.taha.crypto.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Background = Color(0xFF070A12)
val SurfaceDark = Color(0xFF111827)
val NeonBlue = Color(0xFF28C5FF)
val NeonPurple = Color(0xFF9565FF)
val TextWhite = Color(0xFFF4F7FF)
val TextMuted = Color(0xFF8994A8)

private val DarkColors = darkColorScheme(
    primary = NeonBlue,
    secondary = NeonPurple,
    background = Background,
    surface = SurfaceDark,
    onPrimary = Background,
    onBackground = TextWhite,
    onSurface = TextWhite
)

@Composable
fun TahaCryptoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
