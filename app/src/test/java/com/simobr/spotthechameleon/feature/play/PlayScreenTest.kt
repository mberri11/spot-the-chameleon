package com.simobr.spotthechameleon.feature.play

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.domain.board.Board
import com.simobr.spotthechameleon.core.domain.content.SpeciesPattern
import com.simobr.spotthechameleon.core.domain.level.Channel
import com.simobr.spotthechameleon.core.domain.content.SpeciesArt
import com.simobr.spotthechameleon.feature.play.state.PauseReason
import com.simobr.spotthechameleon.feature.play.state.Phase
import com.simobr.spotthechameleon.feature.play.state.PlayState
import com.simobr.spotthechameleon.feature.play.state.PlayUiState
import com.simobr.spotthechameleon.feature.play.ui.PlayActions
import com.simobr.spotthechameleon.feature.play.ui.PlayScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** P06 review: the pause cover (sheet 21 and the Leave dialog) and the display-only crickets chip. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class PlayScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val board = Board(4, 3, 15.0, Channel.L, 1, "#759322", "#A2C358", 15.13, 2, 15, 1)
    private val equipped = SpeciesArt("#47B04B", "#F2C53D", "#BFE58A", SpeciesPattern.BANDS)

    private fun show(phase: Phase, pause: PauseReason? = null) {
        val play = PlayState(4, 3, phase, board, "Leaf", 0, 15_000, pause = pause)
        compose.setContent {
            ChameleonTheme(reduceMotion = true) {
                PlayScreen(PlayUiState(play, 14, 3, equipped), R.string.mode_hunt, { 9_000L }, PlayActions({}, {}, {}, {}, {}, {}))
            }
        }
    }

    private val tile1 get() = app.getString(R.string.ds_tile, 1, 9)
    private val cover get() = app.getString(R.string.play_paused)
    private val leaveTitle get() = app.getString(R.string.leave_run_title)

    @Test
    fun sheetPauseCoversTheBoardWithoutTheLeaveDialog() {
        show(Phase.PAUSED, PauseReason.SHEET)
        compose.onNodeWithContentDescription(cover).assertExists()
        compose.onNodeWithContentDescription(tile1).assertDoesNotExist()
        compose.onNodeWithText(leaveTitle).assertDoesNotExist()
    }

    @Test
    fun leavePauseCoversTheBoardUnderTheDialog() {
        show(Phase.PAUSED, PauseReason.LEAVE)
        compose.onNodeWithContentDescription(cover).assertExists()
        compose.onNodeWithText(leaveTitle).assertExists()
    }

    @Test
    fun playingBoardIsUncovered() {
        show(Phase.PLAYING)
        compose.onNodeWithContentDescription(cover).assertDoesNotExist()
        compose.onNodeWithContentDescription(tile1).assertExists()
    }

    @Test
    fun cricketsChipIsDisplayOnly() {
        show(Phase.PLAYING)
        val chip = app.resources.getQuantityString(R.plurals.ds_crickets, 14, 14)
        compose.onNodeWithContentDescription(chip)
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Focused))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.RequestFocus))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
    }
}
