package com.horivya.app.ai

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties

/** Encrypted local key storage plus the small Gemini REST surface needed by onboarding. */
class GeminiSecureStore(context: Context) {
    private val prefs = context.getSharedPreferences("gemini_secure", Context.MODE_PRIVATE)
    private val alias = "horivya_gemini_key"

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        return generator.generateKey()
    }

    fun save(value: String) {
        val clean = value.trim().removePrefix("Bearer ").trim().removeSurrounding("\"")
        if (clean.isBlank()) { clear(); return }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        prefs.edit().putString("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP)).putString("data", Base64.encodeToString(cipher.doFinal(clean.toByteArray()), Base64.NO_WRAP)).apply()
    }

    fun read(): String? = runCatching {
        val iv = Base64.decode(prefs.getString("iv", null) ?: return@runCatching null, Base64.NO_WRAP)
        val data = Base64.decode(prefs.getString("data", null) ?: return@runCatching null, Base64.NO_WRAP)
        Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv)) }.doFinal(data).toString(Charsets.UTF_8)
    }.getOrNull()

    fun clear() { prefs.edit().clear().apply() }
}

data class GeminiModel(val name: String, val displayName: String)
sealed interface GeminiResult<out T> { data class Ok<T>(val value: T) : GeminiResult<T>; data class Error(val message: String, val quota: Boolean = false) : GeminiResult<Nothing> }

data class GeminiChatMessage(val role: String, val text: String)
data class GeminiFunctionCall(val name: String, val args: JSONObject)
data class GeminiTurn(val functionCalls: List<GeminiFunctionCall>)

/** Tools are deliberately small: Gemini can request a validated intent, never a SQL query or a database handle. */
object GeminiTools {
    val declarations = JSONArray().apply {
        put(JSONObject().put("name", "create_task").put("description", "Create one task in Horivya after local validation.").put("parameters", JSONObject().put("type", "OBJECT").put("properties", JSONObject().apply {
            put("title", JSONObject().put("type", "STRING")); put("dueDate", JSONObject().put("type", "STRING").put("description", "ISO date, optional")); put("priority", JSONObject().put("type", "INTEGER")); put("estimatedMinutes", JSONObject().put("type", "INTEGER").put("description", "Estimated effort in minutes, optional"))
        }).put("required", JSONArray().put("title"))))
        put(JSONObject().put("name", "complete_task").put("description", "Complete one existing task by its local id.").put("parameters", JSONObject().put("type", "OBJECT").put("properties", JSONObject().put("taskId", JSONObject().put("type", "INTEGER")).put("title", JSONObject().put("type", "STRING")))))
        put(JSONObject().put("name", "add_shopping_item").put("description", "Add an item to an existing shopping list.").put("parameters", JSONObject().put("type", "OBJECT").put("properties", JSONObject().put("listId", JSONObject().put("type", "INTEGER")).put("name", JSONObject().put("type", "STRING")).put("quantity", JSONObject().put("type", "STRING"))).put("required", JSONArray().put("listId").put("name"))))
        put(JSONObject().put("name", "plan_tasks").put("description", "Request a local offline plan preview for open tasks. Gemini does not choose times.").put("parameters", JSONObject().put("type", "OBJECT").put("properties", JSONObject().put("days", JSONObject().put("type", "INTEGER")))))
        put(JSONObject().put("name", "list_routines").put("description", "Read a compact list of routines from Horivya.").put("parameters", JSONObject().put("type", "OBJECT").put("properties", JSONObject())))
        put(JSONObject().put("name", "availability_summary").put("description", "Read a compact local availability summary; never invent times.").put("parameters", JSONObject().put("type", "OBJECT").put("properties", JSONObject())))
        put(JSONObject().put("name", "statistics").put("description", "Read compact local task statistics.").put("parameters", JSONObject().put("type", "OBJECT").put("properties", JSONObject())))
        put(JSONObject().put("name", "gamification_stats").put("description", "Read local points and focus reward statistics.").put("parameters", JSONObject().put("type", "OBJECT").put("properties", JSONObject())))
        put(JSONObject().put("name", "get_task_details").put("description", "Read one task's local duration and schedule.").put("parameters", JSONObject().put("type", "OBJECT").put("properties", JSONObject().put("taskId", JSONObject().put("type", "INTEGER"))).put("required", JSONArray().put("taskId"))))
        put(JSONObject().put("name", "set_task_duration").put("description", "Change one task's estimated effort after user confirmation.").put("parameters", JSONObject().put("type", "OBJECT").put("properties", JSONObject().put("taskId", JSONObject().put("type", "INTEGER")).put("estimatedMinutes", JSONObject().put("type", "INTEGER"))).put("required", JSONArray().put("taskId").put("estimatedMinutes"))))
    }
}

