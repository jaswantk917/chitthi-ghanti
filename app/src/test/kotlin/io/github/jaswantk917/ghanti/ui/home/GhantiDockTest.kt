package io.github.jaswantk917.ghanti.ui.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GhantiDockTest {

    @Test
    fun dockShowsAtTopEvenWhenScrollStateIsClosed() {
        assertTrue(shouldShowGhantiDock(scrollOpen = false, atTop = true, imeVisible = false))
    }

    @Test
    fun dockHidesWhenScrolledDownAwayFromTop() {
        assertFalse(shouldShowGhantiDock(scrollOpen = false, atTop = false, imeVisible = false))
    }

    @Test
    fun dockReappearsWhenScrollingUpMidList() {
        assertTrue(shouldShowGhantiDock(scrollOpen = true, atTop = false, imeVisible = false))
    }

    @Test
    fun dockAlwaysHidesWhileImeKeyboardIsOpen() {
        assertFalse(shouldShowGhantiDock(scrollOpen = true, atTop = true, imeVisible = true))
        assertFalse(shouldShowGhantiDock(scrollOpen = true, atTop = false, imeVisible = true))
        assertFalse(shouldShowGhantiDock(scrollOpen = false, atTop = true, imeVisible = true))
    }

    @Test
    fun dockShowsTextLabelOnlyOnUnselectedTab() {
        assertFalse(shouldShowGhantiTabLabel(selected = true))
        assertTrue(shouldShowGhantiTabLabel(selected = false))
    }
}
