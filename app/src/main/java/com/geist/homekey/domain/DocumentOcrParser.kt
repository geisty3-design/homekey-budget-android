package com.geist.homekey.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ParsedReceiptScan(
    val merchantName: String,
    val dateIso: String,
    val totalAmount: Double,
    val taxAmount: Double?,
    val suggestedCategoryId: String,
    val rawPreview: String,
    val confidenceNote: String,
)

data class ParsedLoanEstimateScan(
    val lenderName: String,
    val loanAmount: Double?,
    val interestRatePercent: Double?,
    val monthlyPrincipalAndInterest: Double?,
    val originationChargesDollars: Double?,
    val servicesAndTitleDollars: Double?,
    val totalClosingCostsDollars: Double?,
    val lenderCreditsDollars: Double,
    val estimatedCashToCloseDollars: Double?,
    val originationPercentOfLoan: Double?,
    val junkFeeFlagMessage: String?,
    val rawPreview: String,
)

object DocumentOcrParser {

    private val moneyAmountRegex = Regex("""\$?\s*([0-9]{1,3}(?:,[0-9]{3})+|[0-9]+)\.[0-9]{2}\b""")
    private val wholeOrDecimalMoneyRegex = Regex("""\$\s*([0-9]{1,3}(?:,[0-9]{3})+(?:\.[0-9]{2})?|[0-9]{3,7}(?:\.[0-9]{2})?)""")
    private val percentRegex = Regex("""([0-9]{1,2}\.[0-9]{1,3})\s*%""")

    private val isoDateRegex = Regex("""\b(20[2-3][0-9])-(0[1-9]|1[0-2])-(0[1-9]|[12][0-9]|3[01])\b""")
    private val usSlashDateRegex = Regex("""\b(0?[1-9]|1[0-2])[/-](0?[1-9]|[12][0-9]|3[01])[/-](20[2-3][0-9]|[2-3][0-9])\b""")

    private val skipMerchantHeaderRegex = Regex(
        """^(welcome|receipt|customer copy|merchant copy|duplicate|sale|transaction|invoice|order|store\s*#|tel|phone|www\.|http|\d{3}[-.\s]\d{3}[-.\s]\d{4}|\d+\s+[a-z]+\s+(st|ave|rd|dr|blvd|ln|way|pkwy)).*""",
        RegexOption.IGNORE_CASE
    )

    private val totalLabelRegex = Regex(
        """\b(grand\s*total|total\s*due|amount\s*due|balance\s*due|order\s*total|total\s*purchase|total)\b""",
        RegexOption.IGNORE_CASE
    )
    private val nonFinalTotalRegex = Regex(
        """\b(sub\s*-?\s*total|subtotal|tax\s*total|total\s*tax|total\s*saved|savings\s*total|change\s*due|cash\s*tend)\b""",
        RegexOption.IGNORE_CASE
    )
    private val taxLabelRegex = Regex("""\b(sales\s*tax|tax)\b""", RegexOption.IGNORE_CASE)

    fun parseReceiptText(
        rawText: String,
        fallbackDate: LocalDate = LocalDate.now(),
    ): ParsedReceiptScan {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val merchant = extractReceiptMerchant(lines)
        val dateIso = extractReceiptDate(rawText, fallbackDate)

        var bestLabeledTotal: Double? = null
        var taxAmount: Double? = null
        val allAmounts = mutableListOf<Double>()

        for (i in lines.indices) {
            val line = lines[i]
            val lineAmounts = extractDecimalAmounts(line)
            allAmounts.addAll(lineAmounts)

            if (taxAmount == null && taxLabelRegex.containsMatchIn(line) && !nonFinalTotalRegex.containsMatchIn(line)) {
                val candidateTax = lineAmounts.lastOrNull()
                    ?: lines.getOrNull(i + 1)?.let { extractDecimalAmounts(it).firstOrNull() }
                if (candidateTax != null && candidateTax > 0.0) {
                    taxAmount = candidateTax
                }
            }

            if (totalLabelRegex.containsMatchIn(line) && !nonFinalTotalRegex.containsMatchIn(line)) {
                val amountOnSameOrNextLine = lineAmounts.lastOrNull()
                    ?: lines.getOrNull(i + 1)?.let { extractDecimalAmounts(it).firstOrNull() }
                if (amountOnSameOrNextLine != null && amountOnSameOrNextLine > 0.0) {
                    if (bestLabeledTotal == null || amountOnSameOrNextLine >= bestLabeledTotal) {
                        bestLabeledTotal = amountOnSameOrNextLine
                    }
                }
            }
        }

        val resolvedTotal = bestLabeledTotal
            ?: allAmounts.filter { it in 0.50..25_000.0 }.maxOrNull()
            ?: 0.0

        val suggestedCategory = TransactionClassifier.classifyCategory("$merchant $rawText")
        val confidence = when {
            bestLabeledTotal != null && merchant != "Scanned Receipt" -> "Matched merchant & labeled receipt total"
            resolvedTotal > 0.0 -> "Extracted largest dollar amount — verify before saving"
            else -> "No clear total detected — enter amount below"
        }

        return ParsedReceiptScan(
            merchantName = merchant,
            dateIso = dateIso,
            totalAmount = resolvedTotal,
            taxAmount = taxAmount,
            suggestedCategoryId = suggestedCategory,
            rawPreview = lines.take(8).joinToString(" · ").take(220),
            confidenceNote = confidence,
        )
    }