class GeminiGateway(private val secure: GeminiSecureStore) {
    companion object {
        /** TTS, embedding and image models may expose generateContent but cannot hold a chat history. */
        fun isChatCapableModel(value: String): Boolean {
            val id = value.lowercase()
            return id.isNotBlank() && listOf("tts", "embedding", "imagen", "aqa", "robotics", "computer-use", "live").none(id::contains)
        }

        fun preferredModel(models: List<GeminiModel>): GeminiModel? = models
            .filter { isChatCapableModel(it.name) }
            .sortedBy { modelPriority(it.name) }
            .firstOrNull()

        private fun modelPriority(value: String): Int {
            val id = value.lowercase()
            return when {
                "3.5-flash-lite" in id -> 0
                "3.1-flash-lite" in id -> 1
                "3.8-flash" in id -> 2
                "3.6-flash" in id -> 3
                "3-flash" in id -> 4
                "2.5-flash-lite" in id -> 5
                else -> 20
            }
        }
    }

    suspend fun models(): GeminiResult<List<GeminiModel>> = request("GET", "/v1beta/models", parse = { body: String ->
        val list = JSONObject(body).optJSONArray("models") ?: JSONArray()
        buildList {
            for (i in 0 until list.length()) {
                val m = list.getJSONObject(i)
                val methods = m.optJSONArray("supportedGenerationMethods") ?: JSONArray()
                if ((0 until methods.length()).any { methods.optString(it) == "generateContent" }) {
                    val name = normalizeModel(m.optString("name"))
                    if (name.isNotBlank() && isChatCapableModel(name)) add(GeminiModel(name, m.optString("displayName", name)))
                }
            }
        }.sortedBy { modelPriority(it.name) }
    })

    suspend fun test(model: String, language: String): GeminiResult<String> {
        val instruction = if (language == "en") "Reply only: connection successful" else "Responde únicamente: conexión correcta"
        val payload = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", instruction))))).toString()
        val normalized = normalizeModel(model)
        if (normalized.isBlank()) return GeminiResult.Error("INVALID_MODEL")
        return request("POST", "/v1beta/$normalized:generateContent", { body -> JSONObject(body).toString() }, payload)
    }

