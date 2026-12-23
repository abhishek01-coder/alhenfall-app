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
        Modifier.background(Color.Black).navigationBarsPadding().fillMaxWidth().height(64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tab.entries.forEach { tab ->
            Box(Modifier.weight(1f).fillMaxHeight().clickable { onSelect(tab.name) }, contentAlignment = Alignment.Center) {
                val create = tab == Tab.Create
                Box(
                    if (create) Modifier.size(56.dp, 40.dp).background(MaterialTheme.colorScheme.primary, CircleShape) else Modifier,
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(tab.icon), tab.label, Modifier.size(28.dp), tint = when {
                        create -> Color.White
                        current == tab.name -> MaterialTheme.colorScheme.primary
                        else -> Color(0xFF45474F)
                    })
                }
            }
        }
    }
}
