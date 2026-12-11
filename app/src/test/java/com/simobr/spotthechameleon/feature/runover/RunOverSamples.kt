package com.simobr.spotthechameleon.feature.runover

import com.simobr.spotthechameleon.core.domain.TestContent
import com.simobr.spotthechameleon.core.domain.content.SpeciesArt
import com.simobr.spotthechameleon.core.domain.content.art
import com.simobr.spotthechameleon.feature.runover.state.NewSpeciesUi
import com.simobr.spotthechameleon.feature.runover.state.RunOverUiState

/** The values the 13 / 14 / 15 frames show (equipped: the panther, as in the design). */
object RunOverSamples {
    private fun art(id: String): SpeciesArt = requireNotNull(TestContent.species.species.first { it.id == id }.art())

    val panther: SpeciesArt = art("panther")

    /** 13: got away on level 17, 16 cleared, eye 3.7, +8, best 19 · 2.8, Second chance loaded. */
    val frame13 = RunOverUiState(
        newBest = false, levelReached = 17, levelsCleared = 16, eye = 3.7f, crickets = 8,
        bestLevel = 19, bestEye = 2.8f, levelImproved = false, eyeImproved = false,
        secondChance = true, equipped = panther,
    )

    /** 14: reached level 21, 20 cleared, eye 2.6, +10, previous 19 · 2.8, both rings, no Second chance. */
    val frame14 = RunOverUiState(
        newBest = true, levelReached = 21, levelsCleared = 20, eye = 2.6f, crickets = 10,
        bestLevel = 19, bestEye = 2.8f, levelImproved = true, eyeImproved = true,
        secondChance = false, equipped = panther,
    )

    /** 15: Parson's chameleon, found for reaching level 18. */
    val parsons: NewSpeciesUi = TestContent.species.species.first { it.id == "parsons" }.let {
        NewSpeciesUi(it.id, it.name!!, it.latin!!, it.art()!!, byHides = false, at = it.unlock.at)
    }
}
