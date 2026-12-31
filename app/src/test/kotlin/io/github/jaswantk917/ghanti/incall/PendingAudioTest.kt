package io.github.jaswantk917.ghanti.incall

import android.telecom.CallAudioState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PendingAudioTest {
    @Test
    fun `speaker tap shows speaker immediately before Telecom responds`() {
        val pending = PendingAudio(
            route = CallAudioState.ROUTE_SPEAKER,
            routeBaseline = CallAudioState.ROUTE_EARPIECE,
            routeSetAtMs = 1_000L,
        )
        assertEquals(
            CallAudioState.ROUTE_SPEAKER,
            Calls.effectiveRoute(CallAudioState.ROUTE_EARPIECE, pending, nowMs = 1_050L),
        )
    }

    @Test
    fun `unrelated Telecom callback with old baseline does not flicker speaker off`() {
        val pending = PendingAudio(
            route = CallAudioState.ROUTE_SPEAKER,
            routeBaseline = CallAudioState.ROUTE_EARPIECE,
            routeSetAtMs = 1_000L,
        )
        val afterStale = Calls.reconcilePendingAudio(
            pending = pending,
            actualRoute = CallAudioState.ROUTE_EARPIECE,
            actualMuted = false,
            nowMs = 1_120L,
        )
        assertEquals(CallAudioState.ROUTE_SPEAKER, afterStale.route)
    }

    @Test
    fun `Telecom confirmation clears pending speaker route immediately`() {
        val pending = PendingAudio(
            route = CallAudioState.ROUTE_SPEAKER,
            routeBaseline = CallAudioState.ROUTE_EARPIECE,
            routeSetAtMs = 1_000L,
        )
        val confirmed = Calls.reconcilePendingAudio(
            pending = pending,
            actualRoute = CallAudioState.ROUTE_SPEAKER,
            actualMuted = false,
            nowMs = 1_300L,
        )
        assertNull(confirmed.route)
    }

    @Test
    fun `returning from speaker matches earpiece or wired headset`() {
        assertTrue(Calls.routeMatches(CallAudioState.ROUTE_EARPIECE, CallAudioState.ROUTE_WIRED_OR_EARPIECE))
        assertTrue(Calls.routeMatches(CallAudioState.ROUTE_WIRED_HEADSET, CallAudioState.ROUTE_WIRED_OR_EARPIECE))
        assertFalse(Calls.routeMatches(CallAudioState.ROUTE_SPEAKER, CallAudioState.ROUTE_WIRED_OR_EARPIECE))

        val pending = PendingAudio(
            route = CallAudioState.ROUTE_WIRED_OR_EARPIECE,
            routeBaseline = CallAudioState.ROUTE_SPEAKER,
            routeSetAtMs = 1_000L,
        )
        val confirmed = Calls.reconcilePendingAudio(
            pending = pending,
            actualRoute = CallAudioState.ROUTE_EARPIECE,
            actualMuted = false,
            nowMs = 1_250L,
        )
        assertNull(confirmed.route)
    }

    @Test
    fun `rapid speaker ON then OFF resists delayed ON callback from Telecom`() {
        val pendingOff = PendingAudio(
            route = CallAudioState.ROUTE_WIRED_OR_EARPIECE,
            routeBaseline = CallAudioState.ROUTE_EARPIECE,
            routeSetAtMs = 1_100L,
        )
        // Delayed callback from the earlier ON tap arrives before OFF completes
        val afterDelayedOn = Calls.reconcilePendingAudio(
            pending = pendingOff,
            actualRoute = CallAudioState.ROUTE_SPEAKER,
            actualMuted = false,
            nowMs = 1_250L,
        )
        assertEquals(CallAudioState.ROUTE_WIRED_OR_EARPIECE, afterDelayedOn.route)
        assertEquals(
            CallAudioState.ROUTE_WIRED_OR_EARPIECE,
            Calls.effectiveRoute(CallAudioState.ROUTE_SPEAKER, afterDelayedOn, nowMs = 1_260L),
        )
    }

    @Test
    fun `external headset plug-in overrides pending speaker request immediately`() {
        val pending = PendingAudio(
            route = CallAudioState.ROUTE_SPEAKER,
            routeBaseline = CallAudioState.ROUTE_EARPIECE,
            routeSetAtMs = 1_000L,
        )
        val afterHeadset = Calls.reconcilePendingAudio(
            pending = pending,
            actualRoute = CallAudioState.ROUTE_WIRED_HEADSET,
            actualMuted = false,
            nowMs = 1_150L,
        )
        assertNull(afterHeadset.route)
    }

    @Test
    fun `mute tap reflects instantly and expires cleanly after TTL`() {
        val pending = PendingAudio(muted = true, mutedSetAtMs = 2_000L)
        assertTrue(Calls.effectiveMuted(actualMuted = false, pending = pending, nowMs = 2_100L))
        assertFalse(Calls.effectiveMuted(actualMuted = false, pending = pending, nowMs = 2_000L + Calls.PENDING_AUDIO_TTL_MS))

        val confirmed = Calls.reconcilePendingAudio(
            pending = pending,
            actualRoute = CallAudioState.ROUTE_EARPIECE,
            actualMuted = true,
            nowMs = 2_180L,
        )
        assertNull(confirmed.muted)
    }
}
