package io.github.jaswantk917.ghanti.data

import io.github.jaswantk917.ghanti.screen.Outcome
import io.github.jaswantk917.ghanti.signals.Guess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentsFilterTest {
    private val now = 1_750_000_000_000L
    private val minute = 60_000L
    private val hour = 60 * minute
    private var nextId = 1L

    private fun row(
        number: String,
        kind: Kind = Kind.Incoming,
        at: Long = now - 10 * minute,
        name: String? = null,
        contactId: Long? = null,
        outcome: Outcome? = null,
        memoLabel: String? = null,
        memoNote: String = "",
        before: String? = null,
        recorded: Boolean = false,
    ): RecentRow {
        val id = nextId++
        val entry = CallEntry(id, number, name, kind, at, if (kind == Kind.Missed) 0 else 45, false)
        val memos = if (memoLabel != null || memoNote.isNotBlank()) {
            mapOf(id to Memo(number.takeLast(10), at, memoLabel, memoNote))
        } else {
            emptyMap()
        }
        val recordings = if (recorded) {
            mapOf(id to CallRecording(id, at, 45_000L))
        } else {
            emptyMap()
        }
        return RecentRow(
            group = RecentGroup(listOf(entry)),
            name = name,
            photo = null,
            contactId = contactId,
            outcome = outcome,
            memos = memos,
            before = before,
            recordings = recordings,
        )
    }

    @Test
    fun `Recorded filter appears only when Tring++ is installed`() {
        assertFalse(RecentsFilter.Recorded in RecentsFilter.available(hasRecorder = false))
        assertTrue(RecentsFilter.Recorded in RecentsFilter.available(hasRecorder = true))
        assertEquals(
            listOf(
                RecentsFilter.All,
                RecentsFilter.Missed,
                RecentsFilter.Silenced,
                RecentsFilter.Unknown,
                RecentsFilter.Deliveries,
                RecentsFilter.Recorded,
                RecentsFilter.Notes,
            ),
            RecentsFilter.available(hasRecorder = true),
        )
    }

    @Test
    fun `hideOldDeliveries keeps fresh deliveries and rides for two hours and hides older ones`() {
        val freshDelivery = row(
            number = "9000000001",
            at = now - 90 * minute,
            outcome = Outcome("9000000001", now - 90 * minute, rang = true, guess = Guess("Probably Blinkit delivery", brands = listOf("Blinkit"))),
        )
        val exactBoundary = row(
            number = "9000000002",
            at = now - 2 * hour,
            outcome = Outcome("9000000002", now - 2 * hour, rang = true, guess = Guess("Probably Uber driver", ride = true, brands = listOf("Uber"))),
        )
        val oldDelivery = row(
            number = "9000000003",
            at = now - 2 * hour - 1_000L,
            outcome = Outcome("9000000003", now - 2 * hour - 1_000L, rang = true, guess = Guess("Probably Swiggy delivery", brands = listOf("Swiggy"))),
        )
        val oldRideConfirmed = row(
            number = "9000000004",
            at = now - 5 * hour,
            memoLabel = "Rapido driver",
        )
        val oldPriorDelivery = row(
            number = "9000000005",
            at = now - 6 * hour,
            before = "Zomato delivery",
        )
        val oldContactNamedAmazon = row(
            number = "9000000006",
            at = now - 10 * hour,
            name = "Amazon Priya",
            contactId = 42L,
        )
        val all = listOf(freshDelivery, exactBoundary, oldDelivery, oldRideConfirmed, oldPriorDelivery, oldContactNamedAmazon)

        assertEquals(all, RecentsFiltering.apply(all, RecentsFilter.All, hideOldDeliveries = false, now = now))
        assertEquals(
            listOf(freshDelivery, exactBoundary, oldContactNamedAmazon),
            RecentsFiltering.apply(all, RecentsFilter.All, hideOldDeliveries = true, now = now),
        )
        assertEquals(
            listOf(freshDelivery, exactBoundary, oldDelivery, oldRideConfirmed, oldPriorDelivery),
            RecentsFiltering.apply(all, RecentsFilter.Deliveries, hideOldDeliveries = true, now = now),
        )
    }

    @Test
    fun `callback to a delivery rider hides and filters with the delivery call`() {
        val riderNumber = "+91 98765 00123"
        val missedDelivery = row(
            number = riderNumber,
            kind = Kind.Missed,
            at = now - 3 * hour - 5 * minute,
            outcome = Outcome("9876500123", now - 3 * hour - 5 * minute, rang = true, guess = Guess("Probably Blinkit delivery", brands = listOf("Blinkit"))),
        )
        val callback = row(
            number = riderNumber,
            kind = Kind.Outgoing,
            at = now - 3 * hour,
        )
        val rows = listOf(callback, missedDelivery)

        assertTrue(RecentsFiltering.apply(rows, RecentsFilter.All, hideOldDeliveries = true, now = now).isEmpty())
        assertEquals(rows, RecentsFiltering.apply(rows, RecentsFilter.Deliveries, hideOldDeliveries = true, now = now))
    }

    @Test
    fun `relabeling a wrongly guessed delivery as a person keeps it out of deliveries`() {
        val wrongGuess = row(
            number = "9123456789",
            at = now - 5 * hour,
            outcome = Outcome("9123456789", now - 5 * hour, rang = true, guess = Guess("Probably Zomato delivery", brands = listOf("Zomato"))),
            memoLabel = "Plumber",
        )
        assertEquals(listOf(wrongGuess), RecentsFiltering.apply(listOf(wrongGuess), RecentsFilter.All, hideOldDeliveries = true, now = now))
        assertTrue(RecentsFiltering.apply(listOf(wrongGuess), RecentsFilter.Deliveries, hideOldDeliveries = true, now = now).isEmpty())
    }

    @Test
    fun `each category filter selects the right rows`() {
        val contact = row("9000000010", kind = Kind.Incoming, name = "Asha", contactId = 1L, recorded = true)
        val missedContact = row("9000000011", kind = Kind.Missed, name = "Mummy", contactId = 2L)
        val silencedStranger = row(
            "9000000012",
            kind = Kind.Missed,
            outcome = Outcome("9000000012", now - 10 * minute, rang = false, guess = null),
        )
        val strangerWithNote = row("9000000013", kind = Kind.Incoming, memoNote = "Callback at 6 pm")
        val strangerWithLabelOnly = row("9000000014", kind = Kind.Incoming, memoLabel = "Electrician")
        val oldRecordedDelivery = row(
            "9000000015",
            kind = Kind.Incoming,
            at = now - 4 * hour,
            outcome = Outcome("9000000015", now - 4 * hour, rang = true, guess = Guess("Probably Zepto delivery", brands = listOf("Zepto"))),
            recorded = true,
            memoNote = "Left at gate",
        )
        val all = listOf(contact, missedContact, silencedStranger, strangerWithNote, strangerWithLabelOnly, oldRecordedDelivery)

        assertEquals(listOf(missedContact), RecentsFiltering.apply(all, RecentsFilter.Missed, hideOldDeliveries = true, now = now))
        assertEquals(listOf(silencedStranger), RecentsFiltering.apply(all, RecentsFilter.Silenced, hideOldDeliveries = true, now = now))
        assertEquals(
            listOf(silencedStranger, strangerWithNote, strangerWithLabelOnly),
            RecentsFiltering.apply(all, RecentsFilter.Unknown, hideOldDeliveries = true, now = now),
        )
        assertEquals(listOf(oldRecordedDelivery), RecentsFiltering.apply(all, RecentsFilter.Deliveries, hideOldDeliveries = true, now = now))
        assertEquals(listOf(contact, oldRecordedDelivery), RecentsFiltering.apply(all, RecentsFilter.Recorded, hideOldDeliveries = true, now = now))
        assertEquals(listOf(strangerWithNote, oldRecordedDelivery), RecentsFiltering.apply(all, RecentsFilter.Notes, hideOldDeliveries = true, now = now))
    }
}
