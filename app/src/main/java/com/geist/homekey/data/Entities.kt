package com.geist.homekey.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "house_goal")
data class HouseGoalEntity(
    @PrimaryKey val id: String = "primary",
    val goalName: String = "Our Future House Fund",
    val targetHomePrice: Double = 425_000.0,
    val downPaymentPercent: Double = 20.0,
    val closingCostPercent: Double = 3.5,
    val moveInReserveAmount: Double = 10_000.0,
    val currentSavedAmount: Double = 24_500.0,
    val plannedMonthlyContribution: Double = 1_450.0,
    val hysaApyPercent: Double = 4.35,
    val targetBuyDateIso: String = "2029-06-01",
    val currentMonthlyRent: Double = 1_950.0,
    val grossAnnualIncome: Double = 132_000.0,
    val monthlyNetTakeHome: Double = 7_600.0,
    val existingMonthlyDebts: Double = 385.0,
    val mortgageRate30Yr: Double = 6.38,
    val mortgageRate15Yr: Double = 5.72,
    val loanTermYears: Int = 30,
    val propertyTaxRatePercent: Double = 1.35,
    val homeInsuranceAnnual: Double = 1_680.0,
    val hoaMonthly: Double = 0.0,
    val pmiRatePercent: Double = 0.55,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "financial_accounts",
    indices = [Index(value = ["externalAccountId"])]
)
data class FinancialAccountEntity(
    @PrimaryKey val id: String,
    val institutionName: String,
    val accountName: String,
    val maskLast4: String = "",
    val accountType: String, // CHECKING | HOUSE_HYSA | EMERGENCY_SAVINGS | CREDIT_CARD | LOAN | INVESTMENT
    val currentBalance: Double,
    val creditLimitOrOriginalPrincipal: Double = 0.0,
    val aprPercent: Double = 0.0,
    val minimumMonthlyPayment: Double = 0.0,
    val connectionSource: String = "MANUAL", // PLAID | CSV_OFX | PIXEL_ALERTS | GMAIL_ALERTS | MANUAL
    val externalAccountId: String = "",
    val includeInHouseFund: Boolean = false,
    val includeInBudgetAndCash: Boolean = true,
    val lastSyncedLabel: String = "Manual entry",
    val updatedAt: Long = System.currentTimeMillis(),
) {
    fun isDiamondAccount(): Boolean =
        institutionName.contains("diamond", ignoreCase = true) ||
            accountName.contains("diamond", ignoreCase = true)
}

@Entity(tableName = "saved_properties")
data class SavedPropertyEntity(
    @PrimaryKey val id: String,
    val address: String,
    val listingUrl: String = "",
    val askingPrice: Double,
    val annualPropertyTax: Double = 0.0, // 0 = use goal propertyTaxRatePercent
    val monthlyHoa: Double = 0.0,
    val bedrooms: Int = 3,
    val bathrooms: Double = 2.0,
    val sqft: Int = 1_950,
    val prosNote: String = "",
    val consNote: String = "",
    val openHouseDateIso: String = "",
    val tourPhotoUris: String = "",
    val tourChecklistCsv: String = "",
    val estimatedRepairCost: Double = 0.0,
    val roundTripCommuteMiles: Double = 0.0,
    val commuteDaysPerWeek: Int = 5,
    val heatingUtilityProfile: String = "NATURAL_GAS", // NATURAL_GAS | HEAT_PUMP | ELECTRIC_BASEBOARD | HEATING_OIL
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "budget_categories")
data class BudgetCategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val groupType: String, // NEED | WANT | DEBT
    val monthlyLimit: Double,
    val iconKey: String,
    val colorHex: String,
    val sortOrder: Int,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "budget_transactions",
    indices = [
        Index(value = ["monthKey"]),
        Index(value = ["categoryId"]),
        Index(value = ["externalSyncId"]),
    ]
)
data class BudgetTransactionEntity(
    @PrimaryKey val id: String,
    val dateIso: String,   // YYYY-MM-DD
    val monthKey: String,  // YYYY-MM
    val type: String,      // EXPENSE | INCOME | HOUSE_DEPOSIT
    val categoryId: String,
    val title: String,
    val amount: Double,
    val note: String = "",
    val accountId: String = "",
    val merchantRaw: String = "",
    val sourceChannel: String = "MANUAL", // MANUAL | PLAID | CSV_OFX | PIXEL_NOTIFICATION | GMAIL_RECEIPT
    val externalSyncId: String = "",
    val isRecurringGenerated: Boolean = false,
    val pendingCloudSync: Boolean = true,
    val isCleared: Boolean = true,
    val receiptUri: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "recurring_bills")
data class RecurringBillEntity(
    @PrimaryKey val id: String,
    val title: String,
    val categoryId: String,
    val amount: Double,
    val dueDayOfMonth: Int,
    val autoPay: Boolean = true,
    val lastPaidMonthKey: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "house_deposits")
data class HouseDepositEntity(
    @PrimaryKey val id: String,
    val dateIso: String,
    val sourceType: String, // MONTHLY_CONTRIBUTION | BUDGET_SWEEP | WINDFALL | HYSA_INTEREST | INITIAL_BALANCE | ACCOUNT_SYNC
    val title: String,
    val amount: Double,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "google_sync_accounts")
data class GoogleSyncAccountEntity(
    @PrimaryKey val email: String,
    val displayName: String,
    val roleLabel: String = "Personal", // Personal | Family | Bills | Work
    val authSource: String = "native",  // native | oauth | pixel_calendar
    val accessToken: String,
    val refreshToken: String,
    val tokenExpiresAt: Long,
    val syncGmail: Boolean = true,
    val syncCalendar: Boolean = true,
    val autoSyncEnabled: Boolean = true,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey val key: String,
    val value: String,
)
