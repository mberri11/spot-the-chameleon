package com.simobr.spotthechameleon.core.audio

/** How loud the jungle ambience should be on the current screen (docs/SOUND.md). */
enum class AmbienceLevel {
    /** Silent (no screen asks for it; the debug Sound lab's Stop). */
    OFF,

    /** Every screen but the play screens: music volume. */
    FULL,

    /** Play screens: ducked −6 dB. */
    DUCKED,
}

/** What the system audio focus currently allows. */
enum class FocusState { NONE, GAINED, TRANSIENT_LOSS, LOST }

/** Everything that decides whether the ambience plays and how loud. */
data class MusicInputs(
    val soundOn: Boolean,
    val foreground: Boolean,
    val fullScreenAdShowing: Boolean,
    val level: AmbienceLevel,
    val focus: FocusState,
)

data class MusicTarget(val wantsFocus: Boolean, val playing: Boolean, val volume: Float)

/**
 * The audio rules of docs/SOUND.md as pure functions. Music: volume 0.35, ducked ×0.5 on the play
 * screen; paused on ON_STOP, while a full-screen ad shows, when Sound is off; pause on focus loss,
 * duck on transient loss. SFX: Sound on and the ringer in normal mode.
 */
object AudioMix {
    const val MUSIC_VOLUME = 0.35f
    const val DUCK = 0.5f
    const val SFX_VOLUME = 1.0f

    fun music(input: MusicInputs): MusicTarget {
        val wanted = input.soundOn && input.foreground && !input.fullScreenAdShowing && input.level != AmbienceLevel.OFF
        val playing = wanted && (input.focus == FocusState.GAINED || input.focus == FocusState.TRANSIENT_LOSS)
        var volume = MUSIC_VOLUME
        if (input.level == AmbienceLevel.DUCKED) volume *= DUCK
        if (input.focus == FocusState.TRANSIENT_LOSS) volume *= DUCK
        return MusicTarget(wantsFocus = wanted, playing = playing, volume = volume)
    }

    /** SFX play only with Sound on and the ringer in normal mode (silent / vibrate mute them). */
    fun sfxAllowed(soundOn: Boolean, ringer: Ringer): Boolean = soundOn && ringer == Ringer.NORMAL
}

/** AudioManager ringer mode. */
enum class Ringer { NORMAL, VIBRATE, SILENT }
