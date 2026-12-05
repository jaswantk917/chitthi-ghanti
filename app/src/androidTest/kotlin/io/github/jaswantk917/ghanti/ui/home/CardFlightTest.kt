package io.github.jaswantk917.ghanti.ui.home

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import io.github.jaswantk917.ghanti.data.CallEntry
import io.github.jaswantk917.ghanti.data.Contact
import io.github.jaswantk917.ghanti.data.Kind
import io.github.jaswantk917.ghanti.data.PhoneNumber
import io.github.jaswantk917.ghanti.data.RecentRow
import io.github.jaswantk917.ghanti.data.Recents
import io.github.jaswantk917.ghanti.data.WhatsApp
import io.github.jaswantk917.ghanti.ui.theme.GhantiTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import kotlin.math.abs

/**
 * The picture flying from the face you tapped into the card, with every animation four times slower, so each frame
 * moves it only a little and a hop stands out from the motion around it.
 */
class CardFlightTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>(effectContext = object : MotionDurationScale { override val scaleFactor = 4f })

    private val day = 24 * 60 * 60_000L
    private val now = System.currentTimeMillis()
    // a made-up person: no real numbers or names (no birthday, so no party cap on the picture)
    private val asha = Contact(9_999_001L, "Asha Verma", null, true, listOf(PhoneNumber("+91 90000 00004", "Mobile")))
    private val recents = Recents.group(listOf(CallEntry(1, "+919000000004", null, Kind.Outgoing, now - day, 12 * 60, false)))
        .map { RecentRow(it, "Asha Verma", null, asha.id, null) }
    private val actions = object : ContactCardActions {
        override fun phoneCall(number: String) {}
        override fun message(number: String) {}
        override fun copy(number: String) {}
        override fun whatsApp(row: WhatsApp.Row) {}
        override fun openInContacts(id: Long) {}
        override fun setCallOnWhatsApp(numbers: List<String>, on: Boolean) {}
        override fun setRecordRule(numbers: List<String>, rule: io.github.jaswantk917.ghanti.data.RecordRule?) {}
        override fun hideFace(number: String, hidden: Boolean) {}
    }

    /** a thumb up the card before the picture's there: it flies on into the card's picture as that shrinks toward the bar */
    @Test
    fun scrolledMidFlightThePictureNeverHops() {
        val photo = io.github.jaswantk917.ghanti.ui.incall.Picks.savePhoto(rule.activity, asha.id, madeUpBitmap())
        val face = madeUpBitmap().asImageBitmap()
        var open by mutableStateOf(false)
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        rule.setContent {
            GhantiTheme(amoled = false) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                    var at by remember { mutableStateOf<LayoutCoordinates?>(null) }
                    Image(
                        face, "Asha", contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.padding(start = 20.dp, top = 520.dp).size(48.dp)
                            .onGloballyPositioned { at = it }
                            .graphicsLayer { if (CardOrigin.away == "face") alpha = 0f }
                            .clip(CircleShape)
                            .clickable { CardOrigin.start("face", at); open = true },
                    )
                    if (open) ContactCard(asha, null, recents, emptySet(), record = null, hiddenFaces = emptySet(), actions = actions, onDismiss = { open = false }, picture = photo)
                }
            }
        }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithContentDescription("Asha").performClick()
        repeat(40) { if (rule.onAllNodesWithTag("card-name", useUnmergedTree = true).fetchSemanticsNodes().isEmpty()) { Thread.sleep(25); rule.mainClock.advanceTimeByFrame() } }
        val list = rule.onAllNodes(hasScrollAction()).onFirst()
        // quick enough to pull the card the rest of the way up, then on, slowly, part way into its bar, and held there
        // until well after the picture's landed and the card's own has taken over
        list.performTouchInput { down(center) }
        val heads = mutableListOf<Offset?>()
        for (i in 0 until 320) {
            val c = collapsed()
            if (c < 0.25f) list.performTouchInput { moveBy(Offset(0f, if (c < 0.005f) -120f else -5f)) }
            rule.mainClock.advanceTimeByFrame()
            heads += head(shot("hop-%03d".format(i)))
        }
        list.performTouchInput { up() }
        rule.mainClock.autoAdvance = true
        assertTrue("the picture's there every frame: $heads", heads.all { it != null })
        val steps = heads.zipWithNext { a, b -> (b!! - a!!).getDistance() }
        assertTrue("it never hops: ${steps.map { it.toInt() }}", steps.max() < 120f)
        open = false
        rule.waitForIdle()
    }

    /** 0 open to 1 in the bar, from how far the list's scrolled: the name's unseen place in it against the list's top */
    private fun collapsed(): Float = with(rule.density) {
        val list = rule.onAllNodes(hasScrollAction()).onFirst().fetchSemanticsNode().boundsInRoot.top
        val place = rule.onNode(hasText("Asha Verma"), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
        (list + 280.dp.toPx() - place) / (280 - 64).dp.toPx()
    }

    /** colour bands and a round "head" */
    private fun madeUpBitmap(): Bitmap {
        val bitmap = Bitmap.createBitmap(720, 720, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(bitmap).apply {
            val paint = android.graphics.Paint()
            listOf(0xFF2E6F95.toInt(), 0xFF5FA8D3.toInt(), 0xFFF4A259.toInt(), 0xFF8CB369.toInt()).forEachIndexed { i, c ->
                paint.color = c; drawRect(0f, i * 180f, 720f, (i + 1) * 180f, paint)
            }
            paint.color = 0xFFF2D0A9.toInt(); drawCircle(360f, 300f, 150f, paint)
            paint.color = 0xFF3D2B1F.toInt(); drawCircle(305f, 280f, 16f, paint); drawCircle(415f, 280f, 16f, paint)
        }
        return bitmap
    }

    /** the screen now, a moment after the last frame so it's reached the screen */
    private fun shot(name: String): Bitmap {
        Thread.sleep(120)
        val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()!!.copy(Bitmap.Config.ARGB_8888, false)
        val dir = File(rule.activity.getExternalFilesDir(null), "screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return shot
    }

    /** the middle of the made-up photo's round "head", wherever the picture is, above the card's picture picker */
    private fun head(shot: Bitmap): Offset? {
        val w = shot.width
        val rows = (shot.height * 0.72f).toInt()
        val px = IntArray(w * rows)
        shot.getPixels(px, 0, w, 0, 0, w, rows)
        var n = 0; var sx = 0L; var sy = 0L
        for (y in 0 until rows step 2) for (x in 0 until w step 2) {
            val p = px[y * w + x]
            if (abs(android.graphics.Color.red(p) - 0xF2) + abs(android.graphics.Color.green(p) - 0xD0) + abs(android.graphics.Color.blue(p) - 0xA9) < 30) { n++; sx += x; sy += y }
        }
        return if (n < 40) null else Offset(sx.toFloat() / n, sy.toFloat() / n)
    }
}
