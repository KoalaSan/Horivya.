package com.horivya.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiSkillsTest {

    @Test
    fun `catalogue has the ten skills with unique ids`() {
        assertEquals(10, AiSkills.all.size)
        assertEquals(10, AiSkills.all.map { it.id }.toSet().size)
        assertEquals(AiSkill.ORGANIZE_DAY, AiSkill.byId("organize_day"))
        assertNull(AiSkill.byId("no_existe"))
    }

    @Test
    fun `local skills open real screens instead of prompts`() {
        assertEquals(AiSkillAction.NIGHT_REVIEW, AiSkill.NIGHT_REVIEW.action)
        assertEquals(AiSkillAction.SEARCH, AiSkill.SEARCH_ALL.action)
        assertEquals(AiSkillAction.ROUTINES, AiSkill.ROUTINES.action)
        assertEquals(AiSkillAction.VOICE_NOTE, AiSkill.VOICE_TO_TASKS.action)
    }

    @Test
    fun `empty disabled csv means every skill is active`() {
        assertEquals(AiSkills.all, AiSkills.active(""))
        assertTrue(AiSkills.all.all { AiSkills.isEnabled(it, "") })
    }

    @Test
    fun `disabled skills are not offered and unknown ids are ignored`() {
        val active = AiSkills.active("low_day, inventada ,search_all")
        assertFalse(AiSkill.LOW_DAY in active)
        assertFalse(AiSkill.SEARCH_ALL in active)
        assertEquals(8, active.size)
        assertFalse(AiSkills.isEnabled(AiSkill.LOW_DAY, "low_day"))
    }

    @Test
    fun `toggling a skill round-trips through the csv`() {
        val off = AiSkills.withEnabled("", AiSkill.STUDY_PLAN, enabled = false)
        assertEquals("study_plan", off)
        assertFalse(AiSkill.STUDY_PLAN in AiSkills.active(off))
        val on = AiSkills.withEnabled(off, AiSkill.STUDY_PLAN, enabled = true)
        assertEquals("", on)
        assertEquals(AiSkills.all, AiSkills.active(on))
    }

    @Test
    fun `disabling everything leaves an honest empty list`() {
        val allOff = AiSkills.serializeDisabled(AiSkills.all.toSet())
        assertTrue(AiSkills.active(allOff).isEmpty())
    }

    @Test
    fun `every skill has specialised guidance`() {
        AiSkills.all.forEach { skill ->
            val guidance = AiSkills.guidance(skill)
            assertTrue(guidance.contains(skill.id))
            assertTrue(guidance.length > 40)
        }
    }

    @Test
    fun `similar titles warn instead of duplicating`() {
        assertTrue(AiSkills.titlesSimilar("Limpiar la casa", "limpiar casa"))
        assertTrue(AiSkills.titlesSimilar("Comprar pan integral", "Comprar pan"))
        assertTrue(AiSkills.titlesSimilar("Revisión del coche", "revision coche"))
        assertFalse(AiSkills.titlesSimilar("Comprar pan", "Llamar al dentista"))
        assertFalse(AiSkills.titlesSimilar("Pan", "Comprar pan integral"))
        assertFalse(AiSkills.titlesSimilar("", "Limpiar la casa"))
    }

    @Test
    fun `similar existing returns the first match or null`() {
        val existing = listOf("Llamar al dentista", "Limpiar la casa")
        assertEquals("Limpiar la casa", AiSkills.similarExisting("limpiar casa", existing))
        assertNull(AiSkills.similarExisting("Estudiar historia", existing))
    }
}
