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
}
