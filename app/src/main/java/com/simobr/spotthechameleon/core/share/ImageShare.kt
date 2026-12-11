package com.simobr.spotthechameleon.core.share

import android.content.ClipData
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The share pipeline (P07, used by 13/14 and 18): a card composed offscreen at density 3 and font
 * scale 1, recorded into a GraphicsLayer (never drawn on screen), written as a PNG to
 * cacheDir/share/, and sent to the Sharesheet with a text through the FileProvider. No storage
 * permission.
 */

/** Composes [card] offscreen; [card] must apply the given modifier first (it records into [layer]). */
@Composable
fun OffscreenCard(layer: GraphicsLayer, card: @Composable (record: Modifier) -> Unit) {
    Box(Modifier.size(0.dp).wrapContentSize(Alignment.TopStart, unbounded = true)) {
        CompositionLocalProvider(LocalDensity provides Density(CARD_DENSITY, 1f)) {
            card(Modifier.drawWithContent { layer.record { this@drawWithContent.drawContent() } })
        }
    }
}

/**
 * While [request] is set: render [card] offscreen, write it as [fileName], open the Sharesheet
 * with the image and [text], then [onDone].
 */
@Composable
fun <T : Any> ImageSharer(
    request: T?,
    fileName: String,
    text: (T) -> String,
    onDone: () -> Unit,
    card: @Composable (T, record: Modifier) -> Unit,
) {
    if (request == null) return
    val context = LocalContext.current
    val done by rememberUpdatedState(onDone)
    val layer = rememberGraphicsLayer()
    OffscreenCard(layer) { record -> card(request, record) }
    LaunchedEffect(request) {
        // The record happens in the draw pass: wait until the layer holds the card.
        while (layer.size == IntSize.Zero) withFrameNanos { }
        val bitmap = withContext(Dispatchers.Main) { layer.toImageBitmap() }
        val png = withContext(Dispatchers.IO) { writeSharePng(File(context.cacheDir, SHARE_DIR), bitmap, fileName) }
        val uri = FileProvider.getUriForFile(context, context.packageName + AUTHORITY_SUFFIX, png)
        context.startActivity(Intent.createChooser(shareIntent(text(request), uri), null))
        done()
    }
}

/** Writes [card] as [fileName] in [dir] (made if missing); returns the file. */
fun writeSharePng(dir: File, card: ImageBitmap, fileName: String): File {
    dir.mkdirs()
    val file = File(dir, fileName)
    file.outputStream().use { card.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    return file
}

/** ACTION_SEND with [text] and, when given, the [card] image readable by the receiver. */
fun shareIntent(text: String, card: Uri? = null): Intent = Intent(Intent.ACTION_SEND).apply {
    putExtra(Intent.EXTRA_TEXT, text)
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
private const val AUTHORITY_SUFFIX = ".share"
private const val PNG_QUALITY = 100
