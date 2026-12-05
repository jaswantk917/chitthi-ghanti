package io.github.jaswantk917.ghanti.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

/** Recents and a contact card each have a player; only one recording sounds at a time (review 12-04). */
class OnePlayingTest {
    private val recents = Any()
    private val card = Any()

    @Test
    fun startingOnePausesTheOther() {
        var recentsPaused = 0
        OnePlaying.start(recents) { recentsPaused++ }
        OnePlaying.start(card) {}
        assertEquals(1, recentsPaused)
        OnePlaying.stopped(card)
    }

    @Test
    fun playingOnAfterAPauseDoesntPauseItself() {
        var paused = 0
        OnePlaying.start(card) { paused++ }
        OnePlaying.start(card) { paused++ }
        assertEquals(0, paused)
        OnePlaying.stopped(card)
    }

    @Test
    fun aStoppedPlayerIsLeftAlone() {
        var recentsPaused = 0
        OnePlaying.start(recents) { recentsPaused++ }
        OnePlaying.stopped(recents)
        OnePlaying.start(card) {}
        assertEquals(0, recentsPaused)
        OnePlaying.stopped(card)
    }
}
