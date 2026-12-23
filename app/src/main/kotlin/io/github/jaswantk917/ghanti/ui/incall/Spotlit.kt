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
internal fun Modifier.spotlit(
    shape: Shape,
    beam: Color = if (io.github.jaswantk917.sheet.LocalDarkTheme.current) Color.White else MaterialTheme.colorScheme.primary,
    restingRim: Color = Color.Transparent,
): Modifier {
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
    // the state is read while drawing, so the sweep only redraws the card
    return drawWithContent {
        drawContent()
        val x = size.width * sweep.value
        val h = size.height
        val centre = Offset(x, h / 2)
        val radius = minOf(size.width * 0.55f, h * 1.3f).coerceAtLeast(h * 0.75f)
        drawRect(Brush.radialGradient(listOf(beam.copy(alpha = 0.28f), beam.copy(alpha = 0.09f), Color.Transparent), centre, radius = radius))
        // a slanted glint at the beam's heart
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, beam.copy(alpha = 0.18f), Color.Transparent),
                start = Offset(x - radius * 0.45f, 0f),
                end = Offset(x + radius * 0.2f, h),
            ),
        )
        val outline = shape.createOutline(size, layoutDirection, this)
        if (restingRim.alpha > 0f) {
            drawOutline(outline, restingRim, style = Stroke(width = 2.5.dp.toPx()))
        }
        // the rim lights up near the beam (outer half clips cleanly to the card's shape)
        drawOutline(
            outline,
            Brush.radialGradient(listOf(beam.copy(alpha = 0.9f), Color.Transparent), centre, radius = radius * 1.25f),
            style = Stroke(width = 3.5.dp.toPx()),
        )
    }
}

private const val SWEEP_MS = 2_200
