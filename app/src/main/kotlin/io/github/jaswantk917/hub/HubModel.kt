package io.github.jaswantk917.hub

import android.net.Uri
import io.github.jaswantk917.chitthi.model.Category
import io.github.jaswantk917.chitthi.model.Conversation
import io.github.jaswantk917.ghanti.data.Birthdays
import io.github.jaswantk917.ghanti.data.Contact
import io.github.jaswantk917.ghanti.data.Kind
import io.github.jaswantk917.ghanti.data.RecentRow
import io.github.jaswantk917.ghanti.signals.DeliveryRules
import io.github.jaswantk917.ghanti.signals.Signal
import io.github.jaswantk917.ghanti.signals.Strength
import java.time.LocalDate

internal enum class Side { Chitthi, Ghanti }

internal sealed interface HubRoute {
    data object Features : HubRoute
    data object Manage : HubRoute
}

internal data class Sides(
    val sms: Boolean = false,
    val phone: Boolean = false,
    val screening: Boolean = false,
    val chitthiShown: Boolean = true,
    val ghantiShown: Boolean = true,
) {
    /** why a side can't hide: with no icon, its role would keep working with no way in */
    fun keeps(side: Side): String? = when {
        side == Side.Chitthi && sms -> "It's your SMS app. Choose another one first."
        side == Side.Ghanti && phone -> "It's your phone app. Choose another one first."
        side == Side.Ghanti && screening -> "It's screening your calls. Choose another caller ID app first."
        else -> null
    }

    fun shown(side: Side) = if (side == Side.Chitthi) chitthiShown else ghantiShown
}

internal enum class MissedSetupItem(
    val title: String,
    val detail: String,
    val actionLabel: String,
) {
    DefaultPhone("Ghanti · Default phone app", "Answer calls, call log & photo call screens", "Set"),
    DefaultSms("Chitthi · Default SMS app", "Auto-sort OTPs, banks, people & promos", "Set"),
    Permissions("Contacts, phone & alerts", "Show names, faces, call log & notifications", "Allow"),
    CallScreening("Smart call screening", "Silence unknown & spam callers automatically", "Enable"),
    DeliveryAlerts("Delivery & ride alerts", "Let Swiggy, Zomato & Uber ring through", "Enable"),
    FullScreenIncoming("Full-screen incoming calls", "Show incoming calls right over your lock screen", "Allow"),
    AutoDeleteOtps("Auto-delete old OTPs", "Clean up expired verification codes after 24 hr", "Turn on"),
}

internal fun missedSetupItems(
    sides: Sides,
    hasPermissions: Boolean,
    readsNotifications: Boolean,
    showsOverLock: Boolean,
    otpDeleteAfterMinutes: Int,
): List<MissedSetupItem> = buildList {
    if (!sides.phone) add(MissedSetupItem.DefaultPhone)
    if (!sides.sms) add(MissedSetupItem.DefaultSms)
    if (!hasPermissions) add(MissedSetupItem.Permissions)
    if (!sides.screening) add(MissedSetupItem.CallScreening)
    if (!readsNotifications) add(MissedSetupItem.DeliveryAlerts)
    if (sides.phone && !showsOverLock) add(MissedSetupItem.FullScreenIncoming)
    if (sides.sms && otpDeleteAfterMinutes == 0) add(MissedSetupItem.AutoDeleteOtps)
}

internal data class HubPerson(
    val key: String,
    val contactId: Long?,
    val name: String,
    val number: String,
    val photo: Uri?,
    val birthday: Boolean,
    val hasUnreadSms: Boolean,
    val hasMissedCall: Boolean,
    val senderKey: String?,
)

internal sealed interface HubActivityItem {
    val id: String
    val timestamp: Long

    data class UnreadChat(
        val conversation: Conversation,
    ) : HubActivityItem {
        override val id: String get() = "chat:${conversation.senderKey}"
        override val timestamp: Long get() = conversation.latest.date
    }

    data class RecentCall(
        val row: RecentRow,
    ) : HubActivityItem {
        override val id: String get() = "call:${row.group.key}"
        override val timestamp: Long get() = row.group.latest.date
    }
}

/**
 * Builds the "Your people" horizontal strip from real contacts, recent calls, and personal chats:
 * ranks people with active attention (unread message, missed call, birthday) first, then starred
 * favorites, then recently contacted saved people.
 */
