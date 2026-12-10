package com.simobr.spotthechameleon

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.view.View
import android.view.animation.PathInterpolator
import androidx.core.splashscreen.SplashScreenViewProvider
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonMotion

/**
 * 00 exit: icon scale 1 → 1.12 + fade 1 → 0, 250 ms, emphasized accelerate; the next screen fades
 * in 300 ms, emphasized decelerate (the splash fades out over it). Animator durations follow the
 * system animator scale, so "Remove animations" skips it.
 */
fun SplashScreenViewProvider.playExit(motion: ChameleonMotion = ChameleonMotion()) {
    val accelerate = ChameleonMotion.emphasizedAccelerateCurve.let { PathInterpolator(it[0], it[1], it[2], it[3]) }
    val decelerate = ChameleonMotion.emphasizedDecelerateCurve.let { PathInterpolator(it[0], it[1], it[2], it[3]) }
    val scale = ChameleonMotion.splashIconExitScale
    val icon = AnimatorSet().apply {
        playTogether(
            ObjectAnimator.ofFloat(iconView, View.SCALE_X, 1f, scale),
            ObjectAnimator.ofFloat(iconView, View.SCALE_Y, 1f, scale),
            ObjectAnimator.ofFloat(iconView, View.ALPHA, 1f, 0f),
        )
        duration = motion.splashIconExit.toLong()
        interpolator = accelerate
    }
    val screen = ObjectAnimator.ofFloat(view, View.ALPHA, 1f, 0f).apply {
        duration = motion.medium.toLong()
        interpolator = decelerate
    }
    AnimatorSet().apply {
        playTogether(icon, screen)
        addListener(
            object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) = remove()
            },
        )
        start()
    }
}
