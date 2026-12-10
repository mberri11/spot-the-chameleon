package com.simobr.spotthechameleon.core.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.simobr.spotthechameleon.core.data.di.ApplicationScope
import com.simobr.spotthechameleon.core.data.settings.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The single entry point for sound. Owns the gating (Sound setting, ringer mode, foreground,
 * full-screen ads, audio focus) and drives [SfxPlayer] and [AmbiencePlayer]. Rules: [AudioMix].
 * Observes ProcessLifecycleOwner for ON_START / ON_STOP. Main thread only.
 */
@Singleton
class AudioController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sfx: SfxPlayer,
    private val ambience: AmbiencePlayer,
    private val settings: SettingsRepository,
    @ApplicationScope private val scope: CoroutineScope,
) : DefaultLifecycleObserver {

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val main = Handler(Looper.getMainLooper())

    private var soundOn = true
    private var foreground = false
    private var adShowing = false
    private var level = AmbienceLevel.OFF
    private var focus = FocusState.NONE

    private val _ringer = MutableStateFlow(readRinger())
    val ringer: StateFlow<Ringer> = _ringer.asStateFlow()

    private val _ambience = MutableStateFlow(level)
    /** The level the current screen asked for (for the debug Sound lab). */
    val ambienceLevel: StateFlow<AmbienceLevel> = _ambience.asStateFlow()

    private val focusRequest: AudioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build(),
        )
        .setWillPauseWhenDucked(false)
        .setOnAudioFocusChangeListener({ change -> onFocusChange(change) }, main)
        .build()

    private val ringerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            _ringer.value = readRinger()
        }
    }

    /** Called once from Application.onCreate: preload SFX, follow Settings and the ringer. */
    fun start() {
        sfx.preload()
        ContextCompat.registerReceiver(
            context,
            ringerReceiver,
            IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        scope.launch(Dispatchers.Main) {
            settings.settings.collect { soundOn = it.sound; update() }
        }
    }

    /** Plays a sound effect if Sound is on and the ringer is normal. [rate] = pitch (SoundPool rate). */
    fun play(effect: Sfx, rate: Float = 1f) {
        if (AudioMix.sfxAllowed(soundOn, _ringer.value)) sfx.play(effect, rate)
    }

    /** The current screen's ambience (Home full, play screens ducked, elsewhere off). */
    fun setAmbience(level: AmbienceLevel) {
        this.level = level
        _ambience.value = level
        update()
    }

    /** True while an interstitial, rewarded or app-open ad covers the app. */
    fun setFullScreenAdShowing(showing: Boolean) {
        adShowing = showing
        update()
    }

    override fun onStart(owner: LifecycleOwner) {
        foreground = true
        update()
    }

    override fun onStop(owner: LifecycleOwner) {
        foreground = false
        update()
    }

    private fun onFocusChange(change: Int) {
        focus = when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> FocusState.GAINED
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK,
            -> FocusState.TRANSIENT_LOSS
            AudioManager.AUDIOFOCUS_LOSS -> FocusState.LOST
            else -> focus
        }
        // Never ask for focus back from inside the focus callback: another app just took it.
        update(mayRequestFocus = false)
    }

    /**
     * Applies the rules. Focus is requested only from our own triggers (screen, ON_START, ad
     * closed, Sound on): after a permanent loss the music resumes the next time one of them fires.
     */
    private fun update(mayRequestFocus: Boolean = true) {
        var target = AudioMix.music(MusicInputs(soundOn, foreground, adShowing, level, focus))
        if (mayRequestFocus && target.wantsFocus && (focus == FocusState.NONE || focus == FocusState.LOST)) {
            focus = if (audioManager.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                FocusState.GAINED
            } else {
                FocusState.LOST
            }
            target = AudioMix.music(MusicInputs(soundOn, foreground, adShowing, level, focus))
        } else if (!target.wantsFocus && focus != FocusState.NONE) {
            audioManager.abandonAudioFocusRequest(focusRequest)
            focus = FocusState.NONE
        }
        ambience.apply(target.playing, target.volume)
    }

    private fun readRinger(): Ringer = when (audioManager.ringerMode) {
        AudioManager.RINGER_MODE_SILENT -> Ringer.SILENT
        AudioManager.RINGER_MODE_VIBRATE -> Ringer.VIBRATE
        else -> Ringer.NORMAL
    }
}
