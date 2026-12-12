package com.simobr.spotthechameleon.feature.fieldguide

import android.app.Application
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.simobr.spotthechameleon.FrameVariant
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonNavigationBar
import com.simobr.spotthechameleon.core.designsystem.component.NavItem
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.domain.TestContent
import com.simobr.spotthechameleon.core.domain.content.art
import com.simobr.spotthechameleon.core.domain.fieldguide.FieldGuide
import com.simobr.spotthechameleon.core.domain.fieldguide.GuideTab
import com.simobr.spotthechameleon.core.domain.fieldguide.SpeciesUnlocks
import com.simobr.spotthechameleon.feature.fieldguide.state.FieldGuideUiState
import com.simobr.spotthechameleon.feature.fieldguide.state.SpeciesDetailUiState
import com.simobr.spotthechameleon.feature.fieldguide.ui.FieldGuideScreen
import com.simobr.spotthechameleon.feature.fieldguide.ui.SpeciesDetailScreen
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Species batch 2 (content version 3), states with no design frame: 19 with all 24 found (a debug
 * state: both tabs) and 20 for one species per remaining pattern (rosette_nosed speckle, lesser
 * spots, tarzan none). Files are species_<frame>_<state>.png, so design_compare never takes them
 * for the frame itself; it lists them under "Extra shots" in REPORT.md.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class SpeciesBatchShotsTest(private val variant: FrameVariant) {

    private val compose = createComposeRule()

    @get:Rule
    val rules: RuleChain = variant.around(compose)

    private val entries = TestContent.species.species
    private val all = entries.map { it.id }.toSet()

    @Test
    fun guideAllFoundHunt() = guide(GuideTab.HUNT, "species_19_all-found-hunt")

    @Test
    fun guideAllFoundHide() = guide(GuideTab.HIDE, "species_19_all-found-hide")

    @Test
    fun detailRosetteNosed() = detail("rosette_nosed")

    @Test
    fun detailLesser() = detail("lesser")

    @Test
    fun detailTarzan() = detail("tarzan")

    private fun guide(tab: GuideTab, file: String) {
        val state = FieldGuideUiState(
            found = FieldGuide.foundTotal(entries, all),
            total = entries.size,
            tab = tab,
            huntFound = FieldGuide.foundIn(entries, all, GuideTab.HUNT),
            huntSlots = FieldGuide.slotsIn(entries, GuideTab.HUNT),
            hideFound = FieldGuide.foundIn(entries, all, GuideTab.HIDE),
            hideSlots = FieldGuide.slotsIn(entries, GuideTab.HIDE),
            huntCells = FieldGuide.cells(entries, all, "panther", hides = HIDES, GuideTab.HUNT),
            hideCells = FieldGuide.cells(entries, all, "panther", hides = HIDES, GuideTab.HIDE),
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
        compose.onRoot().captureRoboImage(variant.path(file))
    }

    private fun detail(id: String) {
        val e = entries.first { it.id == id }
        val state = SpeciesDetailUiState(
            id = e.id,
            name = e.name,
            latin = e.latin,
            range = e.range,
            size = e.size,
            art = e.art(),
            byHides = e.unlock.by == SpeciesUnlocks.BY_HIDE,
            at = e.unlock.at,
            equipped = false,
        )
        compose.setContent { ChameleonTheme(reduceMotion = false) { SpeciesDetailScreen(state, {}, {}) } }
        compose.onRoot().captureRoboImage(variant.path("species_20_$id"))
    }

    companion object {
        /** Past the last hide slot (36), so every hide cell reads as found. */
        const val HIDES = 40

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants(): List<Array<Any>> = FrameVariant.all()
    }
}