    /**
     * Parses CFPB 3-Page Mortgage Loan Estimate (LE) or lender fee worksheet text.
     */
    fun parseLoanEstimateText(rawText: String): ParsedLoanEstimateScan {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val normalized = rawText.replace(Regex("""\s+"""), " ")

        val lenderName = extractLenderName(lines)
        val loanAmount = findMoneyNearLabel(
            lines = lines,
            fullText = normalized,
            labelRegex = Regex("""loan\s+amount""", RegexOption.IGNORE_CASE),
            minVal = 25_000.0,
            maxVal = 5_000_000.0,
        )
        val interestRate = findRateNearLabel(
            lines = lines,
            fullText = normalized,
            labelRegex = Regex("""interest\s+rate""", RegexOption.IGNORE_CASE),
        )
        val monthlyPi = findMoneyNearLabel(
            lines = lines,
            fullText = normalized,
            labelRegex = Regex("""monthly\s+principal\s*(&|and)\s*interest|principal\s*(&|and)\s*interest""", RegexOption.IGNORE_CASE),
            minVal = 200.0,
            maxVal = 35_000.0,
        )
        val origination = findMoneyNearLabel(
            lines = lines,
            fullText = normalized,
            labelRegex = Regex("""([aA]\.\s*)?origination\s+charges|points\s+and\s+origination""", RegexOption.IGNORE_CASE),
            minVal = 0.0,
            maxVal = 60_000.0,
        )
        val cannotShop = findMoneyNearLabel(
            lines = lines,
            fullText = normalized,
            labelRegex = Regex("""services\s+you\s+cannot\s+shop\s+for""", RegexOption.IGNORE_CASE),
            minVal = 0.0,
            maxVal = 40_000.0,
        )
        val canShop = findMoneyNearLabel(
            lines = lines,
            fullText = normalized,
            labelRegex = Regex("""services\s+you\s+can\s+shop\s+for|title\s+(services|charges|fees)""", RegexOption.IGNORE_CASE),
            minVal = 0.0,
            maxVal = 40_000.0,
        )
        val servicesAndTitle = when {
            cannotShop != null && canShop != null -> cannotShop + canShop
            cannotShop != null -> cannotShop
            canShop != null -> canShop
            else -> null
        }
        val totalClosing = findMoneyNearLabel(
            lines = lines,
            fullText = normalized,
            labelRegex = Regex("""([jJ]\.\s*)?total\s+closing\s+costs|([dD]\.\s*)?total\s+loan\s+costs""", RegexOption.IGNORE_CASE),
            minVal = 500.0,
            maxVal = 120_000.0,
        )
        val lenderCredits = findMoneyNearLabel(
            lines = lines,
            fullText = normalized,
            labelRegex = Regex("""lender\s+credits""", RegexOption.IGNORE_CASE),
            minVal = 0.0,
            maxVal = 50_000.0,
        ) ?: 0.0
        val cashToClose = findMoneyNearLabel(
            lines = lines,
            fullText = normalized,
            labelRegex = Regex("""estimated\s+cash\s+to\s+close|cash\s+to\s+close""", RegexOption.IGNORE_CASE),
            minVal = 1_000.0,
            maxVal = 1_500_000.0,
        )

        val origPct = if (origination != null && loanAmount != null && loanAmount > 0.0) {
            (origination / loanAmount) * 100.0
        } else null

        val junkWarning = when {
            origPct != null && origPct > 1.25 ->
                String.format(
                    Locale.US,
                    "High Origination Alert: Section A charges ($%,.0f) are %.2f%% of the loan (>1.25%% benchmark). Ask lender to waive underwriting/processing fees or verify discount points break-even.",
                    origination,
                    origPct
                )
            origination != null && origination > 4_500.0 ->
                String.format(
                    Locale.US,
                    "High Section A Fees ($%,.0f): Check whether discount points were added to buy down the rate.",
                    origination
                )
            origination != null ->
                String.format(
                    Locale.US,
                    "Section A Origination ($%,.0f) is within normal range%s.",
                    origination,
                    origPct?.let { String.format(Locale.US, " (%.2f%% of loan)", it) }.orEmpty()
                )
            else -> null
        }

        return ParsedLoanEstimateScan(
            lenderName = lenderName,
            loanAmount = loanAmount,
            interestRatePercent = interestRate,
            monthlyPrincipalAndInterest = monthlyPi,
            originationChargesDollars = origination,
            servicesAndTitleDollars = servicesAndTitle,
            totalClosingCostsDollars = totalClosing,
            lenderCreditsDollars = lenderCredits,
            estimatedCashToCloseDollars = cashToClose,
            originationPercentOfLoan = origPct,
            junkFeeFlagMessage = junkWarning,
            rawPreview = lines.take(8).joinToString(" · ").take(220),
        )
    }

