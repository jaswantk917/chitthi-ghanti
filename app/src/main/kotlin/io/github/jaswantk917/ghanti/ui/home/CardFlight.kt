package io.github.jaswantk917.ghanti.ui.home

import androidx.compose.runtime.mutableFloatStateOf
import android.view.WindowManager
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.flow.first
import io.github.jaswantk917.ghanti.ui.incall.CallArt
import io.github.jaswantk917.ghanti.ui.incall.MadeTop
import io.github.jaswantk917.ghanti.ui.util.landing
import kotlin.math.abs
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Where a contact card was opened from: the face you tapped, on screen. The card's big picture grows out of that face
 * as the card comes up, and shrinks back into it as the card goes, so it's one picture moving, never two.
 */
object CardOrigin {
    internal class Origin(val key: String, val rect: Rect, val coordinates: LayoutCoordinates?) {
        fun liveRect(): Rect = coordinates?.takeIf { it.isAttached }?.screenRect() ?: rect
    }

    /** the face whose picture is out in the card just now; it stays unseen meanwhile */
    var away by mutableStateOf<String?>(null)
        private set
    private var pending: Origin? = null
    private var at = 0L

    /** a face was tapped to open its card; [key] names that face so it can step aside while its picture is away */
    fun start(key: String, face: LayoutCoordinates?) {
        if (face == null || !face.isAttached) return
        pending = Origin(key, face.screenRect(), face)
        at = SystemClock.uptimeMillis()
    }

    /** the face the card being opened came from, if it came from one just now; each tap opens one card */
    internal fun take(): Origin? {
        val p = pending?.takeIf { SystemClock.uptimeMillis() - at < 1_500 }
        pending = null
        return p
    }

    internal fun leave(key: String) {
        away = key
    }

    internal fun back(key: String) {
        if (away == key) away = null
    }
}

/** this, where it is on the screen, presses and all */
internal fun LayoutCoordinates.screenRect(): Rect {
    val a = localToScreen(Offset.Zero)
    val b = localToScreen(Offset(size.width.toFloat(), size.height.toFloat()))
    return Rect(minOf(a.x, b.x), minOf(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y))
}

/**
 * The card's picture between the face you tapped and the card's top. On the way in it flies on its own spring as the
 * card comes up, aimed at where the card's picture will be once the card has come to rest, so it heads straight up
 * there rather than down toward the card still rising from the foot of the screen. On the way out it flies home on its
 * own spring too, straight from wherever it is into the face, the card falling away beneath it: never tied to the
 * card's own slide, which goes on creeping for a while after the card's left the screen.
 */
@Stable
internal class CardTrip(val key: String, val face: Rect, private val liveFace: (() -> Rect)? = null) {
    enum class Leg { Out, Landed, Home }

    /** on the way in: 0 where it set off from (the face, at first), 1 in the card */
    val p = Animatable(0f)

    /** on the way home: 1 where it left the card, 0 on the face */
    val home = Animatable(1f)

    /**
     * Thrown, off the straight way home: it carries on as it was going as it leaves the card, and that dies away as
     * it comes home, so letting go never stops it dead and sets it off again
     */
    private val driftX = Animatable(0f)
    private val driftY = Animatable(0f)
    private fun drift() = Offset(driftX.value, driftY.value)
    var leg by mutableStateOf(Leg.Out)

    /** the face, as the picture is drawn there: round, none of the card's fade */
    val faceShape = Drawn(face, radius = face.minDimension / 2f, shade = 0f, round = true)

    private fun targetFace(): Drawn {
        val r = liveFace?.invoke() ?: return faceShape
        return Drawn(r, radius = r.minDimension / 2f, shade = 0f, round = true)
    }

    /** where it set off from on the way in, and where it left the card on the way home */
    private var from = faceShape
    private var left: Drawn? = null
    private var flights = 0

    /** finished flying home and handed back to the real face */
    var landedHome by mutableStateOf(false)
        private set

    /**
     * In on the card's own spring, made to settle rather than snap the last bit of the way, then the card's picture
     * takes over. Landed, it sits right on the card's own picture and moves with it, and it's handed over only once
     * the card has come to rest: until then the two windows can be a frame apart, and handing over sooner shows that.
     */
    suspend fun flyIn(spec: FiniteAnimationSpec<Float>) {
        val mine = ++flights
        p.animateTo(1f, spec.landing())
        snapshotFlow { !rest.isNaN() }.first { it }
        if (flights != mine || leg != Leg.Out) return
        // handed over: the card's own picture shows from now, and this one stays over it, right on it, a few frames
        // more. They're drawn in two windows, either a frame ahead of the other: gone at once, one frame shows neither
        lingering = true
        leg = Leg.Landed
        try {
            repeat(4) { withFrameNanos { } }
        } finally {
            lingering = false
        }
    }

