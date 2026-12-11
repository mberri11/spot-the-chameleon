package com.simobr.spotthechameleon.feature.hide.ui

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.HideShareCard
import com.simobr.spotthechameleon.core.domain.hide.HideRules
import com.simobr.spotthechameleon.core.share.ImageSharer
import com.simobr.spotthechameleon.core.share.OffscreenCard
import com.simobr.spotthechameleon.core.share.writeSharePng
import java.io.File

/** What the Hide share (18) carries: Day, the boards played (true = found), the score and the streak. */
data class HideShareRequest(val day: Int, val results: List<Boolean>, val found: Int, val total: Int, val streak: Int)

/** The Hide card (1080 × 1920 px), composed offscreen into [layer]. */
@Composable
fun OffscreenHideCard(request: HideShareRequest, layer: GraphicsLayer) {
    OffscreenCard(layer) { record -> HideCard(request, record) }
}

@Composable
private fun HideCard(request: HideShareRequest, modifier: Modifier) {
    HideShareCard(
        title = stringResource(R.string.hide_card_share_title),
        overline = stringResource(R.string.hide_card_share_overline, request.day),
        score = stringResource(R.string.hide_score, request.found),
        of = stringResource(R.string.hide_score_of, request.total),
        results = request.results,
        total = request.total,
        squaresDescription = pluralStringResource(R.plurals.hide_squares, request.found, request.found, request.total),
        streak = pluralStringResource(R.plurals.hide_card_streak, request.streak, request.streak),
        appName = stringResource(R.string.app_name),
        store = stringResource(R.string.share_card_store),
        modifier = modifier,
    )
}

/** While [request] is set: the Hide card + the caption-18 text to the Sharesheet, then [onDone]. */
@Composable
fun HideSharer(request: HideShareRequest?, onDone: () -> Unit) {
    val resources = LocalResources.current
    ImageSharer(request, SHARE_FILE, { hideShareText(resources, it) }, onDone) { r, record -> HideCard(r, record) }
}

/** Caption 18: "Spot the Chameleon · Day 41 · 17/20" + one line of 20 squares (🟩 found / ⬜ missed) + Play link. */
fun hideShareText(resources: Resources, request: HideShareRequest): String = resources.getString(
    R.string.hide_share_text,
    request.day,
    request.found,
    request.total,
    HideRules.squares(request.results, resources.getString(R.string.hide_share_found), resources.getString(R.string.hide_share_missed)),
)

/** Writes the Hide card as today-s-hide.png in [dir]; returns the file. */
fun writeHidePng(dir: File, card: ImageBitmap): File = writeSharePng(dir, card, SHARE_FILE)

private const val SHARE_FILE = "today-s-hide.png"
