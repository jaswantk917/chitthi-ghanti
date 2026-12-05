package io.github.jaswantk917.ghanti.ui.components

import io.github.jaswantk917.ghanti.ui.util.motionDelay
import kotlin.math.roundToInt
import kotlin.math.max
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import io.github.jaswantk917.ghanti.ui.incall.CapSpots
import io.github.jaswantk917.ghanti.ui.incall.CapSpot
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.size
import kotlinx.coroutines.delay

/**
 * It's their birthday: a striped party cap with a pom-pom, popping onto their picture with a bounce and a little
 * wiggle, the way the cake does. [size] is its width; it's a little taller than wide, its brim at the bottom.
 */
@Composable
fun BirthdayCap(modifier: Modifier = Modifier, size: Dp, tilt: Float = -18f) {
    val scheme = MaterialTheme.colorScheme
    val pop = remember { Animatable(0f) }
    val wiggle = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        motionDelay(250)
        pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
        repeat(2) {
            wiggle.animateTo(-8f, tween(90))
            wiggle.animateTo(8f, tween(140))
        }
        wiggle.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }
    val stripe = scheme.tertiary
    val base = scheme.tertiaryContainer
    val pom = scheme.primary
    val rim = scheme.surface
    Canvas(
        modifier
            .size(size, size * 1.15f)
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
                rotationZ = tilt + wiggle.value
                // it pops up from its brim, where it sits on their head
                transformOrigin = TransformOrigin(0.5f, 1f)
            }
            .semantics { contentDescription = "Birthday cap" },
    ) {
        val w = this.size.width
        val h = this.size.height
        val pomR = w * 0.13f
        val tip = Offset(w / 2, pomR * 1.4f)
        val cone = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(w * 0.9f, h * 0.92f)
            quadraticTo(w / 2, h * 1.02f, w * 0.1f, h * 0.92f)
            close()
        }
        drawPath(cone, rim, style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.08f))
        drawPath(cone, base)
        // diagonal stripes, kept inside the cone
        clipPath(cone) {
            val band = w * 0.16f
            var y = -h
            while (y < h * 2) {
                val stripePath = Path().apply {
                    moveTo(0f, y)
                    lineTo(w, y - w * 0.5f)
                    lineTo(w, y - w * 0.5f + band)
                    lineTo(0f, y + band)
                    close()
                }
                drawPath(stripePath, stripe)
                y += band * 2.2f
            }
        }
        drawCircle(rim, radius = pomR * 1.25f, center = tip)
        drawCircle(pom, radius = pomR, center = tip)
        drawOval(rim.copy(alpha = 0.9f), topLeft = Offset(w * 0.08f, h * 0.86f), size = Size(w * 0.84f, h * 0.12f))
    }
}

/**
 * The cap on a full photo drawn edge to edge ([ContentScale.Crop]) in this box: on the head the phone's own face
 * finder spots, a little tilted. No head found, no cap: the cake and "Birthday today" still say it.
 */
@Composable
fun PhotoCap(photo: ImageBitmap, modifier: Modifier = Modifier) {
    val spot by produceState<CapSpot?>(null, photo) { value = withContext(Dispatchers.Default) { CapSpots.find(photo.asAndroidBitmap()) } }
    val found = spot ?: return
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxSize()) {
        val place = CapSpots.place(found, photo.width.toFloat(), photo.height.toFloat(), constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()) ?: return@BoxWithConstraints
        BirthdayCap(
            Modifier.offset { IntOffset(place.left.roundToInt(), place.top.roundToInt()) },
            size = with(density) { place.width.toDp() },
            tilt = -12f,
        )
    }
}
