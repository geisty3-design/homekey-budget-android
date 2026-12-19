package com.geist.homekey.data

import java.time.LocalDate
import java.time.YearMonth

object SeedData {

    fun defaultHouseGoal(): HouseGoalEntity = HouseGoalEntity(
        id = "primary",
        goalName = "Our Future House Fund",
        targetHomePrice = 425_000.0,
        downPaymentPercent = 20.0,
        closingCostPercent = 3.5,
        moveInReserveAmount = 10_000.0,
        currentSavedAmount = 24_500.0,
        plannedMonthlyContribution = 1_450.0,
        hysaApyPercent = 4.35,
        targetBuyDateIso = LocalDate.now().plusMonths(36).withDayOfMonth(1).toString(),
        currentMonthlyRent = 1_950.0,
        grossAnnualIncome = 132_000.0,
        monthlyNetTakeHome = 7_600.0,
        existingMonthlyDebts = 385.0,
        mortgageRate30Yr = 6.38,
        mortgageRate15Yr = 5.72,
        loanTermYears = 30,
        propertyTaxRatePercent = 1.35,
        homeInsuranceAnnual = 1_680.0,
        hoaMonthly = 0.0,
        pmiRatePercent = 0.55,
    )

    fun zeroSlateHouseGoal(): HouseGoalEntity = defaultHouseGoal().copy(
        currentSavedAmount = 0.0,
        plannedMonthlyContribution = 1_000.0,
    )

    fun defaultCategories(): List<BudgetCategoryEntity> = listOf(
        BudgetCategoryEntity(
            id = "cat_rent",
            name = "Rent & Housing",
            groupType = "NEED",
            monthlyLimit = 1_950.0,
            iconKey = "home",
            colorHex = "#2E7D5B",
            sortOrder = 1,
        ),
        BudgetCategoryEntity(
            id = "cat_groceries",
            name = "Groceries & Household",
            groupType = "NEED",
            monthlyLimit = 780.0,
            iconKey = "groceries",
            colorHex = "#388E3C",
            sortOrder = 2,
        ),
        BudgetCategoryEntity(
            id = "cat_utilities",
            name = "Utilities, Fiber & Mobile",
            groupType = "NEED",
            monthlyLimit = 340.0,
            iconKey = "utilities",
            colorHex = "#00796B",
            sortOrder = 3,
        ),
        BudgetCategoryEntity(
            id = "cat_transport",
            name = "Gas, Auto & Transit",
            groupType = "NEED",
            monthlyLimit = 420.0,
            iconKey = "car",
            colorHex = "#0288D1",
            sortOrder = 4,
        ),
        BudgetCategoryEntity(
            id = "cat_debt",
            name = "Loans & Debt Paydown",
            groupType = "DEBT",
            monthlyLimit = 385.0,
            iconKey = "debt",
            colorHex = "#5C6BC0",
            sortOrder = 5,
        ),
        BudgetCategoryEntity(
            id = "cat_dining",
            name = "Dining Out & Coffee",
            groupType = "WANT",
            monthlyLimit = 480.0,
            iconKey = "dining",
            colorHex = "#D97706",
            sortOrder = 6,
        ),
        BudgetCategoryEntity(
            id = "cat_shopping",
            name = "Shopping & Gear",
            groupType = "WANT",
            monthlyLimit = 360.0,
            iconKey = "shopping",
            colorHex = "#C2410C",
            sortOrder = 7,
        ),
        BudgetCategoryEntity(
            id = "cat_subscriptions",
            name = "Streaming & Subscriptions",
            groupType = "WANT",
            monthlyLimit = 145.0,
            iconKey = "subscriptions",
            colorHex = "#7C3AED",
            sortOrder = 8,
        ),
        BudgetCategoryEntity(
            id = "cat_fun",
            name = "Entertainment & Weekend",
            groupType = "WANT",
            monthlyLimit = 280.0,
            iconKey = "fun",
            colorHex = "#DB2777",
            sortOrder = 9,
        ),
    )

    fun defaultRecurringBills(currentMonthKey: String): List<RecurringBillEntity> = listOf(
        RecurringBillEntity(
            id = "bill_rent",
            title = "Monthly Apartment Rent",
            categoryId = "cat_rent",
            amount = 1_950.0,
            dueDayOfMonth = 1,
            autoPay = true,
            lastPaidMonthKey = currentMonthKey,
        ),
        RecurringBillEntity(
            id = "bill_electric",
            title = "Electric & Gas Utility",
            categoryId = "cat_utilities",
            amount = 165.0,
            dueDayOfMonth = 12,
            autoPay = true,
            lastPaidMonthKey = currentMonthKey,
        ),
        RecurringBillEntity(
            id = "bill_fiber",
            title = "Fiber Internet & Pixel Plan",
            categoryId = "cat_utilities",
            amount = 145.0,
            dueDayOfMonth = 18,
            autoPay = true,
            lastPaidMonthKey = "",
        ),
        RecurringBillEntity(
            id = "bill_car_loan",
            title = "Auto Payment",
            categoryId = "cat_debt",
            amount = 385.0,
            dueDayOfMonth = 22,
            autoPay = true,
            lastPaidMonthKey = "",
        ),
        RecurringBillEntity(
            id = "bill_streaming",
            title = "Streaming & Cloud Bundle",
            categoryId = "cat_subscriptions",
            amount = 64.0,
            dueDayOfMonth = 25,
            autoPay = true,
            lastPaidMonthKey = "",
        ),
    )

