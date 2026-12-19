package com.horivya.app.report

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedbackReportTest {

    @Test
    fun reportContainsOnlyTypedTextAndNonSensitiveTechnicalData() {
        val body = FeedbackReport.build(
            FeedbackType.BUG, "Se cierra al abrir Foco", "1. Abrir Foco\n2. Pulsar empezar",
            "1.0.4", 104, "16", 36, "Google Pixel",
        )
        assertTrue(body.contains("[Fallo] Se cierra al abrir Foco"))
        assertTrue(body.contains("Pasos para reproducirlo:"))
        assertTrue(body.contains("Horivya 1.0.4 (104)"))
        assertTrue(body.contains("Android 16 (SDK 36)"))
        assertFalse(body.contains("gemini", ignoreCase = true))
        assertFalse(body.contains("token", ignoreCase = true))
    }

    @Test
    fun crashLogOnlyWhenExplicitlyPassedAndTechnicalCanBeOmitted() {
        val without = FeedbackReport.build(
            FeedbackType.IDEA, "Un widget nuevo", "", "1.0.4", 104, "16", 36, "Pixel",
            includeTechnical = false,
        )
        assertFalse(without.contains("Datos técnicos"))
        assertFalse(without.contains("cierre inesperado"))
        val with = FeedbackReport.build(
            FeedbackType.BUG, "Crash", "", "1.0.4", 104, "16", 36, "Pixel",
            crashLog = "java.lang.IllegalStateException: boom",
        )
        assertTrue(with.contains("Último cierre inesperado:"))
        assertTrue(with.contains("IllegalStateException"))
    }

    @Test
    fun githubIssueUrlIsPrefilledAndEncoded() {
        val url = FeedbackReport.githubIssueUrl("KoalaSan/Horivya.", "[Fallo] Se cierra", "línea 1\nlínea 2")
        assertTrue(url.startsWith("https://github.com/KoalaSan/Horivya./issues/new?title="))
        assertTrue(url.contains("%5BFallo%5D"))
        assertFalse(url.contains("\n"))
    }
}
