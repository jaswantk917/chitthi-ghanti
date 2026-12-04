package io.github.jaswantk917.ghanti.ui.incall

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.core.graphics.ColorUtils
import androidx.graphics.shapes.Morph
import io.github.jaswantk917.ghanti.data.CallStyle
import io.github.jaswantk917.ghanti.incall.CallUi
import io.github.jaswantk917.ghanti.ui.components.Avatar
import kotlin.math.cos
import kotlin.math.sin

/**
 * What fills the top of the photo page. A contact's sharp photo; without one, a picture made of what
 * Tring knows: their small photo, their initial, the delivery's colours, a stranger's quiet grey, or
 * the people on a group call. With the photo page chosen every call gets it (user, 2026-11-28: the
 * classic page turning up among photo ones "looks bad and out of place").
 */
sealed interface CallArt {
    val seed: PhotoColors.Seed

    class Photo(val image: ImageBitmap, override val seed: PhotoColors.Seed) : CallArt

    /** a photo too small to fill the top: shown whole in a soft shape, over a blur of itself */
    class Small(val image: ImageBitmap, override val seed: PhotoColors.Seed) : CallArt

    /** [letter] is null for a name with none, like a number saved as a name */
    class Letter(val letter: String?, override val seed: PhotoColors.Seed) : CallArt

    /** a drawn portrait picked on their card ([Portraits]) */
    class Portrait(val index: Int, override val seed: PhotoColors.Seed) : CallArt

    /** a symbol picked on their card ([Picks]) */
    class Symbol(val icon: androidx.compose.ui.graphics.vector.ImageVector, override val seed: PhotoColors.Seed) : CallArt

    class Courier(val ride: Boolean, override val seed: PhotoColors.Seed) : CallArt

    data object Stranger : CallArt {
        override val seed = PhotoColors.GREY
    }

    class Group(val people: List<CallUi>, override val seed: PhotoColors.Seed) : CallArt
}

/** Where the call screen stands on its top: still reading a photo, the classic page instead, or this. */
sealed interface ArtState {
    data object Pending : ArtState
    data object Classic : ArtState
    class Ready(val art: CallArt) : ArtState
}

/** the colours a made picture gives the page */
internal object ArtColors {
    // page-friendly hues spread round the wheel: red, orange, amber, green, teal, blue, violet, pink
    private val HUES = floatArrayOf(25f, 50f, 80f, 140f, 190f, 250f, 290f, 340f)
    private const val CHROMA = 40f

    /** the same colour every time this name calls */
    fun forName(name: String) = PhotoColors.Seed(HUES[name.hashCode().mod(HUES.size)], CHROMA)

    /** a brand's own colour when it's known and there's only one; otherwise a warm amber */
    fun forBrand(brands: List<String>): PhotoColors.Seed = brands.singleOrNull()?.let { BRANDS[it.lowercase()] }?.let(::seedOf) ?: DELIVERY

    private fun seedOf(rgb: Int): PhotoColors.Seed {
        val hct = FloatArray(3)
        ColorUtils.colorToM3HCT(rgb or (0xFF shl 24), hct)
        return if (hct[1] < PhotoColors.MIN_CHROMA) PhotoColors.GREY else PhotoColors.Seed(hct[0], hct[1])
    }

    private val DELIVERY = PhotoColors.Seed(60f, CHROMA)

    // the colour each is known by; black-and-white ones (Uber, Urban Company) come out grey
    private val BRANDS = mapOf(
        "swiggy" to 0xFC8019, "instamart" to 0xFC8019, "zomato" to 0xE23744, "blinkit" to 0xF8CB46, "bistro" to 0xF8CB46,
        "zepto" to 0x5B1E9F, "bigbasket" to 0x84C225, "bbnow" to 0x84C225, "dunzo" to 0x00D290, "uber" to 0x000000,
        "rapido" to 0xF9C933, "ola" to 0xCBDB2A, "porter" to 0x1C4DE8, "amazon" to 0xFF9900, "flipkart" to 0x2874F0,
        "ekart" to 0x2874F0, "myntra" to 0xFF3F6C, "meesho" to 0x9F2089, "nykaa" to 0xFC2779, "jiomart" to 0x0078AD,
        "tata 1mg" to 0xFF6F61, "pharmeasy" to 0x10847E, "licious" to 0xD11243, "domino's" to 0x006491,
        "pizza hut" to 0xEE3124, "kfc" to 0xA3080C, "mcdonald's" to 0xFFC72C, "delhivery" to 0xEE3C26,
        "blue dart" to 0x4D148C, "dtdc" to 0xE31E24, "india post" to 0xE2231A, "shiprocket" to 0x735AE5,
        "lenskart" to 0x00BAC6, "urban company" to 0x000000,
    )
}

/** a picture for the call made from what Tring knows, for when there's no photo to read */
internal fun madeArt(call: CallUi): CallArt {
    val person = call.person
    val guess = call.outcome?.guess
    return when {
        call.participants.isNotEmpty() -> CallArt.Group(call.participants, ArtColors.forName(call.title))
        person != null -> Picks.art(person.picture, person.name)
            ?: CallArt.Letter(person.name.firstOrNull { it.isLetter() }?.uppercase(), ArtColors.forName(person.name))
        guess != null -> CallArt.Courier(guess.ride, ArtColors.forBrand(guess.brands))
        else -> CallArt.Stranger
    }
}

