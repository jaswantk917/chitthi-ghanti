package io.github.jaswantk917.ghanti.incall

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.telecom.Call
import androidx.annotation.VisibleForTesting
import io.github.jaswantk917.ghanti.GhantiApp
import io.github.jaswantk917.ghanti.incall.BuzzPattern.Companion.forRinging
import io.github.jaswantk917.ghanti.screen.Outcome

/**
 * Do Not Disturb mutes strangers after Ghanti has let them ring (Pixel 9, 2026-11-20: a Blinkit
 * rider called four times at 1 am, every call logged USER_MISSED_DND_MODE). A stranger Ghanti let
 * through for a reason, a delivery on its way or a second call, rings on the alarm volume instead,
 * which Do Not Disturb lets through by default.
 */
internal object RingThrough {
    private var ringing: Call? = null
    private var tone: Ringtone? = null
    private val handler = Handler(Looper.getMainLooper())
    private var rise: Runnable? = null

    fun needed(outcome: Outcome?, interruptionFilter: Int): Boolean =
        outcome != null && outcome.rang && (outcome.guess != null || outcome.repeat) &&
            interruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            interruptionFilter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN

    /** true when it rang: the notification is muted too, so the caller should open the call screen itself */
    fun start(context: Context, call: Call): Boolean {
        val number = call.details.handle?.schemeSpecificPart.orEmpty()
        val outcome = GhantiApp.instance.screenLog.forCall(number, call.details.creationTimeMillis)
        val manager = context.getSystemService(NotificationManager::class.java)
        if (ringing != null || !needed(outcome, manager.currentInterruptionFilter)) return false
        // Do Not Disturb lets this one through by itself (a repeat caller, or anyone), so the phone rings already
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            runCatching { manager.matchesCallFilter(Uri.fromParts("tel", number, null)) }.getOrDefault(false)
        ) return false
        play(context, call, alarm = true)
        return true
    }

    /** a call the recorder handed back as important, or never took: Telecom was told to stay quiet, so the ring is Tring's, made like the phone's own */
    fun ringNow(context: Context, call: Call) {
        if (ringing != null) return
        val filter = context.getSystemService(NotificationManager::class.java).currentInterruptionFilter
        play(context, call, alarm = filter != NotificationManager.INTERRUPTION_FILTER_ALL && filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN)
    }

    private fun play(context: Context, call: Call, alarm: Boolean) {
        ringing = call
        val phone = PhoneRing.read(context)
        val gradual = phone.gradual == true
        val buzzes = PhoneRing.buzzes(context.getSystemService(AudioManager::class.java).ringerMode, phone.vibrateWhenRinging, throughDoNotDisturb = alarm)
        val usage = if (alarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION_RINGTONE
        val attributes = AudioAttributes.Builder().setUsage(usage).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        tone = phone.tone?.let { RingtoneManager.getRingtone(context, it) }?.apply {
            audioAttributes = attributes
            isLooping = true
            volume = PhoneRing.volumeAt(0, gradual)
        }
        if (buzzes) buzz(context, phone.pattern, alarm, attributes)
        val startedAt = SystemClock.elapsedRealtime()
        val soundAfter = PhoneRing.soundAfter(gradual, buzzes)
        rise = object : Runnable {
            override fun run() {
                val sinceSound = SystemClock.elapsedRealtime() - startedAt - soundAfter
                val tone = tone ?: return
                if (sinceSound < 0) {
                    handler.postDelayed(this, -sinceSound)
                    return
                }
                tone.volume = PhoneRing.volumeAt(sinceSound, gradual)
                if (!tone.isPlaying) tone.play()
                if (gradual && sinceSound < PhoneRing.RISE_MS) handler.postDelayed(this, RISE_STEP_MS)
            }
        }.also { it.run() }
    }

    private fun buzz(context: Context, pattern: String?, alarm: Boolean, attributes: AudioAttributes) {
        val vibrator = vibrator(context)
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA && pattern != null) {
            PhoneRing.openPattern(context, pattern)?.use { BuzzPattern.read(it) }?.forRinging(vibrator)
        } else {
            null
        } ?: VibrationEffect.createWaveform(longArrayOf(0, 800, 600), 1)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(if (alarm) VibrationAttributes.USAGE_ALARM else VibrationAttributes.USAGE_RINGTONE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, attributes)
        }
    }

    /** answered, declined, hung up, or silenced with the power or volume key */
    fun stop(context: Context, call: Call? = null) {
        if (ringing == null || (call != null && call != ringing)) return
        ringing = null
        rise?.let(handler::removeCallbacks)
        rise = null
        tone?.stop()
        tone = null
        vibrator(context).cancel()
    }

    /** how loud the ring sounds now, or null while it makes no sound */
    @VisibleForTesting
    internal fun soundNow(): Float? = tone?.takeIf { it.isPlaying }?.volume

    private fun vibrator(context: Context): Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    } else {
        context.getSystemService(Vibrator::class.java)
    }

    // how often a gradual ring turns itself up
    private const val RISE_STEP_MS = 100L
}
