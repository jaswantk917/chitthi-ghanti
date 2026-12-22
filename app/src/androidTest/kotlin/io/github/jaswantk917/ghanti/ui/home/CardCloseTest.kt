package io.github.jaswantk917.ghanti.ui.home

import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.KeyEvent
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import io.github.jaswantk917.ghanti.GhantiApp
import io.github.jaswantk917.ghanti.data.CallEntry
import io.github.jaswantk917.ghanti.data.Contact
import io.github.jaswantk917.ghanti.data.Kind
import io.github.jaswantk917.ghanti.data.PhoneNumber
import io.github.jaswantk917.ghanti.data.RecentRow
import io.github.jaswantk917.ghanti.data.Recents
import io.github.jaswantk917.ghanti.data.WhatsApp
import io.github.jaswantk917.ghanti.ui.theme.GhantiTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertTrue
import java.io.File
import kotlin.math.abs

/**
 * The card going away, every animation four times slower, at night with the page pure black: the picture should go
 * back into the face you opened it from, the whole way, with nothing showing that shouldn't.
 */
class CardCloseTest {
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
    private var amoledWas = false
    private var open by mutableStateOf(false)
    private var faceAt: Rect? = null
    private lateinit var faceShot: Bitmap

    @Before fun black() {
        amoledWas = GhantiApp.instance.prefs.settings.value.amoled
        GhantiApp.instance.prefs.update { it.copy(amoled = true) }
    }

    @After fun back() {
        GhantiApp.instance.prefs.update { it.copy(amoled = amoledWas) }
    }

    @Test fun backOnceItsRested() {
        show(top = 520.dp, watch = "in")
        rest()
        pressBack()
        goesHome(frames("back"))
    }

    @Test fun backFromTheBar() {
        show(top = 520.dp)
        rest()
        val list = rule.onAllNodes(hasScrollAction()).onFirst()
        list.performTouchInput { down(center); repeat(30) { moveBy(Offset(0f, -40f)) }; up() }
        rule.mainClock.advanceTimeBy(6_000)
        shot("bar-start")
        pressBack()
        goesHome(frames("bar"))
    }

    @Test fun backBeforeItsRested() {
        show(top = 520.dp)
        repeat(30) { rule.mainClock.advanceTimeByFrame() }
        pressBack()
        goesHome(frames("early"))
    }

    @Test fun letGoOnItsWayDown() {
        show(top = 520.dp)
        rest()
        val list = rule.onAllNodes(hasScrollAction()).onFirst()
        val still = head(shot("drag-rest"))!!
        list.performTouchInput { down(center) }
        val held = mutableListOf<Seen>()
        for (i in 0 until 40) {
            list.performTouchInput { moveBy(Offset(0f, 20f)) }
            rule.mainClock.advanceTimeByFrame()
            held += see("drag-held-%03d".format(i))
        }
        // held, it's the card's own picture, going down with the card under the finger, its size unchanged
        assertTrue("the picture left the card while it was held: ${held.map { it.head?.n }}", held.all { it.head != null && abs(it.head.n - still.n) < still.n * 0.03f })
        assertTrue("it didn't go down with the card: ${held.map { it.head?.y?.toInt() }}", held.last().head!!.y > still.y + 300f)
        list.performTouchInput { up() }
        goesHome(frames("drag"), thrown = true)
    }

    @Test fun aFaceNearTheTop() {
        show(top = 140.dp, watch = "high-in")
        rest()
        pressBack()
        goesHome(frames("high"))
    }

    @Test fun lowResPhotoFliesCleanlyInAndBack() {
        show(top = 520.dp, watch = "small-in", lowRes = true)
        rest()
        shot("small-open")
        pressBack()
        goesHome(frames("small-back"))
    }

    @Test fun noBrightLineAsItShrinksIntoTheBar() {
        show(top = 520.dp)
        rest()
        val list = rule.onAllNodes(hasScrollAction()).onFirst()
        list.performTouchInput { down(center) }
        val seen = (0 until 50).map { i ->
            list.performTouchInput { moveBy(Offset(0f, -7f)) }
            rule.mainClock.advanceTimeByFrame()
            see("shrink-%03d".format(i))
        }
        list.performTouchInput { up() }
        val worst = seen.maxOf { it.line }
        assertTrue("a bright line along the picture's foot, $worst brighter than inside, in ${seen.filter { it.line == worst }.map { it.name }}", worst <= 8)
        assertTrue("it shrank: ${seen.map { it.head?.n }}", seen.last().head!!.n < seen.first().head!!.n * 0.8f)
    }

