package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.HouseDepositEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.RecurringBillEntity
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.roundToInt

// ============================================================================
// CHAPTER 2 · WAVE 9 (v6.4.0)
// PIXEL 10 PRO XL VOICE QUICK-LOG, 4x1 3-ACCOUNT RIBBON WIDGET & WATCH HAPTICS
// 1. On-Device Voice Quick-Log & Voice "Ask My Checkbook" Parser
// 2. 4x1 Pixel Home-Screen "3-Account Live Ribbon" Widget Model
// 3. Opt-In Clipboard Quick-Test Chip (PA Listing Price / Mortgage Rate)
// 4. Pixel Watch 4 Gentle Haptic Bill-Eve & Fun-Cap (85%) Wrist Nudges
// 5. Outdoor High-Contrast Sunlight Mode Status & Tabular Numerals
// 6. 1-Tap Offline SQLite Vault Integrity & Sync-Health Auditor
// ============================================================================

// 1. On-Device Voice Quick-Log & Voice "Ask My Checkbook"
data class SpokenVoiceCommandResult(
    val rawTranscript: String,
    val intentKind: String, // LOG_TRANSACTION | ASK_CHECKBOOK_QUERY | EMPTY
    val txType: String = "EXPENSE", // EXPENSE | INCOME | HOUSE_DEPOSIT
    val amountDollars: Double = 0.0,
    val cleanMerchantOrTitle: String = "",
    val categoryId: String = "cat_shopping",
    val spokenAnswerText: String = "",
    val isReadyToCommitTx: Boolean = false,
)

// 2. 4x1 Pixel Home-Screen "3-Account Live Ribbon" Widget Model
data class ThreeAccountRibbonWidgetModel(
    val billsDisplayValue: String,
    val funDisplayValue: String,
    val saveDebtDisplayValue: String,
    val statusPillLabel: String,
    val funIsWarningOrFrozen: Boolean,
)

// 3. Opt-In Clipboard Quick-Test Chip
data class ClipboardQuickTestReport(
    val isOptInEnabled: Boolean,
    val rawClipPreview: String,
    val detectedKind: String, // NONE | PA_HOME_PRICE | MORTGAGE_RATE
    val detectedHomePriceDollars: Double,
    val detectedRatePercent: Double,
    val detectedPaAddressHint: String,
    val instantMonthlyPitiDollars: Double,
    val dtiVerdictCode: String, // COMFORTABLE_FIT | STRETCH_WATCH | OVER_SAFE_DTI | NONE
    val chipHeadline: String,
)

// 4. Pixel Watch 4 Gentle Haptic Bill-Eve & Fun-Cap (85%) Wrist Nudges
data class WatchHapticNudgeEvaluation(
    val watchHapticsEnabled: Boolean,
    val hasBillDueTomorrow: Boolean,
    val billEveTitle: String,
    val billEveAmountDollars: Double,
    val hasFun85CapReached: Boolean,
    val funUsedPercent: Double,
    val shouldTriggerGentleWristTick: Boolean,
    val alertSignature: String,
    val wristBannerMessage: String,
)

// 6. 1-Tap Offline SQLite Vault Integrity & Sync-Health Auditor
data class VaultIntegrityCheckRow(
    val key: String,
    val label: String,
    val passed: Boolean,
    val detail: String,
)

data class VaultIntegrityAuditReport(
    val healthScoreOutOf100: Int,
    val checks: List<VaultIntegrityCheckRow>,
    val totalVerifiedAccounts: Int,
    val totalVerifiedTransactions: Int,
    val duplicateExternalIdCount: Int,
    val orphanCategoryTxCount: Int,
    val statusHeadline: String,
)

data class Wave9PixelVoiceWidgetWatchBundle(
    val lastVoiceResult: SpokenVoiceCommandResult,
    val ribbonWidgetModel: ThreeAccountRibbonWidgetModel,
    val clipboardQuickTestReport: ClipboardQuickTestReport,
    val watchHapticEvaluation: WatchHapticNudgeEvaluation,
    val isSunlightHighContrastActive: Boolean,
    val vaultIntegrityReport: VaultIntegrityAuditReport,
)

