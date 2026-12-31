package io.github.jaswantk917.sheet

import androidx.activity.BackEventCompat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SecondaryPagesMathTest {
    private val host = Rect(0f, 0f, 1080f, 2400f)

    @Test
    fun `computeMorphRect matches exact endpoints at 0 and 1`() {
        val origin = TransitionOrigin(
            bounds = Rect(920f, 140f, 1052f, 272f),
            icon = Icons.Outlined.Settings,
        )
        assertEquals(origin.bounds, computeMorphRect(origin, host, 0f))
        assertEquals(host, computeMorphRect(origin, host, 1f))
    }

    @Test
    fun `icon trigger expands width fraction ahead of height fraction to avoid skinny vertical strips`() {
        val origin = TransitionOrigin(
            bounds = Rect(920f, 140f, 1052f, 272f),
            icon = Icons.Outlined.Settings,
        )
        val mid = computeMorphRect(origin, host, 0.35f)
        val widthProgress = (mid.width - origin.bounds.width) / (host.width - origin.bounds.width)
        val heightProgress = (mid.height - origin.bounds.height) / (host.height - origin.bounds.height)
        assertTrue("Expected widthProgress ($widthProgress) > heightProgress ($heightProgress)", widthProgress > heightProgress)
    }

    @Test
    fun `predictiveCardRect shrinks uniformly and shifts in swipe edge direction`() {
        val atZero = predictiveCardRect(1080f, 2400f, 0f, BackEventCompat.EDGE_LEFT, 66f)
        assertEquals(host, atZero)

        val leftSwipe = predictiveCardRect(1080f, 2400f, 1f, BackEventCompat.EDGE_LEFT, 66f)
        val rightSwipe = predictiveCardRect(1080f, 2400f, 1f, BackEventCompat.EDGE_RIGHT, 66f)
        assertEquals(1080f * 0.84f, leftSwipe.width, 0.01f)
        assertEquals(2400f * 0.84f, leftSwipe.height, 0.01f)
        assertEquals(leftSwipe.width, rightSwipe.width, 0.01f)
        assertTrue(leftSwipe.center.x > host.center.x)
        assertTrue(rightSwipe.center.x < host.center.x)
    }

    @Test
    fun `cachedMorph returns the same precomputed instance for repeated polygon pairs`() {
        val first = cachedMorph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided)
        val second = cachedMorph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided)
        assertSame(first, second)
    }
}
