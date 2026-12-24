package com.geist.homekey.autopilot

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.geist.homekey.MainActivity
import com.geist.homekey.data.HomeKeyDatabase
import com.geist.homekey.domain.HomeBuyerPowerTools
import com.geist.homekey.domain.HomeKeyPowerPlusEngine
import com.geist.homekey.ui.theme.MoneyFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

object SetAsideReminderScheduler {

    const val ACTION_FIRE_REMINDER = "com.geist.homekey.ACTION_SET_ASIDE_REMINDER"
    const val CHANNEL_ID = "homekey_set_aside_alerts"
    private const val REQUEST_CODE = 42019
    private const val NOTIFICATION_ID = 42020

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Home Goal Set-Aside Reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Scheduled reminders to set money aside for your home savings goal"
            }
            mgr.createNotificationChannel(channel)
        }
    }

    /**
     * Computes the next trigger epoch millis for:
     * - "PAYDAY"  -> 1st & 15th of the month
     * - "WEEKLY"  -> Every Friday
     * - "MONTHLY" -> 1st of the month
     */
    fun computeNextTriggerMillis(
        frequency: String,
        hourOfDay: Int,
        now: LocalDateTime = LocalDateTime.now(),
    ): Long {
        val safeHour = hourOfDay.coerceIn(6, 22)
        val nextDateTime = when (frequency.uppercase()) {
            "WEEKLY" -> {
                val thisFriday = now.with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY))
                    .withHour(safeHour).withMinute(0).withSecond(0).withNano(0)
                if (thisFriday.isAfter(now.plusMinutes(1))) thisFriday
                else thisFriday.plusWeeks(1)
            }
            "MONTHLY" -> {
                val firstThisMonth = now.withDayOfMonth(1)
                    .withHour(safeHour).withMinute(0).withSecond(0).withNano(0)
                if (firstThisMonth.isAfter(now.plusMinutes(1))) firstThisMonth
                else firstThisMonth.plusMonths(1).withDayOfMonth(1)
            }
            else -> { // "PAYDAY" (1st & 15th)
                val first = now.withDayOfMonth(1).withHour(safeHour).withMinute(0).withSecond(0).withNano(0)
                val fifteenth = now.withDayOfMonth(15).withHour(safeHour).withMinute(0).withSecond(0).withNano(0)
                val nextFirst = now.plusMonths(1).withDayOfMonth(1).withHour(safeHour).withMinute(0).withSecond(0).withNano(0)
                when {
                    first.isAfter(now.plusMinutes(1)) -> first
                    fifteenth.isAfter(now.plusMinutes(1)) -> fifteenth
                    else -> nextFirst
                }
            }
        }
        return nextDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    fun scheduleOrCancel(
        context: Context,
        enabled: Boolean,
        frequency: String,
        hourOfDay: Int,
    ): Long? {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, SetAsideReminderReceiver::class.java).apply {
            action = ACTION_FIRE_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (!enabled) {
            alarmManager.cancel(pi)
            return null
        }
        ensureChannel(context)
        val triggerAt = computeNextTriggerMillis(frequency, hourOfDay)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        return triggerAt
    }

    suspend fun postSetAsideNotification(
        context: Context,
        isTest: Boolean = false,
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val dao = HomeKeyDatabase.getInstance(context).dao()
        val settings = dao.getAllSettings().associate { it.key to it.value }
        val privacyBlur = settings["privacyBlurEnabled"] == "true"
        val diamondOnly = settings["diamondOnlyMode"] != "false"
        val mode = settings["setAsideAmountMode"] ?: "AUTO"
        val customAmt = settings["setAsideCustomAmount"]?.toDoubleOrNull() ?: 500.0

        val accounts = dao.getAllFinancialAccounts()
        val bills = dao.getAllRecurringBills()
        val scope = HomeBuyerPowerTools.evaluateDiamondScope(accounts, diamondOnly)
        val safePlan = HomeKeyPowerPlusEngine.computeSafeHouseTransfer(
            eligibleDiamondAccounts = scope.eligibleAccounts,
            recurringBills = bills,
        )

        val recommendedAmount = if (mode == "CUSTOM" && customAmt > 0.0) {
            customAmt
        } else {
            safePlan.safeToTransferToHouseToday.takeIf { it > 0.0 }
                ?: (dao.getHouseGoal()?.plannedMonthlyContribution?.div(2.0)?.takeIf { it > 0.0 } ?: customAmt)
        }

        val title = when {
            privacyBlur -> if (isTest) "Test: Time for your Home Goal set-aside" else "Time for your Home Goal set-aside"
            recommendedAmount > 0.0 -> {
                val prefix = if (isTest) "Test · " else ""
                "${prefix}Set aside ${MoneyFormat.wholeDollars(recommendedAmount)} for your home"
            }
            else -> "Check your Home Goal set-aside"
        }

        val body = when {
            privacyBlur -> "Tap to review your checking cushion and log a transfer."
            safePlan.diamondCheckingAvailable > 0.0 ->
                "Checking has ${MoneyFormat.wholeDollars(safePlan.diamondCheckingAvailable)} (${MoneyFormat.wholeDollars(safePlan.upcomingBillsBeforeNextPayday)} reserved for upcoming bills)."
            else -> "Tap to open HomeKey and log a transfer toward your down payment."
        }

        val openIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("com.geist.homekey://quick/HOUSE_DEPOSIT"),
            context,
            MainActivity::class.java,
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            REQUEST_CODE + 1,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val setAsideAction = NotificationCompat.Action.Builder(
            0,
            "Set Aside Now",
            contentPi,
        ).build()

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .addAction(setAsideAction)
            .extend(NotificationCompat.WearableExtender().addAction(setAsideAction))
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notif)
            true
        }.getOrDefault(false)
    }
}

class SetAsideReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action.orEmpty()
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = HomeKeyDatabase.getInstance(context).dao()
                val settings = dao.getAllSettings().associate { it.key to it.value }
                val enabled = settings["setAsideAlertEnabled"] == "true"
                val freq = settings["setAsideFrequency"] ?: "PAYDAY"
                val hour = settings["setAsideHour"]?.toIntOrNull() ?: 9

                if (action == SetAsideReminderScheduler.ACTION_FIRE_REMINDER && enabled) {
                    SetAsideReminderScheduler.postSetAsideNotification(context, isTest = false)
                }
                if (enabled) {
                    SetAsideReminderScheduler.scheduleOrCancel(context, true, freq, hour)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
