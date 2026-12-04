package io.github.jaswantk917.ghanti.incall

import android.media.AudioManager.RINGER_MODE_NORMAL
import android.media.AudioManager.RINGER_MODE_SILENT
import android.media.AudioManager.RINGER_MODE_VIBRATE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneRingTest {
    // how the Pixel 9 saves a ringtone with a buzz pattern picked for it (2026-11-26)
    private val saved = "content://0@media/external/audio/media/42?title=Chime&canonical=1&vibration_uri=file%3A%2Fproduct%252Fmedia%252Fvibration%2Fringtone%2FGears.xml"

    @Test
    fun `the pattern saved with the ringtone`() =
        assertEquals("file:/product%2Fmedia%2Fvibration/ringtone/Gears.xml", PhoneRing.patternOf(saved))

    @Test
    fun `the ringtone without its pattern keeps everything else`() =
        assertEquals("content://0@media/external/audio/media/42?title=Chime&canonical=1", PhoneRing.withoutPattern(saved))

    @Test
    fun `a pattern listed first`() =
        assertEquals("content://media/7?title=Chime", PhoneRing.withoutPattern("content://media/7?vibration_uri=file%3A%2Fx.xml&title=Chime"))

    @Test
    fun `a ringtone that is only a pattern and a sound`() =
        assertEquals("content://media/7", PhoneRing.withoutPattern("content://media/7?vibration_uri=file%3A%2Fx.xml"))

    @Test
    fun `a ringtone with no pattern stays as it is`() {
        assertNull(PhoneRing.patternOf("content://media/7?title=Chime"))
        assertNull(PhoneRing.patternOf("content://media/7"))
        assertEquals("content://media/7?title=Chime", PhoneRing.withoutPattern("content://media/7?title=Chime"))
    }

    @Test
    fun `buzzing follows the phone's ringer and Vibrate for calls`() {
        assertFalse("silent", PhoneRing.buzzes(RINGER_MODE_SILENT, vibrateWhenRinging = true, throughDoNotDisturb = false))
        assertTrue("vibrate mode buzzes even with Vibrate for calls off", PhoneRing.buzzes(RINGER_MODE_VIBRATE, vibrateWhenRinging = false, throughDoNotDisturb = false))
        assertTrue(PhoneRing.buzzes(RINGER_MODE_NORMAL, vibrateWhenRinging = true, throughDoNotDisturb = false))
        assertFalse("Vibrate for calls off", PhoneRing.buzzes(RINGER_MODE_NORMAL, vibrateWhenRinging = false, throughDoNotDisturb = false))
    }

    @Test
    fun `a ring through do not disturb still buzzes on silent, but not with Vibrate for calls off`() {
        assertTrue(PhoneRing.buzzes(RINGER_MODE_SILENT, vibrateWhenRinging = true, throughDoNotDisturb = true))
        assertFalse(PhoneRing.buzzes(RINGER_MODE_NORMAL, vibrateWhenRinging = false, throughDoNotDisturb = true))
    }

    @Test
    fun `ringing gradually buzzes alone first, then the sound rises to full`() {
        assertEquals(5_000L, PhoneRing.soundAfter(gradual = true, buzzes = true))
        assertEquals(0f, PhoneRing.volumeAt(0, gradual = true))
        assertEquals(0.5f, PhoneRing.volumeAt(5_000, gradual = true))
        assertEquals(1f, PhoneRing.volumeAt(10_000, gradual = true))
        assertEquals(1f, PhoneRing.volumeAt(60_000, gradual = true))
    }

    @Test
    fun `ringing gradually with no buzz rises from the start`() = assertEquals(0L, PhoneRing.soundAfter(gradual = true, buzzes = false))

    @Test
    fun `ringing at once is full volume at once`() {
        assertEquals(0L, PhoneRing.soundAfter(gradual = false, buzzes = true))
        assertEquals(1f, PhoneRing.volumeAt(0, gradual = false))
    }
}
