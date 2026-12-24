package com.alhenfall.app.core

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

val Accent = Brush.linearGradient(listOf(Color(0xFF3B5BDB), Color(0xFF8B3DF0)))
val Muted = Color(0xFF7980A8)
private val CardShape = RoundedCornerShape(20.dp)

fun Modifier.card() = clip(CardShape)
    .background(Brush.verticalGradient(listOf(Color(0xFF12142A), Color(0xFF0C0E1E))))
    .border(1.dp, Color(0xFF23274A), CardShape)

@Composable
fun GradientButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier.height(48.dp).clip(CircleShape).background(Accent, alpha = if (enabled) 1f else 0.4f)
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = Color.White, fontWeight = FontWeight.Bold) }
}

@Composable
fun IconStat(icon: Int, label: String, description: String, active: Boolean = false, onClick: () -> Unit) {
    val tint = if (active) Color(0xFFB57BFF) else Muted
    Row(
        Modifier.clip(CircleShape).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(painterResource(icon), description, Modifier.size(20.dp), tint = tint)
        if (label.isNotEmpty()) Text(label, color = tint, style = MaterialTheme.typography.labelLarge)
    }
}
