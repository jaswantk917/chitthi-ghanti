package io.github.jaswantk917.chitthi

import io.github.jaswantk917.chitthi.data.Inbox
import io.github.jaswantk917.chitthi.model.Box
import io.github.jaswantk917.chitthi.model.Category
import io.github.jaswantk917.chitthi.model.Message
import io.github.jaswantk917.chitthi.model.SearchTag
import io.github.jaswantk917.chitthi.model.SenderInfo
import io.github.jaswantk917.chitthi.model.Tag
import io.github.jaswantk917.chitthi.model.Verdict
import io.github.jaswantk917.chitthi.send.SmsSender
import io.github.jaswantk917.ghanti.data.ActiveSim
import io.github.jaswantk917.ghanti.data.CallEntry
import io.github.jaswantk917.ghanti.data.Contact
import io.github.jaswantk917.ghanti.data.Home
import io.github.jaswantk917.ghanti.data.Kind
import io.github.jaswantk917.ghanti.data.Memo
import io.github.jaswantk917.ghanti.data.PhoneNumber
import io.github.jaswantk917.ghanti.data.RecentGroup
import io.github.jaswantk917.ghanti.data.RecentRow
import io.github.jaswantk917.ghanti.data.Sims
import io.github.jaswantk917.ghanti.ui.home.excludeDeletedEntries
import io.github.jaswantk917.ghanti.ui.home.filterRecentsByQuery
import io.github.jaswantk917.ghanti.ui.home.talkTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyDriverPolishTest {

    @Test
    fun `SmsSender segmentInfo calculates GSM-7 single, extension, and multipart accurately`() {
        val empty = SmsSender.segmentInfo("")
        assertEquals(0, empty.segments)
        assertEquals(160, empty.remaining)
        assertFalse(empty.unicode)

        val exactOne = SmsSender.segmentInfo("a".repeat(160))
        assertEquals(1, exactOne.segments)
        assertEquals(0, exactOne.remaining)
        assertFalse(exactOne.unicode)

        val twoParts = SmsSender.segmentInfo("a".repeat(161))
        assertEquals(2, twoParts.segments)
        assertEquals(153 * 2 - 161, twoParts.remaining)
        assertFalse(twoParts.unicode)

        // Euro sign costs 2 GSM-7 septets
        val withExt = SmsSender.segmentInfo("€".repeat(80))
        assertEquals(1, withExt.segments)
        assertEquals(0, withExt.remaining)
        assertFalse(withExt.unicode)
        assertEquals(2, SmsSender.segmentInfo("€".repeat(81)).segments)
    }

    @Test
    fun `SmsSender segmentInfo switches to UCS-2 limits for Hindi and emoji`() {
        val hindi70 = SmsSender.segmentInfo("न".repeat(70))
        assertEquals(1, hindi70.segments)
        assertEquals(0, hindi70.remaining)
        assertTrue(hindi70.unicode)

        val hindi71 = SmsSender.segmentInfo("न".repeat(71))
        assertEquals(2, hindi71.segments)
        assertEquals(67 * 2 - 71, hindi71.remaining)
        assertTrue(hindi71.unicode)

        // Emoji surrogate pair = 2 UTF-16 code units -> UCS-2
        val emoji = SmsSender.segmentInfo("Hello 👋")
        assertTrue(emoji.unicode)
        assertEquals(1, emoji.segments)
        assertEquals(70 - "Hello 👋".length, emoji.remaining)
    }

    @Test
    fun `Inbox matchesSearch filters by tag, text, sender subtitle, and phone digits`() {
        val otpMsg = Message("s1", 1, false, 1, "VM-HDFCBK", "Use 482910 to approve ₹1,200 at https://hdfcbank.com", 1000L, Box.Inbox, true)
        val otpSender = SenderInfo("b:HDFC", "HDFC Bank", "HDFCBK", canReply = false)
        val otpVerdict = Verdict(Category.Important, listOf(Tag.Otp("482910"), Tag.Debit("₹1,200")))

        assertTrue(Inbox.matchesSearch(otpMsg, otpSender, otpVerdict, "", SearchTag.Otp))
        assertTrue(Inbox.matchesSearch(otpMsg, otpSender, otpVerdict, "", SearchTag.Money))
        assertTrue(Inbox.matchesSearch(otpMsg, otpSender, otpVerdict, "", SearchTag.Links))
        assertFalse(Inbox.matchesSearch(otpMsg, otpSender, otpVerdict, "", SearchTag.Delivery))
        assertFalse(Inbox.matchesSearch(otpMsg, otpSender, otpVerdict, "", SearchTag.All))
        assertTrue(Inbox.matchesSearch(otpMsg, otpSender, otpVerdict, "HDFCBK", SearchTag.Otp))

        val friendMsg = Message("s2", 2, false, 2, "+91 98765 43210", "See you at 6", 2000L, Box.Inbox, true)
        val friendSender = SenderInfo("p:9876543210", "Asha", "+91 98765 43210", canReply = true, replyAddresses = listOf("+91 98765 43210"))
        val friendVerdict = Verdict(Category.Personal)
        assertTrue(Inbox.matchesSearch(friendMsg, friendSender, friendVerdict, "98765", SearchTag.All))
        assertFalse(Inbox.matchesSearch(friendMsg, friendSender, friendVerdict, "98765", SearchTag.Money))
    }

    @Test
    fun `Home applyPendingStars overrides contact starred state optimistically`() {
        val c1 = Contact(1L, "Asha", null, starred = false, numbers = listOf(PhoneNumber("9000000001", "Mobile")))
        val c2 = Contact(2L, "Ravi", null, starred = true, numbers = listOf(PhoneNumber("9000000002", "Mobile")))
        val out = Home.applyPendingStars(listOf(c1, c2), mapOf(1L to true, 2L to false))
        assertTrue(out[0].starred)
        assertFalse(out[1].starred)
    }

    @Test
    fun `excludeDeletedEntries removes individual call entries or drops empty group`() {
        val e1 = CallEntry(10L, "9000000001", "Asha", Kind.Incoming, 2000L, 60L, false)
        val e2 = CallEntry(11L, "9000000001", "Asha", Kind.Outgoing, 1000L, 30L, false)
        val row = RecentRow(RecentGroup(listOf(e1, e2)), "Asha", null, 1L, null)

        val afterOne = excludeDeletedEntries(listOf(row), setOf(10L))
        assertEquals(1, afterOne.size)
        assertEquals(listOf(11L), afterOne.single().group.entries.map { it.id })

        val afterBoth = excludeDeletedEntries(listOf(row), setOf(10L, 11L))
        assertTrue(afterBoth.isEmpty())
    }

    @Test
    fun `filterRecentsByQuery matches name, digits, and memo`() {
        val e1 = CallEntry(1L, "+91 98765 43210", "Asha", Kind.Incoming, 2000L, 60L, false)
        val e2 = CallEntry(2L, "9111122222", null, Kind.Incoming, 1000L, 20L, false)
        val r1 = RecentRow(RecentGroup(listOf(e1)), "Asha", null, 1L, null)
        val r2 = RecentRow(RecentGroup(listOf(e2)), null, null, null, null, memos = mapOf(2L to Memo("9111122222", 1000L, "Plumber", "Kitchen tap")))

        assertEquals(listOf(r1), filterRecentsByQuery(listOf(r1, r2), "asha"))
        assertEquals(listOf(r1), filterRecentsByQuery(listOf(r1, r2), "98765"))
        assertEquals(listOf(r2), filterRecentsByQuery(listOf(r1, r2), "plumber"))
        assertEquals(listOf(r2), filterRecentsByQuery(listOf(r1, r2), "kitchen"))
    }

    @Test
    fun `talkTime formats seconds, minutes with seconds, exact minutes, and hours accurately`() {
        assertEquals("45s", talkTime(45))
        assertEquals("1m 55s", talkTime(115))
        assertEquals("2 min", talkTime(120))
        assertEquals("1h", talkTime(3600))
        assertEquals("1h 25m", talkTime(5100))
    }

    @Test
    fun `Sims match returns null on single SIM and matches subscription ID on dual SIM`() {
        val sim1 = ActiveSim(1, 101, "Jio", null, 0, null)
        val sim2 = ActiveSim(2, 202, "Airtel", null, 0, null)
        assertNull(Sims.match("101", listOf(sim1)))
        assertEquals(sim2, Sims.match("202", listOf(sim1, sim2)))
        assertEquals(sim1, Sims.match("sub_101", listOf(sim1, sim2)))
        assertNull(Sims.match(null, listOf(sim1, sim2)))
    }
}
