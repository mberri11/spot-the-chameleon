package com.simobr.spotthechameleon.core.designsystem.theme

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonMotion.Companion.fadeThroughFrom
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonMotion.Companion.sharedAxisFadeSplit

/**
 * Material fade-through on the motion tokens (caption 19, tab switch 200 ms): the old content
 * fades out over the first 35 % (emphasized accelerate); then the new one fades in and grows
 * 0.92 → 1 (emphasized decelerate). The two never overlap. Reduced motion: an instant swap.
 */
class FadeThrough(private val motion: ChameleonMotion) {

    private val duration get() = motion.fadeThrough
    private val outMs get() = (duration * sharedAxisFadeSplit).toInt()

    fun enter(): EnterTransition {
        if (motion.reduced) return EnterTransition.None
        val spec = tween<Float>(duration - outMs, delayMillis = outMs, easing = ChameleonMotion.emphasizedDecelerate)
        return fadeIn(spec) + scaleIn(spec, initialScale = fadeThroughFrom)
    }

    fun exit(): ExitTransition {
        if (motion.reduced) return ExitTransition.None
        return fadeOut(tween(outMs, easing = ChameleonMotion.emphasizedAccelerate))
    }

    /** For `AnimatedContent(transitionSpec = …)`. */
    fun <S> spec(): AnimatedContentTransitionScope<S>.() -> ContentTransform = { enter() togetherWith exit() }
}
