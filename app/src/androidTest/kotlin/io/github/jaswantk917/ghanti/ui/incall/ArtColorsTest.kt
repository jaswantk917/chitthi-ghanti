package io.github.jaswantk917.ghanti.ui.incall

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.min

/** The colours a made top gives the call page; on the phone, as the colour maths reads Android's own colours. */
class ArtColorsTest {
    private fun apart(a: Float, b: Float) = abs(a - b).let { min(it, 360f - it) }

    @Test
    fun aNameGetsTheSameColourEveryCall() = assertEquals(ArtColors.forName("Ravi Kumar"), ArtColors.forName("Ravi Kumar"))

    @Test
    fun namesSpreadAcrossTheColours() {
        val hues = listOf("Anjali", "Munna", "Circuit", "Simran", "Raju", "Babu Bhaiya", "Geet", "Kabir", "Meera", "Rohan").map { ArtColors.forName(it).hue }.toSet()
        assertTrue("only ${hues.size} colours for ten names", hues.size >= 5)
    }

    @Test
    fun aKnownBrandInItsOwnColour() {
        val swiggy = ArtColors.forBrand(listOf("Swiggy"))
        val zepto = ArtColors.forBrand(listOf("Zepto"))
        assertTrue("Swiggy ${swiggy.hue} and Zepto ${zepto.hue} look alike", apart(swiggy.hue, zepto.hue) > 60f)
        assertEquals("brands match however they're written", swiggy, ArtColors.forBrand(listOf("swiggy")))
    }

    @Test
    fun aBlackAndWhiteBrandIsGrey() = assertEquals(PhotoColors.GREY, ArtColors.forBrand(listOf("Uber")))

    @Test
    fun anUnknownOrUnsureBrandIsTheSameWarmColour() {
        val unknown = ArtColors.forBrand(listOf("Ownly"))
        assertEquals(unknown, ArtColors.forBrand(listOf("Swiggy", "Zepto")))
        assertEquals(unknown, ArtColors.forBrand(emptyList()))
        assertNotEquals(PhotoColors.GREY, unknown)
    }
}
