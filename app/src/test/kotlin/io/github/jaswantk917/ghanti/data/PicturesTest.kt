package io.github.jaswantk917.ghanti.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PicturesTest {
    private val pictures = Pictures(mapOf(7L to "portrait:2"), mapOf("9000000001" to "symbol:home"))

    @Test
    fun `found by contact, or by any way their number is written`() {
        assertEquals("portrait:2", pictures.of(contactId = 7L))
        assertEquals("symbol:home", pictures.of(number = "+91 90000 00001"))
        assertEquals("symbol:home", pictures.of(number = "09000000001"))
        assertEquals("the contact's own pick first", "portrait:2", pictures.of(7L, "9000000001"))
    }

    @Test
    fun `nobody picked, a blank number and no lookup at all find nothing`() {
        assertNull(pictures.of(contactId = 8L))
        assertNull(pictures.of(number = ""))
        assertNull(pictures.of())
        assertNull(Pictures.None.of(7L, "9000000001"))
    }
}
