package io.github.jaswantk917.ghanti.ui.home

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import io.github.jaswantk917.ghanti.data.Contact
import io.github.jaswantk917.ghanti.data.PhoneNumber
import io.github.jaswantk917.ghanti.ui.theme.GhantiTheme
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Typing on the keypad: the matches below slide to their new places, and a long number eases smaller. Frames in files/screens. */
class KeypadMotionTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    // made-up people and numbers
    private val people = listOf(
        Contact(1, "Asha Verma", null, false, listOf(PhoneNumber("+91 90000 11111", "Mobile"))),
        Contact(2, "Ravi Kumar", null, false, listOf(PhoneNumber("+91 90000 22222", "Mobile"))),
        Contact(3, "Neha", null, false, listOf(PhoneNumber("+91 90001 33333", "Mobile"))),
        Contact(4, "Kabir", null, false, listOf(PhoneNumber("+91 90011 44444", "Mobile"))),
    )

    private fun snap(name: String) {
        Thread.sleep(150)
        val dir = File(rule.activity.getExternalFilesDir(null), "screens").apply { mkdirs() }
        val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun press(key: String) = rule.onNode(hasText(key) and hasClickAction()).performClick()

    @Test
    fun matchesSlideAndALongNumberEasesSmaller() {
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        rule.setContent { GhantiTheme(amoled = false) { KeypadSheet("9000", people, emptyList(), onCall = {}, onSpecial = {}, onDismiss = {}) } }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_000)
        snap("keys-0")
        rule.mainClock.autoAdvance = false
        // 90001: Asha and Ravi go, Neha and Kabir slide down into their place
        press("1")
        listOf(32L, 64L, 96L, 200L).forEachIndexed { i, ms -> rule.mainClock.advanceTimeBy(ms); snap("keys-1-$i") }
        rule.mainClock.advanceTimeBy(800)
        // past 13 digits the number eases smaller rather than jumping
        listOf("2", "3", "4", "5", "6", "7", "8", "9").forEach { press(it); rule.mainClock.advanceTimeBy(40) }
        rule.mainClock.advanceTimeBy(800)
        snap("keys-long-before")
        press("1")
        listOf(32L, 64L, 120L).forEachIndexed { i, ms -> rule.mainClock.advanceTimeBy(ms); snap("keys-long-$i") }
        rule.mainClock.autoAdvance = true
    }
}
