package com.simobr.spotthechameleon.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.simobr.spotthechameleon.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** The one looping music player: music_jungle_ambience on a MediaPlayer (isLooping). Main thread only. */
@Singleton
class AmbiencePlayer @Inject constructor(@ApplicationContext private val context: Context) {

    private var player: MediaPlayer? = null

    val isPlaying: Boolean get() = player?.isPlaying == true

    fun apply(playing: Boolean, volume: Float) {
        if (!playing) {
            player?.takeIf { it.isPlaying }?.pause()
            return
        }
        val p = player ?: create().also { player = it }
        p.setVolume(volume, volume)
        if (!p.isPlaying) p.start()
    }

    private fun create(): MediaPlayer {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        return checkNotNull(MediaPlayer.create(context, R.raw.music_jungle_ambience, attributes, SESSION_NEW)) {
            "music_jungle_ambience did not load"
        }.apply { isLooping = true }
    }

    private companion object {
        /** AudioManager.AUDIO_SESSION_ID_GENERATE. */
        const val SESSION_NEW = 0
    }
}
