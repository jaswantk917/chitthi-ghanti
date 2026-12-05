package io.github.jaswantk917.chitthi.ui.inbox

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.jaswantk917.chitthi.data.InboxState
import io.github.jaswantk917.chitthi.model.Box
import io.github.jaswantk917.chitthi.model.Category
import io.github.jaswantk917.chitthi.model.Conversation
import io.github.jaswantk917.chitthi.model.Message
import io.github.jaswantk917.chitthi.model.SenderInfo
import io.github.jaswantk917.chitthi.model.Verdict
import io.github.jaswantk917.chitthi.ui.theme.ChitthiTheme
import org.junit.Rule
import org.junit.Test

/** The inbox's tabs change in settings while you're on any of them, and you stay where you were. */
class InboxTabsScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    // made-up senders, no real names or numbers
    private fun chat(key: String, category: Category, date: Long): Conversation {
        val message = Message(key = "s$date", id = date, isMms = false, threadId = date, address = "+919000000099", body = "hello from $key", date = date, box = Box.Inbox, read = true)
        return Conversation(key, category, SenderInfo(key, key, null, canReply = true), message, Verdict(category), 0, false)
    }

    private val state = InboxState(
        loaded = true, hasPermission = true, isDefault = true,
        conversations = mapOf(
            Category.Important to listOf(chat("Bank", Category.Important, 4)),
            Category.Personal to listOf(chat("Ravi", Category.Personal, 3)),
            Category.Promotions to listOf(chat("Shop", Category.Promotions, 2)),
            Category.Unknown to listOf(chat("Stranger", Category.Unknown, 1)),
        ),
    )

    private object NoInbox : InboxActions {
        override fun open(conversation: Conversation) {}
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

    private fun awake() = rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }

    @Test
    fun mergingWhileOnTheLastTab() {
        var merge by mutableStateOf(false)
        awake()
        rule.setContent { ChitthiTheme { InboxScreen(state, NoInbox, remember { SnackbarHostState() }, merge = merge) } }
        rule.onNodeWithText("Unknown").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Stranger").assertIsDisplayed()
        merge = true
        rule.waitForIdle()
        rule.onNodeWithText("Stranger").assertIsDisplayed()
    }

    @Test
    fun unmergingThenGoingToTheLastTab() {
        var merge by mutableStateOf(true)
        awake()
        rule.setContent { ChitthiTheme { InboxScreen(state, NoInbox, remember { SnackbarHostState() }, merge = merge) } }
        rule.onNodeWithText("Ravi").assertIsDisplayed()
        merge = false
        rule.waitForIdle()
        rule.onNodeWithText("Unknown").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Stranger").assertIsDisplayed()
    }

    @Test
    fun theTabSurvivesTheScreenBeingRemade() {
        val restore = StateRestorationTester(rule)
        awake()
        restore.setContent { ChitthiTheme { InboxScreen(state, NoInbox, remember { SnackbarHostState() }) } }
        rule.onNodeWithText("Promos").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Shop").assertIsDisplayed()
        restore.emulateSavedInstanceStateRestore()
        rule.waitForIdle()
        rule.onNodeWithText("Shop").assertIsDisplayed()
    }
}
