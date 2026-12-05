package io.github.jaswantk917.ghanti.ui.util

import android.animation.ValueAnimator
import kotlinx.coroutines.delay

/**
 * A wait between steps of an animation (a stagger, a beat before something pops in), stretched or shrunk with the
 * phone's animation speed the way Compose's own animations are, and none at all with animations off. A plain
 * delay() keeps its milliseconds whatever the setting, so at 1.5x the steps came early and out of step.
 */
suspend fun motionDelay(ms: Long) {
    val scale = ValueAnimator.getDurationScale()
    if (scale > 0f && ms > 0) delay((ms * scale).toLong())
}
