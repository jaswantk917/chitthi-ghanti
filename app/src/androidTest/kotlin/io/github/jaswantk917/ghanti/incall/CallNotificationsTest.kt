package io.github.jaswantk917.ghanti.incall

import android.app.Notification
import android.app.Person
import android.net.Uri
import android.telecom.Call
import android.telecom.CallAudioState
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import androidx.test.platform.app.InstrumentationRegistry
import io.github.jaswantk917.chitthi.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Do Not Disturb's "repeat callers" remembers callers only from the people on the phone app's call notification. */
class CallNotificationsTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun blankCall(): Call {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val unsafe = unsafeClass.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        return unsafeClass.getMethod("allocateInstance", Class::class.java).invoke(unsafe, Call::class.java) as Call
    }

    @Test
    fun aRingingStrangerIsListedByNumber() {
        val rider = CallUi(
            call = blankCall(), phase = Phase.Ringing, number = "+919000000099", person = null, networkName = null,
            connectedAt = 0, createdAt = 0, outcome = null,
            canHold = false, canMerge = false, canSwap = false, isConference = false, sims = emptyList(),
        )
        @Suppress("DEPRECATION")
        val people = CallNotifications.build(context, rider).extras.getParcelableArrayList<Person>(Notification.EXTRA_PEOPLE_LIST).orEmpty()
        val uri = Uri.parse(people.single().uri)
        assertEquals("tel" to "+919000000099", uri.scheme to uri.schemeSpecificPart)
    }

    @Test
    fun ringingAlertsOnceThoughItIsPostedAgainOnEveryChange() {
        val ringing = CallUi(
            call = blankCall(), phase = Phase.Ringing, number = "+919000000099", person = null, networkName = null,
            connectedAt = 0, createdAt = 0, outcome = null,
            canHold = false, canMerge = false, canSwap = false, isConference = false, sims = emptyList(),
        )
        assertTrue(CallNotifications.build(context, ringing).flags and Notification.FLAG_ONLY_ALERT_ONCE != 0)
        assertTrue(CallNotifications.build(context, ringing.copy(phase = Phase.Active)).flags and Notification.FLAG_ONLY_ALERT_ONCE != 0)
    }

    @Test
    fun activeCallUsesTwoPillsAndDistinctActiveSpeakerStyling() {
        val active = CallUi(
            call = blankCall(), phase = Phase.Active, number = "+919000000099", person = null, networkName = null,
            connectedAt = System.currentTimeMillis() - 10_000, createdAt = System.currentTimeMillis() - 15_000, outcome = null,
            canHold = true, canMerge = false, canSwap = false, isConference = false, sims = emptyList(),
        )
        try {
            Calls.setAudio(CallAudioState(false, CallAudioState.ROUTE_EARPIECE, CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER))
            val offNotif = CallNotifications.build(context, active)
            val offActions = offNotif.actions.orEmpty()
            // CallStyle adds Hang up + our 1 Speaker action = 2 pills total (no 3-pill label cutoff)
            val offSpeaker = offActions.firstOrNull { it.title.toString() == "Speaker" }
            assertNotNull("Expected Speaker action when earpiece active", offSpeaker)
            assertTrue("Expected at most 2 actions total (Hang up + Speaker), got ${offActions.size}", offActions.size <= 2)
            assertEquals(R.drawable.call_speaker_off, offSpeaker!!.getIcon()!!.resId)
            assertTrue(offSpeaker.title !is Spanned)

            Calls.setAudio(CallAudioState(true, CallAudioState.ROUTE_SPEAKER, CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER))
            val onNotif = CallNotifications.build(context, active)
            val onActions = onNotif.actions.orEmpty()
            val onSpeaker = onActions.firstOrNull { it.title.toString() == "Speaker on" }
            assertNotNull("Expected 'Speaker on' action when speaker active", onSpeaker)
            assertTrue("Expected at most 2 actions total, got ${onActions.size}", onActions.size <= 2)
            assertEquals(R.drawable.call_speaker, onSpeaker!!.getIcon()!!.resId)
            val spans = (onSpeaker.title as Spanned).getSpans(0, onSpeaker.title.length, ForegroundColorSpan::class.java)
            assertTrue("Expected active ForegroundColorSpan on Speaker on pill", spans.isNotEmpty())
            assertEquals("Muted · Speaker", onNotif.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString())
        } finally {
            Calls.setAudio(null)
        }
    }
}