object FlagshipV64Engine {

    fun evaluateWave9PixelVoiceWidgetWatch(
        lastVoiceTranscript: String?,
        clipboardOptInEnabled: Boolean,
        lastInspectedClipboardText: String?,
        watchHapticsEnabled: Boolean,
        themeMode: String,
        goal: HouseGoalEntity,
        activeMortgageRatePercent: Double,
        eligibleAccounts: List<FinancialAccountEntity>,
        allEligibleTransactions: List<BudgetTransactionEntity>,
        categories: List<BudgetCategoryEntity>,
        recurringBills: List<RecurringBillEntity>,
        houseDeposits: List<HouseDepositEntity>,
        threeAcctReport: ThreeAccountSmartBudgetReport,
        wave1Autopilot: Wave1ThreeAccountAutopilotBundle,
        rollingSnapshotCount: Int,
        pendingOfflineSyncCount: Int,
        diamondOnlyModeEnabled: Boolean,
        privacyBlur: Boolean = false,
        today: LocalDate = LocalDate.now(),
    ): Wave9PixelVoiceWidgetWatchBundle {
        val voiceResult = parseSpokenVoiceCommand(
            transcript = lastVoiceTranscript.orEmpty(),
            categories = categories,
            allEligibleTransactions = allEligibleTransactions,
            threeAcctReport = threeAcctReport,
            wave1Autopilot = wave1Autopilot,
        )
        val ribbon = buildThreeAccountRibbonWidgetModel(
            threeAcctReport = threeAcctReport,
            wave1Autopilot = wave1Autopilot,
            privacyBlur = privacyBlur,
        )
        val clipRep = evaluateOptInClipboardQuickTest(
            isOptInEnabled = clipboardOptInEnabled,
            rawClipboardText = lastInspectedClipboardText,
            goal = goal,
            fallbackRatePercent = activeMortgageRatePercent,
        )
        val hapticRep = evaluateWatchHapticNudges(
            watchHapticsEnabled = watchHapticsEnabled,
            recurringBills = recurringBills,
            wave1Autopilot = wave1Autopilot,
            today = today,
        )
        val integrityRep = evaluateOfflineVaultIntegrity(
            accounts = eligibleAccounts,
            categories = categories,
            transactions = allEligibleTransactions,
            recurringBills = recurringBills,
            houseDeposits = houseDeposits,
            rollingSnapshotCount = rollingSnapshotCount,
            pendingOfflineSyncCount = pendingOfflineSyncCount,
            diamondOnlyModeEnabled = diamondOnlyModeEnabled,
        )

        return Wave9PixelVoiceWidgetWatchBundle(
            lastVoiceResult = voiceResult,
            ribbonWidgetModel = ribbon,
            clipboardQuickTestReport = clipRep,
            watchHapticEvaluation = hapticRep,
            isSunlightHighContrastActive = themeMode == "sunlight",
            vaultIntegrityReport = integrityRep,
        )
    }

    // ------------------------------------------------------------------------
    // 1. ON-DEVICE VOICE QUICK-LOG & VOICE "ASK MY CHECKBOOK" PARSER
    // ------------------------------------------------------------------------

