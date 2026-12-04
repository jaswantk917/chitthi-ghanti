package io.github.jaswantk917.ghanti.ui.incall

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * A beam sweeping across a ringing card, again and again, like a lighthouse: of the two calls, the
 * one needing you is the lit one. A pool of light crosses the card with a slanted glint in it, and
 * the card's rim catches the light where the beam passes.
 *
 * Painted with gradients, so every phone shows it. Compose's own lighting (Modifier.illuminate) does
 * this with real light and a raised rim, but only in its 1.14 alpha (2026-12-04): worth moving to once
 * it's stable.
 */
@Composable
internal fun Modifier.spotlit(shape: Shape): Modifier {
    // across in a breath, then a pause, about a ring's rhythm
    val sweep = rememberInfiniteTransition(label = "sweep").animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = SWEEP_MS
                -0.3f at 0 using FastOutSlowInEasing
                1.3f at 1_500 using LinearEasing
                1.3f at SWEEP_MS
            },
        ),
        label = "beam",
    )
    // white shows on a dark card; on a light one the beam takes the theme's own colour, or it would vanish
    val beam = if (isSystemInDarkTheme()) Color.White else MaterialTheme.colorScheme.primary
    // the state is read while drawing, so the sweep only redraws the card
    return drawWithContent {
        drawContent()
        val x = size.width * sweep.value
        val h = size.height
        val centre = Offset(x, h / 2)
        drawRect(Brush.radialGradient(listOf(beam.copy(alpha = 0.34f), beam.copy(alpha = 0.12f), Color.Transparent), centre, radius = h * 1.3f))
        // a slanted glint at the beam's heart
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, beam.copy(alpha = 0.22f), Color.Transparent),
                start = Offset(x - h * 0.55f, 0f),
                end = Offset(x + h * 0.2f, h),
            ),
        )
        // the rim lights up near the beam and stays dark away from it
        drawOutline(
            shape.createOutline(size, layoutDirection, this),
            Brush.radialGradient(listOf(beam.copy(alpha = 0.7f), Color.Transparent), centre, radius = h * 1.6f),
            style = Stroke(width = 1.5.dp.toPx()),
        )
    }
}

private const val SWEEP_MS = 2_200
