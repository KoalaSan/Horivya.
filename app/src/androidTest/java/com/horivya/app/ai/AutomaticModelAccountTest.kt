package com.horivya.app.ai

import android.content.Context
import android.content.ContextWrapper
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test

class AutomaticModelAccountTest {
    @Test fun authorizationAndValidationBelongToTheKey() {
        val context = object : ContextWrapper(ApplicationProvider.getApplicationContext<Context>()) {
            override fun getSharedPreferences(name: String, mode: Int) = super.getSharedPreferences("auto_model_test_$name", mode)
        }
        val secure = GeminiSecureStore(context)
        val model = GeminiGateway.LITE
        try {
            secure.clear()
            secure.save("fake-test-key-one")
            secure.authorizeAutomaticModel(model, true)
            secure.verifyAutomaticModel(model)
            assertEquals(model, secure.automaticModel())
            secure.save("fake-test-key-one")
            assertEquals(model, secure.automaticModel())
            secure.save("fake-test-key-two")
            assertTrue(secure.automaticModels().isEmpty())
            assertNull(secure.automaticModel())
        } finally { secure.clear() }
    }
}
