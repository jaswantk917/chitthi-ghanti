package io.github.jaswantk917.ghanti.incall

import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.annotation.RequiresApi
import org.w3c.dom.Element
import java.io.InputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * A buzz pattern in the form the phone saves next to its ringtone: steps of a strength for a time,
 * maybe with a part that repeats, or a run of taps. All ten of the Pixel 9's (2026-11-26) are one or the other.
 */
internal sealed interface BuzzPattern {
    /** [amplitude] 0 to 255, or [VibrationEffect.DEFAULT_AMPLITUDE] */
    data class Step(val ms: Long, val amplitude: Int)

    /** with no [loop], the whole of [lead] repeats */
    data class Steps(val lead: List<Step>, val loop: List<Step>) : BuzzPattern

    data class Tap(val primitive: String, val scale: Float, val delayMs: Int)

    data class Taps(val taps: List<Tap>) : BuzzPattern

    companion object {
        /** null for anything else (an envelope, a named effect, a broken file): the ring then buzzes the classic way */
        fun read(input: InputStream): BuzzPattern? = try {
            val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(input).documentElement
            when (root.tagName) {
                "vibration-effect" -> effect(root)
                "vibration-select" -> root.children().filter { it.tagName == "vibration-effect" }.firstNotNullOfOrNull(::effect)
                else -> null
            }
        } catch (e: Exception) {
            null
        }

        private fun effect(element: Element): BuzzPattern? {
            val parts = element.children()
            return when {
                parts.size == 1 && parts[0].tagName == "waveform-effect" -> steps(parts[0])
                parts.isNotEmpty() && parts.all { it.tagName == "primitive-effect" } -> Taps(parts.map(::tap))
                else -> null
            }
        }

        private fun steps(waveform: Element): Steps? {
            val parts = waveform.children()
            val repeating = parts.filter { it.tagName == "repeating" }
            if (repeating.size > 1 || (repeating.size == 1 && parts.last() != repeating[0])) return null
            if (parts.any { it.tagName != "waveform-entry" && it.tagName != "repeating" }) return null
            val lead = parts.filter { it.tagName == "waveform-entry" }.map(::step)
            val loop = repeating.firstOrNull()?.children()?.map { if (it.tagName == "waveform-entry") step(it) else return null }.orEmpty()
            return Steps(lead, loop).takeIf { (lead + loop).any { it.ms > 0 && it.amplitude != 0 } }
        }

        private fun step(entry: Element): Step {
            val amplitude = entry.getAttribute("amplitude")
            return Step(
                ms = entry.getAttribute("durationMs").toLong().also { require(it >= 0) },
                amplitude = if (amplitude == "default") VibrationEffect.DEFAULT_AMPLITUDE else amplitude.toInt().also { require(it in 0..255) },
            )
        }

        private fun tap(primitive: Element): Tap {
            // a start offset instead of a pause isn't something this reads; better the classic buzz than a wrong rhythm
            require(primitive.getAttribute("delayType").let { it.isEmpty() || it == "pause" })
            return Tap(
                primitive = primitive.getAttribute("name").also { require(it in PRIMITIVES) },
                scale = primitive.getAttribute("scale").ifEmpty { "1" }.toFloat().also { require(it in 0f..1f) },
                delayMs = primitive.getAttribute("delayMs").ifEmpty { "0" }.toInt().also { require(it >= 0) },
            )
        }

        private fun Element.children(): List<Element> =
            (0 until childNodes.length).map { childNodes.item(it) }.filterIsInstance<Element>()

        private val PRIMITIVES = mapOf(
            "click" to VibrationEffect.Composition.PRIMITIVE_CLICK,
            "thud" to VibrationEffect.Composition.PRIMITIVE_THUD,
            "spin" to VibrationEffect.Composition.PRIMITIVE_SPIN,
            "quick_rise" to VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
            "slow_rise" to VibrationEffect.Composition.PRIMITIVE_SLOW_RISE,
            "quick_fall" to VibrationEffect.Composition.PRIMITIVE_QUICK_FALL,
            "tick" to VibrationEffect.Composition.PRIMITIVE_TICK,
            "low_tick" to VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
        )

        /** the pattern, repeating for as long as the call rings; null when this phone can't play it */
        @RequiresApi(Build.VERSION_CODES.BAKLAVA)
        fun BuzzPattern.forRinging(vibrator: Vibrator): VibrationEffect? = try {
            when (this) {
                is Steps ->
                    if (loop.isEmpty()) VibrationEffect.createRepeatingEffect(lead.wave())
                    else if (lead.isEmpty()) VibrationEffect.createRepeatingEffect(loop.wave())
                    else VibrationEffect.createRepeatingEffect(lead.wave(), loop.wave())
                is Taps -> {
                    val ids = taps.map { PRIMITIVES.getValue(it.primitive) }
                    if (!vibrator.arePrimitivesSupported(*ids.distinct().toIntArray()).all { it }) {
                        null
                    } else {
                        val composition = VibrationEffect.startComposition()
                        taps.forEachIndexed { i, tap -> composition.addPrimitive(ids[i], tap.scale, tap.delayMs) }
                        VibrationEffect.createRepeatingEffect(composition.compose())
                    }
                }
            }
        } catch (e: IllegalArgumentException) {
            null
        }

        private fun List<Step>.wave() = VibrationEffect.createWaveform(map { it.ms }.toLongArray(), map { it.amplitude }.toIntArray(), -1)
    }
}
