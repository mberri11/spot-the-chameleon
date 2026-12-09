package com.simobr.spotthechameleon.core.designsystem.catalog

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.BoardMode
import com.simobr.spotthechameleon.core.designsystem.component.BoardState
import com.simobr.spotthechameleon.core.designsystem.component.ButtonStyle
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonArt
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonButton
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonIcon
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonPattern
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonTextButton
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonToast
import com.simobr.spotthechameleon.core.designsystem.component.CricketsChip
import com.simobr.spotthechameleon.core.designsystem.component.Habitat
import com.simobr.spotthechameleon.core.designsystem.component.HeroButton
import com.simobr.spotthechameleon.core.designsystem.component.LivesRow
import com.simobr.spotthechameleon.core.designsystem.component.ModeChip
import com.simobr.spotthechameleon.core.designsystem.component.ModeChipState
import com.simobr.spotthechameleon.core.designsystem.component.TileBoard
import com.simobr.spotthechameleon.core.designsystem.component.TimerBar
import com.simobr.spotthechameleon.core.designsystem.component.ToastTone
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme

/** Tag of the sheet's root, captured by ComponentsSheetTest. */
const val COMPONENTS_SHEET_TAG = "components_sheet"

/** Board sample values from the Components board (design source). Debug only. */
private object Sample {
    // LOGIC L4 rows (CatalogSamples.boards): 1 = "01, 02" (onb), 2 = "06" (l4), 5 = "12" (squint), 7 = "11" (timer).
    const val ONB = 1
    const val L4 = 2
    const val SQUINT = 5
    const val TIMER = 7
    const val N = 3
    const val ONB_ODD = 7
    const val L4_ODD = 2
    const val BARK_ODD = 5
    const val BLOSSOM_ODD = 1
    const val WRONG_INDEX = 0

    /** The design mock's Squint pick on the onb board ((i·37 + 11) mod 97, first half), not game logic. */
    val SQUINTED = setOf(0, 3, 5, 8)
    const val LIVES = 2
    const val LIVES_MAX = 3
    const val TIMER_FRACTION = 0.65f
    const val TIMER_LOW_FRACTION = 0.22f
    const val CRICKETS = 14

    /** Board samples are 170 dp (tile states) and 112 dp (habitats), gap 4; template art 110 dp wide. */
    val TILE_STATES_SIZE = 170.dp
    val HABITAT_SIZE = 112.dp
    val SAMPLE_GAP = 4.dp
    val ART_WIDTH = 110.dp
    val LAUNCHER_SIZE = 108.dp
    val SPLASH_SIZE = 96.dp
    val ICON_CELL = 96.dp
    const val EQUIPPED = "panther"
}

/** UI icon set, in the order of the Icons board. */
private val UI_ICONS = intArrayOf(
    R.drawable.ic_close, R.drawable.ic_back, R.drawable.ic_forward, R.drawable.ic_chevron, R.drawable.ic_pause,
    R.drawable.ic_play, R.drawable.ic_heart, R.drawable.ic_timer, R.drawable.ic_cricket, R.drawable.ic_eye,
    R.drawable.ic_squint, R.drawable.ic_lock, R.drawable.ic_settings, R.drawable.ic_book, R.drawable.ic_leaf,
    R.drawable.ic_share, R.drawable.ic_calendar, R.drawable.ic_bolt, R.drawable.ic_palette, R.drawable.ic_sound,
    R.drawable.ic_haptics, R.drawable.ic_brightness, R.drawable.ic_contrast, R.drawable.ic_info, R.drawable.ic_shield,
    R.drawable.ic_video, R.drawable.ic_no_video, R.drawable.ic_check, R.drawable.ic_replay, R.drawable.ic_star,
    R.drawable.ic_trash, R.drawable.ic_external, R.drawable.ic_plus, R.drawable.ic_globe, R.drawable.ic_ruler,
    R.drawable.ic_widget,
)

private fun board(index: Int, odd: Int, habitat: Habitat, mode: BoardMode = BoardMode.Idle) = BoardState(
    n = Sample.N,
    base = CatalogSamples.boards[index].first,
    odd = CatalogSamples.boards[index].second,
    oddIndex = odd,
    habitat = habitat,
    mode = mode,
    wrongIndex = if (mode == BoardMode.Wrong) Sample.WRONG_INDEX else null,
    squinted = if (mode == BoardMode.Squint) Sample.SQUINTED else emptySet(),
)

