package io.github.jaswantk917.chitthi.ui.settings

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.isToggleable
import org.junit.Assert.assertTrue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.jaswantk917.chitthi.ai.NanoStatus
import io.github.jaswantk917.chitthi.data.Settings
import io.github.jaswantk917.chitthi.ui.theme.ChitthiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Chitthi's settings at 360 dp and text size 1.3; screenshots land in the debug app's files/screens. */
class SettingsSheetTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theSheetEndsWithTheSourceCodeLink() {
        rule.runOnUiThread { rule.activity.enableEdgeToEdge() }
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.3f)) {
                ChitthiTheme {
                    Box(Modifier.requiredWidth(360.dp)) {
                        SettingsSheet(Settings(), isDefault = true, nanoStatus = NanoStatus.Ready, onChange = {}, onMakeDefault = {}, countExpired = { 0 }, onOpenBlocked = {}, onDismiss = {})
                    }
                }
            }
        }
        repeat(4) {
            rule.onNode(isDialog()).performTouchInput { swipeUp(startY = bottom * 0.8f, endY = bottom * 0.2f) }
            rule.waitForIdle()
        }
        rule.onNodeWithText("Source code").assertIsDisplayed()
        val layout = mutableListOf<TextLayoutResult>()
        rule.onNodeWithText("Tring is open source, on GitHub").performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layout) }
        assertFalse(layout.first().isLineEllipsized(0))
        assertEquals(1, layout.first().lineCount)
        val dir = File(rule.activity.getExternalFilesDir(null), "screens").apply { mkdirs() }
        File(dir, "chitthi-settings-end.png").outputStream().use { rule.onNode(isDialog()).captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun personalFirstOnlyShowsWhileTheTabsAreApart() {
        var settings by mutableStateOf(Settings())
        rule.runOnUiThread { rule.activity.enableEdgeToEdge() }
        rule.setContent {
            ChitthiTheme {
                SettingsSheet(settings, isDefault = true, nanoStatus = NanoStatus.Ready, onChange = { change -> settings = change(settings) }, onMakeDefault = {}, countExpired = { 0 }, onOpenBlocked = {}, onDismiss = {})
            }
        }
        rule.onNode(hasScrollAction() and hasAnyDescendant(hasText("Personal inside Important"))).performScrollToNode(hasText("Personal tab first"))
        rule.onNodeWithText("Personal inside Important").assertIsDisplayed()
        rule.onNodeWithText("Personal tab first").assertIsDisplayed()
        val dir = File(rule.activity.getExternalFilesDir(null), "screens").apply { mkdirs() }
        File(dir, "chitthi-settings-tabs.png").outputStream().use { rule.onNode(isDialog()).captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
        // the row's own switch: the one level with its title
        val title = rule.onNodeWithText("Personal inside Important").fetchSemanticsNode().boundsInRoot
        val switch = rule.onAllNodes(isToggleable()).fetchSemanticsNodes().first { it.boundsInRoot.top < title.bottom && it.boundsInRoot.bottom > title.top }
        rule.onNode(SemanticsMatcher("its switch") { it.id == switch.id }).performClick()
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        assertTrue(settings.mergePersonal)
        rule.onNodeWithText("Personal tab first").assertDoesNotExist()
    }
}
