package io.github.jaswantk917.chitthi.ui.thread

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import io.github.jaswantk917.chitthi.model.Box
import io.github.jaswantk917.chitthi.model.Category
import io.github.jaswantk917.chitthi.model.Message
import io.github.jaswantk917.chitthi.model.SenderInfo
import io.github.jaswantk917.chitthi.model.Verdict
import io.github.jaswantk917.chitthi.ui.theme.ChitthiTheme
import org.junit.Rule
import org.junit.Test
import java.io.File

/** A sent text's words lift out of the box and become its bubble; frames land in files/screens. */
class SendFlightTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val now = System.currentTimeMillis()
    // a made-up chat, no real names or numbers
    private val sender = SenderInfo("p:9000000099", "Ravi", null, canReply = true)
    private fun msg(id: Long, body: String, box: Box, at: Long) = Message("s$id", id, false, 1, "+919000000099", body, at, box, true)

    private fun snap(name: String) {
        Thread.sleep(120)
        val dir = File(rule.activity.getExternalFilesDir(null), "screens").apply { mkdirs() }
        val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun theWordsRiseIntoTheirBubble() {
        var messages by mutableStateOf(listOf(msg(1, "Are you coming tonight?", Box.Inbox, now - 60_000)))
        val actions = object : ThreadActions {
            override fun back() {}
            // the phone's store gives the sent text back a moment later, as it does for real
            override fun send(text: String) { messages = messages + msg(2, text, Box.Sent, System.currentTimeMillis()) }
            override fun retry(message: Message) {}
            override suspend fun delete(message: Message) = false
            override fun call() {}
            override fun more() {}
            override fun contact() {}
            override suspend fun smartReplies(chat: List<Pair<Boolean, String>>) = emptyList<String>()
            override fun schedule(text: String, at: Long) {}
            override fun sendNow(item: io.github.jaswantk917.chitthi.model.Scheduled) {}
            override fun reschedule(item: io.github.jaswantk917.chitthi.model.Scheduled, at: Long) {}
            override fun cancel(item: io.github.jaswantk917.chitthi.model.Scheduled) {}
        }
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        rule.setContent { ChitthiTheme { ThreadScreen(sender, messages, emptyList(), { Verdict(Category.Personal) }, "", actions) } }
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performTextInput("Yes, leaving at 7")
        rule.waitForIdle()
        snap("send-0")
        rule.mainClock.autoAdvance = false
        rule.onNodeWithContentDescription("Send").performClick()
        listOf(16L, 80L, 120L, 160L, 240L).forEachIndexed { i, ms -> rule.mainClock.advanceTimeBy(ms); snap("send-${i + 1}") }
        rule.mainClock.autoAdvance = true
        rule.mainClock.advanceTimeBy(1_500)
        rule.waitForIdle()
        snap("send-end")
        rule.onNodeWithText("Yes, leaving at 7").assertIsDisplayed()
    }
}
