package io.github.jaswantk917.ghanti.ui.home

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.jaswantk917.ghanti.ui.incall.Picks
import io.github.jaswantk917.ghanti.ui.theme.GhantiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.util.concurrent.atomic.AtomicReference

/** A photo you picked, framed into someone's square picture and kept in Tring's own storage. */
class FrameSheetTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    /** a wide made-up photo: red left third, green middle, blue right third */
    private fun photo(): Uri {
        val bitmap = Bitmap.createBitmap(1600, 1200, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply {
            val paint = Paint()
            paint.color = Color.RED; drawRect(0f, 0f, 533f, 1200f, paint)
            paint.color = Color.GREEN; drawRect(533f, 0f, 1067f, 1200f, paint)
            paint.color = Color.BLUE; drawRect(1067f, 0f, 1600f, 1200f, paint)
        }
        val file = File(rule.activity.cacheDir, "frame-test.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return Uri.fromFile(file)
    }

    @Test
    fun usingThePhotoKeepsTheMiddleSquareAtContactSize() {
        val done = AtomicReference<Bitmap?>(null)
        val source = photo()
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        rule.setContent { GhantiTheme { FrameSheet(source, onDone = { done.set(it) }, onCancel = {}) } }
        rule.waitUntil(5_000) { runCatching { rule.onNodeWithContentDescription("Photo to frame").assertIsDisplayed() }.isSuccess }
        rule.onNodeWithText("Frame their picture").assertIsDisplayed()
        rule.onNodeWithText("Use photo").performClick()
        rule.waitForIdle()
        val square = done.get()
        assertNotNull(square)
        assertEquals(720, square!!.width)
        assertEquals(720, square.height)
        // untouched, it's the middle square of the photo: green in the middle, red and blue at the sides
        assertEquals(Color.GREEN, square.getPixel(360, 360))
        assertEquals(Color.RED, square.getPixel(10, 360))
        assertEquals(Color.BLUE, square.getPixel(710, 360))
    }

    @Test
    fun aKeptPhotoIsFoundAgainAndGoneWhenDeleted() {
        val context = rule.activity
        val square = Bitmap.createBitmap(720, 720, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.GREEN) }
        val key = Picks.savePhoto(context, 9_999_003L, square)
        assertTrue(Picks.isPhoto(key))
        assertNotNull(Picks.photoUri(context, key))
        Picks.deletePhoto(context, key)
        // its file gone (storage cleared, say): no picture, so their initial shows
        assertNull(Picks.photoUri(context, key))
        assertNull(Picks.photoUri(context, "photo:../../shared_prefs/x.xml"))
    }
}
