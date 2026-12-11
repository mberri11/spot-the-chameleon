package com.simobr.spotthechameleon.core.data.hide

import com.simobr.spotthechameleon.core.data.content.ContentRepository
import com.simobr.spotthechameleon.core.data.crickets.CricketsRepository
import com.simobr.spotthechameleon.core.data.di.ApplicationScope
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.domain.crickets.Purchase
import com.simobr.spotthechameleon.core.domain.crickets.SpendDecision
import com.simobr.spotthechameleon.core.domain.fieldguide.SpeciesUnlocks
import com.simobr.spotthechameleon.core.domain.hide.HideRecord
import com.simobr.spotthechameleon.core.domain.hide.HideRules
import com.simobr.spotthechameleon.core.domain.time.Clock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.completeWith
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Today's Hide in Progress (DataStore) and the crickets ledger (Room). Every write goes through one
 * queue on the application scope, so writes land in call order (the last board before the
 * finish) and leaving a screen never cancels one.
 */
@Singleton
class StoredHideBook @Inject constructor(
    private val progress: ProgressRepository,
    private val ledger: CricketsRepository,
    private val content: ContentRepository,
    private val clock: Clock,
    @ApplicationScope scope: CoroutineScope,
) : HideBook {

    private val writes = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    init {
        scope.launch { for (write in writes) write() }
    }

    override fun today(): LocalDate = clock.today()

    override val snapshot: Flow<HideSnapshot> = progress.progress.map { p ->
        HideSnapshot(clock.today(), p.hide?.toDomain(), p.dailyStats(), p.equipped)
    }

    override val crickets: Flow<Int> = ledger.balance

    override suspend fun start(date: LocalDate): HideRecord? = queued {
        val record = HideRules.started(date, clock.nowMs())
        var created = false
        progress.update { p ->
            created = HideRules.canStart(p.hide?.toDomain(), date)
            if (created) p.copy(hide = record.toStored()) else p
        }
        record.takeIf { created }
    }

    override fun recordBoard(date: LocalDate, found: Boolean) {
        enqueue {
            progress.update { p -> p.copy(hide = HideRules.afterBoard(p.hide?.toDomain(), date, found)?.toStored()) }
        }
    }

    override suspend fun finish(): HideFinish? = queued {
        var firstTime = false
        var due = emptyList<String>()
        val p = progress.update { p ->
            firstTime = false
            due = emptyList()
            val record = p.hide?.toDomain()
            if (record == null || record.finished) return@update p
            val stats = HideRules.finished(p.dailyStats(), record)
            due = SpeciesUnlocks.due(content.species.species, p.foundSpecies, p.bestLevel, stats.total).map { it.id }
            firstTime = true
            p.withDaily(stats).copy(hide = record.copy(finished = true).toStored(), foundSpecies = p.foundSpecies + due)
        }
        val record = p.hide?.toDomain() ?: return@queued null
        // Every call: a crash between the save above and this insert is paid on the next 18.
        ledger.earnHideOnce(record.startedAtMs)
        HideFinish(record, p.dailyStats(), firstTime, due)
    }

    override suspend fun equip(speciesId: String) {
        queued { progress.update { it.copy(equipped = speciesId) } }
    }

    override suspend fun spendSquint(): SpendDecision = ledger.spend(Purchase.SQUINT)

    private fun enqueue(write: suspend () -> Unit) {
        writes.trySend(write)
    }

    /** Runs [block] in the write queue (after every write already queued) and waits for it. */
    private suspend fun <T> queued(block: suspend () -> T): T {
        val done = CompletableDeferred<T>()
        enqueue { done.completeWith(runCatching { block() }) }
        return done.await()
    }
}
