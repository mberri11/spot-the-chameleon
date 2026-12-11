package com.simobr.spotthechameleon.debug

import com.simobr.spotthechameleon.core.data.db.ChameleonDatabase
import com.simobr.spotthechameleon.core.data.db.LedgerEntity
import com.simobr.spotthechameleon.core.domain.time.Clock
import javax.inject.Inject

/**
 * Debug builds only: +10 crickets as a ledger row with reason "debug", to try the Speed unlock (22)
 * on a phone. Main code does not know this reason: the row counts in SUM (the balance) but is no
 * earn, spend or unlock. Release builds do not contain this class, so they never write one.
 */
class DebugCrickets @Inject constructor(
    private val db: ChameleonDatabase,
    private val clock: Clock,
) {
    suspend fun addTen() {
        db.ledgerDao().insert(LedgerEntity(amount = AMOUNT, reason = REASON, timeMs = clock.nowMs()))
    }

    companion object {
        const val REASON = "debug"
        const val AMOUNT = 10
    }
}
