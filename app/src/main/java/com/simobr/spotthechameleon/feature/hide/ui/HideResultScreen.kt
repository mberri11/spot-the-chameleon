package com.simobr.spotthechameleon.feature.hide.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.ButtonStyle
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonButton
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonIconButton
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonTextButton
import com.simobr.spotthechameleon.core.designsystem.component.FoundSpeciesSheet
import com.simobr.spotthechameleon.core.designsystem.component.ResultSquares
import com.simobr.spotthechameleon.core.designsystem.component.ScoreText
import com.simobr.spotthechameleon.core.designsystem.component.StatCard
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.feature.hide.state.HideResultUiState

/** What 18 calls back. */
class HideResultActions(
    val onClose: () -> Unit,
    val onShare: () -> Unit,
    val onDone: () -> Unit,
    /** The squares have filled: sheet 15 may show now. */
    val onIntroDone: () -> Unit,
    val onSheetLater: () -> Unit,
    val onSheetEquip: () -> Unit,
)

/**
 * 18 Today's Hide – result, stateless: ✕ · Day 41 · share, the score, 20 squares (filling left to
 * right, 30 ms stagger), the missed boards, streak and crickets, "Next hide in", Share result and
 * Done. Sheet 15 is hosted here, over the screen, once the squares have filled.
 */
@Composable
fun HideResultScreen(state: HideResultUiState, actions: HideResultActions, modifier: Modifier = Modifier) {
    val spacing = ChameleonTheme.spacing
    val sizes = ChameleonTheme.sizes
    val type = ChameleonTheme.type
    val motion = ChameleonTheme.motion
    val fillMs = motion.short
    val staggerMs = motion.resultSquareStagger
    val totalMs = staggerMs * (state.total - 1) + fillMs
    val fill = remember { Animatable(0f) }
    val introDone by rememberUpdatedState(actions.onIntroDone)
    LaunchedEffect(Unit) {
        fill.animateTo(totalMs.toFloat(), tween(totalMs, easing = LinearEasing))
        introDone()
    }

    val safe = WindowInsets.safeDrawing.union(WindowInsets(top = spacing.safeTop, bottom = spacing.safeBottom))
    Column(
        modifier
            .fillMaxSize()
            .background(ChameleonColors.Surface)
            .windowInsetsPadding(safe),
    ) {
        // Spec: ✕ 48 dp at x 8, "Day 41" from x 56, share 48 dp at x 304.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = sizes.playTopBarHeight)
                .padding(horizontal = sizes.playTopBarStart),
        ) {
            ChameleonIconButton(R.drawable.ic_close, stringResource(R.string.hide_result_close), actions.onClose)
            Text(
                stringResource(R.string.hide_result_title, state.day),
                style = type.title,
                color = ChameleonColors.Ink,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            ChameleonIconButton(R.drawable.ic_share, stringResource(R.string.hide_share), actions.onShare)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(sizes.scoreGap),
                modifier = Modifier.padding(top = sizes.scoreTop, start = spacing.screenMarginText, end = spacing.screenMarginText),
            ) {
                ScoreText(
                    score = stringResource(R.string.hide_score, state.found),
                    of = stringResource(R.string.hide_score_of, state.total),
                    style = type.posterNumber,
                    ofStyle = type.headline,
                    modifier = Modifier.heightIn(min = sizes.scoreLine),
                )
                Text(stringResource(R.string.hide_found_label), style = type.lead, color = ChameleonColors.Ink2, textAlign = TextAlign.Center)
            }
            ResultSquares(
                results = state.results,
                total = state.total,
                description = pluralStringResource(R.plurals.hide_squares, state.found, state.found, state.total),
                fill = { fill.value },
                staggerMs = staggerMs,
                fillMs = fillMs,
                modifier = Modifier.padding(top = sizes.resultSquaresTop, start = spacing.screenMarginText, end = spacing.screenMarginText),
            )
            Text(
                missedText(state.missed),
                style = type.note,
                color = ChameleonColors.Ink2,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = sizes.missedTop, start = spacing.screenMarginText, end = spacing.screenMarginText),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(sizes.statsGap),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.s20, start = spacing.screenMarginCards, end = spacing.screenMarginCards),
            ) {
                StatCard(
                    value = pluralStringResource(R.plurals.hide_streak_days, state.streak, state.streak),
                    label = stringResource(R.string.hide_streak_label),
                    modifier = Modifier.weight(1f),
                )
                StatCard(
                    value = stringResource(R.string.hide_crickets_value, state.crickets),
                    label = stringResource(R.string.hide_crickets_label),
                    crickets = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        val minutes = state.nextHideMinutes
        Text(
            if (minutes == null) {
                stringResource(R.string.hide_ready)
            } else {
                stringResource(R.string.hide_next, minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR)
            },
            style = type.nextHide,
            color = ChameleonColors.Ink2,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.screenMarginText, end = spacing.screenMarginText, bottom = sizes.nextHideBottom),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(sizes.buttonGap),
            modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.screenMarginCards),
        ) {
            val wide = Modifier.fillMaxWidth()
            ChameleonButton(stringResource(R.string.hide_share), actions.onShare, wide, ButtonStyle.Primary, R.drawable.ic_share)
            ChameleonTextButton(stringResource(R.string.hide_done), actions.onDone, wide)
        }
    }
    // A fresh sheet (and sheet state) per species, so a queued one rises after the last slid away.
    state.sheet?.let { key(it.id) { FoundSpeciesSheet(it, actions.onSheetLater, actions.onSheetEquip) } }
}

/** "Missed boards 15, 18 and 20"; one: "Missed board 15"; none: empty (the line keeps its place). */
@Composable
private fun missedText(missed: List<Int>): String = when (missed.size) {
    0 -> ""
    1 -> stringResource(R.string.hide_missed_one, missed[0])
    else -> stringResource(
        R.string.hide_missed_many,
        missed.dropLast(1).joinToString(stringResource(R.string.hide_missed_separator)),
        missed.last(),
    )
}

private const val MINUTES_PER_HOUR = 60L
