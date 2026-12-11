package com.simobr.spotthechameleon.feature.play.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.min
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.ButtonStyle
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonButton
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonIcon
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonIconButton
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonToast
import com.simobr.spotthechameleon.core.designsystem.component.CricketsChip
import com.simobr.spotthechameleon.core.designsystem.component.Habitat
import com.simobr.spotthechameleon.core.designsystem.component.LeaveDialog
import com.simobr.spotthechameleon.core.designsystem.component.LivesRow
import com.simobr.spotthechameleon.core.designsystem.component.PauseCover
import com.simobr.spotthechameleon.core.designsystem.component.PlayBoard
import com.simobr.spotthechameleon.core.designsystem.component.PlayBoardState
import com.simobr.spotthechameleon.core.designsystem.component.RevealKind
import com.simobr.spotthechameleon.core.designsystem.component.TimerBar
import com.simobr.spotthechameleon.core.designsystem.component.ToastSize
import com.simobr.spotthechameleon.core.designsystem.component.ToastTone
import com.simobr.spotthechameleon.core.designsystem.component.WrongTap
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.designsystem.theme.hexColor
import com.simobr.spotthechameleon.core.domain.run.Countdown
import com.simobr.spotthechameleon.core.domain.run.RunReducer
import com.simobr.spotthechameleon.core.domain.run.RunTiming
import com.simobr.spotthechameleon.core.designsystem.component.chameleonPattern
import com.simobr.spotthechameleon.core.designsystem.component.palette
import com.simobr.spotthechameleon.feature.play.state.PauseReason
import com.simobr.spotthechameleon.feature.play.state.Phase
import com.simobr.spotthechameleon.feature.play.state.PlayMessage
import com.simobr.spotthechameleon.feature.play.state.PlayState
import com.simobr.spotthechameleon.feature.play.state.PlayUiState

/** What the play screen calls back. */
class PlayActions(
    val onClose: () -> Unit,
    val onTileDown: (Int) -> Unit,
    val onDealt: () -> Unit,
    val onSquint: () -> Unit,
    val onKeep: () -> Unit,
    val onLeave: () -> Unit,
)

/** The words that differ between a Hunt board (06–12) and a Today's Hide board (17). */
enum class PlayCopy(@param:StringRes val close: Int, @param:StringRes val leaveTitle: Int, @param:StringRes val leaveBody: Int) {
    HUNT(R.string.play_close, R.string.leave_run_title, R.string.leave_run_body),
    HIDE(R.string.hide_close, R.string.leave_hide_title, R.string.leave_hide_body),
}

/**
 * 06–12 Play (17, Today's Hide: [PlayState.progress] in place of the lives; Speed, L11: the run
 * clock in place of the lives, no Squint), stateless. [remainingMs] is the running timer: the bar reads it in the draw phase,
 * the number recomposes only when the tenth changes.
 */
@Composable
fun PlayScreen(
    state: PlayUiState,
    @StringRes modeName: Int,
    remainingMs: () -> Long,
    actions: PlayActions,
    modifier: Modifier = Modifier,
    drawOverBoard: (DrawScope.(tile: (Int) -> Rect) -> Unit)? = null,
    copy: PlayCopy = PlayCopy.HUNT,
) {
    val play = state.play
    val sizes = ChameleonTheme.sizes
    val spacing = ChameleonTheme.spacing
    val safe = WindowInsets.safeDrawing.union(WindowInsets(top = spacing.safeTop, bottom = spacing.safeBottom))
    Column(
        modifier
            .fillMaxSize()
            .background(ChameleonColors.Surface)
            .windowInsetsPadding(safe),
    ) {
        TopBar(play, modeName, copy, remainingMs, actions.onClose)
        TimerRow(remainingMs, play.boardTimeMs)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            // LOGIC L3: board = min(width, height available) − 32 dp, always square.
            val board = min(maxWidth, maxHeight - sizes.playHintHeight) - sizes.boardInset * 2
            val covered = play.phase == Phase.PAUSED
            Column(Modifier.fillMaxSize()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(board + sizes.boardInset * 2)
                        .background(ChameleonColors.PlayPanel),
                ) {
                    PlayBoard(
                        state = play.toBoardState(),
                        equipped = state.equipped.palette(),
                        equippedPattern = state.equipped.chameleonPattern(),
                        onTileDown = actions.onTileDown,
                        onDealt = actions.onDealt,
                        enabled = play.phase == Phase.PLAYING,
                        drawOver = drawOverBoard,
                        modifier = Modifier
                            .size(board + sizes.tileTouchOutset * 2)
                            // Covered: the tiles leave the accessibility tree too.
                            .then(if (covered) Modifier.clearAndSetSemantics { } else Modifier),
                    )
                    if (covered) PauseCover(stringResource(R.string.play_paused), Modifier.matchParentSize())
                }
                MessageRow(play.message)
            }
        }
        BottomRow(state, actions.onSquint)
    }
    // Sheet 21 pauses without the dialog: closing the sheet resumes.
    if (play.phase == Phase.PAUSED && play.pause != PauseReason.SHEET) {
        LeaveDialog(
            title = stringResource(copy.leaveTitle),
            body = stringResource(copy.leaveBody),
            keep = stringResource(R.string.leave_keep),
            leave = stringResource(R.string.leave_leave),
            onKeep = actions.onKeep,
            onLeave = actions.onLeave,
        )
    }
}

