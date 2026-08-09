package com.ankatuber.ankamacropad

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AnkaBlack = Color(0xFF050505)
val AnkaSurface = Color(0xFF11100D)
val AnkaGold = Color(0xFFFFC107)
val AnkaOrange = Color(0xFFFF8A00)
val AnkaRed = Color(0xFFFF3B22)
val AnkaText = Color(0xFFFFE8A3)

private val AnkaScheme = darkColorScheme(
    primary = AnkaOrange,
    secondary = AnkaGold,
    tertiary = AnkaRed,
    background = AnkaBlack,
    surface = AnkaSurface,
    onPrimary = Color.Black,
    onSecondary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White
)

@Composable
fun AnkaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AnkaScheme, content = content)
}
