package com.geist.homekey.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.geist.homekey.domain.CheckbookLedgerEntry
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.theme.MoneyFormat
import java.io.File
import java.time.LocalDate
import java.util.Locale

/**
 * Exports clean Checkbook CSV spreadsheets (selected month or full Diamond history)
 * and standalone printable/shareable HTML financial & home-readiness snapshots
 * using Android's native FileProvider (zero external dependencies).
 */
object HomeKeyCsvAndDossierExporter {

    fun buildCheckbookCsvText(
        entries: List<CheckbookLedgerEntry>,
        maskAmounts: Boolean = false,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Date,Month,Type,Title,Category,Amount,SignedCheckingDelta,RunningBalanceAfter,ClearedStatus,Account,CheckNumber,Source,Note")
        for (entry in entries) {
            val tx = entry.transaction
            val amtStr = if (maskAmounts) "MASKED" else String.format(Locale.US, "%.2f", tx.amount)
            val deltaStr = if (maskAmounts) "MASKED" else String.format(Locale.US, "%.2f", entry.signedCheckingDelta)
            val runStr = if (maskAmounts) "MASKED" else String.format(Locale.US, "%.2f", entry.runningBalanceAfter)
            val clearedStr = if (tx.isCleared) "Cleared" else "Pending"
            val row = listOf(
                csvEscape(tx.dateIso),
                csvEscape(tx.monthKey),
                csvEscape(tx.type),
                csvEscape(entry.displayTitle),
                csvEscape(entry.categoryLabel),
                csvEscape(amtStr),
                csvEscape(deltaStr),
                csvEscape(runStr),
                csvEscape(clearedStr),
                csvEscape(entry.accountBadge),
                csvEscape(entry.checkNumber.orEmpty()),
                csvEscape(entry.sourceBadge),
                csvEscape(tx.note),
            ).joinToString(",")
            sb.appendLine(row)
        }
        return sb.toString()
    }

