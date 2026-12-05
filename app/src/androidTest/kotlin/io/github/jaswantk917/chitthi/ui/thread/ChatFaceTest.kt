package io.github.jaswantk917.chitthi.ui.thread

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.IntOffset
import androidx.test.platform.app.InstrumentationRegistry
import io.github.jaswantk917.chitthi.data.InboxState
import io.github.jaswantk917.chitthi.model.Box as MessageBox
import io.github.jaswantk917.chitthi.model.Category
import io.github.jaswantk917.chitthi.model.Conversation
import io.github.jaswantk917.chitthi.model.Message
import io.github.jaswantk917.chitthi.model.Scheduled
import io.github.jaswantk917.chitthi.model.SenderInfo
import io.github.jaswantk917.chitthi.model.Verdict
import io.github.jaswantk917.chitthi.ui.inbox.InboxActions
import io.github.jaswantk917.chitthi.ui.inbox.InboxScreen
import io.github.jaswantk917.chitthi.ui.theme.ChitthiTheme
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Opening a chat, its picture travels from the inbox row into the chat's top bar; frames land in files/screens. */
class ChatFaceTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val now = System.currentTimeMillis()
    // made-up people, no real names or numbers
    private val ravi = SenderInfo("p:9000000099", "Ravi", null, canReply = true)
    private val message = Message("s1", 1, false, 1, "+919000000099", "See you at 7", now - 60_000, MessageBox.Inbox, true)
    private val chat = Conversation(ravi.key, Category.Personal, ravi, message, Verdict(Category.Personal), 0, false)
    private val state = InboxState(loaded = true, hasPermission = true, isDefault = true, conversations = mapOf(Category.Personal to listOf(chat)))

    private fun snap(name: String) {
        Thread.sleep(120)
        val dir = File(rule.activity.getExternalFilesDir(null), "screens").apply { mkdirs() }
        val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun thePictureTravelsIntoTheTopBar() {
        var open by mutableStateOf(false)
        val inbox = object : InboxActions {
            override fun open(conversation: Conversation) { open = true }
            override fun contact(conversation: Conversation) {}
            override fun newChat() {}
            override fun search() {}
            override fun settings() {}
            override fun makeDefault() {}
            override fun markRead(conversation: Conversation) {}
            override fun markAllRead(category: Category) {}
            override fun setPinned(conversation: Conversation, pinned: Boolean) {}
            override fun moveTo(conversation: Conversation, category: Category) {}
            override suspend fun delete(conversation: Conversation) = false
        }
        val thread = object : ThreadActions {
            override fun back() {}
            override fun send(text: String) {}
            override fun retry(message: Message) {}
            override suspend fun delete(message: Message) = false
            override fun call() {}
            override fun more() {}
            override fun contact() {}
            override suspend fun smartReplies(chat: List<Pair<Boolean, String>>) = emptyList<String>()
            override fun schedule(text: String, at: Long) {}
            override fun sendNow(item: Scheduled) {}
            override fun reschedule(item: Scheduled, at: Long) {}
            override fun cancel(item: Scheduled) {}
        }
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        rule.setContent {
            ChitthiTheme {
                Box(Modifier.fillMaxSize()) {
                    InboxScreen(state, inbox, remember { SnackbarHostState() }, personalFirst = true)
                    // the same page slide as the app's
                    AnimatedContent(open, transitionSpec = {
                        slideInHorizontally(spring<IntOffset>(dampingRatio = 1f, stiffness = 380f)) { it } togetherWith slideOutHorizontally { -it / 4 }
                    }, modifier = Modifier.fillMaxSize(), label = "page") { shown ->
                        if (shown) ThreadScreen(ravi, listOf(message), emptyList(), { Verdict(Category.Personal) }, "", thread)
                    }
                }
            }
        }
        rule.waitForIdle()
        snap("chat-0")
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("See you at 7").performClick()
        listOf(16L, 60L, 80L, 100L, 140L).forEachIndexed { i, ms -> rule.mainClock.advanceTimeBy(ms); snap("chat-${i + 1}") }
        rule.mainClock.autoAdvance = true
        rule.mainClock.advanceTimeBy(1_500)
        rule.waitForIdle()
        snap("chat-end")
        assertNull("landed", ChatFace.key)
    }
}
