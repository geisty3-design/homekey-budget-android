package com.geist.homekey.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HomeKeyDao {

    // House Goal
    @Query("SELECT * FROM house_goal WHERE id = 'primary' LIMIT 1")
    fun observeHouseGoal(): Flow<HouseGoalEntity?>

    @Query("SELECT * FROM house_goal WHERE id = 'primary' LIMIT 1")
    suspend fun getHouseGoal(): HouseGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHouseGoal(goal: HouseGoalEntity)

    // Linked Financial Accounts
    @Query("SELECT * FROM financial_accounts ORDER BY accountType ASC, currentBalance DESC")
    fun observeFinancialAccounts(): Flow<List<FinancialAccountEntity>>

    @Query("SELECT * FROM financial_accounts ORDER BY accountType ASC, currentBalance DESC")
    suspend fun getAllFinancialAccounts(): List<FinancialAccountEntity>

    @Query("SELECT * FROM financial_accounts WHERE externalAccountId = :externalId AND externalAccountId != '' LIMIT 1")
    suspend fun getAccountByExternalId(externalId: String): FinancialAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFinancialAccount(account: FinancialAccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFinancialAccounts(accounts: List<FinancialAccountEntity>)

    @Query("DELETE FROM financial_accounts WHERE id = :id")
    suspend fun deleteFinancialAccount(id: String)

    @Query("DELETE FROM financial_accounts")
    suspend fun clearAllFinancialAccounts()

    // Budget Categories
    @Query("SELECT * FROM budget_categories ORDER BY sortOrder ASC, name ASC")
    fun observeCategories(): Flow<List<BudgetCategoryEntity>>

    @Query("SELECT * FROM budget_categories ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllCategories(): List<BudgetCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: BudgetCategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<BudgetCategoryEntity>)

    @Query("DELETE FROM budget_categories WHERE id = :id")
    suspend fun deleteCategory(id: String)

    @Query("DELETE FROM budget_categories")
    suspend fun clearAllCategories()

    // Transactions
    @Query("SELECT * FROM budget_transactions ORDER BY dateIso DESC, updatedAt DESC")
    fun observeAllTransactions(): Flow<List<BudgetTransactionEntity>>

    @Query("SELECT * FROM budget_transactions WHERE monthKey = :monthKey ORDER BY dateIso DESC, updatedAt DESC")
    suspend fun getTransactionsForMonth(monthKey: String): List<BudgetTransactionEntity>

    @Query("SELECT * FROM budget_transactions ORDER BY dateIso DESC, updatedAt DESC")
    suspend fun getAllTransactions(): List<BudgetTransactionEntity>

    @Query("SELECT externalSyncId FROM budget_transactions WHERE externalSyncId != ''")
    suspend fun getAllExternalTransactionSyncIds(): List<String>

    @Query("SELECT COUNT(*) FROM budget_transactions WHERE pendingCloudSync = 1")
    fun observePendingSyncCount(): Flow<Int>

    @Query("UPDATE budget_transactions SET pendingCloudSync = 0 WHERE pendingCloudSync = 1")
    suspend fun markAllTransactionsSynced()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(tx: BudgetTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactions(txs: List<BudgetTransactionEntity>)

    @Query("DELETE FROM budget_transactions WHERE id = :id")
    suspend fun deleteTransaction(id: String)

    @Query("DELETE FROM budget_transactions WHERE externalSyncId = :externalSyncId")
    suspend fun deleteTransactionByExternalSyncId(externalSyncId: String)

    @Query("DELETE FROM budget_transactions")
    suspend fun clearAllTransactions()

    // Recurring Bills
    @Query("SELECT * FROM recurring_bills ORDER BY dueDayOfMonth ASC, title ASC")
    fun observeRecurringBills(): Flow<List<RecurringBillEntity>>

    @Query("SELECT * FROM recurring_bills ORDER BY dueDayOfMonth ASC, title ASC")
    suspend fun getAllRecurringBills(): List<RecurringBillEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecurringBill(bill: RecurringBillEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecurringBills(bills: List<RecurringBillEntity>)

    @Query("DELETE FROM recurring_bills WHERE id = :id")
    suspend fun deleteRecurringBill(id: String)

    @Query("DELETE FROM recurring_bills")
    suspend fun clearAllRecurringBills()

    // House Deposits Ledger
    @Query("SELECT * FROM house_deposits ORDER BY dateIso DESC, updatedAt DESC")
    fun observeHouseDeposits(): Flow<List<HouseDepositEntity>>

    @Query("SELECT * FROM house_deposits ORDER BY dateIso DESC, updatedAt DESC")
    suspend fun getAllHouseDeposits(): List<HouseDepositEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHouseDeposit(deposit: HouseDepositEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHouseDeposits(deposits: List<HouseDepositEntity>)

    @Query("DELETE FROM house_deposits WHERE id = :id")
    suspend fun deleteHouseDeposit(id: String)

    @Query("DELETE FROM house_deposits")
    suspend fun clearAllHouseDeposits()

    // Google Cloud Sync Accounts
    @Query("SELECT * FROM google_sync_accounts ORDER BY addedAt DESC")
    fun observeGoogleAccounts(): Flow<List<GoogleSyncAccountEntity>>

    @Query("SELECT * FROM google_sync_accounts ORDER BY addedAt DESC")
    suspend fun getAllGoogleAccounts(): List<GoogleSyncAccountEntity>

    @Query("SELECT * FROM google_sync_accounts WHERE email = :email LIMIT 1")
    suspend fun getGoogleAccount(email: String): GoogleSyncAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoogleAccount(account: GoogleSyncAccountEntity)

    @Query("DELETE FROM google_sync_accounts WHERE email = :email")
    suspend fun deleteGoogleAccount(email: String)

    // Saved Homes Shortlist (Zillow / Redfin / Open House Grader)
    @Query("SELECT * FROM saved_properties ORDER BY askingPrice ASC, updatedAt DESC")
    fun observeSavedProperties(): Flow<List<SavedPropertyEntity>>

    @Query("SELECT * FROM saved_properties ORDER BY askingPrice ASC, updatedAt DESC")
    suspend fun getAllSavedProperties(): List<SavedPropertyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedProperty(property: SavedPropertyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedProperties(properties: List<SavedPropertyEntity>)

    @Query("DELETE FROM saved_properties WHERE id = :id")
    suspend fun deleteSavedProperty(id: String)

    @Query("DELETE FROM saved_properties")
    suspend fun clearAllSavedProperties()

    // App Settings
    @Query("SELECT * FROM app_settings")
    fun observeSettings(): Flow<List<AppSettingEntity>>

    @Query("SELECT * FROM app_settings")
    suspend fun getAllSettings(): List<AppSettingEntity>

    @Query("SELECT value FROM app_settings WHERE key = :key LIMIT 1")
    suspend fun getSettingValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetting(setting: AppSettingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: List<AppSettingEntity>)

    // Surgical Artificial / Sample Data Purge (keeps 100% of real user/Plaid/Diamond data)
    @Query("DELETE FROM financial_accounts WHERE id LIKE '%_sample' OR LOWER(lastSyncedLabel) LIKE '%sample%'")
    suspend fun deleteSampleFinancialAccounts(): Int

    @Query(
        "DELETE FROM budget_transactions WHERE accountId LIKE '%_sample' OR id IN (" +
            "'tx_paycheck_1','tx_rent_1','tx_groc_1','tx_dining_1','tx_sub_1'," +
            "'tx_gas_1','tx_util_1','tx_paycheck_2','tx_house_1')"
    )
    suspend fun deleteSampleTransactions(): Int

    @Query("DELETE FROM house_deposits WHERE id LIKE 'dep_seed_%'")
    suspend fun deleteSampleHouseDeposits(): Int

    @Query(
        "DELETE FROM recurring_bills WHERE id IN (" +
            "'bill_rent','bill_electric','bill_fiber','bill_car_loan','bill_streaming')"
    )
    suspend fun deleteSampleRecurringBills(): Int

    @Query("DELETE FROM saved_properties WHERE id LIKE 'prop_sample_%'")
    suspend fun deleteSampleProperties(): Int
}
