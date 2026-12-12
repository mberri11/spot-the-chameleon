package com.simobr.spotthechameleon.feature.fieldguide

import android.app.Application
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonNavigationBar
import com.simobr.spotthechameleon.core.designsystem.component.NavItem
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.domain.TestContent
import com.simobr.spotthechameleon.core.domain.content.art
import com.simobr.spotthechameleon.core.domain.fieldguide.FieldGuide
import com.simobr.spotthechameleon.core.domain.fieldguide.GuideTab
import com.simobr.spotthechameleon.feature.fieldguide.state.FieldGuideUiState
import com.simobr.spotthechameleon.feature.fieldguide.state.SpeciesDetailUiState
import com.simobr.spotthechameleon.feature.fieldguide.ui.FieldGuideScreen
import com.simobr.spotthechameleon.feature.fieldguide.ui.SpeciesDetailScreen
import org.junit.Rule
import com.simobr.spotthechameleon.FrameVariant
import org.junit.rules.RuleChain
import org.robolectric.ParameterizedRobolectricTestRunner
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Roborazzi, one image per design frame (file name = frame name), 360 × 800 dp at 3×. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class FieldGuideFramesTest(private val variant: FrameVariant) {

    private val compose = createComposeRule()

    @get:Rule
    val rules: RuleChain = variant.around(compose)

    private val entries = TestContent.species.species

    /** Frame 19: six Hunt species and Brookesia micra found, Panther equipped, Hunt tab. */
    private val found = setOf("veiled", "panther", "jacksons", "carpet", "flap_necked", "parsons", "brookesia_micra")

    @Test
    fun frame19() {
        val state = FieldGuideUiState(
            found = 7,
            total = entries.size,
            tab = GuideTab.HUNT,
            huntFound = FieldGuide.foundIn(entries, found, GuideTab.HUNT),
            huntSlots = FieldGuide.slotsIn(entries, GuideTab.HUNT),
            hideFound = FieldGuide.foundIn(entries, found, GuideTab.HIDE),
            hideSlots = FieldGuide.slotsIn(entries, GuideTab.HIDE),
            huntCells = FieldGuide.cells(entries, found, "panther", hides = 3, GuideTab.HUNT),
            hideCells = FieldGuide.cells(entries, found, "panther", hides = 3, GuideTab.HIDE),
        )
        compose.setContent {
            ChameleonTheme(reduceMotion = false) {
                FieldGuideScreen(state, {}, {}, SnackbarHostState()) {
                    ChameleonNavigationBar(
                        items = listOf(
                            NavItem(R.drawable.ic_leaf, stringResource(R.string.nav_hunt)),
                            NavItem(R.drawable.ic_book, stringResource(R.string.nav_field_guide), stringResource(R.string.nav_field_guide_short)),
                            NavItem(R.drawable.ic_settings, stringResource(R.string.nav_settings)),
                        ),
                        selectedIndex = 1,
                        onSelect = {},
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage(variant.path("19_field-guide-collection"))
    }

    /** Frame 20: Panther, found at level 6, equipped. */
    @Test
    fun frame20() {
        val p = entries.first { it.id == "panther" }
        val state = SpeciesDetailUiState(
            id = p.id,
            name = p.name.orEmpty(),
            latin = p.latin.orEmpty(),
            range = p.range.orEmpty(),
            size = p.size.orEmpty(),
            art = requireNotNull(p.art()),
            byHides = false,
            at = p.unlock.at,
            equipped = true,
        )
        compose.setContent { ChameleonTheme(reduceMotion = false) { SpeciesDetailScreen(state, {}, {}) } }
        compose.onRoot().captureRoboImage(variant.path("20_species-detail-equipped"))
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants(): List<Array<Any>> = FrameVariant.all()
    }
}
