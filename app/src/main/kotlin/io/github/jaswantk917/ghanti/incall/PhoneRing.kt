package io.github.jaswantk917.ghanti.incall

import android.content.Context
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import java.io.File
import java.io.InputStream
import java.net.URLDecoder

/**
 * How the phone rings a call by itself, so a ring Tring plays matches it: the buzz pattern saved
 * with the ringtone (Pixel 9, 2026-11-26: Gears), Ring gradually, and Vibrate for calls.
 */
internal object PhoneRing {
    // the phone's own gradual ring (Telecom's ramping_ringer_vibration_duration and ramping_ringer_duration on the Pixel 9)
    const val BUZZ_FIRST_MS = 5_000L
    const val RISE_MS = 10_000L

    private const val PATTERN = "vibration_uri"

    /** [gradual] is null when Android keeps the switch from apps */
    class Ring(val tone: Uri?, val pattern: String?, val gradual: Boolean?, val vibrateWhenRinging: Boolean)

    fun read(context: Context): Ring {
        val resolver = context.contentResolver
        val saved = RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE)?.toString()
        val gradual = try {
            Settings.System.getInt(resolver, "apply_ramping_ringer", 0) == 1
        } catch (e: SecurityException) {
            Log.w("PhoneRing", "Ring gradually is hidden from apps", e)
            null
        }
        return Ring(
            // the ringtone keeps only its sound: the pattern is Tring's to play, or the two would fight
            tone = saved?.let { Uri.parse(withoutPattern(it)) },
            pattern = saved?.let(::patternOf),
            gradual = gradual,
            vibrateWhenRinging = Settings.System.getInt(resolver, Settings.System.VIBRATE_WHEN_RINGING, 1) != 0,
        )
    }

    fun patternOf(ringtone: String): String? = query(ringtone).firstOrNull { it.startsWith("$PATTERN=") }
        ?.substringAfter('=')?.let { URLDecoder.decode(it, "UTF-8") }?.takeIf { it.isNotBlank() }

    fun withoutPattern(ringtone: String): String {
        val kept = query(ringtone).filterNot { it.startsWith("$PATTERN=") }
        val base = ringtone.substringBefore('?')
        return if (kept.isEmpty()) base else base + "?" + kept.joinToString("&")
    }

    private fun query(ringtone: String) = if ('?' in ringtone) ringtone.substringAfter('?').split('&') else emptyList()

    fun openPattern(context: Context, pattern: String): InputStream? = try {
        val uri = Uri.parse(pattern)
        if (uri.scheme == "file") File(uri.path ?: return null).inputStream() else context.contentResolver.openInputStream(uri)
    } catch (e: Exception) {
        Log.w("PhoneRing", "couldn't open the buzz pattern", e)
        null
    }

    /** the phone's rule: silent stays still, vibrate mode buzzes, ring mode buzzes when Vibrate for calls is on; a ring through Do Not Disturb buzzes on silent too */
    fun buzzes(ringerMode: Int, vibrateWhenRinging: Boolean, throughDoNotDisturb: Boolean) = when (ringerMode) {
        AudioManager.RINGER_MODE_SILENT -> throughDoNotDisturb
        AudioManager.RINGER_MODE_VIBRATE -> true
        else -> vibrateWhenRinging
    }

    /** ringing gradually, the sound waits while the phone buzzes alone; with no buzz it starts at once and still rises */
    fun soundAfter(gradual: Boolean, buzzes: Boolean) = if (gradual && buzzes) BUZZ_FIRST_MS else 0L

    fun volumeAt(sinceSoundMs: Long, gradual: Boolean) = if (!gradual) 1f else (sinceSoundMs.toFloat() / RISE_MS).coerceIn(0f, 1f)
}
