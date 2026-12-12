package com.simobr.spotthechameleon.core.domain.fieldguide

import com.simobr.spotthechameleon.core.domain.content.SpeciesArt
import com.simobr.spotthechameleon.core.domain.content.SpeciesEntry
import com.simobr.spotthechameleon.core.domain.content.art

/** 19 tabs: Hunt (12, every 3 levels) and Today's Hide (12, every 3 hides). */
enum class GuideTab(val by: String) {
    HUNT(SpeciesUnlocks.BY_HUNT),
    HIDE(SpeciesUnlocks.BY_HIDE),
}

/** What a 19 cell says under the name. */
sealed interface GuideCondition {
    /** Found in Hunt: "Level 6". */
    data class Level(val level: Int) : GuideCondition

    /** Not found, Hunt: "Reach level 21". */
    data class ReachLevel(val level: Int) : GuideCondition

    /** Found from Today's Hide, or a later hide slot: "3 hides". */
    data class Hides(val hides: Int) : GuideCondition

    /** The next hide slot not found yet: "1 more hide" (source dailySlots). */
    data class MoreHides(val more: Int) : GuideCondition
}

/**
 * One 19 cell. [species] is set only when found (a drawn, non-TODO species in foundSpecies); a
 * TODO_* slot is never found, so it is always a locked cell: silhouette + its unlock line, never
 * opened, never equipped.
 */
data class GuideCell(
    val id: String,
    val tab: GuideTab,
    val at: Int,
    val name: String?,
    val art: SpeciesArt?,
    val condition: GuideCondition,
    val equipped: Boolean,
) {
    val found: Boolean get() = art != null && name != null
}

/** 19: the 24 slots of content/species.json as cells, found counts and what may open 20. */
object FieldGuide {

    /** Cells of [tab], lowest unlock first (content order on ties). */
    fun cells(entries: List<SpeciesEntry>, found: Set<String>, equipped: String, hides: Int, tab: GuideTab): List<GuideCell> {
        val slots = entries.filter { it.unlock.by == tab.by }.sortedBy { it.unlock.at }
        val nextLocked = slots.firstOrNull { !isFound(it, found) }?.id
        return slots.map { e ->
            val isFound = isFound(e, found)
            GuideCell(
                id = e.id,
                tab = tab,
                at = e.unlock.at,
                name = if (isFound) e.name else null,
                art = if (isFound) e.art() else null,
                condition = when {
                    tab == GuideTab.HUNT && isFound -> GuideCondition.Level(e.unlock.at)
                    tab == GuideTab.HUNT -> GuideCondition.ReachLevel(e.unlock.at)
                    isFound -> GuideCondition.Hides(e.unlock.at)
                    e.id == nextLocked && hides < e.unlock.at -> GuideCondition.MoreHides(e.unlock.at - hides)
                    else -> GuideCondition.Hides(e.unlock.at)
                },
                equipped = isFound && e.id == equipped,
            )
        }
    }

    /** Found species of [tab] (TODO slots never count). */
    fun foundIn(entries: List<SpeciesEntry>, found: Set<String>, tab: GuideTab): Int =
        entries.count { it.unlock.by == tab.by && isFound(it, found) }

    /** 05 / 19 counter: found species over both tabs (TODO slots never count). */
    fun foundTotal(entries: List<SpeciesEntry>, found: Set<String>): Int = entries.count { isFound(it, found) }

    /**
     * 05 Field Guide card: the last [count] found species, newest first. [found] keeps the order
     * the species were found in (run end and hide finish append to it).
     */
    fun recent(entries: List<SpeciesEntry>, found: Set<String>, count: Int = HOME_THUMBS): List<SpeciesEntry> {
        val byId = entries.associateBy { it.id }
        return found.toList().asReversed().mapNotNull { id -> byId[id]?.takeIf { isFound(it, found) } }.take(count)
    }

    /** 05: four thumbnails in the Field Guide card. */
    const val HOME_THUMBS = 4

    fun slotsIn(entries: List<SpeciesEntry>, tab: GuideTab): Int = entries.count { it.unlock.by == tab.by }

    /** 20 opens only for a found, drawn species. */
    fun canOpen(entries: List<SpeciesEntry>, found: Set<String>, id: String): Boolean =
        entries.firstOrNull { it.id == id }?.let { isFound(it, found) } ?: false

    private fun isFound(e: SpeciesEntry, found: Set<String>): Boolean =
        !e.isTodo && e.id in found && e.name != null && e.art() != null
}
