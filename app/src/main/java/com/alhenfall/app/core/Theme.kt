package com.alhenfall.app.core

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

private val colors = darkColorScheme(
    primary = Color(0xFF7649E0),
    secondary = Color(0xFF7649E0),
    background = Color(0xFF06070F),
    surface = Color(0xFF0E1020),
    surfaceContainer = Color(0xFF06070F),
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFF808088),
)
val CosmicBackground = Brush.verticalGradient(listOf(Color(0xFF06070F), Color(0xFF0C1433)))

@Composable
fun AppTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = colors, content = content)
