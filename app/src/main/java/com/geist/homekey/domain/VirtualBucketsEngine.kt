package com.geist.homekey.domain

import com.geist.homekey.data.BudgetTransactionEntity
import org.json.JSONObject
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToLong

data class VirtualBucketsAllocation(
    val homeDownPaymentDollars: Double = 0.0,
    val billsHoldbackDollars: Double = 0.0,
    val emergencyCushionDollars: Double = 0.0,
)

data class VirtualBucketsSummary(
    val totalRealDiamondCash: Double,
    val dedicatedHouseAccountCash: Double,
    val earmarkedHomeDownPayment: Double,
    val earmarkedBillsHoldback: Double,
    val earmarkedEmergencyCushion: Double,
    val totalEarmarked: Double,
    val spendableUnallocatedCash: Double,
    val effectiveHouseSavedCash: Double,
    val hasCustomAllocation: Boolean,
)

object VirtualBucketsEngine {

    fun parseAllocation(rawJson: String?): VirtualBucketsAllocation {
        if (rawJson.isNullOrBlank()) return VirtualBucketsAllocation()
        return runCatching {
            val obj = JSONObject(rawJson)
            VirtualBucketsAllocation(
                homeDownPaymentDollars = obj.optDouble("homeDownPaymentDollars", 0.0).coerceAtLeast(0.0),
                billsHoldbackDollars = obj.optDouble("billsHoldbackDollars", 0.0).coerceAtLeast(0.0),
                emergencyCushionDollars = obj.optDouble("emergencyCushionDollars", 0.0).coerceAtLeast(0.0),
            )
        }.getOrDefault(VirtualBucketsAllocation())
    }

    fun serializeAllocation(allocation: VirtualBucketsAllocation): String {
        return JSONObject()
            .put("homeDownPaymentDollars", roundToCents(allocation.homeDownPaymentDollars.coerceAtLeast(0.0)))
            .put("billsHoldbackDollars", roundToCents(allocation.billsHoldbackDollars.coerceAtLeast(0.0)))
            .put("emergencyCushionDollars", roundToCents(allocation.emergencyCushionDollars.coerceAtLeast(0.0)))
            .toString()
    }

    /**
     * Strictly partitions real eligible Diamond liquid cash into virtual buckets.
     * Never exceeds [totalRealDiamondCash] and never invents artificial dollars.
     */
    fun evaluateBuckets(
        totalRealDiamondCash: Double,
        dedicatedHouseAccountCash: Double,
        allocation: VirtualBucketsAllocation,
    ): VirtualBucketsSummary {
        val available = roundToCents(totalRealDiamondCash.coerceAtLeast(0.0))
        val dedicatedHouse = roundToCents(dedicatedHouseAccountCash.coerceAtLeast(0.0).coerceAtMost(available))

        var remaining = available
        val clampedHome = roundToCents(allocation.homeDownPaymentDollars.coerceAtLeast(0.0).coerceAtMost(remaining))
        remaining = roundToCents((remaining - clampedHome).coerceAtLeast(0.0))

        val clampedBills = roundToCents(allocation.billsHoldbackDollars.coerceAtLeast(0.0).coerceAtMost(remaining))
        remaining = roundToCents((remaining - clampedBills).coerceAtLeast(0.0))

        val clampedEmergency = roundToCents(allocation.emergencyCushionDollars.coerceAtLeast(0.0).coerceAtMost(remaining))
        remaining = roundToCents((remaining - clampedEmergency).coerceAtLeast(0.0))

        val totalEarmarked = roundToCents(clampedHome + clampedBills + clampedEmergency)
        val hasCustom = (allocation.homeDownPaymentDollars + allocation.billsHoldbackDollars + allocation.emergencyCushionDollars) > 0.009

        // Effective house savings honors either dedicated HOUSE_HYSA sub-accounts OR the virtual Home Down Payment bucket
        // inside a single Diamond Checking/Savings balance, never exceeding real Diamond cash.
        val effectiveHouse = roundToCents(max(dedicatedHouse, clampedHome).coerceAtMost(available))

        return VirtualBucketsSummary(
            totalRealDiamondCash = available,
            dedicatedHouseAccountCash = dedicatedHouse,
            earmarkedHomeDownPayment = clampedHome,
            earmarkedBillsHoldback = clampedBills,
            earmarkedEmergencyCushion = clampedEmergency,
            totalEarmarked = totalEarmarked,
            spendableUnallocatedCash = remaining,
            effectiveHouseSavedCash = effectiveHouse,
            hasCustomAllocation = hasCustom,
        )
    }

    /**
     * Splits an existing transaction across 2 categories with exact cent preservation:
     * `part1.amount + part2.amount == original.amount` to the penny.
     */
    fun splitTransactionExact(
        original: BudgetTransactionEntity,
        firstCategoryId: String,
        firstAmount: Double,
        firstTitle: String = original.title,
        secondCategoryId: String,
        secondTitle: String = "${original.title} (Split)",
    ): Pair<BudgetTransactionEntity, BudgetTransactionEntity>? {
        val totalCents = (original.amount * 100.0).roundToLong()
        val part1Cents = (firstAmount * 100.0).roundToLong()
        if (totalCents < 2L || part1Cents <= 0L || part1Cents >= totalCents) {
            return null
        }
        val part2Cents = totalCents - part1Cents
        val now = System.currentTimeMillis()

        val updatedFirst = original.copy(
            title = firstTitle.trim().ifBlank { original.title },
            categoryId = firstCategoryId.ifBlank { original.categoryId },
            amount = part1Cents / 100.0,
            note = appendSplitTag(original.note, "Split 1/2"),
            pendingCloudSync = true,
            updatedAt = now,
        )
        val createdSecond = original.copy(
            id = "tx_split_${UUID.randomUUID().toString().take(10)}",
            title = secondTitle.trim().ifBlank { "${original.title} (Split)" },
            categoryId = secondCategoryId.ifBlank { original.categoryId },
            amount = part2Cents / 100.0,
            note = appendSplitTag(original.note, "Split 2/2"),
            externalSyncId = "", // Keep externalSyncId on primary row so Plaid deduplication stays intact
            pendingCloudSync = true,
            updatedAt = now + 1L,
        )
        return updatedFirst to createdSecond
    }

    private fun appendSplitTag(existingNote: String, tag: String): String {
        val clean = existingNote.replace(Regex("""\s*\[Split [12]/2]"""), "").trim()
        return if (clean.isBlank()) "[$tag]" else "$clean [$tag]"
    }

    fun roundToCents(value: Double): Double = (value * 100.0).roundToLong() / 100.0
}
