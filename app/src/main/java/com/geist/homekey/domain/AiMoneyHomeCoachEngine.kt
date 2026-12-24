package com.geist.homekey.domain

import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.data.FinancialAccountEntity
import com.geist.homekey.data.HouseGoalEntity
import com.geist.homekey.data.RecurringBillEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

data class CoachChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val sourceBadge: String = "Diamond Vault Coach",
)

data class CoachFinancialContext(
    val selectedMonthKey: String,
    val houseGoal: HouseGoalEntity,
    val diamondScope: DiamondVaultScopeSummary,
    val virtualBuckets: VirtualBucketsSummary,
    val checkbookReport: CheckbookRegisterReport,
    val safeTransferPlan: SafeHouseTransferPlan,
    val categories: List<BudgetCategoryEntity>,
    val monthTransactions: List<BudgetTransactionEntity>,
    val allTransactionsCount: Int,
    val recurringBills: List<RecurringBillEntity>,
    val detectedRecurringBills: List<DetectedRecurringBillCandidate>,
    val priceHikes: List<PriceHikeAlert>,
    val cashToClose: CashToCloseBreakdown,
    val timeline: SavingsTimelineProjection,
    val mortgageBreakdown: MortgageBreakdown,
)

object AiMoneyHomeCoachEngine {

    private val customPriceRegex = Regex(
        """\$\s*([0-9]{3}(?:,[0-9]{3})|\d{3})\s*([kK])?\b|\b([1-9][0-9]{2})\s*[kK]\b"""
    )

    val quickPromptChips: List<String> = listOf(
        "Where did my money go this month?",
        "How much can I safely set aside today?",
        "Can I afford a $375k home?",
        "Find recurring charges to trim",
        "Fastest path to my home goal",
    )

    /**
     * Deterministic, 100% offline financial & home-buying answer grounded strictly
     * in the user's real linked Diamond accounts, checkbook ledger, and house goal.
     */
    fun answerLocally(
        question: String,
        ctx: CoachFinancialContext,
    ): String {
        val q = question.trim().lowercase(Locale.US)
        val hasRealData = ctx.diamondScope.eligibleAccounts.isNotEmpty() || ctx.allTransactionsCount > 0

        if (!hasRealData) {
            return "No Diamond accounts or transactions are loaded yet. Link your Diamond account on Overview (or log a checkbook entry) so every insight uses 100% of your real numbers."
        }

        // 1. Custom home price affordability question (e.g. "Can I afford a $375k home?" or "$410,000")
        extractCustomHomePrice(question)?.let { customPrice ->
            return buildCustomHomePriceAnswer(customPrice, ctx)
        }

        // 2. Where did my money go / top categories / top places / spending
        if (q.contains("where") || q.contains("spent") || q.contains("spend") ||
            q.contains("money go") || q.contains("merchant") || q.contains("categor")
        ) {
            return buildSpendingBreakdownAnswer(ctx)
        }

        // 3. Safe to set aside / move today / buckets / checking cushion
        if (q.contains("safe") || q.contains("set aside") || q.contains("move") ||
            q.contains("bucket") || q.contains("cushion") || q.contains("checking")
        ) {
            return buildSafeSetAsideAndBucketsAnswer(ctx)
        }

        // 4. Recurring bills / subscriptions / trim / price hikes
        if (q.contains("sub") || q.contains("recur") || q.contains("bill") ||
            q.contains("hike") || q.contains("trim") || q.contains("cancel")
        ) {
            return buildRecurringAndTrimAnswer(ctx)
        }

        // 5. Home goal / down payment / fastest path / closing costs / mortgage
        if (q.contains("home") || q.contains("house") || q.contains("goal") ||
            q.contains("down") || q.contains("mortgag") || q.contains("fast") || q.contains("close")
        ) {
            return buildHomeGoalStrategyAnswer(ctx)
        }

        // 6. Executive snapshot across real Diamond cash, checkbook & home goal
        return buildExecutiveBriefing(ctx)
    }

