package com.simobr.spotthechameleon.feature.onboarding.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.ButtonSize
import com.simobr.spotthechameleon.core.designsystem.component.ButtonStyle
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonButton
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonTextButton
import com.simobr.spotthechameleon.core.designsystem.component.Habitat
import com.simobr.spotthechameleon.core.designsystem.component.OnboardingBoardArea
import com.simobr.spotthechameleon.core.designsystem.component.PageDots
import com.simobr.spotthechameleon.core.designsystem.component.PlayBoard
import com.simobr.spotthechameleon.core.designsystem.component.PlayBoardState
import com.simobr.spotthechameleon.core.designsystem.component.RevealKind
import com.simobr.spotthechameleon.core.designsystem.component.SwatchPair
import com.simobr.spotthechameleon.core.designsystem.component.WrongTap
import com.simobr.spotthechameleon.core.designsystem.component.chameleonPattern
import com.simobr.spotthechameleon.core.designsystem.component.palette
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonMotion
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.designsystem.theme.hexColor
import com.simobr.spotthechameleon.feature.onboarding.state.OnboardingUiState
import com.simobr.spotthechameleon.feature.onboarding.state.TutorialUiState

/** 01 / 02 are pages 1 and 2 of the onboarding dots; page 3 is 03 (ads explainer, P12). */
private const val PAGES = 3
private const val PAGE_01 = 0
private const val PAGE_02 = 1

/** What 01 can do. */
class OnboardingActions(
    val onTileDown: (Int) -> Unit,
    val onDealt: () -> Unit,
    val onShowMe: () -> Unit,
    val onSkip: () -> Unit,
)

/** 01 Onboarding – find it (spec 01). */
@Composable
fun OnboardingScreen(state: OnboardingUiState, actions: OnboardingActions, modifier: Modifier = Modifier) {
    val sizes = ChameleonTheme.sizes
    val type = ChameleonTheme.type
    OnboardingFrame(onSkip = actions.onSkip, modifier = modifier) {
        Column(
            verticalArrangement = Arrangement.spacedBy(sizes.onboardTextGap),
            modifier = Modifier.padding(
                start = ChameleonTheme.spacing.screenMarginText,
                end = ChameleonTheme.spacing.screenMarginText,
                top = sizes.onboardTextTop,
                bottom = sizes.onboardTextBottom,
            ),
        ) {
            Text(stringResource(R.string.onboard_title), style = type.onboardTitle, color = ChameleonColors.Ink, modifier = Modifier.semantics { heading() })
            Text(stringResource(R.string.onboard_body), style = type.onboardBody, color = ChameleonColors.Ink2)
        }
        OnboardingBoardArea(Modifier.weight(1f).fillMaxWidth()) { side ->
            PlayBoard(
                state = PlayBoardState(
                    boardKey = state.boardKey,
                    n = state.board.grid,
                    base = hexColor(state.board.base),
                    odd = hexColor(state.board.odd),
                    oddIndex = state.board.oddIndex,
                    habitat = Habitat.valueOf(state.habitat),
                    dealing = state.dealing,
                    wrong = state.wrongIndex?.let { WrongTap(it, state.wrongSerial) },
                ),
                equipped = state.equipped.palette(),
                equippedPattern = state.equipped.chameleonPattern(),
                onTileDown = actions.onTileDown,
                onDealt = actions.onDealt,
                enabled = state.playing,
                modifier = Modifier.size(side + sizes.tileTouchOutset * 2),
            )
        }
        BottomRow(PAGE_01, linkEnd = true) {
            ChameleonTextButton(
                stringResource(R.string.onboard_show_me),
                actions.onShowMe,
                style = type.onboardLink,
                paddingH = sizes.onboardLinkPaddingH,
            )
        }
    }
}

/**
 * 02 Tutorial – reveal, it gets harder (spec 02). The board is revealed as it opens (500 ms, 09);
 * "It gets harder every level" and its pairs slide up 16 dp and fade in, 300 ms, emphasized
 * decelerate, 150 ms after the reveal ends.
 */
