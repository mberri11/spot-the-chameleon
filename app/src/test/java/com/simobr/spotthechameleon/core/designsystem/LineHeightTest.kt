package com.simobr.spotthechameleon.core.designsystem

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTypography
import com.simobr.spotthechameleon.core.designsystem.theme.TightLineHeight
import com.simobr.spotthechameleon.core.designsystem.theme.TokenLineHeight
import com.simobr.spotthechameleon.core.designsystem.theme.TypeFace
import com.simobr.spotthechameleon.core.designsystem.theme.isBelowNatural
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every style renders one line at its token line height ± 1 dp (font scale 1, window tall enough for all rows). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h2400dp-port-xxhdpi", application = Application::class)
class LineHeightTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val styles = ChameleonTypography().all()

    @Test
    fun everyStyleRendersAtItsTokenLineHeight() {
        composeRule.setContent {
            ChameleonTheme(reduceMotion = true) {
                Column {
                    styles.forEach { (name, style) ->
                        Text(SAMPLE, style = style, maxLines = 1, softWrap = false, modifier = Modifier.testTag(name))
                    }
                }
            }
        }
        // Bounds come back in dp; at font scale 1, 1 sp = 1 dp.
        assertEquals(1f, composeRule.density.fontScale)
        val report = styles.map { (name, style) ->
            val heightDp = composeRule.onNodeWithTag(name).getBoundsInRoot().let { it.bottom - it.top }.value
            Triple(name, style.lineHeight.value, heightDp)
        }
        report.forEach { (name, token, actual) -> println("LineHeight %-20s token %6.2f dp  rendered %6.2f dp".format(name, token, actual)) }
        val off = report.filter { (_, token, actual) -> kotlin.math.abs(actual - token) > TOLERANCE_DP }
        assertTrue("Off by more than $TOLERANCE_DP dp: $off", off.isEmpty())
    }

    @Test
    fun tightModeIsUsedOnlyBelowTheNaturalHeight() {
        styles.forEach { (name, style) ->
            val face = TypeFace.entries.first { it.family == style.fontFamily }
            val below = isBelowNatural(face, style.fontSize.value, style.lineHeight.value)
            val expected = if (below) TightLineHeight else TokenLineHeight
            println("Trim %-20s %s %5.1f/%5.1f below natural: %s".format(name, face, style.fontSize.value, style.lineHeight.value, below))
            assertEquals("$name ($face)", expected, style.lineHeightStyle)
        }
    }

    private companion object {
        const val SAMPLE = "Level 12"
        const val TOLERANCE_DP = 1f
    }
}
