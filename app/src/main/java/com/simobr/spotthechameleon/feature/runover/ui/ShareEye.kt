package com.simobr.spotthechameleon.feature.runover.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.withFrameNanos
import androidx.core.content.FileProvider
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.ShareCard
import com.simobr.spotthechameleon.core.domain.content.SpeciesArt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** What the share card shows: the equipped chameleon, this run's eye (ΔE×100) and level reached. */
data class ShareRequest(val art: SpeciesArt, val eye: Float, val levelReached: Int)

/**
 * The share card composed offscreen at exactly 1080 × 1920 px (density 3, font scale 1) and
 * recorded into [layer]; it is never drawn on screen.
 */
@Composable
fun OffscreenShareCard(request: ShareRequest, layer: GraphicsLayer) {
    Box(Modifier.size(0.dp).wrapContentSize(Alignment.TopStart, unbounded = true)) {
        CompositionLocalProvider(LocalDensity provides Density(CARD_DENSITY, 1f)) {
            ShareCard(
                art = request.art,
                title = stringResource(R.string.share_card_title),
                eye = stringResource(R.string.run_over_eye_value, request.eye),
                reached = stringResource(R.string.share_card_reached, request.levelReached),
                appName = stringResource(R.string.app_name),
                store = stringResource(R.string.share_card_store),
                modifier = Modifier.drawWithContent { layer.record { this@drawWithContent.drawContent() } },
            )
        }
    }
}

/**
 * While [request] is set: render the card offscreen, write it to cacheDir/share/, open the
 * Sharesheet (image + text) through the FileProvider, then [onDone]. No storage permission.
 */
@Composable
fun EyeSharer(request: ShareRequest?, onDone: () -> Unit) {
    if (request == null) return
    val context = LocalContext.current
    val done by rememberUpdatedState(onDone)
    val layer = rememberGraphicsLayer()
    OffscreenShareCard(request, layer)
    LaunchedEffect(request) {
        // The record happens in the draw pass: wait until the layer holds the card.
        while (layer.size == IntSize.Zero) withFrameNanos { }
        val png = withContext(Dispatchers.IO) { writeSharePng(File(context.cacheDir, SHARE_DIR), layer.toImageBitmapOnMain()) }
        val uri = FileProvider.getUriForFile(context, context.packageName + AUTHORITY_SUFFIX, png)
        context.startActivity(Intent.createChooser(shareEyeIntent(context, request.eye, uri), null))
        done()
    }
}

private suspend fun GraphicsLayer.toImageBitmapOnMain(): ImageBitmap = withContext(Dispatchers.Main) { toImageBitmap() }

/** Writes the card as [SHARE_FILE] in [dir] (made if missing); returns the file. */
fun writeSharePng(dir: File, card: ImageBitmap): File {
    dir.mkdirs()
    val file = File(dir, SHARE_FILE)
    file.outputStream().use { card.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    return file
}

/** "Share my eye": the card image (when [card] is given) and the text with the Play link. */
fun shareEyeIntent(context: Context, eye: Float, card: Uri? = null): Intent = Intent(Intent.ACTION_SEND).apply {
    putExtra(Intent.EXTRA_TEXT, context.getString(R.string.run_over_share_text, eye))
    if (card == null) {
        type = "text/plain"
    } else {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, card)
        clipData = ClipData.newRawUri(null, card) // lets the Sharesheet preview read it
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

private const val CARD_DENSITY = 3f
private const val SHARE_DIR = "share"
private const val SHARE_FILE = "my-eye.png"
private const val AUTHORITY_SUFFIX = ".share"
private const val PNG_QUALITY = 100