@Composable
fun TutorialScreen(state: TutorialUiState, onNext: () -> Unit, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    val sizes = ChameleonTheme.sizes
    val type = ChameleonTheme.type
    val motion = ChameleonTheme.motion
    val copy = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        copy.animateTo(
            1f,
            tween(motion.medium, delayMillis = motion.revealTongueDelay + motion.revealTongue + motion.tutorialCopyDelay, easing = ChameleonMotion.emphasizedDecelerate),
        )
    }
    OnboardingFrame(onSkip = onSkip, modifier = modifier) {
        Text(
            stringResource(R.string.tutorial_title, state.hidSeconds),
            style = type.onboardTitle,
            color = ChameleonColors.Ink,
            modifier = Modifier
                .padding(
                    start = ChameleonTheme.spacing.screenMarginText,
                    end = ChameleonTheme.spacing.screenMarginText,
                    top = sizes.onboardTextTop,
                    bottom = sizes.tutorialTitleBottom,
                )
                .semantics { heading() },
        )
        OnboardingBoardArea(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            below = {
                val slide = sizes.tutorialCopySlide
                Column(
                    verticalArrangement = Arrangement.spacedBy(sizes.tutorialSectionGap),
                    modifier = Modifier
                        .padding(start = ChameleonTheme.spacing.screenMarginText, end = ChameleonTheme.spacing.screenMarginText, top = sizes.tutorialSectionTop)
                        .graphicsLayer {
                            alpha = copy.value
                            translationY = (1f - copy.value) * slide.toPx()
                        },
                ) {
                    Text(stringResource(R.string.tutorial_harder), style = type.title, color = ChameleonColors.Ink)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(sizes.swatchPairGap),
                        verticalArrangement = Arrangement.spacedBy(sizes.swatchPairGap),
                        maxItemsInEachRow = state.pairs.size,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        state.pairs.forEachIndexed { i, pair ->
                            val (base, odd) = swatchColors(i)
                            SwatchPair(
                                base = base,
                                odd = odd,
                                label = stringResource(R.string.tutorial_pair, pair.level, pair.blend),
                                modifier = Modifier.weight(1f).widthIn(min = sizes.swatchPairMinWidth),
                            )
                        }
                    }
                }
            },
        ) { side ->
            PlayBoard(
                state = PlayBoardState(
                    boardKey = 0,
                    n = state.board.grid,
                    base = hexColor(state.board.base),
                    odd = hexColor(state.board.odd),
                    oddIndex = state.board.oddIndex,
                    habitat = Habitat.valueOf(state.habitat),
                    reveal = RevealKind.Found,
                ),
                equipped = state.equipped.palette(),
                equippedPattern = state.equipped.chameleonPattern(),
                onTileDown = {},
                onDealt = {},
                enabled = false,
                modifier = Modifier.size(side + sizes.tileTouchOutset * 2),
            )
        }
        BottomRow(PAGE_02, linkEnd = false) {
            ChameleonButton(
                text = stringResource(R.string.tutorial_next),
                onClick = onNext,
                style = ButtonStyle.Primary,
                size = ButtonSize.Compact,
                paddingH = sizes.onboardNextPaddingH,
            )
        }
    }
}

/** LOGIC L4 base / chameleon pairs for levels 1, 12 and 22, in [TutorialUiState.pairs] order. */
private fun swatchColors(index: Int): Pair<Color, Color> = when (index) {
    0 -> ChameleonColors.SwatchLevel1Base to ChameleonColors.SwatchLevel1Odd
    1 -> ChameleonColors.SwatchLevel12Base to ChameleonColors.SwatchLevel12Odd
    else -> ChameleonColors.SwatchLevel22Base to ChameleonColors.SwatchLevel22Odd
}

/** The shared frame: Surface, safe area 32 / 24, the Skip row on top; [content] fills the rest. */
@Composable
private fun OnboardingFrame(onSkip: () -> Unit, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    val spacing = ChameleonTheme.spacing
    val sizes = ChameleonTheme.sizes
    val safe = WindowInsets.safeDrawing.union(WindowInsets(top = spacing.safeTop, bottom = spacing.safeBottom))
    Column(
        modifier
            .fillMaxSize()
            .background(ChameleonColors.Surface)
            .windowInsetsPadding(safe),
    ) {
        Row(
            horizontalArrangement = Arrangement.End,
            modifier = Modifier.fillMaxWidth().padding(horizontal = sizes.onboardTopRowPaddingH),
        ) {
            ChameleonTextButton(
                stringResource(R.string.onboard_skip),
                onSkip,
                style = ChameleonTheme.type.onboardLink,
                paddingH = sizes.onboardLinkPaddingH,
            )
        }
        content()
    }
}

/** Dots on the left, the page's action on the right (Show me ends 16 dp in, Next 24 dp). */
@Composable
private fun BottomRow(page: Int, linkEnd: Boolean, action: @Composable () -> Unit) {
    val sizes = ChameleonTheme.sizes
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = sizes.onboardBottomStart, end = if (linkEnd) sizes.onboardBottomEndLink else sizes.onboardBottomEndButton),
    ) {
        PageDots(PAGES, page, stringResource(R.string.onboard_page, page + 1, PAGES))
        action()
    }
}
