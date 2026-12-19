package com.horivya.app.ai

import java.text.Normalizer
import java.util.Locale

/**
 * Small, deterministic intent signal used to select tools before Gemini is called.
 * It is deliberately a hint, not a second language model: Gemini still extracts
 * the entities and the local executors remain the source of truth.
 */
internal object AiIntentClassifier {
    enum class Kind { STUDY, SHOPPING, TASK, CALENDAR, ROUTINE, REMINDER }

    data class Analysis(
        val kinds: Set<Kind>,
        val shoppingCue: Boolean,
        val currentTurn: String
    ) {
        /** A dated purchase/journey is a scheduled activity, unlike adding products to a list. */
        val requiresShoppingErrand: Boolean get() {
            val text = normalize(currentTurn)
            val listOnly = Regex("\\b(?:anade|agrega|apunta|pon|add|append|put)\\b.{0,100}\\b(?:lista|list)\\b").containsMatchIn(text)
            val journey = Regex("\\b(?:ir|voy|vamos|salir|pasar|go|going|head)\\b.{0,30}\\b(?:compr\\w*|supermerc\\w*|tienda|shop\\w*|grocer\\w*|store|por|for)\\b").containsMatchIn(text)
            val scheduling = Kind.STUDY in kinds || Kind.TASK in kinds ||
                RequestedSchedule.expectedDate(currentTurn, java.time.LocalDate.now()) != null
            return shoppingCue && (journey || !listOnly && scheduling && isShoppingActivity(currentTurn))
        }

        fun systemHint(language: String): String {
            val timed = if (!RequestedSchedule.hasExplicitTime(currentTurn)) "" else if (language == "en") {
                " The user stated a clock time: keep that new activity or reminder in a separate create_task with its startTime, not inside create_tasks."
            } else {
                " El usuario dio una hora concreta: conserva esa actividad o recordatorio en un create_task independiente con su startTime, no dentro de create_tasks."
            }
            if (kinds.isEmpty()) return timed
            val names = kinds.joinToString(", ") { it.name.lowercase(Locale.ROOT) }
            return if (language == "en") {
                "\nLOCAL INTENT COVERAGE HINT: the current turn contains these independent intent categories: $names. " +
                    "Keep a coverage ledger and resolve every category before presenting the final answer. " +
                    "A shopping/errand cue means: include the errand in the local schedule when the user asks to organize activities, " +
                    "and propose adding the named product to a local shopping list; never silently drop either part." + timed
            } else {
                "\nPISTA LOCAL DE COBERTURA: el turno actual contiene estas categorías independientes: $names. " +
                    "Mantén una lista de cobertura y resuelve cada categoría antes de responder. " +
                    "Una señal de compra/recado significa: incluye el recado en la planificación local cuando el usuario pide organizar actividades " +
                    "y propone añadir el producto mencionado a una lista de compra; nunca omitas ninguna de las dos partes." + timed
            }
        }
    }

    fun analyze(text: String): Analysis {
        val normalized = normalize(text)
        val kinds = linkedSetOf<Kind>()
        val study = hasAny(normalized, "estudi", "deber", "matematic", "cienci", "ingles", "exam", "homework", "study")
        val shopping = hasShoppingCue(normalized)
        if (study) kinds += Kind.STUDY
        if (shopping) kinds += Kind.SHOPPING
        if (hasAny(normalized, "tarea", "pendiente", "task", "organiza", "planifica", "limpia", "limpiar", "clean", "household")) kinds += Kind.TASK
        if (hasAny(normalized, "cita", "calendario", "agenda", "evento", "medic", "doctor", "appointment", "calendar")) kinds += Kind.CALENDAR
        if (hasAny(normalized, "rutina", "habito", "habit", "routine")) kinds += Kind.ROUTINE
        if (hasAny(normalized, "recuerda", "recordatorio", "reminder", "remind", "notifica", "avisame")) kinds += Kind.REMINDER
        return Analysis(kinds, shopping, text)
    }

    /** Classify the activity title, not a product name, without executing model-supplied code. */
    fun isShoppingActivity(title: String): Boolean = Regex(
        "\\b(?:compra(?:r|s|ndo)?|compro|supermerc\\w*|tienda|mercado|buy(?:ing)?|purchas(?:e|ing)|shop(?:ping)?|grocer\\w*|supermarket|market|store)\\b"
    ).containsMatchIn(normalize(title))

    private fun hasShoppingCue(text: String): Boolean {
        if (hasAny(text, "compr", "supermerc", "shop", "grocer", "buy", "milk", "bread")) return true
        if (Regex("\\b(tienda|mercado|leche|store|market)\\b").containsMatchIn(text)) return true
        // Covers dictation errors such as "ir de compresa por aguacate": the
        // preposition plus an errand verb is a shopping signal even if the verb
        // was not transcribed as "comprar". Only por/for: "voy a estudiar" and
        // "going to study" are plans, not errands.
        return Regex("\\b(ir|voy|vamos|pasar|paso|salir|salgo|go|going|head|out)\\b.{0,24}\\b(por|for)\\b").containsMatchIn(text)
    }

    private fun hasAny(text: String, vararg values: String): Boolean = values.any(text::contains)

    private fun normalize(value: String): String = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
        .replace(Regex("\\s+"), " ")
        .trim()
}
