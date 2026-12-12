package com.simobr.spotthechameleon.core.data.settings

import com.simobr.spotthechameleon.core.data.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Settings held in memory for code that needs them synchronously (a board is dealt the moment a
 * play screen opens). Null until the first DataStore read; the splash (00) waits for that read,
 * so every screen after it sees a loaded value.
 */
@Singleton
class LoadedSettings @Inject constructor(repo: SettingsRepository, @ApplicationScope scope: CoroutineScope) {

    val current: StateFlow<Settings?> = repo.settings.stateIn(scope, SharingStarted.Eagerly, null)

    /** Settings.cvdFriendly, false until loaded. */
    fun cvdFriendly(): Boolean = current.value?.cvdFriendly ?: false
}
