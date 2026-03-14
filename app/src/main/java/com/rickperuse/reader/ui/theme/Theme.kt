package com.rickperuse.reader.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryLight,
    onPrimary = Gray950,
    surface = Gray800,
    onSurface = Color(0xFFE8E8ED),
    surfaceVariant = Gray700,
    onSurfaceVariant = Color(0xFFB0B0BA),
    background = Gray900,
    onBackground = Color(0xFFF0F0F5)
)

private val LightColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = Color.White,
    surface = White,
    onSurface = Color(0xFF1A1A1E),
    surfaceVariant = Gray100,
    onSurfaceVariant = Color(0xFF5A5A65),
    background = Gray100,
    onBackground = Color(0xFF1A1A1E)
)

@Composable
fun RickPeruseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
