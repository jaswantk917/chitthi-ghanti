package io.github.jaswantk917.ghanti.ui.util

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

/**
 * The same spring, for something flown across the screen into its place. A spring ends by jumping to where it's
 * going once it's near enough, and the theme's near enough is a hundredth of the way: 15 px over a flight from the
 * foot of the screen to the top, a visible snap as it lands. This one's near enough is under half a pixel of that.
 */
fun FiniteAnimationSpec<Float>.landing(): FiniteAnimationSpec<Float> =
    (this as? SpringSpec<Float>)?.let { spring(it.dampingRatio, it.stiffness, visibilityThreshold = 0.0003f) } ?: this
