package com.horivya.app.ai

import org.junit.Assert.assertEquals
import org.junit.Test

class ChatHistoryTest {
    @Test fun dropsTrailingUserWhoseErrorReplyWasFilteredOut() {
        val history = listOf(
            GeminiChatMessage("user", "first"),
            GeminiChatMessage("model", "reply"),
            GeminiChatMessage("user", "failed turn"),
        )
        assertEquals(
            listOf(GeminiChatMessage("user", "first"), GeminiChatMessage("model", "reply")),
            ChatHistory.alternateForNextUser(history),
        )
    }

    @Test fun recoversRecentAlternatingTurnsAfterAnEarlierFailedTurn() {
        val history = listOf(
            GeminiChatMessage("user", "failed"),
            GeminiChatMessage("user", "second"),
            GeminiChatMessage("model", "second reply"),
            GeminiChatMessage("user", "third"),
            GeminiChatMessage("model", "third reply"),
        )
        assertEquals(
            listOf(
                GeminiChatMessage("user", "second"),
                GeminiChatMessage("model", "second reply"),
                GeminiChatMessage("user", "third"),
                GeminiChatMessage("model", "third reply"),
            ),
            ChatHistory.alternateForNextUser(history),
        )
    }

    @Test fun blankAndOutOfOrderTurnsAreIgnored() {
        assertEquals(
            listOf(GeminiChatMessage("model", "orphan")),
            ChatHistory.alternateForNextUser(listOf(GeminiChatMessage("user", "  "), GeminiChatMessage("model", "orphan"))),
        )
    }
}
