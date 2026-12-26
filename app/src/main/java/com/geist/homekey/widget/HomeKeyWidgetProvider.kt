package com.geist.homekey.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.geist.homekey.MainActivity
import com.geist.homekey.R
import com.geist.homekey.data.HomeKeyDatabase
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.CheckbookAndCashFlowEngine
import com.geist.homekey.domain.HomeBuyerPowerTools
import com.geist.homekey.domain.HomeSavingsCalculator
import com.geist.homekey.domain.VirtualBucketsEngine
import com.geist.homekey.ui.theme.MoneyFormat
import com.geist.homekey.wear.PhoneWatchSyncServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

class HomeKeyWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                renderWidgets(context, appWidgetManager, appWidgetIds)
            }
            pending.finish()
        }
    }

    companion object {
        fun refreshAllWidgets(context: Context) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching {
                    val mgr = AppWidgetManager.getInstance(context)
                    val ids = mgr.getAppWidgetIds(ComponentName(context, HomeKeyWidgetProvider::class.java))
                    if (ids.isNotEmpty()) {
                        renderWidgets(context, mgr, ids)
                    }
                }
                HomeKeyCheckbookWidgetProvider.refreshCheckbookWidgetsInternal(context)
                HomeKeyBillsAndPulseWidgetProvider.refreshBillsPulseWidgetsInternal(context)
                com.geist.homekey.tile.HomeKeyQuickSettingsTileService.requestRefresh(context)
            }
        }

        private suspend fun renderWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val dao = HomeKeyDatabase.getInstance(context).dao()
            val settings = dao.getAllSettings().associate { it.key to it.value }
            val diamondOnly = settings["diamondOnlyMode"] != "false"
            val privacyBlur = settings["privacyBlurEnabled"] == "true"

            val allAccounts = dao.getAllFinancialAccounts()
            val scope = HomeBuyerPowerTools.evaluateDiamondScope(allAccounts, diamondOnly)
            val buckets = VirtualBucketsEngine.evaluateBuckets(
                totalRealDiamondCash = scope.eligibleDiamondCashTotal,
                dedicatedHouseAccountCash = scope.eligibleDiamondHouseCash,
                allocation = VirtualBucketsEngine.parseAllocation(settings["virtualBucketsJson"]),
            )

            val rawGoal = dao.getHouseGoal() ?: SeedData.zeroSlateHouseGoal()
            val hasHouseAcct = scope.eligibleAccounts.any { it.accountType == "HOUSE_HYSA" || it.includeInHouseFund }
            val effectiveSaved = when {
                hasHouseAcct || buckets.earmarkedHomeDownPayment > 0.0 -> buckets.effectiveHouseSavedCash
                allAccounts.isNotEmpty() -> 0.0
                else -> rawGoal.currentSavedAmount
            }
            val goal = rawGoal.copy(currentSavedAmount = effectiveSaved)

            val categories = dao.getAllCategories()
            val today = LocalDate.now()
            val ym = YearMonth.from(today).toString()
            val allEligibleTxs = HomeBuyerPowerTools.filterEligibleTransactions(
                transactions = dao.getAllTransactions(),
                allAccounts = allAccounts,
                diamondOnlyMode = diamondOnly,
            )
            val monthTxs = allEligibleTxs.filter { it.monthKey == ym }
            val checkbook = CheckbookAndCashFlowEngine.buildRegisterReport(
                monthTransactions = monthTxs,
                allEligibleTransactions = allEligibleTxs,
                eligibleAccounts = scope.eligibleAccounts,
                categories = categories,
            )

            val cash = HomeSavingsCalculator.computeCashToClose(goal)
            val timeline = HomeSavingsCalculator.projectSavingsTimeline(
                currentSaved = goal.currentSavedAmount,
                totalTarget = cash.totalCashNeeded,
                monthlyContribution = goal.plannedMonthlyContribution,
                annualApyPercent = goal.hysaApyPercent,
                targetBuyDateIso = goal.targetBuyDateIso,
            )
            val budget = HomeSavingsCalculator.computeMonthlyBudgetSummary(
                monthKey = ym,
                goal = goal,
                categories = categories,
                monthTransactions = monthTxs,
                today = today,
            )

            val pctInt = (cash.progressFraction * 100f).roundToInt().coerceIn(0, 100)
            val eyebrow = "CHECKING ${MoneyFormat.maskableWhole(checkbook.currentCheckingBalance, privacyBlur)}"
            val headline = "${MoneyFormat.maskableWhole(cash.currentSaved, privacyBlur)} / ${MoneyFormat.wholeDollars(cash.totalCashNeeded)} Home"
            val pillText = "$pctInt% · ${timeline.projectedBuyMonthLabel}"
            val nextBillLine = PhoneWatchSyncServer.findNextBillLabel(dao.getAllRecurringBills(), today)
            val safeSubline = if (budget.safeToSpendRemaining >= 0) {
                "Left: ${MoneyFormat.maskableWhole(budget.dailySafeAllowance, privacyBlur)}/day"
            } else {
                "Over by ${MoneyFormat.maskableWhole(-budget.safeToSpendRemaining, privacyBlur)}"
            }

            fun deepLinkPi(reqCode: Int, uriStr: String): PendingIntent {
                val intent = Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = Uri.parse(uriStr)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                return PendingIntent.getActivity(
                    context,
                    reqCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            }

            val openOverviewPi = deepLinkPi(4100, "com.geist.homekey://tab/STANDINGS")
            val openCheckbookPi = deepLinkPi(4103, "com.geist.homekey://tab/CHECKBOOK")
            val addExpensePi = deepLinkPi(4101, "com.geist.homekey://quick/EXPENSE")
            val addHousePi = deepLinkPi(4102, "com.geist.homekey://quick/HOUSE_DEPOSIT")

            for (id in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_homekey)
                views.setTextViewText(R.id.widget_eyebrow, eyebrow)
                views.setTextViewText(R.id.widget_pill_eta, pillText)
                views.setTextViewText(R.id.widget_house_headline, headline)
                views.setProgressBar(R.id.widget_house_progress, 100, pctInt, false)
                views.setTextViewText(R.id.widget_next_bill_line, nextBillLine)
                views.setTextViewText(R.id.widget_safe_subline, safeSubline)

                views.setOnClickPendingIntent(R.id.widget_root, openOverviewPi)
                views.setOnClickPendingIntent(R.id.widget_btn_checkbook, openCheckbookPi)
                views.setOnClickPendingIntent(R.id.widget_btn_expense, addExpensePi)
                views.setOnClickPendingIntent(R.id.widget_btn_deposit, addHousePi)
                appWidgetManager.updateAppWidget(id, views)
            }
        }
    }
}
