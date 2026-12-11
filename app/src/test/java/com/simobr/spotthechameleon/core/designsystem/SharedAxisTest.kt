package com.simobr.spotthechameleon.core.designsystem

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonMotion
import com.simobr.spotthechameleon.core.designsystem.theme.SharedAxisZ
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** 16 caption: shared-axis Z, 300 ms; none under reduced motion. */
class SharedAxisTest {

    @Test
    fun threeHundredMsAndNoneWhenReduced() {
        assertEquals(300, ChameleonMotion().sharedAxisZ)
        val on = SharedAxisZ(ChameleonMotion(reduced = false))
        assertNotEquals(EnterTransition.None, on.enter(forward = true))
        assertNotEquals(ExitTransition.None, on.exit(forward = false))
        val off = SharedAxisZ(ChameleonMotion(reduced = true))
        assertEquals(EnterTransition.None, off.enter(forward = true))
        assertEquals(ExitTransition.None, off.exit(forward = true))
    }
}
