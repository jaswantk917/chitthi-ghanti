package io.github.jaswantk917.ghanti.ui.components

import android.media.AudioManager
import android.media.ToneGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DialpadTonesTest {

    @Test
    fun mapsAllStandardDtmfKeysAndIgnoresNonDtmf() {
        assertEquals(ToneGenerator.TONE_DTMF_0, dtmfToneFor('0'))
        assertEquals(ToneGenerator.TONE_DTMF_1, dtmfToneFor('1'))
        assertEquals(ToneGenerator.TONE_DTMF_2, dtmfToneFor('2'))
        assertEquals(ToneGenerator.TONE_DTMF_3, dtmfToneFor('3'))
        assertEquals(ToneGenerator.TONE_DTMF_4, dtmfToneFor('4'))
        assertEquals(ToneGenerator.TONE_DTMF_5, dtmfToneFor('5'))
        assertEquals(ToneGenerator.TONE_DTMF_6, dtmfToneFor('6'))
        assertEquals(ToneGenerator.TONE_DTMF_7, dtmfToneFor('7'))
        assertEquals(ToneGenerator.TONE_DTMF_8, dtmfToneFor('8'))
        assertEquals(ToneGenerator.TONE_DTMF_9, dtmfToneFor('9'))
        assertEquals(ToneGenerator.TONE_DTMF_S, dtmfToneFor('*'))
        assertEquals(ToneGenerator.TONE_DTMF_P, dtmfToneFor('#'))
        assertNull(dtmfToneFor('+'))
        assertNull(dtmfToneFor('A'))
    }

    @Test
    fun respectsSystemSettingAndRingerMode() {
        assertTrue(shouldPlayDialpadTone(systemEnabled = true, ringerMode = AudioManager.RINGER_MODE_NORMAL))
        assertFalse(shouldPlayDialpadTone(systemEnabled = false, ringerMode = AudioManager.RINGER_MODE_NORMAL))
        assertFalse(shouldPlayDialpadTone(systemEnabled = true, ringerMode = AudioManager.RINGER_MODE_VIBRATE))
        assertFalse(shouldPlayDialpadTone(systemEnabled = true, ringerMode = AudioManager.RINGER_MODE_SILENT))
    }

    @Test
    fun respectsNormalAndLongToneDurationSetting() {
        assertEquals(150, dialpadToneDurationMs(longTone = false))
        assertEquals(300, dialpadToneDurationMs(longTone = true))
    }
}
