package com.alhenfall.app.core

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

private val colors = darkColorScheme(
    primary = Color(0xFF5865E0),
    secondary = Color(0xFF5865E0),
    background = Color(0xFF000000),
    surface = Color(0xFF17191F),
    surfaceContainer = Color(0xFF000000),
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFF808088),
)
val CosmicBackground = Brush.verticalGradient(listOf(Color.Black, Color.Black))

@Composable
fun AppTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = colors, content = content)
