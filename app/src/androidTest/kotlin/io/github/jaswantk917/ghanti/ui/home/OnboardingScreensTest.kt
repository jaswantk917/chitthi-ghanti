package io.github.jaswantk917.ghanti.ui.home

import android.content.res.Configuration
import android.graphics.Bitmap
import android.view.WindowInsets
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import io.github.jaswantk917.chitthi.ui.theme.ChitthiTheme
import io.github.jaswantk917.chitthi.ui.welcome.ChitthiOnboardingState
import io.github.jaswantk917.chitthi.ui.welcome.WelcomeScreen
import io.github.jaswantk917.ghanti.data.CallStyle
import io.github.jaswantk917.ghanti.ui.theme.GhantiTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

class OnboardingScreensTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun snap(name: String) {
        rule.mainClock.advanceTimeBy(400)
        Thread.sleep(250)
        val dir = File(rule.activity.getExternalFilesDir(null), "screens").apply { mkdirs() }
        val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun assertClearOfNavBar(text: String) {
        val density = rule.activity.resources.displayMetrics.density
        val rootBottom = rule.onRoot().getUnclippedBoundsInRoot().bottom
        val bar = (rule.activity.window.decorView.rootWindowInsets.getInsets(WindowInsets.Type.navigationBars()).bottom / density).dp
        val bottom = rule.onNodeWithText(text).assertIsDisplayed().getUnclippedBoundsInRoot().bottom
        assertTrue("$text bottom ($bottom) clipped by nav bar ($rootBottom - $bar)", bottom <= rootBottom - bar + 1.dp)
    }

    @Test
    fun ghantiThreeStepOnboardingWalkthrough() {
        var style by mutableStateOf(CallStyle.Photo)
        rule.runOnUiThread {
            rule.activity.setShowWhenLocked(true)
            rule.activity.setTurnScreenOn(true)
            rule.activity.enableEdgeToEdge()
        }
        rule.mainClock.autoAdvance = false
        rule.setContent {
            GhantiTheme(amoled = false) {
                GhantiWelcome(
                    state = GhantiOnboardingState(callStyle = style),
                    onSelectStyle = { style = it },
                    onAskPhoneApp = {},
                    onAskPermissions = {},
                    onAskScreening = {},
                    onAllowNotifications = {},
                    onFinish = {},
                )
            }
        }
        rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithText("Calls that know who's calling").assertIsDisplayed()
        assertClearOfNavBar("Continue")
        snap("ghanti-onboard-1-intro")

        rule.onNodeWithText("Continue").performClick()
        rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithText("Choose your call screen").assertIsDisplayed()
        rule.onNodeWithText("Photo").assertIsDisplayed()
        rule.onNodeWithText("Classic").assertIsDisplayed()
        assertClearOfNavBar("Continue")
        snap("ghanti-onboard-2-style")

        rule.onNodeWithText("Continue").performClick()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        rule.onNodeWithText("Quick setup").assertIsDisplayed()
        rule.onNodeWithText("Default phone app").assertIsDisplayed()
        rule.onNodeWithText("Delivery & ride detection").performScrollTo().assertIsDisplayed()
        assertClearOfNavBar("Set as default phone app")
        rule.mainClock.autoAdvance = false
        snap("ghanti-onboard-3-setup")
    }

    @Test
    fun chitthiTwoStepOnboardingDark() {
        rule.runOnUiThread {
            rule.activity.setShowWhenLocked(true)
            rule.activity.setTurnScreenOn(true)
            rule.activity.enableEdgeToEdge()
        }
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val darkConfig = Configuration(LocalConfiguration.current).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
            }
            CompositionLocalProvider(LocalConfiguration provides darkConfig) {
                ChitthiTheme(amoled = false) {
                    WelcomeScreen(
                        state = ChitthiOnboardingState(),
                        onAskSmsApp = {},
                        onAskPermissions = {},
                        onFinish = {},
                    )
                }
            }
        }
        rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithText("Your SMS, sorted.").assertIsDisplayed()
        assertClearOfNavBar("Continue")
        snap("chitthi-onboard-1-dark")

        rule.onNodeWithText("Continue").performClick()
        rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithText("Make Chitthi your SMS app").assertIsDisplayed()
        assertClearOfNavBar("Set as default SMS app")
        snap("chitthi-onboard-2-dark")
    }

    @Test
    fun hubUnifiedThreeStepOnboardingWalkthrough() {
        var style by mutableStateOf(CallStyle.Photo)
        rule.runOnUiThread {
            rule.activity.setShowWhenLocked(true)
            rule.activity.setTurnScreenOn(true)
            rule.activity.enableEdgeToEdge()
        }
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChitthiTheme(amoled = false) {
                io.github.jaswantk917.hub.TringHubOnboarding(
                    state = io.github.jaswantk917.hub.HubOnboardingState(callStyle = style),
                    onSelectDarkMode = {},
                    onSelectPalette = {},
                    onSelectCallStyle = { style = it },
                    onAskPhoneApp = {},
                    onAskSmsApp = {},
                    onAskPermissions = {},
                    onAskScreening = {},
                    onAllowNotifications = {},
                    onFinish = {},
                )
            }
        }
        rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithText("Two apps, one calm phone").assertIsDisplayed()
        assertClearOfNavBar("Continue")
        snap("hub-onboard-1-look")

        rule.onNodeWithText("Continue").performClick()
        rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithText("Choose your call screen").assertIsDisplayed()
        assertClearOfNavBar("Continue")
        snap("hub-onboard-2-style")

        rule.onNodeWithText("Continue").performClick()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        rule.onNodeWithText("Quick setup").assertIsDisplayed()
        rule.onNodeWithText("Ghanti · Default phone app").assertIsDisplayed()
        rule.onNodeWithText("Chitthi · Default SMS app").assertIsDisplayed()
        assertClearOfNavBar("Skip for now")
        rule.mainClock.autoAdvance = false
        snap("hub-onboard-3-setup")
    }
}
