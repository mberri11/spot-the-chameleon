package com.simobr.spotthechameleon.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** docs/SOUND.md rules, one test each. */
class AudioMixTest {

    private val home = MusicInputs(soundOn = true, foreground = true, fullScreenAdShowing = false, level = AmbienceLevel.FULL, focus = FocusState.GAINED)

    @Test
    fun everyScreenButPlayAt035() {
        assertEquals(MusicTarget(wantsFocus = true, playing = true, volume = 0.35f), AudioMix.music(home))
    }

    @Test
    fun playScreenDucksTimesHalf() {
        assertEquals(0.175f, AudioMix.music(home.copy(level = AmbienceLevel.DUCKED)).volume, 1e-6f)
    }

    @Test
    fun offLevelPlaysNothingAndReleasesFocus() {
        val t = AudioMix.music(home.copy(level = AmbienceLevel.OFF))
        assertFalse(t.playing)
        assertFalse(t.wantsFocus)
    }

    @Test
    fun soundSwitchGatesMusic() {
        assertFalse(AudioMix.music(home.copy(soundOn = false)).playing)
        assertFalse(AudioMix.music(home.copy(soundOn = false)).wantsFocus)
    }

    @Test
    fun pausesOnStop() {
        assertFalse(AudioMix.music(home.copy(foreground = false)).playing)
    }

    @Test
    fun pausesWhileAFullScreenAdShows() {
        assertFalse(AudioMix.music(home.copy(fullScreenAdShowing = true)).playing)
        assertFalse(AudioMix.music(home.copy(level = AmbienceLevel.DUCKED, fullScreenAdShowing = true)).playing)
        assertTrue(AudioMix.music(home.copy(fullScreenAdShowing = false)).playing)
    }

    @Test
    fun focusLossPausesTransientLossDucks() {
        assertFalse(AudioMix.music(home.copy(focus = FocusState.LOST)).playing)
        val transient = AudioMix.music(home.copy(focus = FocusState.TRANSIENT_LOSS))
        assertTrue(transient.playing)
        assertEquals(0.175f, transient.volume, 1e-6f)
        assertEquals(0.0875f, AudioMix.music(home.copy(level = AmbienceLevel.DUCKED, focus = FocusState.TRANSIENT_LOSS)).volume, 1e-6f)
    }

    @Test
    fun noFocusYetMeansNotPlayingButAsking() {
        val t = AudioMix.music(home.copy(focus = FocusState.NONE))
        assertTrue(t.wantsFocus)
        assertFalse(t.playing)
    }

    @Test
    fun sfxNeedSoundOnAndNormalRinger() {
        assertTrue(AudioMix.sfxAllowed(true, Ringer.NORMAL))
        assertFalse(AudioMix.sfxAllowed(true, Ringer.VIBRATE))
        assertFalse(AudioMix.sfxAllowed(true, Ringer.SILENT))
        assertFalse(AudioMix.sfxAllowed(false, Ringer.NORMAL))
    }

    @Test
    fun elevenEffectsPlusOneLoop() {
        assertEquals(11, Sfx.entries.size)
    }
}
