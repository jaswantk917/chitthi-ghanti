package io.github.jaswantk917.ghanti.incall

import io.github.jaswantk917.ghanti.signals.Guess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenHandoffTest {
    @Test
    fun `the offered number matches however it is written`() {
        assertTrue(ScreenHandoff.matches("9876543210", "+91 98765 43210", 100))
        assertTrue(ScreenHandoff.matches("9876543210", "09876543210", 100))
    }

    @Test
    fun `another number is not the offered call`() {
        assertFalse(ScreenHandoff.matches("9876543210", "+91 98765 43211", 100))
    }

    @Test
    fun `a stale offer is not used for a later call`() {
        assertFalse(ScreenHandoff.matches("9876543210", "9876543210", 8_001))
    }

    @Test
    fun `nothing matches an empty number`() {
        assertFalse(ScreenHandoff.matches("", "", 100))
    }

    @Test
    fun `incoming Voicemail and Meeting chips show only on a solo unscreened ringing call when Tring++ is ready`() {
        assertTrue(ScreenHandoff.canShowIncomingActions(ended = false, phase = Phase.Ringing, othersEmpty = true, screened = false, ready = true))
        assertFalse(ScreenHandoff.canShowIncomingActions(ended = true, phase = Phase.Ringing, othersEmpty = true, screened = false, ready = true))
        assertFalse(ScreenHandoff.canShowIncomingActions(ended = false, phase = Phase.Active, othersEmpty = true, screened = false, ready = true))
        assertFalse(ScreenHandoff.canShowIncomingActions(ended = false, phase = Phase.Ringing, othersEmpty = false, screened = false, ready = true))
        assertFalse(ScreenHandoff.canShowIncomingActions(ended = false, phase = Phase.Ringing, othersEmpty = true, screened = true, ready = true))
        assertFalse(ScreenHandoff.canShowIncomingActions(ended = false, phase = Phase.Ringing, othersEmpty = true, screened = false, ready = false))
    }

    @Test
    fun `meeting context maps ride, delivery, and general guesses`() {
        assertEquals("general", ScreenHandoff.meetingContextFor(null))
        assertEquals(
            "delivery",
            ScreenHandoff.meetingContextFor(Guess(title = "Swiggy delivery?", brands = listOf("Swiggy"), ride = false)),
        )
        assertEquals(
            "ride",
            ScreenHandoff.meetingContextFor(Guess(title = "Uber ride?", brands = listOf("Uber"), ride = true)),
        )
    }
}
