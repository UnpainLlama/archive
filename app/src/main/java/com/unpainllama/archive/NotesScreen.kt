package com.unpainllama.archive

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp

@Composable
fun NotesScreen(onUnlock: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf(listOf<String>()) }
    val keyboard = LocalSoftwareKeyboardController.current

    fun submit() {
        when {
            BuildConfig.PASSPHRASE.isNotBlank() && input == BuildConfig.PASSPHRASE -> {
                keyboard?.hide()
                onUnlock()
            }
            input.isNotBlank() -> notes = listOf(input) + notes
        }
        input = ""
    }

    Scaffold { insets ->
        Column(Modifier.padding(insets).padding(16.dp)) {
            Text("Notes", style = MaterialTheme.typography.headlineMedium)
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Write a note") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            )
            if (notes.isEmpty()) {
                Text("No notes yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyColumn {
                items(notes) { note ->
                    Text(note, Modifier.fillMaxWidth().padding(vertical = 12.dp))
                    HorizontalDivider()
                }
            }
        }
    }
}
