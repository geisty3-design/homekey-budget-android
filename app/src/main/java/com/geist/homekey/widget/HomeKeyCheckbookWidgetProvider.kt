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
import com.geist.homekey.domain.CashFlowIntelligenceV3Engine
import com.geist.homekey.domain.CheckbookAndCashFlowEngine
import com.geist.homekey.domain.HomeBuyerPowerTools
import com.geist.homekey.domain.HomeKeyPowerPlusEngine
import com.geist.homekey.ui.theme.MoneyFormat
import com.geist.homekey.wear.PhoneWatchSyncServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

class HomeKeyCheckbookWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                renderCheckbookWidgets(context, appWidgetManager, appWidgetIds)
            }
            pending.finish()
        }
    }

    companion object {
        suspend fun refreshCheckbookWidgetsInternal(context: Context) {
            runCatching {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, HomeKeyCheckbookWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    renderCheckbookWidgets(context, mgr, ids)
                }
            }
        }

        private suspend fun renderCheckbookWidgets(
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
            val goal = dao.getHouseGoal() ?: SeedData.zeroSlateHouseGoal()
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
            val detected = HomeKeyPowerPlusEngine.detectRecurringBillsFromTransactions(allEligibleTxs, bills)
            val forecast = CashFlowIntelligenceV3Engine.buildThirtyDayCheckingForecast(
                eligibleAccounts = scope.eligibleAccounts,
                recurringBills = bills,
                detectedRecurringBills = detected,
                eligibleTransactions = allEligibleTxs,
                goal = goal,
                today = today,
            )

            val balanceText = MoneyFormat.maskableCents(checkbook.currentCheckingBalance, privacyBlur)
            val lowPillText = if (privacyBlur) {
                "30d Low: ••••"
            } else {
                "30d Low: ${MoneyFormat.wholeDollars(forecast.lowestProjectedBalance)} (${forecast.lowestBalanceShortLabel})"
            }
            val nextBill = PhoneWatchSyncServer.findNextBillLabel(bills, today)
            val monthOutLine = "Out: ${MoneyFormat.maskableWhole(checkbook.monthMoneyOut, privacyBlur)} · In: +${MoneyFormat.maskableWhole(checkbook.monthMoneyIn, privacyBlur)}"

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

            val openCheckbookPi = deepLinkPi(4300, "com.geist.homekey://tab/CHECKBOOK")
            val scanReceiptPi = deepLinkPi(4301, "com.geist.homekey://scan/RECEIPT")
            val quickPhrasePi = deepLinkPi(4302, "com.geist.homekey://quick/EXPENSE")

            for (id in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_checkbook_radar)
                views.setTextViewText(R.id.chk_widget_low_pill, lowPillText)
                views.setTextViewText(R.id.chk_widget_balance, balanceText)
                views.setTextViewText(R.id.chk_widget_bill_line, nextBill)
                views.setTextViewText(R.id.chk_widget_pace, monthOutLine)

                views.setOnClickPendingIntent(R.id.chk_widget_root, openCheckbookPi)
                views.setOnClickPendingIntent(R.id.chk_widget_btn_scan, scanReceiptPi)
                views.setOnClickPendingIntent(R.id.chk_widget_btn_quick, quickPhrasePi)
                appWidgetManager.updateAppWidget(id, views)
            }
        }
    }
}
