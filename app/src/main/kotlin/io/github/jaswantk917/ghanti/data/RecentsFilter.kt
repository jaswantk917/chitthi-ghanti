package io.github.jaswantk917.ghanti.data

import io.github.jaswantk917.ghanti.signals.DeliveryRules
import kotlin.math.abs

/** Quick filters for Ghanti's Recents list. [Recorded] is surfaced only when Tring++ is installed. */
enum class RecentsFilter(val label: String) {
    All("All"),
    Missed("Missed"),
    Silenced("Silenced"),
    Unknown("Unknown"),
    Deliveries("Deliveries"),
    Recorded("Recorded"),
    Notes("Notes"),
    ;

    companion object {
        fun available(hasRecorder: Boolean): List<RecentsFilter> =
            if (hasRecorder) entries else entries.filter { it != Recorded }
    }
}

/** Pure filtering and delivery-hiding rules for Ghanti Recents. */
object RecentsFiltering {
    /** Delivery & ride calls stay visible in default Recents for two hours so active riders are easy to call back. */
    const val DELIVERY_GRACE_MS = 2 * 60 * 60_000L

    /** Whether a confirmed label describes a delivery or ride rather than a regular person. */
    fun isDeliveryLabel(tag: String): Boolean {
        val clean = tag.trim()
        if (clean.isEmpty()) return false
        return DeliveryRules.isRide(clean) ||
            clean.equals(DeliveryRules.DELIVERY, ignoreCase = true) ||
            clean.endsWith(" delivery", ignoreCase = true) ||
            clean.endsWith(" driver", ignoreCase = true) ||
            clean.equals("Courier", ignoreCase = true) ||
            clean.equals("Rider", ignoreCase = true)
    }

    /** Whether [row] itself carries a delivery/ride signal (never true for a saved contact). */
    fun isDirectDelivery(row: RecentRow): Boolean {
        if (row.contactId != null) return false
        // An explicit label confirmed by the user overrides any earlier guess.
        row.label?.let { return isDeliveryLabel(it) }
        if (row.outcome?.guess != null) return true
        if (row.before != null && isDeliveryLabel(row.before)) return true
        if (row.name != null && DeliveryRules.brandIn(row.name) != null) return true
        return false
    }

    /** Calls Ghanti silenced that were not answered. */
    fun isSilenced(row: RecentRow): Boolean =
        row.outcome?.rang == false &&
            row.group.latest.kind != Kind.Incoming &&
            row.group.latest.kind != Kind.Outgoing

    /** Calls that rang out loud and were missed. */
    fun isMissed(row: RecentRow): Boolean =
        row.group.latest.kind == Kind.Missed && row.outcome?.rang != false

    /** Calls that have a non-blank note written by the user. */
    fun hasNote(row: RecentRow): Boolean =
        row.memos.values.any { it.note.isNotBlank() }

    /**
     * Filters [rows] by [filter] and optionally hides delivery/ride rows older than [DELIVERY_GRACE_MS].
     *
     * Also recognises same-window callbacks to a delivery rider (e.g. an outgoing call made right
     * after a missed Blinkit call) so both rows hide and filter together cleanly.
     */
    fun apply(
        rows: List<RecentRow>,
        filter: RecentsFilter,
        hideOldDeliveries: Boolean,
        now: Long,
    ): List<RecentRow> {
        val directDeliveries = rows.mapNotNull { row ->
            if (!isDirectDelivery(row)) return@mapNotNull null
            val key = DeliveryRules.last10(row.group.number)
            if (key.length < 10) null else key to row.group.latest.date
        }
        return rows.filter { row ->
            val delivery = isDelivery(row, directDeliveries)
            val hiddenOldDelivery = hideOldDeliveries && delivery && (now - row.group.latest.date > DELIVERY_GRACE_MS)
            when (filter) {
                RecentsFilter.All -> !hiddenOldDelivery
                RecentsFilter.Missed -> isMissed(row) && !hiddenOldDelivery
                RecentsFilter.Silenced -> isSilenced(row) && !hiddenOldDelivery
                RecentsFilter.Unknown -> row.contactId == null && !hiddenOldDelivery
                RecentsFilter.Deliveries -> delivery
                RecentsFilter.Recorded -> row.recordings.isNotEmpty()
                RecentsFilter.Notes -> hasNote(row)
            }
        }
    }

    private fun isDelivery(row: RecentRow, directDeliveries: List<Pair<String, Long>>): Boolean {
        if (row.contactId != null) return false
        row.label?.let { return isDeliveryLabel(it) }
        if (isDirectDelivery(row)) return true
        val key = DeliveryRules.last10(row.group.number)
        if (key.length < 10) return false
        val at = row.group.latest.date
        return directDeliveries.any { (num, seenAt) -> num == key && abs(at - seenAt) <= DELIVERY_GRACE_MS }
    }

    fun emptyLabel(filter: RecentsFilter): String = when (filter) {
        RecentsFilter.All -> "No calls yet"
        RecentsFilter.Missed -> "No missed calls"
        RecentsFilter.Silenced -> "No silenced calls"
        RecentsFilter.Unknown -> "No unknown calls"
        RecentsFilter.Deliveries -> "No delivery calls"
        RecentsFilter.Recorded -> "No recorded calls"
        RecentsFilter.Notes -> "No calls with notes"
    }
}
