package io.github.jaswantk917.sheet

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onLast
import io.github.jaswantk917.ghanti.ui.theme.GhantiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Saving a number asks first: a new contact, or added to someone you have. */
class SaveNumberTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun bothWaysAreOffered() {
        rule.runOnUiThread {
            rule.activity.setShowWhenLocked(true)
            rule.activity.setTurnScreenOn(true)
            rule.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        rule.setContent { GhantiTheme(amoled = false) { SaveNumberChoice("+91 90000 00099", onTap = {}, onClose = {}) } }
        rule.waitForIdle()
        rule.onNodeWithText("Save number").assertIsDisplayed()
        rule.onNodeWithText("+91 90000 00099").assertIsDisplayed()
        rule.onNodeWithText("New contact").assertIsDisplayed()
        rule.onNodeWithText("Add to a contact").assertIsDisplayed()
        val dir = File(rule.activity.getExternalFilesDir(null), "screens").apply { mkdirs() }
        // the sheet is its own window on top, the last root; the screen behind it can't be captured while it has focus
        File(dir, "save-number.png").outputStream().use { rule.onAllNodes(isRoot()).onLast().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun aNewContactOpensWithTheNumber() {
        val intent = SaveNumber.newContact("+919000000099")
        assertEquals(Intent.ACTION_INSERT, intent.action)
        assertEquals(ContactsContract.Contacts.CONTENT_URI, intent.data)
        assertEquals("+919000000099", intent.getStringExtra(ContactsContract.Intents.Insert.PHONE))
    }

    @Test
    fun aPickedContactOpensForEditingWithTheNumberAdded() {
        val picked = Uri.parse("content://com.android.contacts/contacts/lookup/0r1-abc/1")
        val intent = SaveNumber.addTo(picked, "+919000000099")
        assertEquals(Intent.ACTION_EDIT, intent.action)
        assertEquals(picked, intent.data)
        assertEquals(ContactsContract.Contacts.CONTENT_ITEM_TYPE, intent.type)
        assertEquals("+919000000099", intent.getStringExtra(ContactsContract.Intents.Insert.PHONE))
        assertTrue(intent.getBooleanExtra("finishActivityOnSaveCompleted", false))
    }
}
