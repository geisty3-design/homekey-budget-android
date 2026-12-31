package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.HouseDepositEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.SavedPropertyEntity
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.time.YearMonth
import java.util.Base64
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.abs
import kotlin.math.roundToLong

// ============================================================================
// WAVE 8 (v5.1.0) — PARTNER / CO-BUYER ALIGNMENT, TOUR SCORECARD & AES VAULT
// Zero Artificial Data · Strict Diamond-Only Isolation · Pure JVM/Android Crypto
// ============================================================================

// 1. Equitable Household Split Calculator (50/50 vs. Net-Income Proportional vs. Custom)
data class HouseholdSplitOptionRow(
    val modeKey: String, // "FIFTY_FIFTY", "PROPORTIONAL", "CUSTOM"
    val title: String,
    val buyerASharePercent: Double,
    val buyerBSharePercent: Double,
    val buyerAMonthlyDollars: Double,
    val buyerBMonthlyDollars: Double,
    val buyerAPersonalLeftoverDollars: Double,
    val buyerBPersonalLeftoverDollars: Double,
    val isSelected: Boolean,
)

data class EquitableHouseholdSplitReport(
    val buyerANickname: String,
    val buyerBNickname: String,
    val buyerAMonthlyNetIncomeDollars: Double,
    val buyerBMonthlyNetIncomeDollars: Double,
    val monthlyHousingPitiHoaDollars: Double,
    val monthlySharedUtilitiesAndBillsDollars: Double,
    val totalSharedMonthlyHouseholdDollars: Double,
    val selectedModeKey: String,
    val options: List<HouseholdSplitOptionRow>,
    val proportionalSavingsForLowerEarnerMonthlyDollars: Double,
    val diamondVaultIsolationConfirmed: Boolean,
    val statusHeadline: String,
)

// 2. Dual-Buyer House-Tour Scorecard & Deal-Breaker Alignment
data class SingleBuyerPropertyRating(
    val mustHavesStars: Int = 0, // 0 = unrated, 1..5
    val yardLotStars: Int = 0,
    val layoutSpaceStars: Int = 0,
    val kitchenBathStars: Int = 0,
    val locationSchoolStars: Int = 0,
    val hasDealBreaker: Boolean = false,
    val note: String = "",
) {
    fun totalStarsOutOf25(): Int =
        mustHavesStars.coerceIn(0, 5) +
            yardLotStars.coerceIn(0, 5) +
            layoutSpaceStars.coerceIn(0, 5) +
            kitchenBathStars.coerceIn(0, 5) +
            locationSchoolStars.coerceIn(0, 5)

    fun isRated(): Boolean = totalStarsOutOf25() > 0 || hasDealBreaker
}

data class DualBuyerPropertyScorePair(
    val propertyId: String,
    val buyerA: SingleBuyerPropertyRating = SingleBuyerPropertyRating(),
    val buyerB: SingleBuyerPropertyRating = SingleBuyerPropertyRating(),
)

data class EvaluatedDualBuyerTourRow(
    val propertyId: String,
    val address: String,
    val askingPriceDollars: Double,
    val buyerARating: SingleBuyerPropertyRating,
    val buyerBRating: SingleBuyerPropertyRating,
    val buyerAScoreOutOf25: Int,
    val buyerBScoreOutOf25: Int,
    val combinedConsensusPercent: Int,
    val biggestDisagreementAxis: String?,
    val maxAxisStarGap: Int,
    val hasAnyDealBreaker: Boolean,
    val alignmentCode: String, // "UNANIMOUS_FAVORITE", "ALIGNED_CONTENDER", "SPLIT_DECISION", "DEAL_BREAKER_VETO", "UNRATED"
    val alignmentBadge: String,
)

data class DualBuyerTourScorecardReport(
    val buyerANickname: String,
    val buyerBNickname: String,
    val rows: List<EvaluatedDualBuyerTourRow>,
    val ratedCount: Int,
    val topMutualPickAddress: String?,
    val statusHeadline: String,
)

// 3. Password-Encrypted .homekey Snapshot & Shortlist Share (AES-256-GCM + PBKDF2)
data class EncryptedHomeKeyBundleMeta(
    val bundleType: String, // "SHORTLIST_TOUR_BUNDLE" | "FULL_VAULT_SNAPSHOT"
    val propertyCount: Int,
    val createdLabel: String,
)

