package com.geist.homekey.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.geist.homekey.ui.HomeKeyUiState
import com.geist.homekey.ui.theme.MoneyFormat
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.Locale

/**
 * Generates a clean 1-page offline PDF "Lender & Realtor Readiness Packet"
 * using native Android PdfDocument (zero external dependencies) and opens the
 * Pixel share sheet. Respects Privacy Mode by masking raw Diamond balances when enabled.
 */
object HomeKeyPdfExporter {

    fun exportAndShareReadinessPacket(
        context: Context,
        state: HomeKeyUiState,
        hideExactBalances: Boolean = false,
    ): Result<File> = runCatching {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val fileName = "HomeKey-Readiness-${LocalDate.now()}.pdf"
        val outFile = File(reportsDir, fileName)

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(612, 792, 1).create() // US Letter 72 dpi
        val page = pdf.startPage(pageInfo)
        val c = page.canvas

        val emerald = Color.rgb(13, 41, 31)
        val brass = Color.rgb(212, 155, 53)
        val ink = Color.rgb(20, 32, 27)
        val muted = Color.rgb(85, 102, 95)
        val lineCol = Color.rgb(215, 226, 220)
        val softBg = Color.rgb(244, 247, 245)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val text = Paint(Paint.ANTI_ALIAS_FLAG)

        // Header Banner
        fill.color = emerald
        c.drawRect(0f, 0f, 612f, 118f, fill)
        fill.color = brass
        c.drawRect(0f, 114f, 612f, 118f, fill)

        text.color = brass
        text.textSize = 10f
        text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        c.drawText("HOMEKEY BUDGET  ·  DIAMOND-ONLY READINESS PACKET", 40f, 44f, text)

        text.color = Color.WHITE
        text.textSize = 24f
        c.drawText(state.houseGoal.goalName, 40f, 76f, text)

        text.color = Color.argb(210, 255, 255, 255)
        text.textSize = 10.5f
        text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        val modeNote = if (hideExactBalances) "Privacy Mode: Raw balances masked" else "Generated from Diamond-only verified accounts"
        c.drawText("Date: ${LocalDate.now()}   ·   $modeNote", 40f, 98f, text)

        fun maskMoney(amount: Double): String =
            if (hideExactBalances) "••••••" else MoneyFormat.wholeDollars(amount)

        // Summary KPI Cards Row
        var y = 148f
        val cards = listOf(
            Triple("TARGET HOME", MoneyFormat.wholeDollars(state.houseGoal.targetHomePrice), "${state.houseGoal.downPaymentPercent.toInt()}% Down"),
            Triple("EST. PITI / MO", MoneyFormat.wholeDollars(state.mortgageBreakdown.totalMonthlyPayment), "${String.format(Locale.US, "%.2f%%", state.mortgageBreakdown.interestRatePercent)} (${state.mortgageBreakdown.termYears}Y)"),
            Triple("DIAMOND VAULT", maskMoney(state.cashToClose.currentSaved), "${(state.cashToClose.progressFraction * 100).toInt()}% Funded"),
            Triple("READINESS", "${state.whereIStand.readinessScore}/100", state.whereIStand.readinessTierLabel),
        )
        val cardW = 125f
        val gap = 10.6f
        cards.forEachIndexed { idx, (label, valStr, sub) ->
            val x = 40f + idx * (cardW + gap)
            fill.color = softBg
            c.drawRoundRect(x, y, x + cardW, y + 72f, 10f, 10f, fill)

            text.color = muted
            text.textSize = 8.2f
            text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            c.drawText(label, x + 12f, y + 20f, text)

            text.color = ink
            text.textSize = 15.5f
            c.drawText(valStr, x + 12f, y + 43f, text)

            text.color = muted
            text.textSize = 8.5f
            text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            c.drawText(sub.take(20), x + 12f, y + 59f, text)
        }

        // Section 1: Cash-to-Close & Affordability Blueprint
        y = 252f
        text.color = emerald
        text.textSize = 12f
        text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        c.drawText("1. Cash-to-Close & Affordability Snapshot", 40f, y, text)
        y += 8f
        fill.color = lineCol
        c.drawRect(40f, y, 572f, y + 1f, fill)
        y += 20f

        val rows = listOf(
            "Down Payment (${state.houseGoal.downPaymentPercent.toInt()}%)" to MoneyFormat.wholeDollars(state.cashToClose.downPaymentDollars),
            "Estimated Closing Costs (${state.houseGoal.closingCostPercent}%)" to MoneyFormat.wholeDollars(state.cashToClose.closingCostsDollars),
            "Move-In Reserve Target" to MoneyFormat.wholeDollars(state.cashToClose.moveInReserveDollars),
            "Total Cash Needed to Close" to MoneyFormat.wholeDollars(state.cashToClose.totalCashNeeded),
            "Diamond House Vault Cash (Seasoned)" to maskMoney(state.cashToClose.currentSaved),
            "Remaining Cash-to-Close Gap" to maskMoney(state.cashToClose.remainingNeeded),
            "Front-End / Back-End DTI" to "${String.format(Locale.US, "%.1f%%", state.mortgageBreakdown.frontEndDtiPercent)} / ${String.format(Locale.US, "%.1f%%", state.mortgageBreakdown.backEndDtiPercent)}",
            "Underwriting Checklist Completed" to "${state.ficoAndUnderwriting.completedChecklistCount} / ${state.ficoAndUnderwriting.checklist.size} items",
        )
        rows.forEach { (k, v) ->
            text.color = muted
            text.textSize = 10f
            text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            c.drawText(k, 44f, y, text)

            text.color = ink
            text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            val vw = text.measureText(v)
            c.drawText(v, 568f - vw, y, text)
            y += 19f
        }

        // Section 2: Shortlisted Homes
        y += 20f
        text.color = emerald
        text.textSize = 12f
        text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        c.drawText("2. Shortlisted Properties (${state.evaluatedProperties.size})", 40f, y, text)
        y += 8f
        fill.color = lineCol
        c.drawRect(40f, y, 572f, y + 1f, fill)
        y += 20f

        if (state.evaluatedProperties.isEmpty()) {
            text.color = muted
            text.textSize = 10f
            text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            c.drawText("No properties shortlisted yet. Share listings from Zillow or Redfin into HomeKey.", 44f, y, text)
            y += 20f
        } else {
            state.evaluatedProperties.take(6).forEach { eval ->
                val p = eval.property
                fill.color = softBg
                c.drawRoundRect(40f, y - 12f, 572f, y + 26f, 8f, 8f, fill)

                text.color = emerald
                text.textSize = 11f
                text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                c.drawText("[${eval.letterGrade}]  ${p.address.take(42)}", 50f, y + 3f, text)

                val right = "${MoneyFormat.wholeDollars(p.askingPrice)}  ·  ${MoneyFormat.wholeDollars(eval.monthlyPitiPlusHoaAndPmi)}/mo"
                val rw = text.measureText(right)
                c.drawText(right, 562f - rw, y + 3f, text)

                text.color = muted
                text.textSize = 8.8f
                text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                c.drawText(
                    "${p.bedrooms} bd · ${p.bathrooms} ba · ${p.sqft} sqft  ·  Tax ${MoneyFormat.wholeDollars(p.annualPropertyTax)}/yr  ·  HOA ${MoneyFormat.wholeDollars(p.monthlyHoa)}/mo",
                    50f,
                    y + 18f,
                    text,
                )
                y += 46f
            }
        }

        // Footer
        text.color = muted
        text.textSize = 8.5f
        text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        c.drawText("HomeKey Budget · Strictly excludes bank credentials & non-Diamond accounts.", 40f, 756f, text)

        pdf.finishPage(page)
        FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
        pdf.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "HomeKey Readiness Packet (${LocalDate.now()})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, "Share Lender & Realtor Packet")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        outFile
    }

