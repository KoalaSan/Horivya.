package com.horivya.app.ai

/** Local routing only. Catalog membership never proves access, free usage or tool support. */
object AutomaticModelSelection {
    const val VALID_FOR_MS = 24 * 60 * 60 * 1000L

    fun choose(verified: Map<String, Long>, now: Long): String? = GeminiGateway.preferredModel(
        verified.filterValues { it > 0 && now >= it && now - it < VALID_FOR_MS }
            .keys.map { GeminiModel(it, it) }
    )?.name

    fun invalidatesAccess(error: GeminiResult.Error) = error.message in setOf(
        "INVALID_MODEL", "FUNCTION_CALL", "SERVER", "TIMEOUT", "EMPTY", "EMPTY_TEXT", "INCOMPLETE")

    /** Explicit setup: at most three authorized models and two requests each; no production writes.
     * Quota/auth/network failures stop the batch instead of switching accounts or evading limits. */
    suspend fun verify(
        authorized: Set<String>, catalog: List<GeminiModel>,
        beforeRequest: suspend () -> Boolean,
        invalidate: (String) -> Unit,
        probe: suspend (String, Boolean) -> GeminiResult<String>,
        verified: (String) -> Unit,
    ): List<Pair<String, GeminiResult<String>>> {
        authorized.forEach(invalidate)
        val candidates = catalog.filter { it.name in authorized && it.supportsGenerateContent && GeminiGateway.isChatCapableModel(it.name) }
            .distinctBy { it.name }.take(3)
        val results = mutableListOf<Pair<String, GeminiResult<String>>>()
        for (model in candidates) {
            var result: GeminiResult<String> = GeminiResult.Error("LOCAL_LIMIT")
            if (beforeRequest()) {
                result = probe(model.name, false)
                if (result is GeminiResult.Ok) {
                    result = if (beforeRequest()) probe(model.name, true) else GeminiResult.Error("LOCAL_LIMIT")
                }
            }
            if (result is GeminiResult.Ok) verified(model.name)
            results += model.name to result
            if (result is GeminiResult.Error && result.message !in setOf(
                    "INVALID_MODEL", "FUNCTION_CALL", "SERVER", "TIMEOUT", "EMPTY", "EMPTY_TEXT", "INCOMPLETE", "REQUEST")) break
        }
        return results
    }
}
