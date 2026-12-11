package com.simobr.spotthechameleon.navigation

import android.app.Application
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Caption 23 Brightness boost: window brightness 1.0 while a board is shown with the setting on; restored after. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class BoardBrightnessTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val brightness get() = compose.activity.window.attributes.screenBrightness

    @Test
    fun fullWhileOnRestoredWhenOffOrGone() {
        var on by mutableStateOf(false)
        var shown by mutableStateOf(true)
        compose.setContent { if (shown) WindowBrightnessBoost(on) }
        compose.waitForIdle()
        assertEquals(NONE, brightness)
        on = true
        compose.waitForIdle()
        assertEquals(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL, brightness)
        on = false
        compose.waitForIdle()
        assertEquals(NONE, brightness)
        on = true
        compose.waitForIdle()
        shown = false // the board screen leaves
        compose.waitForIdle()
        assertEquals(NONE, brightness)
    }

    private companion object {
        const val NONE = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    }
}
