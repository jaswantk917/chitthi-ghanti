package io.github.jaswantk917.ghanti.data

import io.github.jaswantk917.ghanti.data.AutoRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordRuleTest {
    @Test
    fun `always beats off`() = assertTrue(AutoRecord.Off.wants("+919000000099", isContact = true, mapOf("9000000099" to RecordRule.Always)))

    @Test
    fun `never beats everyone`() = assertFalse(AutoRecord.Everyone.wants("+919000000099", isContact = true, mapOf("9000000099" to RecordRule.Never)))

    @Test
    fun `never beats strangers for a stranger too`() = assertFalse(AutoRecord.Strangers.wants("09000000099", isContact = false, mapOf("9000000099" to RecordRule.Never)))

    @Test
    fun `no rule follows the setting`() {
        assertFalse(AutoRecord.Chosen.wants("+919000000099", isContact = true, emptyMap()))
        assertTrue(AutoRecord.Strangers.wants("+919000000099", isContact = false, emptyMap()))
        assertFalse(AutoRecord.Strangers.wants("+919000000099", isContact = true, emptyMap()))
    }

    @Test
    fun `a rule holds however the number is written`() {
        val rules = mapOf("9000000099" to RecordRule.Always)
        assertTrue(AutoRecord.Off.wants("+91 90000 00099", isContact = true, rules))
        assertTrue(AutoRecord.Off.wants("09000000099", isContact = true, rules))
    }

    @Test
    fun `people switched on before become always`() =
        assertEquals(mapOf("9000000099" to RecordRule.Always), RecordRules.migrate(setOf("9000000099"), emptyMap(), AutoRecord.Chosen))

    @Test
    fun `migrating keeps a rule already set`() =
        assertEquals(mapOf("9000000099" to RecordRule.Never), RecordRules.migrate(setOf("9000000099"), mapOf("9000000099" to RecordRule.Never), AutoRecord.Chosen))

    // the old list only counted under "People I pick"; left over under another setting, it never recorded anyone
    @Test
    fun `a list left over under another setting records no one`() {
        assertEquals(emptyMap<String, RecordRule>(), RecordRules.migrate(setOf("9000000099"), emptyMap(), AutoRecord.Off))
        assertEquals(emptyMap<String, RecordRule>(), RecordRules.migrate(setOf("9000000099"), emptyMap(), AutoRecord.Strangers))
        assertEquals(emptyMap<String, RecordRule>(), RecordRules.migrate(setOf("9000000099"), emptyMap(), AutoRecord.Everyone))
    }
}
