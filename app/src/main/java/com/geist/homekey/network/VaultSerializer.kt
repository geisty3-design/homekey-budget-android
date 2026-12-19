package com.geist.homekey.network

import com.geist.homekey.data.AppSettingEntity
import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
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
        "seeded_v1",
    )

    suspend fun exportVaultJson(dao: HomeKeyDao): String {
        val root = JSONObject()
        root.put("schema", "homekey-budget-vault-v1")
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
                    .put("isRecurringGenerated", t.isRecurringGenerated)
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
                        goalName = g.optString("goalName", "Pixel HomeKey Fund"),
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
                            isRecurringGenerated = t.optBoolean("isRecurringGenerated", false),
                            pendingCloudSync = false,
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
        val txs = dao.getAllTransactions()
        val sb = StringBuilder()
        sb.appendLine("Date,Month,Type,Category,Group,Title,Amount,Note")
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
            sb.append(csvEscape(tx.dateIso)).append(',')
            sb.append(csvEscape(tx.monthKey)).append(',')
            sb.append(csvEscape(tx.type)).append(',')
            sb.append(csvEscape(catName)).append(',')
            sb.append(csvEscape(group)).append(',')
            sb.append(csvEscape(tx.title)).append(',')
            sb.append(String.format(java.util.Locale.US, "%.2f", tx.amount)).append(',')
            sb.appendLine(csvEscape(tx.note))
        }
        return sb.toString()
    }

    private fun csvEscape(raw: String): String {
        val cleaned = raw.replace("\"", "\"\"")
        return if (cleaned.any { it == ',' || it == '"' || it == '\n' }) "\"$cleaned\"" else cleaned
    }
}