    /** what a frame showed: the picture's round head (none if the picture's nowhere), any bright line along its foot, the card */
    private class Seen(val name: String, val head: Head?, val line: Int, val open: Boolean)
    private class Head(val x: Float, val y: Float, val n: Int) { val at get() = Offset(x, y) }

    /** the picture's head a frame ago, to follow it by */
    private var last: Head? = null

    private fun see(name: String): Seen {
        val shot = shot(name)
        val head = head(shot, last?.at)
        if (head != null) last = head
        return Seen(name, head, head?.let { line(shot, it) } ?: 0, open)
    }

    /** a frame that moves far more than the frames around it, or turns straight back: a hop or a judder */
    private fun hops(path: List<Offset>): List<Int> {
        val steps = path.zipWithNext { a, b -> b - a }
        return steps.indices.filter { i ->
            val s = steps[i].getDistance()
            val around = (maxOf(0, i - 2)..minOf(steps.size - 1, i + 2)).filter { it != i }.maxOfOrNull { steps[it].getDistance() } ?: 0f
            val back = i + 1 < steps.size && (
                (steps[i].x * steps[i + 1].x < 0 && abs(steps[i].x) > 6f && abs(steps[i + 1].x) > 6f) ||
                    (steps[i].y * steps[i + 1].y < 0 && abs(steps[i].y) > 6f && abs(steps[i + 1].y) > 6f))
            (s > 20f && s > 2.5f * around) || back
        }
    }

    /**
     * The picture goes home: there in every frame, on a straight line from where it set off into the face, no hops,
     * at the face before the card's gone (and in about half a second), the face itself showing again just as it
     * was, and never a bright line along the picture's foot.
     */
    /** [thrown]: let go of on its way down, it carries on as it was going and curves home, never a straight line */
    private fun goesHome(seen: List<Seen>, thrown: Boolean = false) {
        val face = head(faceShot)!!.at
        val names = seen.map { it.name }
        assertTrue("the picture's missing in ${seen.filter { it.head == null }.map { it.name }}", seen.all { it.head != null })
        val path = seen.map { it.head!!.at }
        // from where it left the card: let go of on its way down, the card has it a frame or two more
        val left = (seen.indexOfFirst { it.head!!.n < seen.first().head!!.n * 0.97f } - 1).coerceAtLeast(0)
        val from = path[left]
        val off = path.drop(left).maxOf { offLine(it, from, face) }
        assertTrue("$off px off the straight line home: ${path.map { "(${it.x.toInt()},${it.y.toInt()})" }}", thrown || off < 12f)
        val steps = path.zipWithNext { a, b -> (b - a).getDistance() }
        assertTrue("it hopped ${steps.max()} px: ${steps.map { it.toInt() }}", steps.max() < 80f)
        assertTrue("it hopped or juddered after ${hops(path).map { names[it] }}: ${steps.map { it.toInt() }}", hops(path).isEmpty())
        val there = path.indices.firstOrNull { i -> path.drop(i).all { (it - face).getDistance() < 3f } }
        assertTrue("it never settled on the face: ${path.map { "(${it.x.toInt()},${it.y.toInt()})" }}", there != null)
        val gone = seen.indexOfFirst { !it.open }
        assertTrue("the card went (frame $gone) before the picture was home (frame $there)", gone == -1 || gone >= there!!)
        // four times slowed, half a second is 120 frames
        assertTrue("home only at frame $there of $names", there!! <= 150)
        val worst = seen.maxOf { it.line }
        assertTrue("a bright line along the picture's foot, $worst brighter than inside, in ${seen.filter { it.line == worst }.map { it.name }}", worst <= 8)
        // the face, back just as it was before the card opened
        val r = faceAt!!
        val last = shot("${seen.last().name}-end")
        var diff = 0L; var n = 0
        for (y in r.top.toInt() until r.bottom.toInt()) for (x in r.left.toInt() until r.right.toInt()) {
            val a = faceShot.getPixel(x, y); val b = last.getPixel(x, y)
            diff += abs(android.graphics.Color.red(a) - android.graphics.Color.red(b)) + abs(android.graphics.Color.green(a) - android.graphics.Color.green(b)) + abs(android.graphics.Color.blue(a) - android.graphics.Color.blue(b)); n++
        }
        assertTrue("the face isn't back as it was: ${diff / n} off", diff / n < 6)
    }

