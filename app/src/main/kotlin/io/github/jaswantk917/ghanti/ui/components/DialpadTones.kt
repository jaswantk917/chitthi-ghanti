package io.github.jaswantk917.ghanti.ui.components

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

private const val TONE_RELATIVE_VOLUME = 80
private const val TONE_DURATION_NORMAL_MS = 150
private const val TONE_DURATION_LONG_MS = 300

/** Maps a keypad character to its Android [ToneGenerator] DTMF constant, or null for non-DTMF keys like '+'. */
internal fun dtmfToneFor(key: Char): Int? = when (key) {
    '0' -> ToneGenerator.TONE_DTMF_0
    '1' -> ToneGenerator.TONE_DTMF_1
    '2' -> ToneGenerator.TONE_DTMF_2
    '3' -> ToneGenerator.TONE_DTMF_3
    '4' -> ToneGenerator.TONE_DTMF_4
    '5' -> ToneGenerator.TONE_DTMF_5
    '6' -> ToneGenerator.TONE_DTMF_6
    '7' -> ToneGenerator.TONE_DTMF_7
    '8' -> ToneGenerator.TONE_DTMF_8
    '9' -> ToneGenerator.TONE_DTMF_9
    '*' -> ToneGenerator.TONE_DTMF_S
    '#' -> ToneGenerator.TONE_DTMF_P
    else -> null
}

/** Plays local dialpad tones only when system "Dial pad tones" is enabled and the ringer is in Normal mode. */
internal fun shouldPlayDialpadTone(
    systemEnabled: Boolean,
    ringerMode: Int,
): Boolean = systemEnabled && ringerMode == AudioManager.RINGER_MODE_NORMAL

internal fun dialpadToneDurationMs(longTone: Boolean): Int =
    if (longTone) TONE_DURATION_LONG_MS else TONE_DURATION_NORMAL_MS

/**
 * Plays local DTMF dialpad tones on [AudioManager.STREAM_DTMF] while strictly honoring Android's
 * system "Dial pad tones" setting ([Settings.System.DTMF_TONE_WHEN_DIALING]), tone-length setting
 * ([Settings.System.DTMF_TONE_TYPE_WHEN_DIALING]), and current ringer mode.
 *
 * The underlying [ToneGenerator] is allocated lazily on the first audible tap and released on
 * disposal so silent/disabled sessions hold zero audio resources.
 */
internal class DialpadTones(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(AudioManager::class.java)
    private val lock = Any()
    private var generator: ToneGenerator? = null

    fun play(key: Char) {
        val tone = dtmfToneFor(key) ?: return
        val resolver = appContext.contentResolver
        val systemEnabled = runCatching {
            Settings.System.getInt(resolver, Settings.System.DTMF_TONE_WHEN_DIALING, 1) == 1
        }.getOrDefault(true)
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        if (!shouldPlayDialpadTone(systemEnabled, ringerMode)) return

        val longTone = runCatching {
            Settings.System.getInt(resolver, Settings.System.DTMF_TONE_TYPE_WHEN_DIALING, 0) == 1
        }.getOrDefault(false)
        val durationMs = dialpadToneDurationMs(longTone)

        synchronized(lock) {
            val gen = generator ?: runCatching {
                ToneGenerator(AudioManager.STREAM_DTMF, TONE_RELATIVE_VOLUME)
            }.getOrNull()?.also { generator = it } ?: return
            runCatching {
                gen.stopTone()
                gen.startTone(tone, durationMs)
            }
        }
    }

    fun release() {
        synchronized(lock) {
            runCatching { generator?.release() }
            generator = null
        }
    }
}

@Composable
internal fun rememberDialpadTones(): DialpadTones {
    val context = LocalContext.current
    val tones = remember(context) { DialpadTones(context) }
    DisposableEffect(tones) {
        onDispose { tones.release() }
    }
    return tones
}
