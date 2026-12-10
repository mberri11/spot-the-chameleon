package com.simobr.spotthechameleon

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import com.simobr.spotthechameleon.core.data.crickets.CricketsRepository
import com.simobr.spotthechameleon.core.data.di.ApplicationScope
import com.simobr.spotthechameleon.core.data.session.SessionTracker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class ChameleonApp : Application() {

    @Inject lateinit var sessionTracker: SessionTracker

    @Inject lateinit var crickets: CricketsRepository

    @Inject @ApplicationScope
    lateinit var appScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(sessionTracker)
        appScope.launch { crickets.ensureInstallGrant() }
    }
}
