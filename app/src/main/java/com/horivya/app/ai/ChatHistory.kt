package com.horivya.app.ai

/** Gemini requires alternating user/model turns. Persisted errors are filtered out of context,
 * which can leave two user messages adjacent and make every later request fail with HTTP 400. */
object ChatHistory {
    /** Keeps the most recent strictly alternating suffix that ends with a model turn,
     * so the caller can safely append one user turn. */
    fun alternateForNextUser(messages: List<GeminiChatMessage>): List<GeminiChatMessage> {
        val suffix = mutableListOf<GeminiChatMessage>()
        var expected = "model"
        for (message in messages.asReversed()) {
            if (message.text.isNotBlank() && message.role == expected) {
                suffix += message
                expected = if (expected == "model") "user" else "model"
            }
        }
        return suffix.asReversed()
    }
}
