package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = LuxuryGold,
    secondary = TextLight,
    background = DarkBg,
    surface = CardBg,
    onPrimary = DarkBg,
    onBackground = CreamWhite,
    onSurface = CreamWhite
)

@Composable
fun MeshTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