internal fun buildHubPeople(
    contacts: List<Contact>,
    recents: List<RecentRow>,
    conversations: Map<Category, List<Conversation>>,
    usual: Map<Long, String>,
    today: LocalDate = LocalDate.now(),
    limit: Int = 10,
): List<HubPerson> {
    if (contacts.isEmpty()) return emptyList()

    val unreadByLast10 = HashMap<String, Conversation>()
    val personalChats = (conversations[Category.Personal].orEmpty() + conversations[Category.Important].orEmpty())
        .filter { it.sender.key.startsWith("p:") }
    personalChats.forEach { convo ->
        val num = convo.sender.replyAddresses.firstOrNull().orEmpty()
        val last10 = DeliveryRules.last10(num)
        if (last10.isNotEmpty() && convo.unread > 0) {
            unreadByLast10.putIfAbsent(last10, convo)
        }
    }

    val missedByLast10 = HashSet<String>()
    val lastCallTimeByLast10 = HashMap<String, Long>()
    recents.forEach { row ->
        val last10 = DeliveryRules.last10(row.group.number)
        if (last10.isEmpty()) return@forEach
        val latest = row.group.latest
        lastCallTimeByLast10[last10] = maxOf(lastCallTimeByLast10[last10] ?: 0L, latest.date)
        if (latest.kind == Kind.Missed) missedByLast10.add(last10)
    }

    val lastChatTimeByLast10 = HashMap<String, Long>()
    val senderKeyByLast10 = HashMap<String, String>()
    personalChats.forEach { convo ->
        val last10 = DeliveryRules.last10(convo.sender.replyAddresses.firstOrNull().orEmpty())
        if (last10.isNotEmpty()) {
            lastChatTimeByLast10[last10] = maxOf(lastChatTimeByLast10[last10] ?: 0L, convo.latest.date)
            senderKeyByLast10.putIfAbsent(last10, convo.senderKey)
        }
    }

    data class Ranked(val person: HubPerson, val priority: Int, val recency: Long)

    val ranked = contacts.mapNotNull { contact ->
        val chosen = contact.usualNumber(usual[contact.id]) ?: contact.numbers.firstOrNull() ?: return@mapNotNull null
        val keys = contact.numbers.map { DeliveryRules.last10(it.number) }.filter { it.isNotEmpty() }
        val unread = keys.firstNotNullOfOrNull { unreadByLast10[it] }
        val missed = keys.any { it in missedByLast10 }
        val birthday = Birthdays.isToday(contact.birthday, today)
        val recency = keys.maxOfOrNull { maxOf(lastCallTimeByLast10[it] ?: 0L, lastChatTimeByLast10[it] ?: 0L) } ?: 0L
        val senderKey = unread?.senderKey ?: keys.firstNotNullOfOrNull { senderKeyByLast10[it] }
        val priority = when {
            unread != null || missed -> 3
            birthday -> 2
            contact.starred -> 1
            recency > 0L -> 0
            else -> -1
        }
        if (priority < 0) return@mapNotNull null
        Ranked(
            person = HubPerson(
                key = "c:${contact.id}",
                contactId = contact.id,
                name = contact.name,
                number = chosen.number,
                photo = contact.photo,
                birthday = birthday,
                hasUnreadSms = unread != null,
                hasMissedCall = missed,
                senderKey = senderKey,
            ),
            priority = priority,
            recency = recency,
        )
    }

    return ranked
        .sortedWith(compareByDescending<Ranked> { it.priority }.thenByDescending { it.recency }.thenBy { it.person.name.lowercase() })
        .take(limit)
        .map { it.person }
}

/**
 * Builds the compact cross-app activity feed (unread personal/important chats + recent missed calls,
 * or latest calls if none missed), sorted newest first.
 */
internal fun buildHubActivity(
    recents: List<RecentRow>,
    conversations: Map<Category, List<Conversation>>,
    limit: Int = 4,
): List<HubActivityItem> {
    val unreadChats = (conversations[Category.Personal].orEmpty() + conversations[Category.Important].orEmpty())
        .filter { it.unread > 0 }
        .distinctBy { it.senderKey }
        .map { HubActivityItem.UnreadChat(it) }

    val missedCalls = recents
        .filter { it.group.latest.kind == Kind.Missed }
        .take(limit)
        .map { HubActivityItem.RecentCall(it) }

    val combined = (unreadChats + missedCalls).sortedByDescending { it.timestamp }
    if (combined.isNotEmpty()) return combined.take(limit)

    // When everything is caught up, surface at most 2 latest calls if available so the hub stays alive
    return recents.take(2).map { HubActivityItem.RecentCall(it) }
}

internal fun hubStatusSubtitle(
    expecting: List<Signal>,
    unreadTotal: Int,
    missedCount: Int,
    missedSetupCount: Int,
): String {
    val live = expecting.filter { it.strength == Strength.Live }
    if (live.isNotEmpty()) {
        val brand = live.maxBy { it.at }.brand.let { if (it == DeliveryRules.DELIVERY) "A delivery" else it }
        return "$brand on the way · strangers ring"
    }
    val attention = buildList {
        if (unreadTotal > 0) add("$unreadTotal unread")
        if (missedCount > 0) add("$missedCount missed")
    }
    if (attention.isNotEmpty()) return attention.joinToString(" · ")
    if (missedSetupCount > 0) return if (missedSetupCount == 1) "1 feature left to set up" else "$missedSetupCount features left to set up"
    return "All caught up · On-device"
}

internal fun otpWindowLabel(minutes: Int): String = when (minutes) {
    0 -> "Off"
    60 -> "After 1 hr"
    24 * 60 -> "After 24 hr"
    7 * 24 * 60 -> "After 7 days"
    else -> "On"
}

internal fun nextOtpWindowMinutes(current: Int): Int = when (current) {
    0 -> 24 * 60
    24 * 60 -> 60
    60 -> 7 * 24 * 60
    else -> 0
}
