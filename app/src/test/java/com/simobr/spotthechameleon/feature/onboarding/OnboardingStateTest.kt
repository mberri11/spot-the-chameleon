package com.simobr.spotthechameleon.feature.onboarding

import com.simobr.spotthechameleon.core.ads.RewardedAds
import com.simobr.spotthechameleon.core.data.crickets.CricketsRepository
import com.simobr.spotthechameleon.core.data.db.ChameleonDatabase
import com.simobr.spotthechameleon.core.data.db.LedgerDao
import com.simobr.spotthechameleon.core.data.di.DataModule
import com.simobr.spotthechameleon.core.data.hide.HideBooks
import com.simobr.spotthechameleon.core.data.onboarding.Onboarding
import com.simobr.spotthechameleon.core.data.progress.Progress
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.data.run.RunEnd
import com.simobr.spotthechameleon.core.data.run.SpeedEnd
import com.simobr.spotthechameleon.core.data.store.JsonFileSerializer
import com.simobr.spotthechameleon.core.domain.TestContent
import com.simobr.spotthechameleon.core.domain.board.BoardGenerator
import com.simobr.spotthechameleon.core.domain.level.Channel
import com.simobr.spotthechameleon.core.domain.tutorial.TutorialBoard
import com.simobr.spotthechameleon.feature.onboarding.state.OnboardingViewModel
import com.simobr.spotthechameleon.feature.onboarding.state.TutorialViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** P11: the first-launch flag, the tutorial board, and what 01 / 02 may touch. */
class OnboardingStateTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun progress() = ProgressRepository(
        DataModule.jsonStore(Dispatchers.IO, JsonFileSerializer(Progress.serializer(), Progress())) { tmp.newFolder().resolve(Progress.FILE) },
    )

    @Test
    fun onboardingIsActiveUntilFinished() = runBlocking {
        val repo = progress()
        val onboarding = Onboarding(repo)
        assertTrue(onboarding.active.first())
        onboarding.finish()
        assertFalse(onboarding.active.first())
        assertTrue(repo.progress.first().onboarded)
        onboarding.finish() // Skip after Next, or twice: still one flag
        assertFalse(onboarding.active.first())
    }

    @Test
    fun tutorialBoardIsLevel3LightnessLeafAndFollowsCvd() {
        val levels = TestContent.levelTable
        val tutorial = TutorialBoard(BoardGenerator(levels))
        val b = tutorial.board()
        assertEquals(3, b.level)
        assertEquals(3, b.grid)
        assertEquals(17.0, b.blend, 0.0)
        assertEquals(Channel.L, b.channel)
        assertEquals("Leaf", levels.spec(TutorialBoard.LEVEL).habitat.name)
        // Level 3 is lightness only, so cvdFriendly gives the same board.
        assertEquals(b, tutorial.board(cvd = true))
        // Back from 02: same colours, the chameleon elsewhere.
        val next = tutorial.board(layout = 1)
        assertEquals(b.base, next.base)
        assertEquals(b.odd, next.odd)
        assertTrue(b.oddIndex != next.oddIndex)
    }

    @Test
    fun swatchLabelsUseTheLevelTableBlends() {
        val levels = TestContent.levelTable
        assertEquals(listOf("24", "5.5", "2.2"), TutorialViewModel.PAIR_LEVELS.map { TutorialViewModel.blendText(levels.spec(it).blend) })
    }

    /** 01 / 02 never write Room (no runs, crickets, species, hides) and never touch ads. */
    @Test
    fun onboardingScreensCannotReachTheLedgerRunsHidesOrAds() {
        val forbidden = setOf(
            CricketsRepository::class.java, LedgerDao::class.java, ChameleonDatabase::class.java, RunEnd::class.java,
            SpeedEnd::class.java, HideBooks::class.java, RewardedAds::class.java,
        )
        for (vm in listOf(OnboardingViewModel::class.java, TutorialViewModel::class.java)) {
            val deps = vm.constructors.flatMap { it.parameterTypes.toList() }.toSet()
            assertTrue("${vm.simpleName} depends on ${deps.intersect(forbidden)}", deps.intersect(forbidden).isEmpty())
        }
    }
}
