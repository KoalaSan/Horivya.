package com.horivya.app.ai

import com.horivya.app.data.prefs.Settings
import org.junit.Assert.*
import org.junit.Test

class AiPrivacyPolicyTest {
    @Test fun disablingMemoryOverridesTheShareSwitch() {
        assertFalse(Settings(aiMemoryEnabled = false, aiSendMemory = true).sharesAiMemory)
        assertFalse(Settings(aiMemoryEnabled = true, aiSendMemory = false).sharesAiMemory)
        assertFalse(Settings(aiMemoryEnabled = false, aiSendMemory = false).sharesAiMemory)
        assertTrue(Settings(aiMemoryEnabled = true, aiSendMemory = true).sharesAiMemory)
    }
}