    /** landed, still drawn over the card's own picture for a few frames, so the hand-over never shows a gap */
    var lingering by mutableStateOf(false)
        private set

    /**
     * The card's going for good: from wherever the picture is now (in the card, in its bar, part way in) straight into
     * the face. [thrown]: how fast the picture was going as a finger let the card go, in pixels a second; it sets off
     * at that speed toward the face, so letting go is never a stop and a start.
     */
    suspend fun flyHome(spec: FiniteAnimationSpec<Float>, thrown: Offset = Offset.Zero, lead: Offset = Offset.Zero) {
        // on its way already (held a moment, then let go on down again), it carries on as it was going
        var along = home.velocity
        var off = Offset(driftX.velocity, driftY.velocity)
        landedHome = false
        lingering = false
        if (leg != Leg.Home) {
            flights++
            left = shape()
            leg = Leg.Home
            home.snapTo(1f)
            // an animation's first frame is its start, where it already is: thrown, it's a frame on by then
            driftX.snapTo(lead.x)
            driftY.snapTo(lead.y)
            along = 0f
            off = thrown
        }
        p.stop()
        coroutineScope {
            launch { driftX.animateTo(0f, spec, initialVelocity = off.x) }
            launch { driftY.animateTo(0f, spec, initialVelocity = off.y) }
            home.animateTo(0f, spec.landing(), initialVelocity = along)
        }
    }

    /** reveals the real face underneath; waits until [sheetGone] before hiding the flying copy so a closing sheet never covers the face */
    suspend fun finishHome(sheetGone: () -> Boolean = { true }) {
        val mine = flights
        CardOrigin.back(key)
        snapshotFlow { sheetGone() || flights != mine || leg != Leg.Home }.first { it }
        if (flights != mine || leg != Leg.Home) return
        lingering = true
        landedHome = true
        try {
            repeat(3) { withFrameNanos { } }
        } finally {
            lingering = false
        }
    }

    /** where the card's picture was laid out going into the last frame, and how long a frame is; while it's let go of */
    private var sampled: Offset? = null
    private var sampledAt = 0L
    private var frame = 0L

    /** a frame's begun: where the card's picture is, for how fast it's going */
    fun sample(now: Long) {
        if (sampledAt != 0L) frame = now - sampledAt
        sampledAt = now
        sampled = card()?.box?.center
    }

    fun unsample() {
        sampled = null
        sampledAt = 0L
        frame = 0L
    }

    /**
     * How fast the card's picture is going on the screen: from where it was going into the last frame to where it's
     * laid out now, in pixels a second of the animations' own time, which the phone's animation speed ([scale])
     * stretches.
     */
    /** how far the card's picture went in the last frame */
    fun lead(): Offset {
        val from = sampled ?: return Offset.Zero
        return (card()?.box?.center ?: return Offset.Zero) - from
    }

    fun speed(scale: Float): Offset {
        val from = sampled ?: return Offset.Zero
        val to = card()?.box?.center ?: return Offset.Zero
        if (frame <= 0L) return Offset.Zero
        return (to - from) / (frame / 1e9f) * scale
    }

    /** how far down the card was as a finger let it go; NaN once it's come to rest again, or while it's held */
    var letGoAt by mutableFloatStateOf(Float.NaN)

    /** let go of well past rest and moving down: the card's on its way out, not a small drag bouncing back up */
    fun falling(): Boolean = !letGoAt.isNaN() && !rest.isNaN() && offset() > letGoAt + 2f && (offset() - rest) > 80f

    /** Caught on its way down and pulled back up: from wherever the picture is now, back into the card. */
    suspend fun flyBack(spec: FiniteAnimationSpec<Float>) {
        if (leg != Leg.Home) return
        from = shape()
        landedHome = false
        lingering = false
        letGoAt = Float.NaN
        home.stop()
        driftX.snapTo(0f)
        driftY.snapTo(0f)
        p.snapTo(0f)
        leg = Leg.Out
        flyIn(spec)
    }

    /** whether it's home: landed on the face on its way out */
    fun isHome(): Boolean = leg == Leg.Home && !home.isRunning && home.value <= 0f && !driftX.isRunning && !driftY.isRunning

    /** whether it's home and finished lingering over the face */
    fun isFinished(): Boolean = landedHome && !lingering

    /** the card's big picture, where it lands; it moves as the card slides, and the picture follows it */
    var photo: LayoutCoordinates? = null

    /** the card itself, laid out, and how many layouts up from it the sheet it's on is: -1 till that's found */
    private var cardRoot: LayoutCoordinates? = null
    private var sheetUp = -1