@Composable
private fun TopBar(play: PlayState, @StringRes modeName: Int, copy: PlayCopy, remainingMs: () -> Long, onClose: () -> Unit) {
    val sizes = ChameleonTheme.sizes
    val grid = play.board.grid
    // Spec: ✕ 48 dp at x 8 · title centred in x 56–248 · lives box 104 dp (hearts end 8 dp inside it).
    // 17: "14 / 20" box 108 dp, the text ends 11 dp inside it.
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(sizes.playTopBarHeight)
            .padding(horizontal = sizes.playTopBarStart),
    ) {
        ChameleonIconButton(
            R.drawable.ic_close,
            contentDescription = stringResource(copy.close),
            onClick = onClose,
        )
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            // Speed: the header is the mode, the level moves to the line under it.
            Text(
                if (play.clock) stringResource(modeName) else stringResource(R.string.play_level, play.level),
                style = ChameleonTheme.type.title,
                color = ChameleonColors.Ink,
            )
            Text(
                if (play.clock) {
                    stringResource(R.string.speed_subtitle, play.level, grid, grid)
                } else {
                    stringResource(R.string.play_subtitle, stringResource(modeName), grid, grid)
                },
                style = ChameleonTheme.type.caption,
                color = ChameleonColors.Ink2,
            )
        }
        val progress = play.progress
        if (play.clock) {
            RunClock(remainingMs)
        } else if (progress != null) {
            Box(Modifier.width(sizes.playProgressBox), contentAlignment = Alignment.CenterEnd) {
                Text(
                    stringResource(R.string.hide_board_count, progress.board, progress.of),
                    style = ChameleonTheme.type.boardCount,
                    color = ChameleonColors.Ink,
                    maxLines = 1,
                    modifier = Modifier.padding(end = sizes.playProgressEnd),
                )
            }
        } else {
            Box(Modifier.width(sizes.playLivesBox), contentAlignment = Alignment.CenterEnd) {
                LivesRow(
                    lives = play.lives,
                    max = RunReducer.START_LIVES,
                    modifier = Modifier.padding(end = sizes.playTopBarStart),
                )
            }
        }
    }
}

/** Speed: the run clock in whole seconds (rounded up) where the lives are. */
@Composable
private fun RunClock(remainingMs: () -> Long) {
    val sizes = ChameleonTheme.sizes
    val remaining by rememberUpdatedState(remainingMs)
    val seconds by remember { derivedStateOf { Countdown.wholeSeconds(remaining()) } }
    val low by remember { derivedStateOf { Countdown.isLow(remaining()) } }
    Box(Modifier.width(sizes.playProgressBox), contentAlignment = Alignment.CenterEnd) {
        Text(
            stringResource(R.string.speed_clock, seconds),
            style = ChameleonTheme.type.boardCount,
            color = if (low) ChameleonColors.TongueText else ChameleonColors.Ink,
            maxLines = 1,
            modifier = Modifier.padding(end = sizes.playProgressEnd),
        )
    }
}

