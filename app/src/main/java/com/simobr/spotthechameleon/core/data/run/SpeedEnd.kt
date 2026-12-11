package com.simobr.spotthechameleon.core.data.run

import com.simobr.spotthechameleon.core.data.crickets.CricketsRepository
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.domain.crickets.Crickets
import com.simobr.spotthechameleon.core.domain.speed.SpeedRecords
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** What 13/14 show after a Speed run. [before] = speedBest before this run. */
data class SpeedOutcome(val found: Int, val before: Int, val newBest: Boolean, val crickets: Int)

/**
 * The end of a Speed run (LOGIC L11): there is no second chance, so the record is written at once
 * and once: speedBest in Progress and the "speed" ledger row (floor(found ÷ 2)). Speed never finds
 * a species and never changes best level or "your eye".
 */
@Singleton
class SpeedEnd @Inject constructor(
    private val progress: ProgressRepository,
    private val crickets: CricketsRepository,
) {
    private val lock = Mutex()
    private val _outcome = MutableStateFlow<SpeedOutcome?>(null)

    /** The last Speed run end, for 13/14. */
    val outcome: StateFlow<SpeedOutcome?> = _outcome.asStateFlow()

    suspend fun over(found: Int): SpeedOutcome = lock.withLock {
        val before = progress.progress.first().speedBest
        progress.update { it.copy(speedBest = SpeedRecords.best(found, it.speedBest)) }
        crickets.earnSpeed(found)
        SpeedOutcome(found, before, SpeedRecords.isNewBest(found, before), Crickets.speedCrickets(found)).also { _outcome.value = it }
    }
}
