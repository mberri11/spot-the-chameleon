package com.simobr.spotthechameleon.core.data.session

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.simobr.spotthechameleon.core.data.di.ApplicationScope
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.domain.ads.AdPolicy
import com.simobr.spotthechameleon.core.domain.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Counts sessions (kit decision: cold start, or a return after ≥ 30 min in the background; the
 * rule is [AdPolicy.isNewSession]). Observes ProcessLifecycleOwner. The background time lives in
 * memory only: after process death the next start is a cold start, which is a session anyway.
 */
@Singleton
class SessionTracker @Inject constructor(
    private val progress: ProgressRepository,
    private val adPolicy: AdPolicy,
    private val clock: Clock,
    @ApplicationScope private val scope: CoroutineScope,
) : DefaultLifecycleObserver {

    private var backgroundedAtMs: Long? = null

    override fun onStart(owner: LifecycleOwner) {
        foreground()
    }

    override fun onStop(owner: LifecycleOwner) = background()

    /**
     * App came to the foreground: the rule is decided now (on the main thread); the write runs on
     * [scope]. Returns the write's Job, or null when this is not a new session.
     */
    fun foreground(): Job? {
        val isNew = adPolicy.isNewSession(backgroundedAtMs)
        backgroundedAtMs = null
        return if (isNew) scope.launch { progress.addSession() } else null
    }

    fun background() {
        backgroundedAtMs = clock.nowMs()
    }
}
