package io.github.jaswantk917.chitthi.ui.inbox

import io.github.jaswantk917.chitthi.model.Category
import io.github.jaswantk917.chitthi.model.Conversation

/**
 * The inbox's tabs as you set them up: Personal can live inside Important (one tab for your chats and the texts
 * that matter), or stay its own tab, first if you like.
 */
object InboxTabs {
    fun tabs(merge: Boolean, personalFirst: Boolean): List<Category> = when {
        merge -> Category.entries - Category.Personal
        personalFirst -> listOf(Category.Personal) + (Category.entries - Category.Personal)
        else -> Category.entries
    }

    /** the kinds of chat a tab holds */
    fun members(tab: Category, merge: Boolean): List<Category> =
        if (merge && tab == Category.Important) listOf(Category.Important, Category.Personal) else listOf(tab)

    /** a tab's chats, pinned first, then newest first, as each kind is already sorted */
    fun of(all: Map<Category, List<Conversation>>, tab: Category, merge: Boolean): List<Conversation> {
        val kinds = members(tab, merge)
        if (kinds.size == 1) return all[tab].orEmpty()
        return kinds.flatMap { all[it].orEmpty() }.sortedWith(compareByDescending<Conversation> { it.pinned }.thenByDescending { it.latest.date })
    }
}