// 4. Family Gift & Donor Documentation Tracker
data class FamilyGiftRecord(
    val id: String,
    val donorName: String,
    val relationship: String, // Parent, Grandparent, Sibling, Relative, Domestic Partner
    val pledgedDollars: Double,
    val transferredDollars: Double,
    val loanRuleType: String = "CONVENTIONAL", // "CONVENTIONAL" | "FHA_PHFA"
    val giftLetterSigned: Boolean = false,
    val donorBankStatementVerified: Boolean = false, // Required for FHA/PHFA
    val wireOrCheckReceiptSaved: Boolean = false,
)

data class EvaluatedFamilyGiftRow(
    val record: FamilyGiftRecord,
    val isFullyDocumentedForUnderwriting: Boolean,
    val missingStepsSummary: String,
)

data class FamilyGiftDocumentationReport(
    val rows: List<EvaluatedFamilyGiftRow>,
    val totalPledgedDollars: Double,
    val totalTransferredDollars: Double,
    val underwritingReadyDollars: Double,
    val pendingPaperworkCount: Int,
    val statusHeadline: String,
)

// 5. 3-Minute Monthly "Money & House Check-In" Guided Review
data class MonthlyGuidedCheckInReport(
    val selectedMonthKey: String,
    val isCompletedForMonth: Boolean,
    val verifiedMonthIncomeDollars: Double,
    val verifiedMonthExpenseDollars: Double,
    val verifiedMonthHouseSetAsideDollars: Double,
    val netSavingsRatePercent: Double,
    val topDriftCategoryName: String?,
    val topDriftDeltaDollars: Double,
    val priorMonthExpenseTotalDollars: Double,
    val monthOverMonthSpendDeltaDollars: Double,
    val cashFlowWinStepSummary: String,
    val categoryDriftStepSummary: String,
    val nextMonthSingleActionPrompt: String,
    val statusHeadline: String,
)

// 6. Privacy-Safe Milestone Victory Cards (% Only — Zero Dollar Figures Exposed)
data class PrivacySafeMilestoneBadge(
    val key: String,
    val title: String,
    val thresholdPercent: Int,
    val isUnlocked: Boolean,
    val shareablePrivacySafeText: String,
)

data class PrivacySafeMilestoneReport(
    val overallProgressPercent: Int,
    val earnestMoneyUnlocked: Boolean,
    val currentNoSpendStreakDays: Int,
    val unlockedCount: Int,
    val milestones: List<PrivacySafeMilestoneBadge>,
    val latestUnlockedShareText: String,
    val statusHeadline: String,
)

object FlagshipV51Engine {

    private const val ENVELOPE_HEADER = "HOMEKEY_AES256GCM_V1:"
    private const val PBKDF2_ITERATIONS = 120_000
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    private fun roundToCents(value: Double): Double =
        (value * 100.0).roundToLong() / 100.0

    // ------------------------------------------------------------------------
    // JSON Serializers & Parsers
    // ------------------------------------------------------------------------

