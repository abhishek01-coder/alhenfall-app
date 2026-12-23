package com.alhenfall.app.features.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alhenfall.app.core.NeonBorder

@Composable
fun HomeScreen(vm: FeedViewModel = viewModel()) {
    LaunchedEffect(Unit) { vm.load() }
    val cyan = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Latest", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Box(Modifier.size(56.dp, 3.dp).background(cyan, CircleShape))
                }
                OutlinedButton(onClick = { vm.load() }, enabled = !vm.busy) { Text("Refresh") }
            }
        }
        vm.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
        if (vm.posts.isEmpty()) item {
            Text(if (vm.busy) "Loading…" else "No posts yet. Tap + to write the first one.", color = muted)
        }
        items(vm.posts, key = { it.id }) { post ->
            val shape = RoundedCornerShape(20.dp)
            Column(
                Modifier.fillMaxWidth().clip(shape).background(Color(0xCC1B1A55)).border(1.dp, NeonBorder, shape).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(48.dp).border(2.dp, cyan, CircleShape), contentAlignment = Alignment.Center) {
                        Text(post.author.username.take(1).uppercase(), fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text(post.author.username, fontWeight = FontWeight.SemiBold)
                        Text(post.publishedAt.take(10), color = muted, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Text(post.body)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    TextButton(onClick = { vm.toggleLike(post.id) }, enabled = !vm.busy) {
                        Text("${if (post.id in vm.liked) "♥" else "♡"} ${post.likes}")
                    }
                    Text("${post.comments} comments", color = muted)
                }
            }
        }
    }
}

@Composable
fun CreateScreen(vm: FeedViewModel = viewModel(), done: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("New post", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(text, { text = it.take(5000) }, Modifier.fillMaxWidth().height(200.dp), label = { Text("What’s on your mind?") })
        Button(onClick = { vm.publish(text) { text = ""; done() } }, enabled = !vm.busy && text.isNotBlank()) { Text("Publish") }
        vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}
