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
import androidx.compose.ui.unit.dp
import com.alhenfall.app.Tab

val NeonBorder = Brush.linearGradient(listOf(Color(0x993D7BFF), Color(0x999B4DFF)))

@Composable
fun BottomBar(current: String?, onSelect: (String) -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier.navigationBarsPadding().padding(12.dp).fillMaxWidth()
            .clip(shape).background(Color(0xE61B1A55)).border(1.dp, NeonBorder, shape).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tab.entries.forEach { tab ->
            val tint = if (current == tab.name) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            Column(Modifier.weight(1f).clickable { onSelect(tab.name) }, horizontalAlignment = Alignment.CenterHorizontally) {
                if (tab == Tab.Create) {
                    Box(Modifier.size(52.dp).border(3.dp, Color(0xFFA259FF), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(painterResource(tab.icon), "Create", tint = Color.White)
                    }
                } else {
                    Icon(painterResource(tab.icon), null, tint = tint)
                    Text(tab.label, color = tint, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
