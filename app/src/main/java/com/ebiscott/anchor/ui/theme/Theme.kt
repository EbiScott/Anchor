package com.ebiscott.anchor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object AnchorColors {
    val Background = Color(0xFFE0E0E0)
    val Surface = Color(0xFFFFFFFF)
    val Ink = Color(0xFF4F4947)
    val Muted = Color(0xFF8A817D)
    val Accent = Color(0xFFF4551A)
    val Night = Color(0xFF1C1B1A)
    val Black = Color(0xFF000000)
}

private val AnchorColorScheme = lightColorScheme(
    primary = AnchorColors.Accent,
    onPrimary = Color.White,
    background = AnchorColors.Background,
    onBackground = AnchorColors.Ink,
    surface = AnchorColors.Surface,
    onSurface = AnchorColors.Ink
)

@Composable
fun AnchorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AnchorColorScheme,
        typography = AnchorTypography,
        content = content
    )
}
