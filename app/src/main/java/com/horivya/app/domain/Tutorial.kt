package com.horivya.app.domain

/** What the «Probar» button of a tutorial step opens; NONE means just reading. */
enum class TutorialAction {
    TODAY, QUICK_ADD, AI_EXAMPLE, AI, VOICE, ROUTINES, SHOPPING, FOCUS, SETTINGS, BACKUP,
}

/** One short step of the in-app tutorial. Text lives in string resources, keyed by [id]. */
data class TutorialStep(val id: String, val action: TutorialAction)

/**
 * Interactive tutorial (1.0.9): ten short steps that teach by doing. Pure
 * logic (no Android classes) so progress/navigation is unit-tested; the
 * screen maps each step to its icon, texts and real destination.
 */
object Tutorial {
    val steps: List<TutorialStep> = listOf(
        TutorialStep("today", TutorialAction.TODAY),
        TutorialStep("create", TutorialAction.QUICK_ADD),
        TutorialStep("ai", TutorialAction.AI_EXAMPLE),
        TutorialStep("skills", TutorialAction.AI),
        TutorialStep("voice", TutorialAction.VOICE),
        TutorialStep("routines", TutorialAction.ROUTINES),
        TutorialStep("shopping", TutorialAction.SHOPPING),
        TutorialStep("focus", TutorialAction.FOCUS),
        TutorialStep("style", TutorialAction.SETTINGS),
        TutorialStep("backup", TutorialAction.BACKUP),
    )

    val size: Int get() = steps.size

    fun clamp(index: Int): Int = index.coerceIn(0, steps.lastIndex)

    fun next(index: Int): Int = clamp(index + 1)

    fun previous(index: Int): Int = clamp(index - 1)

    fun isFirst(index: Int): Boolean = clamp(index) == 0

    fun isLast(index: Int): Boolean = clamp(index) == steps.lastIndex

    /** Progress for the bar: first step already counts, last step is full. */
    fun progress(index: Int): Float = (clamp(index) + 1).toFloat() / steps.size
}
