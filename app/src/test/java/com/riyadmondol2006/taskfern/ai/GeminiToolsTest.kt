package com.riyadmondol2006.taskfern.ai

import com.horivya.app.ai.AiActionRequest
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiToolsTest {
    @Test fun mutationsRequireConfirmation() {
        assertTrue(AiActionRequest("create_task", JSONObject()).sensitive)
        assertTrue(AiActionRequest("complete_task", JSONObject()).sensitive)
        assertTrue(AiActionRequest("add_shopping_item", JSONObject()).sensitive)
        assertTrue(AiActionRequest("plan_tasks", JSONObject()).sensitive)
    }
}