    /**
     * The card's been laid out. The sheet it's on is the layout around it placed as far down its own box as the sheet
     * says it is; looked for while the sheet's away from the top (at first it's below the screen), and kept.
     */
    fun laidOut(card: LayoutCoordinates) {
        cardRoot = card
        if (sheetUp >= 0) return
        val now = offset()
        if (now.isNaN() || abs(now) < 1f) return
        var c = card
        for (up in 0..8) {
            val box = c.parentLayoutCoordinates ?: return
            if (abs(box.localPositionOf(c, Offset.Zero).y - now) < 0.5f) {
                sheetUp = up
                return
            }
            c = box
        }
    }

    /** the sheet and the box it slides in, laid out */
    private fun sheetIn(): Pair<LayoutCoordinates, LayoutCoordinates>? {
        if (sheetUp < 0) return null
        var c = cardRoot?.takeIf { it.isAttached } ?: return null
        repeat(sheetUp) { c = c.parentLayoutCoordinates ?: return null }
        return c to (c.parentLayoutCoordinates ?: return null)
    }

    /** how far down the card is now, in the same pixels as where it rests */
    var offset: () -> Float = { Float.NaN }

    /** a finger's on the card: wherever it holds the card still isn't where the card rests */
    var held by mutableStateOf(false)

    /**
     * Where the card rests when it's up: where it last came to a stop, open, with no finger on it. Not the highest it's
     * been: it springs up past where it rests as it opens, and comes back down.
     */
    var rest by mutableFloatStateOf(Float.NaN)
        private set

    fun rested(offset: Float) {
        if (!offset.isNaN()) rest = offset
        letGoAt = Float.NaN
    }

    /** whether the big picture is out at the top of the card, not tucked up in the bar */
    var open: () -> Boolean = { true }

    /** the card's picture as it's drawn, from its box on screen: moved and shrunk part way into the bar once it's scrolled */
    var drawn: (Rect) -> Drawn = { Drawn(it) }

    /**
     * The picture is out of the card, on its own. On the way in, until the card has come to rest; scroll the card up
     * toward its bar before that and it flies on, into the card's shrinking picture, and the card's own takes over the
     * moment it's landed there. On the way out, the whole way home.
     */
    fun flying(): Boolean = when (leg) {
        Leg.Out -> open() || p.isRunning
        Leg.Landed -> false
        Leg.Home -> !landedHome
    }

    /** the card's own picture as it's drawn just now; none before it's laid out */
    var card: () -> Drawn? = { photo?.takeIf { it.isAttached }?.screenRect()?.let(drawn) }

    /** the status bar the sheet makes room for at its top once it's up there, in pixels */
    var inset = 0f

    /**
     * How far the card has still to go, down the screen, to where it'll rest: up from the foot of the screen as it
     * opens, its top ends at the top of its window, or lower if it's shorter than that. The sheet makes room for the
     * status bar only as it gets up under it, so the card itself rests below that, however far down it is now.
     */
    var toRest: () -> Float = {
        sheetIn()?.let { (sheet, box) ->
            val top = box.localPositionOf(sheet, Offset.Zero).y
            val card = cardRoot?.takeIf { it.isAttached }?.let { box.localPositionOf(it, Offset.Zero).y } ?: top
            // the room the sheet's making at its top just now, and how tall it is without it
            val room = card - top
            val tall = sheet.size.height - room
            maxOf(inset, box.size.height - tall) - card
        } ?: 0f
    }

    /** how near where it rests the card is followed as it comes up, springing past and back; in pixels */
    var near = 40f

    /**
     * Where to aim on the way in, from the card's picture now, the card [left] short of where it'll rest: there, where
     * it'll rest, while it's coming up from far below, so the picture heads straight up and never down toward it; and
     * right on it once it's nearly there, so the picture moves with it as it springs past where it rests and back.
     */
    private fun aimFor(left: Float): Float = left * (1f - 1f / (1f + (left / near) * (left / near)))

    /** where the picture is, and the part of it that shows: the round face at one end, the card's picture as drawn at the other */
    fun shape(): Drawn {
        val card = card() ?: return if (leg == Leg.Home) between(targetFace(), left ?: from, home.value).moved(drift()) else from
        return when (leg) {
            Leg.Out -> between(from, card.moved(aimFor(toRest())), p.value)
            Leg.Landed -> card
            Leg.Home -> between(targetFace(), left ?: card, home.value).moved(drift())
        }
    }

    fun rect(): Rect = shape().box
}

