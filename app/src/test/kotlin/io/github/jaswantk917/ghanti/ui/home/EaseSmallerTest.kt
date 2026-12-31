package io.github.jaswantk917.ghanti.ui.home

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

class EaseSmallerTest {
    // the theme's big and small number styles measure letter spacing in different units
    private val big = TextStyle(fontSize = 36.sp, lineHeight = 44.sp, letterSpacing = 0.sp)
    private val small = TextStyle(fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = (-0.01).em)

    @Test
    fun halfwayIsHalfTheSizeWithoutMixingUnits() {
        val mid = easeSmaller(big, small, 0.5f)
        assertEquals(32f, mid.fontSize.value, 0.01f)
        assertEquals(40f, mid.lineHeight.value, 0.01f)
        assertEquals(big.letterSpacing, mid.letterSpacing)
    }

    @Test
    fun theEndsAreTheStylesThemselves() {
        assertEquals(big, easeSmaller(big, small, 0f))
        assertEquals(small, easeSmaller(big, small, 1f))
    }

    @Test
    fun aWholeStyleBlendWouldHaveThrown() {
        val thrown = runCatching { androidx.compose.ui.text.lerp(big, small, 0.5f) }.exceptionOrNull()
        assertEquals(IllegalArgumentException::class.java, thrown?.javaClass)
    }

    @Test
    fun shortNumberStaysDeadCentered() {
        // 380px total, 90px text -> centered at 145px, clear of backspace on the right
        val x = placeTypedNumberX(totalWidth = 380, textWidth = 90, startPad = 16, endPad = 8, trailingWidth = 48, gap = 4)
        assertEquals(145, x)
    }

    @Test
    fun longNumberReclaimsLeftSpaceBeforeShrinkingOrEllipsizing() {
        // 380px total, max right edge before backspace = 380 - 8 - 48 - 4 = 320px; 276px text shifts left to 44px
        val x = placeTypedNumberX(totalWidth = 380, textWidth = 276, startPad = 16, endPad = 8, trailingWidth = 48, gap = 4)
        assertEquals(44, x)
    }

    @Test
    fun fullWidthNumberPinsToStartPadding() {
        val x = placeTypedNumberX(totalWidth = 380, textWidth = 304, startPad = 16, endPad = 8, trailingWidth = 48, gap = 4)
        assertEquals(16, x)
    }
}
