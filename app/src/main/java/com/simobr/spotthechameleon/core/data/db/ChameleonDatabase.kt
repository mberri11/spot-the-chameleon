package com.simobr.spotthechameleon.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Room holds only the crickets ledger. Schema JSON is exported to app/schemas/ and committed;
 * from version 1 on every schema change needs a Migration (and a MigrationTestHelper test).
 */
@Database(entities = [LedgerEntity::class], version = 1, exportSchema = true)
abstract class ChameleonDatabase : RoomDatabase() {
    abstract fun ledgerDao(): LedgerDao

    companion object {
        const val NAME = "chameleon.db"
    }
}
