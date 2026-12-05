package io.github.jaswantk917.ghanti.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class CardTextsTest {
    private val keys = setOf("9000000099")

    @Test
    fun onlyTheirNumberNewestFirstThreeAtMost() {
        val texts = listOf(
            CardText("one", 1, mine = false, number = "+919000000099"),
            CardText("four", 4, mine = true, number = "09000000099"),
            CardText("not them", 5, mine = false, number = "+919000000011"),
            CardText("two", 2, mine = false, number = "+91 90000 00099"),
            CardText("three", 3, mine = false, number = "9000000099"),
        )
        assertEquals(listOf("four", "three", "two"), CardTexts.pick(texts, keys, limit = 3).map { it.body })
    }

    @Test
    fun theSameTextTwiceShowsOnce() {
        val texts = listOf(CardText("hi", 7, false, "+919000000099"), CardText("hi", 7, false, "09000000099"))
        assertEquals(1, CardTexts.pick(texts, keys, limit = 3).size)
    }

    @Test
    fun nothingFromThemIsNothing() =
        assertEquals(emptyList<CardText>(), CardTexts.pick(listOf(CardText("x", 1, false, "+919000000011")), keys, limit = 3))
}
