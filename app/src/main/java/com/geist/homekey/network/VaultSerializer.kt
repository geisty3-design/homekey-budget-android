package com.geist.homekey.network

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.HomeKeyDao
import com.geist.homekey.data.HouseDepositEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.RecurringBillEntity
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

object VaultSerializer {

    private val localOnlySettingKeys = setOf(
        "persistedDriveUri",
        "customSyncBearerToken",
        "plaidClientId",
        "plaidSecret",
        "plaidLinkedItemsJson",
        "plaidPendingLinkToken",
        "tellerAccessToken",
        "geminiApiKey",
        "seeded_v1",
        "seeded_accounts_v2",
        "lastAlertedDuplicateKey",
        "lastLowCushionAlertDateIso",
    )

    suspend fun exportVaultJson(dao: HomeKeyDao): String {
        val root = JSONObject()
        root.put("schema", "homekey-budget-vault-v2")
        root.put("exportedAtIso", Instant.now().toString())
        root.put("exportedAtMillis", System.currentTimeMillis())

        dao.getHouseGoal()?.let { g ->
            root.put(
                "houseGoal",
                JSONObject()
                    .put("id", g.id)
                    .put("goalName", g.goalName)
                    .put("targetHomePrice", g.targetHomePrice)
                    .put("downPaymentPercent", g.downPaymentPercent)
                    .put("closingCostPercent", g.closingCostPercent)
                    .put("moveInReserveAmount", g.moveInReserveAmount)
                    .put("currentSavedAmount", g.currentSavedAmount)
                    .put("plannedMonthlyContribution", g.plannedMonthlyContribution)
                    .put("hysaApyPercent", g.hysaApyPercent)
                    .put("targetBuyDateIso", g.targetBuyDateIso)
                    .put("currentMonthlyRent", g.currentMonthlyRent)
                    .put("grossAnnualIncome", g.grossAnnualIncome)
                    .put("monthlyNetTakeHome", g.monthlyNetTakeHome)
                    .put("existingMonthlyDebts", g.existingMonthlyDebts)
                    .put("mortgageRate30Yr", g.mortgageRate30Yr)
                    .put("mortgageRate15Yr", g.mortgageRate15Yr)
                    .put("loanTermYears", g.loanTermYears)
                    .put("propertyTaxRatePercent", g.propertyTaxRatePercent)
                    .put("homeInsuranceAnnual", g.homeInsuranceAnnual)
                    .put("hoaMonthly", g.hoaMonthly)
                    .put("pmiRatePercent", g.pmiRatePercent)
                    .put("updatedAt", g.updatedAt)
            )
        }

        val acctArr = JSONArray()
        for (a in dao.getAllFinancialAccounts()) {
            acctArr.put(
                JSONObject()
                    .put("id", a.id)
                    .put("institutionName", a.institutionName)
                    .put("accountName", a.accountName)
                    .put("maskLast4", a.maskLast4)
                    .put("accountType", a.accountType)
                    .put("currentBalance", a.currentBalance)
                    .put("creditLimitOrOriginalPrincipal", a.creditLimitOrOriginalPrincipal)
                    .put("aprPercent", a.aprPercent)
                    .put("minimumMonthlyPayment", a.minimumMonthlyPayment)
                    .put("connectionSource", a.connectionSource)
                    .put("externalAccountId", a.externalAccountId)
                    .put("includeInHouseFund", a.includeInHouseFund)
                    .put("includeInBudgetAndCash", a.includeInBudgetAndCash)
                    .put("lastSyncedLabel", a.lastSyncedLabel)
                    .put("updatedAt", a.updatedAt)
            )
        }
        root.put("financialAccounts", acctArr)

        val propArr = JSONArray()
        for (p in dao.getAllSavedProperties()) {
            propArr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("address", p.address)
                    .put("listingUrl", p.listingUrl)
                    .put("askingPrice", p.askingPrice)
                    .put("annualPropertyTax", p.annualPropertyTax)
                    .put("monthlyHoa", p.monthlyHoa)
                    .put("bedrooms", p.bedrooms)
                    .put("bathrooms", p.bathrooms)
                    .put("sqft", p.sqft)
                    .put("prosNote", p.prosNote)
                    .put("consNote", p.consNote)
                    .put("openHouseDateIso", p.openHouseDateIso)
                    .put("tourPhotoUris", p.tourPhotoUris)
                    .put("tourChecklistCsv", p.tourChecklistCsv)
                    .put("estimatedRepairCost", p.estimatedRepairCost)
                    .put("roundTripCommuteMiles", p.roundTripCommuteMiles)
                    .put("commuteDaysPerWeek", p.commuteDaysPerWeek)
                    .put("heatingUtilityProfile", p.heatingUtilityProfile)
                    .put("updatedAt", p.updatedAt)
            )
        }
        root.put("savedProperties", propArr)

