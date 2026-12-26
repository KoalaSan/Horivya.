package com.horivya.app.ai

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class AutomaticModelSelectionTest {
    private val lite = GeminiGateway.LITE
    private val flash = "models/gemini-3.6-flash"
    private val catalog = listOf(lite, flash).map { GeminiModel(it, it, setOf("generateContent")) }

    @Test fun onlyRecentVerifiedModelsAreEligible() {
        val now = AutomaticModelSelection.VALID_FOR_MS + 100
        assertNull(AutomaticModelSelection.choose(mapOf(lite to 0L), now))
        assertNull(AutomaticModelSelection.choose(mapOf(lite to 100L), now))
        assertNull(AutomaticModelSelection.choose(mapOf(lite to now + 1), now))
        assertEquals(flash, AutomaticModelSelection.choose(mapOf(lite to 0L, flash to now), now))
        assertEquals(lite, AutomaticModelSelection.choose(mapOf(lite to now, flash to now), now))
        assertNull(AutomaticModelSelection.choose(mapOf("models/gemini-3.5-flash-image" to now), now))
    }

    @Test fun doesNotProbeUnauthorizedOrMissingModels() = runBlocking {
        var probes = 0
        val verified = mutableListOf<String>()
        AutomaticModelSelection.verify(setOf(flash, "models/absent"), catalog, { true }, {},
            { name, _ -> probes++; assertEquals(flash, name); GeminiResult.Ok(name) }, { verified += it })
        assertEquals(2, probes)
        assertEquals(listOf(flash), verified)
    }

    @Test fun textSuccessAloneIsNotToolCompatibility() = runBlocking {
        val verified = mutableListOf<String>()
        val result = AutomaticModelSelection.verify(setOf(lite), catalog, { true }, {},
            { name, tools -> if (tools) GeminiResult.Error("FUNCTION_CALL") else GeminiResult.Ok(name) }, { verified += it })
        assertTrue(verified.isEmpty())
        assertEquals("FUNCTION_CALL", (result.single().second as GeminiResult.Error).message)
    }

    @Test fun localLimitIsRecheckedBetweenBothProbes() = runBlocking {
        var probes = 0
        val result = AutomaticModelSelection.verify(setOf(lite, flash), catalog, { probes < 1 }, {},
            { name, _ -> probes++; GeminiResult.Ok(name) }, { fail("Not fully verified") })
        assertEquals(1, probes)
        assertEquals("LOCAL_LIMIT", (result.last().second as GeminiResult.Error).message)
    }

    @Test fun quotaErrorsStopInsteadOfProbingAnotherModel() = runBlocking {
        var probes = 0
        AutomaticModelSelection.verify(setOf(lite, flash), catalog, { true }, {},
            { _, _ -> probes++; GeminiResult.Error("QUOTA") }, { fail("Quota is not success") })
        assertEquals(1, probes)
        assertFalse(AutomaticModelSelection.invalidatesAccess(GeminiResult.Error("QUOTA")))
    }

    @Test fun serverFailuresCanLeaveAnotherAuthorizedAlternative() = runBlocking {
        val verified = mutableListOf<String>()
        AutomaticModelSelection.verify(setOf(lite, flash), catalog, { true }, {},
            { name, _ -> if (name == lite) GeminiResult.Error("SERVER") else GeminiResult.Ok(name) }, { verified += it })
        assertEquals(listOf(flash), verified)
        assertTrue(AutomaticModelSelection.invalidatesAccess(GeminiResult.Error("SERVER")))
    }

    @Test fun onlyTheFailingModelIsInvalidated() = runBlocking {
        val invalidated = mutableListOf<String>()
        val verified = mutableListOf<String>()
        AutomaticModelSelection.verify(setOf(lite, flash), catalog, { true }, { invalidated += it },
            { name, _ -> if (name == lite) GeminiResult.Error("REQUEST") else GeminiResult.Ok(name) }, { verified += it })
        assertEquals(listOf(lite), invalidated)
        assertEquals(listOf(flash), verified)
        assertTrue(AutomaticModelSelection.invalidatesAccess(GeminiResult.Error("REQUEST")))
        assertTrue(AutomaticModelSelection.invalidatesAccess(GeminiResult.Error("PROTOCOL")))
    }
}
