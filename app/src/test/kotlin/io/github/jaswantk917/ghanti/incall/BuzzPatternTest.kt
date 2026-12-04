package io.github.jaswantk917.ghanti.incall

import io.github.jaswantk917.ghanti.incall.BuzzPattern.Step
import io.github.jaswantk917.ghanti.incall.BuzzPattern.Steps
import io.github.jaswantk917.ghanti.incall.BuzzPattern.Tap
import io.github.jaswantk917.ghanti.incall.BuzzPattern.Taps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BuzzPatternTest {
    private fun read(xml: String) = BuzzPattern.read(xml.byteInputStream())

    @Test
    fun `steps with comments between them`() = assertEquals(
        Steps(listOf(Step(40, 255), Step(40, 120), Step(600, 0)), emptyList()),
        read(
            """
            <vibration-effect>
              <waveform-effect>
                <waveform-entry durationMs="40" amplitude="255"/>
                <!-- a short rest -->
                <waveform-entry durationMs="40" amplitude="120"/>
                <waveform-entry durationMs="600" amplitude="0"/>
              </waveform-effect>
            </vibration-effect>
            """,
        ),
    )

    @Test
    fun `steps that open once, then repeat their last part`() = assertEquals(
        Steps(listOf(Step(100, 80)), listOf(Step(300, 255), Step(700, 0))),
        read(
            """
            <vibration-effect><waveform-effect>
              <waveform-entry durationMs="100" amplitude="80"/>
              <repeating>
                <waveform-entry durationMs="300" amplitude="255"/>
                <waveform-entry durationMs="700" amplitude="0"/>
              </repeating>
            </waveform-effect></vibration-effect>
            """,
        ),
    )

    @Test
    fun `the phone's default strength`() = assertEquals(
        Steps(listOf(Step(500, -1), Step(500, 0)), emptyList()),
        read("""<vibration-effect><waveform-effect><waveform-entry durationMs="500" amplitude="default"/><waveform-entry durationMs="500" amplitude="0"/></waveform-effect></vibration-effect>"""),
    )

    @Test
    fun `a run of taps, with their pauses and strengths`() = assertEquals(
        Taps(listOf(Tap("low_tick", 1f, 0), Tap("tick", 0.5f, 14), Tap("slow_rise", 1f, 458))),
        read(
            """
            <vibration-effect>
              <primitive-effect name="low_tick" scale="1.0" delayMs="0" />
              <primitive-effect name="tick" scale="0.5" delayMs="14" />
              <primitive-effect name="slow_rise" delayMs="458" />
            </vibration-effect>
            """,
        ),
    )

    @Test
    fun `a choice of patterns plays the first`() = assertEquals(
        Taps(listOf(Tap("click", 1f, 0))),
        read("""<vibration-select><vibration-effect><primitive-effect name="click"/></vibration-effect><vibration-effect><primitive-effect name="thud"/></vibration-effect></vibration-select>"""),
    )

    @Test
    fun `anything it can't play faithfully falls back to the classic buzz`() {
        assertNull("a tap it doesn't know", read("""<vibration-effect><primitive-effect name="boing"/></vibration-effect>"""))
        assertNull("a start offset instead of a pause", read("""<vibration-effect><primitive-effect name="tick" delayType="relative_start_offset" delayMs="10"/></vibration-effect>"""))
        assertNull("a named effect", read("""<vibration-effect><predefined-effect name="click"/></vibration-effect>"""))
        assertNull("taps mixed with steps", read("""<vibration-effect><primitive-effect name="tick"/><waveform-effect><waveform-entry durationMs="10" amplitude="9"/></waveform-effect></vibration-effect>"""))
        assertNull("too strong", read("""<vibration-effect><waveform-effect><waveform-entry durationMs="10" amplitude="300"/></waveform-effect></vibration-effect>"""))
        assertNull("a repeat that isn't last", read("""<vibration-effect><waveform-effect><repeating><waveform-entry durationMs="10" amplitude="9"/></repeating><waveform-entry durationMs="10" amplitude="9"/></waveform-effect></vibration-effect>"""))
        assertNull("nothing that buzzes", read("""<vibration-effect><waveform-effect><waveform-entry durationMs="900" amplitude="0"/></waveform-effect></vibration-effect>"""))
        assertNull("an envelope", read("""<vibration-effect><basic-envelope-effect><control-point intensity="1" sharpness="1" durationMs="20"/></basic-envelope-effect></vibration-effect>"""))
        assertNull("a broken file", read("""<vibration-effect><waveform-effect>"""))
        assertNull("an empty file", read(""))
    }
}
