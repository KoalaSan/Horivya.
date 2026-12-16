package com.horivya.app.ai

import java.io.BufferedReader
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONObject

/** SSE uses blank-line event boundaries; a JSON event may span several data lines. */
internal suspend fun readGeminiResponse(reader: BufferedReader, onText: suspend (String) -> Unit): GeminiResult<GeminiTurn> {
    val decoder = GeminiResponseDecoder()
    val event = StringBuilder()
    var size = 0
    suspend fun flush() {
        val raw = event.toString().trim()
        event.setLength(0)
        if (raw.isNotEmpty() && raw != "[DONE]") {
            val delta = decoder.accept(JSONObject(raw))
            if (delta.isNotEmpty()) onText(delta)
        }
    }
    while (true) {
        currentCoroutineContext().ensureActive()
        val line = reader.readLine() ?: break
        size += line.length
        if (size > 524288) return GeminiResult.Error("PROTOCOL")
        when {
            line.isBlank() -> flush()
            line.startsWith("data:") -> {
                if (event.isNotEmpty()) event.append('\n')
                event.append(line.substring(5).trimStart())
            }
            // Some gateways return an ordinary JSON body even for a streaming request.
            line.trimStart().startsWith("{") && event.isEmpty() -> {
                event.append(line)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val next = reader.readLine() ?: break
                    size += next.length
                    if (size > 524288) return GeminiResult.Error("PROTOCOL")
                    event.append('\n').append(next)
                }
                flush()
                return decoder.result()
            }
        }
    }
    flush()
    return decoder.result()
}