    suspend fun askCoachWithOptionalGemini(
        question: String,
        ctx: CoachFinancialContext,
        geminiApiKey: String,
        isOnline: Boolean,
    ): CoachChatMessage {
        val localAnswer = answerLocally(question, ctx)
        val cleanKey = geminiApiKey.trim()
        if (cleanKey.isBlank() || !isOnline) {
            return CoachChatMessage(
                id = "msg_${System.currentTimeMillis()}",
                isUser = false,
                text = localAnswer,
                sourceBadge = "On-Device Diamond Coach",
            )
        }

        val remoteText = withContext(Dispatchers.IO) {
            runCatching {
                callGeminiFlashGrounded(question = question, ctx = ctx, apiKey = cleanKey)
            }.getOrNull()
        }

        return if (!remoteText.isNullOrBlank()) {
            CoachChatMessage(
                id = "msg_${System.currentTimeMillis()}",
                isUser = false,
                text = remoteText.trim(),
                sourceBadge = "Gemini · Diamond Grounded",
            )
        } else {
            CoachChatMessage(
                id = "msg_${System.currentTimeMillis()}",
                isUser = false,
                text = localAnswer,
                sourceBadge = "On-Device Diamond Coach",
            )
        }
    }

    fun extractCustomHomePrice(text: String): Double? {
        val m = customPriceRegex.find(text) ?: return null
        val fullOrPrefix = m.groupValues[1].replace(",", "")
        val hasKSuffix = m.groupValues[2].isNotBlank()
        val shorthandK = m.groupValues[3]

        val rawPrice = when {
            shorthandK.isNotBlank() -> (shorthandK.toDoubleOrNull() ?: return null) * 1_000.0
            fullOrPrefix.isNotBlank() && hasKSuffix -> (fullOrPrefix.toDoubleOrNull() ?: return null) * 1_000.0
            fullOrPrefix.length >= 5 -> fullOrPrefix.toDoubleOrNull() ?: return null
            else -> return null
        }
        return rawPrice.takeIf { it in 60_000.0..3_500_000.0 }
    }

    private fun buildSpendingBreakdownAnswer(ctx: CoachFinancialContext): String {
        val rep = ctx.checkbookReport
        if (rep.monthMoneyOut <= 0.0 && rep.monthMoneyIn <= 0.0) {
            return "For ${ctx.selectedMonthKey}, there are $0 in checkbook expenses logged yet (${ctx.allTransactionsCount} total transactions across all months). Switch months at the top or sync Diamond to inspect another period."
        }
        val topCats = rep.topCategories.take(3).joinToString("\n") { c ->
            "• ${c.label}: ${fmt(c.amount)} (${c.sharePercent}% · ${c.transactionCount}x)"
        }.ifBlank { "• No categorized spending yet this month." }

        val topPlaces = rep.topMerchants.take(3).joinToString(", ") { m ->
            "${m.label} (${fmt(m.amount)})"
        }

        return buildString {
            appendLine("Here is where your Diamond money went in ${ctx.selectedMonthKey}:")
            appendLine("• Money Out: ${fmt(rep.monthMoneyOut)}  |  Money In: ${fmt(rep.monthMoneyIn)}  |  Set Aside: ${fmt(rep.monthSetAsideForHome)}")
            appendLine("• Net Month Flow: ${signedFmt(rep.monthNetChange)}")
            appendLine()
            appendLine("Top categories:")
            appendLine(topCats)
            if (topPlaces.isNotBlank()) {
                append("Top places: $topPlaces.")
            }
        }.trim()
    }

    private fun buildSafeSetAsideAndBucketsAnswer(ctx: CoachFinancialContext): String {
        val plan = ctx.safeTransferPlan
        val vb = ctx.virtualBuckets
        return buildString {
            appendLine("Based strictly on your real Diamond liquid cash (${fmt(vb.totalRealDiamondCash)}):")
            appendLine("• Checking Balance: ${fmt(plan.diamondCheckingAvailable)}")
            appendLine("• Bills Due Before Next Payday (${plan.nextPaydayIso}): ${fmt(plan.upcomingBillsBeforeNextPayday)} (${plan.upcomingBillsCount} bill(s))")
            appendLine("• Safety Cushion Reserved: ${fmt(plan.checkingSafetyBuffer)}")
            appendLine("• Safe to Set Aside Today: ${fmt(plan.safeToTransferToHouseToday)}")
            appendLine()
            append(
                "Virtual Buckets inside your ${fmt(vb.totalRealDiamondCash)} cash: " +
                    "${fmt(vb.earmarkedHomeDownPayment)} Home Down Payment · " +
                    "${fmt(vb.earmarkedBillsHoldback)} Bills Holdback · " +
                    "${fmt(vb.earmarkedEmergencyCushion)} Emergency · " +
                    "${fmt(vb.spendableUnallocatedCash)} Spendable."
            )
        }.trim()
    }

