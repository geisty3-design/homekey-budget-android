package com.geist.homekey.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.widget.RemoteViews
import com.geist.homekey.MainActivity
import com.geist.homekey.R
import com.geist.homekey.data.HomeKeyDatabase
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.FlagshipV53Engine
import com.geist.homekey.domain.FlagshipV54Engine
import com.geist.homekey.domain.FlagshipV64Engine
import com.geist.homekey.domain.HomeBuyerPowerTools
import com.geist.homekey.domain.HomeKeyPowerPlusEngine
import com.geist.homekey.domain.VirtualBucketsEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

class HomeKeyThreeAccountRibbonWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                renderRibbonWidgets(context, appWidgetManager, appWidgetIds)
            }
            pending.finish()
        }
    }

    companion object {
        suspend fun refreshRibbonWidgetsInternal(context: Context) {
            runCatching {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(
                    ComponentName(context, HomeKeyThreeAccountRibbonWidgetProvider::class.java)
                )
                if (ids.isNotEmpty()) {
                    renderRibbonWidgets(context, mgr, ids)
                }
            }
        }

        private suspend fun renderRibbonWidgets(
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
            val bills = dao.getAllRecurringBills()
            val today = LocalDate.now()
            val ym = YearMonth.from(today).toString()
            val allEligibleTxs = HomeBuyerPowerTools.filterEligibleTransactions(
                transactions = dao.getAllTransactions(),
                allAccounts = allAccounts,
                diamondOnlyMode = diamondOnly,
            )
            val monthTxs = allEligibleTxs.filter { it.monthKey == ym }
            val detected = HomeKeyPowerPlusEngine.detectRecurringBillsFromTransactions(allEligibleTxs, bills)

            val threeAcct = FlagshipV53Engine.evaluateThreeAccountSmartBudgetAndTransfers(
                eligibleAccounts = scope.eligibleAccounts,
                recurringBills = bills,
                detectedRecurringBills = detected,
                monthTransactions = monthTxs,
                allEligibleTransactions = allEligibleTxs,
                categories = categories,
                goal = goal,
                selectedMonthKey = ym,
                strategyModeRaw = settings["threeAccountStrategyMode"] ?: "BALANCED_DEBT_AND_SAVE",
                funAllowancePercentRaw = settings["threeAccountFunAllowancePct"]?.toIntOrNull() ?: 15,
                starterEmergencyShieldRaw = settings["threeAccountStarterShieldDollars"]?.toDoubleOrNull() ?: 1_000.0,
                rawRoleAssignmentsJson = settings["threeAccountRoleAssignmentsJson"],
                today = today,
            )
            val wave1 = FlagshipV54Engine.evaluateWave1ThreeAccountAutopilot(
                threeAcctReport = threeAcct,
                allEligibleTransactions = allEligibleTxs,
                recurringBills = bills,
                detectedRecurringBills = detected,
                houseDeposits = dao.getAllHouseDeposits(),
                categories = categories,
                goal = goal,
                rawCheckedPaydayJson = settings["payday3AcctCheckedJson"],
                customExtraInflowDollars = settings["extraInflowCandidateDollars"]?.toDoubleOrNull() ?: 0.0,
                extraInflowFunRewardPercentRaw = settings["extraInflowFunRewardPct"]?.toIntOrNull() ?: 15,
                today = today,
            )

            val model = FlagshipV64Engine.buildThreeAccountRibbonWidgetModel(
                threeAcctReport = threeAcct,
                wave1Autopilot = wave1,
                privacyBlur = privacyBlur,
            )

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

            val funColor = if (model.funIsWarningOrFrozen) Color.parseColor("#FCA5A5") else Color.parseColor("#E9BC62")

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_three_account_ribbon)
                views.setTextViewText(R.id.ribbon_val_bills, model.billsDisplayValue)
                views.setTextViewText(
                    R.id.ribbon_lbl_fun,
                    if (model.funIsWarningOrFrozen) "2. ${model.statusPillLabel}" else "2. FUN LEFT",
                )
                views.setTextViewText(R.id.ribbon_val_fun, model.funDisplayValue)
                views.setTextColor(R.id.ribbon_val_fun, funColor)
                views.setTextViewText(R.id.ribbon_val_save, model.saveDebtDisplayValue)

                views.setOnClickPendingIntent(R.id.ribbon_col_bills, deepLinkPi(6401, "com.geist.homekey://tab/BILLS"))
                views.setOnClickPendingIntent(R.id.ribbon_col_fun, deepLinkPi(6402, "com.geist.homekey://tool/THREE_ACCOUNT_SMART_BUDGET"))
                views.setOnClickPendingIntent(R.id.ribbon_col_save, deepLinkPi(6403, "com.geist.homekey://tab/WEALTH_OVERVIEW"))
                views.setOnClickPendingIntent(R.id.ribbon_btn_quick_log, deepLinkPi(6404, "com.geist.homekey://quick/EXPENSE"))

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
