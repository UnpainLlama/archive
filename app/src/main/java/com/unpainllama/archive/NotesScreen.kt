package com.unpainllama.archive

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID

private data class NotebookNode(val id: String, val parent: String?, val title: String, val body: String, val folder: Boolean = false)

@Composable
fun NotesScreen(onUnlock: () -> Unit, connecting: Boolean = false, connectionError: String = "") {
    val context = LocalContext.current
    var nodes by remember { mutableStateOf(loadNotebook(context)) }
    var selectedId by remember { mutableStateOf(nodes.firstOrNull { !it.folder }?.id ?: nodes.firstOrNull()?.id) }
    var quickFind by remember { mutableStateOf("") }
    var titleDraft by remember { mutableStateOf("") }
    var bodyDraft by remember { mutableStateOf("") }
    var showNewDialog by remember { mutableStateOf(false) }
    var newFolder by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Saved locally on this device") }
    val selected = nodes.firstOrNull { it.id == selectedId }

    LaunchedEffect(selectedId) {
        titleDraft = selected?.title.orEmpty()
        bodyDraft = selected?.body.orEmpty()
    }
    fun persist(updated: List<NotebookNode>) {
        nodes = updated
        saveNotebook(context, updated)
        status = "Saved locally"
    }
    fun updateSelected(title: String = titleDraft, body: String = bodyDraft) {
        val id = selectedId ?: return
        persist(nodes.map { if (it.id == id) it.copy(title = title, body = body) else it })
    }
    fun createNode(folder: Boolean) {
        val label = newTitle.trim().ifBlank { if (folder) "New group" else "New note" }
        val parent = selected?.let { if (it.folder) it.id else it.parent }
        val node = NotebookNode(UUID.randomUUID().toString(), parent, label, "", folder)
        persist(nodes + node)
        selectedId = node.id
        showNewDialog = false
        newTitle = ""
    }
    val filtered = nodes.filter { it.title.contains(quickFind, true) || it.body.contains(quickFind, true) }
    val visible = if (quickFind.isBlank()) nodes else filtered
    Scaffold(containerColor = androidx.compose.ui.graphics.Color(0xFF101722)) { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            Row(Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Color(0xFF182333)).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("CherryTree", color = androidx.compose.ui.graphics.Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Personal notebook · stored on this device", color = androidx.compose.ui.graphics.Color(0xFF9BAAC0), style = MaterialTheme.typography.labelSmall)
                }
                TextButton(onClick = { newFolder = true; showNewDialog = true }) { Text("＋ Group") }
                TextButton(onClick = { newFolder = false; showNewDialog = true }) { Text("＋ Note") }
            }
            OutlinedTextField(
                value = quickFind,
                onValueChange = { quickFind = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                singleLine = true,
                placeholder = { Text("Quick search  ·  Enter password to open Archive") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, autoCorrectEnabled = false),
                keyboardActions = KeyboardActions(onDone = { if (quickFind == "password") { quickFind = ""; onUnlock() } }),
                trailingIcon = { TextButton(onClick = { if (quickFind == "password") { quickFind = ""; onUnlock() } else quickFind = "" }) { Text("Go") } },
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF34445B), focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF69A7F8))
            )
            Row(Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.width(148.dp).fillMaxHeight().background(androidx.compose.ui.graphics.Color(0xFF151F2D)).padding(8.dp)) {
                    Text("NOTE TREE", color = androidx.compose.ui.graphics.Color(0xFF8193AB), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
                    LazyColumn {
                        items(visible.filter { it.parent == null }) { node ->
                            TreeNode(node, 0, selectedId == node.id) { selectedId = node.id }
                            visible.filter { it.parent == node.id }.forEach { child ->
                                TreeNode(child, 1, selectedId == child.id) { selectedId = child.id }
                                visible.filter { it.parent == child.id }.forEach { grand ->
                                    TreeNode(grand, 2, selectedId == grand.id) { selectedId = grand.id }
                                }
                            }
                        }
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight().background(androidx.compose.ui.graphics.Color(0xFF101722)).padding(12.dp)) {
                    if (selected == null || selected.folder) {
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Select a note", color = androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.titleLarge)
                            Text("Create a note or choose one from the tree.", color = androidx.compose.ui.graphics.Color(0xFF9BAAC0))
                        }
                    } else {
                        OutlinedTextField(titleDraft, { titleDraft = it; updateSelected(title = it) }, modifier = Modifier.fillMaxWidth(), singleLine = true, textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), placeholder = { Text("Note title") })
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("B" to "**", "I" to "_", "H" to "## ", "•" to "- ", "☑" to "- [ ] ").forEach { (label, marker) ->
                                OutlinedButton(onClick = { bodyDraft += if (marker == "**" || marker == "_") "$marker$marker" else "\n$marker"; updateSelected(body = bodyDraft) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Text(label) }
                            }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { persist(nodes.filterNot { it.id == selected.id || it.parent == selected.id }); selectedId = null }) { Text("Delete") }
                        }
                        OutlinedTextField(
                            value = bodyDraft,
                            onValueChange = { bodyDraft = it; updateSelected(body = it) },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            placeholder = { Text("Write your note…\n\nUse the toolbar for headings, lists and checkboxes.") },
                            minLines = 12,
                            colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF34445B), focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF69A7F8))
                        )
                        Text(status, color = androidx.compose.ui.graphics.Color(0xFF8193AB), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
            if (connectionError.isNotBlank()) Text(connectionError, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(8.dp))
            if (connecting) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
    if (showNewDialog) AlertDialog(
        onDismissRequest = { showNewDialog = false },
        title = { Text(if (newFolder) "New group" else "New note") },
        text = { OutlinedTextField(newTitle, { newTitle = it }, singleLine = true, placeholder = { Text("Name") }) },
        confirmButton = { TextButton(onClick = { createNode(newFolder) }) { Text("Create") } },
        dismissButton = { TextButton(onClick = { showNewDialog = false }) { Text("Cancel") } }
    )
}

@Composable
private fun TreeNode(node: NotebookNode, depth: Int, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = (depth * 10).dp).background(if (selected) androidx.compose.ui.graphics.Color(0xFF263B56) else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(7.dp)).clickable(onClick = onClick).padding(horizontal = 7.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (node.folder) "▸ " else "▤ ", color = androidx.compose.ui.graphics.Color(0xFF83B8F8), fontSize = 12.sp)
        Text(node.title, color = androidx.compose.ui.graphics.Color(0xFFE4EAF2), fontSize = 12.sp, maxLines = 1)
    }
}

private fun loadNotebook(context: Context): List<NotebookNode> {
    val raw = context.getSharedPreferences("cherrytree_local", Context.MODE_PRIVATE).getString("nodes", null) ?: return listOf(NotebookNode("welcome", null, "Welcome", "This is your local notebook.\n\nCreate groups and notes from the toolbar. Changes save automatically.", false))
    return runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            NotebookNode(item.getString("id"), item.optString("parent").takeIf { it.isNotBlank() }, item.getString("title"), item.optString("body"), item.optBoolean("folder"))
        }
    }.getOrElse { listOf(NotebookNode("welcome", null, "Welcome", "Create your first note.", false)) }
}
private fun saveNotebook(context: Context, nodes: List<NotebookNode>) {
    val array = JSONArray()
    nodes.forEach { node -> array.put(JSONObject().put("id", node.id).put("parent", node.parent ?: "").put("title", node.title).put("body", node.body).put("folder", node.folder)) }
    context.getSharedPreferences("cherrytree_local", Context.MODE_PRIVATE).edit().putString("nodes", array.toString()).apply()
}
