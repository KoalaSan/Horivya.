package com.horivya.app.ai

import org.junit.Assert.assertTrue
import org.junit.Test

class AiIntentClassifierTest {
    @Test fun `mixed study and shopping dictation keeps both intents`() {
        val result = AiIntentClassifier.analyze("Tengo que estudiar matemáticas, ciencias e inglés y además tengo que ir de compresa por aguacate")
        assertTrue(AiIntentClassifier.Kind.STUDY in result.kinds)
        assertTrue(AiIntentClassifier.Kind.SHOPPING in result.kinds)
        assertTrue(result.shoppingCue)
    }

    @Test fun `mixed household routine calendar and reminder are classified independently`() {
        val result = AiIntentClassifier.analyze("Mañana tengo médico, limpia la habitación, haz la rutina y recuérdame comprar leche")
        assertTrue(AiIntentClassifier.Kind.CALENDAR in result.kinds)
        assertTrue(AiIntentClassifier.Kind.TASK in result.kinds)
        assertTrue(AiIntentClassifier.Kind.ROUTINE in result.kinds)
        assertTrue(AiIntentClassifier.Kind.REMINDER in result.kinds)
        assertTrue(AiIntentClassifier.Kind.SHOPPING in result.kinds)
    }

    @Test fun `english mixed request selects shopping without exact product vocabulary`() {
        val result = AiIntentClassifier.analyze("Study science and then go out for fruit, remind me at six")
        assertTrue(AiIntentClassifier.Kind.STUDY in result.kinds)
        assertTrue(AiIntentClassifier.Kind.SHOPPING in result.kinds)
        assertTrue(AiIntentClassifier.Kind.REMINDER in result.kinds)
    }
}
