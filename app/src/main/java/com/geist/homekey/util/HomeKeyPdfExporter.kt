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
}
