package com.unpainllama.archive

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DecimalFormat

private enum class ArchiveTab { HOME, FILES, PHOTOS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerScreen(api: ArchiveApi, onLogout: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(ArchiveTab.HOME) }
    var prefix by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf<List<ArchiveEntry>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var pendingDownload by remember { mutableStateOf("") }
    fun refresh() {
        busy = true
        scope.launch {
            try { entries = withContext(Dispatchers.IO) { api.list(prefix) }; message = "" }
            catch (e: Exception) { message = e.message ?: "Unable to load files" }
            finally { busy = false }
        }
    }
    fun upload(uri: Uri) {
        busy = true
        scope.launch {
            try {
                val name = queryDisplayName(context, uri)
                val bytes = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Cannot read selected file") }
                withContext(Dispatchers.IO) { api.upload(prefix + name, bytes, context.contentResolver.getType(uri) ?: "application/octet-stream") }
                message = "Uploaded $name"; refresh()
            } catch (e: Exception) { message = e.message ?: "Upload failed" }
            finally { busy = false }
        }
    }
    val uploadPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(::upload) }
    val downloadPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        if (uri != null && pendingDownload.isNotBlank()) scope.launch {
            busy = true
            try {
                val bytes = withContext(Dispatchers.IO) { api.download(pendingDownload) }
                withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("Cannot write destination") }
                message = "Downloaded ${pendingDownload.substringAfterLast('/')}"
            } catch (e: Exception) { message = e.message ?: "Download failed" }
            finally { busy = false; pendingDownload = "" }
        }
    }
    LaunchedEffect(prefix) { refresh() }
    BackHandler(enabled = tab == ArchiveTab.FILES && prefix.isNotBlank()) {
        prefix = prefix.trimEnd('/').substringBeforeLast('/', "").let { if (it.isBlank()) "" else "$it/" }
    }
    val photos = entries.filter { !it.isFolder && it.key.isImageFile() }
    Scaffold(
        containerColor = Color(0xFF0E1420),
        topBar = {
            TopAppBar(
                title = { Column { Text("Archive"); Text("Private cloud storage", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } },
                actions = {
                    TextButton(onClick = { refresh() }) { Text("Refresh") }
                    TextButton(onClick = onLogout) { Text("Lock") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0E1420), titleContentColor = Color.White)
            )
        },
        floatingActionButton = { if (tab == ArchiveTab.FILES) FloatingActionButton(onClick = { uploadPicker.launch(arrayOf("*/*")) }) { Text("+") } }
    ) { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            TabRow(selectedTabIndex = tab.ordinal, containerColor = Color(0xFF0E1420)) {
                Tab(tab == ArchiveTab.HOME, { tab = ArchiveTab.HOME }, text = { Text("Home") })
                Tab(tab == ArchiveTab.FILES, { tab = ArchiveTab.FILES }, text = { Text("Files") })
                Tab(tab == ArchiveTab.PHOTOS, { tab = ArchiveTab.PHOTOS }, text = { Text("Photos") })
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            when (tab) {
                ArchiveTab.HOME -> {
                    Column(Modifier.fillMaxSize().background(Color(0xFF0E1420)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(148.dp), contentAlignment = Alignment.Center) {
                                Canvas(Modifier.fillMaxSize()) {
                                    drawArc(Color(0xFF26344B), 0f, 360f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(10.dp.toPx()))
                                    drawArc(Color(0xFF4C9AFF), -90f, 234f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(10.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${entries.filterNot { it.isFolder }.size}", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                                    Text("files here", color = Color(0xFF9AA8BC), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        Text("Quick actions", color = Color.White, style = MaterialTheme.typography.titleLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            HomeAction("Browse Files", "▣", Color(0xFF192846), Modifier.weight(1f)) { tab = ArchiveTab.FILES }
                            HomeAction("Upload", "↑", Color(0xFF282245), Modifier.weight(1f)) { tab = ArchiveTab.FILES; uploadPicker.launch(arrayOf("*/*")) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            HomeAction("Photos", "▧", Color(0xFF132E2B), Modifier.weight(1f)) { tab = ArchiveTab.PHOTOS }
                            HomeAction("Documents", "▤", Color(0xFF35241D), Modifier.weight(1f)) { tab = ArchiveTab.FILES; prefix = "" }
                        }
                        Text("Folders", color = Color.White, style = MaterialTheme.typography.titleLarge)
                        val folders = entries.filter { it.isFolder }.take(8)
                        if (folders.isEmpty()) Text("Your folders will appear here after loading.", color = Color(0xFF9AA8BC))
                        folders.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { folder ->
                                    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xFF182033)).clickable { prefix = folder.key; tab = ArchiveTab.FILES }.padding(14.dp)) {
                                        Text("▰", color = Color(0xFF4C9AFF), style = MaterialTheme.typography.headlineSmall)
                                        Text(folder.displayName, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                        Text("Open folder", color = Color(0xFF8E96A8), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Your files, anywhere", color = Color(0xFF8E96A8), modifier = Modifier.align(Alignment.CenterHorizontally))
                    }
                }
                ArchiveTab.FILES -> {
                    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (prefix.isBlank()) "All files" else prefix, color = Color.White, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            if (prefix.isNotBlank()) TextButton(onClick = { prefix = prefix.trimEnd('/').substringBeforeLast('/', "").let { if (it.isBlank()) "" else "$it/" } }) { Text("Up") }
                        }
                        if (!busy && entries.isEmpty()) Text("This folder is empty. Use + to upload a file.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
                        LazyColumn {
                            items(entries, key = { it.key }) { entry ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f).clickable {
                                        if (entry.isFolder) prefix = entry.key
                                        else { pendingDownload = entry.key; downloadPicker.launch(entry.displayName) }
                                    }.padding(vertical = 8.dp)) {
                                        Text((if (entry.isFolder) "▰ " else "▤ ") + entry.displayName, color = Color.White)
                                        if (!entry.isFolder) Text("${formatSize(entry.size)} · ${entry.lastModified.take(10)}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF8E96A8))
                                    }
                                    if (!entry.isFolder) TextButton(onClick = {
                                        scope.launch {
                                            try { withContext(Dispatchers.IO) { api.delete(entry.key) }; message = "Deleted ${entry.displayName}"; refresh() }
                                            catch (e: Exception) { message = e.message ?: "Delete failed" }
                                        }
                                    }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                                }
                                HorizontalDivider(color = Color(0xFF26344B))
                            }
                        }
                    }
                }
                ArchiveTab.PHOTOS -> GalleryScreen(api, photos)
            }
        }
    }
}

@Composable
private fun HomeAction(title: String, glyph: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(color).clickable(onClick = onClick).heightIn(min = 112.dp).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(glyph, color = Color.White, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(title, color = Color.White, style = MaterialTheme.typography.labelLarge)
    }
}
private fun queryDisplayName(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) return cursor.getString(0).substringAfterLast('/').ifBlank { "upload-${System.currentTimeMillis()}" }
    }
    return uri.lastPathSegment?.substringAfterLast('/') ?: "upload-${System.currentTimeMillis()}"
}
private fun String.isImageFile(): Boolean = substringAfterLast('.', "").lowercase() in setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "avif")
private fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${DecimalFormat("#,##0.0").format(bytes / 1024.0)} KB"
    else -> "${DecimalFormat("#,##0.0").format(bytes / (1024.0 * 1024.0))} MB"
}