    private fun buildCustomHomePriceAnswer(price: Double, ctx: CoachFinancialContext): String {
        val g = ctx.houseGoal
        val downPct = g.downPaymentPercent
        val downDollars = price * (downPct / 100.0)
        val closeDollars = price * (g.closingCostPercent / 100.0)
        val totalUpfront = downDollars + closeDollars + g.moveInReserveAmount
        val savedNow = ctx.virtualBuckets.effectiveHouseSavedCash
        val gap = (totalUpfront - savedNow).coerceAtLeast(0.0)

        val loanPrincipal = (price - downDollars).coerceAtLeast(0.0)
        val rate = if (g.loanTermYears == 15) g.mortgageRate15Yr else g.mortgageRate30Yr
        val pi = computePi(loanPrincipal, rate, g.loanTermYears)
        val taxMo = (price * (g.propertyTaxRatePercent / 100.0)) / 12.0
        val insMo = g.homeInsuranceAnnual / 12.0
        val pmiMo = if (downPct < 20.0) (loanPrincipal * (g.pmiRatePercent / 100.0)) / 12.0 else 0.0
        val piti = pi + taxMo + insMo + pmiMo + g.hoaMonthly
        val maintMo = (price * 0.01) / 12.0

        val dtiLine = if (g.grossAnnualIncome > 0.0) {
            val dti = ((piti + g.existingMonthlyDebts) / (g.grossAnnualIncome / 12.0)) * 100.0
            String.format(Locale.US, "• Back-End DTI: %.1f%% (%s)", dti, if (dti <= 36.0) "within 36% target" else "above 36% conservative target")
        } else {
            "• Add your income under Home Goal -> Edit Goal to see your exact lender DTI %."
        }

        return buildString {
            appendLine("Affordability check for a ${fmt(price)} home (${downPct.roundToInt()}% down @ ${String.format(Locale.US, "%.2f%%", rate)}):")
            appendLine("• Est. Monthly PITI: ${fmt(piti)}/mo (P&I ${fmt(pi)} + Tax ${fmt(taxMo)} + Ins ${fmt(insMo)}${if (pmiMo > 0) " + PMI ${fmt(pmiMo)}" else ""})")
            appendLine("• True Owner Cost (+1% maint): ${fmt(piti + maintMo)}/mo")
            appendLine("• Upfront Cash Needed: ${fmt(totalUpfront)} (${fmt(downDollars)} down + ${fmt(closeDollars)} closing${if (g.moveInReserveAmount > 0) " + ${fmt(g.moveInReserveAmount)} reserve" else ""})")
            appendLine("• Your Real Home Savings Today: ${fmt(savedNow)} -> Gap: ${fmt(gap)}")
            append(dtiLine)
        }.trim()
    }

    private fun buildRecurringAndTrimAnswer(ctx: CoachFinancialContext): String {
        val trackedTotal = ctx.recurringBills.sumOf { it.amount }
        val detected = ctx.detectedRecurringBills.take(4)
        val hikes = ctx.priceHikes.take(2)

        return buildString {
            appendLine("Recurring charges & subscription check from your Diamond history:")
            appendLine("• Tracked Monthly Bills (${ctx.recurringBills.size}): ${fmt(trackedTotal)}/mo")
            if (detected.isNotEmpty()) {
                appendLine("• Auto-Detected Repeating Charges:")
                for (d in detected) {
                    appendLine("  - ${d.displayTitle}: ~${fmt(d.averageAmount)}/mo (seen ${d.monthsSeen} mos, around day ${d.estimatedDueDay})")
                }
            } else {
                appendLine("• No untracked repeating monthly charges detected right now.")
            }
            if (hikes.isNotEmpty()) {
                for (h in hikes) {
                    appendLine("• Price-Hike Alert: ${h.merchantTitle} rose +${fmtCents(h.monthlyIncrease)}/mo (${fmt(h.annualExtraCost)}/yr).")
                }
            }
            val topWant = ctx.checkbookReport.topCategories.firstOrNull { slice ->
                ctx.categories.firstOrNull { it.name == slice.label }?.groupType == "WANT"
            }
            if (topWant != null && topWant.amount >= 20.0) {
                val trim25 = topWant.amount * 0.25
                append("Tip: Trimming 25% of ${topWant.label} frees +${fmt(trim25)}/mo (+${fmt(trim25 * 12)}/yr) directly for your Home Down Payment bucket.")
            }
        }.trim()
    }

