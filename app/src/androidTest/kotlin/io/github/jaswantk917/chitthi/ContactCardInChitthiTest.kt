package io.github.jaswantk917.chitthi

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.jaswantk917.ghanti.data.Contact
import io.github.jaswantk917.ghanti.data.HomeState
import io.github.jaswantk917.ghanti.data.PhoneNumber
import io.github.jaswantk917.ghanti.data.RecordRule
import io.github.jaswantk917.ghanti.data.WhatsApp
import io.github.jaswantk917.ghanti.ui.home.CardFromState
import io.github.jaswantk917.ghanti.ui.home.ContactCardActions
import io.github.jaswantk917.ghanti.ui.theme.GhantiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.atomic.AtomicReference

/** Chitthi shows the same card as Ghanti for a saved person; someone gone from Contacts gets Contacts' page. */
class ContactCardInChitthiTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    // a made-up person: no real numbers or names
    private val asha = Contact(9_999_002L, "Asha Verma", null, false, listOf(PhoneNumber("+91 90000 00004", "Mobile")))
    private val opened = AtomicReference<Long?>(null)
    private val actions = object : ContactCardActions {
        override fun phoneCall(number: String) {}
        override fun message(number: String) {}
        override fun copy(number: String) {}
        override fun whatsApp(row: WhatsApp.Row) {}
        override fun openInContacts(id: Long) { opened.set(id) }
        override fun setCallOnWhatsApp(numbers: List<String>, on: Boolean) {}
        override fun setRecordRule(numbers: List<String>, rule: RecordRule?) {}
        override fun hideFace(number: String, hidden: Boolean) {}
    }

    @Test
    fun aSavedPersonGetsTheirCard() {
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        rule.setContent { GhantiTheme { CardFromState(asha.id, HomeState(loaded = true, contacts = listOf(asha)), actions, onDismiss = {}) } }
        rule.waitForIdle()
        rule.onNodeWithText("Asha Verma").assertIsDisplayed()
        rule.onNodeWithText("Call").assertIsDisplayed()
    }

    @Test
    fun someoneGoneFromContactsOpensContacts() {
        rule.setContent { GhantiTheme { CardFromState(asha.id, HomeState(loaded = true, contacts = emptyList()), actions, onDismiss = {}) } }
        rule.waitForIdle()
        assertEquals(asha.id, opened.get())
    }
}
