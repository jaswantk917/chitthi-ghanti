package io.github.jaswantk917.ghanti.ui.util

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** Something flown across the screen into its place settles there, never snapping the last bit of the way. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class LandingSpringTest {
    // the longest flights: a face low on the screen up into a bar at the top
    private val travel = 1500f

    private class Frames(val drawn: () -> Unit) : MonotonicFrameClock {
        var now = 0L
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            now += 8_333_333L
            return onFrame(now).also { drawn() }
        }
    }

    /** how far the last frame moves, in px over the whole [travel] */
    private fun lastStep(spec: FiniteAnimationSpec<Float>): Float {
        val p = Animatable(0f)
        val seen = mutableListOf<Float>()
        runBlocking(Frames { seen += p.value }) { p.animateTo(1f, spec) }
        assertEquals(1f, seen.last())
        return abs(seen.last() - seen[seen.size - 2]) * travel
    }

    @Test
    fun theThemesOwnSpringSnapsAtTheEnd() {
        // why landing() is there: the theme's springs stop a hundredth short and jump the rest
        assertTrue(lastStep(MotionScheme.expressive().slowSpatialSpec()) > 5f)
    }

    @Test
    fun landingSettlesUnderAPixel() {
        val step = lastStep(MotionScheme.expressive().slowSpatialSpec<Float>().landing())
        assertTrue("snapped $step px", step < 1f)
        val fast = lastStep(MotionScheme.expressive().fastSpatialSpec<Float>().landing())
        assertTrue("snapped $fast px", fast < 1f)
    }
}