/** Every component state on the Components board, plus the icon set and launcher layers. */
@Composable
fun ComponentsCatalog(modifier: Modifier = Modifier) {
    val spacing = ChameleonTheme.spacing
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.s16),
        modifier = modifier
            .testTag(COMPONENTS_SHEET_TAG)
            .background(ChameleonColors.Surface)
            .padding(spacing.screenMarginCards),
    ) {
        Buttons()
        TileStates()
        HudParts()
        Habitats()
        Template()
        Icons()
        Launcher()
    }
}

@Composable
private fun Section(@StringRes title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s12),
        modifier = Modifier
            .fillMaxWidth()
            .clip(ChameleonTheme.shapes.lg)
            .background(ChameleonColors.Card)
            .padding(ChameleonTheme.spacing.s16),
        content = {
            Text(stringResource(title), style = ChameleonTheme.type.caption, color = ChameleonColors.Jungle)
            content()
        },
    )
}

@Composable
private fun Labelled(@StringRes label: Int, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s4)) {
        Text(stringResource(label), style = ChameleonTheme.type.caption, color = ChameleonColors.Ink2)
        content()
    }
}

@Composable
private fun Buttons() = Section(R.string.cat_buttons) {
    val full = Modifier.fillMaxWidth()
    val hunt = stringResource(R.string.cat_hunt_again)
    Labelled(R.string.cat_primary) { ChameleonButton(hunt, {}, full) }
    Labelled(R.string.cat_pressed) { ChameleonButton(hunt, {}, full, forcePressed = true) }
    Labelled(R.string.cat_focused) { ChameleonButton(hunt, {}, full, forceFocused = true) }
    Labelled(R.string.cat_reward) { ChameleonButton(stringResource(R.string.cat_watch_video), {}, full, ButtonStyle.Reward) }
    Labelled(R.string.cat_outline) { ChameleonButton(stringResource(R.string.cat_later), {}, full, ButtonStyle.Outline) }
    Labelled(R.string.cat_tonal) { ChameleonButton(stringResource(R.string.cat_equipped), {}, full, ButtonStyle.Tonal) }
    Labelled(R.string.cat_disabled) { ChameleonButton(stringResource(R.string.cat_unlock_for_40), {}, full, enabled = false) }
    Labelled(R.string.cat_text) { ChameleonTextButton(stringResource(R.string.cat_home), {}, full) }
    Labelled(R.string.cat_with_icon) {
        Column(verticalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s8)) {
            ChameleonButton(stringResource(R.string.cat_second_chance), {}, full, ButtonStyle.Reward, icon = R.drawable.ic_video)
            ChameleonButton(hunt, {}, full, icon = R.drawable.ic_replay)
        }
    }
    Labelled(R.string.cat_hero) {
        Column(verticalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s8)) {
            HeroButton(stringResource(R.string.cat_start_hunting), {}, full, icon = R.drawable.ic_play)
            HeroButton(stringResource(R.string.cat_start_hunting), {}, full, icon = R.drawable.ic_play, forcePressed = true)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TileStates() = Section(R.string.cat_tile_states) {
    val equipped = CatalogSamples.species.getValue(Sample.EQUIPPED)
    val size = Modifier.size(Sample.TILE_STATES_SIZE)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s16),
        verticalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s24),
    ) {
        Labelled(R.string.cat_idle) {
            TileBoard(board(Sample.ONB, Sample.ONB_ODD, Habitat.Leaf), size, Sample.SAMPLE_GAP, onTileClick = {})
        }
        Labelled(R.string.cat_found) {
            TileBoard(board(Sample.ONB, Sample.ONB_ODD, Habitat.Leaf, BoardMode.Found), size, Sample.SAMPLE_GAP, equipped)
        }
        Labelled(R.string.cat_wrong) {
            TileBoard(board(Sample.ONB, Sample.ONB_ODD, Habitat.Leaf, BoardMode.Wrong), size, Sample.SAMPLE_GAP)
        }
        Labelled(R.string.cat_squinted) {
            TileBoard(board(Sample.ONB, Sample.ONB_ODD, Habitat.Leaf, BoardMode.Squint), size, Sample.SAMPLE_GAP)
        }
    }
}

