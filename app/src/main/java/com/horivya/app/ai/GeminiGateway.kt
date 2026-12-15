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
        if (value.isBlank()) { clear(); return }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        prefs.edit().putString("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP)).putString("data", Base64.encodeToString(cipher.doFinal(value.toByteArray()), Base64.NO_WRAP)).apply()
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

class GeminiGateway(private val secure: GeminiSecureStore) {
    suspend fun models(): GeminiResult<List<GeminiModel>> = request("GET", "/v1beta/models", parse = { body: String ->
        val list = JSONObject(body).optJSONArray("models") ?: JSONArray()
        buildList { for (i in 0 until list.length()) { val m = list.getJSONObject(i); val methods = m.optJSONArray("supportedGenerationMethods") ?: JSONArray(); if ((0 until methods.length()).any { methods.optString(it) == "generateContent" }) add(GeminiModel(m.optString("name"), m.optString("displayName", m.optString("name")))) } }
    })

    suspend fun test(model: String, language: String): GeminiResult<String> {
        val instruction = if (language == "en") "Reply only: connection successful" else "Responde únicamente: conexión correcta"
        val payload = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", instruction))))).toString()
        return request("POST", "/v1beta/$model:generateContent", { body -> JSONObject(body).toString() }, payload)
    }

    private suspend fun <T> request(method: String, path: String, parse: (String) -> T, payload: String? = null): GeminiResult<T> = withContext(Dispatchers.IO) {
        val apiKey = secure.read() ?: return@withContext GeminiResult.Error("Falta la API key")
        runCatching {
            val c = (URL("https://generativelanguage.googleapis.com$path?key=$apiKey").openConnection() as HttpURLConnection).apply {
                requestMethod = method; connectTimeout = 12_000; readTimeout = 20_000; setRequestProperty("Content-Type", "application/json")
                if (payload != null) { doOutput = true; outputStream.use { it.write(payload.toByteArray()) } }
            }
            val stream = if (c.responseCode in 200..299) c.inputStream else c.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (c.responseCode !in 200..299) throw IOException(if (c.responseCode == 429) "Cuota o límite temporal agotado" else "Gemini respondió HTTP ${c.responseCode}")
            GeminiResult.Ok(parse(body))
        }.getOrElse { error -> GeminiResult.Error(error.message ?: "No se pudo conectar", error.message?.contains("Cuota", true) == true || error.message?.contains("429") == true) }
    }
}
