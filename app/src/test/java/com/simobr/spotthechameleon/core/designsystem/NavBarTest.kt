package com.simobr.spotthechameleon.core.designsystem

import android.app.Application
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonNavigationBar
import com.simobr.spotthechameleon.core.designsystem.component.NavItem
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Specs 05 / 19 / 23: the nav bar is 88 dp as drawn (no system inset under Robolectric). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class NavBarTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun eightyEightDpAndSelectedTab() {
        compose.setContent {
            ChameleonTheme(reduceMotion = true) {
                ChameleonNavigationBar(
                    items = listOf(NavItem(R.drawable.ic_leaf, "Hunt"), NavItem(R.drawable.ic_book, "Field Guide"), NavItem(R.drawable.ic_settings, "Settings")),
                    selectedIndex = 2,
                    onSelect = {},
                    modifier = Modifier.testTag("bar"),
                )
            }
        }
        compose.onNodeWithTag("bar").assertHeightIsEqualTo(88.dp)
        compose.onNodeWithText("Settings", useUnmergedTree = true).assertExists()
    }
}
