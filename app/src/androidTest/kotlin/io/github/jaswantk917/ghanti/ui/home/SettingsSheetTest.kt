package io.github.jaswantk917.ghanti.ui.home

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import io.github.jaswantk917.ghanti.data.AutoRecord
import io.github.jaswantk917.ghanti.data.CallStyle
import io.github.jaswantk917.ghanti.data.Settings
import io.github.jaswantk917.ghanti.ui.theme.GhantiTheme
import io.github.jaswantk917.sheet.DarkMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Suite-standard Settings sheet: Look card, inline choice accordions, and conditional stranger rows. */
class SettingsSheetTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var settings by mutableStateOf(Settings(callStyle = CallStyle.Classic))

    private fun show() {
        rule.runOnUiThread {
            rule.activity.setShowWhenLocked(true)
            rule.activity.setTurnScreenOn(true)
            rule.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            rule.activity.enableEdgeToEdge()
        }
        rule.setContent {
            GhantiTheme(palette = settings.palette, amoled = settings.amoled, darkMode = settings.darkMode) {
                SettingsSheet(
                    settings = settings,
                    setup = Setup(isPhoneApp = true, screensCalls = true, readsNotifications = true, silencing = true),
                    onChange = { change -> settings = change(settings) },
                    onMakeDefault = {}, onAllowNotifications = {}, onOpenBlocked = {}, onDismiss = {},
                    hasRecorder = true,
                )
            }
        }
        rule.waitForIdle()
    }

    private fun snap(name: String) {
        rule.waitForIdle()
        Thread.sleep(200)
        val dir = File(rule.activity.getExternalFilesDir(null), "screens").apply { mkdirs() }
        val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun strangerOptionsFoldIntoSilenceStrangers() {
        show()
        rule.onNodeWithText("Delivery calls").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Repeat callers").assertIsDisplayed()
        snap("settings-strangers-on")
        settings = settings.copy(screen = settings.screen.copy(silenceUnknown = false))
        rule.waitForIdle()
        rule.onNodeWithText("Delivery calls").assertDoesNotExist()
        rule.onNodeWithText("Repeat callers").assertDoesNotExist()
        snap("settings-strangers-off")
        settings = settings.copy(screen = settings.screen.copy(silenceUnknown = true))
        rule.waitForIdle()
        rule.onNodeWithText("Delivery calls").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun callScreenAccordionExpandsAndCollapsesOnPick() {
        show()
        rule.onNodeWithText("Call screen").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Photo").performClick()
        rule.waitForIdle()
        assertEquals(CallStyle.Photo, settings.callStyle)
        snap("settings-call-screen-photo")
    }

    @Test
    fun autoRecordAccordionSwitchesAllModes() {
        show()
        listOf(
            "Picked" to AutoRecord.Chosen,
            "Strangers" to AutoRecord.Strangers,
            "All" to AutoRecord.Everyone,
            "Off" to AutoRecord.Off,
        ).forEach { (label, mode) ->
            rule.onNodeWithText("Auto-record").performScrollTo().performClick()
            rule.waitForIdle()
            rule.onNodeWithText(label).performClick()
            rule.waitForIdle()
            assertEquals(mode, settings.autoRecord)
        }
    }

    @Test
    fun lookCardHidesPureBlackInLightModeAndSwitchesPalette() {
        show()
        rule.onNodeWithText("Pure black").assertIsDisplayed()
        rule.onNodeWithText("Light").performClick()
        rule.waitForIdle()
        assertEquals(DarkMode.LIGHT, settings.darkMode)
        rule.onNodeWithText("Pure black").assertDoesNotExist()
        rule.onNodeWithText("Dark").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Pure black").assertIsDisplayed()
        rule.onNodeWithText("Wallpaper").performClick()
        rule.waitForIdle()
        assertTrue(settings.palette.name != "Ghanti")
        snap("settings-look-wallpaper")
    }

    @Test
    fun hideOldDeliveriesTogglesCleanly() {
        show()
        rule.onNodeWithText("Hide old deliveries").performScrollTo().assertIsDisplayed().performClick()
        rule.waitForIdle()
        assertTrue(settings.hideOldDeliveries)
    }
}
