package com.unpainllama.archive

import android.net.Uri
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ArchiveEntry(val key: String, val size: Long, val lastModified: String, val isFolder: Boolean = false) {
    val displayName: String get() = if (isFolder) key.trimEnd('/').substringAfterLast('/') else key.substringAfterLast('/')
}

class ArchiveApi(baseUrl: String, private val token: String) {
    private val base = baseUrl.trim().trimEnd('/')
    private val client = OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS).readTimeout(120, TimeUnit.SECONDS).writeTimeout(120, TimeUnit.SECONDS).build()
    private fun request(path: String) = Request.Builder().url(base + path).header("Authorization", "Bearer $token")
    private fun execute(request: Request): okhttp3.Response {
        val response = client.newCall(request).execute()
        if (!response.isSuccessful) {
            val message = response.body?.string()?.let { runCatching { JSONObject(it).optString("error") }.getOrNull() }.orEmpty()
            response.close()
            throw IOException(message.ifBlank { "Server returned HTTP ${response.code}" })
        }
        return response
    }
    fun list(prefix: String): List<ArchiveEntry> {
        val all = linkedMapOf<String, ArchiveEntry>()
        var cursor: String? = null
        do {
            val cursorQuery = cursor?.let { "&cursor=" + Uri.encode(it) }.orEmpty()
            execute(request("/list?prefix=" + Uri.encode(prefix) + cursorQuery).get().build()).use { response ->
                val data = JSONObject(response.body?.string().orEmpty())
                val folders = data.optJSONArray("folders") ?: JSONArray()
                for (i in 0 until folders.length()) {
                    val key = folders.getString(i)
                    all[key] = ArchiveEntry(key, 0, "", true)
                }
                val objects = data.optJSONArray("objects") ?: JSONArray()
                for (i in 0 until objects.length()) {
                    val item = objects.getJSONObject(i)
                    val key = item.getString("name")
                    all[key] = ArchiveEntry(key, item.optLong("size"), item.optString("lastModified"))
                }
                cursor = if (data.optBoolean("truncated")) data.optString("cursor").takeIf { it.isNotBlank() && it != "null" } else null
            }
        } while (cursor != null)
        return all.values.toList()
    }
    fun upload(key: String, bytes: ByteArray, mime: String) {
        execute(request("/object/" + Uri.encode(key, "/")).put(bytes.toRequestBody(mime.toMediaType())).build()).use { }
    }
    fun download(key: String): ByteArray = execute(request("/object/" + Uri.encode(key, "/")).get().build()).use { it.body?.bytes() ?: byteArrayOf() }
    fun delete(key: String) { execute(request("/object/" + Uri.encode(key, "/")).delete().build()).use { } }
    fun getNotes(): List<String> {
        execute(request("/notes").get().build()).use { response ->
            val array = JSONObject(response.body?.string().orEmpty()).optJSONArray("notes") ?: JSONArray()
            return (0 until array.length()).map { array.getString(it) }
        }
    }
    fun saveNotes(notes: List<String>) {
        val body = JSONObject().put("notes", JSONArray(notes)).toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        execute(request("/notes").put(body).build()).use { }
    }
    companion object {
        private val loginClient = OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()
        fun login(baseUrl: String, password: String): String {
            val base = baseUrl.trim().trimEnd('/')
            require(base.startsWith("https://")) { "Use the HTTPS Cloudflare Worker URL." }
            val body = JSONObject().put("password", password).toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val req = Request.Builder().url("$base/auth/login").post(body).build()
            loginClient.newCall(req).execute().use { response ->
                val payload = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw IOException(runCatching { JSONObject(payload).optString("error") }.getOrNull().orEmpty().ifBlank { "Login failed (HTTP ${response.code})" })
                return JSONObject(payload).getString("token")
            }
        }
    }
}
