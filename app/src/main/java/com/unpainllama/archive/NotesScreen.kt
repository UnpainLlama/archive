package com.unpainllama.archive

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun NotesScreen(api: ArchiveApi) {
    val scope = rememberCoroutineScope()
    var notes by remember { mutableStateOf<List<String>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Loading notes…") }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(api) {
        try { notes = withContext(Dispatchers.IO) { api.getNotes() }; status = "" }
        catch (e: Exception) { status = e.message ?: "Unable to load notes" }
        finally { loading = false }
    }
    Column(Modifier.fillMaxSize().padding(vertical = 12.dp)) {
        OutlinedTextField(draft, { draft = it }, label = { Text("New note") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
        Button(onClick = {
            val value = draft.trim()
            if (value.isNotEmpty()) {
                val updated = listOf(value) + notes
                scope.launch {
                    try { withContext(Dispatchers.IO) { api.saveNotes(updated) }; notes = updated; draft = ""; status = "Saved" }
                    catch (e: Exception) { status = e.message ?: "Unable to save note" }
                }
            }
        }, enabled = draft.isNotBlank() && !loading, modifier = Modifier.padding(top = 8.dp)) { Text("Save note") }
        if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 8.dp))
        LazyColumn(Modifier.fillMaxSize()) {
            itemsIndexed(notes) { index, note ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text(note, Modifier.weight(1f))
                    TextButton(onClick = {
                        val updated = notes.toMutableList().also { it.removeAt(index) }
                        scope.launch {
                            try { withContext(Dispatchers.IO) { api.saveNotes(updated) }; notes = updated; status = "Deleted" }
                            catch (e: Exception) { status = e.message ?: "Unable to delete note" }
                        }
                    }) { Text("Delete") }
                }
                HorizontalDivider()
            }
        }
    }
}
