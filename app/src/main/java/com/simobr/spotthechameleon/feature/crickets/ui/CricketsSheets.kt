package com.simobr.spotthechameleon.feature.crickets.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.BalanceHeader
import com.simobr.spotthechameleon.core.designsystem.component.ButtonStyle
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonButton
import com.simobr.spotthechameleon.core.designsystem.component.EarnRow
import com.simobr.spotthechameleon.core.designsystem.component.SheetBadge
import com.simobr.spotthechameleon.core.designsystem.component.UnlockProgress
import com.simobr.spotthechameleon.core.designsystem.component.VideoCard
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.feature.crickets.state.CricketsSheetUiState
import com.simobr.spotthechameleon.feature.crickets.state.LockedModeUiState
import com.simobr.spotthechameleon.feature.crickets.state.VideoState

/** 21 / 25 body (below the handle): balance, the line (21 only), the video card, ALSO EARN. */
@Composable
fun CricketsSheetContent(state: CricketsSheetUiState, onWatch: () -> Unit, modifier: Modifier = Modifier) {
    val sizes = ChameleonTheme.sizes
    val margin = ChameleonTheme.spacing.screenMarginText
    SheetColumn(modifier) {
        BalanceHeader(
            count = state.balance.toString(),
            label = pluralStringResource(R.plurals.crickets_balance_label, state.balance),
            modifier = Modifier.padding(top = sizes.sheetBadgeTop, start = margin, end = margin),
        )
        val available = state.video == VideoState.AVAILABLE
        if (available) {
            Text(
                stringResource(R.string.crickets_sheet_body, state.squintCost),
                style = ChameleonTheme.type.body,
                color = ChameleonColors.Ink,
                modifier = Modifier.padding(top = sizes.sheetBodyTop, start = margin, end = margin),
            )
        }
        VideoCard(
            title = stringResource(if (available) R.string.crickets_watch_title else R.string.crickets_no_video_title),
            value = if (available) stringResource(R.string.crickets_watch_value, state.videoReward) else null,
            button = when (state.video) {
                VideoState.NONE -> stringResource(R.string.crickets_watch_unavailable)
                else -> pluralStringResource(R.plurals.crickets_watch_left, state.videosLeft, state.videosLeft, state.dailyCap)
            },
            available = available,
            onWatch = onWatch,
            line = when (state.video) {
                VideoState.AVAILABLE -> null
                VideoState.NONE -> stringResource(R.string.crickets_no_video_line)
                VideoState.CAP -> pluralStringResource(R.plurals.crickets_cap_line, state.dailyCap, state.dailyCap)
            },
            modifier = Modifier.padding(top = sizes.sheetCardTop, start = ChameleonTheme.spacing.screenMarginCards, end = ChameleonTheme.spacing.screenMarginCards),
        )
        Text(
            stringResource(R.string.crickets_also_earn),
            style = ChameleonTheme.type.overline,
            color = ChameleonColors.Ink2,
            modifier = Modifier.padding(top = sizes.sheetEarnTop, start = margin, end = margin).semantics { heading() },
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(sizes.sheetEarnGap),
            modifier = Modifier.padding(top = sizes.sheetEarnGap, start = margin, end = margin),
        ) {
            EarnRow(pluralStringResource(R.plurals.crickets_earn_levels, state.levelsPerCricket, state.levelsPerCricket), stringResource(R.string.crickets_earn_value, state.levelsReward))
            EarnRow(stringResource(R.string.crickets_earn_hide), stringResource(R.string.crickets_earn_value, state.hideReward))
        }
    }
}

/** 22 body (below the handle), Speed: badge, name, the rule line, progress, Unlock and the video button. */
@Composable
fun LockedModeSheetContent(state: LockedModeUiState, onUnlock: () -> Unit, onWatch: () -> Unit, modifier: Modifier = Modifier, videoEnabled: Boolean = false) {
    val sizes = ChameleonTheme.sizes
    val margin = ChameleonTheme.spacing.screenMarginText
    val cards = ChameleonTheme.spacing.screenMarginCards
    SheetColumn(modifier) {
        SheetBadge(R.drawable.ic_bolt, ChameleonColors.LeafTint, ChameleonColors.Jungle, Modifier.padding(top = sizes.sheetArtTop, start = margin))
        Text(
            stringResource(R.string.mode_speed),
            style = ChameleonTheme.type.sheetTitle,
            color = ChameleonColors.Ink,
            modifier = Modifier.padding(top = sizes.sheetTitleTop, start = margin, end = margin).semantics { heading() },
        )
        Text(
            stringResource(R.string.locked_speed_body),
            style = ChameleonTheme.type.body,
            color = ChameleonColors.Ink,
            modifier = Modifier.padding(top = sizes.sheetTextTopGap, start = margin, end = margin),
        )
        UnlockProgress(
            have = pluralStringResource(R.plurals.locked_progress, state.price, state.shown, state.price),
            toGo = stringResource(R.string.locked_to_go, state.toGo),
            fraction = state.shown.toFloat() / state.price,
            modifier = Modifier.padding(top = sizes.unlockProgressTop, start = margin, end = margin),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(sizes.buttonGap),
            modifier = Modifier.padding(top = sizes.unlockButtonsTop, start = cards, end = cards),
        ) {
            ChameleonButton(
                text = stringResource(R.string.locked_unlock, state.price),
                onClick = onUnlock,
                style = ButtonStyle.Primary,
                enabled = state.canUnlock,
                icon = if (state.canUnlock) null else R.drawable.ic_lock,
                iconSize = sizes.unlockIcon,
                modifier = Modifier.fillMaxWidth(),
            )
            ChameleonButton(
                text = stringResource(R.string.locked_watch, state.videoReward),
                onClick = onWatch,
                style = ButtonStyle.Reward,
                enabled = videoEnabled,
                icon = R.drawable.ic_video,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SheetColumn(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
            .padding(bottom = ChameleonTheme.sizes.sheetBottom),
        content = content,
    )
}
