package com.simobr.spotthechameleon.core.designsystem

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonMotion
import com.simobr.spotthechameleon.core.designsystem.theme.FadeThrough
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** 19 caption: tab switch fade-through 200 ms; 20 caption: container transform 350 ms. None under reduced motion. */
class FadeThroughTest {

    @Test
    fun durationsAndNoneWhenReduced() {
        assertEquals(200, ChameleonMotion().fadeThrough)
        assertEquals(350, ChameleonMotion().containerTransform)
        assertEquals(0, ChameleonMotion(reduced = true).containerTransform)
        val on = FadeThrough(ChameleonMotion(reduced = false))
        assertNotEquals(EnterTransition.None, on.enter())
        assertNotEquals(ExitTransition.None, on.exit())
        val off = FadeThrough(ChameleonMotion(reduced = true))
        assertEquals(EnterTransition.None, off.enter())
        assertEquals(ExitTransition.None, off.exit())
    }
}
