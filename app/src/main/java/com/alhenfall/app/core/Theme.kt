package com.alhenfall.app.core

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

private val colors = darkColorScheme(
    primary = Color(0xFF8B5CF6),
    secondary = Color(0xFF8B5CF6),
    background = Color(0xFF04050B),
    surface = Color(0xFF10122A),
    surfaceContainer = Color(0xFF04050B),
    onBackground = Color(0xFFEEF0FF),
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFF7980A8),
)
val CosmicBackground = Brush.verticalGradient(listOf(Color(0xFF0D0F24), Color(0xFF070814), Color(0xFF04050B)))

@Composable
fun AppTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = colors, content = content)
