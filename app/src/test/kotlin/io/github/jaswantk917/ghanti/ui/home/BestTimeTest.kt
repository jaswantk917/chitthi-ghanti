package io.github.jaswantk917.ghanti.ui.home

import io.github.jaswantk917.ghanti.data.CallEntry
import io.github.jaswantk917.ghanti.data.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class BestTimeTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private var id = 0L

    private fun call(day: Int, hour: Int, minute: Int = 0, kind: Kind = Kind.Outgoing, seconds: Long = 60) = CallEntry(
        id = id++, number = "+919000000099", cachedName = null, kind = kind,
        date = LocalDateTime.of(2026, 11, day, hour, minute).atZone(zone).toInstant().toEpochMilli(),
        durationSec = seconds, isNew = false,
    )

    @Test
    fun mostlyEveningsSaysEvening() {
        val calls = listOf(call(1, 18), call(2, 19), call(3, 20, 30), call(4, 18, 15), call(5, 19, 45), call(6, 20), call(7, 10), call(8, 10, 30))
        assertEquals("Usually picks up in the evening", CardLines.bestTime(calls, zone))
    }

    @Test
    fun fourAnsweredCallsAreTooFewToTell() =
        assertNull(CardLines.bestTime(listOf(call(1, 18), call(2, 19), call(3, 20), call(4, 18)), zone))

    @Test
    fun noClearPartOfTheDaySaysNothing() {
        val calls = listOf(call(1, 8), call(2, 9), call(3, 13), call(4, 14), call(5, 18), call(6, 22))
        assertNull(CardLines.bestTime(calls, zone))
    }

    @Test
    fun theirCallsAndUnansweredOnesDontCount() {
        val calls = listOf(call(1, 18), call(2, 19), call(3, 20), call(4, 18)) +
            listOf(call(5, 9, kind = Kind.Incoming), call(6, 9, kind = Kind.Incoming), call(7, 9, seconds = 0), call(8, 9, seconds = 0))
        assertNull(CardLines.bestTime(calls, zone))
    }

    @Test
    fun lateCallsAreAtNight() {
        val calls = listOf(call(1, 2), call(2, 23), call(3, 22, 30), call(4, 1), call(5, 3))
        assertEquals("Usually picks up at night", CardLines.bestTime(calls, zone))
    }
}
