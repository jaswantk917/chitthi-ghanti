package io.github.jaswantk917.ghanti.incall

import android.telecom.CallAudioState
import io.github.jaswantk917.ghanti.incall.Phase.Active
import io.github.jaswantk917.ghanti.incall.Phase.ChooseSim
import io.github.jaswantk917.ghanti.incall.Phase.Dialing
import io.github.jaswantk917.ghanti.incall.Phase.Ended
import io.github.jaswantk917.ghanti.incall.Phase.Holding
import io.github.jaswantk917.ghanti.incall.Phase.Ringing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MainCallTest {
    @Test
    fun `a call ringing while you talk waits above the one you're on`() {
        // calls come sorted with the ringing one first
        assertEquals(1, Calls.mainOf(listOf(Ringing, Active)))
        assertEquals(1, Calls.mainOf(listOf(Ringing, Active, Holding)))
    }

    @Test
    fun `a call alone has the page`() {
        assertEquals(0, Calls.mainOf(listOf(Ringing)))
        assertEquals(0, Calls.mainOf(listOf(Holding)))
        assertNull(Calls.mainOf(emptyList()))
    }

    @Test
    fun `with only a held call, a ringing one has the page`() = assertEquals(0, Calls.mainOf(listOf(Ringing, Holding)))

    @Test
    fun `a call going out has the page over a held one`() {
        assertEquals(0, Calls.mainOf(listOf(Dialing, Holding)))
        assertEquals(0, Calls.mainOf(listOf(ChooseSim, Holding)))
    }

    @Test
    fun `after answering the second call, the one you're now on has the page`() = assertEquals(1, Calls.mainOf(listOf(Holding, Active)))

    @Test
    fun `keeps screen awake only during live calls on speakerphone`() {
        assertTrue(InCallActivity.shouldKeepScreenOn(Active, CallAudioState.ROUTE_SPEAKER))
        assertTrue(InCallActivity.shouldKeepScreenOn(Dialing, CallAudioState.ROUTE_SPEAKER))
        assertTrue(InCallActivity.shouldKeepScreenOn(Holding, CallAudioState.ROUTE_SPEAKER))

        assertFalse(InCallActivity.shouldKeepScreenOn(Active, CallAudioState.ROUTE_EARPIECE))
        assertFalse(InCallActivity.shouldKeepScreenOn(Active, CallAudioState.ROUTE_BLUETOOTH))
        assertFalse(InCallActivity.shouldKeepScreenOn(Active, null))
        assertFalse(InCallActivity.shouldKeepScreenOn(Ringing, CallAudioState.ROUTE_SPEAKER))
        assertFalse(InCallActivity.shouldKeepScreenOn(Ended, CallAudioState.ROUTE_SPEAKER))
        assertFalse(InCallActivity.shouldKeepScreenOn(null, CallAudioState.ROUTE_SPEAKER))
    }
}
