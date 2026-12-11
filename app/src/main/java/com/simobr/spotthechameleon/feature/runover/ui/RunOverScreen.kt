package com.simobr.spotthechameleon.feature.runover.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.ButtonStyle
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonArt
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonButton
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonIconButton
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonTextButton
import com.simobr.spotthechameleon.core.designsystem.component.Confetti
import com.simobr.spotthechameleon.core.designsystem.component.NewBestBadge
import com.simobr.spotthechameleon.core.designsystem.component.FoundSpeciesSheet
import com.simobr.spotthechameleon.core.designsystem.component.StatCard
import com.simobr.spotthechameleon.core.designsystem.component.chameleonPattern
import com.simobr.spotthechameleon.core.designsystem.component.palette
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonMotion
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.feature.runover.state.RunOverUiState
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What 13 / 14 call back. */
class RunOverActions(
    val onSecondChance: () -> Unit,
    val onShare: () -> Unit,
    val onHuntAgain: () -> Unit,
    val onHome: () -> Unit,
    /** The entry motion has finished: sheet 15 may show now. */
    val onIntroDone: () -> Unit,
    /** The crickets stat has finished counting up (called only when crickets > 0). */
    val onCricketsCounted: () -> Unit,
    val onSheetLater: () -> Unit,
    val onSheetEquip: () -> Unit,
)

/**
 * 13 Run over, or 14 when [RunOverUiState.newBest], stateless. Entry: the chameleon slides up 24 dp
 * and fades in (300 ms), the stats count up (500 ms, 80 ms stagger); 14 adds the badge pop
 * (0 → 1.1 → 1, 350 ms) and the confetti burst (1600 ms, none with reduced motion). Sheet 15 is
 * hosted here, over the screen, once the entry has finished.
 */
@Composable
fun RunOverScreen(state: RunOverUiState, actions: RunOverActions, modifier: Modifier = Modifier) {
    val motion = ChameleonTheme.motion
    val sizes = ChameleonTheme.sizes
    val spacing = ChameleonTheme.spacing
    val slidePx = with(LocalDensity.current) { sizes.runOverSlide.toPx() }
    val enter = remember { Animatable(0f) }
    val badge = remember { Animatable(0f) }
    val confetti = remember { Animatable(0f) }
    val counts = remember { List(STATS) { Animatable(0f) } }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val introDone by rememberUpdatedState(actions.onIntroDone)
    val cricketsCounted by rememberUpdatedState(actions.onCricketsCounted)

    LaunchedEffect(Unit) {
        val jobs = buildList {
            add(async { enter.animateTo(1f, tween(motion.runOverEnter, easing = ChameleonMotion.standard)) })
            counts.forEachIndexed { i, a ->
                add(async {
                    delay((motion.statStagger * i).toLong())
                    a.animateTo(1f, tween(motion.statCount, easing = ChameleonMotion.standard))
                    if (i == CRICKETS_STAT && state.crickets > 0) cricketsCounted()
                })
            }
            if (state.newBest) {
                add(async {
                    badge.animateTo(
                        1f,
                        keyframes {
                            durationMillis = motion.badgePop
                            ChameleonMotion.badgePopPeak at (motion.badgePop * ChameleonMotion.badgePopPeakAt).toInt()
                        },
                    )
                })
            }
        }
        if (state.newBest && !motion.reduced) launch { confetti.animateTo(1f, tween(motion.confettiFall, easing = LinearEasing)) }
        jobs.awaitAll()
        introDone()
    }

    val safe = WindowInsets.safeDrawing.union(WindowInsets(top = spacing.safeTop, bottom = spacing.safeBottom))
    Box(modifier.fillMaxSize().background(ChameleonColors.Surface)) {
        if (state.newBest) Confetti({ confetti.value }, { origin }, Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().windowInsetsPadding(safe)) {
            Row(Modifier.fillMaxWidth().padding(end = sizes.runOverTopBarEnd), horizontalArrangement = Arrangement.End) {
                // No board found = no eye to share; the 48 dp row stays.
                if (state.eye != null) {
                    ChameleonIconButton(R.drawable.ic_share, stringResource(R.string.run_over_share), actions.onShare)
                } else {
                    Spacer(Modifier.height(spacing.touchMin))
                }
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Header(state, { enter.value }, slidePx, { badge.value }) { origin = it }
                Stats(state, counts)
                BestLine(state)
            }
            Buttons(state, actions)
        }
    }
    // A fresh sheet (and sheet state) per species, so a queued one rises after the last slid away.
    state.sheet?.let { key(it.id) { FoundSpeciesSheet(it, actions.onSheetLater, actions.onSheetEquip) } }
}

