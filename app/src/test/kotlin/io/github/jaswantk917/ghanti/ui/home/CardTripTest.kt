package io.github.jaswantk917.ghanti.ui.home

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Rect
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** The picture flying from the face you tapped into the card lands where the card's own picture is, with no snap. */
class CardTripTest {
    // the face low on the screen, the card's picture at the top: some 900 px apart, as on a phone
    private val face = Rect(40f, 1000f, 145f, 1105f)
    private fun trip() = CardTrip("recent:9000000099", face).apply { foot = 2400f }

    /** a frame every 8 ms, as on a 120 Hz screen; [drawn] sees each frame once it's done */
    private class Frames(val drawn: () -> Unit) : MonotonicFrameClock {
        var now = 0L
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            // a frame at a time, as on a phone: whatever else is running gets its turn between them
            yield()
            now += 8_333_333L
            return onFrame(now).also { drawn() }
        }
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Test
    fun theFlightsLastFrameMovesUnderAPixel() {
        val trip = trip()
        // the card's already come to rest, so the picture's handed over as soon as it lands
        trip.rested(0f)
        val seen = mutableListOf<Float>()
        runBlocking(Frames { seen += trip.p.value }) { trip.flyIn(MotionScheme.expressive().slowSpatialSpec()) }
        assertEquals(1f, seen.last())
        assertEquals(CardTrip.Leg.Landed, trip.leg)
        val lastStep = abs(seen.last() - seen[seen.size - 2]) * 900f
        assertTrue("the picture snapped $lastStep px as it landed", lastStep < 1f)
    }

    @Test
    fun theCardSpringingPastWhereItRestsIsNotTheCardGoingDown() {
        val trip = trip()
        var now = 0f
        trip.offset = { now }
        trip.rested(0f)
        trip.leg = CardTrip.Leg.Landed
        assertEquals(1f, trip.up())
        assertFalse("the picture stays out on its own over a card that's up", trip.flying())
        // springing 23 px past where it rests, as it does when it opens
        now = -23f
        assertEquals(1f, trip.up())
        assertFalse(trip.flying())
    }

    @Test
    fun goingDownIsCountedFromWhereItRests() {
        val trip = trip()
        var now = 0f
        trip.offset = { now }
        trip.rested(0f)
        trip.leg = CardTrip.Leg.Landed
        now = 1200f
        assertEquals(0.5f, trip.up(), 0.001f)
        assertTrue(trip.flying())
        now = 2400f
        assertEquals(0f, trip.up())
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Test
    fun scrolledInFlightItFliesOnUntilItLands() {
        val trip = trip()
        // the card's scrolled part way up into its bar before the picture got there
        trip.open = { false }
        runBlocking(Frames {}) {
            val flight = launch { trip.flyIn(MotionScheme.expressive().slowSpatialSpec()) }
            repeat(10) { yield() }
            assertTrue("still on its way, it keeps flying", trip.p.isRunning && trip.flying())
            while (trip.p.isRunning) yield()
            assertFalse("landed, the card's own picture takes over", trip.flying())
            flight.cancel()
        }
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Test
    fun thePictureIsHandedOverOnlyOnceTheCardHasRested() {
        val trip = trip()
        trip.offset = { -23f }
        runBlocking(Frames {}) {
            val flight = launch { trip.flyIn(MotionScheme.expressive().slowSpatialSpec()) }
            while (trip.p.isRunning || trip.p.value < 1f) yield()
            yield()
            // landed, still springing: it stays out on its own, right on the card's picture
            assertEquals(CardTrip.Leg.Out, trip.leg)
            assertTrue(trip.flying())
            trip.rested(0f)
            Snapshot.sendApplyNotifications()
            flight.join()
            assertEquals(CardTrip.Leg.Landed, trip.leg)
        }
    }
}