    /**
     * Wave 10 (v7.0.0 Major Upgrade #2): Automated Monthly "Personal CFO Briefing" Multi-Page Native PDF.
     * Renders a crisp 2-page executive CFO packet (Page 1: 3-Account Score, Net Worth, Debt-Kill & Next-Dollar ROI;
     * Page 2: Top Checkbook Categories, PA Home/Equity Readiness & 30-Year Digital-Twin Trajectory).
     */
    fun exportAndSharePersonalCfoBriefingPdf(
        context: Context,
        state: HomeKeyUiState,
        wave10: com.geist.homekey.domain.Wave10DigitalTwinMajorBundle,
        hideExactBalances: Boolean = false,
    ): Result<File> = runCatching {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val ym = state.selectedMonthKey.ifBlank { LocalDate.now().toString().take(7) }
        val outFile = File(reportsDir, "HomeKey-Personal-CFO-Briefing-$ym.pdf")

        val emerald = Color.rgb(13, 41, 31)
        val brass = Color.rgb(212, 155, 53)
        val ink = Color.rgb(20, 32, 27)
        val muted = Color.rgb(85, 102, 95)
        val lineCol = Color.rgb(215, 226, 220)
        val softBg = Color.rgb(244, 247, 245)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val text = Paint(Paint.ANTI_ALIAS_FLAG)

        fun maskMoney(amount: Double): String =
            if (hideExactBalances) "••••••" else MoneyFormat.wholeDollars(amount)

        val cfo = wave10.personalCfoSummary
        val three = state.threeAccountSmartBudgetReport
        val nw = state.wave5WealthAndFreedom.unifiedNetWorthReport
        val roi = wave10.nextDollarRoiReport
        val twin = wave10.digitalTwinReport

        val pdf = PdfDocument()

        // ====================================================================
        // PAGE 1: EXECUTIVE 3-ACCOUNT SCORE, NET WORTH & NEXT-DOLLAR ROI ROUTER
        // ====================================================================
        val page1 = pdf.startPage(PdfDocument.PageInfo.Builder(612, 792, 1).create())
        val c1 = page1.canvas

        fill.color = emerald
        c1.drawRect(0f, 0f, 612f, 114f, fill)
        fill.color = brass
        c1.drawRect(0f, 110f, 612f, 114f, fill)

        text.color = brass
        text.textSize = 10f
        text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        c1.drawText("HOMEKEY v7.0  ·  MONTHLY PERSONAL CFO BRIEFING  (PAGE 1 OF 2)", 40f, 40f, text)

        text.color = Color.WHITE
        text.textSize = 22f
        c1.drawText("Executive Financial & 3-Account Briefing ($ym)", 40f, 70f, text)

        text.color = Color.argb(215, 255, 255, 255)
        text.textSize = 10f
        text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        c1.drawText("Generated ${LocalDate.now()}  ·  3-Account Score ${cfo.threeAccountExecutionScoreOutOf100}/100 (${cfo.executionGradeLabel})", 40f, 94f, text)

        var y = 140f
        val kpis = listOf(
            Triple("3-ACCT SCORE", "${cfo.threeAccountExecutionScoreOutOf100}/100", cfo.executionGradeLabel.take(18)),
            Triple("VERIFIED NET WORTH", maskMoney(nw.unifiedNetWorthDollars), "Liquid ${maskMoney(nw.totalVerifiedLiquidDiamondDollars)}"),
            Triple("MONTH SAVINGS %", String.format(Locale.US, "%.1f%%", cfo.monthlySavingsRatePercent), "In ${maskMoney(cfo.monthlyVerifiedIncomeDollars)}"),
            Triple("ACTIVE DEBT", maskMoney(three.totalActiveDebtDollars), if (three.activeDebts.isEmpty()) "Debt-Free!" else "${three.projectedMonthsToDebtFree}m Countdown"),
        )
        val cardW = 125f
        val gap = 10.6f
        kpis.forEachIndexed { idx, (lbl, vStr, sub) ->
            val x = 40f + idx * (cardW + gap)
            fill.color = softBg
            c1.drawRoundRect(x, y, x + cardW, y + 70f, 10f, 10f, fill)
            text.color = muted
            text.textSize = 8f
            text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            c1.drawText(lbl, x + 10f, y + 19f, text)
            text.color = ink
            text.textSize = 14.5f
            c1.drawText(vStr, x + 10f, y + 41f, text)
            text.color = muted
            text.textSize = 8.2f
            text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            c1.drawText(sub.take(20), x + 10f, y + 57f, text)
        }

        // Section 1: 3-Account Live Architecture
        y = 238f
        text.color = emerald
        text.textSize = 12f
        text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        c1.drawText("1. Live 3-Account Cash-Flow Architecture", 40f, y, text)
        y += 8f
        fill.color = lineCol
        c1.drawRect(40f, y, 572f, y + 1f, fill)
        y += 20f

        val acctRows = listOf(
            "1. Bills & Needs Account Target" to "${maskMoney(three.monthlyBillsTransferDollars)}/mo (Today target ${maskMoney(three.billsBucket.recommendedTodayBalanceDollars)})",
            "2. Fun / Guilt-Free Spending Target" to "${maskMoney(three.monthlyFunTransferDollars)}/mo (Today target ${maskMoney(three.funBucket.recommendedTodayBalanceDollars)})",
            "3. Savings + Debt-Kill Account Target" to "${maskMoney(three.monthlySavingsTransferDollars)}/mo (Today target ${maskMoney(three.savingsBucket.recommendedTodayBalanceDollars)})",
            "Verified Month Income vs. Spend" to "${maskMoney(cfo.monthlyVerifiedIncomeDollars)} in  vs.  ${maskMoney(cfo.monthlyVerifiedSpendDollars)} spent",
        )
        acctRows.forEach { (k, v) ->
            text.color = muted
            text.textSize = 9.8f
            text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            c1.drawText(k, 44f, y, text)
            text.color = ink
            text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            val vw = text.measureText(v)
            c1.drawText(v, 568f - vw, y, text)
            y += 19f
        }

        // Section 2: Ranked Universal Next-Dollar Mathematical ROI Router
        y += 18f
        text.color = emerald
        text.textSize = 12f
        text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        c1.drawText("2. Universal \"Next Best \$100 / \$1,000\" Mathematical ROI Router", 40f, y, text)
        y += 8f
        fill.color = lineCol
        c1.drawRect(40f, y, 572f, y + 1f, fill)
        y += 20f

        roi.rankedDestinations.take(6).forEach { dest ->
            fill.color = softBg
            c1.drawRoundRect(40f, y - 12f, 572f, y + 24f, 8f, 8f, fill)
            text.color = emerald
            text.textSize = 10.2f
            text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            c1.drawText("#${dest.rank}  ${dest.title.take(48)}", 50f, y + 2f, text)

            val right = String.format(Locale.US, "%.1f%% Effective ROI", dest.effectiveAnnualizedRoiPercent)
            val rw = text.measureText(right)
            c1.drawText(right, 562f - rw, y + 2f, text)

            text.color = muted
            text.textSize = 8.4f
            text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            c1.drawText("${dest.guaranteedOrRiskAdjustedTag}  ·  ${dest.rationale.take(72)}", 50f, y + 17f, text)
            y += 42f
        }

        text.color = muted
        text.textSize = 8.5f
        text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        c1.drawText("HomeKey v7.0 Personal CFO Packet · Page 1/2 · 100% On-Device Verified Diamond Data", 40f, 756f, text)
        pdf.finishPage(page1)

        // ====================================================================
        // PAGE 2: CHECKBOOK TOP SPEND, PA HOUSING & 30-YEAR DIGITAL TWIN
        // ====================================================================
        val page2 = pdf.startPage(PdfDocument.PageInfo.Builder(612, 792, 2).create())
        val c2 = page2.canvas

        fill.color = emerald
        c2.drawRect(0f, 0f, 612f, 92f, fill)
        fill.color = brass
        c2.drawRect(0f, 88f, 612f, 92f, fill)

        text.color = brass
        text.textSize = 10f
        text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        c2.drawText("HOMEKEY v7.0  ·  MONTHLY PERSONAL CFO BRIEFING  (PAGE 2 OF 2)", 40f, 36f, text)
        text.color = Color.WHITE
        text.textSize = 19f
        c2.drawText("Checkbook Spend, PA Housing & 30-Year Digital Twin", 40f, 66f, text)

        y = 124f
        text.color = emerald
        text.textSize = 12f
        text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        c2.drawText("3. Month-to-Date Checkbook Envelope Performance ($ym)", 40f, y, text)
        y += 8f
        fill.color = lineCol
        c2.drawRect(40f, y, 572f, y + 1f, fill)
        y += 20f

        state.monthlyBudget.categoryStatuses.take(7).forEach { catRow ->
            text.color = ink
            text.textSize = 9.8f
            text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            c2.drawText(catRow.category.name, 44f, y, text)
            text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            val valStr = "${maskMoney(catRow.spentThisMonth)} / ${maskMoney(catRow.category.monthlyLimit)}"
            val vw = text.measureText(valStr)
            c2.drawText(valStr, 568f - vw, y, text)
            y += 18f
        }

        // Section 4: PA Homebuyer / Homeowner Readiness
        y += 18f
        text.color = emerald
        text.textSize = 12f
        text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        c2.drawText("4. Pennsylvania Housing & Equity Readiness", 40f, y, text)
        y += 8f
        fill.color = lineCol
        c2.drawRect(40f, y, 572f, y + 1f, fill)
        y += 20f

        val housingRows = listOf(
            "Target Home / Closed Property Value" to MoneyFormat.wholeDollars(state.houseGoal.targetHomePrice),
            "Verified PA House Cash-to-Close Saved" to "${maskMoney(state.cashToClose.currentSaved)} of ${MoneyFormat.wholeDollars(state.cashToClose.totalCashNeeded)}",
            "Estimated Monthly PITI (${state.mortgageBreakdown.interestRatePercent}%)" to "${MoneyFormat.wholeDollars(state.mortgageBreakdown.totalMonthlyPayment)}/mo (Back-End DTI ${String.format(Locale.US, "%.1f%%", state.mortgageBreakdown.backEndDtiPercent)})",
            "Tough-Year Stress Survival (3-Mo Gap + \$4.5k Repair)" to if (twin.toughYearStressTrack.survivedStressWithZeroMissedBills) "PASS — Zero Missed Bills" else "Build 3-Mo Runway Cushion",
        )
        housingRows.forEach { (k, v) ->
            text.color = muted
            text.textSize = 9.8f
            text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            c2.drawText(k, 44f, y, text)
            text.color = ink
            text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            val vw = text.measureText(v)
            c2.drawText(v, 568f - vw, y, text)
            y += 18f
        }

        // Section 5: 30-Year Offline Financial Digital-Twin Checkpoints
        y += 18f
        text.color = emerald
        text.textSize = 12f
        text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        c2.drawText("5. 30-Year Offline Financial Digital-Twin Checkpoints", 40f, y, text)
        y += 8f
        fill.color = lineCol
        c2.drawRect(40f, y, 572f, y + 1f, fill)
        y += 20f

        val accByYr = twin.acceleratedTrack.checkpoints.associateBy { it.yearOffset }
        val stressByYr = twin.toughYearStressTrack.checkpoints.associateBy { it.yearOffset }
        twin.baselineTrack.checkpoints.forEach { cp ->
            val accNw = accByYr[cp.yearOffset]?.totalNetWorthDollars ?: cp.totalNetWorthDollars
            val strNw = stressByYr[cp.yearOffset]?.totalNetWorthDollars ?: cp.totalNetWorthDollars
            fill.color = softBg
            c2.drawRoundRect(40f, y - 11f, 572f, y + 15f, 6f, 6f, fill)
            text.color = emerald
            text.textSize = 9.4f
            text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            c2.drawText("Year +${cp.yearOffset} (${cp.calendarYear})", 48f, y + 5f, text)

            val rowRight = "Base: ${maskMoney(cp.totalNetWorthDollars)}   ·   Accel: ${maskMoney(accNw)}   ·   Tough-Yr: ${maskMoney(strNw)}"
            val rw = text.measureText(rowRight)
            text.color = ink
            c2.drawText(rowRight, 564f - rw, y + 5f, text)
            y += 31f
        }

        text.color = muted
        text.textSize = 8.5f
        text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        c2.drawText("HomeKey v7.0 Personal CFO Packet · Page 2/2 · Zero Cloud Upload · Zero Artificial Data", 40f, 756f, text)
        pdf.finishPage(page2)

        FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
        pdf.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "HomeKey Personal CFO Briefing ($ym · 2-Page PDF)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, "Share 2-Page Personal CFO Briefing PDF")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        outFile
    }
}
