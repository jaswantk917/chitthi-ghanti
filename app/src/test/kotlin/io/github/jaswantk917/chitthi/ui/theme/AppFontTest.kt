package io.github.jaswantk917.chitthi.ui.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import io.github.jaswantk917.ghanti.ui.theme.appTypography as ghantiTypography
import io.github.jaswantk917.sheet.AppFont
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFontTest {
    @Test
    fun `Normal and System typographies use lighter weights than Bold across Chitthi and Ghanti`() {
        val bold = appTypography(AppFont.BOLD)
        val normal = appTypography(AppFont.NORMAL)
        val system = appTypography(AppFont.SYSTEM)

        assertTrue(normal.titleMedium.fontWeight!!.weight < bold.titleMedium.fontWeight!!.weight)
        assertTrue(normal.headlineLarge.fontWeight!!.weight < bold.headlineLarge.fontWeight!!.weight)
        assertTrue(normal.labelLargeEmphasized.fontWeight!!.weight < bold.labelLargeEmphasized.fontWeight!!.weight)
        assertTrue(system.headlineLarge.fontWeight!!.weight < bold.headlineLarge.fontWeight!!.weight)

        assertEquals(FontFamily.Default, system.bodyLarge.fontFamily)
        assertEquals(FontFamily.Default, system.headlineLarge.fontFamily)
        assertEquals(FontSynthesis.None, bold.titleMedium.fontSynthesis)
        assertEquals(FontSynthesis.None, normal.titleMedium.fontSynthesis)
        assertEquals(FontSynthesis.None, system.titleMedium.fontSynthesis)

        val gNormal = ghantiTypography(AppFont.NORMAL)
        val gBold = ghantiTypography(AppFont.BOLD)
        val gSystem = ghantiTypography(AppFont.SYSTEM)
        assertTrue(gNormal.titleLarge.fontWeight!!.weight < gBold.titleLarge.fontWeight!!.weight)
        assertEquals(FontFamily.Default, gSystem.titleMedium.fontFamily)

        // Every font mode must preserve readable unread/missed contrast between regular and emphasized roles.
        listOf(bold, normal, system, gBold, gNormal, gSystem).forEach { typo ->
            assertTrue(typo.titleMediumEmphasized.fontWeight!!.weight > typo.titleMedium.fontWeight!!.weight)
            assertTrue(typo.titleSmallEmphasized.fontWeight!!.weight > typo.titleSmall.fontWeight!!.weight)
            assertTrue(typo.bodyLargeEmphasized.fontWeight!!.weight > typo.bodyLarge.fontWeight!!.weight)
            assertTrue(typo.bodyMediumEmphasized.fontWeight!!.weight > typo.bodyMedium.fontWeight!!.weight)
        }
    }
}
