package com.alhenfall.app.core

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

private val colors = darkColorScheme(
    primary = Color(0xFF4DF0FF),
    secondary = Color(0xFFA259FF),
    background = Color(0xFF07062A),
    surface = Color(0xFF1B1A55),
    surfaceContainer = Color(0xFF15144A),
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFA9A6D6),
)
val CosmicBackground = Brush.verticalGradient(listOf(Color(0xFF07062A), Color(0xFF1A0A5C)))

@Composable
fun AppTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = colors, content = content)
