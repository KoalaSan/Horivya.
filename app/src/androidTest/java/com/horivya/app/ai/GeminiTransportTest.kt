package com.horivya.app.ai

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.Dispatchers
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/** Fake HTTP connections exercise the real request and parser; these tests never contact Google. */
class GeminiTransportTest {
    private lateinit var secure: GeminiSecureStore
    private var original: String? = null

    @Before fun setup() {
        secure = GeminiSecureStore(ApplicationProvider.getApplicationContext<Context>())
        original = secure.read()
        secure.save("test-only-key")
    }
    @After fun cleanup() { original?.let { secure.save(it) } ?: secure.clear() }

    private open class Connection(private val status: Int, private val body: String) : HttpURLConnection(URL("https://example.invalid")) {
        val sent = ByteArrayOutputStream()
        var closed = false
        override fun connect() {}
        override fun usingProxy() = false
        override fun disconnect() { closed = true }
        override fun getResponseCode() = status
        override fun getOutputStream() = sent
        override fun getInputStream(): java.io.InputStream = ByteArrayInputStream(body.toByteArray())
        override fun getErrorStream() = ByteArrayInputStream(body.toByteArray())
    }

    @Test fun cancellingClosesABlockedStreamPromptly() = runBlocking {
        val started = java.util.concurrent.CountDownLatch(1)
        val disconnected = java.util.concurrent.CountDownLatch(1)
        val connection = object : Connection(200, "") {
            override fun getInputStream(): java.io.InputStream = object : java.io.InputStream() {
                override fun read(): Int {
                    started.countDown()
                    disconnected.await(3, java.util.concurrent.TimeUnit.SECONDS)
                    return -1
                }
            }
            override fun disconnect() { super.disconnect(); disconnected.countDown() }
        }
        val request = launch {
            GeminiGateway(secure) { connection }.chat(GeminiGateway.LITE, "es", listOf(GeminiChatMessage("user", "Hola"))) {}
        }
        assertTrue(withContext(Dispatchers.IO) { started.await(2, java.util.concurrent.TimeUnit.SECONDS) })
        withTimeout(2000) { request.cancelAndJoin() }
        assertTrue(connection.closed)
    }

    @Test fun actualRequestKeepsTheWholeCurrentMessageAndTheKeyOutOfItsBody() = runBlocking {
        val connection = Connection(200, "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Respuesta\"}]},\"finishReason\":\"STOP\"}]}\n\n")
        val gateway = GeminiGateway(secure) { url ->
            assertFalse(url.toString().contains("test-only-key"))
            connection
        }
        val message = "a".repeat(3900) + " y comprar aguacate"
        val result = gateway.chat(GeminiGateway.LITE, "es", listOf(GeminiChatMessage("user", message))) {}
        assertTrue(result is GeminiResult.Ok)
        val sent = connection.sent.toString("UTF-8")
        assertFalse(sent.contains("test-only-key"))
        assertEquals("test-only-key", connection.getRequestProperty("x-goog-api-key"))
        assertEquals("LOW", JSONObject(sent).getJSONObject("generationConfig").getJSONObject("thinkingConfig").getString("thinkingLevel"))
        assertEquals(message, JSONObject(sent).getJSONArray("contents").getJSONObject(0).getJSONArray("parts").getJSONObject(0).getString("text"))
        assertTrue(connection.closed)
    }

    @Test fun httpErrorsAreClassifiedAndConnectionsClosed() = runBlocking {
        for ((status, code) in listOf(400 to "REQUEST", 401 to "INVALID_KEY", 403 to "DENIED", 404 to "INVALID_MODEL", 429 to "QUOTA", 503 to "SERVER")) {
            val connection = Connection(status, """{"error":{"message":"server echoed test-only-key and private data"}}""")
            val result = GeminiGateway(secure) { connection }.chat(GeminiGateway.LITE, "es", listOf(GeminiChatMessage("user", "Hola"))) {}
            assertEquals(GeminiResult.Error(code, status == 429, status), result)
            assertTrue(connection.closed)
        }
    }

    @Test fun malformedResponsesAreProtocolErrorsRatherThanNetworkErrors() = runBlocking {
        val connection = Connection(200, "data: {not JSON}\n\n")
        val result = GeminiGateway(secure) { connection }.chat(GeminiGateway.LITE, "es", listOf(GeminiChatMessage("user", "Hola"))) {}
        assertEquals(GeminiResult.Error("PROTOCOL"), result)
        assertTrue(connection.closed)
    }
}
