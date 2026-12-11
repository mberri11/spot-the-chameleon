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

/** Null for a row whose reason this build does not know (a debug build's test rows). */
fun LedgerEntity.toDomain(): LedgerEntry? = LedgerReason.fromKey(reason)?.let { LedgerEntry(amount, it, timeMs) }
