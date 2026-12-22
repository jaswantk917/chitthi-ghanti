package io.github.jaswantk917.ghanti.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId

class IgnoreRuleTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    private fun at(year: Int, month: Int, day: Int, hour: Int, min: Int): Long =
        LocalDateTime.of(year, month, day, hour, min).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun alwaysMatchesEveryDayAndHour() {
        val rules = mapOf("9000000004" to IgnoreRule.Always)
        assertTrue(IgnoreRules.isIgnored(rules, "+91 90000 00004", at(2026, 12, 21, 3, 15), zone))
        assertTrue(IgnoreRules.isIgnored(rules, "9000000004", at(2026, 12, 26, 14, 0), zone))
        assertFalse(IgnoreRules.isIgnored(rules, "+91 90000 00005", at(2026, 12, 21, 3, 15), zone))
    }

    @Test
    fun sameDayWorkHoursRespectsBoundariesAndDays() {
        // 2026-12-21 is Monday; 2026-12-26 is Saturday
        val work = IgnoreRule.Schedule(IgnoreRules.WEEKDAYS, allDay = false, startMin = 9 * 60, endMin = 18 * 60)
        assertFalse(work.isActive(at(2026, 12, 21, 8, 59), zone))
        assertTrue(work.isActive(at(2026, 12, 21, 9, 0), zone))
        assertTrue(work.isActive(at(2026, 12, 21, 17, 59), zone))
        assertFalse(work.isActive(at(2026, 12, 21, 18, 0), zone))
        assertFalse(work.isActive(at(2026, 12, 26, 12, 0), zone))
    }

    @Test
    fun overnightWindowSpillsIntoNextMorning() {
        // After work: Mon-Fri 6 pm -> 9 am
        val afterWork = IgnoreRule.Schedule(IgnoreRules.WEEKDAYS, allDay = false, startMin = 18 * 60, endMin = 9 * 60)
        // Monday 5:59 pm: rings (Sunday was not a weekday)
        assertFalse(afterWork.isActive(at(2026, 12, 21, 17, 59), zone))
        // Monday 6:00 pm: ignored
        assertTrue(afterWork.isActive(at(2026, 12, 21, 18, 0), zone))
        // Tuesday 8:59 am: still ignored from Monday evening
        assertTrue(afterWork.isActive(at(2026, 12, 22, 8, 59), zone))
        // Tuesday 9:00 am: rings
        assertFalse(afterWork.isActive(at(2026, 12, 22, 9, 0), zone))
        // Saturday 8:30 am: still ignored from Friday evening
        assertTrue(afterWork.isActive(at(2026, 12, 26, 8, 30), zone))
        // Saturday 9:00 am: rings
        assertFalse(afterWork.isActive(at(2026, 12, 26, 9, 0), zone))
        // Sunday 2:00 am: rings (Saturday was not in Mon-Fri)
        assertFalse(afterWork.isActive(at(2026, 12, 27, 2, 0), zone))
    }

    @Test
    fun allDayWeekendsMatchesOnlySaturdayAndSunday() {
        val weekends = IgnoreRule.Schedule(IgnoreRules.WEEKENDS, allDay = true)
        assertFalse(weekends.isActive(at(2026, 12, 25, 23, 59), zone)) // Friday
        assertTrue(weekends.isActive(at(2026, 12, 26, 0, 0), zone))   // Saturday
        assertTrue(weekends.isActive(at(2026, 12, 27, 23, 59), zone)) // Sunday
        assertFalse(weekends.isActive(at(2026, 12, 28, 0, 0), zone))  // Monday
    }

    @Test
    fun encodeAndDecodeRoundTrip() {
        assertEquals(IgnoreRule.Always, IgnoreRules.decode(IgnoreRules.encode(IgnoreRule.Always)))
        val custom = IgnoreRule.Schedule(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), allDay = false, startMin = 13 * 60 + 30, endMin = 17 * 60)
        assertEquals(custom, IgnoreRules.decode(IgnoreRules.encode(custom)))
        val allDay = IgnoreRule.Schedule(IgnoreRules.WEEKENDS, allDay = true)
        assertEquals(allDay, IgnoreRules.decode(IgnoreRules.encode(allDay)))
        assertNull(IgnoreRules.decode(null))
        assertNull(IgnoreRules.decode("garbage"))
        assertNull(IgnoreRules.decode("SCHED||0|540|1080"))
    }

    @Test
    fun summariesReadNaturally() {
        assertEquals("Their calls ring as usual", IgnoreRules.summary(null))
        assertEquals("Always rings without a sound", IgnoreRules.summary(IgnoreRule.Always))
        assertEquals("Every day · 10 pm – 8 am", IgnoreRules.summary(IgnoreRules.presets[0].schedule))
        assertEquals("Weekdays · 9 am – 6 pm", IgnoreRules.summary(IgnoreRules.presets[1].schedule))
        assertEquals("Weekends · all day", IgnoreRules.summary(IgnoreRules.presets[3].schedule))
        assertEquals("Mon, Wed, Fri · 1:30 pm – 5 pm", IgnoreRules.summary(
            IgnoreRule.Schedule(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), allDay = false, startMin = 13 * 60 + 30, endMin = 17 * 60),
        ))
    }
}
