package com.alhenfall.app.features.home

import android.content.Intent
import com.alhenfall.app.R
import com.alhenfall.app.core.*
import java.time.Duration
import java.time.OffsetDateTime
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import java.time.LocalDate
import java.time.ZoneOffset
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
                Text(label, style = if (i == selected) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, color = if (i == selected) Color.White else Muted)
                Spacer(Modifier.height(6.dp))
                Box(Modifier.size(24.dp, 4.dp).clip(CircleShape).background(Accent, alpha = if (i == selected) 1f else 0f))
            }
        }
    }
}

@Composable
private fun Avatar(name: String, size: Int) =
    Box(Modifier.size(size.dp).background(Accent, CircleShape).padding(2.dp)
        .background(Color(0xFF10122A), CircleShape), contentAlignment = Alignment.Center) {
        Text(name.take(1).uppercase(), fontWeight = FontWeight.ExtraBold, color = Color.White)
    }

private fun ago(time: String): String = runCatching {
    val d = Duration.between(OffsetDateTime.parse(time), OffsetDateTime.now())
    when {
        d.toMinutes() < 1 -> "now"
        d.toHours() < 1 -> "${d.toMinutes()}m ago"
        d.toDays() < 1 -> "${d.toHours()}h ago"
        d.toDays() < 7 -> "${d.toDays()}d ago"
        else -> time.take(10)
    }
}.getOrDefault(time.take(10))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostRow(post: Post, vm: FeedViewModel) {
    var menu by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.primary
    Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp).fillMaxWidth().card().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(post.author.username, 44)
            Column(Modifier.weight(1f)) {
                Text(post.author.username, fontWeight = FontWeight.SemiBold)
                Text("${ago(post.publishedAt)}  •  ${post.community}", color = muted, style = MaterialTheme.typography.labelMedium)
            }
            Box {
                IconStat(R.drawable.ic_more, "", "More options") { menu = true }
                DropdownMenu(menu, { menu = false }) {
                    val items: List<Pair<String, () -> Unit>> = if (post.authorId == vm.me) listOf("Delete" to { vm.delete(post.id) })
                    else listOf(
                        (if (post.authorId in vm.followed) "Unfollow" else "Follow") to { vm.follow(post.authorId) },
                        "Report" to { vm.report(post.id) },
                        "Block user" to { vm.block(post.authorId) },
                    )
                    items.forEach { (label, action) -> DropdownMenuItem(text = { Text(label) }, onClick = { menu = false; action() }) }
                }
            }
        }
        if (post.title.isNotBlank()) Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (post.body.isNotBlank()) Text(post.body)
        post.images.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach {
                    AsyncImage(imageUrl(it), null, Modifier.weight(1f).aspectRatio(if (row.size == 1) 16f / 9 else 1f).clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            IconStat(R.drawable.ic_heart, "${post.likes}", "Like", post.id in vm.liked) { vm.like(post.id) }
            IconStat(R.drawable.ic_comment, "${post.comments}", "Comments") { sheet = true; vm.openComments(post.id) }
            IconStat(R.drawable.ic_bookmark, "", "Save", post.id in vm.saved) { vm.save(post.id) }
            IconStat(R.drawable.ic_share, "", "Share") {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "${post.title}\n${post.body}")
                context.startActivity(Intent.createChooser(send, "Share"))
            }
        }
    }
    if (sheet) ModalBottomSheet(onDismissRequest = { sheet = false }) { CommentSheet(post, vm) }
}

@Composable
private fun CommentSheet(post: Post, vm: FeedViewModel) {
    var text by remember { mutableStateOf("") }
    var parent by remember { mutableStateOf<Comment?>(null) }
    val top = vm.comments.filter { it.parentId == null }
    val ordered = top.flatMap { c -> listOf(c) + vm.comments.filter { it.parentId == c.id } }
    Column(Modifier.padding(16.dp).imePadding()) {
        LazyColumn(Modifier.weight(1f, fill = false)) {
            if (ordered.isEmpty()) item { Text(if (vm.busy) "Loading…" else "No comments yet.") }
            items(ordered, key = { it.id }) { c ->
                Column(Modifier.padding(start = if (c.parentId == null) 0.dp else 32.dp, top = 8.dp)) {
                    Text(c.author.username, fontWeight = FontWeight.SemiBold)
                    Text(c.body)
                    Row {
                        if (c.parentId == null) TextButton(onClick = { parent = c }) { Text("Reply") }
                        if (c.authorId == vm.me) TextButton(onClick = { vm.deleteComment(c) }) { Text("Delete") }
                    }
                }
            }
        }
        parent?.let { TextButton(onClick = { parent = null }) { Text("Replying to ${it.author.username} ✕") } }
        vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        OutlinedTextField(text, { text = it.take(1000) }, Modifier.fillMaxWidth(), label = { Text("Add a comment") })
        Button(onClick = { vm.comment(post.id, text, parent?.id) { text = ""; parent = null } }, enabled = !vm.busy && text.isNotBlank()) { Text("Send") }
    }
}

