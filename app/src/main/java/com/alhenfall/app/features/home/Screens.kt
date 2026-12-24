package com.alhenfall.app.features.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Re-encoding shrinks the file and drops location metadata.
private suspend fun compress(context: Context, uri: Uri): ByteArray = withContext(Dispatchers.IO) {
    val bitmap = if (Build.VERSION.SDK_INT >= 28) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { d, info, _ ->
            val big = maxOf(info.size.width, info.size.height)
            if (big > 1600) d.setTargetSize(info.size.width * 1600 / big, info.size.height * 1600 / big)
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } else {
        context.contentResolver.openInputStream(uri)!!.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 2 })!!
        }
    }
    ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 82, it) }.toByteArray()
}

@Composable
fun Chips(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { FilterChip(selected == it, { onSelect(it) }, label = { Text(it) }) }
    }
}

@Composable
fun CreateScreen(vm: FeedViewModel = viewModel(), done: () -> Unit) {
    val context = LocalContext.current
    var title by rememberSaveable { mutableStateOf("") }
    var text by rememberSaveable { mutableStateOf("") }
    var community by rememberSaveable { mutableStateOf(Communities.first()) }
    var images by remember { mutableStateOf(emptyList<Uri>()) }
    val picker = rememberLauncherForActivityResult(PickMultipleVisualMedia(9)) { images = it }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Create New Post", Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Chips(Communities, community) { community = it }
        val field = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        OutlinedTextField(title, { title = it.take(120) }, field, label = { Text("Title") }, singleLine = true)
        OutlinedTextField(text, { text = it.take(5000) }, field.height(160.dp), label = { Text("What’s on your mind?") })
        OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.padding(horizontal = 16.dp)) {
            Text("Add photos")
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            images.forEach { uri ->
                Column {
                    AsyncImage(uri, null, Modifier.size(96.dp), contentScale = ContentScale.Crop)
                    TextButton(onClick = { images = images - uri }) { Text("Remove") }
                }
            }
        }
        Button(
            onClick = {
                vm.publish(title, text, community, { images.map { compress(context, it) } }) {
                    title = ""; text = ""; images = emptyList(); done()
                }
            },
            modifier = field,
            enabled = !vm.busy && (text.isNotBlank() || images.isNotEmpty()),
        ) { Text(if (vm.busy) "Publishing…" else "Publish Post") }
        vm.error?.let { Text(it, Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.error) }
    }
}
