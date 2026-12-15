package com.horivya.app.ai

import android.content.Context
import com.horivya.app.R
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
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
            put("title", JSONObject().put("type", "STRING")); put("dueDate", JSONObject().put("type", "STRING").put("description", "ISO date, optional")); put("startTime", JSONObject().put("type", "STRING").put("description", "24-hour HH:mm start time, optional")); put("endTime", JSONObject().put("type", "STRING").put("description", "24-hour HH:mm end time, optional")); put("priority", JSONObject().put("type", "INTEGER")); put("estimatedMinutes", JSONObject().put("type", "INTEGER").put("description", "Estimated effort in minutes, optional; infer from startTime/endTime when present"))
        }).put("required", JSONArray().put("title"))))
        put(JSONObject().put("name", "complete_task").put("description", "Complete one existing task by its local id.").put("parameters", JSONObject().put("type", "OBJECT").put("properties", JSONObject().put("taskId", JSONObject().put("type", "INTEGER")).put("title", JSONObject().put("type", "STRING")))))
        put(JSONObject().put("name", "add_shopping_item").put("description", "Add an item to an existing shopping list.").put("parameters", JSONObject().put("type", "OBJECT").put("properties", JSONObject().put("listId", JSONObject().put("type", "INTEGER")).put("name", JSONObject().put("type", "STRING")).put("quantity", JSONObject().put("type", "STRING"))).put("required", JSONArray().put("listId").put("name"))))
        put(JSONObject().put("name", "plan_tasks").put("description", "Request a local offline plan preview for open tasks. Gemini does not choose times.").put("parameters", JSONObject().put("type", "OBJECT").put("properties", JSONObject().put("days", JSONObject().put("type", "INTEGER")))))
        put(JSONObject().put("name", "list_routines").put("description", "Read a compact list of routines from Horivya."))
        put(JSONObject().put("name", "availability_summary").put("description", "Read a compact local availability summary; never invent times."))
        put(JSONObject().put("name", "statistics").put("description", "Read compact local task statistics."))
        put(JSONObject().put("name", "gamification_stats").put("description", "Read local points and focus reward statistics."))
        put(JSONObject().put("name", "get_task_details").put("description", "Read one task's local duration and schedule.").put("parameters", JSONObject().put("type", "OBJECT").put("properties", JSONObject().put("taskId", JSONObject().put("type", "INTEGER"))).put("required", JSONArray().put("taskId"))))
        put(JSONObject().put("name", "set_task_duration").put("description", "Change one task's estimated effort after user confirmation.").put("parameters", JSONObject().put("type", "OBJECT").put("properties", JSONObject().put("taskId", JSONObject().put("type", "INTEGER")).put("estimatedMinutes", JSONObject().put("type", "INTEGER"))).put("required", JSONArray().put("taskId").put("estimatedMinutes"))))
    }
}

