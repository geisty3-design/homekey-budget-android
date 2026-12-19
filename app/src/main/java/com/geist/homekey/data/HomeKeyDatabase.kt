package com.geist.homekey.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

@Database(
    entities = [
        HouseGoalEntity::class,
        BudgetCategoryEntity::class,
        BudgetTransactionEntity::class,
        RecurringBillEntity::class,
        HouseDepositEntity::class,
        GoogleSyncAccountEntity::class,
        AppSettingEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class HomeKeyDatabase : RoomDatabase() {

    abstract fun dao(): HomeKeyDao

    companion object {
        @Volatile
        private var INSTANCE: HomeKeyDatabase? = null

        fun getInstance(context: Context): HomeKeyDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HomeKeyDatabase::class.java,
                    "homekey_budget_vault.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    ensureSeeded(instance.dao())
                }
                instance
            }
        }

        suspend fun ensureSeeded(dao: HomeKeyDao) {
            val existingSettings = dao.getAllSettings().associate { it.key to it.value }
            if (existingSettings["seeded_v1"] == "true") return

            val today = LocalDate.now()
            val ym = YearMonth.from(today).toString()

            if (dao.getHouseGoal() == null) {
                dao.upsertHouseGoal(SeedData.defaultHouseGoal())
            }
            if (dao.getAllCategories().isEmpty()) {
                dao.upsertCategories(SeedData.defaultCategories())
            }
            if (dao.getAllRecurringBills().isEmpty()) {
                dao.upsertRecurringBills(SeedData.defaultRecurringBills(ym))
            }
            if (dao.getAllHouseDeposits().isEmpty()) {
                dao.upsertHouseDeposits(SeedData.defaultHouseDeposits(today))
            }
            if (dao.getAllTransactions().isEmpty()) {
                dao.upsertTransactions(SeedData.defaultSampleTransactions(today))
            }
            val mergedSettings = SeedData.defaultSettings().filter { it.key !in existingSettings } +
                AppSettingEntity("seeded_v1", "true")
            dao.upsertSettings(mergedSettings)
        }
    }
}
