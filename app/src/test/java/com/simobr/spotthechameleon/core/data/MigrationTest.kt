package com.simobr.spotthechameleon.core.data

import android.app.Application
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.simobr.spotthechameleon.core.data.db.ChameleonDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Opens schema v1 from app/schemas. Every later version adds its Migration test here. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), ChameleonDatabase::class.java)

    @Test
    fun opensVersion1() {
        helper.createDatabase(DB, 1).use { db ->
            db.execSQL("INSERT INTO ledger (amount, reason, timeMs) VALUES (6, 'install', 1)")
            db.query("SELECT SUM(amount) FROM ledger").use { c ->
                c.moveToFirst()
                assertEquals(6, c.getInt(0))
            }
            assertEquals(1, db.version)
        }
    }

    private companion object {
        const val DB = "migration-test"
    }
}