class GeminiGateway(private val secure: GeminiSecureStore) {
    companion object {
        /** TTS, embedding and image models may expose generateContent but cannot hold a chat history. */
        fun isChatCapableModel(value: String): Boolean {
            val id = value.trim().removePrefix("models/")
            return Regex("""gemini-(?:[0-9]+(?:[.][0-9]+)?-)?(?:flash(?:-lite)?|pro)(?:-latest|-preview|-00[0-9])?""").matches(id)
        }

        const val LITE = "models/gemini-3.5-flash-lite"

        fun errorCode(status: Int, detail: String): String = when {
            status == 429 -> "QUOTA"
            status == 402 || detail.contains("free tier is not available", true) -> "TIER"
            status == 401 || detail.contains("API_KEY_INVALID", true) || detail.contains("API key not valid", true) -> "INVALID_KEY"
            status == 403 -> "DENIED"
            status == 404 || detail.contains("Multiturn chat", true) -> "INVALID_MODEL"
            status == 400 -> "REQUEST"
            else -> "NETWORK"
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

    suspend fun models(): GeminiResult<List<GeminiModel>> {
        val catalog = linkedMapOf<String, GeminiModel>()
        val seen = mutableSetOf<String>()
        var token = ""
        do {
            val suffix = if (token.isEmpty()) "" else "&pageToken=" + java.net.URLEncoder.encode(token, "UTF-8")
            when (val page = request("GET", "/v1beta/models?pageSize=100$suffix", parse = ::JSONObject)) {
                is GeminiResult.Error -> return page
                is GeminiResult.Ok -> {
                    val models = page.value.optJSONArray("models") ?: JSONArray()
                    for (i in 0 until models.length()) {
                        val entry = models.getJSONObject(i)
                        val methods = entry.optJSONArray("supportedGenerationMethods") ?: continue
                        val name = normalizeModel(entry.optString("name"))
                        if (isChatCapableModel(name) && (0 until methods.length()).any { methods.optString(it) == "generateContent" }) {
                            catalog[name] = GeminiModel(name, entry.optString("displayName", name))
                        }
                    }
                    token = page.value.optString("nextPageToken")
                }
            }
            if (token.isNotEmpty() && (!seen.add(token) || seen.size > 20)) return GeminiResult.Error("REQUEST")
        } while (token.isNotEmpty())
        return GeminiResult.Ok(catalog.values.sortedBy { modelPriority(it.name) })
    }

    suspend fun test(model: String, language: String): GeminiResult<String> {
        val instruction = if (language == "en") "Reply only: connection successful" else "Responde únicamente: conexión correcta"
        var received = false
        val probe = listOf(GeminiChatMessage("user", "Hola"), GeminiChatMessage("model", "Hola"), GeminiChatMessage("user", instruction))
        return when (val result = chat(model, language, probe) { if (it.isNotBlank()) received = true }) {
            is GeminiResult.Error -> result
            is GeminiResult.Ok -> if (received && result.value.functionCalls.isEmpty()) GeminiResult.Ok(model) else GeminiResult.Error("EMPTY")
        }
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
            if (!isChatCapableModel(normalized)) return@withContext GeminiResult.Error("INVALID_MODEL")
            val connection = (URL("https://generativelanguage.googleapis.com/v1beta/$normalized:streamGenerateContent?alt=sse").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; connectTimeout = 12_000; readTimeout = 45_000; doOutput = true; setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-goog-api-key", apiKey)
                outputStream.use { it.write(payload.toByteArray()) }
            }
            if (connection.responseCode !in 200..299) {
                val code = connection.responseCode
                val detail = connection.errorStream?.bufferedReader()?.use { it.readText() }
                    ?.let { runCatching { JSONObject(it).optJSONObject("error")?.optString("message") }.getOrNull() }
                    .orEmpty()
                val reason = errorCode(code, detail)
                return@withContext GeminiResult.Error(reason, reason == "QUOTA")
            }
            var received = false
            val calls = mutableListOf<GeminiFunctionCall>()
            connection.inputStream.bufferedReader().use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    val raw = line.removePrefix("data:").trim()
                    if (raw.isBlank() || raw == "[DONE]") continue
                    val parts = runCatching { JSONObject(raw).optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts") }.getOrNull() ?: continue
                    for (i in 0 until parts.length()) {
                        val part = parts.optJSONObject(i) ?: continue
                        if (!part.optBoolean("thought")) part.optString("text").takeIf { it.isNotEmpty() }?.let { if (it.isNotBlank()) received = true; onText(it) }
                        part.optJSONObject("functionCall")?.let { calls += GeminiFunctionCall(it.optString("name"), it.optJSONObject("args") ?: JSONObject()) }
                    }
                }
            }
            if (!received && calls.isEmpty()) GeminiResult.Error("EMPTY") else GeminiResult.Ok(GeminiTurn(calls))
        }.getOrElse { error ->
            if (error is kotlinx.coroutines.CancellationException) throw error
            GeminiResult.Error("NETWORK")
        }
    }

    private fun normalizeModel(value: String): String {
        val id = value.trim().substringAfterLast('/').removeSuffix(":generateContent").removeSuffix(":streamGenerateContent")
        return id.takeIf { it.matches(Regex("[A-Za-z0-9._-]{3,120}")) }?.let { "models/$it" }.orEmpty()
    }

    private fun systemPrompt(language: String): String = if (language == "en") {
        "You are Horivya AI. Today is ${LocalDate.now()}. Answer in English. Use ISO dates based on today's date, never an old example. Use tools only for requested actions. Never invent times; planning is local. Ask for clarification when an id or list is missing. Sensitive or bulk changes require user confirmation."
    } else {
        "Eres Horivya AI. Hoy es ${LocalDate.now()}. Responde en español. Usa fechas ISO basadas en hoy, nunca un ejemplo antiguo. Usa herramientas solo para acciones solicitadas. Nunca inventes horarios; la planificación es local. Pide aclaraciones si falta un id o lista. Los cambios sensibles o masivos requieren confirmación."
    }

    private suspend fun <T> request(method: String, path: String, parse: (String) -> T, payload: String? = null): GeminiResult<T> = withContext(Dispatchers.IO) {
        val apiKey = secure.read()?.trim()?.takeIf { it.isNotBlank() } ?: return@withContext GeminiResult.Error("MISSING_KEY")
        runCatching {
            val requestPath = path
            val c = (URL("https://generativelanguage.googleapis.com$requestPath").openConnection() as HttpURLConnection).apply {
                requestMethod = method; connectTimeout = 12_000; readTimeout = 20_000; setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-goog-api-key", apiKey)
                if (payload != null) { doOutput = true; outputStream.use { it.write(payload.toByteArray()) } }
            }
            val stream = if (c.responseCode in 200..299) c.inputStream else c.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (c.responseCode !in 200..299) {
                val detail = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull().orEmpty()
                val code = errorCode(c.responseCode, detail)
                return@withContext GeminiResult.Error(code, code == "QUOTA")
            }
            GeminiResult.Ok(parse(body))
        }.getOrElse { error ->
            if (error is kotlinx.coroutines.CancellationException) throw error
            GeminiResult.Error("NETWORK")
        }
    }
}

fun GeminiResult.Error.localized(context: Context): String = context.getString(when (message) {
    "QUOTA" -> R.string.ai_quota
    "INVALID_KEY" -> R.string.ai_invalid_key
    "INVALID_MODEL" -> R.string.ai_invalid_model
    "MISSING_KEY" -> R.string.ai_missing_key
    "TIER" -> R.string.ai_tier
    "DENIED" -> R.string.ai_denied
    "REQUEST" -> R.string.ai_request
    "EMPTY" -> R.string.ai_empty_response
    else -> R.string.ai_connection_error
})
