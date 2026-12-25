package io.github.jaswantk917.ghanti.incall

import android.telecom.CallAudioState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeepAwakeTest {
    @Test
    fun `speakerphone keeps screen awake on live, dialing, and held calls`() {
        assertTrue(shouldKeepScreenOn(Phase.Active, CallAudioState.ROUTE_SPEAKER, CallAssistClient.Mode.Off))
        assertTrue(shouldKeepScreenOn(Phase.Dialing, CallAudioState.ROUTE_SPEAKER, CallAssistClient.Mode.Off))
        assertTrue(shouldKeepScreenOn(Phase.Holding, CallAudioState.ROUTE_SPEAKER, CallAssistClient.Mode.Off))
    }

    @Test
    fun `earpiece and bluetooth let the screen sleep when assist is off`() {
        assertFalse(shouldKeepScreenOn(Phase.Active, CallAudioState.ROUTE_EARPIECE, CallAssistClient.Mode.Off))
        assertFalse(shouldKeepScreenOn(Phase.Active, CallAudioState.ROUTE_BLUETOOTH, CallAssistClient.Mode.Off))
        assertFalse(shouldKeepScreenOn(Phase.Active, CallAudioState.ROUTE_WIRED_HEADSET, CallAssistClient.Mode.Off))
        assertFalse(shouldKeepScreenOn(Phase.Active, null, CallAssistClient.Mode.Off))
    }

    @Test
    fun `IVR and Hold for Me assist keep screen awake even off speaker`() {
        assertTrue(shouldKeepScreenOn(Phase.Active, CallAudioState.ROUTE_EARPIECE, CallAssistClient.Mode.Ivr))
        assertTrue(shouldKeepScreenOn(Phase.Active, CallAudioState.ROUTE_BLUETOOTH, CallAssistClient.Mode.Hold))
        assertTrue(shouldKeepScreenOn(Phase.Holding, CallAudioState.ROUTE_EARPIECE, CallAssistClient.Mode.Hold))
    }

    @Test
    fun `ringing, ended, screening, or missing calls never force screen awake`() {
        assertFalse(shouldKeepScreenOn(null, CallAudioState.ROUTE_SPEAKER, CallAssistClient.Mode.Ivr))
        assertFalse(shouldKeepScreenOn(Phase.Ended, CallAudioState.ROUTE_SPEAKER, CallAssistClient.Mode.Ivr))
        assertFalse(shouldKeepScreenOn(Phase.Ringing, CallAudioState.ROUTE_SPEAKER, CallAssistClient.Mode.Off))
        assertFalse(shouldKeepScreenOn(Phase.Screening, CallAudioState.ROUTE_SPEAKER, CallAssistClient.Mode.Off))
    }

    @Test
    fun `IVR assist is disabled for now`() {
        assertFalse(CallAssistClient.IVR_ENABLED)
    }
}
