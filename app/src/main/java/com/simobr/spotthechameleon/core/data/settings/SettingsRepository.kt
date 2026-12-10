package com.simobr.spotthechameleon.core.data.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** L10 Settings in a typed DataStore. Reset progress never touches it. */
@Singleton
class SettingsRepository @Inject constructor(private val store: DataStore<Settings>) {

    val settings: Flow<Settings> = store.data

    suspend fun setSound(on: Boolean) = update { it.copy(sound = on) }

    suspend fun setHaptics(on: Boolean) = update { it.copy(haptics = on) }

    suspend fun setCvdFriendly(on: Boolean) = update { it.copy(cvdFriendly = on) }

    suspend fun setBrightnessBoost(on: Boolean) = update { it.copy(brightnessBoost = on) }

    private suspend fun update(transform: (Settings) -> Settings): Settings = store.updateData { transform(it) }
}
