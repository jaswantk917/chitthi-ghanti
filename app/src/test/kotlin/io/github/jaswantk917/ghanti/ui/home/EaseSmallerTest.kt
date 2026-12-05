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
}
