package io.github.jaswantk917.ghanti.ui.components

import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import android.graphics.Bitmap
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import io.github.jaswantk917.ghanti.ui.incall.CapSpots
import io.github.jaswantk917.ghanti.ui.theme.GhantiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/** On their birthday a round picture wears a party cap; other days it doesn't. */
class BirthdayCapTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun onlyTheBirthdayPersonWearsTheCap() {
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        rule.setContent {
            GhantiTheme {
                Row(Modifier.padding(top = 40.dp, start = 24.dp)) {
                    Avatar("Asha Verma", null, "1", size = 64.dp, birthday = true)
                    Avatar("Ravi Kumar", null, "2", size = 64.dp, modifier = Modifier.padding(start = 24.dp))
                }
            }
        }
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Birthday cap").assertIsDisplayed()
        assertEquals(1, rule.onAllNodesWithContentDescription("Birthday cap").fetchSemanticsNodes().size)
        val dir = java.io.File(rule.activity.getExternalFilesDir(null), "screens").apply { mkdirs() }
        java.io.File(dir, "birthday-cap.png").outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun aPhotoWithNoFaceGetsNoCap() {
        val blank = Bitmap.createBitmap(720, 720, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(120, 160, 200)) }
        assertNull(CapSpots.find(blank))
        rule.setContent { GhantiTheme { PhotoCap(blank.asImageBitmap(), Modifier.size(300.dp)) } }
        rule.waitForIdle()
        assertEquals(0, rule.onAllNodesWithContentDescription("Birthday cap").fetchSemanticsNodes().size)
    }
}
