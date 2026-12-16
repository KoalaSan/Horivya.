package com.horivya.app.ai

import org.json.JSONArray
import org.json.JSONObject

/** Shared decoder for JSON responses and SSE packets. Only candidate zero can execute tools. */
internal class GeminiResponseDecoder {
    private val parts = JSONArray()
    private val calls = mutableListOf<GeminiFunctionCall>()
    private val text = StringBuilder()
    private var finish = ""
    private var feedback = ""
    private var tokens: Int? = null
    private var candidates = 0
    private var failure: GeminiResult.Error? = null

    fun accept(packet: JSONObject): String {
        packet.optJSONObject("error")?.let {
            val status = it.optInt("code")
            // Classify server messages but never retain arbitrary server text or credentials.
            val code = GeminiGateway.errorCode(status, it.optString("message"))
            failure = GeminiResult.Error(code, status == 429, status)
        }
        packet.optJSONObject("usageMetadata")?.let {
            if (it.has("totalTokenCount")) tokens = it.getInt("totalTokenCount")
        }
        packet.optJSONObject("promptFeedback")?.let { feedback = it.optString("blockReason") }
        val options = packet.optJSONArray("candidates") ?: return ""
        val delta = StringBuilder()
        for (i in 0 until options.length()) {
            val candidate = options.getJSONObject(i)
            if (candidate.optInt("index", i) != 0) continue
            candidates++
            if (candidate.has("finishReason")) finish = candidate.getString("finishReason")
            val content = candidate.optJSONObject("content")?.optJSONArray("parts") ?: continue
            for (p in 0 until content.length()) {
                val part = content.getJSONObject(p)
                // Preserve opaque thought signatures and call IDs exactly for the next round.
                parts.put(part)
                if (!part.optBoolean("thought")) {
                    val chunk = part.optString("text")
                    text.append(chunk)
                    delta.append(chunk)
                }
                part.optJSONObject("functionCall")?.let { call ->
                    calls += GeminiFunctionCall(call.getString("name"), call.optJSONObject("args") ?: JSONObject(),
                        call.optString("id").takeIf { it.isNotBlank() })
                }
            }
        }
        return delta.toString()
    }

    fun result(): GeminiResult<GeminiTurn> {
        failure?.let { return it }
        if (feedback.isNotBlank() && feedback != "BLOCK_REASON_UNSPECIFIED" || finish in setOf(
                "SAFETY", "RECITATION", "BLOCKLIST", "PROHIBITED_CONTENT", "SPII", "IMAGE_SAFETY")) {
            return GeminiResult.Error("BLOCKED")
        }
        // A truncated function call must never be executed, even if its JSON happens to parse.
        if (finish in setOf("MAX_TOKENS", "MALFORMED_FUNCTION_CALL", "UNEXPECTED_TOOL_CALL", "OTHER")) {
            return GeminiResult.Error("INCOMPLETE")
        }
        if (calls.isEmpty() && text.isBlank()) return GeminiResult.Error(if (candidates == 0) "EMPTY" else "EMPTY_TEXT")
        return GeminiResult.Ok(GeminiTurn(calls, parts, tokens, text.toString(), finish, candidates, feedback))
    }
}
