package com.moneytree.game.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val scheme = lightColorScheme(
    primary = Color(0xFF4C9A5B),
    onPrimary = Color.White,
    secondary = Color(0xFFF5C542),
    background = Color(0xFFFFF9EE),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEAF5E4),
)

@Composable
fun MoneyTreeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}
