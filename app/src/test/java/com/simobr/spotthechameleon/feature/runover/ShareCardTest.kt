package com.simobr.spotthechameleon.feature.runover

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.feature.runover.ui.OffscreenShareCard
import com.simobr.spotthechameleon.feature.runover.ui.ShareRequest
import com.simobr.spotthechameleon.feature.runover.ui.shareEyeIntent
import com.simobr.spotthechameleon.feature.runover.ui.writeSharePng
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The share card through the real path (offscreen GraphicsLayer → ImageBitmap → PNG), written to
 * build/share-card/ at the repo root for review. The test runs at a different screen density on
 * purpose: the card must still be 1080 × 1920.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-port-420dpi", application = Application::class)
class ShareCardTest {

    @get:Rule
    val compose = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun cardIs1080x1920AndWrittenForReview() {
        lateinit var layer: GraphicsLayer
        val request = ShareRequest(RunOverSamples.panther, eye = 2.6f, levelReached = 21)
        compose.setContent {
            ChameleonTheme(reduceMotion = true) {
                layer = rememberGraphicsLayer()
                Box(Modifier.fillMaxSize()) { OffscreenShareCard(request, layer) } // a screen to sit in
            }
        }
        compose.waitForIdle()
        // Robolectric runs no draw pass by itself (a phone does, every frame): draw the window once,
        // which runs the offscreen record. The card itself never reaches the screen.
        compose.onRoot().captureToImage()
        val bitmap = runBlocking { layer.toImageBitmap() }
        assertEquals(1080, bitmap.width)
        assertEquals(1920, bitmap.height)
        val png = writeSharePng(File("../build/share-card"), bitmap)
        assertTrue(png.length() > 0)
        println("share card: ${png.canonicalPath} ${png.length()} bytes")
    }

    @Test
    fun shareCarriesTheCardAndTheTextWithThePlayLink() {
        val uri = Uri.parse("content://com.simobr.spotthechameleon.share/share/my-eye.png")
        val intent = shareEyeIntent(app, 2.6f, uri)
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("image/png", intent.type)
        @Suppress("DEPRECATION")
        assertEquals(uri, intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals(
            "My eye: 2.6 in Spot the Chameleon\nhttps://play.google.com/store/apps/details?id=com.simobr.spotthechameleon",
            intent.getStringExtra(Intent.EXTRA_TEXT),
        )
    }
}