    private fun extractReceiptMerchant(lines: List<String>): String {
        for (line in lines.take(7)) {
            val cleaned = line
                .replace(Regex("""[*=_#]{2,}"""), " ")
                .replace(Regex("""\s+"""), " ")
                .trim()
            val alphaCount = cleaned.count { it.isLetter() }
            if (alphaCount < 3) continue
            if (skipMerchantHeaderRegex.matches(cleaned)) continue
            if (moneyAmountRegex.matches(cleaned)) continue
            if (usSlashDateRegex.containsMatchIn(cleaned) || isoDateRegex.containsMatchIn(cleaned)) continue
            return cleaned.take(40)
        }
        return "Scanned Receipt"
    }

    private fun extractReceiptDate(rawText: String, fallbackDate: LocalDate): String {
        isoDateRegex.find(rawText)?.value?.let { matched ->
            if (runCatching { LocalDate.parse(matched) }.isSuccess) return matched
        }
        usSlashDateRegex.find(rawText)?.let { match ->
            val month = match.groupValues[1].toIntOrNull() ?: return@let
            val day = match.groupValues[2].toIntOrNull() ?: return@let
            val yrRaw = match.groupValues[3].toIntOrNull() ?: return@let
            val year = if (yrRaw < 100) 2000 + yrRaw else yrRaw
            runCatching { LocalDate.of(year, month, day) }.getOrNull()?.let {
                return it.format(DateTimeFormatter.ISO_LOCAL_DATE)
            }
        }
        return fallbackDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    private fun extractDecimalAmounts(line: String): List<Double> {
        return moneyAmountRegex.findAll(line)
            .mapNotNull { m ->
                m.value.replace("$", "").replace(",", "").trim().toDoubleOrNull()
            }
            .toList()
    }

    private fun extractLenderName(lines: List<String>): String {
        for (line in lines.take(12)) {
            val m = Regex("""lender\s*[:\-]\s*(.+)""", RegexOption.IGNORE_CASE).find(line)
            if (m != null) {
                val candidate = m.groupValues[1].trim()
                if (candidate.length >= 3) return candidate.take(36)
            }
        }
        for (line in lines.take(8)) {
            if (line.contains("credit union", ignoreCase = true) ||
                line.contains("mortgage", ignoreCase = true) ||
                line.contains("bank", ignoreCase = true) ||
                line.contains("lending", ignoreCase = true)
            ) {
                if (!line.equals("Loan Estimate", ignoreCase = true)) {
                    return line.take(36)
                }
            }
        }
        return "Scanned Lender LE"
    }

    private fun findMoneyNearLabel(
        lines: List<String>,
        fullText: String,
        labelRegex: Regex,
        minVal: Double,
        maxVal: Double,
    ): Double? {
        for (i in lines.indices) {
            val line = lines[i]
            val match = labelRegex.find(line) ?: continue
            val afterLabel = line.substring(match.range.last + 1)
            parseFirstMoneyInRange(afterLabel, minVal, maxVal)?.let { return it }
            parseFirstMoneyInRange(line, minVal, maxVal)?.let { return it }
            lines.getOrNull(i + 1)?.let { next ->
                parseFirstMoneyInRange(next, minVal, maxVal)?.let { return it }
            }
        }
        val inlineMatch = labelRegex.find(fullText)
        if (inlineMatch != null) {
            val window = fullText.substring(
                inlineMatch.range.last + 1,
                (inlineMatch.range.last + 90).coerceAtMost(fullText.length)
            )
            parseFirstMoneyInRange(window, minVal, maxVal)?.let { return it }
        }
        return null
    }

    private fun parseFirstMoneyInRange(text: String, minVal: Double, maxVal: Double): Double? {
        for (m in wholeOrDecimalMoneyRegex.findAll(text)) {
            val v = m.groupValues[1].replace(",", "").toDoubleOrNull() ?: continue
            if (v in minVal..maxVal) return v
        }
        for (m in moneyAmountRegex.findAll(text)) {
            val v = m.value.replace("$", "").replace(",", "").trim().toDoubleOrNull() ?: continue
            if (v in minVal..maxVal) return v
        }
        return null
    }

    private fun findRateNearLabel(
        lines: List<String>,
        fullText: String,
        labelRegex: Regex,
    ): Double? {
        for (i in lines.indices) {
            val line = lines[i]
            if (!labelRegex.containsMatchIn(line)) continue
            percentRegex.find(line)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                ?.takeIf { it in 1.0..18.0 }
                ?.let { return it }
            lines.getOrNull(i + 1)?.let { next ->
                percentRegex.find(next)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                    ?.takeIf { it in 1.0..18.0 }
                    ?.let { return it }
            }
        }
        val inlineMatch = labelRegex.find(fullText)
        if (inlineMatch != null) {
            val window = fullText.substring(
                inlineMatch.range.last + 1,
                (inlineMatch.range.last + 70).coerceAtMost(fullText.length)
            )
            percentRegex.find(window)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                ?.takeIf { it in 1.0..18.0 }
                ?.let { return it }
        }
        return null
    }
}
