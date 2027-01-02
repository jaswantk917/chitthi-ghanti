package io.github.jaswantk917.ghanti.data

import io.github.jaswantk917.ghanti.data.WhatsApp.Row
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WhatsAppTest {
    private val home = listOf(Row(1, WhatsApp.CHAT, "919000000001@s.whatsapp.net"), Row(2, WhatsApp.VOICE, "919000000001@s.whatsapp.net"))
    private val work = listOf(Row(3, WhatsApp.CHAT, "919000000002@s.whatsapp.net"), Row(4, WhatsApp.VOICE, "919000000002@s.whatsapp.net"))

    @Test
    fun `the rows for the number you call them on`() {
        val reach = WhatsApp.pick(home + work, "+91 90000 00002")!!
        assertEquals(3L, reach.chat?.id)
        assertEquals(4L, reach.voice?.id)
    }

    @Test
    fun `a number WhatsApp doesn't know falls back to their WhatsApp`() = assertEquals(1L, WhatsApp.pick(home, "9000000009")?.chat?.id)

    @Test
    fun `no rows, no WhatsApp`() = assertNull(WhatsApp.pick(emptyList(), "9000000001"))

    @Test
    fun `chat only, no call`() {
        val reach = WhatsApp.pick(home.take(1), null)!!
        assertEquals(1L, reach.chat?.id)
        assertNull(reach.voice)
    }

    @Test
    fun `waDigits assumes India +91 for 10-digit or leading-zero numbers and preserves explicit country codes`() {
        assertEquals("919876543210", WhatsApp.waDigits("98765 43210"))
        assertEquals("919876543210", WhatsApp.waDigits("09876543210"))
        assertEquals("14155550199", WhatsApp.waDigits("+1 (415) 555-0199"))
        assertEquals("919876543210", WhatsApp.waDigits("+91-98765-43210"))
    }

    @Test
    fun `shouldPreferCall honors WhatsApp mode and per-contact list while protecting emergency and USSD codes`() {
        org.junit.Assert.assertTrue(WhatsApp.shouldPreferCall("+91 98765 43210", whatsAppMode = true, whatsAppNumbers = emptySet()))
        org.junit.Assert.assertFalse(WhatsApp.shouldPreferCall("+91 98765 43210", whatsAppMode = false, whatsAppNumbers = emptySet()))
        org.junit.Assert.assertTrue(WhatsApp.shouldPreferCall("+91 98765 43210", whatsAppMode = false, whatsAppNumbers = setOf("9876543210")))
        // Emergency numbers, carrier short codes, and USSD codes must NEVER route to WhatsApp
        org.junit.Assert.assertFalse(WhatsApp.shouldPreferCall("112", whatsAppMode = true, whatsAppNumbers = emptySet()))
        org.junit.Assert.assertFalse(WhatsApp.shouldPreferCall("100", whatsAppMode = true, whatsAppNumbers = emptySet()))
        org.junit.Assert.assertFalse(WhatsApp.shouldPreferCall("911", whatsAppMode = true, whatsAppNumbers = emptySet()))
        org.junit.Assert.assertFalse(WhatsApp.shouldPreferCall("198", whatsAppMode = true, whatsAppNumbers = emptySet()))
        org.junit.Assert.assertFalse(WhatsApp.shouldPreferCall("1909", whatsAppMode = true, whatsAppNumbers = emptySet()))
        org.junit.Assert.assertFalse(WhatsApp.shouldPreferCall("*#06#", whatsAppMode = true, whatsAppNumbers = emptySet()))
        org.junit.Assert.assertFalse(WhatsApp.shouldPreferCall("*121*1#", whatsAppMode = true, whatsAppNumbers = emptySet()))
    }
}

class WhatsAppCallsTest {
    @Test
    fun `a WhatsApp call Tring started reads back as a call you made there`() {
        val entry = WhatsAppCalls.entry("9000000001:1700000000000")!!
        assertEquals("9000000001", entry.number)
        assertEquals(Kind.Outgoing, entry.kind)
        assertEquals(1700000000000L, entry.date)
        org.junit.Assert.assertTrue(entry.whatsApp)
    }

    @Test
    fun `a broken entry is skipped`() = assertNull(WhatsAppCalls.entry("9000000001:soon"))
}
