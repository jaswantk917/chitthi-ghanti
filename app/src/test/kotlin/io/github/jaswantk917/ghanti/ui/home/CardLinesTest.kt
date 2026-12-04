package io.github.jaswantk917.ghanti.ui.home

import io.github.jaswantk917.ghanti.data.CallEntry
import io.github.jaswantk917.ghanti.data.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.MonthDay
import java.time.ZoneId

class CardLinesTest {
    private val zone = ZoneId.systemDefault()
    private val now = LocalDateTime.of(2026, 12, 4, 18, 0).atZone(zone).toInstant().toEpochMilli()
    private fun at(day: Int, hour: Int) = LocalDateTime.of(2026, 12, day, hour, 0).atZone(zone).toInstant().toEpochMilli()
    private fun call(kind: Kind, at: Long, seconds: Long) = CallEntry(1, "9000000001", null, kind, at, seconds, false)

    @Test
    fun `birthdays the way you'd say them`() {
        val today = LocalDate.of(2026, 12, 4)
        assertEquals("Birthday today", CardLines.birthday(MonthDay.of(12, 4), today))
        assertEquals("Birthday tomorrow", CardLines.birthday(MonthDay.of(12, 5), today))
        assertEquals("Birthday · 12 March", CardLines.birthday(MonthDay.of(3, 12), today))
    }

    @Test
    fun `the last time you spoke`() {
        assertEquals("Talked yesterday · 12 min", CardLines.lastTalk(listOf(call(Kind.Outgoing, at(3, 20), 12 * 60), call(Kind.Missed, at(1, 9), 0)), now, zone))
        assertEquals("Missed their call today", CardLines.lastTalk(listOf(call(Kind.Missed, at(4, 9), 0)), now, zone))
        assertEquals("You called today, no answer", CardLines.lastTalk(listOf(call(Kind.Outgoing, at(4, 9), 0)), now, zone))
        assertEquals("Talked today · 1 h 5 min", CardLines.lastTalk(listOf(call(Kind.Incoming, at(4, 9), 3_900)), now, zone))
        assertNull(CardLines.lastTalk(emptyList(), now, zone))
    }
}
