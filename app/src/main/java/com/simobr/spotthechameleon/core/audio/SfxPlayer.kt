package com.simobr.spotthechameleon.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** One SoundPool for every SFX (maxStreams 6, USAGE_GAME), all preloaded at app start. */
@Singleton
class SfxPlayer @Inject constructor(@ApplicationContext private val context: Context) {

    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(MAX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val soundIds = ConcurrentHashMap<Sfx, Int>()
    private val loaded = ConcurrentHashMap.newKeySet<Int>()

    init {
        pool.setOnLoadCompleteListener { _, id, status -> if (status == 0) loaded += id }
    }

    /** Loads every [Sfx]; idempotent. */
    fun preload() {
        Sfx.entries.forEach { sfx -> soundIds.computeIfAbsent(sfx) { pool.load(context, sfx.res, PRIORITY) } }
    }

    /** Plays [sfx] at [rate] (pitch, 0.5…2.0). Ungated: callers go through AudioController. */
    internal fun play(sfx: Sfx, rate: Float) {
        val id = soundIds[sfx] ?: return
        if (id !in loaded) return
        pool.play(id, AudioMix.SFX_VOLUME, AudioMix.SFX_VOLUME, PRIORITY, NO_LOOP, rate.coerceIn(MIN_RATE, MAX_RATE))
    }

    private companion object {
        const val MAX_STREAMS = 6
        const val PRIORITY = 1
        const val NO_LOOP = 0
        const val MIN_RATE = 0.5f
        const val MAX_RATE = 2.0f
    }
}