    fun buildReadinessHtmlSnapshot(
        state: HomeKeyUiState,
        hideExactBalances: Boolean = false,
        generatedDateIso: String = LocalDate.now().toString(),
    ): String {
        fun maskWhole(amount: Double): String =
            if (hideExactBalances) "••••••" else MoneyFormat.wholeDollars(amount)

        fun maskCents(amount: Double): String =
            if (hideExactBalances) "••••••" else MoneyFormat.dollarsAndCents(amount)

        val goal = state.houseGoal
        val m = state.mortgageBreakdown
        val cash = state.cashToClose
        val reg = state.checkbookReport
        val f30 = state.thirtyDayForecast

        val recentRowsHtml = reg.entries.take(25).joinToString("\n") { e ->
            val sign = if (e.signedCheckingDelta >= 0.0) "+" else "-"
            val status = if (e.transaction.isCleared) "Cleared" else "Pending"
            """
            <tr>
                <td>${htmlEscape(e.transaction.dateIso)}</td>
                <td><strong>${htmlEscape(e.displayTitle)}</strong></td>
                <td>${htmlEscape(e.categoryLabel)}</td>
                <td>${htmlEscape(status)}</td>
                <td style="text-align:right;">$sign${htmlEscape(maskCents(kotlin.math.abs(e.transaction.amount)))}</td>
                <td style="text-align:right;">${htmlEscape(maskCents(e.runningBalanceAfter))}</td>
            </tr>
            """.trimIndent()
        }

        val homesHtml = if (state.evaluatedProperties.isEmpty()) {
            "<p style=\"color:#55665f;\">No saved properties shortlisted yet.</p>"
        } else {
            state.evaluatedProperties.take(8).joinToString("\n") { ev ->
                val p = ev.property
                """
                <div style="padding:10px 12px;margin-bottom:8px;background:#f4f7f5;border-radius:8px;border-left:4px solid #0d291f;">
                    <strong>[${htmlEscape(ev.letterGrade)}] ${htmlEscape(p.address)}</strong> — ${MoneyFormat.wholeDollars(p.askingPrice)}
                    <div style="font-size:12px;color:#55665f;margin-top:3px;">
                        ${p.bedrooms} bd · ${p.bathrooms} ba · ${p.sqft} sqft · PITI ${MoneyFormat.wholeDollars(ev.monthlyPitiPlusHoaAndPmi)}/mo · All-In w/ Utils &amp; Commute ${MoneyFormat.wholeDollars(ev.allInMonthlyWithCommuteAndUtilities)}/mo
                    </div>
                </div>
                """.trimIndent()
            }
        }

        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="utf-8" />
                <meta name="viewport" content="width=device-width, initial-scale=1" />
                <title>HomeKey Financial &amp; Homebuyer Snapshot ($generatedDateIso)</title>
                <style>
                    body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; color: #14201b; margin: 24px; line-height: 1.45; }
                    .banner { background: #0d291f; color: #ffffff; padding: 20px 24px; border-radius: 14px; border-bottom: 4px solid #d49b35; }
                    .eyebrow { color: #e9bc62; font-size: 11px; font-weight: 800; letter-spacing: 0.08em; text-transform: uppercase; }
                    .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); gap: 12px; margin: 18px 0; }
                    .kpi { background: #f4f7f5; padding: 12px 14px; border-radius: 10px; }
                    .kpi-lbl { font-size: 11px; color: #55665f; font-weight: 700; text-transform: uppercase; }
                    .kpi-val { font-size: 20px; font-weight: 800; margin-top: 4px; color: #0d291f; }
                    h2 { font-size: 15px; color: #0d291f; border-bottom: 1px solid #d7e2dc; padding-bottom: 6px; margin-top: 24px; }
                    table { width: 100%; border-collapse: collapse; font-size: 12.5px; }
                    th, td { padding: 7px 8px; border-bottom: 1px solid #e6eeea; text-align: left; }
                    th { color: #55665f; font-size: 11px; text-transform: uppercase; }
                    .foot { margin-top: 28px; font-size: 11px; color: #55665f; }
                </style>
            </head>
            <body>
                <div class="banner">
                    <div class="eyebrow">HomeKey Budget v3.1 · Diamond-Verified Snapshot</div>
                    <h1 style="margin:6px 0 4px 0;font-size:24px;">${htmlEscape(goal.goalName)}</h1>
                    <div style="font-size:12px;opacity:0.85;">Generated $generatedDateIso · Zero artificial data · Account credentials &amp; full account numbers excluded</div>
                </div>

                <div class="grid">
                    <div class="kpi">
                        <div class="kpi-lbl">Diamond Checking</div>
                        <div class="kpi-val">${htmlEscape(maskCents(reg.currentCheckingBalance))}</div>
                    </div>
                    <div class="kpi">
                        <div class="kpi-lbl">30-Day Lowest Projected</div>
                        <div class="kpi-val">${htmlEscape(maskWhole(f30.lowestProjectedBalance))} (${htmlEscape(f30.lowestBalanceShortLabel)})</div>
                    </div>
                    <div class="kpi">
                        <div class="kpi-lbl">Home Goal Saved</div>
                        <div class="kpi-val">${htmlEscape(maskWhole(cash.currentSaved))} / ${MoneyFormat.wholeDollars(cash.totalCashNeeded)}</div>
                    </div>
                    <div class="kpi">
                        <div class="kpi-lbl">Est. Monthly PITI</div>
                        <div class="kpi-val">${MoneyFormat.wholeDollars(m.totalMonthlyPayment)}/mo</div>
                    </div>
                </div>

                <h2>1. Homebuyer Readiness &amp; Underwriting Snapshot</h2>
                <table>
                    <tr><td>Target Home Price (${goal.downPaymentPercent.toInt()}% Down)</td><td style="text-align:right;"><strong>${MoneyFormat.wholeDollars(goal.targetHomePrice)}</strong></td></tr>
                    <tr><td>Down Payment + Closing Costs + Reserve</td><td style="text-align:right;"><strong>${MoneyFormat.wholeDollars(cash.totalCashNeeded)}</strong></td></tr>
                    <tr><td>Verified Diamond Home Cash</td><td style="text-align:right;"><strong>${htmlEscape(maskWhole(cash.currentSaved))}</strong></td></tr>
                    <tr><td>Front-End / Back-End DTI</td><td style="text-align:right;"><strong>${String.format(Locale.US, "%.1f%% / %.1f%%", m.frontEndDtiPercent, m.backEndDtiPercent)}</strong></td></tr>
                    <tr><td>Readiness Score</td><td style="text-align:right;"><strong>${state.whereIStand.readinessScore}/100 (${htmlEscape(state.whereIStand.readinessTierLabel)})</strong></td></tr>
                </table>

                <h2>2. Shortlisted Properties (${state.evaluatedProperties.size})</h2>
                $homesHtml

                <h2>3. Checkbook Register (${htmlEscape(state.selectedMonthKey)} · Top 25 Entries)</h2>
                <table>
                    <thead>
                        <tr><th>Date</th><th>Payee / Description</th><th>Category</th><th>Status</th><th style="text-align:right;">Amount</th><th style="text-align:right;">Running Bal</th></tr>
                    </thead>
                    <tbody>
                        $recentRowsHtml
                    </tbody>
                </table>

                <div class="foot">Generated offline on Google Pixel by HomeKey Budget v3.1.0 · Strictly excludes non-Diamond accounts when Diamond-Only Filter is active.</div>
            </body>
            </html>
        """.trimIndent()
    }

    fun exportAndShareCheckbookCsv(
        context: Context,
        entries: List<CheckbookLedgerEntry>,
        scopeLabel: String,
        maskAmounts: Boolean = false,
    ): Result<File> = runCatching {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safeScope = scopeLabel.replace(Regex("[^a-zA-Z0-9_-]"), "-")
        val outFile = File(reportsDir, "HomeKey-Checkbook-$safeScope.csv")
        outFile.writeText(buildCheckbookCsvText(entries, maskAmounts), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "HomeKey Checkbook Export ($scopeLabel)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, "Export Checkbook CSV ($scopeLabel)")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        outFile
    }

    fun exportAndShareReadinessHtml(
        context: Context,
        state: HomeKeyUiState,
        hideExactBalances: Boolean = false,
    ): Result<File> = runCatching {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val outFile = File(reportsDir, "HomeKey-Snapshot-${LocalDate.now()}.html")
        outFile.writeText(buildReadinessHtmlSnapshot(state, hideExactBalances), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "HomeKey Financial & Homebuyer Snapshot (${LocalDate.now()})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, "Share Printable HTML Snapshot")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        outFile
    }

    private fun csvEscape(raw: String): String {
        val clean = raw.replace("\r", " ").replace("\n", " ").trim()
        return if (clean.contains(",") || clean.contains("\"")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }

    private fun htmlEscape(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
