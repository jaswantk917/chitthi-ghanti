package io.github.jaswantk917.ghanti.incall

import org.junit.Assert.assertEquals
import org.junit.Test

class IvrNanoTest {
    @Test
    fun parsesStructuredLinesAndIgnoresBulletsOrNone() {
        val raw = """
            - 1|English
            • 2|Prepaid recharge
            9|Talk to agent
            *|Repeat menu
        """.trimIndent()
        val opts = IvrNano.parseLines(raw)
        assertEquals(listOf('1', '2', '9', '*'), opts.map { it.digit })
        assertEquals(listOf("English", "Prepaid recharge", "Talk to agent", "Repeat menu"), opts.map { it.label })
        assertEquals(emptyList<CallAssistClient.Option>(), IvrNano.parseLines("NONE"))
    }

    @Test
    fun dropsHallucinatedDigitsNotPresentInTranscript() {
        val transcript = "good afternoon welcome to ICICI Bank phone banking for English Chris one Hindi ke liye do dabaiye"
        val hallucinated = """
            1|English
            2|Hindi
            3|Hinglish
            4|Tamil
            5|Telugu
            6|Marathi
            7|Gujarati
            8|Bengali
            9|Talk to agent
            *|Repeat menu
        """.trimIndent()
        val opts = IvrNano.parseLines(hallucinated, transcript)
        assertEquals(listOf('1', '2'), opts.map { it.digit })
        assertEquals(listOf("English", "Hindi"), opts.map { it.label })
    }

    @Test
    fun phoneNumberDigitsDoNotCountAsStandaloneMenuDigits() {
        val transcript = "Welcome to ICICI Bank 18001080 please hold"
        val hallucinated = "1|English\n8|Billing\n0|Operator"
        assertEquals(emptyList<CallAssistClient.Option>(), IvrNano.parseLines(hallucinated, transcript))
    }
}
