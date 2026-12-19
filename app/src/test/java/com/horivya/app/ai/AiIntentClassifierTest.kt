package com.horivya.app.ai

import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class AiIntentClassifierTest {
    @Test fun scheduledPurchasesAndListUpdatesAreDifferentIntents() {
        assertTrue(AiIntentClassifier.analyze("Mañana comprar frutas y estudiar inglés").requiresShoppingErrand)
        assertTrue(AiIntentClassifier.analyze("Tomorrow buy groceries and study science").requiresShoppingErrand)
        assertTrue(AiIntentClassifier.analyze("Tomorrow buy avocado and study English").requiresShoppingErrand)
        assertTrue(AiIntentClassifier.analyze("Estudiar y después ir de compresa por fruta").requiresShoppingErrand)
        assertFalse(AiIntentClassifier.analyze("Mañana estudiar y añade fruta a la lista").requiresShoppingErrand)
        assertFalse(AiIntentClassifier.analyze("Study tomorrow and add fruit to my shopping list").requiresShoppingErrand)
        assertTrue(AiIntentClassifier.isShoppingActivity("Ir al supermercado"))
        assertTrue(AiIntentClassifier.isShoppingActivity("Buy groceries"))
        assertFalse(AiIntentClassifier.isShoppingActivity("Aguacate"))
        assertFalse(AiIntentClassifier.isShoppingActivity("Estudiar inglés"))
    }
    @Test fun `going to study is not a shopping errand`() {
        assertFalse(AiIntentClassifier.Kind.SHOPPING in AiIntentClassifier.analyze("Mañana voy a estudiar matemáticas").kinds)
        assertFalse(AiIntentClassifier.Kind.SHOPPING in AiIntentClassifier.analyze("Tomorrow I am going to study biology").kinds)
        assertFalse(AiIntentClassifier.Kind.SHOPPING in AiIntentClassifier.analyze("Voy a limpiar la cocina y estudiar inglés").kinds)
        assertTrue(AiIntentClassifier.Kind.SHOPPING in AiIntentClassifier.analyze("Salir a la tienda").kinds)
        assertTrue(AiIntentClassifier.Kind.SHOPPING in AiIntentClassifier.analyze("Go to the store").kinds)
        assertTrue(AiIntentClassifier.Kind.SHOPPING in AiIntentClassifier.analyze("Estudiar y después ir de compresa por fruta").kinds)
        assertTrue(AiIntentClassifier.Kind.SHOPPING in AiIntentClassifier.analyze("Study science and then go out for fruit").kinds)
    }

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

    @Test fun `mandatory five needs keep shopping and study coverage`() {
        val text = "Mañana tengo que comprar aguacate, queso y pan y tengo que estudiar inglés y matemáticas"
        val result = AiIntentClassifier.analyze(text)
        assertTrue(AiIntentClassifier.Kind.SHOPPING in result.kinds)
        assertTrue(AiIntentClassifier.Kind.STUDY in result.kinds)
        val tools = ToolRegistry.relevant(text).map { it.name }.toSet()
        assertTrue("create_tasks" in tools)
        assertTrue("list_shopping_lists" in tools)
        assertTrue("add_shopping_item" in tools)
    }

    @Test fun `explicit clock time hint keeps timed items out of batches in both languages`() {
        val english = AiIntentClassifier.analyze("Tomorrow study biology and remind me at six to call Ana")
        assertTrue(english.systemHint("en").contains("create_task"))
        val spanish = AiIntentClassifier.analyze("Mañana estudiar biología y recuérdame a las seis llamar a Ana")
        assertTrue(spanish.systemHint("es").contains("create_task"))
        val untimed = AiIntentClassifier.analyze("Mañana estudiar inglés")
        assertFalse(untimed.systemHint("es").contains("startTime"))
    }

    @Test fun `long organized day keeps every activity category`() {
        val text = "Pasado mañana tengo dentista de 10 a 11. Organiza el día con estudiar química (45 min), " +
            "limpiar la cocina (30 min), hacer rutina de estiramientos y salir a comprar piña."
        val result = AiIntentClassifier.analyze(text)
        assertTrue(AiIntentClassifier.Kind.STUDY in result.kinds)
        assertTrue(AiIntentClassifier.Kind.TASK in result.kinds)
        assertTrue(AiIntentClassifier.Kind.ROUTINE in result.kinds)
        assertTrue(AiIntentClassifier.Kind.SHOPPING in result.kinds)
        assertTrue(result.requiresShoppingErrand)
    }
}
