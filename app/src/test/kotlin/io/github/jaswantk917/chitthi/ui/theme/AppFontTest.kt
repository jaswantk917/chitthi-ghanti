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
        assertTrue(gNormal.titleLarge.fontWeight!!.weight < gBold.titleLarge.fontWeight!!.weight)
        assertEquals(FontFamily.Default, ghantiTypography(AppFont.SYSTEM).titleMedium.fontFamily)
    }
}
