package io.github.jaswantk917.ghanti.ui.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.jaswantk917.ghanti.ui.util.Haptic
import io.github.jaswantk917.ghanti.ui.util.rememberHaptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Framing a photo into the square a person's picture is kept as. At zoom 1 the photo covers the square; an [offset]
 * (in the square's pixels, from centred) moves it, and the photo's edge is never let inside the square.
 */
object Framing {
    /** the scale at which [image] just covers a [window]-sized square */
    fun cover(image: Size, window: Float) = window / min(image.width, image.height)

    /** [offset] pulled back so the photo still covers the square */
    fun clamp(offset: Offset, zoom: Float, image: Size, window: Float): Offset {
        val s = cover(image, window) * zoom
        val x = ((image.width * s - window) / 2).coerceAtLeast(0f)
        val y = ((image.height * s - window) / 2).coerceAtLeast(0f)
        return Offset(offset.x.coerceIn(-x, x), offset.y.coerceIn(-y, y))
    }

    /** what the square shows, in the photo's own pixels */
    fun crop(offset: Offset, zoom: Float, image: Size, window: Float): Rect {
        val s = cover(image, window) * zoom
        val side = window / s
        val cx = image.width / 2 - offset.x / s
        val cy = image.height / 2 - offset.y / s
        return Rect(cx - side / 2, cy - side / 2, cx + side / 2, cy + side / 2)
    }

    /** read small enough to frame comfortably (a 50 MP photo would be hundreds of MB), upright as taken */
    fun decode(context: Context, uri: Uri): Bitmap? = runCatching {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longest = max(info.size.width, info.size.height)
            if (longest > MAX_EDGE) {
                val f = MAX_EDGE.toFloat() / longest
                decoder.setTargetSize((info.size.width * f).roundToInt().coerceAtLeast(1), (info.size.height * f).roundToInt().coerceAtLeast(1))
            }
        }
    }.getOrNull()

    /** the square, cut from [image] and kept at the size contact photos are */
    fun cut(image: Bitmap, rect: Rect): Bitmap {
        val left = rect.left.roundToInt().coerceIn(0, image.width - 1)
        val top = rect.top.roundToInt().coerceIn(0, image.height - 1)
        val side = rect.width.roundToInt().coerceAtMost(min(image.width - left, image.height - top)).coerceAtLeast(1)
        return Bitmap.createScaledBitmap(Bitmap.createBitmap(image, left, top, side, side), OUT, OUT, true)
    }

    private const val MAX_EDGE = 2048
    const val OUT = 720
}

/**
 * A photo you picked, to frame for someone's picture: drag it and pinch it in the square; the circle shows what round
 * pictures of them will show. Let go past the photo's edge and it springs back.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FrameSheet(source: Uri, onDone: (Bitmap) -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val motion = MaterialTheme.motionScheme
    val image by produceState<Bitmap?>(null, source) { value = withContext(Dispatchers.IO) { Framing.decode(context, source) } }
    var zoom by remember { mutableFloatStateOf(1f) }
    // the square's size on screen, which the offset is measured in
    var window by remember { mutableFloatStateOf(1f) }
    val offset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val scope = rememberCoroutineScope()
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp).systemBarsPadding(),
            verticalArrangement = Arrangement.Center,
        ) {
            Text("Frame their picture", style = MaterialTheme.typography.headlineSmallEmphasized, color = Color.White)
            Spacer(Modifier.height(20.dp))
            BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f).clipToBounds(), contentAlignment = Alignment.Center) {
                window = constraints.maxWidth.toFloat()
                val bitmap = image
                if (bitmap == null) {
                    LoadingIndicator()
                    return@BoxWithConstraints
                }
                val size = Size(bitmap.width.toFloat(), bitmap.height.toFloat())
                val picture = remember(bitmap) { bitmap.asImageBitmap() }
                Canvas(
                    Modifier.fillMaxSize().semantics { contentDescription = "Photo to frame" }.pointerInput(size, window) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                zoom = (zoom * event.calculateZoom()).coerceIn(1f, 4f)
                                val pan = event.calculatePan()
                                scope.launch { offset.snapTo(offset.value + pan) }
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            } while (event.changes.any { it.pressed })
                            // let go: back inside the photo on a spring
                            scope.launch { offset.animateTo(Framing.clamp(offset.value, zoom, size, window), motion.defaultSpatialSpec()) }
                        }
                    },
                ) {
                    val s = Framing.cover(size, window) * zoom
                    val w = size.width * s
                    val h = size.height * s
                    drawImage(
                        picture,
                        dstOffset = IntOffset((window / 2 + offset.value.x - w / 2).roundToInt(), (window / 2 + offset.value.y - h / 2).roundToInt()),
                        dstSize = IntSize(w.roundToInt(), h.roundToInt()),
                        filterQuality = FilterQuality.Medium,
                    )
                    // outside the circle goes dim: inside is what their round pictures show
                    val outside = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(Rect(Offset.Zero, this@Canvas.size))
                        addOval(Rect(Offset.Zero, this@Canvas.size))
                    }
                    drawPath(outside, Color.Black.copy(alpha = 0.55f))
                    drawCircle(Color.White.copy(alpha = 0.9f), radius = this.size.minDimension / 2 - 1.dp.toPx(), style = Stroke(1.5.dp.toPx()))
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { haptics.play(Haptic.Tap); onCancel() }) { Text("Cancel", color = Color.White) }
                Spacer(Modifier.padding(4.dp))
                Button(
                    enabled = image != null,
                    onClick = {
                        val bitmap = image ?: return@Button
                        val size = Size(bitmap.width.toFloat(), bitmap.height.toFloat())
                        haptics.play(Haptic.Segment)
                        onDone(Framing.cut(bitmap, Framing.crop(Framing.clamp(offset.value, zoom, size, window), zoom, size, window)))
                    },
                ) { Text("Use photo") }
            }
        }
    }
}
