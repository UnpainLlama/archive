package com.unpainllama.archive

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = getSharedPreferences("archive_session", MODE_PRIVATE)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                var endpoint by remember { mutableStateOf(prefs.getString("endpoint", BuildConfig.WORKER_BASE_URL).orEmpty()) }
                var password by remember { mutableStateOf("") }
                var token by remember { mutableStateOf(prefs.getString("token", "").orEmpty()) }
                var busy by remember { mutableStateOf(false) }
                var error by remember { mutableStateOf("") }
                val scope = rememberCoroutineScope()
                if (token.isNotBlank()) {
                    FileManagerScreen(ArchiveApi(endpoint, token)) {
                        prefs.edit().remove("token").apply()
                        token = ""
                    }
                } else {
                    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
                        Text("Archive", style = MaterialTheme.typography.headlineLarge)
                        Text("Private cloud file storage", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(24.dp))
                        OutlinedTextField(endpoint, { endpoint = it }, label = { Text("Cloudflare Worker HTTPS URL") }, placeholder = { Text("https://archive-r2-api.example.workers.dev") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(password, { password = it }, label = { Text("Archive access password") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = {
                            busy = true; error = ""
                            scope.launch {
                                try {
                                    val newToken = withContext(Dispatchers.IO) { ArchiveApi.login(endpoint, password) }
                                    prefs.edit().putString("endpoint", endpoint.trim().trimEnd('/')).putString("token", newToken).apply()
                                    token = newToken; password = ""
                                } catch (e: Exception) { error = e.message ?: "Unable to connect" }
                                finally { busy = false }
                            }
                        }, enabled = !busy && endpoint.isNotBlank() && password.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                            if (busy) CircularProgressIndicator() else Text("Connect")
                        }
                        if (error.isNotBlank()) { Spacer(Modifier.height(12.dp)); Text(error, color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
}