/** [a] at 0, [b] at 1: the box all the way (a spring's overshoot included), the cut and fade within the two */
internal fun between(a: Drawn, b: Drawn, t: Float): Drawn {
    val k = t.coerceIn(0f, 1f)
    val box = lerp(a.box, b.box, t)
    // a round face stays round as it grows, whatever its box: its corners are half the box's narrower side
    val from = if (a.round) box.minDimension / 2f else a.radius
    return Drawn(
        box,
        androidx.compose.ui.util.lerp(a.insetX, b.insetX, k),
        androidx.compose.ui.util.lerp(a.insetY, b.insetY, k),
        androidx.compose.ui.util.lerp(from, b.radius, k),
        androidx.compose.ui.util.lerp(a.shade, b.shade, k),
    )
}

/**
 * The card's picture as it's drawn on the screen: its [box] (moved and shrunk part way into the bar if the card's
 * scrolled), and the part of that box that shows, [insetX] and [insetY] in from its sides with corners [radius].
 * [shade]: how much of the fade at its foot shows. [round]: a face, round whatever its size.
 */
internal class Drawn(val box: Rect, val insetX: Float = 0f, val insetY: Float = 0f, val radius: Float = 0f, val shade: Float = 1f, val round: Boolean = false) {
    fun moved(dy: Float) = Drawn(box.translate(0f, dy), insetX, insetY, radius, shade, round)
    fun moved(by: Offset) = Drawn(box.translate(by), insetX, insetY, radius, shade, round)
}

/**
 * The picture in flight, above the card and the dimmed screen behind it. It's drawn in a window of its own so
 * the card, still sliding up, doesn't cut it off; gone once it's landed.
 */
@Composable
internal fun TripPicture(trip: CardTrip, art: CallArt, leaveOrigin: Boolean = true) {
    val page = MaterialTheme.colorScheme.surface
    Popup(
        popupPositionProvider = TopLeft,
        // there the whole time the card is, so it's ready the moment the card's pulled down; touches go through it
        properties = PopupProperties(
            flags = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        var origin by remember { mutableStateOf<Offset?>(null) }
        // the face steps aside once its picture is up over it, not before, so there's never a gap.
        // a handoff popup mounted on dismiss must never re-hide a face that's already come back
        if (leaveOrigin) {
            LaunchedEffect(Unit) {
                withFrameNanos {}
                withFrameNanos {}
                if (trip.leg != CardTrip.Leg.Home || !trip.isHome()) CardOrigin.leave(trip.key)
            }
        }
        Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.localToScreen(Offset.Zero) }) {
            val at = origin ?: return@Box
            Box(
                Modifier
                    .layout { measurable, _ ->
                        val r = trip.rect()
                        val w = r.width.roundToInt().coerceAtLeast(1)
                        val h = r.height.roundToInt().coerceAtLeast(1)
                        val placeable = measurable.measure(Constraints.fixed(w, h))
                        layout(w, h) { placeable.place((r.left - at.x).roundToInt(), (r.top - at.y).roundToInt()) }
                    }
                    .graphicsLayer {
                        alpha = if (trip.flying() || trip.lingering) 1f else 0f
                        // laid out on whole pixels; this takes it the last fraction of a pixel to just where it's going,
                        // so it lands exactly on the card's own picture, which isn't rounded
                        val d = trip.shape()
                        val r = d.box
                        val sx = r.width / r.width.roundToInt().coerceAtLeast(1)
                        val sy = r.height / r.height.roundToInt().coerceAtLeast(1)
                        transformOrigin = TransformOrigin(0f, 0f)
                        scaleX = sx
                        scaleY = sy
                        translationX = (r.left - at.x) - (r.left - at.x).roundToInt()
                        translationY = (r.top - at.y) - (r.top - at.y).roundToInt()
                        // round as the face, then cut as the card's picture is, part way into its bar or not
                        shape = GenericShape { size, _ ->
                            addRoundRect(RoundRect(d.insetX / sx, d.insetY / sy, size.width - d.insetX / sx, size.height - d.insetY / sy, CornerRadius(d.radius / sx, d.radius / sy)))
                        }
                        clip = true
                        // the picture and its fade made one first, then cut: cut one at a time, an edge pixel half in
                        // shows more of the picture than the fade lets through inside, a bright line along its foot
                        compositingStrategy = CompositingStrategy.Offscreen
                    },
            ) {
                when (art) {
                    is CallArt.Photo -> Image(art.image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    is CallArt.Small -> Image(art.image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    else -> MadeTop(art, scale = 1f, colour = 1f, moving = false)
                }
                // the card picture's foot, fading into the card, comes with it
                Box(
                    Modifier.fillMaxSize()
                        .graphicsLayer { alpha = trip.shape().shade }
                        .background(Brush.verticalGradient(0.45f to Color.Transparent, 0.82f to page.copy(alpha = 0.72f), 1f to page)),
                )
            }
        }
    }
}

private object TopLeft : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize) = IntOffset.Zero
}
