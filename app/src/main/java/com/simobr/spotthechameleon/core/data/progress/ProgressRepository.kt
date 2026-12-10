package com.simobr.spotthechameleon.core.data.progress

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** L10 Progress in a typed DataStore. */
@Singleton
class ProgressRepository @Inject constructor(private val store: DataStore<Progress>) {

    val progress: Flow<Progress> = store.data

    suspend fun update(transform: (Progress) -> Progress): Progress = store.updateData { transform(it) }

    suspend fun addSession(): Progress = update { it.copy(sessions = it.sessions + 1) }

    suspend fun markOnboarded(): Progress = update { it.copy(onboarded = true) }

    /**
     * The starter species is always found. New files get it from the default; a file written by an
     * earlier build (foundSpecies stored empty) gets it here, at app start. Idempotent.
     */
    suspend fun ensureStarterSpecies(): Progress = update {
        if (Progress.STARTER_SPECIES in it.foundSpecies) it else it.copy(foundSpecies = it.foundSpecies + Progress.STARTER_SPECIES)
    }
}
