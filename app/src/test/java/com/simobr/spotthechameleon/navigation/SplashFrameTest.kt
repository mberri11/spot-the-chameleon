package com.simobr.spotthechameleon.navigation

import android.app.Application
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import org.junit.Rule
import com.simobr.spotthechameleon.FrameVariant
import org.junit.rules.RuleChain
import org.robolectric.ParameterizedRobolectricTestRunner
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 00 is the system SplashScreen window, which a JVM test cannot capture. This draws what
 * Theme.Chameleon.Starting asks the system for: Jungle background, the launcher foreground in a
 * 288 dp splash box inset to 240 dp (res/drawable/splash_icon.xml), centred.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class SplashFrameTest(private val variant: FrameVariant) {

    private val compose = createComposeRule()

    @get:Rule
    val rules: RuleChain = variant.around(compose)

    @Test
    fun frame00() {
        compose.setContent {
            Box(Modifier.fillMaxSize().background(ChameleonColors.Jungle), contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, modifier = Modifier.size(SPLASH_ICON))
            }
        }
        compose.onRoot().captureRoboImage(variant.path("00_icon-splash-launch"))
    }


    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants(): List<Array<Any>> = FrameVariant.all()
        /** 288 dp system box − 2 × 24 dp inset. */
        val SPLASH_ICON = 240.dp
    }
}
