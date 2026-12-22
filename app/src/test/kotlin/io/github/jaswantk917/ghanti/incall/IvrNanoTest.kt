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
        // Circuit breaker discards the entire runaway batch (>= 3 ungrounded & >50% hallucinated)
        assertEquals(emptyList<CallAssistClient.Option>(), IvrNano.parseLines(hallucinated, transcript))

        // Partial mild hallucination (only 1 extra digit) still preserves the grounded options
        val mild = "1|English\n2|Hindi\n9|Talk to agent"
        val opts = IvrNano.parseLines(mild, transcript)
        assertEquals(listOf('1', '2'), opts.map { it.digit })
        assertEquals(listOf("English", "Hindi"), opts.map { it.label })
    }

    @Test
    fun discardsDegeneratePlaceholderLoops() {
        val transcript = "ICICI Bank phone banking इंग्लिश क्रिस वन हिंदी में जानकारी के लिए"
        val loop = (1..9).joinToString("\n") { "$it|Option" } + "\n0|Option\n*|Option\n#|Option"
        assertEquals(emptyList<CallAssistClient.Option>(), IvrNano.parseLines(loop, transcript))
    }

    @Test
    fun phoneNumberDigitsDoNotCountAsStandaloneMenuDigits() {
        val transcript = "Welcome to ICICI Bank 18001080 please hold"
        val hallucinated = "1|English\n8|Billing\n0|Operator"
        assertEquals(emptyList<CallAssistClient.Option>(), IvrNano.parseLines(hallucinated, transcript))
    }
}
