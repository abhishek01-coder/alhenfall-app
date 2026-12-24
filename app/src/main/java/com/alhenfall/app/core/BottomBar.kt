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


@Composable
fun BottomBar(current: String?, onSelect: (String) -> Unit) {
    Row(
        Modifier.background(Color(0xF20A0B18)).navigationBarsPadding().fillMaxWidth().height(68.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tab.entries.forEach { tab ->
            Box(Modifier.weight(1f).fillMaxHeight().clickable { onSelect(tab.name) }, contentAlignment = Alignment.Center) {
                val color = if (current == tab.name) Color(0xFFB57BFF) else Muted
                if (tab == Tab.Create) {
                    Box(Modifier.size(52.dp).background(Accent, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(painterResource(tab.icon), "Create", Modifier.size(28.dp), tint = Color.White)
                    }
                } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(painterResource(tab.icon), null, Modifier.size(24.dp), tint = color)
                    Text(if (tab == Tab.Notifications) "Messages" else tab.label, color = color, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
