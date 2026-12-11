package com.simobr.spotthechameleon.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Insert-only: rows are never updated or deleted (Reset progress uses clearAllTables). */
@Dao
interface LedgerDao {
    @Insert
    suspend fun insert(entry: LedgerEntity): Long

    @Query("SELECT COALESCE(SUM(amount), 0) FROM ledger")
    suspend fun sum(): Int

    @Query("SELECT COALESCE(SUM(amount), 0) FROM ledger")
    fun observeSum(): Flow<Int>

    @Query("SELECT DISTINCT reason FROM ledger")
    suspend fun reasons(): List<String>

    @Query("SELECT DISTINCT reason FROM ledger")
    fun observeReasons(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM ledger WHERE reason = :reason)")
    suspend fun hasReason(reason: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM ledger WHERE reason = :reason AND timeMs >= :sinceMs)")
    suspend fun hasReasonSince(reason: String, sinceMs: Long): Boolean

    @Query("SELECT * FROM ledger ORDER BY id")
    fun observeAll(): Flow<List<LedgerEntity>>
}
