package com.simobr.spotthechameleon.feature.runover

import android.app.Application
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.feature.runover.state.RunOverUiState
import com.simobr.spotthechameleon.feature.runover.ui.RunOverActions
import com.simobr.spotthechameleon.feature.runover.ui.RunOverScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** 13 / 14 / 15 behaviour: hidden Second chance, button order, share, the sheet after the entry. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class RunOverScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private fun s(id: Int) = app.getString(id)
    private val calls = mutableListOf<String>()
    private val actions = RunOverActions(
        onSecondChance = { calls += "second" },
        onShare = { calls += "share" },
        onHuntAgain = { calls += "again" },
        onHome = { calls += "home" },
        onIntroDone = { calls += "intro" },
        onCricketsCounted = { calls += "crickets" },
        onSheetLater = { calls += "later" },
        onSheetEquip = { calls += "equip" },
    )

    private fun show(state: RunOverUiState) {
        compose.setContent { ChameleonTheme(reduceMotion = true) { RunOverScreen(state, actions) } }
        compose.waitForIdle()
    }

    @Test
    fun secondChanceIsHiddenNotDisabledWhenNotOffered() {
        show(RunOverSamples.frame13.copy(secondChance = false))
        compose.onNodeWithText(s(R.string.run_over_second_chance)).assertDoesNotExist()
        compose.onNodeWithText(s(R.string.run_over_hunt_again)).assertExists()
    }

    @Test
    fun secondChanceShowsWhenOfferedAndCallsBack() {
        show(RunOverSamples.frame13)
        compose.onNodeWithText(s(R.string.run_over_second_chance)).performClick()
        assertTrue("second" in calls)
    }

    @Test
    fun newBestSecondChanceSitsAboveShare() {
        show(RunOverSamples.frame14.copy(secondChance = true))
        val second = compose.onNodeWithText(s(R.string.run_over_second_chance)).fetchSemanticsNode().boundsInRoot.top
        val share = compose.onNodeWithText(s(R.string.run_over_share)).fetchSemanticsNode().boundsInRoot.top
        val again = compose.onNodeWithText(s(R.string.run_over_hunt_again)).fetchSemanticsNode().boundsInRoot.top
        assertTrue(second < share && share < again)
        compose.onNodeWithText(s(R.string.run_over_badge)).assertExists()
    }

    @Test
    fun runOverHasNoShareButtonOnlyTheIcon() {
        show(RunOverSamples.frame13)
        compose.onNodeWithText(s(R.string.run_over_share)).assertDoesNotExist()
        compose.onNodeWithContentDescription(s(R.string.run_over_share)).performClick()
        assertEquals(listOf("crickets", "intro", "share"), calls)
    }

    @Test
    fun noBoardFoundMeansNoEyeAndNothingToShare() {
        show(RunOverSamples.frame13.copy(levelReached = 1, levelsCleared = 0, eye = null, crickets = 0))
        compose.onNodeWithContentDescription(s(R.string.run_over_share)).assertDoesNotExist()
        compose.onNodeWithText(s(R.string.run_over_no_eye)).assertExists()
    }

    @Test
    fun theBestLineIsHiddenBeforeTheFirstBest() {
        show(RunOverSamples.frame13.copy(bestLevel = 0, bestEye = null))
        compose.onNodeWithText("Your best", substring = true).assertDoesNotExist()
    }

    @Test
    fun theEntryFinishesBeforeTheSheetAndTheSheetCallsBack() {
        show(RunOverSamples.frame14.copy(sheet = RunOverSamples.parsons))
        assertEquals(listOf("crickets", "intro"), calls)
        compose.onNodeWithText(s(R.string.species_new_overline)).assertExists()
        compose.onNodeWithText(RunOverSamples.parsons.name).assertExists()
        compose.onNodeWithText(app.getString(R.string.species_found_level, 18)).assertExists()
        compose.onNodeWithText(s(R.string.species_equip)).performClick()
        compose.mainClock.advanceTimeBy(SETTLE_MS) // the sheet slides down first
        compose.waitForIdle()
        assertEquals("equip", calls.last())
    }

    @Test
    fun theCricketsSoundIsOnlyForCricketsEarned() {
        show(RunOverSamples.frame13.copy(levelReached = 2, levelsCleared = 1, crickets = 0))
        assertEquals(listOf("intro"), calls)
    }

    @Test
    fun laterSlidesTheSheetDownBeforeItLeaves() {
        compose.mainClock.autoAdvance = false
        compose.setContent { ChameleonTheme(reduceMotion = true) { RunOverScreen(RunOverSamples.frame13.copy(sheet = RunOverSamples.parsons), actions) } }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.onNodeWithText(s(R.string.species_later)).performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        assertTrue("not cut: the callback waits for the slide", "later" !in calls)
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        assertEquals("later", calls.last())
    }

    private companion object {
        const val SETTLE_MS = 2_000L
    }
}
