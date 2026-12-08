package io.github.jaswantk917.ghanti.incall

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telecom.CallAudioState

/** Decline, hang up, mute and speaker from the notification; answering opens the call screen instead. */
class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // with one call ringing over another, each has its own notification: decline is the ringing one's, hang up the live one's
        when (intent.action) {
            DECLINE -> Calls.ringing?.let { Calls.decline(it.call) }
            HANG_UP -> Calls.live?.let { Calls.hangUp(it.call) }
            MUTE -> Calls.mute(Calls.audio.value?.isMuted != true)
            // off the speaker, back to the earpiece, or the wired headset if one's in
            SPEAKER -> Calls.route(if (Calls.audio.value?.route == CallAudioState.ROUTE_SPEAKER) CallAudioState.ROUTE_WIRED_OR_EARPIECE else CallAudioState.ROUTE_SPEAKER)
        }
    }

    companion object {
        const val DECLINE = "io.github.jaswantk917.ghanti.DECLINE"
        const val HANG_UP = "io.github.jaswantk917.ghanti.HANG_UP"
        const val MUTE = "io.github.jaswantk917.ghanti.MUTE"
        const val SPEAKER = "io.github.jaswantk917.ghanti.SPEAKER"
    }
}
