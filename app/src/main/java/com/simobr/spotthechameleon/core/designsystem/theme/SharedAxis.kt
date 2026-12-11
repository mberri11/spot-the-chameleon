package com.simobr.spotthechameleon.core.designsystem.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonMotion.Companion.sharedAxisFadeSplit
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonMotion.Companion.sharedAxisLarge
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonMotion.Companion.sharedAxisSmall

/**
 * Material shared axis Z on the motion tokens: [forward] is "into" a screen (05 → 16), back is
 * out of it (16 → 05). Reduced motion: no transition.
 */
class SharedAxisZ(private val motion: ChameleonMotion) {

    private val duration get() = motion.sharedAxisZ
    private val fadeOutMs get() = (duration * sharedAxisFadeSplit).toInt()

    fun enter(forward: Boolean): EnterTransition {
        if (motion.reduced) return EnterTransition.None
        return fadeIn(tween(duration - fadeOutMs, delayMillis = fadeOutMs, easing = ChameleonMotion.standard)) +
            scaleIn(tween(duration, easing = ChameleonMotion.standard), initialScale = if (forward) sharedAxisSmall else sharedAxisLarge)
    }

    fun exit(forward: Boolean): ExitTransition {
        if (motion.reduced) return ExitTransition.None
        return fadeOut(tween(fadeOutMs, easing = ChameleonMotion.standard)) +
            scaleOut(tween(duration, easing = ChameleonMotion.standard), targetScale = if (forward) sharedAxisLarge else sharedAxisSmall)
    }
}
