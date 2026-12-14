package com.unpainllama.archive

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DecimalFormat

private enum class ArchiveTab { FILES, PHOTOS, NOTES }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerScreen(api: ArchiveApi, onLogout: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(ArchiveTab.FILES) }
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
    BackHandler(enabled = prefix.isNotBlank() && tab == ArchiveTab.FILES) {
        prefix = prefix.trimEnd('/').substringBeforeLast('/', "").let { if (it.isBlank()) "" else "$it/" }
    }
    val uploadPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                try {
                    val name = queryDisplayName(context, uri)
                    val bytes = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Cannot read selected file") }
                    withContext(Dispatchers.IO) { api.upload(prefix + name, bytes, context.contentResolver.getType(uri) ?: "application/octet-stream") }
                    message = "Uploaded $name"
                    refresh()
                } catch (e: Exception) { message = e.message ?: "Upload failed" }
                finally { busy = false }
            }
        }
    }
    val downloadPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        if (uri != null && pendingDownload.isNotBlank()) {
            busy = true
            scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) { api.download(pendingDownload) }
                    withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("Cannot write destination") }
                    message = "Downloaded ${pendingDownload.substringAfterLast('/')}"
                } catch (e: Exception) { message = e.message ?: "Download failed" }
                finally { busy = false; pendingDownload = "" }
            }
        }
    }

    LaunchedEffect(prefix) { refresh() }
    val visibleEntries = if (tab == ArchiveTab.PHOTOS) entries.filter { !it.isFolder && it.key.isImageFile() } else entries
    Scaffold(
        topBar = {
            Column {
                TopAppBar(title = { Text("Archive") }, actions = {
                    TextButton(onClick = { refresh() }) { Text("Refresh") }
                    TextButton(onClick = onLogout) { Text("Sign out") }
                })
                TabRow(selectedTabIndex = tab.ordinal) {
                    Tab(tab == ArchiveTab.FILES, { tab = ArchiveTab.FILES }, text = { Text("Files") })
                    Tab(tab == ArchiveTab.PHOTOS, { tab = ArchiveTab.PHOTOS }, text = { Text("Photos") })
                    Tab(tab == ArchiveTab.NOTES, { tab = ArchiveTab.NOTES }, text = { Text("Notes") })
                }
            }
        },
        floatingActionButton = { if (tab == ArchiveTab.FILES) FloatingActionButton(onClick = { uploadPicker.launch(arrayOf("*/*")) }) { Text("+") } },
    ) { insets ->
        Column(Modifier.fillMaxSize().padding(insets).padding(horizontal = 16.dp)) {
            if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(vertical = 8.dp))
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            when (tab) {
                ArchiveTab.FILES -> {
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (prefix.isBlank()) "All files" else prefix, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (prefix.isNotBlank()) TextButton(onClick = { prefix = prefix.trimEnd('/').substringBeforeLast('/', "").let { if (it.isBlank()) "" else "$it/" } }) { Text("Up") }
                    }
                    if (!busy && entries.isEmpty()) Text("This folder is empty. Use + to upload a file.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
                    LazyColumn {
                        items(visibleEntries, key = { it.key }) { entry ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).clickable {
                                    if (entry.isFolder) prefix = entry.key
                                    else { pendingDownload = entry.key; downloadPicker.launch(entry.displayName) }
                                }.padding(vertical = 8.dp)) {
                                    Text((if (entry.isFolder) "📁 " else "📄 ") + entry.displayName, style = MaterialTheme.typography.bodyLarge)
                                    if (!entry.isFolder) Text("${formatSize(entry.size)} · ${entry.lastModified.take(10)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (!entry.isFolder) TextButton(onClick = {
                                    scope.launch {
                                        try { withContext(Dispatchers.IO) { api.delete(entry.key) }; message = "Deleted ${entry.displayName}"; refresh() }
                                        catch (e: Exception) { message = e.message ?: "Delete failed" }
                                    }
                                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                            }
                            HorizontalDivider()
                        }
                    }
                }
                ArchiveTab.PHOTOS -> GalleryScreen(api, visibleEntries)
                ArchiveTab.NOTES -> NotesScreen(api)
            }
        }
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
