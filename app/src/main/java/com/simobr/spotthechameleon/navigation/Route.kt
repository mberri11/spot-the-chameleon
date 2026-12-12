package com.simobr.spotthechameleon.navigation

import androidx.annotation.Keep
import androidx.annotation.StringRes
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.domain.crickets.Mode
import kotlinx.serialization.Serializable

/** A mode as a route argument (kept by name for minified builds); maps to the domain [Mode]. */
@Keep
@Serializable
enum class PlayMode(val mode: Mode) {
    HUNT(Mode.HUNT),
    SPEED(Mode.SPEED),
}

/** Every destination of the design (type-safe Navigation Compose routes). 00 is the system splash. */
@Serializable
sealed interface Route {
    @Serializable data object Onboarding : Route

    /** 02 for 01's board [layout] (0 first, +1 after every Back), and the time it hid on 01. */
    @Serializable data class Tutorial(val layout: Int = 0, val hidMs: Long = 0) : Route

    /** 03; the 04 UMP form is Google's dialog over it, not a route. */
    @Serializable data object AdsExplainer : Route

    @Serializable data object Home : Route

    /** 06–12: one play screen; reveal, wrong tap, low timer and Squint are its states. */
    @Serializable data class Play(val mode: PlayMode) : Route

    /**
     * 13, or 14 when [newBest], over the board it ended (Play stays below it for Second chance).
     * [speed]: a Speed run (L11), with Speed copy. 15 is a sheet hosted by 13/14 (and 18), not a
     * route. 13b (interstitial) is the SDK's.
     */
    @Serializable data class RunOver(val newBest: Boolean, val speed: Boolean = false) : Route

    @Serializable data object HideIntro : Route

    @Serializable data object HidePlay : Route

    @Serializable data object HideResult : Route

    @Serializable data object FieldGuide : Route

    @Serializable data class SpeciesDetail(val speciesId: String) : Route

    /** 21 sheet, or its 25 state (no video / cap reached) when [noVideo]. */
    @Serializable data class Crickets(val noVideo: Boolean) : Route

    /** 22 sheet for a locked mode. */
    @Serializable data class LockedMode(val mode: PlayMode) : Route

    @Serializable data object Settings : Route

    companion object {
        /** One instance of every route, in design order (for the debug walk-through). */
        val all: List<Route> = listOf(
            Onboarding, Tutorial(), AdsExplainer, Home,
            Play(PlayMode.HUNT), Play(PlayMode.SPEED),
            RunOver(newBest = false), RunOver(newBest = true), RunOver(newBest = false, speed = true),
            HideIntro, HidePlay, HideResult, FieldGuide, SpeciesDetail(SAMPLE_SPECIES),
            Crickets(noVideo = false), LockedMode(PlayMode.SPEED), Settings,
            Crickets(noVideo = true),
        )

        /** Field Guide entry used by the shell until 19 lists real species. */
        const val SAMPLE_SPECIES = "panther"
    }
}

/** "NN name" label of a route (design/screens-index.json). */
@StringRes
fun Route.label(): Int = when (this) {
    Route.Onboarding -> R.string.shell_01
    is Route.Tutorial -> R.string.shell_02
    Route.AdsExplainer -> R.string.shell_03
    Route.Home -> R.string.shell_05
    is Route.Play -> when (mode) {
        PlayMode.HUNT -> R.string.shell_06
        PlayMode.SPEED -> R.string.shell_06_speed
    }
    is Route.RunOver -> if (newBest) R.string.shell_14 else R.string.shell_13
    Route.HideIntro -> R.string.shell_16
    Route.HidePlay -> R.string.shell_17
    Route.HideResult -> R.string.shell_18
    Route.FieldGuide -> R.string.shell_19
    is Route.SpeciesDetail -> R.string.shell_20
    is Route.Crickets -> if (noVideo) R.string.shell_25 else R.string.shell_21
    is Route.LockedMode -> R.string.shell_22_speed
    Route.Settings -> R.string.shell_23
}

/** The mode's name as the play screen subtitle shows it ("Hunt · 3×3"). */
@StringRes
fun PlayMode.nameRes(): Int = when (this) {
    PlayMode.HUNT -> R.string.mode_hunt
    PlayMode.SPEED -> R.string.mode_speed
}
