package io.github.jaswantk917.hub

import io.github.jaswantk917.chitthi.model.Box
import io.github.jaswantk917.chitthi.model.Category
import io.github.jaswantk917.chitthi.model.Conversation
import io.github.jaswantk917.chitthi.model.Message
import io.github.jaswantk917.chitthi.model.SenderInfo
import io.github.jaswantk917.chitthi.model.Verdict
import io.github.jaswantk917.ghanti.data.CallEntry
import io.github.jaswantk917.ghanti.data.Contact
import io.github.jaswantk917.ghanti.data.Kind
import io.github.jaswantk917.ghanti.data.PhoneNumber
import io.github.jaswantk917.ghanti.data.RecentGroup
import io.github.jaswantk917.ghanti.data.RecentRow
import io.github.jaswantk917.ghanti.signals.DeliveryRules
import io.github.jaswantk917.ghanti.signals.Signal
import io.github.jaswantk917.ghanti.signals.Strength
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.MonthDay

class HubModelTest {

    @Test
    fun missedSetupItemsOnlyIncludeUnconfiguredSystemSetup() {
        val allMissing = missedSetupItems(
            sides = Sides(sms = false, phone = false, screening = false),
            hasPermissions = false,
            readsNotifications = false,
            showsOverLock = false,
        )
        assertEquals(
            listOf(
                MissedSetupItem.DefaultPhone,
                MissedSetupItem.DefaultSms,
                MissedSetupItem.Permissions,
                MissedSetupItem.CallScreening,
                MissedSetupItem.DeliveryAlerts,
            ),
            allMissing,
        )

        val partial = missedSetupItems(
            sides = Sides(sms = true, phone = true, screening = true),
            hasPermissions = true,
            readsNotifications = true,
            showsOverLock = false,
        )
        assertEquals(listOf(MissedSetupItem.FullScreenIncoming), partial)

        val complete = missedSetupItems(
            sides = Sides(sms = true, phone = true, screening = true),
            hasPermissions = true,
            readsNotifications = true,
            showsOverLock = true,
        )
        assertTrue(complete.isEmpty())
    }

    @Test
    fun hubPeoplePrioritizesAttentionThenBirthdayThenFavoritesThenRecents() {
        val today = LocalDate.of(2026, 12, 31)
        val starred = Contact(1, "Asha", null, starred = true, numbers = listOf(PhoneNumber("+919000000001", "Mobile")))
        val missedPerson = Contact(2, "Ravi", null, starred = false, numbers = listOf(PhoneNumber("+919000000002", "Mobile")))
        val birthdayPerson = Contact(3, "Neha", null, starred = false, numbers = listOf(PhoneNumber("+919000000003", "Mobile")), birthday = MonthDay.of(12, 31))
        val unused = Contact(4, "Zed", null, starred = false, numbers = listOf(PhoneNumber("+919000000004", "Mobile")))

        val missedRow = RecentRow(
            group = RecentGroup(
                entries = listOf(CallEntry(1, "+919000000002", "Ravi", Kind.Missed, 10_000L, 0, false)),
            ),
            name = "Ravi",
            photo = null,
            contactId = 2,
            outcome = null,
        )

        val people = buildHubPeople(
            contacts = listOf(unused, starred, birthdayPerson, missedPerson),
            recents = listOf(missedRow),
            conversations = emptyMap(),
            usual = emptyMap(),
            today = today,
        )

        assertEquals(listOf("Ravi", "Neha", "Asha"), people.map { it.name })
        assertTrue(people[0].hasMissedCall)
        assertTrue(people[1].birthday)
    }

    @Test
    fun hubActivityMergesUnreadChatsAndMissedCallsNewestFirst() {
        val convo = Conversation(
            senderKey = "p:+919000000001",
            category = Category.Personal,
            sender = SenderInfo("p:+919000000001", "Asha", null, canReply = true, replyAddresses = listOf("+919000000001"), isContact = true),
            latest = Message("s1", 1, isMms = false, threadId = 1, address = "+919000000001", body = "Reached home?", date = 20_000L, box = Box.Inbox, read = false),
            latestVerdict = Verdict(Category.Personal),
            unread = 1,
            pinned = false,
        )
        val missed = RecentRow(
            group = RecentGroup(
                entries = listOf(CallEntry(2, "+919000000002", "Ravi", Kind.Missed, 30_000L, 0, false)),
            ),
            name = "Ravi",
            photo = null,
            contactId = 2,
            outcome = null,
        )

        val feed = buildHubActivity(
            recents = listOf(missed),
            conversations = mapOf(Category.Personal to listOf(convo)),
        )

        assertEquals(2, feed.size)
        assertTrue(feed[0] is HubActivityItem.RecentCall)
        assertTrue(feed[1] is HubActivityItem.UnreadChat)
    }

    @Test
    fun dismissedAndExpiredDeliveriesNeverSurfaceInHubSubtitle() {
        val now = 1_767_200_000_000L
        val raw = listOf(
            // Dismissed by user (Strength.Done after Live)
            Signal("Uber", Strength.Live, now - 20 * 60_000L),
            Signal("Uber", Strength.Done, now - 5 * 60_000L),
            // Expired (> 90 min ago)
            Signal("Amazon", Strength.Live, now - 3 * 3_600_000L),
        )
        val active = DeliveryRules.active(raw, now)
        assertTrue(active.isEmpty())
        assertEquals(
            "All caught up",
            hubStatusSubtitle(active, unreadTotal = 0, missedCount = 0, missedSetupCount = 0),
        )
    }

    @Test
    fun statusSubtitlePrioritizesLiveDeliveryThenAttentionThenSetup() {
        assertEquals(
            "Swiggy on the way",
            hubStatusSubtitle(
                expecting = listOf(Signal("Swiggy", Strength.Live, 1_000L)),
                unreadTotal = 3,
                missedCount = 1,
                missedSetupCount = 2,
            ),
        )
        assertEquals(
            "3 unread · 1 missed",
            hubStatusSubtitle(emptyList(), unreadTotal = 3, missedCount = 1, missedSetupCount = 2),
        )
        assertEquals(
            "2 setup steps left",
            hubStatusSubtitle(emptyList(), unreadTotal = 0, missedCount = 0, missedSetupCount = 2),
        )
        assertEquals(
            "All caught up",
            hubStatusSubtitle(emptyList(), unreadTotal = 0, missedCount = 0, missedSetupCount = 0),
        )
    }

    @Test
    fun otpWindowLabelsMatchSettingsSheetChoices() {
        assertEquals("Never", otpWindowLabel(0))
        assertEquals("15 min", otpWindowLabel(15))
        assertEquals("1 hr", otpWindowLabel(60))
        assertEquals("1 day", otpWindowLabel(1440))
    }
}
