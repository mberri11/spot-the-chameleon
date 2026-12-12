package com.simobr.spotthechameleon.core.designsystem.theme

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect

/** The app's SharedTransitionLayout (around the NavHost); null where there is none (tests, sheets). */
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/** The NavHost destination's AnimatedVisibilityScope for a screen that takes part in a container transform. */
val LocalNavAnimatedScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Gives [content] the destination [scope] that [containerTransform] needs. */
@Composable
fun ProvideNavAnimatedScope(scope: AnimatedVisibilityScope, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalNavAnimatedScope provides scope, content = content)
}

/** The shared key of a container transform (19 cell ↔ 20 page). */
fun containerKey(kind: String, id: String): String = "$kind:$id"

/**
 * Material container transform (caption 20: "from the grid cell, 350 ms emphasized"): the element
 * with the same [key] on the leaving screen morphs into this one; predictive back seeks it, so the
 * page shrinks toward its cell. Off (the modifier does nothing) under reduced motion, or outside a
 * SharedTransitionLayout / nav destination.
 */
@Composable
fun Modifier.containerTransform(key: String): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    val scope = LocalNavAnimatedScope.current ?: return this
    val motion = ChameleonTheme.motion
    if (motion.reduced) return this
    val duration = motion.containerTransform
    val bounds = BoundsTransform { _: Rect, _: Rect -> tween(duration, easing = ChameleonMotion.emphasizedDecelerate) }
    return with(shared) {
        this@containerTransform.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = scope,
            enter = fadeIn(tween(duration, easing = ChameleonMotion.emphasizedDecelerate)),
            exit = fadeOut(tween(duration, easing = ChameleonMotion.emphasizedDecelerate)),
            boundsTransform = bounds,
        )
    }
}
