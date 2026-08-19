package com.iankaranja.loop.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    background = CreamBackground,
    surface = CreamBackground,
    primary = DeepTeal,
    secondary = Terracotta
)

private val DarkColors = darkColorScheme(
    background = NearBlackBackground,
    surface = NearBlackBackground,
    primary = TerracottaBright,
    secondary = MintTeal
)

@Composable
fun LoopTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colors,
        typography = LoopTypography,
        content = content
    )
}
