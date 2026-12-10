package com.simobr.spotthechameleon

import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import com.simobr.spotthechameleon.core.audio.AudioController
import com.simobr.spotthechameleon.core.data.crickets.CricketsRepository
import com.simobr.spotthechameleon.core.data.di.ApplicationScope
import com.simobr.spotthechameleon.core.data.session.SessionTracker
import com.simobr.spotthechameleon.core.haptics.Haptics
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class ChameleonApp : Application() {

    @Inject lateinit var sessionTracker: SessionTracker

    @Inject lateinit var crickets: CricketsRepository

    @Inject lateinit var audio: AudioController

    @Inject lateinit var haptics: Haptics

    @Inject lateinit var progress: ProgressRepository

    @Inject @ApplicationScope
    lateinit var appScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        val lifecycle = ProcessLifecycleOwner.get().lifecycle
        lifecycle.addObserver(sessionTracker)
        // All SFX preloaded at app start; music pauses on ON_STOP (docs/SOUND.md).
        audio.start()
        lifecycle.addObserver(audio)
        haptics.start()
        appScope.launch {
            crickets.ensureInstallGrant()
            progress.ensureStarterSpecies()
        }
    }
}