/** the top of this call's screen when the photo page is chosen: their photo once it's read, else a made one */
@Composable
fun rememberCallArt(call: CallUi, style: CallStyle): ArtState {
    if (style != CallStyle.Photo) return ArtState.Classic
    val made = remember(call.participants, call.person, call.outcome?.guess) { madeArt(call) }
    val photo = call.person?.let { it.fullPhoto ?: it.photo }?.takeIf { call.participants.isEmpty() } ?: return ArtState.Ready(made)
    val context = LocalContext.current
    val state by produceState(CallPhotos.cached(photo) ?: PhotoState.Pending, photo) { value = CallPhotos.load(context, photo) }
    return when (val read = state) {
        PhotoState.Pending -> ArtState.Pending
        PhotoState.None -> ArtState.Ready(made)
        is PhotoState.Ready -> ArtState.Ready(
            if (read.photo.sharp) CallArt.Photo(read.photo.image, read.photo.seed) else CallArt.Small(read.photo.image, read.photo.seed),
        )
    }
}

/**
 * A made top: a field in the page's colour with a few big, soft shapes drifting across it while the
 * call rings, the way the classic page's do, and the picture where a face would be in a photo.
 * [scale] is the photo's breath and speaker zoom; [colour] drains on hold and when the call ends.
 */
@Composable
internal fun MadeTop(art: CallArt, scale: Float, colour: Float, moving: Boolean) {
    val scheme = MaterialTheme.colorScheme
    // a drawn portrait fills the top the way a photo does
    if (art is CallArt.Portrait) {
        Portrait(
            art.index,
            Modifier.fillMaxSize().saturation(colour).graphicsLayer {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0.5f, 0.4f)
            },
        )
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize().saturation(colour).background(scheme.primaryContainer)) {
        val side = maxWidth
        if (art is CallArt.Small) {
            // where blur can't run (before Android 12) the wash stays mostly colour, so the stretched pixels don't show
            Image(
                art.image, null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().blur(56.dp).graphicsLayer { alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.85f else 0.25f },
            )
        }
        Wander(moving, Modifier.fillMaxSize())
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0.5f, FOCUS)
            },
            contentAlignment = BiasAlignment(0f, FOCUS * 2f - 1f),
        ) {
            val ink = scheme.primary
            when (art) {
                is CallArt.Small -> Image(
                    art.image, null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(side * 0.56f).clip(MaterialShapes.Cookie12Sided.toShape()),
                )
                is CallArt.Letter ->
                    if (art.letter != null) {
                        Text(
                            art.letter,
                            color = ink,
                            style = MaterialTheme.typography.displayLargeEmphasized,
                            fontWeight = FontWeight.Black,
                            fontSize = with(LocalDensity.current) { (side * 0.62f).toSp() },
                            lineHeight = 1.em,
                        )
                    } else {
                        Icon(Icons.Rounded.Person, null, tint = ink, modifier = Modifier.size(side * 0.5f))
                    }
                is CallArt.Courier -> Icon(
                    if (art.ride) Icons.Rounded.LocalTaxi else Icons.Rounded.DeliveryDining, null,
                    tint = ink, modifier = Modifier.size(side * 0.56f),
                )
                is CallArt.Group -> {
                    val shown = art.people.take(3)
                    val each = side * 0.36f
                    val step = each * 0.62f
                    Box(Modifier.size(width = each + step * (shown.size - 1), height = each)) {
                        shown.forEachIndexed { i, p ->
                            Avatar(p.person?.name, p.person?.photo, p.number, Modifier.offset(x = step * i), size = each, picture = p.person?.picture)
                        }
                    }
                }
                is CallArt.Symbol -> Icon(art.icon, null, tint = ink, modifier = Modifier.size(side * 0.5f))
                CallArt.Stranger, is CallArt.Photo, is CallArt.Portrait -> Unit
            }
        }
    }
}

// a face sits about 40% down a contact photo; a made picture sits there too, so names line up the same
private const val FOCUS = 0.42f

/** big soft shapes in the page's colours, drifting while the call rings and easing to a stop after */
@Composable
private fun Wander(moving: Boolean, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val speed by animateFloatAsState(if (moving) 1f else 0f, MaterialTheme.motionScheme.slowEffectsSpec(), label = "wander")
    var clock by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(moving) {
        var last = withFrameNanos { it }
        while (moving || speed > 0f) {
            withFrameNanos { now ->
                clock += (now - last) / 1e9f * speed
                last = now
            }
        }
    }
    val shapes = remember { listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.SoftBurst).map { Morph(it, it) } }
    val colors = listOf(scheme.secondaryContainer, scheme.tertiaryContainer, scheme.surfaceContainerHighest)
    val path = remember { Path() }
    val matrix = remember { Matrix() }
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        shapes.forEachIndexed { i, morph ->
            // each on its own slow loop, never in step with the others, half off the edges
            val t = clock * (0.05f + 0.013f * i) + i * 2.1f
            val at = Offset(w * (0.5f + 0.5f * sin(t * 2.1f + i)), h * (0.45f + 0.4f * cos(t * 1.7f + i * 2.3f)))
            val piece = w * (0.7f + 0.12f * (i % 2))
            path.rewind()
            morph.toPath(0f, path)
            matrix.reset()
            matrix.translate(at.x - piece / 2f, at.y - piece / 2f)
            matrix.scale(piece, piece)
            path.transform(matrix)
            rotate(clock * (6f + 2f * i) * (if (i % 2 == 0) 1f else -1f) + i * 40f, at) {
                drawPath(path, colors[i].copy(alpha = 0.55f))
            }
        }
    }
}

/** [amount] 1 keeps every colour, 0 leaves greys */
private fun Modifier.saturation(amount: Float) = if (amount >= 1f) this else drawWithCache {
    val paint = Paint().apply { colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(amount) }) }
    onDrawWithContent {
        drawIntoCanvas { canvas ->
            canvas.saveLayer(size.toRect(), paint)
            drawContent()
            canvas.restore()
        }
    }
}
