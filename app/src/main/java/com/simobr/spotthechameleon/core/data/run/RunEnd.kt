package com.simobr.spotthechameleon.core.data.run

import com.simobr.spotthechameleon.core.ads.RewardedAds
import com.simobr.spotthechameleon.core.data.content.ContentRepository
import com.simobr.spotthechameleon.core.data.crickets.CricketsRepository
import com.simobr.spotthechameleon.core.data.di.ApplicationScope
import com.simobr.spotthechameleon.core.data.progress.Progress
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.domain.ads.AdPolicy
import com.simobr.spotthechameleon.core.domain.ads.AdState
import com.simobr.spotthechameleon.core.domain.crickets.Crickets
import com.simobr.spotthechameleon.core.domain.fieldguide.SpeciesUnlocks
import com.simobr.spotthechameleon.core.domain.run.Bests
import com.simobr.spotthechameleon.core.domain.run.Improved
import com.simobr.spotthechameleon.core.domain.run.RunRecords
import com.simobr.spotthechameleon.core.domain.run.RunResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** What 13/14 show for one run end. [before] = the stored bests before this run. */
data class RunOutcome(
    val result: RunResult,
    val before: Bests,
    val improved: Improved,
    /** L5: floor(levels cleared ÷ 2), the hunt_levels row. */
    val crickets: Int,
    /** 13: offer Second chance (else the button is hidden). */
    val secondChance: Boolean,
    /** Species found at this run end, in sheet-15 queue order (content ids). */
    val newSpecies: List<String>,
)

/**
 * The run end, in one place. [over] runs at every L8 Over: it finds the species now due (L9, all
 * of them, so slots filled in later are caught up) and decides Second chance. The run's record
 * — best level / best eye in Progress and the hunt_levels ledger row — is written once per run,
 * when the run is final: at once when Second chance is not offered, else when 13/14 is left
 * without it ([decline]). Taking it ([takeSecondChance]) writes nothing; the next Over does.
 * Writes run on the application scope, so leaving the screen cannot cancel them.
 */
@Singleton
class RunEnd @Inject constructor(
    private val progress: ProgressRepository,
    private val crickets: CricketsRepository,
    private val content: ContentRepository,
    private val ads: RewardedAds,
    private val policy: AdPolicy,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val lock = Mutex()

    /** The Over still waiting for its record (Second chance offered); null once written or taken. */
    private var pending: RunOutcome? = null

    private val _outcome = MutableStateFlow<RunOutcome?>(null)

    /** The last run end, for 13/14. */
    val outcome: StateFlow<RunOutcome?> = _outcome.asStateFlow()

    private val _secondChance = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** The rewarded Second chance paid out: the board below 13/14 deals the same level again. */
    val secondChance: Flow<Unit> = _secondChance.asSharedFlow()

    suspend fun over(result: RunResult): RunOutcome = lock.withLock {
        val p = progress.progress.first()
        val before = Bests(p.bestLevel, p.bestEye)
        val due = SpeciesUnlocks.due(
            entries = content.species.species,
            found = p.foundSpecies,
            levelReached = maxOf(p.bestLevel, result.levelReached),
            hides = p.dailyTotal,
        ).map { it.id }
        // Found is a set: writing it now (even before a Second chance) can never award twice.
        if (due.isNotEmpty()) progress.update { it.copy(foundSpecies = it.foundSpecies + due) }
        val offer = policy.canOfferSecondChance(ads.canRequestAds(), ads.isLoaded(), adState(p), result.over.secondChanceUsed)
        val outcome = RunOutcome(
            result = result,
            before = before,
            improved = RunRecords.improved(result, before),
            crickets = Crickets.huntCrickets(result.levelsCleared),
            secondChance = offer,
            newSpecies = due,
        )
        pending = outcome
        if (!offer) record()
        _outcome.value = outcome
        outcome
    }

    /** 13/14 left without Second chance: write the record if it is still pending. */
    fun decline(): Job = scope.launch { lock.withLock { record() } }

    /** onUserEarnedReward for Second chance: no record now; the run goes on. */
    fun takeSecondChance(): Job = scope.launch {
        lock.withLock { pending = null }
        _secondChance.emit(Unit)
    }

    /** The one write of a run's record. */
    private suspend fun record() {
        val outcome = pending ?: return
        pending = null
        crickets.earnHunt(outcome.result.over)
        progress.update { p ->
            val best = RunRecords.merged(Bests(p.bestLevel, p.bestEye), outcome.result)
            p.copy(bestLevel = best.level, bestEye = best.eye)
        }
    }

    private fun adState(p: Progress) = AdState(
        sessions = p.sessions,
        runsSinceInterstitial = p.runsSinceInterstitial,
        lastFullScreenAdAtMs = p.lastFullScreenAdAt,
        rewardedToday = p.rewardedToday,
        rewardedDate = p.rewardedDate,
    )
}
