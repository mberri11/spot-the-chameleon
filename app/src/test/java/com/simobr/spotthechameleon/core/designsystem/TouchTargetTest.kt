package com.simobr.spotthechameleon.core.designsystem

import android.app.Application
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.spotthechameleon.core.designsystem.catalog.ComponentsCatalog
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Every clickable component state on the components sheet has touch bounds ≥ 48 × 48 dp
 * (CLAUDE.md). Touch bounds include Compose's minimum-touch-target expansion, which is what a
 * finger actually gets. Same window as ComponentsSheetTest so nothing is clipped.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h5000dp-port-xxhdpi", application = Application::class)
class TouchTargetTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun everyClickableIsAtLeast48dp() {
        composeRule.setContent {
            ChameleonTheme(reduceMotion = true) { ComponentsCatalog() }
        }
        val nodes = composeRule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue("no clickable nodes found", nodes.size >= MIN_EXPECTED_CLICKABLES)
        val density = composeRule.density.density
        val report = nodes.map { node ->
            val r = node.touchBoundsInRoot
            Triple(label(node), r.width / density, r.height / density)
        }
        report.forEach { (name, w, h) -> println("Touch %-40s %6.1f x %6.1f dp".format(name, w, h)) }
        val small = report.filter { (_, w, h) -> w < MIN_DP || h < MIN_DP }
        assertTrue("Touch bounds under $MIN_DP dp: $small", small.isEmpty())
    }

    private fun label(node: SemanticsNode): String {
        val c = node.config
        val text = c.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
            ?: c.getOrNull(SemanticsProperties.Text)?.joinToString()
            ?: node.children.firstNotNullOfOrNull { child ->
                child.config.getOrNull(SemanticsProperties.Text)?.joinToString()
            }
        val role = c.getOrNull(SemanticsProperties.Role)?.toString().orEmpty()
        return "#${node.id} $role ${text.orEmpty()}".trim()
    }

    private companion object {
        const val MIN_DP = 48f

        /** The sheet has well over this many clickable states; guards against an empty search. */
        const val MIN_EXPECTED_CLICKABLES = 20
    }
}
