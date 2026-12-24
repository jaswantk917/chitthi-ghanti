package io.github.jaswantk917.ghanti.ui.home

import org.junit.Assert.assertFalse
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.ui.test.hasAnyAncestor
import org.junit.Assert.assertTrue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithContentDescription
import io.github.jaswantk917.ghanti.data.CallRecording
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Assert.assertEquals
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.test.platform.app.InstrumentationRegistry
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasContentDescription
import io.github.jaswantk917.ghanti.data.CallEntry
import io.github.jaswantk917.ghanti.data.Contact
import io.github.jaswantk917.ghanti.data.IgnoreRule
import io.github.jaswantk917.ghanti.data.IgnoreRules
import io.github.jaswantk917.ghanti.data.Kind
import io.github.jaswantk917.ghanti.data.PhoneNumber
import io.github.jaswantk917.ghanti.data.RecentRow
import io.github.jaswantk917.ghanti.data.Recents
import io.github.jaswantk917.ghanti.data.WhatsApp
import io.github.jaswantk917.ghanti.ui.theme.GhantiTheme
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.MonthDay

/** A person's card, before Contacts: their name, birthday, last talk, ways to reach them, Tring's switches and their history. */
class ContactCardTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val day = 24 * 60 * 60_000L
    private val now = System.currentTimeMillis()
    // a made-up person: no real numbers or names
    private val asha = Contact(9_999_001L, "Asha Verma", null, true, listOf(PhoneNumber("+91 90000 00004", "Mobile")), birthday = MonthDay.now())
    private val calls = listOf(
        CallEntry(1, "+919000000004", null, Kind.Outgoing, now - day, 12 * 60, false),
        CallEntry(2, "+919000000004", null, Kind.Missed, now - 3 * day, 0, false),
        CallEntry(3, "+919000000004", null, Kind.Incoming, now - 9 * day, 3_900, false),
    )
    private val recents = Recents.group(calls).map { RecentRow(it, "Asha Verma", null, asha.id, null) }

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

    @Test
    fun theCardTellsWhoTheyAreAndHowToReachThem() {
        rule.runOnUiThread {
            rule.activity.setShowWhenLocked(true)
            rule.activity.setTurnScreenOn(true)
            rule.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        rule.setContent {
            GhantiTheme(amoled = false) {
                ContactCard(asha, null, recents, emptySet(), record = io.github.jaswantk917.ghanti.data.RecordChoice(emptyMap(), io.github.jaswantk917.ghanti.data.AutoRecord.Chosen), hiddenFaces = emptySet(), actions = actions, onDismiss = {})
            }
        }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_500)
        rule.waitForIdle()
        rule.onNodeWithText("Asha Verma").assertIsDisplayed()
        rule.onNodeWithText("Birthday today").assertIsDisplayed()
        rule.onNodeWithText("Talked yesterday · 12 min").assertIsDisplayed()
        rule.onNodeWithText("Call").assertIsDisplayed()
        rule.onNodeWithText("Text").assertIsDisplayed()
        snap("contact-card")
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Suggest above Recents"))
        rule.onNodeWithText("Record their calls").assertIsDisplayed()
        rule.onNodeWithText("Suggest above Recents").assertIsDisplayed()
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Missed"))
        rule.onNodeWithText("History").assertIsDisplayed()
        snap("contact-card-history")
    }

    @Test
    fun withNoPhotoAPictureCanBePicked() {
        val picked = java.util.concurrent.atomic.AtomicReference<String?>(null)
        val picking = object : ContactCardActions by actions {
            override fun setPicture(contactId: Long, key: String?) { picked.set(key) }
        }
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        rule.setContent {
            GhantiTheme(amoled = false) {
                ContactCard(asha, null, recents, emptySet(), record = null, hiddenFaces = emptySet(), actions = picking, onDismiss = {})
            }
        }
        rule.waitForIdle()
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Open in Contacts"))
        rule.onAllNodesWithContentDescription("Drawn portrait")[0].assertHasClickAction().performClick()
        rule.waitForIdle()
        rule.onAllNodesWithContentDescription("Drawn portrait")[0].assertIsSelected()
        assertEquals("portrait:0", picked.get())
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Asha Verma"))
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        snap("contact-card-portrait")
    }

    @Test
    fun recentTextsShowAndOpenTheChat() {
        val opened = java.util.concurrent.atomic.AtomicReference<String?>(null)
        val texting = object : ContactCardActions by actions {
            override fun message(number: String) { opened.set(number) }
        }
        val texts = listOf(
            CardText("See you at 7", now - day, mine = true, number = "+919000000004"),
            CardText("Reached home", now - 2 * day, mine = false, number = "+919000000004"),
            CardText("Call me when free", now - 4 * day, mine = false, number = "+919000000004"),
        )
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        rule.setContent {
            GhantiTheme(amoled = false) {
                ContactCard(asha, null, recents, emptySet(), record = null, hiddenFaces = emptySet(), actions = texting, onDismiss = {}, texts = { _, _ -> texts })
            }
        }
        rule.waitForIdle()
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Call me when free"))
        rule.onNodeWithText("Texts").assertIsDisplayed()
        rule.onNodeWithText("You: See you at 7").assertIsDisplayed()
        rule.onNodeWithText("Reached home").assertIsDisplayed()
        snap("contact-card-texts")
        rule.onNodeWithText("Reached home").performClick()
        assertEquals("+919000000004", opened.get())
    }

    /** a made-up photo (colour bands and a round "head"), kept as a picked photo for the card to show */
    private fun madeUpPhoto(): String = io.github.jaswantk917.ghanti.ui.incall.Picks.savePhoto(rule.activity, asha.id, madeUpBitmap())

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

    /** a face in a list opens the card: its picture grows out of the face into the card's top, and goes back as it closes */
    @Test
    fun theFaceGrowsIntoTheCardAndBack() {
        val photo = madeUpPhoto()
        val face = madeUpBitmap().asImageBitmap()
        var open by mutableStateOf(false)
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        rule.setContent {
            GhantiTheme(amoled = false) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                    var at by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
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
        // the card reads their photo first, off the main thread
        repeat(40) { if (rule.onAllNodesWithTag("card-name", useUnmergedTree = true).fetchSemanticsNodes().isEmpty()) { Thread.sleep(25); rule.mainClock.advanceTimeByFrame() } }
        listOf(16L, 48L, 64L, 80L, 96L, 128L).forEachIndexed { i, ms -> rule.mainClock.advanceTimeBy(ms); frame("fly-${i + 1}") }
        rule.mainClock.advanceTimeBy(1_500)
        frame("fly-open")
        assertEquals("the face steps aside while its picture is in the card", "face", CardOrigin.away)
        // pulled part way down, the picture heads for the face; pulled back up, it's back in the card
        val list = rule.onAllNodes(hasScrollAction()).onFirst()
        list.performTouchInput { down(center); moveBy(androidx.compose.ui.geometry.Offset(0f, 300f)); moveBy(androidx.compose.ui.geometry.Offset(0f, 300f)) }
        repeat(3) { rule.mainClock.advanceTimeByFrame() }
        frame("drag-down")
        list.performTouchInput { moveBy(androidx.compose.ui.geometry.Offset(0f, -300f)); moveBy(androidx.compose.ui.geometry.Offset(0f, -300f)); advanceEventTime(400); up() }
        rule.mainClock.advanceTimeBy(1_500)
        frame("drag-up")
        assertTrue("still open", open)
        // swiped away: the picture goes back down into the face
        list.performTouchInput { down(center) }
        for (i in 1..3) {
            list.performTouchInput { moveBy(androidx.compose.ui.geometry.Offset(0f, 220f)) }
            rule.mainClock.advanceTimeByFrame()
            frame("back-drag-$i")
        }
        // let go moving down: it goes, and the picture lands back in the face
        list.performTouchInput { moveBy(androidx.compose.ui.geometry.Offset(0f, 120f)); up() }
        listOf(16L, 48L, 64L, 80L, 96L, 128L).forEachIndexed { i, ms -> rule.mainClock.advanceTimeBy(ms); frame("back-${i + 1}") }
        rule.mainClock.autoAdvance = true
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
        frame("back-home")
        assertEquals("the face is back", null, CardOrigin.away)
        assertFalse("the card has gone", open)
    }

    /** every frame of the picture landing in the card, to check by eye or by measure that it never snaps into place */
    @Test
    fun thePictureLandsWithoutASnap() {
        val photo = madeUpPhoto()
        val face = madeUpBitmap().asImageBitmap()
        var open by mutableStateOf(false)
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        rule.setContent {
            GhantiTheme(amoled = false) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                    var at by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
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
        repeat(140) { rule.mainClock.advanceTimeByFrame(); frame("land-%03d".format(it)) }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals("the face steps aside while its picture is in the card", "face", CardOrigin.away)
        // closed, so no card's left open behind the next test
        open = false
        rule.waitForIdle()
        assertEquals("the face is back", null, CardOrigin.away)
    }

    /** scrolled while the picture's still out on its own, before the card has come to rest: the picture never goes */
    @Test
    fun scrolledBeforeTheCardRestsThePictureStays() {
        val photo = madeUpPhoto()
        val face = madeUpBitmap().asImageBitmap()
        var open by mutableStateOf(false)
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        rule.setContent {
            GhantiTheme(amoled = false) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                    var at by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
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
        // the picture's in, the card's still settling: a finger scrolls it part way up, and holds it there
        repeat(24) { rule.mainClock.advanceTimeByFrame() }
        val list = rule.onAllNodes(hasScrollAction()).onFirst()
        // every frame of it, to measure that the picture doesn't jump as the card's own takes over from the one that flew
        shot("scroll-00")
        list.performTouchInput { down(center) }
        for (i in 1..8) {
            list.performTouchInput { moveBy(androidx.compose.ui.geometry.Offset(0f, -30f)) }
            rule.mainClock.advanceTimeByFrame()
            shot("scroll-%02d".format(i))
        }
        val held = photoIn(shot("scroll-held"))
        assertTrue("the picture's on screen while the card's held part way up ($held)", held > 1_000)
        list.performTouchInput { up() }
        rule.mainClock.autoAdvance = true
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
        val after = photoIn(shot("scroll-let-go"))
        assertTrue("the picture's on screen once it's let go ($after)", after > 1_000)
        val c = collapsed("Asha Verma")
        assertTrue("let go part way, it settles open or in the bar: $c", c < 0.01f || c > 0.99f)
        open = false
        rule.waitForIdle()
    }

    /** the screen now, a moment after the last frame so it's reached the screen */
    private fun shot(name: String): Bitmap {
        Thread.sleep(150)
        val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()!!.copy(Bitmap.Config.ARGB_8888, false)
        val dir = File(rule.activity.getExternalFilesDir(null), "screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return shot
    }

    /** how much of the made-up photo shows in the top half of the screen, where the card's picture is */
    private fun photoIn(shot: Bitmap): Int {
        val colours = listOf(0xFF2E6F95, 0xFF5FA8D3, 0xFFF4A259, 0xFF8CB369, 0xFFF2D0A9).map { it.toInt() }
        var n = 0
        for (y in 0 until shot.height / 2 step 2) for (x in 0 until shot.width step 2) {
            val p = shot.getPixel(x, y)
            if (colours.any { c -> kotlin.math.abs(android.graphics.Color.red(p) - android.graphics.Color.red(c)) + kotlin.math.abs(android.graphics.Color.green(p) - android.graphics.Color.green(c)) + kotlin.math.abs(android.graphics.Color.blue(p) - android.graphics.Color.blue(c)) < 30 }) n++
        }
        return n
    }

    /** the screen as drawn now: the card is its own window; a moment for it to reach the screen */
    private fun frame(name: String) {
        Thread.sleep(150)
        snap(name)
    }

    @Test
    fun theBigPictureAndNameGoUpIntoTheBar() {
        val called = java.util.concurrent.atomic.AtomicReference<String?>(null)
        val calling = object : ContactCardActions by actions {
            override fun phoneCall(number: String) { called.set(number) }
        }
        val photo = madeUpPhoto()
        val texts = (1..6).map { CardText("Text number $it", now - it * day, mine = it % 2 == 0, number = "+919000000004") }
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        rule.setContent {
            GhantiTheme(amoled = false) {
                ContactCard(asha, null, recents, emptySet(), record = null, hiddenFaces = emptySet(), actions = calling, onDismiss = {}, picture = photo, texts = { _, _ -> texts })
            }
        }
        // the card reads the photo off the main thread first
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("card-name", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
        rule.onNodeWithTag("pinned").assertDoesNotExist()
        val nameAtTop = rule.onNodeWithTag("card-name", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
        frame("bar-0")
        // the finger moves up and stops (no fling): each step drawn as it is, before it settles
        rule.mainClock.autoAdvance = false
        val list = rule.onAllNodes(hasScrollAction()).onFirst()
        val step = with(rule.density) { 54.dp.toPx() }
        for (i in 1..4) {
            list.performTouchInput { down(center); moveBy(androidx.compose.ui.geometry.Offset(0f, -step)); advanceEventTime(400); moveBy(androidx.compose.ui.geometry.Offset(0f, 0f)); up() }
            rule.mainClock.advanceTimeByFrame()
            frame("bar-$i")
            // put the finger back down where it stopped: the next step carries on from here
        }
        rule.mainClock.autoAdvance = true
        rule.mainClock.advanceTimeBy(1_500)
        rule.waitForIdle()
        frame("bar-docked")
        // in the bar: the name sits in it, and its call button calls
        val bar = rule.onNodeWithTag("pinned").fetchSemanticsNode().boundsInRoot
        val name = rule.onNodeWithTag("card-name", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("the name moved up into the bar: $name in $bar (it began at $nameAtTop)", name.top >= bar.top && name.top < bar.bottom)
        // the big Call is still in sight: no second one in the bar yet
        rule.onNodeWithTag("bar-actions").assertDoesNotExist()
        // further down, it's gone under the bar, and the bar's own Call calls
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("History"))
        rule.waitForIdle()
        frame("bar-actions")
        rule.onNode(hasContentDescription("Call") and hasAnyAncestor(hasTestTag("bar-actions"))).performClick()
        assertEquals(asha.numbers[0].number, called.get())
        // a tap on the bar takes it all back down
        rule.onNodeWithTag("pinned").performClick()
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
        rule.onNodeWithTag("pinned").assertDoesNotExist()
        assertEquals(nameAtTop, rule.onNodeWithTag("card-name", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top, 2f)
    }

    @Test
    fun lettingGoHalfwaySettles() {
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        val texts = (1..6).map { CardText("Text number $it", now - it * day, mine = false, number = "+919000000004") }
        rule.setContent {
            GhantiTheme(amoled = false) {
                ContactCard(asha, null, recents, emptySet(), record = null, hiddenFaces = emptySet(), actions = actions, onDismiss = {}, texts = { _, _ -> texts })
            }
        }
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
        val list = rule.onAllNodes(hasScrollAction()).onFirst()
        // a little past halfway: it goes the rest of the way into the bar
        val most = with(rule.density) { 140.dp.toPx() }
        list.performTouchInput { down(center); moveBy(androidx.compose.ui.geometry.Offset(0f, -most)); advanceEventTime(400); moveBy(androidx.compose.ui.geometry.Offset(0f, 0f)); up() }
        rule.mainClock.advanceTimeBy(1_500)
        rule.waitForIdle()
        val c = collapsed("Asha Verma")
        assertTrue("settled in the bar: $c", c > 0.99f)
    }

    /** flicked up part way rather than drawn up slowly: it still ends open or in the bar, never stuck half way */
    @Test
    fun aFlickPartWaySettles() {
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        val texts = (1..6).map { CardText("Text number $it", now - it * day, mine = false, number = "+919000000004") }
        rule.setContent {
            GhantiTheme(amoled = false) {
                ContactCard(asha, null, recents, emptySet(), record = null, hiddenFaces = emptySet(), actions = actions, onDismiss = {}, texts = { _, _ -> texts })
            }
        }
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
        val list = rule.onAllNodes(hasScrollAction()).onFirst()
        val step = with(rule.density) { 12.dp.toPx() }
        list.performTouchInput { down(center); repeat(6) { advanceEventTime(16); moveBy(androidx.compose.ui.geometry.Offset(0f, -step)) }; up() }
        rule.mainClock.advanceTimeBy(3_000)
        rule.waitForIdle()
        val c = collapsed("Asha Verma")
        assertTrue("settled open or in the bar, not half way: $c", c < 0.01f || c > 0.99f)
    }

    /**
     * How far the big picture and name have gone up into the bar, 0 open to 1 in the bar, read from how far the list
     * is scrolled: the name's own place in the list (unseen, there for screen readers) against the list's top.
     */
    private fun collapsed(name: String): Float = with(rule.density) {
        val list = rule.onAllNodes(hasScrollAction()).onFirst().fetchSemanticsNode().boundsInRoot.top
        val place = rule.onNode(hasText(name), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
        (list + 280.dp.toPx() - place) / (280 - 64).dp.toPx()
    }

    @Test
    fun aRecordedCallPlaysFromTheCard() {
        // the made-up call 1 was recorded; its file isn't real, so only the player's look is checked
        val recorded = Recents.group(calls).map {
            RecentRow(it, "Asha Verma", null, asha.id, null, recordings = mapOf(1L to CallRecording(1L, now - day, 12 * 60_000L, "We said seven at the station")))
        }
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        rule.setContent {
            GhantiTheme(amoled = false) {
                ContactCard(asha, null, recorded, emptySet(), record = null, hiddenFaces = emptySet(), actions = actions, onDismiss = {}, texts = { _, _ -> emptyList() })
            }
        }
        rule.waitForIdle()
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasContentDescription("Play recording"))
        rule.onNodeWithContentDescription("Play recording").assertIsDisplayed()
        rule.onNodeWithText("We said seven at the station", substring = true).assertIsDisplayed()
        // only the recorded call has a player
        assertEquals(1, rule.onAllNodesWithContentDescription("Play recording").fetchSemanticsNodes().size)
        snap("contact-card-recording")
    }

    @Test
    fun callsCanBeIgnoredAlwaysOrOnASchedule() {
        var rules by mutableStateOf<Map<String, IgnoreRule>>(emptyMap())
        val ignoring = object : ContactCardActions by actions {
            override fun setIgnoreRule(numbers: List<String>, rule: IgnoreRule?) {
                val keys = numbers.map { it.filter(Char::isDigit).takeLast(10) }
                rules = if (rule == null) rules - keys.toSet() else rules + keys.associateWith { rule }
            }
        }
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        rule.setContent {
            GhantiTheme(amoled = false) {
                ContactCard(asha, null, recents, emptySet(), record = null, hiddenFaces = emptySet(), actions = ignoring, onDismiss = {}, ignoreRules = rules)
            }
        }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_500)
        rule.waitForIdle()
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Ignore their calls"))
        rule.onNodeWithText("Their calls ring as usual").assertIsDisplayed()
        rule.onNodeWithText("Ignore their calls").performClick()
        rule.mainClock.advanceTimeBy(600)
        rule.waitForIdle()
        // Always
        rule.onAllNodesWithText("Always").onLast().performClick()
        rule.mainClock.advanceTimeBy(600)
        rule.waitForIdle()
        rule.onNodeWithText("Always rings without a sound").assertIsDisplayed()
        rule.onAllNodesWithText("Quiet now").onFirst().assertIsDisplayed()
        snap("contact-card-ignore-always")
        // Schedule -> Work hours preset -> All day
        rule.onAllNodesWithText("Schedule").onLast().performClick()
        rule.mainClock.advanceTimeBy(600)
        rule.waitForIdle()
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Suggest above Recents"))
        rule.onNodeWithText("Work hours").performClick()
        rule.mainClock.advanceTimeBy(600)
        rule.waitForIdle()
        rule.onNodeWithText("Weekdays · 9 am – 6 pm").assertIsDisplayed()
        snap("contact-card-ignore-schedule")
        rule.onNodeWithText("All day").performClick()
        rule.mainClock.advanceTimeBy(600)
        rule.waitForIdle()
        rule.onNodeWithText("Weekdays · all day").assertIsDisplayed()
        assertEquals(IgnoreRule.Schedule(IgnoreRules.WEEKDAYS, allDay = true, startMin = 9 * 60, endMin = 18 * 60), rules["9000000004"])
    }

    @Test
    fun loadingOverlayShowsWhileFetchingBiggerPhotoAndDismissesOnTap() {
        var dismissed = false
        rule.runOnUiThread { rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true) }
        rule.mainClock.autoAdvance = false
        rule.setContent {
            GhantiTheme(amoled = false) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                    CardLoadingOverlay(onDismiss = { dismissed = true })
                }
            }
        }
        Thread.sleep(200)
        rule.mainClock.advanceTimeBy(350)
        rule.onNodeWithText("Loading photo…").assertIsDisplayed()
        snap("contact-card-loading")
        rule.onNodeWithText("Loading photo…").performClick()
        rule.mainClock.advanceTimeBy(100)
        assertTrue(dismissed)
    }

    @Test
    fun switchingContactDuringDismissMountsFreshSheetWithoutStuckPopup() {
        val other = Contact(9_999_002L, "Babu Bhaiya", null, false, listOf(PhoneNumber("+91 90000 00005", "Shop")))
        var active by mutableStateOf<Contact?>(asha)
        var token by mutableStateOf(1L)
        rule.runOnUiThread {
            rule.activity.setShowWhenLocked(true)
            rule.activity.setTurnScreenOn(true)
            rule.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        rule.setContent {
            GhantiTheme(amoled = false) {
                active?.let { c ->
                    val openToken = token
                    androidx.compose.runtime.key(c.id, openToken) {
                        ContactCard(
                            c, null, recents, emptySet(), record = null, hiddenFaces = emptySet(),
                            actions = actions,
                            onDismiss = { if (token == openToken) active = null },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_500)
        rule.onNodeWithText("Asha Verma").assertIsDisplayed()
        // Immediately switch to a different contact (simulating tapping another row during fly-home dismiss)
        rule.runOnUiThread {
            token++
            active = other
        }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_500)
        rule.onNodeWithText("Babu Bhaiya").assertIsDisplayed()
        // Re-open the same contact with a fresh token (simulating tapping same row during fly-home dismiss)
        rule.runOnUiThread {
            token++
            active = other
        }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_500)
        rule.onNodeWithText("Babu Bhaiya").assertIsDisplayed()
    }

    /** the whole screen as it is: the card is its own window over the test's */
    private fun snap(name: String) {
        val dir = File(rule.activity.getExternalFilesDir(null), "screens").apply { mkdirs() }
        val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
