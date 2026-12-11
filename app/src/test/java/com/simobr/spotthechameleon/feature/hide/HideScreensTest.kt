package com.simobr.spotthechameleon.feature.hide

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
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.domain.TestContent
import com.simobr.spotthechameleon.core.domain.fieldguide.newSpecies
import com.simobr.spotthechameleon.core.share.shareIntent
import com.simobr.spotthechameleon.feature.hide.ui.HideIntroScreen
import com.simobr.spotthechameleon.feature.hide.ui.HideResultActions
import com.simobr.spotthechameleon.feature.hide.ui.HideResultScreen
import com.simobr.spotthechameleon.feature.hide.ui.HideShareRequest
import com.simobr.spotthechameleon.feature.hide.ui.OffscreenHideCard
import com.simobr.spotthechameleon.feature.hide.ui.hideShareText
import com.simobr.spotthechameleon.feature.hide.ui.writeHidePng
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 16 / 18 behaviour (copy, the sheet after the squares, ready vs countdown) and the Hide share. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class HideScreensTest {

    @get:Rule
    val compose = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun introShowsTheFrameCopyAndStartTaps() {
        var started = 0
        compose.setContent { ChameleonTheme { HideIntroScreen(HideSamples.frame16, onBack = {}, onStart = { started += 1 }) } }
        compose.onNodeWithText("DAY 41 · SUNDAY 29 NOVEMBER").assertExists()
        compose.onNodeWithText("Same 20 boards for everyone today.").assertExists()
        compose.onNodeWithText("12 seconds each, one tap per board").assertExists()
        compose.onNodeWithText("+10 crickets for finishing, one try a day").assertExists()
        compose.onNodeWithText("Streak: 5 days").assertExists()
        compose.onNodeWithText("START TODAY’S HIDE").performClick()
        assertEquals(1, started)
    }

    @Test
    fun resultCopyAndTheSheetOnlyAfterTheSquaresHaveFilled() {
        var intro = 0
        val actions = HideResultActions({}, {}, {}, { intro += 1 }, {}, {})
        compose.mainClock.autoAdvance = false
        compose.setContent { ChameleonTheme(reduceMotion = false) { HideResultScreen(HideSamples.frame18, actions) } }
        compose.mainClock.advanceTimeBy(500)
        assertEquals(0, intro) // 19 × 30 ms + 200 ms = 770 ms
        compose.mainClock.advanceTimeBy(500)
        assertEquals(1, intro)
        compose.onNodeWithText("Missed boards 15, 18 and 20").assertExists()
        compose.onNodeWithText("Next hide in 6 h 12 min").assertExists()
        compose.onNodeWithText("6 days").assertExists()
        compose.onNodeWithText("+10").assertExists()
        compose.onNodeWithContentDescription("17 of 20 boards found").assertExists()
    }

    @Test
    fun sheet15OverTheResultForTheThirdHide() {
        val micra = requireNotNull(TestContent.species.newSpecies("brookesia_micra"))
        compose.setContent { ChameleonTheme(reduceMotion = true) { HideResultScreen(HideSamples.frame18.copy(sheet = micra), HideSamples.noop) } }
        compose.waitForIdle()
        compose.onNodeWithText("Found for finishing 3 Today’s Hides. Equip it and it pops out of every tile you find.").assertExists()
    }

    @Test
    fun anEarlierDaysHideSaysTodaysIsReadyAndALeftHideListsEveryBoardNotFound() {
        val left = HideSamples.frame18.copy(
            results = listOf(true, true, false),
            found = 2,
            missed = listOf(3) + (4..20).toList(),
            nextHideMinutes = null,
        )
        compose.setContent { ChameleonTheme(reduceMotion = true) { HideResultScreen(left, HideSamples.noop) } }
        compose.onNodeWithText("Today’s Hide is ready").assertExists()
        compose.onNodeWithText("Missed boards 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19 and 20").assertExists()
    }

    @Test
    fun hideCardIs1080x1920AndWrittenForReview() {
        lateinit var layer: GraphicsLayer
        val request = HideShareRequest(day = 41, results = HideSamples.frame18.results, found = 17, total = 20, streak = 6)
        compose.setContent {
            ChameleonTheme(reduceMotion = true) {
                layer = rememberGraphicsLayer()
                Box(Modifier.fillMaxSize()) { OffscreenHideCard(request, layer) }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureToImage() // runs the draw pass that records the offscreen card
        val bitmap = runBlocking { layer.toImageBitmap() }
        assertEquals(1080, bitmap.width)
        assertEquals(1920, bitmap.height)
        val png = writeHidePng(File("../build/share-card"), bitmap)
        assertTrue(png.length() > 0)
        println("hide share card: ${png.canonicalPath} ${png.length()} bytes")
    }

    @Test
    fun shareTextIsTheCaption18Line() {
        val request = HideShareRequest(day = 41, results = HideSamples.frame18.results, found = 17, total = 20, streak = 6)
        assertEquals(
            "Spot the Chameleon · Day 41 · 17/20\n" +
                "🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜🟩🟩⬜🟩⬜\n" +
                "https://play.google.com/store/apps/details?id=com.simobr.spotthechameleon",
            hideShareText(app.resources, request),
        )
        val uri = Uri.parse("content://com.simobr.spotthechameleon.share/share/today-s-hide.png")
        val intent = shareIntent(hideShareText(app.resources, request), uri)
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("image/png", intent.type)
    }
}
