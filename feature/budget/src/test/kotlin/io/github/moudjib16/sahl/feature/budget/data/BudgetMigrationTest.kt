package io.github.moudjib16.sahl.feature.budget.data

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BudgetMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation = InstrumentationRegistry.getInstrumentation(),
        file = ApplicationProvider.getApplicationContext<Context>().getDatabasePath(NAME),
        driver = AndroidSQLiteDriver(),
        databaseClass = BudgetDatabase::class,
    )

    @Test
    fun version1BalancesSurviveTheUpgrade() = runTest {
        helper.createDatabase(1).use { db ->
            db.execSQL("INSERT INTO accounts (id, name, type, initialBalanceMinor, archived) VALUES (1, 'Cash', 'CASH', 1000, 0)")
            db.execSQL("INSERT INTO categories (id, name, type, icon, color, archived) VALUES (1, 'Food', 'EXPENSE', 'food', 0, 0)")
            db.execSQL(
                "INSERT INTO transactions (id, accountId, categoryId, amountMinor, type, date, note, createdAt) " +
                    "VALUES (1, 1, 1, 250, 'EXPENSE', 20000, NULL, 500)",
            )
        }
        helper.runMigrationsAndValidate(2).close()

        val database = Room.databaseBuilder(ApplicationProvider.getApplicationContext(), BudgetDatabase::class.java, NAME).build()
        try {
            assertEquals(listOf(750L), database.accountDao().observeWithBalances().first().map { it.balanceMinor })
            assertEquals(emptyList<Transfer>(), database.transferDao().getAll())
            assertEquals(emptyList<Recurring>(), database.recurringDao().getAll())
        } finally {
            database.close()
        }
    }

    private companion object {
        const val NAME = "migration-test.db"
    }
}
