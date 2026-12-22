package io.github.jaswantk917.ghanti.incall

import android.telecom.CallAudioState
import io.github.jaswantk917.chitthi.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CallNotificationsTest {
    @Test
    fun `a silenced call pops up silently only while the screen is on`() {
        assertEquals("ringing_quiet_popup", CallNotifications.ringingChannel(silenced = true, screened = false, screenOn = true))
        assertEquals("ringing_quiet", CallNotifications.ringingChannel(silenced = true, screened = false, screenOn = false))
    }

    @Test
    fun `a call that rings, or one the recorder is screening, keeps its channel`() {
        assertEquals("ringing", CallNotifications.ringingChannel(silenced = false, screened = false, screenOn = true))
        assertEquals("ringing_quiet", CallNotifications.ringingChannel(silenced = false, screened = true, screenOn = true))
    }

    @Test
    fun `ongoing subtitle conveys muted and audio route state cleanly`() {
        assertNull(CallNotifications.ongoingSubtitle(Phase.Active, null, muted = false, route = CallAudioState.ROUTE_EARPIECE))
        assertEquals("Speaker", CallNotifications.ongoingSubtitle(Phase.Active, null, muted = false, route = CallAudioState.ROUTE_SPEAKER))
        assertEquals("Muted", CallNotifications.ongoingSubtitle(Phase.Active, null, muted = true, route = CallAudioState.ROUTE_EARPIECE))
        assertEquals("Muted · Speaker", CallNotifications.ongoingSubtitle(Phase.Active, null, muted = true, route = CallAudioState.ROUTE_SPEAKER))
        assertEquals("Muted · Pixel Buds", CallNotifications.ongoingSubtitle(Phase.Active, null, muted = true, route = CallAudioState.ROUTE_BLUETOOTH, bluetoothName = "Pixel Buds"))
        assertEquals("Headphones", CallNotifications.ongoingSubtitle(Phase.Active, null, muted = false, route = CallAudioState.ROUTE_WIRED_HEADSET))
        assertEquals("Mom on hold · Speaker", CallNotifications.ongoingSubtitle(Phase.Active, "Mom", muted = false, route = CallAudioState.ROUTE_SPEAKER))
        assertEquals("Calling… · Speaker", CallNotifications.ongoingSubtitle(Phase.Dialing, null, muted = false, route = CallAudioState.ROUTE_SPEAKER))
        assertEquals("On hold · Muted", CallNotifications.ongoingSubtitle(Phase.Holding, null, muted = true, route = CallAudioState.ROUTE_EARPIECE))
    }

    @Test
    fun `speaker icon distinguishes speaker on from earpiece`() {
        assertEquals(R.drawable.call_speaker, CallNotifications.speakerIcon(speaker = true))
        assertEquals(R.drawable.call_speaker_off, CallNotifications.speakerIcon(speaker = false))
    }

    @Test
    fun `turning speaker off returns to earpiece even when a watch is connected over bluetooth`() {
        val mask = CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER or CallAudioState.ROUTE_BLUETOOTH
        // Call started on earpiece while Samsung Watch 8 is connected in the background
        assertEquals(CallAudioState.ROUTE_WIRED_OR_EARPIECE, Calls.returnFromSpeakerRoute(CallAudioState.ROUTE_EARPIECE, mask))
        // Call actually active on Bluetooth earbuds before switching to speaker -> returns to Bluetooth
        assertEquals(CallAudioState.ROUTE_BLUETOOTH, Calls.returnFromSpeakerRoute(CallAudioState.ROUTE_BLUETOOTH, mask))
        // Bluetooth disconnected while on speaker -> falls back safely to earpiece/wired
        assertEquals(CallAudioState.ROUTE_WIRED_OR_EARPIECE, Calls.returnFromSpeakerRoute(CallAudioState.ROUTE_BLUETOOTH, CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER))
    }
}
