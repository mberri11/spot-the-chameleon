package com.simobr.spotthechameleon.core.domain.fieldguide

import com.simobr.spotthechameleon.core.domain.content.SpeciesEntry

/**
 * L9: a Hunt species is found when a run reaches its level, a Today's Hide species at its hide
 * count. A TODO_* slot is never awarded. Every call checks every slot, so a species filled in later
 * whose condition was already met is caught up at the next run end.
 */
object SpeciesUnlocks {

    const val BY_HUNT = "hunt"
    const val BY_HIDE = "hide"

    /**
     * Species met and not yet in [found], in queue order: lowest unlock count first, ties in
     * content order. [levelReached] = the highest level reached (stored best or this run).
     */
    fun due(entries: List<SpeciesEntry>, found: Set<String>, levelReached: Int, hides: Int): List<SpeciesEntry> =
        entries
            .filter { !it.isTodo && it.id !in found && met(it, levelReached, hides) }
            .sortedBy { it.unlock.at }

    private fun met(entry: SpeciesEntry, levelReached: Int, hides: Int): Boolean = when (entry.unlock.by) {
        BY_HUNT -> levelReached >= entry.unlock.at
        BY_HIDE -> hides >= entry.unlock.at
        else -> false
    }
}