    fun defaultHouseDeposits(today: LocalDate = LocalDate.now()): List<HouseDepositEntity> = listOf(
        HouseDepositEntity(
            id = "dep_seed_base",
            dateIso = today.minusMonths(2).withDayOfMonth(1).toString(),
            sourceType = "INITIAL_BALANCE",
            title = "High-Yield House Savings Vault",
            amount = 21_515.0,
            note = "Existing house down-payment HYSA balance",
        ),
        HouseDepositEntity(
            id = "dep_seed_prev",
            dateIso = today.minusMonths(1).withDayOfMonth(15).toString(),
            sourceType = "MONTHLY_CONTRIBUTION",
            title = "Paycheck Auto-Sweep to House HYSA",
            amount = 1_450.0,
            note = "Scheduled monthly house contribution",
        ),
        HouseDepositEntity(
            id = "dep_seed_int",
            dateIso = today.minusMonths(1).withDayOfMonth(28).toString(),
            sourceType = "HYSA_INTEREST",
            title = "HYSA Monthly Interest Dividend",
            amount = 85.0,
            note = "4.35% APY compound interest",
        ),
        HouseDepositEntity(
            id = "dep_seed_curr",
            dateIso = today.withDayOfMonth(minOf(today.dayOfMonth, 15)).toString(),
            sourceType = "MONTHLY_CONTRIBUTION",
            title = "This Month's House Fund Transfer",
            amount = 1_450.0,
            note = "On-track monthly transfer",
        ),
    )

    fun defaultSampleTransactions(today: LocalDate = LocalDate.now()): List<BudgetTransactionEntity> {
        val ym = YearMonth.from(today).toString()
        val d1 = today.withDayOfMonth(1).toString()
        val d3 = today.withDayOfMonth(minOf(3, today.dayOfMonth)).toString()
        val d5 = today.withDayOfMonth(minOf(5, today.dayOfMonth)).toString()
        val d8 = today.withDayOfMonth(minOf(8, today.dayOfMonth)).toString()
        val d12 = today.withDayOfMonth(minOf(12, today.dayOfMonth)).toString()
        val d15 = today.withDayOfMonth(minOf(15, today.dayOfMonth)).toString()
        return listOf(
            BudgetTransactionEntity(
                id = "tx_paycheck_1",
                dateIso = d1,
                monthKey = ym,
                type = "INCOME",
                categoryId = "income",
                title = "Paycheck #1 (Net Take-Home)",
                amount = 3_800.0,
                note = "Direct deposit",
                pendingCloudSync = false,
            ),
            BudgetTransactionEntity(
                id = "tx_rent_1",
                dateIso = d1,
                monthKey = ym,
                type = "EXPENSE",
                categoryId = "cat_rent",
                title = "Monthly Apartment Rent",
                amount = 1_950.0,
                isRecurringGenerated = true,
                pendingCloudSync = false,
            ),
            BudgetTransactionEntity(
                id = "tx_groc_1",
                dateIso = d3,
                monthKey = ym,
                type = "EXPENSE",
                categoryId = "cat_groceries",
                title = "Weekly Grocery Run",
                amount = 194.50,
                note = "Meal prep & pantry staples",
                pendingCloudSync = false,
            ),
            BudgetTransactionEntity(
                id = "tx_dining_1",
                dateIso = d5,
                monthKey = ym,
                type = "EXPENSE",
                categoryId = "cat_dining",
                title = "Takeout & Espresso",
                amount = 68.40,
                pendingCloudSync = false,
            ),
            BudgetTransactionEntity(
                id = "tx_gas_1",
                dateIso = d8,
                monthKey = ym,
                type = "EXPENSE",
                categoryId = "cat_transport",
                title = "Fuel Fill-Up",
                amount = 52.10,
                pendingCloudSync = false,
            ),
            BudgetTransactionEntity(
                id = "tx_util_1",
                dateIso = d12,
                monthKey = ym,
                type = "EXPENSE",
                categoryId = "cat_utilities",
                title = "Electric & Gas Utility",
                amount = 165.0,
                isRecurringGenerated = true,
                pendingCloudSync = false,
            ),
            BudgetTransactionEntity(
                id = "tx_paycheck_2",
                dateIso = d15,
                monthKey = ym,
                type = "INCOME",
                categoryId = "income",
                title = "Paycheck #2 (Net Take-Home)",
                amount = 3_800.0,
                note = "Direct deposit",
                pendingCloudSync = false,
            ),
            BudgetTransactionEntity(
                id = "tx_house_1",
                dateIso = d15,
                monthKey = ym,
                type = "HOUSE_DEPOSIT",
                categoryId = "house_fund",
                title = "This Month's House Fund Transfer",
                amount = 1_450.0,
                note = "Transferred to 4.35% APY HYSA",
                pendingCloudSync = false,
            ),
        )
    }

    fun defaultSettings(): List<AppSettingEntity> = listOf(
        AppSettingEntity("theme", "system"),
        AppSettingEntity("dynamicColor", "false"),
        AppSettingEntity("githubRepoSlug", "geisty3-design/homekey-budget-android"),
        AppSettingEntity("defaultGoogleEmail", "geisty3@gmail.com"),
        AppSettingEntity("autoCloudSync", "true"),
        AppSettingEntity("persistedDriveUri", ""),
        AppSettingEntity("customSyncEndpointUrl", ""),
        AppSettingEntity("customSyncBearerToken", ""),
        AppSettingEntity("lastCloudSyncStatus", "Local SQLite Vault Ready · Link Google Drive for automatic cloud sync"),
        AppSettingEntity("dirtyOfflineEdits", "0"),
    )
}
