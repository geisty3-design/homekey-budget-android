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
import com.geist.homekey.domain.HomeSavingsCalculator
import com.geist.homekey.ui.theme.MoneyFormat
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
            }
        }

        private suspend fun renderWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val dao = HomeKeyDatabase.getInstance(context).dao()
            val goal = dao.getHouseGoal() ?: SeedData.defaultHouseGoal()
            val categories = dao.getAllCategories()
            val today = LocalDate.now()
            val ym = YearMonth.from(today).toString()
            val monthTxs = dao.getTransactionsForMonth(ym)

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
            val headline = "${MoneyFormat.wholeDollars(cash.currentSaved)} / ${MoneyFormat.wholeDollars(cash.totalCashNeeded)}"
            val pillText = "$pctInt% · Keys ${timeline.projectedBuyMonthLabel}"
            val safeSubline = if (budget.safeToSpendRemaining >= 0) {
                "Safe this month: ${MoneyFormat.wholeDollars(budget.safeToSpendRemaining)} (${MoneyFormat.wholeDollars(budget.dailySafeAllowance)}/day)"
            } else {
                "Over budget by ${MoneyFormat.wholeDollars(-budget.safeToSpendRemaining)} this month"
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

            val openHomePi = deepLinkPi(4100, "com.geist.homekey://tab/HOME_FUND")
            val addExpensePi = deepLinkPi(4101, "com.geist.homekey://quick/EXPENSE")
            val addHousePi = deepLinkPi(4102, "com.geist.homekey://quick/HOUSE_DEPOSIT")

            for (id in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_homekey)
                views.setTextViewText(R.id.widget_pill_eta, pillText)
                views.setTextViewText(R.id.widget_house_headline, headline)
                views.setProgressBar(R.id.widget_house_progress, 100, pctInt, false)
                views.setTextViewText(R.id.widget_safe_subline, safeSubline)

                views.setOnClickPendingIntent(R.id.widget_root, openHomePi)
                views.setOnClickPendingIntent(R.id.widget_btn_expense, addExpensePi)
                views.setOnClickPendingIntent(R.id.widget_btn_deposit, addHousePi)
                appWidgetManager.updateAppWidget(id, views)
            }
        }
    }
}
