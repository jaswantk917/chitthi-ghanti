package io.github.jaswantk917.chitthi

import io.github.jaswantk917.chitthi.model.Box
import io.github.jaswantk917.chitthi.model.Category
import io.github.jaswantk917.chitthi.model.Category.Important
import io.github.jaswantk917.chitthi.model.Category.Personal
import io.github.jaswantk917.chitthi.model.Category.Promotions
import io.github.jaswantk917.chitthi.model.Category.Unknown
import io.github.jaswantk917.chitthi.model.Conversation
import io.github.jaswantk917.chitthi.model.Message
import io.github.jaswantk917.chitthi.model.SenderInfo
import io.github.jaswantk917.chitthi.model.Verdict
import io.github.jaswantk917.chitthi.ui.inbox.InboxTabs
import org.junit.Assert.assertEquals
import org.junit.Test

class InboxTabsTest {
    private fun chat(key: String, category: Category, date: Long, pinned: Boolean = false, unread: Int = 0): Conversation {
        val message = Message(key = "s$date", id = date, isMms = false, threadId = date, address = "+919000000099", body = "hi", date = date, box = Box.Inbox, read = unread == 0)
        return Conversation(key, category, SenderInfo(key, key, null, canReply = true), message, Verdict(category), unread, pinned)
    }

    @Test
    fun theUsualOrder() = assertEquals(listOf(Important, Personal, Promotions, Unknown), InboxTabs.tabs(merge = false, personalFirst = false))

    @Test
    fun personalCanComeFirst() = assertEquals(listOf(Personal, Important, Promotions, Unknown), InboxTabs.tabs(merge = false, personalFirst = true))

    @Test
    fun mergedThereIsNoPersonalTab() {
        assertEquals(listOf(Important, Promotions, Unknown), InboxTabs.tabs(merge = true, personalFirst = false))
        assertEquals(listOf(Important, Promotions, Unknown), InboxTabs.tabs(merge = true, personalFirst = true))
    }

    private val all = mapOf(
        Important to listOf(chat("bank", Important, 4), chat("otp", Important, 1)),
        Personal to listOf(chat("ravi", Personal, 2, pinned = true), chat("maa", Personal, 3)),
        Promotions to listOf(chat("shop", Promotions, 5)),
    )

    @Test
    fun mergedImportantHoldsBothPinnedFirstThenNewest() =
        assertEquals(listOf("ravi", "bank", "maa", "otp"), InboxTabs.of(all, Important, merge = true).map { it.senderKey })

    @Test
    fun unmergedImportantHoldsOnlyImportant() =
        assertEquals(listOf("bank", "otp"), InboxTabs.of(all, Important, merge = false).map { it.senderKey })

    @Test
    fun otherTabsDontChangeWhenMerged() =
        assertEquals(listOf("shop"), InboxTabs.of(all, Promotions, merge = true).map { it.senderKey })

    @Test
    fun markingMergedImportantReadCoversBoth() {
        assertEquals(listOf(Important, Personal), InboxTabs.members(Important, merge = true))
        assertEquals(listOf(Important), InboxTabs.members(Important, merge = false))
        assertEquals(listOf(Unknown), InboxTabs.members(Unknown, merge = true))
    }
}
