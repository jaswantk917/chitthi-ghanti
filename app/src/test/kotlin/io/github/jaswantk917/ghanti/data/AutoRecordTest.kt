package io.github.jaswantk917.ghanti.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoRecordTest {
    private val always = mapOf("9876543210" to RecordRule.Always)

    @Test
    fun `off records nothing`() = assertFalse(AutoRecord.Off.wants("+919999999999", isContact = true, always))

    @Test
    fun `chosen records only the people set to always, whichever way their number is written`() {
        assertTrue(AutoRecord.Chosen.wants("+91 98765 43210", isContact = true, always))
        assertTrue(AutoRecord.Chosen.wants("09876543210", isContact = true, always))
        assertFalse(AutoRecord.Chosen.wants("+919999999999", isContact = true, always))
    }

    @Test
    fun `a private number is never someone you picked`() = assertFalse(AutoRecord.Chosen.wants("", isContact = false, mapOf("" to RecordRule.Always)))

    @Test
    fun `strangers only`() {
        assertTrue(AutoRecord.Strangers.wants("+919999999999", isContact = false, emptyMap()))
        assertFalse(AutoRecord.Strangers.wants("+919876543210", isContact = true, emptyMap()))
    }

    @Test
    fun `every call`() = assertTrue(AutoRecord.Everyone.wants("", isContact = false, emptyMap()))
}
