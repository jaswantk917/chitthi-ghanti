package io.github.jaswantk917.ghanti.incall

import io.github.jaswantk917.ghanti.incall.Phase.Active
import io.github.jaswantk917.ghanti.incall.Phase.ChooseSim
import io.github.jaswantk917.ghanti.incall.Phase.Dialing
import io.github.jaswantk917.ghanti.incall.Phase.Holding
import io.github.jaswantk917.ghanti.incall.Phase.Ringing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
