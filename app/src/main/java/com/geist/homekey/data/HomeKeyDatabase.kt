package com.geist.homekey.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

@Database(
    entities = [
        HouseGoalEntity::class,
        FinancialAccountEntity::class,
        SavedPropertyEntity::class,
        BudgetCategoryEntity::class,
        BudgetTransactionEntity::class,
        RecurringBillEntity::class,
        HouseDepositEntity::class,
        GoogleSyncAccountEntity::class,
        AppSettingEntity::class,
    ],
    version = 6,
    exportSchema = false,
)
abstract class HomeKeyDatabase : RoomDatabase() {

    abstract fun dao(): HomeKeyDao

    companion object {
        @Volatile
        private var INSTANCE: HomeKeyDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `financial_accounts` (
                        `id` TEXT NOT NULL,
                        `institutionName` TEXT NOT NULL,
                        `accountName` TEXT NOT NULL,
                        `maskLast4` TEXT NOT NULL,
                        `accountType` TEXT NOT NULL,
                        `currentBalance` REAL NOT NULL,
                        `creditLimitOrOriginalPrincipal` REAL NOT NULL,
                        `aprPercent` REAL NOT NULL,
                        `minimumMonthlyPayment` REAL NOT NULL,
                        `connectionSource` TEXT NOT NULL,
                        `externalAccountId` TEXT NOT NULL,
                        `includeInHouseFund` INTEGER NOT NULL,
                        `lastSyncedLabel` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_financial_accounts_externalAccountId` ON `financial_accounts` (`externalAccountId`)")
                db.execSQL("ALTER TABLE `budget_transactions` ADD COLUMN `accountId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `budget_transactions` ADD COLUMN `merchantRaw` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `budget_transactions` ADD COLUMN `sourceChannel` TEXT NOT NULL DEFAULT 'MANUAL'")
                db.execSQL("ALTER TABLE `budget_transactions` ADD COLUMN `externalSyncId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_budget_transactions_externalSyncId` ON `budget_transactions` (`externalSyncId`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `google_sync_accounts` ADD COLUMN `roleLabel` TEXT NOT NULL DEFAULT 'Personal'")
                db.execSQL("ALTER TABLE `google_sync_accounts` ADD COLUMN `authSource` TEXT NOT NULL DEFAULT 'native'")
                db.execSQL("ALTER TABLE `google_sync_accounts` ADD COLUMN `syncGmail` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `google_sync_accounts` ADD COLUMN `syncCalendar` INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `financial_accounts` ADD COLUMN `includeInBudgetAndCash` INTEGER NOT NULL DEFAULT 1")
                // Upgrade untouched sample accounts to Diamond Credit Union so sample blueprint honors Diamond-only mode
                db.execSQL(
                    "UPDATE `financial_accounts` SET `institutionName` = 'Diamond Credit Union' " +
                        "WHERE `id` LIKE '%_sample' AND `institutionName` IN ('Primary Bank', 'High-Yield Savings')"
                )
                // Automatically exclude any existing non-Diamond real account from money/cash totals
                db.execSQL(
                    "UPDATE `financial_accounts` SET `includeInBudgetAndCash` = 0, `includeInHouseFund` = 0 " +
                        "WHERE LOWER(`institutionName`) NOT LIKE '%diamond%' AND LOWER(`accountName`) NOT LIKE '%diamond%'"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `saved_properties` (
                        `id` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `listingUrl` TEXT NOT NULL,
                        `askingPrice` REAL NOT NULL,
                        `annualPropertyTax` REAL NOT NULL,
                        `monthlyHoa` REAL NOT NULL,
                        `bedrooms` INTEGER NOT NULL,
                        `bathrooms` REAL NOT NULL,
                        `sqft` INTEGER NOT NULL,
                        `prosNote` TEXT NOT NULL,
                        `consNote` TEXT NOT NULL,
                        `openHouseDateIso` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `budget_transactions` ADD COLUMN `isCleared` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `budget_transactions` ADD COLUMN `receiptUri` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `saved_properties` ADD COLUMN `tourPhotoUris` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `saved_properties` ADD COLUMN `tourChecklistCsv` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `saved_properties` ADD COLUMN `estimatedRepairCost` REAL NOT NULL DEFAULT 0.0")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `saved_properties` ADD COLUMN `roundTripCommuteMiles` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `saved_properties` ADD COLUMN `commuteDaysPerWeek` INTEGER NOT NULL DEFAULT 5")
                db.execSQL("ALTER TABLE `saved_properties` ADD COLUMN `heatingUtilityProfile` TEXT NOT NULL DEFAULT 'NATURAL_GAS'")
            }
        }

        fun getInstance(context: Context): HomeKeyDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HomeKeyDatabase::class.java,
                    "homekey_budget_vault.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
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

            // Fresh install: start completely clean (zero artificial accounts, bills, txs, deposits, or homes)
            if (existingSettings["seeded_v1"] != "true") {
                if (dao.getHouseGoal() == null) {
                    dao.upsertHouseGoal(
                        SeedData.zeroSlateHouseGoal().copy(
                            plannedMonthlyContribution = 0.0,
                            currentMonthlyRent = 0.0,
                            grossAnnualIncome = 0.0,
                            monthlyNetTakeHome = 0.0,
                            existingMonthlyDebts = 0.0,
                            moveInReserveAmount = 0.0,
                        )
                    )
                }
                if (dao.getAllCategories().isEmpty()) {
                    dao.upsertCategories(SeedData.defaultCategories())
                }
            }

            // One-time v1.7.0 purge: delete ALL artificial/sample rows from existing installs
            // while keeping every single real Diamond/Plaid account, tx, bill, property & link untouched.
            if (existingSettings["purgeArtificialSampleDataV170Done"] != "true") {
                dao.deleteSampleFinancialAccounts()
                dao.deleteSampleTransactions()
                dao.deleteSampleHouseDeposits()
                dao.deleteSampleRecurringBills()
                dao.deleteSampleProperties()

                val realAccounts = dao.getAllFinancialAccounts()
                val realHouseFundBalance = realAccounts
                    .filter { it.isDiamondAccount() && it.includeInBudgetAndCash && it.includeInHouseFund }
                    .sumOf { it.currentBalance.coerceAtLeast(0.0) }
                val realDiamondMinDebts = realAccounts
                    .filter { it.isDiamondAccount() && it.includeInBudgetAndCash && (it.accountType == "CREDIT_CARD" || it.accountType == "LOAN") }
                    .sumOf { it.minimumMonthlyPayment.coerceAtLeast(0.0) }
                val realIncomeTxs = dao.getAllTransactions()
                    .filter { it.type == "INCOME" && !it.accountId.endsWith("_sample") }
                val realMonthlyIncome = if (realIncomeTxs.isNotEmpty()) {
                    val distinctMonths = realIncomeTxs.map { it.monthKey }.distinct().size.coerceAtLeast(1)
                    realIncomeTxs.sumOf { it.amount } / distinctMonths
                } else {
                    0.0
                }

                val currentGoal = dao.getHouseGoal()
                if (currentGoal != null) {
                    val looksLikeSeededProfile =
                        (currentGoal.grossAnnualIncome == 132_000.0 && currentGoal.monthlyNetTakeHome == 7_600.0) ||
                            (currentGoal.currentMonthlyRent == 1_950.0 && currentGoal.existingMonthlyDebts == 385.0)
                    dao.upsertHouseGoal(
                        currentGoal.copy(
                            currentSavedAmount = realHouseFundBalance,
                            grossAnnualIncome = if (looksLikeSeededProfile) realMonthlyIncome * 12.0 else currentGoal.grossAnnualIncome,
                            monthlyNetTakeHome = if (looksLikeSeededProfile) realMonthlyIncome else currentGoal.monthlyNetTakeHome,
                            existingMonthlyDebts = if (looksLikeSeededProfile) realDiamondMinDebts else currentGoal.existingMonthlyDebts,
                            currentMonthlyRent = if (looksLikeSeededProfile) 0.0 else currentGoal.currentMonthlyRent,
                            plannedMonthlyContribution = if (looksLikeSeededProfile) 0.0 else currentGoal.plannedMonthlyContribution,
                        )
                    )
                }
            }

            val bundledCid = com.geist.homekey.network.PlaidBuildDefaults.defaultClientId()
            val bundledSec = com.geist.homekey.network.PlaidBuildDefaults.defaultSecret()
            val plaidBackfill = buildList {
                if (bundledCid.isNotBlank() && existingSettings["plaidClientId"].isNullOrBlank()) {
                    add(AppSettingEntity("plaidClientId", bundledCid))
                }
                if (bundledSec.isNotBlank() && existingSettings["plaidSecret"].isNullOrBlank()) {
                    add(AppSettingEntity("plaidSecret", bundledSec))
                }
            }

            val mergedSettings = SeedData.defaultSettings().filter { it.key !in existingSettings } +
                plaidBackfill +
                listOf(
                    AppSettingEntity("seeded_v1", "true"),
                    AppSettingEntity("seeded_accounts_v2", "true"),
                    AppSettingEntity("seeded_properties_v4", "true"),
                    AppSettingEntity("purgeArtificialSampleDataV170Done", "true"),
                )
            dao.upsertSettings(mergedSettings)
        }
    }
}
