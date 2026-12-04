package io.github.jaswantk917.ghanti.ui.home

import org.junit.Assert.assertEquals
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.test.platform.app.InstrumentationRegistry
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasContentDescription
import io.github.jaswantk917.ghanti.data.CallEntry
import io.github.jaswantk917.ghanti.data.Contact
import io.github.jaswantk917.ghanti.data.Kind
import io.github.jaswantk917.ghanti.data.PhoneNumber
import io.github.jaswantk917.ghanti.data.RecentRow
import io.github.jaswantk917.ghanti.data.Recents
import io.github.jaswantk917.ghanti.data.WhatsApp
import io.github.jaswantk917.ghanti.ui.theme.GhantiTheme
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.MonthDay

/** A person's card, before Contacts: their name, birthday, last talk, ways to reach them, Tring's switches and their history. */
class ContactCardTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val day = 24 * 60 * 60_000L
    private val now = System.currentTimeMillis()
    // a made-up person: no real numbers or names
    private val asha = Contact(9_999_001L, "Asha Verma", null, true, listOf(PhoneNumber("+91 90000 00004", "Mobile")), birthday = MonthDay.now())
    private val calls = listOf(
        CallEntry(1, "+919000000004", null, Kind.Outgoing, now - day, 12 * 60, false),
        CallEntry(2, "+919000000004", null, Kind.Missed, now - 3 * day, 0, false),
        CallEntry(3, "+919000000004", null, Kind.Incoming, now - 9 * day, 3_900, false),
    )
    private val recents = Recents.group(calls).map { RecentRow(it, "Asha Verma", null, asha.id, null) }

    private val actions = object : ContactCardActions {
        override fun phoneCall(number: String) {}
        override fun message(number: String) {}
        override fun copy(number: String) {}
        override fun whatsApp(row: WhatsApp.Row) {}
        override fun openInContacts(id: Long) {}
        override fun setCallOnWhatsApp(numbers: List<String>, on: Boolean) {}
        override fun setRecord(numbers: List<String>, on: Boolean) {}
        override fun hideFace(number: String, hidden: Boolean) {}
    }

    @Test
    fun theCardTellsWhoTheyAreAndHowToReachThem() {
        rule.runOnUiThread {
            rule.activity.setShowWhenLocked(true)
            rule.activity.setTurnScreenOn(true)
            rule.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        rule.setContent {
            GhantiTheme(amoled = false) {
                ContactCard(asha, null, recents, emptySet(), recording = emptySet(), hiddenFaces = emptySet(), actions = actions, onDismiss = {})
            }
        }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_500)
        rule.waitForIdle()
        rule.onNodeWithText("Asha Verma").assertIsDisplayed()
        rule.onNodeWithText("Birthday today").assertIsDisplayed()
        rule.onNodeWithText("Talked yesterday · 12 min").assertIsDisplayed()
        rule.onNodeWithText("Call").assertIsDisplayed()
        rule.onNodeWithText("Text").assertIsDisplayed()
        snap("contact-card")
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Suggest above Recents"))
        rule.onNodeWithText("Record their calls").assertIsDisplayed()
        rule.onNodeWithText("Suggest above Recents").assertIsDisplayed()
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Missed"))
        rule.onNodeWithText("History").assertIsDisplayed()
        snap("contact-card-history")
    }

    @Test
    fun withNoPhotoAPictureCanBePicked() {
        val picked = java.util.concurrent.atomic.AtomicReference<String?>(null)
        val picking = object : ContactCardActions by actions {
            override fun setPicture(contactId: Long, key: String?) { picked.set(key) }
        }
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        rule.setContent {
            GhantiTheme(amoled = false) {
                ContactCard(asha, null, recents, emptySet(), recording = null, hiddenFaces = emptySet(), actions = picking, onDismiss = {})
            }
        }
        rule.waitForIdle()
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Open in Contacts"))
        rule.onAllNodesWithContentDescription("Drawn portrait")[0].assertHasClickAction().performClick()
        rule.waitForIdle()
        rule.onAllNodesWithContentDescription("Drawn portrait")[0].assertIsSelected()
        assertEquals("portrait:0", picked.get())
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Asha Verma"))
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        snap("contact-card-portrait")
    }

    /** the whole screen as it is: the card is its own window over the test's */
    private fun snap(name: String) {
        val dir = File(rule.activity.getExternalFilesDir(null), "screens").apply { mkdirs() }
        val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
