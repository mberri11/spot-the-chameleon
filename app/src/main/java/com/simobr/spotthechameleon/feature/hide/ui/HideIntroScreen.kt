package com.simobr.spotthechameleon.feature.hide.ui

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonIconButton
import com.simobr.spotthechameleon.core.designsystem.component.HeroButton
import com.simobr.spotthechameleon.core.designsystem.component.HideRule
import com.simobr.spotthechameleon.core.designsystem.component.StreakRow
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.domain.hide.StreakDot
import com.simobr.spotthechameleon.feature.hide.state.HideIntroUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 16 Today's Hide – intro, stateless: back + title, the Sun card (day, date, headline), three
 * rules, the streak row, START TODAY'S HIDE at the bottom. Scrolls when the font is large.
 */
@Composable
fun HideIntroScreen(state: HideIntroUiState, onBack: () -> Unit, onStart: () -> Unit, modifier: Modifier = Modifier) {
    val spacing = ChameleonTheme.spacing
    val sizes = ChameleonTheme.sizes
    val type = ChameleonTheme.type
    val safe = WindowInsets.safeDrawing.union(WindowInsets(top = spacing.safeTop, bottom = spacing.safeBottom))
    Column(
        modifier
            .fillMaxSize()
            .background(ChameleonColors.Surface)
            .windowInsetsPadding(safe),
    ) {
        // Spec: ← 48 dp at x 8, title at x 56 (DynaPuff 20/26).
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = sizes.playTopBarHeight)
                .padding(horizontal = sizes.playTopBarStart),
        ) {
            ChameleonIconButton(R.drawable.ic_back, stringResource(R.string.hide_back), onBack)
            Text(
                stringResource(R.string.hide_title),
                style = type.title,
                color = ChameleonColors.Ink,
                modifier = Modifier.semantics { heading() },
            )
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Column(
                verticalArrangement = Arrangement.spacedBy(spacing.s8),
                modifier = Modifier
                    .padding(top = spacing.s8, start = spacing.screenMarginCards, end = spacing.screenMarginCards)
                    .fillMaxWidth()
                    .background(ChameleonColors.Sun, ChameleonTheme.shapes.xl)
                    .padding(horizontal = spacing.s20, vertical = spacing.s24),
            ) {
                Text(
                    stringResource(R.string.hide_card_overline, state.day, formatDate(state.date, stringResource(R.string.hide_card_date_pattern))),
                    style = type.overline,
                    color = ChameleonColors.Ink,
                )
                Text(pluralStringResource(R.plurals.hide_card_title, state.boards, state.boards), style = type.headline, color = ChameleonColors.Ink)
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(spacing.s16),
                modifier = Modifier.padding(spacing.s24),
            ) {
                HideRule(
                    text = stringResource(R.string.hide_rule_boards),
                    number = stringResource(R.string.hide_rule_boards_count, state.boards),
                )
                HideRule(text = pluralStringResource(R.plurals.hide_rule_time, state.seconds, state.seconds), icon = R.drawable.ic_timer)
                HideRule(text = pluralStringResource(R.plurals.hide_rule_reward, state.reward, state.reward), icon = R.drawable.ic_cricket)
            }
            StreakRow(
                label = pluralStringResource(R.plurals.hide_streak, state.streak, state.streak),
                dots = state.dots,
                description = state.dots.count { it == StreakDot.PLAYED }.let { pluralStringResource(R.plurals.hide_streak_dots, it, it) },
                modifier = Modifier.padding(horizontal = spacing.screenMarginText),
            )
        }
        HeroButton(
            text = stringResource(R.string.hide_start),
            onClick = onStart,
            icon = R.drawable.ic_play,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenMarginCards),
        )
    }
}

/** "SUNDAY 29 NOVEMBER": [pattern] in the device language, upper-cased. */
@Composable
private fun formatDate(date: LocalDate, pattern: String): String {
    val locale = LocalConfiguration.current.locales[0]
    return date.format(DateTimeFormatter.ofPattern(pattern, locale)).uppercase(locale)
}
