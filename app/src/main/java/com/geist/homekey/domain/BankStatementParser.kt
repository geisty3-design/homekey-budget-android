package com.geist.homekey.domain

import com.geist.homekey.data.BudgetTransactionEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

data class StatementImportResult(
    val detectedFormat: String, // OFX/QFX | CSV
    val detectedAccountMask: String,
    val detectedLedgerBalance: Double?,
    val parsedTransactions: List<BudgetTransactionEntity>,
    val skippedTransfersCount: Int,
    val skippedDuplicatesCount: Int,
)

object BankStatementParser {

    private val dateFormats = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE, // 2026-12-18
        DateTimeFormatter.ofPattern("MM/dd/yyyy", Locale.US),
        DateTimeFormatter.ofPattern("M/d/yyyy", Locale.US),
        DateTimeFormatter.ofPattern("MM/dd/yy", Locale.US),
        DateTimeFormatter.ofPattern("M/d/yy", Locale.US),
        DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.US),
        DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US),
    )

    fun parseStatementContent(
        rawContent: String,
        targetAccountId: String,
        targetAccountType: String,
        existingSyncIds: Set<String> = emptySet(),
    ): StatementImportResult {
        val trimmed = rawContent.trimStart('\uFEFF', ' ', '\n', '\r', '\t')
        val isOfx = trimmed.contains("<OFX", ignoreCase = true) ||
            trimmed.contains("<STMTTRN>", ignoreCase = true) ||
            trimmed.contains("OFXHEADER:", ignoreCase = true)

        return if (isOfx) {
            parseOfxOrQfx(trimmed, targetAccountId, targetAccountType, existingSyncIds)
        } else {
            parseBankCsv(trimmed, targetAccountId, targetAccountType, existingSyncIds)
        }
    }

    private fun parseOfxOrQfx(
        content: String,
        accountId: String,
        accountType: String,
        existingSyncIds: Set<String>,
    ): StatementImportResult {
        val acctIdMatch = Regex("""<ACCTID>([^<\r\n]+)""", RegexOption.IGNORE_CASE).find(content)
        val rawAcctId = acctIdMatch?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val mask = rawAcctId.takeLast(4)

        val balMatch = Regex("""<BALAMT>([^<\r\n]+)""", RegexOption.IGNORE_CASE).find(content)
        val detectedBalance = balMatch?.groupValues?.getOrNull(1)?.trim()?.let { parseMoney(it) }?.let {
            if (accountType == "CREDIT_CARD" || accountType == "LOAN") abs(it) else it
        }

        val blocks = content.split(Regex("""<STMTTRN>""", RegexOption.IGNORE_CASE)).drop(1)
        val results = mutableListOf<BudgetTransactionEntity>()
        val seenIds = existingSyncIds.toMutableSet()
        var skippedTransfers = 0
        var skippedDupes = 0
        val now = System.currentTimeMillis()

        for (block in blocks) {
            val endBlock = block.substringBefore("</STMTTRN>", block)
            val dtRaw = extractOfxTag(endBlock, "DTPOSTED")
            val amtRaw = extractOfxTag(endBlock, "TRNAMT")
            val fitId = extractOfxTag(endBlock, "FITID")
            val name = extractOfxTag(endBlock, "NAME")
            val memo = extractOfxTag(endBlock, "MEMO")
            val trnType = extractOfxTag(endBlock, "TRNTYPE")

            val signedAmt = parseMoney(amtRaw) ?: continue
            if (abs(signedAmt) < 0.005) continue

            val dateIso = parseOfxDate(dtRaw) ?: LocalDate.now().toString()
            val combinedDesc = listOf(name, memo).filter { it.isNotBlank() }.joinToString(" ").ifBlank { trnType.ifBlank { "Bank Entry" } }
            val syncId = TransactionClassifier.buildDedupeSyncId(
                accountKey = accountId.ifBlank { mask },
                dateIso = dateIso,
                amountAbs = abs(signedAmt),
                rawTitle = combinedDesc,
                explicitBankId = fitId,
            )
            if (!seenIds.add(syncId)) {
                skippedDupes++
                continue
            }

            val classified = TransactionClassifier.classify(
                rawDescription = combinedDesc,
                signedAmount = signedAmt,
                accountType = accountType,
            )
            if (classified.type == "IGNORE_TRANSFER") {
                skippedTransfers++
                continue
            }

            results.add(
                BudgetTransactionEntity(
                    id = "tx_${UUID.randomUUID()}",
                    dateIso = dateIso,
                    monthKey = dateIso.take(7),
                    type = classified.type,
                    categoryId = classified.categoryId,
                    title = classified.cleanTitle,
                    amount = abs(signedAmt),
                    note = memo.takeIf { it.isNotBlank() && !name.contains(it, ignoreCase = true) }.orEmpty(),
                    accountId = accountId,
                    merchantRaw = combinedDesc,
                    sourceChannel = "CSV_OFX",
                    externalSyncId = syncId,
                    pendingCloudSync = true,
                    updatedAt = now,
                )
            )
        }

        return StatementImportResult(
            detectedFormat = "OFX/QFX",
            detectedAccountMask = mask,
            detectedLedgerBalance = detectedBalance,
            parsedTransactions = results,
            skippedTransfersCount = skippedTransfers,
            skippedDuplicatesCount = skippedDupes,
        )
    }

    private fun extractOfxTag(block: String, tag: String): String {
        val m = Regex("""<$tag>([^<\r\n]+)""", RegexOption.IGNORE_CASE).find(block)
        return m?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }

    private fun parseOfxDate(raw: String): String? {
        val digits = raw.trim().takeWhile { it.isDigit() }
        if (digits.length >= 8) {
            val y = digits.substring(0, 4)
            val m = digits.substring(4, 6)
            val d = digits.substring(6, 8)
            return runCatching { LocalDate.parse("$y-$m-$d").toString() }.getOrNull()
        }
        return null
    }

    private fun parseBankCsv(
        content: String,
        accountId: String,
        accountType: String,
        existingSyncIds: Set<String>,
    ): StatementImportResult {
        val rawLines = content.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (rawLines.size < 2) {
            return StatementImportResult("CSV", "", null, emptyList(), 0, 0)
        }

        val delimiter = if (rawLines.first().count { it == '\t' } > rawLines.first().count { it == ',' }) '\t' else ','

        // Locate header row (some banks like BofA put 4 summary lines above the real table header!)
        var headerIdx = 0
        for (i in 0 until minOf(10, rawLines.size)) {
            val lower = rawLines[i].lowercase(Locale.US)
            if (lower.contains("date") && (lower.contains("amount") || lower.contains("debit") || lower.contains("description") || lower.contains("merchant"))) {
                headerIdx = i
                break
            }
        }

        val headers = splitCsvRow(rawLines[headerIdx], delimiter).map { it.lowercase(Locale.US).trim() }
        val dateCol = headers.indexOfFirst { it == "transaction date" || it == "posting date" || it == "post date" || it == "date" || it.contains("date") }
        val descCol = headers.indexOfFirst { it == "description" || it == "merchant" || it == "payee" || it == "name" || it == "memo" || it.contains("desc") }
        val amountCol = headers.indexOfFirst { it == "amount" || it.contains("amount") }
        val debitCol = headers.indexOfFirst { it == "debit" || it.contains("debit") || it.contains("withdrawal") }
        val creditCol = headers.indexOfFirst { it == "credit" || it.contains("credit") || it.contains("deposit") }
        val catCol = headers.indexOfFirst { it.contains("category") }
        val typeCol = headers.indexOfFirst { it == "type" || it == "transaction type" || it == "debit/credit" }
        val balanceCol = headers.indexOfFirst { it == "balance" || it == "running bal." || it.contains("balance") }

        if (dateCol < 0 || (amountCol < 0 && debitCol < 0 && creditCol < 0)) {
            return StatementImportResult("CSV", "", null, emptyList(), 0, 0)
        }

        // First pass: check amount sign convention for Credit Card CSVs
        // (Chase Credit Card: purchases are negative -42.50; Amex & Discover: purchases are positive +42.50 with no debit/credit column!)
        val dataRows = rawLines.drop(headerIdx + 1).map { splitCsvRow(it, delimiter) }
        val invertCardPositiveExpenses = if (accountType == "CREDIT_CARD" && amountCol >= 0 && debitCol < 0 && typeCol < 0) {
            val nonPaymentAmounts = dataRows.mapNotNull { cols ->
                val desc = cols.getOrNull(descCol).orEmpty().uppercase(Locale.US)
                if (desc.contains("PAYMENT") || desc.contains("THANK YOU")) null
                else cols.getOrNull(amountCol)?.let { parseMoney(it) }
            }
            val posCount = nonPaymentAmounts.count { it > 0 }
            val negCount = nonPaymentAmounts.count { it < 0 }
            posCount > negCount * 2
        } else {
            false
        }

        var latestDetectedBalance: Double? = null
        val results = mutableListOf<BudgetTransactionEntity>()
        val seenIds = existingSyncIds.toMutableSet()
        var skippedTransfers = 0
        var skippedDupes = 0
        val now = System.currentTimeMillis()

        for ((rowIdx, cols) in dataRows.withIndex()) {
            val rawDate = cols.getOrNull(dateCol).orEmpty().trim()
            val dateIso = parseFlexibleDate(rawDate) ?: continue
            val rawDesc = if (descCol >= 0) cols.getOrNull(descCol).orEmpty().trim() else "Bank Transaction"
            if (rawDesc.isBlank()) continue

            if (latestDetectedBalance == null && balanceCol >= 0) {
                latestDetectedBalance = cols.getOrNull(balanceCol)?.let { parseMoney(it) }
            }

            val typeHint = if (typeCol >= 0) cols.getOrNull(typeCol).orEmpty().trim().uppercase(Locale.US) else ""
            val bankCat = if (catCol >= 0) cols.getOrNull(catCol).orEmpty().trim() else ""

            val signedAmt: Double = when {
                debitCol >= 0 || creditCol >= 0 -> {
                    val d = if (debitCol >= 0) parseMoney(cols.getOrNull(debitCol).orEmpty()) ?: 0.0 else 0.0
                    val c = if (creditCol >= 0) parseMoney(cols.getOrNull(creditCol).orEmpty()) ?: 0.0 else 0.0
                    when {
                        abs(d) > 0.001 -> -abs(d)
                        abs(c) > 0.001 -> abs(c)
                        else -> continue
                    }
                }
                amountCol >= 0 -> {
                    val rawAmt = parseMoney(cols.getOrNull(amountCol).orEmpty()) ?: continue
                    when {
                        typeHint == "DEBIT" || typeHint == "DR" || typeHint == "SALE" || typeHint == "PURCHASE" -> -abs(rawAmt)
                        typeHint == "CREDIT" || typeHint == "CR" || typeHint == "DEPOSIT" -> abs(rawAmt)
                        invertCardPositiveExpenses -> -rawAmt
                        else -> rawAmt
                    }
                }
                else -> continue
            }

            if (abs(signedAmt) < 0.005) continue

            // Include row occurrence suffix only if same merchant+date+amount repeats genuinely?
            // Use standard dedupe hash so re-importing the same CSV skips 100% of duplicates cleanly.
            val syncId = TransactionClassifier.buildDedupeSyncId(
                accountKey = accountId,
                dateIso = dateIso,
                amountAbs = abs(signedAmt),
                rawTitle = "$rawDesc#$rowIdx".takeIf { false } ?: rawDesc,
            )
            if (!seenIds.add(syncId)) {
                skippedDupes++
                continue
            }

            val classified = TransactionClassifier.classify(
                rawDescription = rawDesc,
                signedAmount = signedAmt,
                accountType = accountType,
                bankProvidedCategory = bankCat,
            )
            if (classified.type == "IGNORE_TRANSFER") {
                skippedTransfers++
                continue
            }

            results.add(
                BudgetTransactionEntity(
                    id = "tx_${UUID.randomUUID()}",
                    dateIso = dateIso,
                    monthKey = dateIso.take(7),
                    type = classified.type,
                    categoryId = classified.categoryId,
                    title = classified.cleanTitle,
                    amount = abs(signedAmt),
                    note = bankCat,
                    accountId = accountId,
                    merchantRaw = rawDesc,
                    sourceChannel = "CSV_OFX",
                    externalSyncId = syncId,
                    pendingCloudSync = true,
                    updatedAt = now,
                )
            )
        }

        return StatementImportResult(
            detectedFormat = "CSV",
            detectedAccountMask = "",
            detectedLedgerBalance = latestDetectedBalance,
            parsedTransactions = results,
            skippedTransfersCount = skippedTransfers,
            skippedDuplicatesCount = skippedDupes,
        )
    }

    fun parseFlexibleDate(raw: String): String? {
        val clean = raw.trim().substringBefore(" ")
        if (clean.isBlank()) return null
        for (fmt in dateFormats) {
            val parsed = runCatching { LocalDate.parse(clean, fmt) }.getOrNull()
            if (parsed != null) return parsed.toString()
        }
        return null
    }

    fun parseMoney(raw: String): Double? {
        var s = raw.trim()
        if (s.isBlank()) return null
        var negative = false
        if (s.startsWith("(") && s.endsWith(")")) {
            negative = true
            s = s.substring(1, s.length - 1)
        }
        if (s.endsWith("-")) {
            negative = true
            s = s.dropLast(1)
        }
        s = s.replace("$", "")
            .replace(",", "")
            .replace("USD", "", ignoreCase = true)
            .trim()
        val parsed = s.toDoubleOrNull() ?: return null
        return if (negative && parsed > 0) -parsed else parsed
    }

    private fun splitCsvRow(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        sb.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result.add(sb.toString().trim())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
            i++
        }
        result.add(sb.toString().trim())
        return result
    }
}
