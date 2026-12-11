package com.simobr.spotthechameleon.core.data.crickets

import androidx.room.withTransaction
import com.simobr.spotthechameleon.core.data.db.ChameleonDatabase
import com.simobr.spotthechameleon.core.data.db.toDomain
import com.simobr.spotthechameleon.core.data.db.toEntity
import com.simobr.spotthechameleon.core.domain.crickets.Crickets
import com.simobr.spotthechameleon.core.domain.crickets.LedgerEntry
import com.simobr.spotthechameleon.core.domain.crickets.LedgerReason
import com.simobr.spotthechameleon.core.domain.crickets.Mode
import com.simobr.spotthechameleon.core.domain.crickets.Purchase
import com.simobr.spotthechameleon.core.domain.crickets.SpendDecision
import com.simobr.spotthechameleon.core.domain.run.RunState
import com.simobr.spotthechameleon.core.domain.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The crickets ledger. Balance and owned modes are derived (SUM / unlock_* rows), never stored.
 * Every rule comes from [Crickets]; this class only reads and inserts rows.
 */
@Singleton
class CricketsRepository @Inject constructor(
    private val db: ChameleonDatabase,
    private val clock: Clock,
) {
    private val dao = db.ledgerDao()

    val balance: Flow<Int> = dao.observeSum().map(Crickets::balanceOfSum)

    val modes: Flow<Set<Mode>> = dao.observeReasons().map { keys -> Crickets.modesOf(reasonsOf(keys)) }

    /** Every row this build knows (balance is SUM over all rows, so unknown ones still count there). */
    val entries: Flow<List<LedgerEntry>> = dao.observeAll().map { rows -> rows.mapNotNull { it.toDomain() } }

    /** The install +6: one transaction, inserted only if no install row exists. True if inserted. */
    suspend fun ensureInstallGrant(): Boolean = db.withTransaction {
        val row = Crickets.installGrant(dao.hasReason(LedgerReason.INSTALL.key), clock.nowMs())
        if (row != null) dao.insert(row.toEntity())
        row != null
    }

    /** floor(levels cleared ÷ 2) for a finished Hunt run; null when it earns nothing. */
    suspend fun earnHunt(over: RunState.Over): LedgerEntry? =
        Crickets.huntEarn(over.levelsCleared, clock.nowMs())?.also { dao.insert(it.toEntity()) }

    /** L11: floor(found ÷ 2) for a finished Speed run; null when it earns nothing. */
    suspend fun earnSpeed(found: Int): LedgerEntry? =
        Crickets.speedEarn(found, clock.nowMs())?.also { dao.insert(it.toEntity()) }

    /** Today's Hide finished or left. */
    suspend fun earnHide(): LedgerEntry = Crickets.hideEarn(clock.nowMs()).also { dao.insert(it.toEntity()) }

    /**
     * Today's Hide finished or left, once per hide: one transaction that inserts the +10 only if
     * no hide row was written since the hide started ([startedAtMs]). Calling it again (18 opened
     * again, or after a crash between the hide's save and this insert) pays nothing more.
     * True if inserted.
     */
    suspend fun earnHideOnce(startedAtMs: Long): Boolean = db.withTransaction {
        val paid = dao.hasReasonSince(LedgerReason.HIDE.key, startedAtMs)
        if (!paid) dao.insert(Crickets.hideEarn(maxOf(clock.nowMs(), startedAtMs)).toEntity())
        !paid
    }

    /** Call only from onUserEarnedReward. */
    suspend fun earnRewarded(): LedgerEntry = Crickets.rewardedEarn(clock.nowMs()).also { dao.insert(it.toEntity()) }

    /**
     * One transaction: read SUM and the unlock rows, let [Crickets.spend] decide, insert the row if
     * allowed. The spend row is the purchase (an unlock_* row is the unlock).
     */
    suspend fun spend(purchase: Purchase): SpendDecision = db.withTransaction {
        val decision = Crickets.spend(
            balance = Crickets.balanceOfSum(dao.sum()),
            unlocked = Crickets.modesOf(reasonsOf(dao.reasons())),
            purchase = purchase,
            nowMs = clock.nowMs(),
        )
        if (decision is SpendDecision.Allowed) dao.insert(decision.entry.toEntity())
        decision
    }

    private fun reasonsOf(keys: List<String>): Set<LedgerReason> = keys.mapNotNullTo(HashSet(), LedgerReason::fromKey)
}