@Composable
private fun Header(state: RunOverUiState, enter: () -> Float, slidePx: Float, badge: () -> Float, onArt: (Offset) -> Unit) {
    val sizes = ChameleonTheme.sizes
    val textMargin = ChameleonTheme.spacing.screenMarginText
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s8),
        modifier = Modifier.padding(horizontal = textMargin),
    ) {
        if (state.newBest) NewBestBadge(stringResource(R.string.run_over_badge), scale = badge)
        ChameleonArt(
            palette = state.equipped.palette(),
            pattern = state.equipped.chameleonPattern(),
            contentDescription = null,
            tongue = true,
            modifier = Modifier
                .width(sizes.runOverArt)
                .onGloballyPositioned { onArt(it.boundsInRoot().center) }
                .graphicsLayer {
                    val t = enter()
                    alpha = t
                    translationY = slidePx * (1f - t)
                },
        )
    }
    Text(
        text = stringResource(if (state.newBest) R.string.run_over_title_best else R.string.run_over_title),
        style = ChameleonTheme.type.display,
        color = ChameleonColors.Ink,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .padding(top = sizes.runOverTitleTop, start = textMargin, end = textMargin)
            .semantics { heading() },
    )
    val speed = state.speed
    Text(
        text = if (speed != null) {
            stringResource(R.string.run_over_speed_found, speed.found, speed.seconds)
        } else {
            stringResource(if (state.newBest) R.string.run_over_reached else R.string.run_over_got_away, state.levelReached)
        },
        style = ChameleonTheme.type.lead,
        color = ChameleonColors.Ink2,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = ChameleonTheme.spacing.s8, start = textMargin, end = textMargin),
    )
}

@Composable
private fun Stats(state: RunOverUiState, counts: List<Animatable<Float, *>>) {
    val sizes = ChameleonTheme.sizes
    val margin = ChameleonTheme.spacing.screenMarginCards
    Row(
        horizontalArrangement = Arrangement.spacedBy(sizes.statsGap),
        modifier = Modifier.fillMaxWidth().padding(top = sizes.statsTop, start = margin, end = margin),
    ) {
        val cleared = (state.levelsCleared * counts[0].value).toInt()
        StatCard(
            value = stringResource(R.string.run_over_count, cleared),
            // Speed: boards found (the score), not levels cleared.
            label = stringResource(if (state.speed != null) R.string.run_over_speed_label else R.string.run_over_cleared),
            ring = state.newBest && state.levelImproved,
            modifier = Modifier.weight(1f),
        )
        // Speed has no "your eye" (L7, L11: only Hunt measures it).
        if (state.speed == null) {
            val eye = state.eye
            StatCard(
                value = if (eye == null) stringResource(R.string.run_over_no_eye) else stringResource(R.string.run_over_eye_value, eye * counts[1].value),
                label = stringResource(R.string.run_over_eye),
                ring = state.newBest && state.eyeImproved,
                modifier = Modifier.weight(1f),
            )
        }
        StatCard(
            value = stringResource(R.string.run_over_crickets_value, (state.crickets * counts[2].value).toInt()),
            label = stringResource(R.string.run_over_crickets),
            crickets = true,
            modifier = Modifier.weight(1f),
        )
    }
}

/** "Your best" (13) / "Previous best" (14): the stored bests before this run; hidden before the first. */
@Composable
private fun BestLine(state: RunOverUiState) {
    val speed = state.speed
    if (speed != null) {
        // L11: best = speedBest; hidden before the first Speed run.
        if (speed.best > 0) BestText(pluralStringResource(if (state.newBest) R.plurals.run_over_speed_previous_best else R.plurals.run_over_speed_best, speed.best, speed.best))
        return
    }
    val eye = state.bestEye ?: return
    if (state.bestLevel == 0) return
    BestText(stringResource(if (state.newBest) R.string.run_over_previous_best else R.string.run_over_your_best, state.bestLevel, eye))
}

@Composable
private fun BestText(text: String) {
    Text(
        text = text,
        style = ChameleonTheme.type.note,
        color = ChameleonColors.Ink2,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = ChameleonTheme.sizes.bestLineTop, start = ChameleonTheme.spacing.screenMarginText, end = ChameleonTheme.spacing.screenMarginText),
    )
}

/** 13: [Second chance] · Hunt again · Home. 14: [Second chance] · Share my eye · Hunt again (outline) · Home. */
@Composable
private fun Buttons(state: RunOverUiState, actions: RunOverActions) {
    val margin = ChameleonTheme.spacing.screenMarginCards
    Column(
        verticalArrangement = Arrangement.spacedBy(ChameleonTheme.sizes.buttonGap),
        modifier = Modifier.fillMaxWidth().padding(horizontal = margin),
    ) {
        val wide = Modifier.fillMaxWidth()
        if (state.secondChance) {
            ChameleonButton(stringResource(R.string.run_over_second_chance), actions.onSecondChance, wide, ButtonStyle.Reward, R.drawable.ic_video)
        }
        // "Share my eye" needs an eye: never after Speed.
        if (state.newBest && state.eye != null) {
            ChameleonButton(stringResource(R.string.run_over_share), actions.onShare, wide, ButtonStyle.Primary, R.drawable.ic_share)
        }
        ChameleonButton(
            stringResource(R.string.run_over_hunt_again),
            actions.onHuntAgain,
            wide,
            if (state.newBest && state.eye != null) ButtonStyle.Outline else ButtonStyle.Primary,
            R.drawable.ic_replay,
        )
        ChameleonTextButton(stringResource(R.string.run_over_home), actions.onHome, wide)
    }
}

private const val STATS = 3
private const val CRICKETS_STAT = 2