    private fun buildHomeGoalStrategyAnswer(ctx: CoachFinancialContext): String {
        val g = ctx.houseGoal
        val cash = ctx.cashToClose
        val vb = ctx.virtualBuckets
        val wantSpend = ctx.monthTransactions
            .filter { tx ->
                tx.type == "EXPENSE" && ctx.categories.firstOrNull { it.id == tx.categoryId }?.groupType == "WANT"
            }
            .sumOf { it.amount }
        val boost25 = (wantSpend * 0.25).coerceAtLeast(50.0)

        return buildString {
            appendLine("Your Home Goal roadmap (${fmt(g.targetHomePrice)} target · ${g.downPaymentPercent.roundToInt()}% down):")
            appendLine("• Cash Needed at Closing: ${fmt(cash.totalCashNeeded)} (${fmt(cash.downPaymentDollars)} down + ${fmt(cash.closingCostsDollars)} closing)")
            appendLine("• Saved in Diamond / Home Bucket: ${fmt(vb.effectiveHouseSavedCash)} (${fmt(cash.remainingNeeded)} remaining)")
            if (g.plannedMonthlyContribution > 0.0) {
                appendLine("• Current Pace (${fmt(g.plannedMonthlyContribution)}/mo @ ${g.hysaApyPercent}% APY): ~${ctx.timeline.monthsToGoal} months (${ctx.timeline.projectedBuyMonthLabel})")
            } else {
                appendLine("• Planned Monthly Set-Aside is currently $0/mo — set a target on Home Goal or earmark cash in Virtual Buckets.")
            }
            append("• Fast-Track Lever: Redirecting ${fmt(boost25)}/mo into your Home Down Payment bucket adds ${fmt(boost25 * 12)}/yr before HYSA interest.")
        }.trim()
    }

    private fun buildExecutiveBriefing(ctx: CoachFinancialContext): String {
        val vb = ctx.virtualBuckets
        val rep = ctx.checkbookReport
        return buildString {
            appendLine("Diamond Snapshot (${ctx.selectedMonthKey}):")
            appendLine("• Total Diamond Cash: ${fmt(vb.totalRealDiamondCash)} (${fmt(vb.earmarkedHomeDownPayment)} earmarked for Home · ${fmt(vb.spendableUnallocatedCash)} spendable)")
            appendLine("• Checkbook Flow: ${fmt(rep.monthMoneyIn)} in · ${fmt(rep.monthMoneyOut)} out · ${signedFmt(rep.monthNetChange)} net")
            appendLine("• Safe to Set Aside Today: ${fmt(ctx.safeTransferPlan.safeToTransferToHouseToday)}")
            append("• Home Goal (${fmt(ctx.houseGoal.targetHomePrice)}): ${fmt(vb.effectiveHouseSavedCash)} saved toward ${fmt(ctx.cashToClose.totalCashNeeded)} upfront target.")
        }.trim()
    }

    private fun callGeminiFlashGrounded(
        question: String,
        ctx: CoachFinancialContext,
        apiKey: String,
    ): String? {
        val systemFacts = buildExecutiveBriefing(ctx) + "\n\n" +
            buildSpendingBreakdownAnswer(ctx) + "\n\n" +
            buildSafeSetAsideAndBucketsAnswer(ctx)

        val promptText = """
            You are HomeKey Coach, a concise personal finance and home-buying advisor inside the user's Android budget app.
            STRICT RULE: Use ONLY the real Diamond financial facts provided below. Never invent balances, accounts, or transactions. Keep your answer under 130 words with clear bullet points.

            REAL USER FACTS:
            $systemFacts

            USER QUESTION:
            $question
        """.trimIndent()

        val payload = JSONObject().put(
            "contents",
            JSONArray().put(
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", promptText))
                )
            )
        )

        val endpoint = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey")
        val conn = (endpoint.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8_000
            readTimeout = 12_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        return try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload.toString()) }
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                ?.takeIf { it.isNotBlank() }
        } finally {
            conn.disconnect()
        }
    }

    private fun computePi(principal: Double, annualRatePct: Double, termYears: Int): Double {
        if (principal <= 0.0) return 0.0
        val n = (termYears.coerceAtLeast(5) * 12).toDouble()
        val r = (annualRatePct.coerceAtLeast(0.0) / 100.0) / 12.0
        if (r <= 1e-9) return principal / n
        val factor = (1.0 + r).pow(n)
        return principal * (r * factor) / (factor - 1.0)
    }

    private fun fmt(v: Double): String = String.format(Locale.US, "$%,.0f", v)
    private fun fmtCents(v: Double): String = String.format(Locale.US, "$%,.2f", v)
    private fun signedFmt(v: Double): String =
        if (v >= 0.0) String.format(Locale.US, "+$%,.0f", v) else String.format(Locale.US, "-$%,.0f", -v)
}
