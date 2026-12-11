package com.simobr.spotthechameleon.core.data.hide

import com.simobr.spotthechameleon.core.data.progress.Progress
import com.simobr.spotthechameleon.core.domain.content.SpeciesEntry
import com.simobr.spotthechameleon.core.domain.crickets.Crickets
import com.simobr.spotthechameleon.core.domain.crickets.Purchase
import com.simobr.spotthechameleon.core.domain.crickets.SpendDecision
import com.simobr.spotthechameleon.core.domain.hide.DailyStats
import com.simobr.spotthechameleon.core.domain.hide.HideRecord
import com.simobr.spotthechameleon.core.domain.hide.HideRules
import com.simobr.spotthechameleon.core.domain.fieldguide.SpeciesUnlocks
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.LocalDate

/**
 * A hide kept in memory only: the debug Hide lab (any date, real progress untouched) and tests.
 * Same rules as [StoredHideBook]; "today" is [today]. Its crickets start at [crickets] and its
 * Field Guide holds only the starter species.
 */
class MemoryHideBook(
    private val today: LocalDate,
    private val species: List<SpeciesEntry>,
    stats: DailyStats = DailyStats(),
    crickets: Int = 0,
    private val equipped: String = Progress.DEFAULT_EQUIPPED,
) : HideBook {

    private data class State(
        val record: HideRecord? = null,
        val stats: DailyStats,
        val balance: Int,
        val found: Set<String> = setOf(Progress.STARTER_SPECIES),
        val paidFor: Set<Long> = emptySet(),
    )

    private val state = MutableStateFlow(State(stats = stats, balance = crickets))

    override fun today(): LocalDate = today

    override val snapshot: Flow<HideSnapshot> = state.map { HideSnapshot(today, it.record, it.stats, equipped) }

    override val crickets: Flow<Int> = state.map { it.balance }

    override suspend fun start(date: LocalDate): HideRecord? {
        val record = HideRules.started(date, startedAt(date))
        var created = false
        state.update { s ->
            created = HideRules.canStart(s.record, date)
            if (created) s.copy(record = record) else s
        }
        return record.takeIf { created }
    }

    override fun recordBoard(date: LocalDate, found: Boolean) {
        state.update { it.copy(record = HideRules.afterBoard(it.record, date, found)) }
    }

    override suspend fun finish(): HideFinish? {
        var firstTime = false
        var due = emptyList<String>()
        state.update { s ->
            firstTime = false
            due = emptyList()
            val record = s.record
            if (record == null || record.finished) return@update s
            val stats = HideRules.finished(s.stats, record)
            due = SpeciesUnlocks.due(species, s.found, levelReached = 0, hides = stats.total).map { it.id }
            firstTime = true
            s.copy(record = record.copy(finished = true), stats = stats, found = s.found + due)
        }
        val s = state.updateAndGetReward()
        val record = s.record ?: return null
        return HideFinish(record, s.stats, firstTime, due)
    }

    /** The lab never changes the real equipped species. */
    override suspend fun equip(speciesId: String) = Unit

    override suspend fun spendSquint(): SpendDecision {
        var decision: SpendDecision = SpendDecision.TooFewCrickets
        state.update { s ->
            decision = Crickets.spend(s.balance, emptySet(), Purchase.SQUINT, nowMs = 0)
            val row = decision as? SpendDecision.Allowed
            if (row != null) s.copy(balance = s.balance + row.entry.amount) else s
        }
        return decision
    }

    /** The +10 once per hide (keyed by its start, as the ledger is). */
    private fun MutableStateFlow<State>.updateAndGetReward(): State {
        update { s ->
            val record = s.record
            if (record == null || !record.finished || record.startedAtMs in s.paidFor) s
            else s.copy(balance = s.balance + Crickets.HIDE_REWARD, paidFor = s.paidFor + record.startedAtMs)
        }
        return value
    }

    /** A stable start key per date (memory has no wall clock to share with a ledger). */
    private fun startedAt(date: LocalDate): Long = date.toEpochDay()
}