@Composable
private fun TimerRow(remainingMs: () -> Long, boardTimeMs: Long) {
    val sizes = ChameleonTheme.sizes
    val remaining by rememberUpdatedState(remainingMs)
    val tenths by remember { derivedStateOf { Countdown.tenths(remaining()) } }
    val low by remember { derivedStateOf { Countdown.isLow(remaining()) } }
    Box(
        Modifier
            .fillMaxWidth()
            .height(sizes.playTimerRowHeight),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(sizes.playTimerGap),
            modifier = Modifier
                .padding(top = ChameleonTheme.spacing.s8, start = sizes.playTimerRowPadding, end = sizes.playTimerRowPadding)
                .height(sizes.timerIcon),
        ) {
            ChameleonIcon(
                R.drawable.ic_timer,
                contentDescription = null,
                tint = if (low) ChameleonColors.Tongue else ChameleonColors.Jungle,
                size = sizes.timerIcon,
            )
            TimerBar(
                fraction = { remaining().toFloat() / boardTimeMs },
                low = low,
                msIntoSecond = { ((RunTiming.MS_PER_S - remaining() % RunTiming.MS_PER_S) % RunTiming.MS_PER_S).toInt() },
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(R.string.play_seconds, tenths / TENTHS_PER_S),
                style = ChameleonTheme.type.timer,
                color = if (low) ChameleonColors.TongueText else ChameleonColors.Ink,
                textAlign = TextAlign.End,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.widthIn(min = sizes.playTimerLabelWidth),
            )
        }
    }
}

@Composable
private fun MessageRow(message: PlayMessage) {
    val sizes = ChameleonTheme.sizes
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxWidth()
            .height(sizes.playHintHeight)
            .padding(top = sizes.playHintTop),
    ) {
        when (message) {
            PlayMessage.Hint -> Text(
                stringResource(R.string.play_hint),
                style = ChameleonTheme.type.hint,
                color = ChameleonColors.Ink2,
                textAlign = TextAlign.Center,
            )
            is PlayMessage.Found -> ChameleonToast(
                stringResource(R.string.play_found, message.tenths / TENTHS_PER_S),
                ToastTone.Success,
                size = ToastSize.Play,
            )
            is PlayMessage.Wrong -> ChameleonToast(
                pluralStringResource(R.plurals.play_wrong, message.livesLeft, message.livesLeft),
                ToastTone.Error,
                size = ToastSize.Play,
            )
            is PlayMessage.FoundSoFar -> ChameleonToast(
                pluralStringResource(R.plurals.hide_found_so_far, message.found, message.found),
                ToastTone.Success,
                size = ToastSize.Play,
            )
            is PlayMessage.Penalty -> ChameleonToast(
                stringResource(R.string.speed_wrong, message.seconds),
                ToastTone.Error,
                size = ToastSize.Play,
            )
        }
    }
}

@Composable
private fun BottomRow(state: PlayUiState, onSquint: () -> Unit) {
    val sizes = ChameleonTheme.sizes
    val on = state.play.squintUsed
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.playBottomGap),
        modifier = Modifier
            .fillMaxWidth()
            .height(sizes.playBottomRowHeight)
            .padding(horizontal = ChameleonTheme.spacing.screenMarginCards),
    ) {
        if (state.play.clock) {
            // Speed has no Squint (L11).
            Spacer(Modifier.weight(1f))
        } else {
            ChameleonButton(
                text = if (on) stringResource(R.string.play_squint_on) else stringResource(R.string.play_squint, state.squintCost),
                onClick = onSquint,
                style = if (on) ButtonStyle.Active else ButtonStyle.Neutral,
                icon = R.drawable.ic_squint,
                iconSize = sizes.squintIcon,
                modifier = Modifier.weight(1f),
            )
        }
        CricketsChip(count = state.crickets, onClick = null, height = sizes.playCricketsChipHeight)
    }
}

private fun PlayState.toBoardState() = PlayBoardState(
    boardKey = boardKey,
    n = board.grid,
    base = hexColor(board.base),
    odd = hexColor(board.odd),
    oddIndex = board.oddIndex,
    habitat = Habitat.valueOf(habitat),
    dealing = phase == Phase.DEALING,
    squinted = squinted,
    reveal = when (phase) {
        Phase.REVEAL_FOUND -> RevealKind.Found
        Phase.REVEAL_TIMEOUT -> RevealKind.TimedOut
        else -> null
    },
    wrong = wrong?.let { WrongTap(it.index, it.serial) },
)


private const val TENTHS_PER_S = 10f
