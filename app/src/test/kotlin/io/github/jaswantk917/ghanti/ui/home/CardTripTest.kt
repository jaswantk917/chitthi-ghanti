package io.github.jaswantk917.ghanti.ui.home

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.BroadcastFrameClock
import kotlinx.coroutines.CoroutineScope
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.animation.core.Animatable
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
    private fun trip() = CardTrip("recent:9000000099", face)

    /**
     * A frame every 8 ms, as on a 120 Hz screen, to everything waiting on one at once, as a phone's frame clock does;
     * [drawn] sees each frame once it's done
     */
    private fun <T> frames(drawn: () -> Unit, block: suspend CoroutineScope.() -> T): T {
        val clock = BroadcastFrameClock()
        return runBlocking(clock) {
            var now = 0L
            val ticking = launch {
                while (true) {
                    // whatever else is running gets its turn between frames, and waits on the next one
                    repeat(6) { yield() }
                    if (!clock.hasAwaiters) continue
                    now += 8_333_333L
                    clock.sendFrame(now)
                    drawn()
                }
            }
            try { block() } finally { ticking.cancel() }
        }
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Test
    fun theFlightsLastFrameMovesUnderAPixel() {
        val trip = trip()
        // the card's already come to rest, so the picture's handed over as soon as it lands
        trip.rested(0f)
        val seen = mutableListOf<Float>()
        frames({ seen += trip.p.value }) { trip.flyIn(MotionScheme.expressive().slowSpatialSpec()) }
        assertEquals(1f, seen.last())
        assertEquals(CardTrip.Leg.Landed, trip.leg)
        val lastStep = abs(seen.last() - seen[seen.size - 2]) * 900f
        assertTrue("the picture snapped $lastStep px as it landed", lastStep < 1f)
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Test
    fun scrolledInFlightItFliesOnUntilItLands() {
        val trip = trip()
        // the card's scrolled part way up into its bar before the picture got there
        trip.open = { false }
        frames({}) {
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
        frames({}) {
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

    // the card's picture where the card rests, as on a phone: the full width, under the status bar
    private val inCard = Rect(0f, 110f, 1080f, 950f)

    /** how far [at] is off the straight line from [a] to [b] */
    private fun offLine(at: Offset, a: Offset, b: Offset): Float {
        val d = b - a
        return abs(d.x * (at.y - a.y) - d.y * (at.x - a.x)) / d.getDistance()
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Test
    fun goingHomeItFliesStraightIntoTheFaceWhateverTheCardDoes() {
        val trip = trip()
        var top = inCard.top
        trip.card = { Drawn(inCard.translate(0f, top - inCard.top), radius = 96f) }
        trip.rested(0f)
        trip.leg = CardTrip.Leg.Landed
        val from = trip.rect().center
        val seen = mutableListOf<Offset>()
        // the card falls away fast and goes on creeping off the screen long after: none of that's the picture's
        frames({ top += 150f; seen += trip.rect().center }) { trip.flyHome(MotionScheme.expressive().defaultSpatialSpec()) }
        val worst = seen.maxOf { offLine(it, from, face.center) }
        assertTrue("off the straight line home by $worst px", worst < 1f)
        // no further past the face than the spring's own little bounce
        val trip2 = (from - face.center).getDistance()
        val past = seen.maxOf { if ((it - from).getDistance() > trip2) (it - face.center).getDistance() else 0f }
        assertTrue("past the face by $past px", past < trip2 * 0.02f)
        // there in about half a second, not crawling in
        val near = seen.indexOfFirst { (it - face.center).getDistance() < 2f && seen.drop(seen.indexOf(it)).all { s -> (s - face.center).getDistance() < 2f } }
        assertTrue("within 2 px of the face only after ${near * 8} ms", near in 0..72)
        assertEquals(face, trip.rect())
        assertTrue(trip.isHome())
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Test
    fun goingHomeFromTheBarItLeavesFromTheBarsPicture() {
        val trip = trip()
        val bar = Drawn(Rect(52f, 44f, 172f, 164f), radius = 60f, shade = 0f)
        trip.card = { bar }
        trip.rested(0f)
        trip.leg = CardTrip.Leg.Landed
        val first = mutableListOf<Rect>()
        frames({ first += trip.rect() }) { trip.flyHome(MotionScheme.expressive().defaultSpatialSpec()) }
        val step = (first.first().center - bar.box.center).getDistance()
        assertTrue("left the bar's picture with a $step px hop", step < 40f)
        assertEquals(face, trip.rect())
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Test
    fun comingUpItHeadsStraightForWhereTheCardWillRest() {
        for (faceTop in listOf(1000f, 300f)) {
            val face = Rect(40f, faceTop, 145f, faceTop + 105f)
            val trip = CardTrip("recent:9000000099", face)
            // the card's sheet springs up from the foot of the screen, its top heading for the top of its window
            val sheet = Animatable(2400f)
            trip.card = { Drawn(inCard.translate(0f, sheet.value), radius = 96f) }
            trip.toRest = { -sheet.value }
            val seen = mutableListOf<Offset>()
            frames({ seen += trip.rect().center }) {
                launch { sheet.animateTo(0f, MotionScheme.expressive().defaultSpatialSpec()); trip.rested(0f); Snapshot.sendApplyNotifications() }
                trip.flyIn(MotionScheme.expressive().slowSpatialSpec())
            }
            // near enough the straight line from the face to where the card's picture rests: never down toward the
            // card while it's still far below, only a little with it as it springs past where it rests
            val off = seen.maxOf { offLine(it, face.center, inCard.center) }
            assertTrue("from a face at $faceTop it strayed $off px off the straight line up", off < 25f)
            val below = seen.maxOf { it.y } - maxOf(face.center.y, inCard.center.y)
            assertTrue("from a face at $faceTop it went $below px below both ends", below < 2f)
            assertEquals(inCard, trip.rect())
            assertEquals(CardTrip.Leg.Landed, trip.leg)
        }
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Test
    fun caughtOnItsWayDownItGoesBackIntoTheCard() {
        val trip = trip()
        trip.card = { Drawn(inCard, radius = 96f) }
        trip.rested(0f)
        trip.leg = CardTrip.Leg.Landed
        val seen = mutableListOf<Offset>()
        frames({ seen += trip.rect().center }) {
            val going = launch { trip.flyHome(MotionScheme.expressive().defaultSpatialSpec()) }
            repeat(12) { yield() }
            going.cancel()
            trip.flyBack(MotionScheme.expressive().defaultSpatialSpec())
        }
        val steps = seen.zipWithNext { a, b -> (b - a).getDistance() }
        // turning round is a slowing and a speeding up, never a jump
        assertTrue("it jumped ${steps.max()} px", steps.max() < 60f)
        assertEquals(inCard, trip.rect())
        assertEquals(CardTrip.Leg.Landed, trip.leg)
        assertFalse(trip.flying())
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Test
    fun letGoOfItSetsOffAsFastAsTheFingerLeftIt() {
        val low = Rect(0f, 500f, 1080f, 1340f)
        /** where it is each frame going home, thrown at [fling] */
        fun setOff(fling: Offset): List<Offset> {
            val trip = trip()
            trip.card = { Drawn(low, radius = 96f) }
            trip.rested(0f)
            trip.leg = CardTrip.Leg.Landed
            val seen = mutableListOf(trip.rect().center)
            // let go of mid-frame: by the flight's first frame, it's gone a frame on as it was going
            frames({ seen += trip.rect().center }) { trip.flyHome(MotionScheme.expressive().defaultSpatialSpec(), fling, fling * (8.333f / 1000f)) }
            assertEquals(face, trip.rect())
            return seen
        }
        val frame = 8.333f / 1000f
        // still, there's no frame on: the same start as Back
        val still = setOff(Offset.Zero)
        // straight down, and straight up away from the face: either way it goes on as it was going, then comes home
        for (fling in listOf(Offset(0f, 3000f), Offset(0f, -3000f))) {
            val flung = setOff(fling)
            // an animation's first frame is its start; it's moving by the next
            val more = ((flung[1] - flung[0]) - (still[1] - still[0])) / frame
            assertTrue("thrown at $fling it set off at ${more} more than let go of still", (more - fling).getDistance() < fling.getDistance() * 0.25f)
            val steps = flung.zipWithNext { a, b -> (b - a).getDistance() }
            val jump = steps.zipWithNext { a, b -> abs(b - a) }.max()
            assertTrue("thrown at $fling its speed jumped $jump px a frame", jump < 12f)
        }
    }

    @Test
    fun smallDragOrTinyBounceDoesNotTriggerFalling() {
        val trip = trip()
        trip.rested(0f)
        // dragged only 50 px past rest and moved down on release: must not detach
        trip.letGoAt = 50f
        trip.offset = { 60f }
        assertFalse("small drag must not count as falling", trip.falling())

        // dragged 100 px past rest, but only moved 1 px down: must not detach
        trip.letGoAt = 100f
        trip.offset = { 101f }
        assertFalse("sub-threshold jitter must not count as falling", trip.falling())

        // dragged 100 px past rest and actively falling: counts as falling
        trip.offset = { 104f }
        assertTrue("real downward release counts as falling", trip.falling())
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Test
    fun finishHomeRevealsFaceLingersAndStopsFlying() {
        val trip = trip()
        CardOrigin.leave(trip.key)
        trip.card = { Drawn(inCard, radius = 84f) }
        trip.rested(0f)
        trip.leg = CardTrip.Leg.Landed
        frames({}) {
            trip.flyHome(MotionScheme.expressive().defaultSpatialSpec())
            assertTrue("still flying before finishHome hands back", trip.flying())
            assertFalse("not finished before finishHome", trip.isFinished())
            trip.finishHome()
        }
        assertEquals("face is visible again", null, CardOrigin.away)
        assertFalse("stopped flying after finishHome", trip.flying())
        assertFalse("no longer lingering after finishHome", trip.lingering)
        assertTrue("marked finished", trip.isFinished())
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Test
    fun liveFaceTracksMovedOriginWhileFlyingHome() {
        var moved = face
        val trip = CardTrip("recent:9000000099", face) { moved }
        trip.card = { Drawn(inCard, radius = 84f) }
        trip.rested(0f)
        trip.leg = CardTrip.Leg.Landed
        val shifted = face.translate(0f, -240f)
        frames({ moved = shifted }) {
            trip.flyHome(MotionScheme.expressive().defaultSpatialSpec())
        }
        assertEquals(shifted, trip.rect())
    }

    @Test
    fun lowResPhotoMedallionMorphsIntoExactBarCircle() {
        val density = Density(3f)
        val box = Rect(0f, 100f, 1080f, 940f)
        val open = density.drawnMedallionInBar(0f, box)
        val bar = density.drawnMedallionInBar(1f, box)
        val fullBar = density.drawnInBar(1f, box)
        assertTrue("medallion is circular and unshaded", open.round && open.shade == 0f && abs(open.box.width - open.box.height) < 0.5f)
        assertEquals("bar circle diameter matches full-photo bar avatar", 120f, bar.box.width, 0.5f)
        assertEquals("bar circle center X matches full-photo bar avatar", fullBar.box.center.x, bar.box.center.x, 0.5f)
        assertEquals("bar circle center Y matches full-photo bar avatar", fullBar.box.center.y, bar.box.center.y, 0.5f)
    }
}
