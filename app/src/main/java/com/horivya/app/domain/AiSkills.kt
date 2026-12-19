package com.horivya.app.domain

import java.text.Normalizer

/**
 * «Habilidades» de Horivya IA (1.0.6): las skills útiles convertidas en
 * habilidades reales dentro de la app. Cada habilidad reutiliza un flujo que
 * ya existe: un prompt especializado que cae en el borrador del chat para
 * revisarlo y enviarlo, la nota de voz, o la pantalla real (resumen de la
 * noche, buscar en todo, rutinas). Nada se duplica y nada se inventa.
 *
 * Lógica pura y testeable: catálogo, activas según preferencias y aviso de
 * tarea parecida (task_management: no duplicar, avisar).
 */
enum class AiSkillAction {
    /** Prompt especializado en el borrador del chat, editable antes de enviar. */
    PROMPT,

    /** Abre la nota de voz; la transcripción se convierte en propuesta confirmable. */
    VOICE_NOTE,

    /** Abre la pantalla real del resumen de la noche. */
    NIGHT_REVIEW,

    /** Abre la pantalla real de buscar en todo. */
    SEARCH,

    /** Abre la pantalla real de rutinas. */
    ROUTINES,
}

enum class AiSkill(val id: String, val action: AiSkillAction) {
    ORGANIZE_DAY("organize_day", AiSkillAction.PROMPT),
    WEEK_REVIEW("week_review", AiSkillAction.PROMPT),
    SMART_SHOPPING("smart_shopping", AiSkillAction.PROMPT),
    STUDY_PLAN("study_plan", AiSkillAction.PROMPT),
    LOW_DAY("low_day", AiSkillAction.PROMPT),
    OVERWHELMED("overwhelmed", AiSkillAction.PROMPT),
    NIGHT_REVIEW("night_review", AiSkillAction.NIGHT_REVIEW),
    ROUTINES("routines", AiSkillAction.ROUTINES),
    VOICE_TO_TASKS("voice_to_tasks", AiSkillAction.VOICE_NOTE),
    SEARCH_ALL("search_all", AiSkillAction.SEARCH),
    ;

    companion object {
        fun byId(id: String): AiSkill? = entries.firstOrNull { it.id == id }
    }
}

object AiSkills {
    /** Todas las habilidades, en el orden en que se ofrecen. */
    val all: List<AiSkill> = AiSkill.entries

    /** Ids desactivados guardados en preferencias como CSV; ignora desconocidos. */
    fun parseDisabled(csv: String): Set<AiSkill> =
        csv.split(',').map(String::trim).mapNotNull(AiSkill::byId).toSet()

    fun serializeDisabled(disabled: Set<AiSkill>): String =
        all.filter { it in disabled }.joinToString(",") { it.id }

    /** Solo las activas se ofrecen en la pantalla de IA. */
    fun active(disabledCsv: String): List<AiSkill> {
        val disabled = parseDisabled(disabledCsv)
        return all.filter { it !in disabled }
    }

    fun isEnabled(skill: AiSkill, disabledCsv: String): Boolean =
        skill !in parseDisabled(disabledCsv)

    /** Nuevo CSV tras activar o desactivar una habilidad. */
    fun withEnabled(disabledCsv: String, skill: AiSkill, enabled: Boolean): String {
        val disabled = parseDisabled(disabledCsv).toMutableSet()
        if (enabled) disabled.remove(skill) else disabled.add(skill)
        return serializeDisabled(disabled)
    }

    /**
     * Guía especializada que acompaña al prompt de la habilidad. Es una
     * instrucción para el modelo, no texto visible: por eso va en inglés y
     * pide responder en el idioma elegido, con datos reales y confirmación.
     */
    fun guidance(skill: AiSkill): String = when (skill) {
        AiSkill.ORGANIZE_DAY ->
            "SKILL organize_day: read today's real tasks first, propose one concrete next action, " +
                "order the rest by time and priority, warn about clashes and propose free slots. " +
                "Never create a task that already exists with a similar title; point it out instead."
        AiSkill.WEEK_REVIEW ->
            "SKILL week_review: review the real week, including weekly goals progress, finished and " +
                "unfinished tasks and routines. End with at most three concrete next actions."
        AiSkill.SMART_SHOPPING ->
            "SKILL smart_shopping: work on the real shopping lists, group by aisle, merge duplicates " +
                "by raising quantity instead of adding twice, and never invent prices or products."
        AiSkill.STUDY_PLAN ->
            "SKILL study_plan: split the subject into short blocks with breaks, place them in real " +
                "free slots without clashes, and present the whole plan for confirmation before saving."
        AiSkill.LOW_DAY ->
            "SKILL low_day: keep only the essential today, propose moving the rest gently, protect " +
                "routines and recurring tasks, and confirm before moving anything. Undo must stay possible."
        AiSkill.OVERWHELMED ->
            "SKILL overwhelmed: calm first, then one single next action. Propose postponing or " +
                "shrinking the rest, protect routines, and confirm before changing anything."
        AiSkill.NIGHT_REVIEW ->
            "SKILL night_review: short review of today with real data and a gentle plan for tomorrow."
        AiSkill.ROUTINES ->
            "SKILL routines: read the real routines before proposing changes; warn before touching a " +
                "recurring routine and separate this occurrence from pausing or deleting the series."
        AiSkill.VOICE_TO_TASKS ->
            "SKILL voice_to_tasks: turn the transcribed note into a confirmable proposal of tasks " +
                "with dates when said, warn about similar existing tasks, and save nothing unconfirmed."
        AiSkill.SEARCH_ALL ->
            "SKILL search_all: search tasks, routines and shopping before answering; cite what was " +
                "actually found and never invent items."
    }

    private val stopWords = setOf(
        "el", "la", "los", "las", "un", "una", "unos", "unas", "de", "del", "a", "al",
        "en", "con", "por", "para", "y", "o", "que", "the", "an", "of", "to", "in",
        "on", "for", "and", "or", "my", "mi", "mis",
    )

    /** Título normalizado: minúsculas, sin acentos ni signos, palabras útiles. */
    fun titleWords(title: String): Set<String> {
        val plain = Normalizer.normalize(title.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
        return plain.split(Regex("[^a-z0-9]+"))
            .filter { it.length > 2 && it !in stopWords }
            .toSet()
    }

    /**
     * ¿Se parecen dos títulos lo bastante como para avisar de posible
     * duplicado? Igualdad tras normalizar, o solape alto de palabras útiles.
     * Conservador: ante la duda, no avisa.
     */
    fun titlesSimilar(first: String, second: String): Boolean {
        val a = titleWords(first)
        val b = titleWords(second)
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true
        val shared = a.intersect(b).size
        val smaller = minOf(a.size, b.size)
        return smaller >= 2 && shared == smaller
    }

    /** Primera tarea existente parecida a [title], o null si no hay ninguna. */
    fun similarExisting(title: String, existingTitles: List<String>): String? =
        existingTitles.firstOrNull { titlesSimilar(title, it) }
}