    /** the way in, from the face: there every frame, near the straight line up, never a hop, never a bright line at its foot */
    private fun goesIn(seen: List<Seen>) {
        assertTrue("the picture's missing in ${seen.filter { it.head == null }.map { it.name }}", seen.all { it.head != null })
        val path = seen.map { it.head!!.at }
        val from = head(faceShot)!!.at
        val to = path.last()
        val off = path.maxOf { offLine(it, from, to) }
        assertTrue("$off px off the straight line up: ${path.map { "(${it.x.toInt()},${it.y.toInt()})" }}", off < 30f)
        val below = path.maxOf { it.y } - maxOf(from.y, to.y)
        assertTrue("it went $below px down before coming up", below < 4f)
        val steps = path.zipWithNext { a, b -> (b - a).getDistance() }
        assertTrue("it hopped ${steps.max()} px: ${steps.map { it.toInt() }}", steps.max() < 160f)
        assertTrue("it hopped or juddered after ${hops(path).map { seen[it].name }}: ${steps.map { it.toInt() }}", hops(path).isEmpty())
        val worst = seen.maxOf { it.line }
        assertTrue("a bright line along the picture's foot, $worst brighter than inside, in ${seen.filter { it.line == worst }.map { it.name }}", worst <= 8)
    }

    private fun offLine(at: Offset, a: Offset, b: Offset): Float {
        val d = b - a
        return abs(d.x * (at.y - a.y) - d.y * (at.x - a.x)) / d.getDistance()
    }

