package com.unpainllama.archive

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun GalleryScreen(api: ArchiveApi, photos: List<ArchiveEntry>) {
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf<String?>(null) }
    var fullImage by remember { mutableStateOf<ImageBitmap?>(null) }
    var loadingFull by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(photos, key = { it.key }) { photo ->
            var thumbnail by remember(photo.key) { mutableStateOf<ImageBitmap?>(null) }
            LaunchedEffect(photo.key) {
                thumbnail = withContext(Dispatchers.IO) {
                    runCatching {
                        val bytes = api.download(photo.key)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                    }.getOrNull()
                }
            }
            Surface(modifier = Modifier.aspectRatio(1f).clickable {
                selected = photo.key; fullImage = null; loadingFull = true; error = ""
                scope.launch {
                    try {
                        val bytes = withContext(Dispatchers.IO) { api.download(photo.key) }
                        fullImage = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                        if (fullImage == null) error = "Unsupported or invalid image"
                    } catch (e: Exception) { error = e.message ?: "Unable to open image" }
                    finally { loadingFull = false }
                }
            }, color = MaterialTheme.colorScheme.surfaceVariant) {
                if (thumbnail != null) Image(thumbnail!!, contentDescription = photo.displayName, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
        }
    }
    if (selected != null) AlertDialog(
        onDismissRequest = { selected = null; fullImage = null; error = "" },
        title = { Text(selected!!.substringAfterLast('/')) },
        text = {
            Box(Modifier.fillMaxWidth().heightIn(min = 120.dp), contentAlignment = Alignment.Center) {
                when {
                    loadingFull -> CircularProgressIndicator()
                    fullImage != null -> Image(fullImage!!, contentDescription = selected, modifier = Modifier.fillMaxWidth(), contentScale = ContentScale.Fit)
                    error.isNotBlank() -> Text(error)
                }
            }
        },
        confirmButton = { TextButton(onClick = { selected = null; fullImage = null; error = "" }) { Text("Close") } },
    )
}
