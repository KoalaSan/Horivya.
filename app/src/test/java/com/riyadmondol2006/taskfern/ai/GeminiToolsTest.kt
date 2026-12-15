package com.riyadmondol2006.taskfern.ai

import com.horivya.app.ai.AiActionRequest
import com.horivya.app.ai.GeminiTools
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiToolsTest {
    @Test fun toolDeclarationsAreBoundedToRepositoryActions() {
        val names = (0 until GeminiTools.declarations.length()).map { GeminiTools.declarations.getJSONObject(it).getString("name") }
        assertEquals(setOf("create_task", "complete_task", "add_shopping_item", "plan_tasks"), names.toSet())
        assertTrue(names.none { it.contains("sql", ignoreCase = true) })
    }

    @Test fun mutationsRequireConfirmation() {
        assertTrue(AiActionRequest("create_task", JSONObject()).sensitive)
        assertTrue(AiActionRequest("complete_task", JSONObject()).sensitive)
        assertTrue(AiActionRequest("add_shopping_item", JSONObject()).sensitive)
        assertTrue(AiActionRequest("plan_tasks", JSONObject()).sensitive)
    }
}