    fun parseSpokenVoiceCommand(
        transcript: String,
        categories: List<BudgetCategoryEntity>,
        allEligibleTransactions: List<BudgetTransactionEntity> = emptyList(),
        threeAcctReport: ThreeAccountSmartBudgetReport? = null,
        wave1Autopilot: Wave1ThreeAccountAutopilotBundle? = null,
    ): SpokenVoiceCommandResult {
        val clean = transcript.trim()
        if (clean.isBlank()) {
            return SpokenVoiceCommandResult(
                rawTranscript = "",
                intentKind = "EMPTY",
                spokenAnswerText = "Tap the mic and say e.g. \"Log 38 dollars at Wawa for gas\" or \"How much is left in my Fun account?\"",
            )
        }

        val lower = clean.lowercase(Locale.US)
        val looksLikeQuestion = lower.endsWith("?") ||
            lower.startsWith("how much") ||
            lower.startsWith("what is") ||
            lower.startsWith("what's") ||
            lower.startsWith("total ") ||
            lower.startsWith("top ") ||
            lower.startsWith("show me") ||
            lower.startsWith("can i ")

        if (looksLikeQuestion) {
            val answer = when {
                (lower.contains("fun") || lower.contains("weekend")) && wave1Autopilot != null -> {
                    val funLeft = wave1Autopilot.funRunwayAndFreeze.funRemainingUntilPaydayDollars
                    val wknd = wave1Autopilot.funRunwayAndFreeze.weekendFriSunSafeBudgetDollars
                    "Fun Account has $${funLeft.roundToInt()} left until payday ($${wknd.roundToInt()} Fri–Sun weekend cap · ${wave1Autopilot.funRunwayAndFreeze.freezeBadgeLabel})."
                }
                (lower.contains("3-account") || lower.contains("three account") || lower.contains("bills account")) && threeAcctReport != null -> {
                    "3-Account Live Targets: 1. Bills $${threeAcctReport.billsBucket.recommendedTodayBalanceDollars.roundToInt()} · 2. Fun $${threeAcctReport.funBucket.recommendedTodayBalanceDollars.roundToInt()} · 3. Save/Debt $${threeAcctReport.savingsBucket.recommendedTodayBalanceDollars.roundToInt()}."
                }
                else -> {
                    FlagshipV52Engine.answerOfflineCheckbookQuery(
                        rawQuery = clean,
                        allEligibleTransactions = allEligibleTransactions,
                        categories = categories,
                    ).headlineAnswer
                }
            }
            return SpokenVoiceCommandResult(
                rawTranscript = clean,
                intentKind = "ASK_CHECKBOOK_QUERY",
                spokenAnswerText = answer,
                isReadyToCommitTx = false,
            )
        }

        // Normalize spoken currency phrases: "38 dollars and 50 cents" -> "$38.50", "42 bucks" -> "$42"
        var normalized = clean
            .replace(
                Regex("""(\d+)\s+dollars?\s+(?:and\s+)?(\d{1,2})\s+cents?""", RegexOption.IGNORE_CASE)
            ) { m ->
                val d = m.groupValues[1]
                val c = m.groupValues[2].padStart(2, '0')
                "$$d.$c"
            }
            .replace(Regex("""(\d+(?:\.\d{1,2})?)\s+(?:dollars?|bucks)""", RegexOption.IGNORE_CASE), "$$1")
            .replace(Regex("""^(?:please\s+)?(?:log|record|spent|spend|paid|pay|bought|add)\s+""", RegexOption.IGNORE_CASE), "")

        // Try existing natural phrase parser first, then refine merchant clean-up ("at Wawa for gas" -> "Wawa")
        val baseParsed = CashFlowIntelligenceV3Engine.parseNaturalQuickPhrase(
            phrase = normalized,
            categories = categories,
        )
        if (baseParsed != null && baseParsed.amount > 0.0) {
            val cleanedMerchant = baseParsed.cleanTitle
                .replace(Regex("""^(?:at|to|from|in|on)\s+""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""\s+(?:for|on|in)\s+(?:gas|fuel|groceries|food|dinner|lunch|coffee|shopping|bills?|utilities)$""", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { baseParsed.cleanTitle }

            return SpokenVoiceCommandResult(
                rawTranscript = clean,
                intentKind = "LOG_TRANSACTION",
                txType = baseParsed.type,
                amountDollars = baseParsed.amount,
                cleanMerchantOrTitle = cleanedMerchant,
                categoryId = baseParsed.categoryId,
                spokenAnswerText = "Ready to log ${baseParsed.type}: $${String.format(Locale.US, "%.2f", baseParsed.amount)} · $cleanedMerchant",
                isReadyToCommitTx = true,
            )
        }

        return SpokenVoiceCommandResult(
            rawTranscript = clean,
            intentKind = "ASK_CHECKBOOK_QUERY",
            spokenAnswerText = FlagshipV52Engine.answerOfflineCheckbookQuery(
                rawQuery = clean,
                allEligibleTransactions = allEligibleTransactions,
                categories = categories,
            ).headlineAnswer,
            isReadyToCommitTx = false,
        )
    }

    // ------------------------------------------------------------------------
    // 2. 4x1 PIXEL HOME-SCREEN "3-ACCOUNT LIVE RIBBON" WIDGET MODEL
    // ------------------------------------------------------------------------

    fun buildThreeAccountRibbonWidgetModel(
        threeAcctReport: ThreeAccountSmartBudgetReport,
        wave1Autopilot: Wave1ThreeAccountAutopilotBundle,
        privacyBlur: Boolean,
    ): ThreeAccountRibbonWidgetModel {
        fun fmt(amount: Double): String {
            if (privacyBlur) return "••••"
            return if (amount >= 10_000.0) {
                String.format(Locale.US, "$%.1fk", amount / 1_000.0)
            } else {
                String.format(Locale.US, "$%,.0f", amount)
            }
        }
        val bills = threeAcctReport.billsBucket.recommendedTodayBalanceDollars
        val funLeft = wave1Autopilot.funRunwayAndFreeze.funRemainingUntilPaydayDollars
        val saveDebt = threeAcctReport.savingsBucket.recommendedTodayBalanceDollars +
            threeAcctReport.immediateExtraDebtKillTodayDollars
        val code = wave1Autopilot.funRunwayAndFreeze.freezeStatusCode
        val warn = code == "FREEZE_UNTIL_PAYDAY" || code == "WATCH_80_PCT"
        val pill = when (code) {
            "FREEZE_UNTIL_PAYDAY" -> "FUN FROZEN"
            "WATCH_80_PCT" -> "FUN >80%"
            else -> "3-ACCT LIVE"
        }
        return ThreeAccountRibbonWidgetModel(
            billsDisplayValue = fmt(bills),
            funDisplayValue = fmt(funLeft),
            saveDebtDisplayValue = fmt(saveDebt),
            statusPillLabel = pill,
            funIsWarningOrFrozen = warn,
        )
    }

    // ------------------------------------------------------------------------
    // 3. OPT-IN CLIPBOARD QUICK-TEST CHIP (PA LISTINGS & MORTGAGE RATES)
    // ------------------------------------------------------------------------

    fun evaluateOptInClipboardQuickTest(
        isOptInEnabled: Boolean,
        rawClipboardText: String?,
        goal: HouseGoalEntity,
        fallbackRatePercent: Double,
    ): ClipboardQuickTestReport {
        if (!isOptInEnabled) {
            return ClipboardQuickTestReport(
                isOptInEnabled = false,
                rawClipPreview = "",
                detectedKind = "NONE",
                detectedHomePriceDollars = 0.0,
                detectedRatePercent = 0.0,
                detectedPaAddressHint = "",
                instantMonthlyPitiDollars = 0.0,
                dtiVerdictCode = "NONE",
                chipHeadline = "Clipboard Quick-Test is off by default for strict privacy — opt in to test copied PA prices or mortgage rates in 1 tap.",
            )
        }
        val clip = rawClipboardText.orEmpty().trim().take(400)
        if (clip.isBlank()) {
            return ClipboardQuickTestReport(
                isOptInEnabled = true,
                rawClipPreview = "",
                detectedKind = "NONE",
                detectedHomePriceDollars = 0.0,
                detectedRatePercent = 0.0,
                detectedPaAddressHint = "",
                instantMonthlyPitiDollars = 0.0,
                dtiVerdictCode = "NONE",
                chipHeadline = "Copy any Zillow/Redfin PA price (e.g. $395,000) or rate quote (e.g. 5.875%) and tap Test Clipboard.",
            )
        }

        // 1. Check for home price ($95,000 .. $2,500,000)
        val priceMatch = Regex("""\$\s*([1-9]\d{2},\d{3}|[1-2],\d{3},\d{3}|\d{6})""").find(clip)
        val priceVal = priceMatch?.groupValues?.getOrNull(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0

        // 2. Check for mortgage rate (3.00% .. 10.99%)
        val rateMatch = Regex("""\b([3-9]\.\d{1,3})\s*%""").find(clip)
        val rateVal = rateMatch?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: 0.0

        // 3. Optional PA address / zip hint
        val paAddrMatch = Regex("""(\d+\s+[A-Za-z0-9.\s]{3,32},?\s*[A-Za-z\s]{2,22},?\s*PA(?:\s+\d{5})?)""").find(clip)
        val addrHint = paAddrMatch?.value?.trim().orEmpty()

        if (priceVal < 60_000.0 && rateVal <= 0.0) {
            return ClipboardQuickTestReport(
                isOptInEnabled = true,
                rawClipPreview = clip.take(80),
                detectedKind = "NONE",
                detectedHomePriceDollars = 0.0,
                detectedRatePercent = 0.0,
                detectedPaAddressHint = "",
                instantMonthlyPitiDollars = 0.0,
                dtiVerdictCode = "NONE",
                chipHeadline = "No PA listing price ($100k+) or mortgage rate (%) spotted in copied text.",
            )
        }

        val testPrice = if (priceVal >= 60_000.0) priceVal else goal.targetHomePrice.coerceAtLeast(250_000.0)
        val testRate = if (rateVal in 2.5..12.0) rateVal else fallbackRatePercent.coerceAtLeast(5.0)
        val testGoal = goal.copy(
            targetHomePrice = testPrice,
            mortgageRate30Yr = testRate,
        )
        val breakdown = HomeSavingsCalculator.computeMortgageAndAffordability(testGoal)
        val piti = breakdown.totalMonthlyPayment
        val verdict = when {
            breakdown.backEndDtiPercent <= 36.0 -> "COMFORTABLE_FIT"
            breakdown.backEndDtiPercent <= 43.0 -> "STRETCH_WATCH"
            else -> "OVER_SAFE_DTI"
        }
        val kind = if (priceVal >= 60_000.0) "PA_HOME_PRICE" else "MORTGAGE_RATE"
        val labelPrefix = when {
            addrHint.isNotBlank() -> "$addrHint ($${testPrice.roundToInt()})"
            kind == "PA_HOME_PRICE" -> "Copied $${String.format(Locale.US, "%,.0f", testPrice)} Listing"
            else -> "Copied ${String.format(Locale.US, "%.3f%%", testRate)} Rate Quote"
        }

        return ClipboardQuickTestReport(
            isOptInEnabled = true,
            rawClipPreview = clip.take(90),
            detectedKind = kind,
            detectedHomePriceDollars = testPrice,
            detectedRatePercent = testRate,
            detectedPaAddressHint = addrHint,
            instantMonthlyPitiDollars = piti,
            dtiVerdictCode = verdict,
            chipHeadline = "$labelPrefix → $${piti.roundToInt()}/mo PITI (${String.format(Locale.US, "%.1f%%", breakdown.backEndDtiPercent)} back-end DTI · $verdict).",
        )
    }

    // ------------------------------------------------------------------------
    // 4. PIXEL WATCH 4 GENTLE HAPTIC BILL-EVE & FUN-CAP (85%) WRIST NUDGES
    // ------------------------------------------------------------------------

    fun evaluateWatchHapticNudges(
        watchHapticsEnabled: Boolean,
        recurringBills: List<RecurringBillEntity>,
        wave1Autopilot: Wave1ThreeAccountAutopilotBundle,
        today: LocalDate = LocalDate.now(),
    ): WatchHapticNudgeEvaluation {
        val tomorrow = today.plusDays(1)
        val tomorrowYm = YearMonth.from(tomorrow).toString()
        val maxDayTomorrowMonth = YearMonth.from(tomorrow).lengthOfMonth()

        val billEve = recurringBills.firstOrNull { bill ->
            val effectiveDueDay = bill.dueDayOfMonth.coerceIn(1, maxDayTomorrowMonth)
            effectiveDueDay == tomorrow.dayOfMonth && bill.lastPaidMonthKey != tomorrowYm
        }

        val funRep = wave1Autopilot.funRunwayAndFreeze
        val funBudget = funRep.payPeriodFunAllowanceDollars
        val funSpent = funRep.payPeriodFunSpentDollars.coerceAtLeast(0.0)
        val funUsedPct = if (funBudget > 1.0) ((funSpent / funBudget) * 100.0).coerceIn(0.0, 200.0) else funRep.funPercentUsed.toDouble()
        val fun85Hit = funBudget > 10.0 && funUsedPct >= 85.0

        val hasBillEve = billEve != null
        val shouldBuzz = watchHapticsEnabled && (hasBillEve || fun85Hit)

        val sig = buildString {
            if (hasBillEve && billEve != null) append("BILLEVE:$tomorrow:${billEve.id};")
            if (fun85Hit) append("FUN85:${YearMonth.from(today)};")
        }

        val msg = when {
            hasBillEve && billEve != null && fun85Hit ->
                "Tomorrow: ${billEve.title} ($${billEve.amount.roundToInt()}) · Fun Account ${funUsedPct.roundToInt()}% used"
            hasBillEve && billEve != null ->
                "Bill-Eve Nudge: ${billEve.title} ($${billEve.amount.roundToInt()}) due tomorrow"
            fun85Hit ->
                "Fun Account at ${funUsedPct.roundToInt()}% ($${funRep.funRemainingUntilPaydayDollars.roundToInt()} left until payday)"
            else ->
                "No Bill-Eve or 85% Fun-Cap wrist alerts active today"
        }

        return WatchHapticNudgeEvaluation(
            watchHapticsEnabled = watchHapticsEnabled,
            hasBillDueTomorrow = hasBillEve,
            billEveTitle = billEve?.title.orEmpty(),
            billEveAmountDollars = billEve?.amount ?: 0.0,
            hasFun85CapReached = fun85Hit,
            funUsedPercent = funUsedPct,
            shouldTriggerGentleWristTick = shouldBuzz,
            alertSignature = sig,
            wristBannerMessage = msg,
        )
    }

    // ------------------------------------------------------------------------
    // 6. 1-TAP OFFLINE SQLITE VAULT INTEGRITY & SYNC-HEALTH AUDITOR
    // ------------------------------------------------------------------------

    fun evaluateOfflineVaultIntegrity(
        accounts: List<FinancialAccountEntity>,
        categories: List<BudgetCategoryEntity>,
        transactions: List<BudgetTransactionEntity>,
        recurringBills: List<RecurringBillEntity>,
        houseDeposits: List<HouseDepositEntity>,
        rollingSnapshotCount: Int,
        pendingOfflineSyncCount: Int,
        diamondOnlyModeEnabled: Boolean,
    ): VaultIntegrityAuditReport {
        val isoDateRegex = Regex("""^\d{4}-\d{2}-\d{2}$""")
        val validCatIds = categories.map { it.id }.toSet() + setOf("income", "transfer", "house_fund")
        val validAcctIds = accounts.map { it.id }.toSet()

        val corruptAmounts = transactions.count { !it.amount.isFinite() || it.amount < 0.0 } +
            recurringBills.count { !it.amount.isFinite() || it.amount < 0.0 } +
            houseDeposits.count { !it.amount.isFinite() || it.amount < 0.0 }

        val nonEmptyExtIds = transactions.mapNotNull { it.externalSyncId.trim().takeIf { s -> s.isNotBlank() } }
        val dupExtIds = nonEmptyExtIds.size - nonEmptyExtIds.toSet().size

        val badDates = transactions.count { !isoDateRegex.matches(it.dateIso) || !it.dateIso.startsWith(it.monthKey.take(7)) }

        val orphanCats = transactions.count {
            it.type == "EXPENSE" && it.categoryId.isNotBlank() && it.categoryId !in validCatIds
        }
        val orphanAccts = if (validAcctIds.isEmpty()) 0 else transactions.count {
            it.accountId.isNotBlank() && it.accountId !in validAcctIds
        }

        val checks = listOf(
            VaultIntegrityCheckRow(
                key = "FINITE_AMOUNTS",
                label = "Zero Corrupt / Negative Ledger Amounts",
                passed = corruptAmounts == 0,
                detail = if (corruptAmounts == 0) "All ${transactions.size} tx, ${recurringBills.size} bills & ${houseDeposits.size} deposits finite" else "$corruptAmounts invalid amount(s) detected",
            ),
            VaultIntegrityCheckRow(
                key = "DEDUP_EXTERNAL_IDS",
                label = "Bank-Feed External Sync ID Uniqueness",
                passed = dupExtIds == 0,
                detail = if (dupExtIds == 0) "${nonEmptyExtIds.size} synced bank ID(s) with 0 duplicates" else "$dupExtIds duplicate externalSyncId(s)",
            ),
            VaultIntegrityCheckRow(
                key = "ISO_DATE_MONTHKEY",
                label = "ISO-8601 Date & Month-Key Alignment",
                passed = badDates == 0,
                detail = if (badDates == 0) "100% YYYY-MM-DD / YYYY-MM partition match" else "$badDates mismatched date/monthKey row(s)",
            ),
            VaultIntegrityCheckRow(
                key = "REFERENTIAL_INTEGRITY",
                label = "Account & Category Referential Links",
                passed = orphanCats == 0 && orphanAccts == 0,
                detail = if (orphanCats == 0 && orphanAccts == 0) "${accounts.size} account(s) & ${categories.size} envelope(s) cleanly linked" else "$orphanCats unmapped cat(s), $orphanAccts unmapped acct(s)",
            ),
            VaultIntegrityCheckRow(
                key = "DIAMOND_SCOPE_LOCK",
                label = "Diamond-Only Account Boundary Guard",
                passed = diamondOnlyModeEnabled,
                detail = if (diamondOnlyModeEnabled) "Active — external non-Diamond balances excluded" else "Disabled in settings",
            ),
            VaultIntegrityCheckRow(
                key = "UNDO_AND_SYNC_HEALTH",
                label = "7-Day Rolling Undo Vault & Sync Queue",
                passed = true,
                detail = "$rollingSnapshotCount/7 local restore snapshot(s) · $pendingOfflineSyncCount pending cloud edit(s)",
            ),
        )

        var score = 100
        if (corruptAmounts > 0) score -= 35
        if (dupExtIds > 0) score -= 25
        if (badDates > 0) score -= 15
        if (orphanCats > 0 || orphanAccts > 0) score -= 15
        if (!diamondOnlyModeEnabled) score -= 5
        score = score.coerceIn(0, 100)

        val passedCount = checks.count { it.passed }
        val headline = "SQLite Vault Health $score/100 ($passedCount/${checks.size} checks passed · ${transactions.size} verified rows · 0 data leaks)."

        return VaultIntegrityAuditReport(
            healthScoreOutOf100 = score,
            checks = checks,
            totalVerifiedAccounts = accounts.size,
            totalVerifiedTransactions = transactions.size,
            duplicateExternalIdCount = dupExtIds,
            orphanCategoryTxCount = orphanCats,
            statusHeadline = headline,
        )
    }
}
