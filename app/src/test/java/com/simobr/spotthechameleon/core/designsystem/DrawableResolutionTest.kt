package com.simobr.spotthechameleon.core.designsystem

import android.app.Application
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonPattern
import com.simobr.spotthechameleon.core.designsystem.component.chameleonTemplateDrawable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/** Every drawable the code names exists, every kit drawable was copied, every chameleon template loads. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class DrawableResolutionTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val resDrawable = File("src/main/res/drawable")

    private fun load(id: Int) = ImageVector.vectorResource(context.theme, context.resources, id)

    @Test
    fun everyChameleonTemplateResolves() {
        val ids = ChameleonPattern.entries.map { chameleonTemplateDrawable(it) } +
            chameleonTemplateDrawable(ChameleonPattern.Bands, tongue = true) +
            chameleonTemplateDrawable(ChameleonPattern.Bands, silhouette = true)
        assertEquals("6 distinct template drawables", 6, ids.toSet().size)
        ids.forEach { id ->
            val name = context.resources.getResourceEntryName(id)
            assertTrue(name, name.startsWith("art_"))
            assertNotNull("$name does not load", load(id))
        }
    }

    @Test
    fun everyDrawableReferencedInCodeExists() {
        val ref = Regex("""R\.drawable\.([a-z0-9_]+)""")
        val names = listOf(File("src/main/java"), File("src/debug/java"))
            .flatMap { dir -> dir.walkTopDown().filter { it.extension == "kt" }.toList() }
            .flatMap { file -> ref.findAll(file.readText()).map { it.groupValues[1] } }
            .toSet()
        assertTrue("no references found", names.isNotEmpty())
        val missing = names.filterNot { File(resDrawable, "$it.xml").isFile }
        assertTrue("Referenced but missing: $missing", missing.isEmpty())
        // Loaded the way the app draws them: Compose's vector loader (painterResource).
        names.forEach { name ->
            val id = context.resources.getIdentifier(name, "drawable", context.packageName)
            assertTrue("$name has no id", id != 0)
            assertNotNull("$name does not load", load(id))
        }
    }

    /** An empty vector inflates to nothing (framework: "no path defined"). Every file draws something. */
    @Test
    fun noVectorIsEmpty() {
        val vectors = resDrawable.listFiles().orEmpty().filter { it.extension == "xml" && "<vector" in it.readText() }
        assertTrue("no vectors found", vectors.isNotEmpty())
        val empty = vectors.filter { "<path" !in it.readText() }.map { it.name }
        assertTrue("Vectors without a path: $empty", empty.isEmpty())
    }

    /** design/svg is the art source (converted by tools/svg2vd.py): each SVG has its drawable. */
    @Test
    fun everyDesignSvgHasADrawable() {
        val svgs = File("../design/svg").list().orEmpty().filter { it.endsWith(".svg") }
        assertTrue("design/svg not found", svgs.isNotEmpty())
        val missing = svgs.map { it.removeSuffix(".svg") }.filterNot { File(resDrawable, "$it.xml").isFile }
        assertTrue("SVGs without a drawable: $missing", missing.isEmpty())
    }

    @Test
    fun everyKitDrawableIsCopied() {
        val kit = File("../design/android/drawable").list().orEmpty().toSet()
        assertTrue("kit folder not found", kit.isNotEmpty())
        val app = resDrawable.list().orEmpty().toSet()
        assertEquals(emptySet<String>(), kit - app)
        kit.forEach { name ->
            assertEquals(name, File("../design/android/drawable/$name").readText(), File(resDrawable, name).readText())
        }
    }
}
