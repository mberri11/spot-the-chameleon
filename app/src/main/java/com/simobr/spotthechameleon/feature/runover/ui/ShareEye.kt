package com.simobr.spotthechameleon.feature.runover.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.ShareCard
import com.simobr.spotthechameleon.core.domain.content.SpeciesArt
import com.simobr.spotthechameleon.core.share.ImageSharer
import com.simobr.spotthechameleon.core.share.OffscreenCard
import com.simobr.spotthechameleon.core.share.shareIntent
import java.io.File
import com.simobr.spotthechameleon.core.share.writeSharePng as writePng

/** What the share card shows: the equipped chameleon, this run's eye (ΔE×100) and level reached. */
data class ShareRequest(val art: SpeciesArt, val eye: Float, val levelReached: Int)

/** The "my eye" card (1080 × 1920 px), composed offscreen into [layer]. */
@Composable
fun OffscreenShareCard(request: ShareRequest, layer: GraphicsLayer) {
    OffscreenCard(layer) { record -> EyeCard(request, record) }
}

@Composable
private fun EyeCard(request: ShareRequest, modifier: Modifier) {
    ShareCard(
        art = request.art,
        title = stringResource(R.string.share_card_title),
        eye = stringResource(R.string.run_over_eye_value, request.eye),
        reached = stringResource(R.string.share_card_reached, request.levelReached),
        appName = stringResource(R.string.app_name),
        store = stringResource(R.string.share_card_store),
        modifier = modifier,
    )
}

/** While [request] is set: the card + "My eye" text to the Sharesheet, then [onDone]. */
@Composable
fun EyeSharer(request: ShareRequest?, onDone: () -> Unit) {
    val resources = LocalResources.current
    ImageSharer(request, SHARE_FILE, { resources.getString(R.string.run_over_share_text, it.eye) }, onDone) { r, record -> EyeCard(r, record) }
}

/** Writes the card as my-eye.png in [dir]; returns the file. */
fun writeSharePng(dir: File, card: ImageBitmap): File = writePng(dir, card, SHARE_FILE)

/** "Share my eye": the card image (when [card] is given) and the text with the Play link. */
fun shareEyeIntent(context: Context, eye: Float, card: Uri? = null): Intent =
    shareIntent(context.getString(R.string.run_over_share_text, eye), card)

private const val SHARE_FILE = "my-eye.png"