    suspend fun chat(model: String, language: String, messages: List<GeminiChatMessage>, onText: suspend (String) -> Unit): GeminiResult<GeminiTurn> = withContext(Dispatchers.IO) {
        val apiKey = secure.read() ?: return@withContext GeminiResult.Error("MISSING_KEY")
        runCatching {
            val payload = JSONObject()
                .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt(language)))))
                .put("contents", JSONArray().apply { messages.takeLast(20).forEach { put(JSONObject().put("role", it.role).put("parts", JSONArray().put(JSONObject().put("text", it.text.take(2400))))) } })
                .put("tools", JSONArray().put(JSONObject().put("functionDeclarations", GeminiTools.declarations)))
                .toString()
            val normalized = normalizeModel(model)
            if (normalized.isBlank()) return@withContext GeminiResult.Error("INVALID_MODEL")
            val encodedKey = URLEncoder.encode(apiKey, Charsets.UTF_8.name())
            val connection = (URL("https://generativelanguage.googleapis.com/v1beta/$normalized:streamGenerateContent?alt=sse&key=$encodedKey").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; connectTimeout = 12_000; readTimeout = 45_000; doOutput = true; setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-goog-api-key", apiKey)
                outputStream.use { it.write(payload.toByteArray()) }
            }
            if (connection.responseCode !in 200..299) {
                val code = connection.responseCode
                val detail = connection.errorStream?.bufferedReader()?.use { it.readText() }
                    ?.let { runCatching { JSONObject(it).optJSONObject("error")?.optString("message") }.getOrNull() }
                    .orEmpty()
                throw IOException(
                    listOf(when {
                        code == 429 -> "QUOTA"
                        code == 401 || code == 403 -> "INVALID_KEY"
                        code == 404 -> "INVALID_MODEL"
                        else -> "HTTP_$code"
                    }, detail).filter { it.isNotBlank() }.joinToString("|"),
                )
            }
            val calls = mutableListOf<GeminiFunctionCall>()
            connection.inputStream.bufferedReader().use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    val raw = line.removePrefix("data:").trim()
                    if (raw.isBlank() || raw == "[DONE]") continue
                    val parts = runCatching { JSONObject(raw).optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts") }.getOrNull() ?: continue
                    for (i in 0 until parts.length()) {
                        val part = parts.optJSONObject(i) ?: continue
                        part.optString("text").takeIf { it.isNotEmpty() }?.let { onText(it) }
                        part.optJSONObject("functionCall")?.let { calls += GeminiFunctionCall(it.optString("name"), it.optJSONObject("args") ?: JSONObject()) }
                    }
                }
            }
            GeminiResult.Ok(GeminiTurn(calls))
        }.getOrElse { error -> GeminiResult.Error(error.message ?: "NETWORK", error.message == "QUOTA") }
    }

    private fun normalizeModel(value: String): String {
        val id = value.trim().substringAfterLast('/').removeSuffix(":generateContent").removeSuffix(":streamGenerateContent")
        return id.takeIf { it.matches(Regex("[A-Za-z0-9._-]{3,120}")) }?.let { "models/$it" }.orEmpty()
    }

    private fun systemPrompt(language: String): String = if (language == "en") {
        "You are Horivya AI. Answer in English. Use tools only for requested actions. Never invent times; planning is local. Ask for clarification when an id or list is missing. Sensitive or bulk changes require user confirmation."
    } else {
        "Eres Horivya AI. Responde en español. Usa herramientas solo para acciones solicitadas. Nunca inventes horarios; la planificación es local. Pide aclaraciones si falta un id o lista. Los cambios sensibles o masivos requieren confirmación."
    }

    private suspend fun <T> request(method: String, path: String, parse: (String) -> T, payload: String? = null): GeminiResult<T> = withContext(Dispatchers.IO) {
        val apiKey = secure.read()?.trim()?.takeIf { it.isNotBlank() } ?: return@withContext GeminiResult.Error("MISSING_KEY")
        runCatching {
            val requestPath = if (path.startsWith("/v1beta/models/") && path.contains(":generateContent")) {
                val model = path.substringAfter("/v1beta/").substringBefore(":")
                "/v1beta/${normalizeModel(model)}:generateContent"
            } else path
            val encodedKey = URLEncoder.encode(apiKey, Charsets.UTF_8.name())
            val c = (URL("https://generativelanguage.googleapis.com$requestPath?key=$encodedKey").openConnection() as HttpURLConnection).apply {
                requestMethod = method; connectTimeout = 12_000; readTimeout = 20_000; setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-goog-api-key", apiKey)
                if (payload != null) { doOutput = true; outputStream.use { it.write(payload.toByteArray()) } }
            }
            val stream = if (c.responseCode in 200..299) c.inputStream else c.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (c.responseCode !in 200..299) {
                val detail = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull().orEmpty()
                val code = when {
                    c.responseCode == 429 -> "QUOTA"
                    c.responseCode == 401 || c.responseCode == 403 -> "INVALID_KEY"
                    c.responseCode == 404 -> "INVALID_MODEL"
                    else -> "HTTP_${c.responseCode}"
                }
                throw IOException(listOf(code, detail).filter { it.isNotBlank() }.joinToString("|"))
            }
            GeminiResult.Ok(parse(body))
        }.getOrElse { error ->
            val message = error.message ?: "NETWORK"
            GeminiResult.Error(message, message == "QUOTA")
        }
    }
}
