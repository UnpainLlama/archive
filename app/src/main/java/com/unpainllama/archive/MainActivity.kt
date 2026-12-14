package com.unpainllama.archive

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("archive_session", MODE_PRIVATE)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT), navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                var endpoint by remember { mutableStateOf(prefs.getString("endpoint", BuildConfig.WORKER_BASE_URL).orEmpty()) }
                var token by remember { mutableStateOf(prefs.getString("token", "").orEmpty()) }
                var connecting by remember { mutableStateOf(false) }
                var error by remember { mutableStateOf("") }
                val scope = rememberCoroutineScope()
                if (token.isNotBlank()) {
                    FileManagerScreen(ArchiveApi(endpoint, token), onLogout = {
                        prefs.edit().remove("token").apply()
                        token = ""
                    })
                } else {
                    NotesScreen(onUnlock = {
                        connecting = true
                        error = ""
                        scope.launch {
                            try {
                                val newToken = withContext(Dispatchers.IO) { ArchiveApi.login(endpoint, "password") }
                                prefs.edit().putString("endpoint", endpoint.trim().trimEnd('/')).putString("token", newToken).apply()
                                token = newToken
                            } catch (e: Exception) {
                                error = e.message ?: "Archive is unavailable"
                            } finally {
                                connecting = false
                            }
                        }
                    }, connecting = connecting, connectionError = error)
                }
            }
        }
    }
}
