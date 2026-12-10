package com.simobr.spotthechameleon.core.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.simobr.spotthechameleon.core.domain.crickets.LedgerEntry
import com.simobr.spotthechameleon.core.domain.crickets.LedgerReason

/** One crickets ledger row: amount, reason, timeMs (kit decision). [id] is only the row key. */
@Entity(tableName = "ledger")
data class LedgerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Int,
    val reason: String,
    val timeMs: Long,
)

fun LedgerEntry.toEntity(): LedgerEntity = LedgerEntity(amount = amount, reason = reason.key, timeMs = timeMs)

fun LedgerEntity.toDomain(): LedgerEntry = LedgerEntry(amount, LedgerReason.fromKey(reason), timeMs)
