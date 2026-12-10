package com.simobr.spotthechameleon.core.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import com.simobr.spotthechameleon.core.data.di.ApplicationScope
import com.simobr.spotthechameleon.core.data.settings.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import javax.inject.Inject
import javax.inject.Singleton

/** The single-effect haptics of the design (LOGIC / captions); 13's long buzz is the platform long press. */
enum class Haptic { TICK, DOUBLE_TICK, HEAVY, LONG_BUZZ }

/**
 * The one haptics service: predefined effects only, gated by the Haptics setting.
 * API 29+: VibrationEffect.createPredefined (EFFECT_TICK / EFFECT_DOUBLE_CLICK / EFFECT_HEAVY_CLICK).
 * API 26–28 (no predefined effects): HapticFeedbackConstants on the attached window view.
 */
@Singleton
class Haptics @Inject constructor(
    @ApplicationContext context: Context,
    private val settings: SettingsRepository,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val vibrator: Vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }

    @Volatile private var enabled = true
    private var view: WeakReference<View>? = null

    /** Called once from Application.onCreate. */
    fun start() {
        scope.launch { settings.settings.collect { enabled = it.haptics } }
    }

    /** The activity's window view, for the API 26–28 path. */
    fun attach(view: View) {
        this.view = WeakReference(view)
    }

    fun tick() = perform(Haptic.TICK)

    fun doubleTick() = perform(Haptic.DOUBLE_TICK)

    fun heavy() = perform(Haptic.HEAVY)

    /** 13 entry: "long soft buzz". No predefined effect is long; the platform long-press one is the closest. */
    fun longBuzz() = perform(Haptic.LONG_BUZZ)

    /** 14 (and 18, 22): success = tick · tick · heavy (LOGIC haptics), [SUCCESS_STEP_MS] apart. */
    fun success() {
        if (!enabled) return
        scope.launch(Dispatchers.Main) {
            perform(Haptic.TICK)
            delay(SUCCESS_STEP_MS)
            perform(Haptic.TICK)
            delay(SUCCESS_STEP_MS)
            perform(Haptic.HEAVY)
        }
    }

    fun perform(haptic: Haptic) {
        if (!enabled) return
        if (haptic == Haptic.LONG_BUZZ) {
            view?.get()?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val effect = VibrationEffect.createPredefined(
                when (haptic) {
                    Haptic.TICK -> VibrationEffect.EFFECT_TICK
                    Haptic.DOUBLE_TICK -> VibrationEffect.EFFECT_DOUBLE_CLICK
                    Haptic.HEAVY, Haptic.LONG_BUZZ -> VibrationEffect.EFFECT_HEAVY_CLICK
                },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
            } else {
                vibrator.vibrate(effect)
            }
        } else {
            view?.get()?.performHapticFeedback(
                when (haptic) {
                    Haptic.TICK -> HapticFeedbackConstants.CLOCK_TICK
                    Haptic.DOUBLE_TICK -> HapticFeedbackConstants.VIRTUAL_KEY
                    Haptic.HEAVY, Haptic.LONG_BUZZ -> HapticFeedbackConstants.LONG_PRESS
                },
            )
        }
    }

    private companion object {
        /** The gap between the three success steps: not in the design (flagged in the P07 report). */
        const val SUCCESS_STEP_MS = 100L
    }
}