@Composable
private fun Feed(vm: FeedViewModel, posts: List<Post>, empty: String, header: @Composable () -> Unit) {
    LaunchedEffect(Unit) { vm.load() }
    LazyColumn(Modifier.fillMaxSize()) {
        item { header() }
        vm.info?.let { item { Text(it, Modifier.padding(16.dp)) } }
        vm.error?.let { item { Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) } }
        if (posts.isEmpty()) item {
            Text(if (vm.busy) "Loading…" else empty, Modifier.padding(32.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(posts, key = { it.id }) { PostRow(it, vm) }
        if (posts.size >= 20) item { TextButton(onClick = { vm.more() }, Modifier.fillMaxWidth()) { Text("Load more") } }
    }
}

@Composable
fun HomeScreen(vm: FeedViewModel = viewModel()) {
    var tab by rememberSaveable { mutableStateOf(1) }
    var query by rememberSaveable { mutableStateOf("") }
    val base = when (tab) { 0 -> vm.posts.filter { it.authorId in vm.followed }; 1 -> vm.posts; else -> emptyList() }
    Feed(vm, base, if (tab == 2) "No events yet." else "No posts to show.") {
        TopTabs(listOf("Following", "Home", "Events"), tab) { tab = it }
        TextField(
            query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(CircleShape),
            placeholder = { Text("Search posts", color = Muted) }, singleLine = true,
            colors = TextFieldDefaults.colors(focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
            trailingIcon = { TextButton(onClick = { vm.search(query) }) { Text("Go") } },
        )
        val done = vm.checkIns.any { it.day == LocalDate.now(ZoneOffset.UTC).toString() }
        Row(Modifier.padding(12.dp).fillMaxWidth().card().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Daily Check-In", fontWeight = FontWeight.Bold)
                Text("${vm.checkIns.size} days checked in", color = Muted, style = MaterialTheme.typography.labelMedium)
            }
            GradientButton(if (done) "Done ✓" else "Check in", enabled = !done && !vm.busy) { vm.checkIn() }
        }
    }
}

@Composable
fun ExploreScreen(vm: FeedViewModel = viewModel()) {
    var tab by rememberSaveable { mutableStateOf(1) }
    var hot by rememberSaveable { mutableStateOf(true) }
    var community by rememberSaveable { mutableStateOf("All") }
    val base = if (tab == 1) vm.posts.filter { community == "All" || it.community == community } else emptyList()
    Feed(vm, if (hot) base.sortedByDescending { it.likes } else base, "Nothing here yet.") {
        Text("Alhenfall Community", Modifier.padding(16.dp), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Chips(listOf("All") + Communities, community) { community = it }
        TopTabs(listOf("Official", "Tavern", "Tour Guide", "Guides"), tab) { tab = it }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Posts", Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = { hot = !hot }) { Text(if (hot) "Hot ▾" else "New ▾") }
        }
    }
}

@Composable
fun MessagesScreen(vm: FeedViewModel = viewModel()) {
    var filter by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { vm.load() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("System Messages", Modifier.fillMaxWidth().padding(16.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth().padding(8.dp)) {
            listOf(Triple("💬", "Comments & mentions", "comment"), Triple("👍", "Likes", "like"), Triple("💛", "Follow", "follow")).forEach { (icon, label, type) ->
                Column(Modifier.weight(1f).clickable { filter = if (filter == type) "" else type }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(64.dp).background(Accent, CircleShape), contentAlignment = Alignment.Center) { Text(icon, style = MaterialTheme.typography.headlineSmall) }
                    Text(label, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surface)
        vm.error?.let { Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) }
        val shown = vm.notices.filter { filter.isEmpty() || it.type == filter }
        if (shown.isEmpty()) Text("No new notifications", Modifier.padding(32.dp))
        shown.forEach {
            val what = when (it.type) { "like" -> "liked your post"; "follow" -> "followed you"; else -> "commented on your post" }
            ListItem(
                headlineContent = { Text("${it.actor.username} $what") },
                supportingContent = { Text(it.at.take(10)) },
                leadingContent = { Avatar(it.actor.username, 40) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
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
    Feed(vm, when (tab) { 0 -> vm.mine; 2 -> vm.favorites; else -> emptyList() }, if (tab == 1) "" else "💡 No posts here yet.") {
        Box(Modifier.fillMaxWidth().height(140.dp).background(Brush.verticalGradient(listOf(Color(0xFF1A1550), Color(0xFF4C2E9E), Color(0xFF0D0F24))))) {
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
            Row(Modifier.fillMaxWidth().card().padding(vertical = 14.dp)) {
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
                    Box(Modifier.weight(1f).height(72.dp).background(Accent, RoundedCornerShape(18.dp)).padding(12.dp),
                        contentAlignment = Alignment.CenterStart) { Text("$it\nComing soon") }
                }
            }
        }
        TopTabs(listOf("Posts", "Comments", "Favorites"), tab) { tab = it }
        if (tab == 1) Column(Modifier.padding(16.dp)) {
            if (vm.myComments.isEmpty()) Text("No comments yet.")
            vm.myComments.forEach { Text("💬 ${it.body}", Modifier.padding(vertical = 8.dp)) }
        }
    }
    if (editing && p != null) {
        var user by remember { mutableStateOf(p.username) }
        var name by remember { mutableStateOf(p.name) }
        var bio by remember { mutableStateOf(p.bio) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Edit profile") },
            text = {
                Column {
                    OutlinedTextField(user, { user = it.lowercase().take(20) }, label = { Text("Username (a-z, 0-9, _)") })
                    OutlinedTextField(name, { name = it.take(40) }, label = { Text("Display name") })
                    OutlinedTextField(bio, { bio = it.take(160) }, label = { Text("Bio") })
                }
            },
            confirmButton = { TextButton(onClick = { vm.saveProfile(user, name, bio); editing = false }) { Text("Save") } },
        )
    }
}
