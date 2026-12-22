package io.github.jaswantk917.ghanti.incall

import io.github.jaswantk917.ghanti.ui.incall.CapSpots
import org.junit.Assert.assertEquals
import org.junit.Test

class CapSpotTest {
    @Test
    fun theCapSitsAboveTheEyesAsWideAsTheHead() {
        val spot = CapSpots.from(midX = 500f, midY = 500f, eyes = 100f, w = 1000, h = 1000)
        assertEquals(0.5f, spot.x, 0.001f)
        assertEquals(0.37f, spot.brim, 0.001f)
        assertEquals(0.22f, spot.width, 0.001f)
    }

    @Test
    fun aFaceAtTheVeryTopKeepsTheCapInside() =
        assertEquals(0.06f, CapSpots.from(midX = 300f, midY = 60f, eyes = 80f, w = 1000, h = 1000).brim, 0.001f)

    // placing it in a box the photo fills edge to edge: the whole cap stays inside, smaller if it must, or none
    private val middle = io.github.jaswantk917.ghanti.ui.incall.CapSpot(0.5f, 0.37f, 0.22f)

    @Test
    fun withRoomTheCapIsFullSize() {
        val place = CapSpots.place(middle, 1000f, 1000f, 1000f, 1000f)!!
        assertEquals(220f, place.width, 0.5f)
        assertEquals(390f, place.left, 0.5f)
        assertEquals(370f - 220f * 1.06f, place.top, 0.5f)
    }

    @Test
    fun aPhotoCroppedAtTheTopGetsASmallerCapThatStillFits() {
        // a square photo in a wide box: its top 200 px are cut off
        val place = CapSpots.place(middle, 1000f, 1000f, 1000f, 600f)!!
        assertEquals(0f, place.top, 0.5f)
        assertEquals(170f / 1.06f, place.width, 0.5f)
    }

    @Test
    fun noRoomAboveTheHeadNoCap() =
        assertEquals(null, CapSpots.place(io.github.jaswantk917.ghanti.ui.incall.CapSpot(0.5f, 0.06f, 0.22f), 1000f, 1000f, 1000f, 1000f))

    @Test
    fun faceSpotMapsIntoCroppedSquareForDialingHalo() {
        // Off-center face in a wide 1600x1000 photo cropped into a 1000x1000 square (300px cropped on each side)
        val face = CapSpots.faceFrom(midX = 1000f, midY = 400f, eyes = 120f, w = 1600, h = 1000)
        val placed = CapSpots.placeFace(face, w = 1600f, h = 1000f, side = 1000f)
        assertEquals(700f, placed.x, 1f)
        assertEquals(418f, placed.y, 1f)
        assertEquals(162f, placed.radius, 1f)
    }
}
