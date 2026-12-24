package com.geist.homekey.tile

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.geist.homekey.MainActivity
import com.geist.homekey.R
import com.geist.homekey.data.HomeKeyDatabase
import com.geist.homekey.data.SeedData
import com.geist.homekey.domain.CheckbookAndCashFlowEngine
import com.geist.homekey.domain.HomeBuyerPowerTools
import com.geist.homekey.domain.HomeSavingsCalculator
import com.geist.homekey.ui.theme.MoneyFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

class HomeKeyQuickSettingsTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        refreshTileState()
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse("com.geist.homekey://quick/EXPENSE")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                4910,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun refreshTileState() {
        scope.launch {
            val subtitle = runCatching {
                val dao = HomeKeyDatabase.getInstance(applicationContext).dao()
                val settings = dao.getAllSettings().associate { it.key to it.value }
                val privacyBlur = settings["privacyBlurEnabled"] == "true"
                if (privacyBlur) {
                    "Quick Log · Hidden"
                } else {
                    val diamondOnly = settings["diamondOnlyMode"] != "false"
                    val allAccounts = dao.getAllFinancialAccounts()
                    val scopeSummary = HomeBuyerPowerTools.evaluateDiamondScope(allAccounts, diamondOnly)
                    val categories = dao.getAllCategories()
                    val today = LocalDate.now()
                    val ym = YearMonth.from(today).toString()
                    val eligibleTxs = HomeBuyerPowerTools.filterEligibleTransactions(
                        transactions = dao.getAllTransactions(),
                        allAccounts = allAccounts,
                        diamondOnlyMode = diamondOnly,
                    )
                    val monthTxs = eligibleTxs.filter { it.monthKey == ym }
                    val checkbook = CheckbookAndCashFlowEngine.buildRegisterReport(
                        monthTransactions = monthTxs,
                        allEligibleTransactions = eligibleTxs,
                        eligibleAccounts = scopeSummary.eligibleAccounts,
                        categories = categories,
                    )
                    val goal = dao.getHouseGoal() ?: SeedData.zeroSlateHouseGoal()
                    val budget = HomeSavingsCalculator.computeMonthlyBudgetSummary(
                        monthKey = ym,
                        goal = goal,
                        categories = categories,
                        monthTransactions = monthTxs,
                        today = today,
                    )
                    "Chk ${MoneyFormat.wholeDollars(checkbook.currentCheckingBalance)} · ${MoneyFormat.wholeDollars(budget.dailySafeAllowance)}/d"
                }
            }.getOrDefault("Tap to Quick Log")

            withContext(Dispatchers.Main) {
                val tile = qsTile ?: return@withContext
                tile.label = "HomeKey"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = subtitle
                }
                tile.icon = Icon.createWithResource(applicationContext, R.drawable.ic_qs_homekey)
                tile.state = Tile.STATE_ACTIVE
                tile.updateTile()
            }
        }
    }

    companion object {
        fun requestRefresh(context: Context) {
            runCatching {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, HomeKeyQuickSettingsTileService::class.java),
                )
            }
        }
    }
}
