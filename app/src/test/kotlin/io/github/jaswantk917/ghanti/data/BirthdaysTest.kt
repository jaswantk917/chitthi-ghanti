package io.github.jaswantk917.ghanti.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.MonthDay

class BirthdaysTest {
    @Test
    fun `the ways Contacts saves a birthday`() {
        assertEquals(MonthDay.of(5, 12), Birthdays.parse("1990-05-12"))
        assertEquals(MonthDay.of(5, 12), Birthdays.parse("--05-12"))
        assertEquals(MonthDay.of(5, 12), Birthdays.parse("19900512"))
        assertEquals(MonthDay.of(5, 12), Birthdays.parse("1990-05-12T00:00:00.000Z"))
    }

    @Test
    fun `anything else is no birthday`() {
        assertNull(Birthdays.parse(null))
        assertNull(Birthdays.parse(""))
        assertNull(Birthdays.parse("next week"))
        assertNull(Birthdays.parse("1990-13-40"))
    }

    @Test
    fun `29 February is kept on the 28th in other years`() {
        val leapling = MonthDay.of(2, 29)
        assertTrue(Birthdays.isToday(leapling, LocalDate.of(2027, 2, 28)))
        assertFalse(Birthdays.isToday(leapling, LocalDate.of(2028, 2, 28)))
        assertTrue(Birthdays.isToday(leapling, LocalDate.of(2028, 2, 29)))
    }
}
