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
import kotlin.math.roundToInt

/**
 * Where a contact card was opened from: the face you tapped, on screen. The card's big picture grows out of that face
 * as the card comes up, and shrinks back into it as the card goes, so it's one picture moving, never two.
 */
object CardOrigin {
    /** the face whose picture is out in the card just now; it stays unseen meanwhile */
    var away by mutableStateOf<String?>(null)
        private set
    private var pending: Pair<String, Rect>? = null
    private var at = 0L

    /** a face was tapped to open its card; [key] names that face so it can step aside while its picture is away */
    fun start(key: String, face: LayoutCoordinates?) {
        if (face == null || !face.isAttached) return
        pending = key to face.screenRect()
        at = SystemClock.uptimeMillis()
    }

    /** the face the card being opened came from, if it came from one just now; each tap opens one card */
    internal fun take(): Pair<String, Rect>? {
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
 * card comes up; on the way out it's tied to the card: as the card goes down (finger, a tap on the dim, Back) the
 * picture leaves it and closes in on the face in step, and comes back if the card's pulled back up.
 */
@Stable
internal class CardTrip(val key: String, val face: Rect) {
    enum class Leg { Out, Landed }

    /** 0 at the face, 1 in the card, on the way in */
    val p = Animatable(0f)
    var leg by mutableStateOf(Leg.Out)

    /**
     * In from the face on the card's own spring, made to settle rather than snap the last bit of the way, then the
     * card's picture takes over. Landed, it sits right on the card's own picture and moves with it, and it's handed
     * over only once the card has come to rest: until then where the card rests isn't known, and handing over sooner
     * puts it in the wrong place.
     */
    suspend fun flyIn(spec: FiniteAnimationSpec<Float>) {
        p.animateTo(1f, spec.landing())
        snapshotFlow { !rest.isNaN() }.first { it }
        leg = Leg.Landed
    }

    /** the card's big picture, where it lands; it moves as the card slides, and the picture follows it */
    var photo: LayoutCoordinates? = null

    /** how far down the card is now, in the same pixels as where it rests; the screen's foot is gone */
    var offset: () -> Float = { Float.NaN }
    var foot = Float.NaN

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
    }

    /** whether the big picture is out at the top of the card, not tucked up in the bar */
    var open: () -> Boolean = { true }

    /** how far up the card still is: 1 where it rests (or above, springing past), 0 gone */
    fun up(): Float {
        val now = offset()
        if (now.isNaN() || rest.isNaN() || foot.isNaN() || foot <= rest) return 1f
        return ((foot - now) / (foot - rest)).coerceIn(0f, 1f)
    }

    /** the card's picture as it's drawn, from its box on screen: moved and shrunk part way into the bar once it's scrolled */
    var drawn: (Rect) -> Drawn = { Drawn(it) }

    /**
     * The picture is out of the card, on its own. On the way in, until the card has come to rest; scroll the card up
     * toward its bar before that and it flies on, into the card's shrinking picture, and the card's own takes over the
     * moment it's landed there. Once it's in, the card's own picture has it unless the card's going down.
     */
    fun flying(): Boolean = if (leg == Leg.Out) open() || p.isRunning else open() && up() < 0.999f

    /** where the picture is, and the part of it that shows: the round face at the start, the card's picture as drawn at the end */
    fun shape(): Drawn {
        val card = photo?.takeIf { it.isAttached }?.screenRect()?.let(drawn) ?: return Drawn(face, radius = face.minDimension / 2f, shade = 0f)
        val t = if (leg == Leg.Out) p.value else up()
        val k = t.coerceIn(0f, 1f)
        val box = lerp(face, card.box, t)
        return Drawn(box, card.insetX * k, card.insetY * k, androidx.compose.ui.util.lerp(box.minDimension / 2f, card.radius, k), card.shade * k)
    }

    fun rect(): Rect = shape().box
}

/**
 * The card's picture as it's drawn on the screen: its [box] (moved and shrunk part way into the bar if the card's
 * scrolled), and the part of that box that shows, [insetX] and [insetY] in from its sides with corners [radius].
 * [shade]: how much of the fade at its foot shows.
 */
internal class Drawn(val box: Rect, val insetX: Float = 0f, val insetY: Float = 0f, val radius: Float = 0f, val shade: Float = 1f)

/**
 * The picture in flight, above the card and the dimmed screen behind it. It's drawn in a window of its own so
 * the card, still sliding up, doesn't cut it off; gone once it's landed.
 */
@Composable
internal fun TripPicture(trip: CardTrip, art: CallArt) {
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
        // the face steps aside once its picture is up over it, not before, so there's never a gap
        LaunchedEffect(Unit) {
            withFrameNanos {}
            withFrameNanos {}
            CardOrigin.leave(trip.key)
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
                        alpha = if (trip.flying()) 1f else 0f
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
                    },
            ) {
                if (art is CallArt.Photo) {
                    Image(art.image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    MadeTop(art, scale = 1f, colour = 1f, moving = false)
                }
                // the card picture's foot, fading into the card, comes with it
                Box(
                    Modifier.fillMaxSize()
                        .graphicsLayer { alpha = trip.shape().shade }
                        .background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to page.copy(alpha = 0.9f))),
                )
            }
        }
    }
}

private object TopLeft : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize) = IntOffset.Zero
}