    private fun show(top: Dp, watch: String? = null, lowRes: Boolean = false) {
        val photo = io.github.jaswantk917.ghanti.ui.incall.Picks.savePhoto(rule.activity, asha.id, madeUpBitmap(if (lowRes) 240 else 720))
        val face = madeUpBitmap(if (lowRes) 240 else 720).asImageBitmap()
        rule.runOnUiThread {
            rule.activity.setShowWhenLocked(true); rule.activity.setTurnScreenOn(true)
            // these run long, a frame at a time: the screen stays on for them (this window only, not the phone's setting)
            rule.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        rule.setContent {
            val night = Configuration(LocalConfiguration.current).apply { uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES }
            CompositionLocalProvider(LocalConfiguration provides night) {
                GhantiTheme(amoled = true) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                        var at by remember { mutableStateOf<LayoutCoordinates?>(null) }
                        Image(
                            face, "Asha", contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.padding(start = 20.dp, top = top).size(48.dp)
                                .onGloballyPositioned { at = it; faceAt = it.screenRect() }
                                .graphicsLayer { if (CardOrigin.away == "face") alpha = 0f }
                                .clip(CircleShape)
                                .clickable { CardOrigin.start("face", at); open = true },
                        )
                        if (open) ContactCard(asha, null, recents, emptySet(), record = null, hiddenFaces = emptySet(), actions = actions, onDismiss = { open = false }, picture = photo)
                    }
                }
            }
        }
        rule.waitForIdle()
        faceShot = shot("face")
        rule.mainClock.autoAdvance = false
        rule.onNodeWithContentDescription("Asha").performClick()
        repeat(40) { if (rule.onAllNodesWithTag("card-name", useUnmergedTree = true).fetchSemanticsNodes().isEmpty()) { Thread.sleep(25); rule.mainClock.advanceTimeByFrame() } }
        if (watch != null) goesIn((0 until 110).map { i -> rule.mainClock.advanceTimeByFrame(); rule.mainClock.advanceTimeByFrame(); see("$watch-%03d".format(i)) })
    }

    /** long enough, four times slowed, for the card to come up, stop springing and the picture to be handed over */
    private fun rest() {
        repeat(30) { rule.mainClock.advanceTimeBy(250); Thread.sleep(30) }
        shot("rested")
    }

    /** every frame until the card's gone, and a few after */
    private fun frames(name: String): List<Seen> {
        val seen = mutableListOf<Seen>()
        var after = 0
        for (i in 0 until 300) {
            rule.mainClock.advanceTimeByFrame()
            seen += see("$name-%03d".format(i))
            if (!open && ++after > 8) break
        }
        return seen
    }

    private fun pressBack() {
        val ui = InstrumentationRegistry.getInstrumentation().uiAutomation
        val t = SystemClock.uptimeMillis()
        ui.injectInputEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK, 0), true)
        ui.injectInputEvent(KeyEvent(t, t + 20, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK, 0), true)
        Thread.sleep(50)
    }

    /** colour bands and a round "head"; white at its foot, where a bright line along its edge would show most */
    private fun madeUpBitmap(size: Int = 720): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val s = size / 720f
        android.graphics.Canvas(bitmap).apply {
            val paint = android.graphics.Paint()
            listOf(0xFF2E6F95.toInt(), 0xFF5FA8D3.toInt(), 0xFFF4A259.toInt(), 0xFFF5F5F5.toInt()).forEachIndexed { i, c ->
                paint.color = c; drawRect(0f, i * 180f * s, size.toFloat(), (i + 1) * 180f * s, paint)
            }
            paint.color = 0xFFF2D0A9.toInt(); drawCircle(360f * s, 300f * s, 150f * s, paint)
            paint.color = 0xFF3D2B1F.toInt(); drawCircle(305f * s, 280f * s, 16f * s, paint); drawCircle(415f * s, 280f * s, 16f * s, paint)
        }
        return bitmap
    }

    /**
     * The middle and size of the made-up photo's round "head": of the picture nearest [near] (where it was a frame
     * ago), or the highest on the screen. The card's picture picker further down shows the same photo, small.
     */
    private fun head(shot: Bitmap, near: Offset? = null): Head? {
        val step = 2
        val w = shot.width / step
        val rows = (shot.height * 0.9f).toInt() / step
        val px = IntArray(shot.width * shot.height)
        shot.getPixels(px, 0, shot.width, 0, 0, shot.width, shot.height)
        val skin = BooleanArray(w * rows) { i ->
            val p = px[(i / w) * step * shot.width + (i % w) * step]
            abs(android.graphics.Color.red(p) - 0xF2) + abs(android.graphics.Color.green(p) - 0xD0) + abs(android.graphics.Color.blue(p) - 0xA9) < 30
        }
        val seen = BooleanArray(w * rows)
        val blobs = mutableListOf<Head>()
        val queue = IntArray(w * rows)
        for (i in skin.indices) {
            if (!skin[i] || seen[i]) continue
            var head = 0; var tail = 0; var sx = 0L; var sy = 0L; var n = 0
            queue[tail++] = i; seen[i] = true
            while (head < tail) {
                val c = queue[head++]; val x = c % w; val y = c / w
                sx += x; sy += y; n++
                for (d in intArrayOf(-1, 1, -w, w)) {
                    val o = c + d
                    if (o < 0 || o >= skin.size || (d == -1 && x == 0) || (d == 1 && x == w - 1)) continue
                    if (skin[o] && !seen[o]) { seen[o] = true; queue[tail++] = o }
                }
            }
            if (n >= 10) blobs += Head(sx.toFloat() / n * step, sy.toFloat() / n * step, n * step * step)
        }
        if (near == null) return blobs.minByOrNull { it.y }
        // a sliver of the head, cut off by the fade at the picture's foot, isn't the head
        val whole = blobs.filter { it.n >= (last?.n ?: 0) * 0.3f }.ifEmpty { blobs }
        return whole.minByOrNull { (it.at - near).getDistance() }
    }

    /**
     * How much brighter the picture's foot is, right at its edge, than just inside it, along its straight foot (not its
     * round corners) where there's nothing but the black page below. The fade there darkens toward the edge, so this
     * is never more than nothing unless the edge lets the picture through more than the fade does.
     */
    private fun line(shot: Bitmap, head: Head): Int {
        fun lum(x: Int, y: Int) = shot.getPixel(x, y).let { android.graphics.Color.red(it) + android.graphics.Color.green(it) + android.graphics.Color.blue(it) }
        val r = kotlin.math.sqrt(head.n / Math.PI).toFloat()
        var worst = 0
        var x = (head.x - 1.6f * r).toInt()
        while (x < head.x + 1.6f * r) {
            if (x in 0 until shot.width) {
                var y = (head.y + r).toInt()
                while (y < shot.height - 6 && lum(x, y) > 12) y++
                val e = y - 1
                if (e > head.y + r && (1..4).all { lum(x, e + it) <= 12 } && lum(x, e - 2) > 0) worst = maxOf(worst, lum(x, e) - lum(x, e - 2))
            }
            x += 2
        }
        return worst
    }

    private fun dir() = File(rule.activity.getExternalFilesDir(null), "screens").apply { mkdirs() }

    /** the screen now, a moment after the last frame so it's reached the screen */
    private fun shot(name: String): Bitmap {
        Thread.sleep(120)
        val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()!!.copy(Bitmap.Config.ARGB_8888, false)
        File(dir(), "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return shot
    }
}
