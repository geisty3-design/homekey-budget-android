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
import com.geist.homekey.domain.CheckbookAndCashFlowEngine
import com.geist.homekey.domain.FlagshipV43Engine
import com.geist.homekey.domain.HomeBuyerPowerTools
import com.geist.homekey.domain.OrganizationSectionEngine
import com.geist.homekey.ui.theme.MoneyFormat
import com.geist.homekey.wear.PhoneWatchSyncServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

class HomeKeyBillsAndPulseWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                renderBillsPulseWidgets(context, appWidgetManager, appWidgetIds)
            }
            pending.finish()
        }
    }

    companion object {
        suspend fun refreshBillsPulseWidgetsInternal(context: Context) {
            runCatching {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, HomeKeyBillsAndPulseWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    renderBillsPulseWidgets(context, mgr, ids)
                }
            }
        }

        private suspend fun renderBillsPulseWidgets(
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
            val categories = dao.getAllCategories()
            val bills = dao.getAllRecurringBills()
            val today = LocalDate.now()
            val ym = YearMonth.from(today).toString()

            val allEligibleTxs = HomeBuyerPowerTools.filterEligibleTransactions(
                transactions = dao.getAllTransactions(),
                allAccounts = allAccounts,
                diamondOnlyMode = diamondOnly,
            )
            val monthTxs = allEligibleTxs.filter { it.monthKey == ym }

            // 7-day spend & real No-Spend streak
            val start7d = today.minusDays(6)
            val spent7d = allEligibleTxs
                .filter { tx ->
                    tx.type == "EXPENSE" && runCatching {
                        val d = LocalDate.parse(tx.dateIso)
                        !d.isBefore(start7d) && !d.isAfter(today)
                    }.getOrDefault(false)
                }
                .sumOf { it.amount }

            val streak = FlagshipV43Engine.evaluateNoSpendStreakAndChallenge(
                allEligibleTransactions = allEligibleTxs,
                categories = categories,
                today = today,
            )

            val streakPillText = if (privacyBlur) {
                "7d: ••••"
            } else if (streak.currentNoWantStreakDays >= 2) {
                "🔥 ${streak.currentNoWantStreakDays}d Streak · 7d ${MoneyFormat.wholeDollars(spent7d)}"
            } else {
                "7d Spent: ${MoneyFormat.wholeDollars(spent7d)}"
            }

            // Next 3 upcoming bills
            val topBills = PhoneWatchSyncServer.findTopUpcomingBillLabels(bills, today, limit = 3)
            val billPrimary = topBills.getOrNull(0) ?: "No upcoming recurring bills"
            val billSecondary = when {
                topBills.size >= 3 -> "${topBills[1]}  ·  ${topBills[2]}"
                topBills.size == 2 -> topBills[1]
                else -> "Tap to view Bills & Subscriptions"
            }

            // Top merchant / organization this month
            val checkbook = CheckbookAndCashFlowEngine.buildRegisterReport(
                monthTransactions = monthTxs,
                allEligibleTransactions = allEligibleTxs,
                eligibleAccounts = scope.eligibleAccounts,
                categories = categories,
            )
            val orgSections = OrganizationSectionEngine.groupCheckbookEntriesByOrganization(checkbook.entries)
            val topExpenseOrg = orgSections.firstOrNull { it.totalMoneyOut > 0.0 }
            val topOrgText = if (topExpenseOrg != null) {
                "Top Org: ${topExpenseOrg.organizationName.take(14)} (${MoneyFormat.maskableWhole(topExpenseOrg.totalMoneyOut, privacyBlur)})"
            } else {
                "${scope.eligibleAccounts.size} Diamond acct(s) active"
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

            val openBillsPi = deepLinkPi(4400, "com.geist.homekey://section/BILLS")
            val openOrgsPi = deepLinkPi(4401, "com.geist.homekey://section/CHECKBOOK_ORGS")
            val openBuyCheckPi = deepLinkPi(4402, "com.geist.homekey://section/GUARDRAILS")

            for (id in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_bills_pulse)
                views.setTextViewText(R.id.pulse_widget_streak_pill, streakPillText)
                views.setTextViewText(R.id.pulse_widget_bill_primary, billPrimary)
                views.setTextViewText(R.id.pulse_widget_bill_secondary, billSecondary)
                views.setTextViewText(R.id.pulse_widget_top_org, topOrgText)

                views.setOnClickPendingIntent(R.id.pulse_widget_root, openBillsPi)
                views.setOnClickPendingIntent(R.id.pulse_widget_btn_orgs, openOrgsPi)
                views.setOnClickPendingIntent(R.id.pulse_widget_btn_buycheck, openBuyCheckPi)
                appWidgetManager.updateAppWidget(id, views)
            }
        }
    }
}
