package io.github.jaswantk917.ghanti.incall

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Decline and hang up from the notification; answering opens the call screen instead. */
class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // with one call ringing over another, each has its own notification: decline is the ringing one's, hang up the live one's
        when (intent.action) {
            DECLINE -> Calls.ringing?.let { Calls.decline(it.call) }
            HANG_UP -> Calls.live?.let { Calls.hangUp(it.call) }
        }
    }

    companion object {
        const val DECLINE = "io.github.jaswantk917.ghanti.DECLINE"
        const val HANG_UP = "io.github.jaswantk917.ghanti.HANG_UP"
    }
}