@Composable
private fun HudParts() = Section(R.string.cat_hud) {
    val full = Modifier.fillMaxWidth()
    Labelled(R.string.cat_lives) { LivesRow(Sample.LIVES, Sample.LIVES_MAX) }
    Labelled(R.string.cat_timer) { TimerBar(Sample.TIMER_FRACTION, low = false, modifier = full) }
    Labelled(R.string.cat_timer_low) { TimerBar(Sample.TIMER_LOW_FRACTION, low = true, modifier = full) }
    Labelled(R.string.cat_crickets) { CricketsChip(Sample.CRICKETS, onClick = {}) }
    Labelled(R.string.cat_toast) {
        Column(verticalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s8)) {
            ChameleonToast(stringResource(R.string.cat_found_in), ToastTone.Success)
            ChameleonToast(stringResource(R.string.cat_not_that_one), ToastTone.Error)
        }
    }
    Labelled(R.string.cat_chips) {
        Row(horizontalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s8)) {
            ModeChip(stringResource(R.string.cat_hunt), ModeChipState.Selected, {})
            ModeChip(stringResource(R.string.cat_speed_40), ModeChipState.Locked, {})
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Habitats() = Section(R.string.cat_habitats) {
    val size = Modifier.size(Sample.HABITAT_SIZE)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s12),
        verticalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s12),
    ) {
        Labelled(R.string.cat_leaf) { TileBoard(board(Sample.L4, Sample.L4_ODD, Habitat.Leaf), size, Sample.SAMPLE_GAP) }
        Labelled(R.string.cat_bark) { TileBoard(board(Sample.SQUINT, Sample.BARK_ODD, Habitat.Bark), size, Sample.SAMPLE_GAP) }
        Labelled(R.string.cat_blossom) {
            TileBoard(board(Sample.TIMER, Sample.BLOSSOM_ODD, Habitat.Blossom), size, Sample.SAMPLE_GAP)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Template() = Section(R.string.cat_template) {
    val sp = CatalogSamples.species
    val art = Modifier.width(Sample.ART_WIDTH)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s16),
        verticalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s12),
    ) {
        Labelled(R.string.cat_bands) { ChameleonArt(sp.getValue("panther"), ChameleonPattern.Bands, null, art) }
        Labelled(R.string.cat_spots) { ChameleonArt(sp.getValue("carpet"), ChameleonPattern.Spots, null, art) }
        Labelled(R.string.cat_speckle) { ChameleonArt(sp.getValue("brookesia_micra"), ChameleonPattern.Speckle, null, art) }
        Labelled(R.string.cat_silhouette) {
            ChameleonArt(sp.getValue("veiled"), ChameleonPattern.Bands, null, art, silhouette = true)
        }
        Labelled(R.string.cat_none) { ChameleonArt(sp.getValue("jacksons"), ChameleonPattern.None, null, art) }
        Labelled(R.string.cat_bands) { ChameleonArt(sp.getValue("veiled"), ChameleonPattern.Bands, null, art) }
        Labelled(R.string.cat_tongue) { ChameleonArt(sp.getValue("panther"), ChameleonPattern.Bands, null, art, tongue = true) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Icons() = Section(R.string.cat_icons) {
    val resources = LocalResources.current
    FlowRow(verticalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s12)) {
        UI_ICONS.forEach { id ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s4),
                modifier = Modifier.width(Sample.ICON_CELL),
            ) {
                ChameleonIcon(id, contentDescription = null)
                Text(resources.getResourceEntryName(id), style = ChameleonTheme.type.caption, color = ChameleonColors.Ink2)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Launcher() = Section(R.string.cat_launcher) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s12),
        verticalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s12),
    ) {
        Labelled(R.string.cat_foreground) { Layers(R.drawable.ic_launcher_background, R.drawable.ic_launcher_foreground) }
        Labelled(R.string.cat_background) { Layers(R.drawable.ic_launcher_background, null) }
        Labelled(R.string.cat_monochrome) { Layers(null, R.drawable.ic_launcher_monochrome) }
        Labelled(R.string.cat_splash) {
            Image(painterResource(R.drawable.art_splash_mark), null, Modifier.size(Sample.SPLASH_SIZE))
        }
    }
}

@Composable
private fun Layers(@DrawableRes back: Int?, @DrawableRes front: Int?) {
    Box(Modifier.size(Sample.LAUNCHER_SIZE).clip(ChameleonTheme.shapes.lg).background(ChameleonColors.PlayPanel)) {
        if (back != null) Image(painterResource(back), null, Modifier.size(Sample.LAUNCHER_SIZE))
        if (front != null) Image(painterResource(front), null, Modifier.size(Sample.LAUNCHER_SIZE))
    }
}
