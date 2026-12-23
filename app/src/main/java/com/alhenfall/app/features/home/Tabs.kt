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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign

@Composable
private fun TopTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        labels.forEachIndexed { i, label ->
            Column(Modifier.clickable { onSelect(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, style = MaterialTheme.typography.titleLarge,
                    color = if (i == selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                Box(Modifier.size(24.dp, 4.dp).background(if (i == selected) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape))
            }
        }
    }
}

@Composable
private fun Avatar(name: String, size: Int) =
    Box(Modifier.size(size.dp).background(MaterialTheme.colorScheme.surface, CircleShape)
        .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape), contentAlignment = Alignment.Center) {
        Text(name.take(1).uppercase(), fontWeight = FontWeight.Bold)
    }

@Composable
private fun PostRow(post: Post, vm: FeedViewModel) {
    var menu by remember { mutableStateOf(false) }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(post.author.username, 44)
            Column(Modifier.weight(1f)) {
                Text(post.author.username, fontWeight = FontWeight.SemiBold)
                Text(post.publishedAt.take(10), color = muted, style = MaterialTheme.typography.labelSmall)
            }
            if (post.authorId != vm.me) Box {
                TextButton(onClick = { menu = true }) { Text("⋮", color = muted) }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(
                        text = { Text(if (post.authorId in vm.followed) "Unfollow" else "Follow") },
                        onClick = { menu = false; vm.toggleFollow(post.authorId) },
                    )
                }
            }
        }
        Text(post.body, style = MaterialTheme.typography.bodyLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Text("💬 ${post.comments}", color = muted)
            TextButton(onClick = { vm.toggleLike(post.id) }) {
                Text("👍 ${post.likes}", color = if (post.id in vm.liked) MaterialTheme.colorScheme.primary else muted)
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.surface)
}

@Composable
private fun Feed(vm: FeedViewModel, posts: List<Post>, empty: String, header: @Composable () -> Unit) {
    LaunchedEffect(Unit) { vm.load() }
    LazyColumn(Modifier.fillMaxSize()) {
        item { header() }
        vm.error?.let { item { Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) } }
        if (posts.isEmpty()) item {
            Text(if (vm.busy) "Loading…" else empty, Modifier.padding(32.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(posts, key = { it.id }) { PostRow(it, vm) }
    }
}

@Composable
fun HomeScreen(vm: FeedViewModel = viewModel()) {
    var tab by rememberSaveable { mutableStateOf(1) }
    var query by rememberSaveable { mutableStateOf("") }
    val base = when (tab) { 0 -> vm.posts.filter { it.authorId in vm.followed }; 1 -> vm.posts; else -> emptyList() }
    val shown = base.filter { it.body.contains(query, true) || it.author.username.contains(query, true) }
    Feed(vm, shown, if (tab == 2) "No events yet." else "No posts to show.") {
        TopTabs(listOf("Following", "Home", "Events"), tab) { tab = it }
        TextField(query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(CircleShape),
            placeholder = { Text("⌕  Search recent posts") }, singleLine = true)
    }
}

@Composable
fun ExploreScreen(vm: FeedViewModel = viewModel()) {
    var tab by rememberSaveable { mutableStateOf(1) }
    var hot by rememberSaveable { mutableStateOf(true) }
    val base = if (tab == 1) vm.posts else emptyList()
    Feed(vm, if (hot) base.sortedByDescending { it.likes } else base, "Nothing here yet.") {
        Text("Alhenfall Community", Modifier.padding(16.dp), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        TopTabs(listOf("Official", "Tavern", "Tour Guide", "Guides"), tab) { tab = it }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Posts", Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = { hot = !hot }) { Text(if (hot) "Hot ▾" else "New ▾") }
        }
    }
}

@Composable
fun MessagesScreen() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("System Messages", Modifier.fillMaxWidth().padding(16.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth().padding(8.dp)) {
            listOf("💬" to "Comments & mentions", "👍" to "Likes", "💛" to "Follow").forEach { (icon, label) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(56.dp).background(MaterialTheme.colorScheme.surface, CircleShape), contentAlignment = Alignment.Center) { Text(icon) }
                    Text(label, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surface)
        listOf("📢" to "System notifications", "🪙" to "Top-Up Center", "🧭" to "Getting started", "📅" to "Event notifications",
            "✏️" to "Creator’s Assistant", "🎁" to "Rewards", "🛡️" to "Community Admin").forEach { (icon, title) ->
            ListItem(
                headlineContent = { Text(title) },
                supportingContent = { Text("No new notifications") },
                leadingContent = { Text(icon, style = MaterialTheme.typography.headlineMedium) },
                colors = ListItemDefaults.colors(containerColor = Color.Black),
            )
        }
    }
}

@Composable
fun ProfileScreen(signOut: () -> Unit, vm: FeedViewModel = viewModel()) {
    var tab by rememberSaveable { mutableStateOf(0) }
    var editing by remember { mutableStateOf(false) }
    val p = vm.profile
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Feed(vm, if (tab == 0) vm.mine else emptyList(), "💡 No posts here yet.") {
        Box(Modifier.fillMaxWidth().height(140.dp).background(Brush.verticalGradient(listOf(Color(0xFF15124A), Color(0xFF4A46A8))))) {
            Text("🌙", Modifier.align(Alignment.Center), style = MaterialTheme.typography.headlineLarge)
            TextButton(onClick = signOut, Modifier.align(Alignment.TopEnd)) { Text("Log out", color = Color.White) }
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Avatar(p?.username ?: "?", 88)
                OutlinedButton(onClick = { editing = true }, enabled = p != null) { Text("✎ Edit") }
            }
            Text(p?.name?.ifBlank { p.username } ?: "", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("@${p?.username ?: ""}", color = muted)
            Text(p?.bio?.ifBlank { "No bio yet." } ?: "", color = muted)
            Row(Modifier.fillMaxWidth()) {
                listOf("Posts" to p?.postCount, "Following" to p?.following, "Followers" to p?.followers,
                    "Likes" to vm.mine.sumOf { it.likes }).forEach { (label, n) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${n ?: 0}", style = MaterialTheme.typography.titleLarge)
                        Text(label, color = muted)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("Creator LAB", "Creator Center").forEach {
                    Box(Modifier.weight(1f).height(72.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)).padding(12.dp),
                        contentAlignment = Alignment.CenterStart) { Text("$it\nComing soon") }
                }
            }
        }
        TopTabs(listOf("Posts", "Comments", "Favorites", "Topics", "Views"), tab) { tab = it }
    }
    if (editing && p != null) {
        var name by remember { mutableStateOf(p.name) }
        var bio by remember { mutableStateOf(p.bio) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Edit profile") },
            text = {
                Column {
                    OutlinedTextField(name, { name = it.take(40) }, label = { Text("Display name") })
                    OutlinedTextField(bio, { bio = it.take(160) }, label = { Text("Bio") })
                }
            },
            confirmButton = { TextButton(onClick = { vm.saveProfile(name, bio); editing = false }) { Text("Save") } },
        )
    }
}