        val catArr = JSONArray()
        for (c in dao.getAllCategories()) {
            catArr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("name", c.name)
                    .put("groupType", c.groupType)
                    .put("monthlyLimit", c.monthlyLimit)
                    .put("iconKey", c.iconKey)
                    .put("colorHex", c.colorHex)
                    .put("sortOrder", c.sortOrder)
                    .put("updatedAt", c.updatedAt)
            )
        }
        root.put("categories", catArr)

        val txArr = JSONArray()
        for (t in dao.getAllTransactions()) {
            txArr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("dateIso", t.dateIso)
                    .put("monthKey", t.monthKey)
                    .put("type", t.type)
                    .put("categoryId", t.categoryId)
                    .put("title", t.title)
                    .put("amount", t.amount)
                    .put("note", t.note)
                    .put("accountId", t.accountId)
                    .put("merchantRaw", t.merchantRaw)
                    .put("sourceChannel", t.sourceChannel)
                    .put("externalSyncId", t.externalSyncId)
                    .put("isRecurringGenerated", t.isRecurringGenerated)
                    .put("isCleared", t.isCleared)
                    .put("receiptUri", t.receiptUri)
                    .put("updatedAt", t.updatedAt)
            )
        }
        root.put("transactions", txArr)

        val billArr = JSONArray()
        for (b in dao.getAllRecurringBills()) {
            billArr.put(
                JSONObject()
                    .put("id", b.id)
                    .put("title", b.title)
                    .put("categoryId", b.categoryId)
                    .put("amount", b.amount)
                    .put("dueDayOfMonth", b.dueDayOfMonth)
                    .put("autoPay", b.autoPay)
                    .put("lastPaidMonthKey", b.lastPaidMonthKey)
                    .put("updatedAt", b.updatedAt)
            )
        }
        root.put("recurringBills", billArr)

        val depArr = JSONArray()
        for (d in dao.getAllHouseDeposits()) {
            depArr.put(
                JSONObject()
                    .put("id", d.id)
                    .put("dateIso", d.dateIso)
                    .put("sourceType", d.sourceType)
                    .put("title", d.title)
                    .put("amount", d.amount)
                    .put("note", d.note)
                    .put("updatedAt", d.updatedAt)
            )
        }
        root.put("houseDeposits", depArr)

        val settingsObj = JSONObject()
        for (s in dao.getAllSettings()) {
            if (s.key !in localOnlySettingKeys) {
                settingsObj.put(s.key, s.value)
            }
        }
        root.put("settings", settingsObj)

        return root.toString(2)
    }

    suspend fun importAndMergeVaultJson(dao: HomeKeyDao, rawJson: String, overwriteGoalAlways: Boolean = false): Int {
        val root = JSONObject(rawJson)
        var importedCount = 0

        root.optJSONObject("houseGoal")?.let { g ->
            val remoteUpdated = g.optLong("updatedAt", 0L)
            val localGoal = dao.getHouseGoal()
            if (overwriteGoalAlways || localGoal == null || remoteUpdated >= localGoal.updatedAt) {
                dao.upsertHouseGoal(
                    HouseGoalEntity(
                        id = "primary",
                        goalName = g.optString("goalName", "Our Future House Fund"),
                        targetHomePrice = g.optDouble("targetHomePrice", 425_000.0),
                        downPaymentPercent = g.optDouble("downPaymentPercent", 20.0),
                        closingCostPercent = g.optDouble("closingCostPercent", 3.5),
                        moveInReserveAmount = g.optDouble("moveInReserveAmount", 10_000.0),
                        currentSavedAmount = g.optDouble("currentSavedAmount", 0.0),
                        plannedMonthlyContribution = g.optDouble("plannedMonthlyContribution", 1_450.0),
                        hysaApyPercent = g.optDouble("hysaApyPercent", 4.35),
                        targetBuyDateIso = g.optString("targetBuyDateIso", "2029-06-01"),
                        currentMonthlyRent = g.optDouble("currentMonthlyRent", 1_950.0),
                        grossAnnualIncome = g.optDouble("grossAnnualIncome", 132_000.0),
                        monthlyNetTakeHome = g.optDouble("monthlyNetTakeHome", 7_600.0),
                        existingMonthlyDebts = g.optDouble("existingMonthlyDebts", 385.0),
                        mortgageRate30Yr = g.optDouble("mortgageRate30Yr", 6.38),
                        mortgageRate15Yr = g.optDouble("mortgageRate15Yr", 5.72),
                        loanTermYears = g.optInt("loanTermYears", 30),
                        propertyTaxRatePercent = g.optDouble("propertyTaxRatePercent", 1.35),
                        homeInsuranceAnnual = g.optDouble("homeInsuranceAnnual", 1_680.0),
                        hoaMonthly = g.optDouble("hoaMonthly", 0.0),
                        pmiRatePercent = g.optDouble("pmiRatePercent", 0.55),
                        updatedAt = if (remoteUpdated > 0L) remoteUpdated else System.currentTimeMillis(),
                    )
                )
                importedCount++
            }
        }

        val localAccts = dao.getAllFinancialAccounts().associateBy { it.id }
        root.optJSONArray("financialAccounts")?.let { arr ->
            val toUpsert = mutableListOf<FinancialAccountEntity>()
            for (i in 0 until arr.length()) {
                val a = arr.optJSONObject(i) ?: continue
                val id = a.optString("id")
                if (id.isBlank()) continue
                val remoteUpd = a.optLong("updatedAt", 0L)
                val existing = localAccts[id]
                if (existing == null || remoteUpd >= existing.updatedAt) {
                    val instName = a.optString("institutionName", "Bank")
                    val acctName = a.optString("accountName", "Account")
                    val isDiamond = instName.contains("diamond", ignoreCase = true) ||
                        acctName.contains("diamond", ignoreCase = true)
                    toUpsert.add(
                        FinancialAccountEntity(
                            id = id,
                            institutionName = instName,
                            accountName = acctName,
                            maskLast4 = a.optString("maskLast4", ""),
                            accountType = a.optString("accountType", "CHECKING"),
                            currentBalance = a.optDouble("currentBalance", 0.0),
                            creditLimitOrOriginalPrincipal = a.optDouble("creditLimitOrOriginalPrincipal", 0.0),
                            aprPercent = a.optDouble("aprPercent", 0.0),
                            minimumMonthlyPayment = a.optDouble("minimumMonthlyPayment", 0.0),
                            connectionSource = a.optString("connectionSource", "MANUAL"),
                            externalAccountId = a.optString("externalAccountId", ""),
                            includeInHouseFund = a.optBoolean("includeInHouseFund", false),
                            includeInBudgetAndCash = a.optBoolean("includeInBudgetAndCash", isDiamond),
                            lastSyncedLabel = a.optString("lastSyncedLabel", "Synced"),
                            updatedAt = if (remoteUpd > 0L) remoteUpd else System.currentTimeMillis(),
                        )
                    )
                }
            }
            if (toUpsert.isNotEmpty()) {
                dao.upsertFinancialAccounts(toUpsert)
                importedCount += toUpsert.size
            }
        }

        val localProps = dao.getAllSavedProperties().associateBy { it.id }
        root.optJSONArray("savedProperties")?.let { arr ->
            val toUpsert = mutableListOf<com.geist.homekey.data.SavedPropertyEntity>()
            for (i in 0 until arr.length()) {
                val p = arr.optJSONObject(i) ?: continue
                val id = p.optString("id")
                if (id.isBlank()) continue
                val remoteUpd = p.optLong("updatedAt", 0L)
                val existing = localProps[id]
                if (existing == null || remoteUpd >= existing.updatedAt) {
                    toUpsert.add(
                        com.geist.homekey.data.SavedPropertyEntity(
                            id = id,
                            address = p.optString("address", "Saved Home"),
                            listingUrl = p.optString("listingUrl", ""),
                            askingPrice = p.optDouble("askingPrice", 400_000.0),
                            annualPropertyTax = p.optDouble("annualPropertyTax", 0.0),
                            monthlyHoa = p.optDouble("monthlyHoa", 0.0),
                            bedrooms = p.optInt("bedrooms", 3),
                            bathrooms = p.optDouble("bathrooms", 2.0),
                            sqft = p.optInt("sqft", 1_900),
                            prosNote = p.optString("prosNote", ""),
                            consNote = p.optString("consNote", ""),
                            openHouseDateIso = p.optString("openHouseDateIso", ""),
                            tourPhotoUris = p.optString("tourPhotoUris", existing?.tourPhotoUris ?: ""),
                            tourChecklistCsv = p.optString("tourChecklistCsv", existing?.tourChecklistCsv ?: ""),
                            estimatedRepairCost = p.optDouble("estimatedRepairCost", existing?.estimatedRepairCost ?: 0.0),
                            roundTripCommuteMiles = p.optDouble("roundTripCommuteMiles", existing?.roundTripCommuteMiles ?: 0.0),
                            commuteDaysPerWeek = p.optInt("commuteDaysPerWeek", existing?.commuteDaysPerWeek ?: 5),
                            heatingUtilityProfile = p.optString("heatingUtilityProfile", existing?.heatingUtilityProfile ?: "NATURAL_GAS"),
                            updatedAt = if (remoteUpd > 0L) remoteUpd else System.currentTimeMillis(),
                        )
                    )
                }
            }
            if (toUpsert.isNotEmpty()) {
                dao.upsertSavedProperties(toUpsert)
                importedCount += toUpsert.size
            }
        }

        val localCats = dao.getAllCategories().associateBy { it.id }
        root.optJSONArray("categories")?.let { arr ->
            val toUpsert = mutableListOf<BudgetCategoryEntity>()
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                val id = c.optString("id")
                if (id.isBlank()) continue
                val remoteUpd = c.optLong("updatedAt", 0L)
                val existing = localCats[id]
                if (existing == null || remoteUpd >= existing.updatedAt) {
                    toUpsert.add(
                        BudgetCategoryEntity(
                            id = id,
                            name = c.optString("name", "Category"),
                            groupType = c.optString("groupType", "WANT"),
                            monthlyLimit = c.optDouble("monthlyLimit", 200.0),
                            iconKey = c.optString("iconKey", "shopping"),
                            colorHex = c.optString("colorHex", "#2E7D5B"),
                            sortOrder = c.optInt("sortOrder", i + 1),
                            updatedAt = if (remoteUpd > 0L) remoteUpd else System.currentTimeMillis(),
                        )
                    )
                }
            }
            if (toUpsert.isNotEmpty()) {
                dao.upsertCategories(toUpsert)
                importedCount += toUpsert.size
            }
        }

        val localTxs = dao.getAllTransactions().associateBy { it.id }
        root.optJSONArray("transactions")?.let { arr ->
            val toUpsert = mutableListOf<BudgetTransactionEntity>()
            for (i in 0 until arr.length()) {
                val t = arr.optJSONObject(i) ?: continue
                val id = t.optString("id")
                if (id.isBlank()) continue
                val remoteUpd = t.optLong("updatedAt", 0L)
                val existing = localTxs[id]
                if (existing == null || remoteUpd >= existing.updatedAt) {
                    val dateIso = t.optString("dateIso", "2026-12-01")
                    toUpsert.add(
                        BudgetTransactionEntity(
                            id = id,
                            dateIso = dateIso,
                            monthKey = t.optString("monthKey", dateIso.take(7)),
                            type = t.optString("type", "EXPENSE"),
                            categoryId = t.optString("categoryId", "cat_groceries"),
                            title = t.optString("title", "Transaction"),
                            amount = t.optDouble("amount", 0.0),
                            note = t.optString("note", ""),
                            accountId = t.optString("accountId", ""),
                            merchantRaw = t.optString("merchantRaw", ""),
                            sourceChannel = t.optString("sourceChannel", "MANUAL"),
                            externalSyncId = t.optString("externalSyncId", ""),
                            isRecurringGenerated = t.optBoolean("isRecurringGenerated", false),
                            pendingCloudSync = false,
                            isCleared = t.optBoolean("isCleared", existing?.isCleared ?: true),
                            receiptUri = t.optString("receiptUri", existing?.receiptUri ?: ""),
                            updatedAt = if (remoteUpd > 0L) remoteUpd else System.currentTimeMillis(),
                        )
                    )
                }
            }
            if (toUpsert.isNotEmpty()) {
                dao.upsertTransactions(toUpsert)
                importedCount += toUpsert.size
            }
        }

        val localBills = dao.getAllRecurringBills().associateBy { it.id }
        root.optJSONArray("recurringBills")?.let { arr ->
            val toUpsert = mutableListOf<RecurringBillEntity>()
            for (i in 0 until arr.length()) {
                val b = arr.optJSONObject(i) ?: continue
                val id = b.optString("id")
                if (id.isBlank()) continue
                val remoteUpd = b.optLong("updatedAt", 0L)
                val existing = localBills[id]
                if (existing == null || remoteUpd >= existing.updatedAt) {
                    toUpsert.add(
                        RecurringBillEntity(
                            id = id,
                            title = b.optString("title", "Bill"),
                            categoryId = b.optString("categoryId", "cat_utilities"),
                            amount = b.optDouble("amount", 0.0),
                            dueDayOfMonth = b.optInt("dueDayOfMonth", 1).coerceIn(1, 31),
                            autoPay = b.optBoolean("autoPay", true),
                            lastPaidMonthKey = b.optString("lastPaidMonthKey", ""),
                            updatedAt = if (remoteUpd > 0L) remoteUpd else System.currentTimeMillis(),
                        )
                    )
                }
            }
            if (toUpsert.isNotEmpty()) {
                dao.upsertRecurringBills(toUpsert)
                importedCount += toUpsert.size
            }
        }

        val localDeps = dao.getAllHouseDeposits().associateBy { it.id }
        root.optJSONArray("houseDeposits")?.let { arr ->
            val toUpsert = mutableListOf<HouseDepositEntity>()
            for (i in 0 until arr.length()) {
                val d = arr.optJSONObject(i) ?: continue
                val id = d.optString("id")
                if (id.isBlank()) continue
                val remoteUpd = d.optLong("updatedAt", 0L)
                val existing = localDeps[id]
                if (existing == null || remoteUpd >= existing.updatedAt) {
                    toUpsert.add(
                        HouseDepositEntity(
                            id = id,
                            dateIso = d.optString("dateIso", "2026-12-01"),
                            sourceType = d.optString("sourceType", "MONTHLY_CONTRIBUTION"),
                            title = d.optString("title", "House Deposit"),
                            amount = d.optDouble("amount", 0.0),
                            note = d.optString("note", ""),
                            updatedAt = if (remoteUpd > 0L) remoteUpd else System.currentTimeMillis(),
                        )
                    )
                }
            }
            if (toUpsert.isNotEmpty()) {
                dao.upsertHouseDeposits(toUpsert)
                importedCount += toUpsert.size
            }
        }

        return importedCount
    }

    suspend fun exportCsvReport(dao: HomeKeyDao): String {
        val cats = dao.getAllCategories().associateBy { it.id }
        val accts = dao.getAllFinancialAccounts().associateBy { it.id }
        val txs = dao.getAllTransactions()
        val sb = StringBuilder()
        sb.appendLine("Date,Month,Type,Account,Category,Group,Title,Amount,Source,Note")
        for (tx in txs) {
            val catName = when (tx.type) {
                "INCOME" -> "Income"
                "HOUSE_DEPOSIT" -> "House Savings Fund"
                else -> cats[tx.categoryId]?.name ?: tx.categoryId
            }
            val group = when (tx.type) {
                "INCOME" -> "INCOME"
                "HOUSE_DEPOSIT" -> "SAVINGS"
                else -> cats[tx.categoryId]?.groupType ?: "EXPENSE"
            }
            val acctName = accts[tx.accountId]?.let { "${it.institutionName} ${it.accountName}" } ?: ""
            sb.append(csvEscape(tx.dateIso)).append(',')
            sb.append(csvEscape(tx.monthKey)).append(',')
            sb.append(csvEscape(tx.type)).append(',')
            sb.append(csvEscape(acctName)).append(',')
            sb.append(csvEscape(catName)).append(',')
            sb.append(csvEscape(group)).append(',')
            sb.append(csvEscape(tx.title)).append(',')
            sb.append(String.format(java.util.Locale.US, "%.2f", tx.amount)).append(',')
            sb.append(csvEscape(tx.sourceChannel)).append(',')
            sb.appendLine(csvEscape(tx.note))
        }
        return sb.toString()
    }

    private fun csvEscape(raw: String): String {
        val cleaned = raw.replace("\"", "\"\"")
        return if (cleaned.any { it == ',' || it == '"' || it == '\n' }) "\"$cleaned\"" else cleaned
    }
}
