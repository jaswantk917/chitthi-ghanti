package io.github.jaswantk917.ghanti.ui.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Test

class FramingTest {
    private val wide = Size(4000f, 3000f)
    private val tall = Size(3000f, 4000f)

    private fun assertRect(expected: Rect, actual: Rect) {
        assertEquals(expected.left, actual.left, 0.5f)
        assertEquals(expected.top, actual.top, 0.5f)
        assertEquals(expected.right, actual.right, 0.5f)
        assertEquals(expected.bottom, actual.bottom, 0.5f)
    }

    @Test
    fun atFirstTheMiddleSquareIsTaken() = assertRect(Rect(500f, 0f, 3500f, 3000f), Framing.crop(Offset.Zero, 1f, wide, 1000f))

    @Test
    fun zoomingInTakesLessAroundTheMiddle() = assertRect(Rect(1250f, 750f, 2750f, 2250f), Framing.crop(Offset.Zero, 2f, wide, 1000f))

    @Test
    fun draggingFarStopsAtThePicturesEdge() {
        val held = Framing.clamp(Offset(5000f, 0f), 1f, wide, 1000f)
        assertEquals(166.67f, held.x, 0.01f)
        assertEquals(0f, held.y, 0.01f)
        assertEquals(0f, Framing.crop(held, 1f, wide, 1000f).left, 0.5f)
    }

    @Test
    fun aTallPictureMovesUpAndDownInstead() {
        val held = Framing.clamp(Offset(300f, -5000f), 1f, tall, 1000f)
        assertEquals(0f, held.x, 0.01f)
        assertEquals(-166.67f, held.y, 0.01f)
        assertEquals(4000f, Framing.crop(held, 1f, tall, 1000f).bottom, 0.5f)
    }
}