    fun parseDualBuyerRatings(rawJson: String?): Map<String, DualBuyerPropertyScorePair> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(rawJson)
            val out = mutableMapOf<String, DualBuyerPropertyScorePair>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val propId = keys.next()
                val pairObj = root.optJSONObject(propId) ?: continue
                out[propId] = DualBuyerPropertyScorePair(
                    propertyId = propId,
                    buyerA = parseSingleRating(pairObj.optJSONObject("buyerA")),
                    buyerB = parseSingleRating(pairObj.optJSONObject("buyerB")),
                )
            }
            out
        }.getOrDefault(emptyMap())
    }

    private fun parseSingleRating(o: JSONObject?): SingleBuyerPropertyRating {
        if (o == null) return SingleBuyerPropertyRating()
        return SingleBuyerPropertyRating(
            mustHavesStars = o.optInt("mustHavesStars", 0).coerceIn(0, 5),
            yardLotStars = o.optInt("yardLotStars", 0).coerceIn(0, 5),
            layoutSpaceStars = o.optInt("layoutSpaceStars", 0).coerceIn(0, 5),
            kitchenBathStars = o.optInt("kitchenBathStars", 0).coerceIn(0, 5),
            locationSchoolStars = o.optInt("locationSchoolStars", 0).coerceIn(0, 5),
            hasDealBreaker = o.optBoolean("hasDealBreaker", false),
            note = o.optString("note", ""),
        )
    }

    fun serializeDualBuyerRatings(map: Map<String, DualBuyerPropertyScorePair>): String {
        val root = JSONObject()
        map.forEach { (propId, pair) ->
            val obj = JSONObject()
            obj.put("buyerA", serializeSingleRating(pair.buyerA))
            obj.put("buyerB", serializeSingleRating(pair.buyerB))
            root.put(propId, obj)
        }
        return root.toString()
    }

    private fun serializeSingleRating(r: SingleBuyerPropertyRating): JSONObject =
        JSONObject()
            .put("mustHavesStars", r.mustHavesStars.coerceIn(0, 5))
            .put("yardLotStars", r.yardLotStars.coerceIn(0, 5))
            .put("layoutSpaceStars", r.layoutSpaceStars.coerceIn(0, 5))
            .put("kitchenBathStars", r.kitchenBathStars.coerceIn(0, 5))
            .put("locationSchoolStars", r.locationSchoolStars.coerceIn(0, 5))
            .put("hasDealBreaker", r.hasDealBreaker)
            .put("note", r.note.trim())

    fun parseFamilyGifts(rawJson: String?): List<FamilyGiftRecord> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val donor = o.optString("donorName", "").trim()
                    val pledged = o.optDouble("pledgedDollars", 0.0)
                    if (donor.isNotEmpty() && pledged > 0.0) {
                        add(
                            FamilyGiftRecord(
                                id = o.optString("id", "gift_$i"),
                                donorName = donor,
                                relationship = o.optString("relationship", "Parent"),
                                pledgedDollars = roundToCents(pledged),
                                transferredDollars = roundToCents(o.optDouble("transferredDollars", 0.0)),
                                loanRuleType = o.optString("loanRuleType", "CONVENTIONAL"),
                                giftLetterSigned = o.optBoolean("giftLetterSigned", false),
                                donorBankStatementVerified = o.optBoolean("donorBankStatementVerified", false),
                                wireOrCheckReceiptSaved = o.optBoolean("wireOrCheckReceiptSaved", false),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeFamilyGifts(list: List<FamilyGiftRecord>): String {
        val arr = JSONArray()
        list.forEach { g ->
            arr.put(
                JSONObject()
                    .put("id", g.id)
                    .put("donorName", g.donorName.trim())
                    .put("relationship", g.relationship.trim())
                    .put("pledgedDollars", roundToCents(g.pledgedDollars))
                    .put("transferredDollars", roundToCents(g.transferredDollars))
                    .put("loanRuleType", g.loanRuleType)
                    .put("giftLetterSigned", g.giftLetterSigned)
                    .put("donorBankStatementVerified", g.donorBankStatementVerified)
                    .put("wireOrCheckReceiptSaved", g.wireOrCheckReceiptSaved)
            )
        }
        return arr.toString()
    }

    // ------------------------------------------------------------------------
    // 1. Equitable Household Split Calculator (50/50 vs. Net-Income Proportional)
    // ------------------------------------------------------------------------

    fun evaluateEquitableHouseholdSplit(
        buyerANickname: String,
        buyerBNickname: String,
        buyerAMonthlyNetIncomeDollars: Double,
        buyerBMonthlyNetIncomeDollars: Double,
        monthlyHousingPitiHoaDollars: Double,
        monthlySharedUtilitiesAndBillsDollars: Double,
        selectedModeKey: String,
        customBuyerAPercent: Double,
        diamondOnlyModeEnabled: Boolean,
    ): EquitableHouseholdSplitReport {
        val nameA = buyerANickname.trim().ifBlank { "Buyer A (Me)" }
        val nameB = buyerBNickname.trim().ifBlank { "Partner / Co-Buyer" }
        val incA = roundToCents(buyerAMonthlyNetIncomeDollars.coerceAtLeast(0.0))
        val incB = roundToCents(buyerBMonthlyNetIncomeDollars.coerceAtLeast(0.0))
        val combinedInc = incA + incB

        val housing = roundToCents(monthlyHousingPitiHoaDollars.coerceAtLeast(0.0))
        val sharedUtils = roundToCents(monthlySharedUtilitiesAndBillsDollars.coerceAtLeast(0.0))
        val totalShared = roundToCents(housing + sharedUtils)

        val propPctA = if (combinedInc > 1.0 && incB > 0.0) {
            ((incA / combinedInc) * 100.0).coerceIn(5.0, 95.0)
        } else 50.0
        val customPctA = customBuyerAPercent.coerceIn(0.0, 100.0)
        val cleanMode = if (selectedModeKey in setOf("FIFTY_FIFTY", "PROPORTIONAL", "CUSTOM")) {
            selectedModeKey
        } else "PROPORTIONAL"

        fun buildRow(key: String, title: String, pctA: Double): HouseholdSplitOptionRow {
            val pctB = 100.0 - pctA
            val shareA = roundToCents(totalShared * (pctA / 100.0))
            val shareB = roundToCents(totalShared - shareA)
            return HouseholdSplitOptionRow(
                modeKey = key,
                title = title,
                buyerASharePercent = roundToCents(pctA),
                buyerBSharePercent = roundToCents(pctB),
                buyerAMonthlyDollars = shareA,
                buyerBMonthlyDollars = shareB,
                buyerAPersonalLeftoverDollars = roundToCents(incA - shareA),
                buyerBPersonalLeftoverDollars = roundToCents(incB - shareB),
                isSelected = key == cleanMode,
            )
        }

        val options = listOf(
            buildRow("PROPORTIONAL", "Net-Income Proportional (Equitable)", propPctA),
            buildRow("FIFTY_FIFTY", "50 / 50 Equal Split", 50.0),
            buildRow("CUSTOM", String.format(Locale.US, "Custom Split (%.0f%% / %.0f%%)", customPctA, 100.0 - customPctA), customPctA),
        )

        val active = options.first { it.isSelected }
        val fiftyRow = options.first { it.modeKey == "FIFTY_FIFTY" }
        val propRow = options.first { it.modeKey == "PROPORTIONAL" }
        val lowerEarnerRelief = roundToCents(abs(fiftyRow.buyerAMonthlyDollars - propRow.buyerAMonthlyDollars))

        val headline = if (incB <= 0.0) {
            "Enter $nameB's monthly take-home pay to compare 50/50 vs. income-proportional PITI splits (your Diamond-Only vault balances remain 100% isolated)."
        } else {
            String.format(
                Locale.US,
                "%s: %s pays $%,.0f/mo (%.0f%%) · %s pays $%,.0f/mo (%.0f%%) across $%,.0f/mo PITI + shared bills.",
                active.title,
                nameA,
                active.buyerAMonthlyDollars,
                active.buyerASharePercent,
                nameB,
                active.buyerBMonthlyDollars,
                active.buyerBSharePercent,
                totalShared,
            )
        }

        return EquitableHouseholdSplitReport(
            buyerANickname = nameA,
            buyerBNickname = nameB,
            buyerAMonthlyNetIncomeDollars = incA,
            buyerBMonthlyNetIncomeDollars = incB,
            monthlyHousingPitiHoaDollars = housing,
            monthlySharedUtilitiesAndBillsDollars = sharedUtils,
            totalSharedMonthlyHouseholdDollars = totalShared,
            selectedModeKey = cleanMode,
            options = options,
            proportionalSavingsForLowerEarnerMonthlyDollars = lowerEarnerRelief,
            diamondVaultIsolationConfirmed = diamondOnlyModeEnabled,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 2. Dual-Buyer House-Tour Scorecard & Deal-Breaker Alignment
    // ------------------------------------------------------------------------

    fun evaluateDualBuyerTourScorecards(
        savedProperties: List<SavedPropertyEntity>,
        rawRatingsJson: String?,
        buyerANickname: String,
        buyerBNickname: String,
    ): DualBuyerTourScorecardReport {
        val nameA = buyerANickname.trim().ifBlank { "Buyer A (Me)" }
        val nameB = buyerBNickname.trim().ifBlank { "Partner / Co-Buyer" }
        val ratingsMap = parseDualBuyerRatings(rawRatingsJson)

        val realProps = savedProperties.filterNot { it.id.contains("sample", ignoreCase = true) }
        val activeProps = realProps.ifEmpty { savedProperties }

        val rows = activeProps.map { prop ->
            val pair = ratingsMap[prop.id] ?: DualBuyerPropertyScorePair(propertyId = prop.id)
            val a = pair.buyerA
            val b = pair.buyerB
            val scoreA = a.totalStarsOutOf25()
            val scoreB = b.totalStarsOutOf25()
            val bothRated = a.isRated() && b.isRated()
            val eitherRated = a.isRated() || b.isRated()

            val consensusPct = when {
                bothRated -> (((scoreA + scoreB) / 50.0) * 100.0).toInt().coerceIn(0, 100)
                a.isRated() -> ((scoreA / 25.0) * 100.0).toInt().coerceIn(0, 100)
                b.isRated() -> ((scoreB / 25.0) * 100.0).toInt().coerceIn(0, 100)
                else -> 0
            }

            val axisDiffs = if (bothRated) {
                listOf(
                    "Must-Haves" to abs(a.mustHavesStars - b.mustHavesStars),
                    "Yard & Lot" to abs(a.yardLotStars - b.yardLotStars),
                    "Layout" to abs(a.layoutSpaceStars - b.layoutSpaceStars),
                    "Kitchen/Bath" to abs(a.kitchenBathStars - b.kitchenBathStars),
                    "Location/School" to abs(a.locationSchoolStars - b.locationSchoolStars),
                )
            } else emptyList()

            val worstAxis = axisDiffs.maxByOrNull { it.second }
            val maxGap = worstAxis?.second ?: 0
            val dealBreaker = a.hasDealBreaker || b.hasDealBreaker

            val (code, badge) = when {
                !eitherRated -> "UNRATED" to "Not Toured Yet"
                dealBreaker -> "DEAL_BREAKER_VETO" to "Deal-Breaker Veto"
                bothRated && scoreA >= 20 && scoreB >= 20 && maxGap <= 1 -> "UNANIMOUS_FAVORITE" to "Mutual Top Pick"
                bothRated && maxGap >= 2 -> "SPLIT_DECISION" to "Split (${worstAxis?.first})"
                bothRated && consensusPct >= 70 -> "ALIGNED_CONTENDER" to "Aligned ($consensusPct%)"
                else -> "ALIGNED_CONTENDER" to if (bothRated) "$consensusPct% Match" else "1 Buyer Rated"
            }

            EvaluatedDualBuyerTourRow(
                propertyId = prop.id,
                address = prop.address,
                askingPriceDollars = prop.askingPrice,
                buyerARating = a,
                buyerBRating = b,
                buyerAScoreOutOf25 = scoreA,
                buyerBScoreOutOf25 = scoreB,
                combinedConsensusPercent = consensusPct,
                biggestDisagreementAxis = worstAxis?.takeIf { it.second >= 2 }?.first,
                maxAxisStarGap = maxGap,
                hasAnyDealBreaker = dealBreaker,
                alignmentCode = code,
                alignmentBadge = badge,
            )
        }.sortedWith(
            compareByDescending<EvaluatedDualBuyerTourRow> { !it.hasAnyDealBreaker && it.alignmentCode != "UNRATED" }
                .thenByDescending { it.combinedConsensusPercent }
        )

        val ratedCount = rows.count { it.alignmentCode != "UNRATED" }
        val topPick = rows.firstOrNull { !it.hasAnyDealBreaker && it.alignmentCode != "UNRATED" }?.address

        val headline = when {
            rows.isEmpty() -> "Save a PA listing in 3. Hunt to rate toured homes side-by-side with $nameB."
            ratedCount == 0 -> "Rate each toured home 1–5 stars independently for $nameA and $nameB to surface mutual winners and deal-breakers."
            topPick != null -> "Top Mutual Pick: $topPick (${rows.first().combinedConsensusPercent}% consensus across $ratedCount rated home(s))."
            else -> "All $ratedCount rated home(s) currently carry a Deal-Breaker veto — keep hunting!"
        }

        return DualBuyerTourScorecardReport(
            buyerANickname = nameA,
            buyerBNickname = nameB,
            rows = rows,
            ratedCount = ratedCount,
            topMutualPickAddress = topPick,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 3. Password-Encrypted .homekey Snapshot & Shortlist Share (AES-256-GCM)
    // ------------------------------------------------------------------------

    fun encryptHomeKeyPayload(plaintextJson: String, password: String): String {
        require(password.length >= 4) { "Password must be at least 4 characters." }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { rng.nextBytes(it) }

        val keyBytes = deriveAes256Key(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintextJson.toByteArray(StandardCharsets.UTF_8))

        val packed = ByteArray(salt.size + iv.size + ciphertext.size)
        System.arraycopy(salt, 0, packed, 0, salt.size)
        System.arraycopy(iv, 0, packed, salt.size, iv.size)
        System.arraycopy(ciphertext, 0, packed, salt.size + iv.size, ciphertext.size)

        return ENVELOPE_HEADER + Base64.getEncoder().encodeToString(packed)
    }

    fun decryptHomeKeyPayload(armoredBundle: String, password: String): Result<String> = runCatching {
        val trimmed = armoredBundle.trim()
        require(trimmed.startsWith(ENVELOPE_HEADER)) { "Not a valid .homekey AES-256-GCM encrypted bundle." }
        require(password.length >= 4) { "Enter the bundle password (4+ characters)." }

        val b64 = trimmed.removePrefix(ENVELOPE_HEADER).replace("\\s+".toRegex(), "")
        val packed = Base64.getDecoder().decode(b64)
        require(packed.size > SALT_BYTES + IV_BYTES + 16) { "Encrypted .homekey payload is truncated." }

        val salt = packed.copyOfRange(0, SALT_BYTES)
        val iv = packed.copyOfRange(SALT_BYTES, SALT_BYTES + IV_BYTES)
        val ciphertext = packed.copyOfRange(SALT_BYTES + IV_BYTES, packed.size)

        val keyBytes = deriveAes256Key(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
    }

    private fun deriveAes256Key(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    fun buildShortlistSharePlaintextJson(
        savedProperties: List<SavedPropertyEntity>,
        rawRatingsJson: String?,
        buyerANickname: String,
        buyerBNickname: String,
    ): String {
        val realProps = savedProperties.filterNot { it.id.contains("sample", ignoreCase = true) }
        val propsToShare = realProps.ifEmpty { savedProperties }
        val arr = JSONArray()
        propsToShare.forEach { p ->
            arr.put(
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
                    .put("updatedAt", p.updatedAt)
            )
        }
        return JSONObject()
            .put("schema", "homekey-shortlist-v1")
            .put("buyerANickname", buyerANickname)
            .put("buyerBNickname", buyerBNickname)
            .put("savedProperties", arr)
            .put("dualBuyerTourRatingsJson", rawRatingsJson.orEmpty().ifBlank { "{}" })
            .toString()
    }

    // ------------------------------------------------------------------------
    // 4. Family Gift & Donor Documentation Tracker (Conventional vs. FHA/PHFA)
    // ------------------------------------------------------------------------

    fun evaluateFamilyGiftTracker(rawGiftsJson: String?): FamilyGiftDocumentationReport {
        val records = parseFamilyGifts(rawGiftsJson)
        if (records.isEmpty()) {
            return FamilyGiftDocumentationReport(
                rows = emptyList(),
                totalPledgedDollars = 0.0,
                totalTransferredDollars = 0.0,
                underwritingReadyDollars = 0.0,
                pendingPaperworkCount = 0,
                statusHeadline = "No family gift funds logged ($0 assumed — add a gift only if a relative is contributing toward down payment or closing).",
            )
        }

        val rows = records.map { rec ->
            val missing = mutableListOf<String>()
            if (!rec.giftLetterSigned) missing.add("Signed Gift Letter (no-repayment clause)")
            if (rec.transferredDollars + 0.01 < rec.pledgedDollars) missing.add("Transfer to Diamond account")
            if (!rec.wireOrCheckReceiptSaved) missing.add("Wire / Certified Check receipt")
            if (rec.loanRuleType == "FHA_PHFA" && !rec.donorBankStatementVerified) {
                missing.add("Donor 30-day bank statement (FHA/PHFA rule)")
            }
            EvaluatedFamilyGiftRow(
                record = rec,
                isFullyDocumentedForUnderwriting = missing.isEmpty(),
                missingStepsSummary = if (missing.isEmpty()) "100% Underwriter-Cleared" else "Missing: ${missing.joinToString(" · ")}",
            )
        }

        val totalPledged = roundToCents(rows.sumOf { it.record.pledgedDollars })
        val totalTransferred = roundToCents(rows.sumOf { it.record.transferredDollars })
        val readyDollars = roundToCents(
            rows.filter { it.isFullyDocumentedForUnderwriting }.sumOf { it.record.transferredDollars }
        )
        val pendingCount = rows.count { !it.isFullyDocumentedForUnderwriting }

        val headline = if (pendingCount == 0) {
            String.format(
                Locale.US,
                "All %d gift(s) ($%,.0f) are 100%% paper-trailed and underwriter-ready!",
                rows.size,
                readyDollars,
            )
        } else {
            String.format(
                Locale.US,
                "$%,.0f pledged ($%,.0f underwriter-cleared) · %d gift(s) still need donor letter/receipt verification.",
                totalPledged,
                readyDollars,
                pendingCount,
            )
        }

        return FamilyGiftDocumentationReport(
            rows = rows,
            totalPledgedDollars = totalPledged,
            totalTransferredDollars = totalTransferred,
            underwritingReadyDollars = readyDollars,
            pendingPaperworkCount = pendingCount,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 5. 3-Minute Monthly "Money & House Check-In" Guided Review
    // ------------------------------------------------------------------------

    fun evaluateMonthlyGuidedCheckIn(
        selectedMonthKey: String,
        monthTransactions: List<BudgetTransactionEntity>,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        houseDeposits: List<HouseDepositEntity>,
        completedCheckInsCsv: String?,
    ): MonthlyGuidedCheckInReport {
        val ym = runCatching { YearMonth.parse(selectedMonthKey) }.getOrElse { YearMonth.now() }
        val priorMonthKey = ym.minusMonths(1).toString()
        val completedSet = completedCheckInsCsv.orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
        val isDone = ym.toString() in completedSet

        val income = roundToCents(
            monthTransactions.filter { it.type == "INCOME" }.sumOf { it.amount }
        )
        val expenses = roundToCents(
            monthTransactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        )
        val txDeposits = monthTransactions.filter { it.type == "HOUSE_DEPOSIT" }.sumOf { it.amount }
        val tableDeposits = houseDeposits.filter {
            it.dateIso.startsWith(ym.toString()) && it.sourceType != "ACCOUNT_SYNC" && it.sourceType != "INITIAL_BALANCE"
        }.sumOf { it.amount }
        val houseSetAside = roundToCents(maxOf(txDeposits, tableDeposits))

        val savingsRate = if (income > 0.0) {
            roundToCents(((income - expenses) / income) * 100.0)
        } else 0.0

        val priorExpenses = roundToCents(
            allEligibleTransactions.filter { it.monthKey == priorMonthKey && it.type == "EXPENSE" }.sumOf { it.amount }
        )
        val momDelta = roundToCents(expenses - priorExpenses)

        val spendByCat = monthTransactions
            .filter { it.type == "EXPENSE" }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        var worstCatName: String? = null
        var worstOverrun = 0.0
        categories.forEach { cat ->
            val spent = spendByCat[cat.id] ?: 0.0
            val diff = spent - cat.monthlyLimit
            if (diff > worstOverrun) {
                worstOverrun = diff
                worstCatName = cat.name
            }
        }
        if (worstCatName == null && spendByCat.isNotEmpty()) {
            val topCatId = spendByCat.maxByOrNull { it.value }?.key
            worstCatName = categories.firstOrNull { it.id == topCatId }?.name ?: "Discretionary"
            worstOverrun = 0.0
        }

        val winSummary = if (income > 0.0) {
            String.format(
                Locale.US,
                "1. Cash-Flow Win: $%,.0f in vs. $%,.0f spent (%.1f%% net savings rate, $%,.0f set aside for Home).",
                income,
                expenses,
                savingsRate,
                houseSetAside,
            )
        } else {
            String.format(
                Locale.US,
                "1. Cash-Flow Snapshot: $%,.0f verified expenses logged in %s ($%,.0f Home set-aside).",
                expenses,
                ym,
                houseSetAside,
            )
        }

        val driftSummary = if (worstOverrun > 1.0 && worstCatName != null) {
            String.format(
                Locale.US,
                "2. Top Envelope Drift: %s ran +$%,.0f above its monthly envelope limit.",
                worstCatName,
                worstOverrun,
            )
        } else if (priorExpenses > 0.0) {
            String.format(
                Locale.US,
                "2. Month-over-Month Pace: All envelopes within cap (%s$%,.0f vs. %s).",
                if (momDelta >= 0) "+" else "-",
                abs(momDelta),
                priorMonthKey,
            )
        } else {
            "2. Envelope Discipline: Zero category overruns recorded so far this month."
        }

        val nextAction = when {
            worstOverrun > 25.0 && worstCatName != null ->
                String.format(
                    Locale.US,
                    "3. Next Month's 1 Adjustment: Trim %s by $%,.0f (or raise its cap honestly) and auto-transfer your Home deposit on Payday #1.",
                    worstCatName,
                    (worstOverrun * 0.5).coerceAtLeast(20.0),
                )
            income > expenses + 100.0 ->
                String.format(
                    Locale.US,
                    "3. Next Month's 1 Adjustment: Sweep 50%% of your +$%,.0f unspent cash-flow surplus straight into Diamond House HYSA.",
                    income - expenses,
                )
            else ->
                "3. Next Month's 1 Adjustment: Lock in one 3-day Zero-Wants streak in Week 1 to protect your Checking cushion."
        }

        val headline = if (isDone) {
            "$ym 3-Minute Check-In Completed — cash flow, category drift & next-month action locked!"
        } else {
            "3-Minute $ym Check-In Ready: review your real cash-flow win, top drift & single next-month move."
        }

        return MonthlyGuidedCheckInReport(
            selectedMonthKey = ym.toString(),
            isCompletedForMonth = isDone,
            verifiedMonthIncomeDollars = income,
            verifiedMonthExpenseDollars = expenses,
            verifiedMonthHouseSetAsideDollars = houseSetAside,
            netSavingsRatePercent = savingsRate,
            topDriftCategoryName = worstCatName,
            topDriftDeltaDollars = roundToCents(worstOverrun),
            priorMonthExpenseTotalDollars = priorExpenses,
            monthOverMonthSpendDeltaDollars = momDelta,
            cashFlowWinStepSummary = winSummary,
            categoryDriftStepSummary = driftSummary,
            nextMonthSingleActionPrompt = nextAction,
            statusHeadline = headline,
        )
    }

    // ------------------------------------------------------------------------
    // 6. Privacy-Safe Milestone Victory Cards (% Only — Zero Dollar Figures)
    // ------------------------------------------------------------------------

    fun evaluatePrivacySafeMilestones(
        verifiedHouseSavedDollars: Double,
        totalCashToCloseTargetDollars: Double,
        earnestMoneyTargetDollars: Double,
        currentNoSpendStreakDays: Int,
        goalName: String,
    ): PrivacySafeMilestoneReport {
        val target = totalCashToCloseTargetDollars.coerceAtLeast(1.0)
        val saved = verifiedHouseSavedDollars.coerceAtLeast(0.0)
        val pct = ((saved / target) * 100.0).toInt().coerceIn(0, 100)
        val emdReady = earnestMoneyTargetDollars > 0.0 && saved >= earnestMoneyTargetDollars
        val cleanGoal = goalName.trim().ifBlank { "PA Home Goal" }

        fun cardText(badgeTitle: String, progressPct: Int): String = buildString {
            append("🔑 HomeKey Milestone Unlocked: $badgeTitle!\n")
            append("🏡 $cleanGoal Progress: $progressPct% Complete")
            if (currentNoSpendStreakDays > 0) {
                append(" · 🔥 ${currentNoSpendStreakDays}-Day No-Spend Streak")
            }
            append("\n(Shared via HomeKey Privacy-Safe Mode — $0 balances exposed)")
        }

        val badges = listOf(
            PrivacySafeMilestoneBadge(
                key = "M_10_FOUNDATION",
                title = "10% Foundation Brick Laid",
                thresholdPercent = 10,
                isUnlocked = pct >= 10,
                shareablePrivacySafeText = cardText("10% Foundation Brick Laid", maxOf(pct, 10)),
            ),
            PrivacySafeMilestoneBadge(
                key = "M_EMD_READY",
                title = "PA Earnest Money Deposit Ready",
                thresholdPercent = 15,
                isUnlocked = emdReady,
                shareablePrivacySafeText = cardText("PA Earnest Money Deposit Ready", pct),
            ),
            PrivacySafeMilestoneBadge(
                key = "M_25_QUARTER",
                title = "25% Quarter-Way to Keys",
                thresholdPercent = 25,
                isUnlocked = pct >= 25,
                shareablePrivacySafeText = cardText("25% Quarter-Way to Keys", maxOf(pct, 25)),
            ),
            PrivacySafeMilestoneBadge(
                key = "M_50_HALFWAY",
                title = "50% Halfway Milestone",
                thresholdPercent = 50,
                isUnlocked = pct >= 50,
                shareablePrivacySafeText = cardText("50% Halfway Milestone", maxOf(pct, 50)),
            ),
            PrivacySafeMilestoneBadge(
                key = "M_75_HOMESTRETCH",
                title = "75% PA Home Stretch",
                thresholdPercent = 75,
                isUnlocked = pct >= 75,
                shareablePrivacySafeText = cardText("75% PA Home Stretch", maxOf(pct, 75)),
            ),
            PrivacySafeMilestoneBadge(
                key = "M_100_KEYS_READY",
                title = "100% Closing-Table & Keys Ready",
                thresholdPercent = 100,
                isUnlocked = pct >= 100,
                shareablePrivacySafeText = cardText("100% Closing-Table & Keys Ready", 100),
            ),
        )

        val unlocked = badges.filter { it.isUnlocked }
        val latestShare = unlocked.lastOrNull()?.shareablePrivacySafeText
            ?: cardText("On the Road to Keys ($pct%)", pct)

        return PrivacySafeMilestoneReport(
            overallProgressPercent = pct,
            earnestMoneyUnlocked = emdReady,
            currentNoSpendStreakDays = currentNoSpendStreakDays.coerceAtLeast(0),
            unlockedCount = unlocked.size,
            milestones = badges,
            latestUnlockedShareText = latestShare,
            statusHeadline = "$pct% toward Keys · ${unlocked.size}/${badges.size} privacy-safe victory cards unlocked ($0 dollar amounts exposed).",
        )
    }
}
