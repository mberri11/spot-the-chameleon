package com.simobr.spotthechameleon

import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import org.robolectric.RuntimeEnvironment

/**
 * Every design frame is recorded as drawn (360 × 800 dp, font 1×) and on the small-screen edges
 * (CLAUDE.md: "Layouts survive font scale 1.3× and a 320 dp-wide phone"; frame 26): 320 dp wide,
 * font 1.3×, and both. The design image keeps the frame's name (design_compare reads it); the
 * others go to small/<variant>_<frame>.png, out of design_compare's way.
 */
enum class FrameVariant(private val prefix: String?, private val qualifiers: String?, private val fontScale: Float) {
    DESIGN(null, null, 1f),
    W320("w320", "w320dp-h800dp-port-xxhdpi", 1f),
    FONT130("font130", null, 1.3f),
    W320_FONT130("w320_font130", "w320dp-h800dp-port-xxhdpi", 1.3f),
    ;

    fun path(frame: String): String {
        val dir = roborazziSystemPropertyOutputDirectory()
        return if (prefix == null) "$dir/$frame.png" else "$dir/small/${prefix}_$frame.png"
    }

    /** Applies the variant before [inner] (the compose rule) starts its activity. */
    fun around(inner: TestRule): RuleChain = RuleChain.outerRule(Apply(this)).around(inner)

    private class Apply(private val variant: FrameVariant) : TestRule {
        override fun apply(base: Statement, description: Description): Statement = object : Statement() {
            override fun evaluate() {
                variant.qualifiers?.let(RuntimeEnvironment::setQualifiers)
                if (variant.fontScale != 1f) RuntimeEnvironment.setFontScale(variant.fontScale)
                base.evaluate()
            }
        }
    }

    companion object {
        /** For ParameterizedRobolectricTestRunner.Parameters. */
        fun all(): List<Array<Any>> = entries.map { arrayOf<Any>(it) }
    }
}
