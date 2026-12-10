package com.simobr.spotthechameleon.core.domain

import com.simobr.spotthechameleon.core.domain.content.SpeciesColors
import com.simobr.spotthechameleon.core.domain.content.SpeciesEntry
import com.simobr.spotthechameleon.core.domain.content.SpeciesUnlock
import com.simobr.spotthechameleon.core.domain.fieldguide.SpeciesUnlocks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** L9: Hunt species at their level, Today's Hide species at their hide count, never a TODO_* slot. */
class SpeciesUnlocksTest {

    private val all = TestContent.species.species

    private fun due(found: Set<String> = emptySet(), level: Int = 0, hides: Int = 0) =
        SpeciesUnlocks.due(all, found, level, hides).map { it.id }

    /** Install: veiled (the starter) is already found, so level 3 brings no sheet. */
    private val install = setOf("veiled")

    @Test
    fun theStarterVeiledNeverComesUpAgainAtLevel3() {
        assertEquals(emptyList<String>(), due(found = install, level = 3))
        assertEquals(emptyList<String>(), due(found = install, level = 5))
        assertEquals(listOf("panther"), due(found = install, level = 6))
    }

    @Test
    fun reachingLevel18FindsEveryHuntSpeciesUpToItLowestFirst() {
        assertEquals(listOf("veiled", "panther", "jacksons", "carpet", "flap_necked", "parsons"), due(level = 18))
    }

    @Test
    fun alreadyFoundSpeciesAreNotFoundAgain() {
        assertEquals(listOf("parsons"), due(found = setOf("veiled", "panther", "jacksons", "carpet", "flap_necked"), level = 18))
    }

    @Test
    fun todoSlotsAreNeverAwardedEvenFarPastTheirCondition() {
        val ids = due(level = 99, hides = 99)
        assertTrue(ids.none { it.startsWith(SpeciesEntry.TODO_PREFIX) })
        assertEquals(7, ids.size)
    }

    @Test
    fun hideSpeciesUnlockAtTheirHideCountNotAtALevel() {
        assertEquals(emptyList<String>(), due(level = 99, hides = 2).filter { it == "brookesia_micra" })
        assertEquals(listOf("brookesia_micra"), due(found = all.filter { it.unlock.by == "hunt" }.map { it.id }.toSet(), hides = 3))
    }

    @Test
    fun aSlotFilledInLaterIsCaughtUpAtTheNextRunEnd() {
        // TODO_hunt_21 becomes a drawn species in a later content drop; the player reached 24 long ago.
        val filled = all.map {
            if (it.id == "TODO_hunt_21") {
                it.copy(id = "new_21", name = "New", latin = "Novus", colors = SpeciesColors("#000000", "#111111", "#222222"), pattern = "none")
            } else {
                it
            }
        }
        val found = all.filter { !it.isTodo && it.unlock.by == "hunt" }.map { it.id }.toSet()
        assertEquals(listOf("new_21"), SpeciesUnlocks.due(filled, found, levelReached = 24, hides = 0).map { it.id })
        assertEquals(SpeciesUnlock("hunt", 21), filled.first { it.id == "new_21" }.unlock)
    }
}
