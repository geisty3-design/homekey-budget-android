package com.geist.homekey.wearapp.complication

import android.app.PendingIntent
import android.content.Intent
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.geist.homekey.wearapp.WatchDiamondSnapshot
import com.geist.homekey.wearapp.WatchMainActivity
import com.geist.homekey.wearapp.WatchStoreAndClient
import kotlin.math.roundToInt

class HomeKeyWatchComplicationService : SuspendingComplicationDataSourceService() {

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return buildComplication(
            type = type,
            shortText = "$48/d",
            title = "HomeKey",
            longText = "Checking $1,289 · Home 22%",
            progressPct = 22f,
            tapIntent = null,
        )
    }

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        WatchStoreAndClient.ensureLoaded(applicationContext)
        val snap = WatchStoreAndClient.snapshot.value
        val pct = snap.homeProgressPct.toFloat().coerceIn(0f, 100f)

        val shortText = if (snap.hasSyncedOnce) {
            "${WatchDiamondSnapshot.fmtWhole(snap.leftToSpendPerDay)}/d"
        } else {
            "Sync"
        }
        val title = if (snap.hasSyncedOnce) {
            WatchDiamondSnapshot.fmtWhole(snap.checkingBalance)
        } else {
            "HomeKey"
        }
        val longText = if (snap.hasSyncedOnce) {
            "Chk ${WatchDiamondSnapshot.fmtWhole(snap.checkingBalance)} · Home ${pct.roundToInt()}%"
        } else {
            "Tap to sync HomeKey"
        }

        val openIntent = Intent(applicationContext, WatchMainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPi = PendingIntent.getActivity(
            applicationContext,
            9619,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return buildComplication(
            type = request.complicationType,
            shortText = shortText,
            title = title,
            longText = longText,
            progressPct = pct,
            tapIntent = tapPi,
        )
    }

    private fun buildComplication(
        type: ComplicationType,
        shortText: String,
        title: String,
        longText: String,
        progressPct: Float,
        tapIntent: PendingIntent?,
    ): ComplicationData? {
        val desc = PlainComplicationText.Builder(longText).build()
        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(
                text = PlainComplicationText.Builder(shortText).build(),
                contentDescription = desc,
            )
                .setTitle(PlainComplicationText.Builder(title).build())
                .setTapAction(tapIntent)
                .build()

            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
                text = PlainComplicationText.Builder(longText).build(),
                contentDescription = desc,
            )
                .setTitle(PlainComplicationText.Builder("HomeKey").build())
                .setTapAction(tapIntent)
                .build()

            ComplicationType.RANGED_VALUE -> RangedValueComplicationData.Builder(
                value = progressPct.coerceIn(0f, 100f),
                min = 0f,
                max = 100f,
                contentDescription = desc,
            )
                .setText(PlainComplicationText.Builder("${progressPct.roundToInt()}%").build())
                .setTitle(PlainComplicationText.Builder("Home").build())
                .setTapAction(tapIntent)
                .build()

            else -> null
        }
    }
}

class HomeKeyCheckingComplicationService : SuspendingComplicationDataSourceService() {

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return buildCheckingComplication(
            type = type,
            shortText = "$1,289",
            title = "Low $940",
            longText = "Chk $1,289 · 30d Low $940 (Jan 4)",
            tapIntent = null,
        )
    }

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        WatchStoreAndClient.ensureLoaded(applicationContext)
        val snap = WatchStoreAndClient.snapshot.value

        val shortText = if (snap.hasSyncedOnce) {
            WatchDiamondSnapshot.fmtWhole(snap.checkingBalance)
        } else {
            "Sync"
        }
        val title = if (snap.hasSyncedOnce) {
            "Low ${WatchDiamondSnapshot.fmtWhole(snap.lowestBalance30d)}"
        } else {
            "Checking"
        }
        val longText = if (snap.hasSyncedOnce) {
            "Chk ${WatchDiamondSnapshot.fmtWhole(snap.checkingBalance)} · 30d Low ${WatchDiamondSnapshot.fmtWhole(snap.lowestBalance30d)} (${snap.lowestBalanceDateLabel})"
        } else {
            "Tap to sync Diamond Checking"
        }

        val openIntent = Intent(applicationContext, WatchMainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPi = PendingIntent.getActivity(
            applicationContext,
            9620,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return buildCheckingComplication(
            type = request.complicationType,
            shortText = shortText,
            title = title,
            longText = longText,
            tapIntent = tapPi,
        )
    }

    private fun buildCheckingComplication(
        type: ComplicationType,
        shortText: String,
        title: String,
        longText: String,
        tapIntent: PendingIntent?,
    ): ComplicationData? {
        val desc = PlainComplicationText.Builder(longText).build()
        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(
                text = PlainComplicationText.Builder(shortText).build(),
                contentDescription = desc,
            )
                .setTitle(PlainComplicationText.Builder(title).build())
                .setTapAction(tapIntent)
                .build()

            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
                text = PlainComplicationText.Builder(longText).build(),
                contentDescription = desc,
            )
                .setTitle(PlainComplicationText.Builder("HomeKey Radar").build())
                .setTapAction(tapIntent)
                .build()

            else -> null
        }
    }
}

class HomeKeyStreakAndBillComplicationService : SuspendingComplicationDataSourceService() {

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return buildStreakAndBillComplication(
            type = type,
            shortText = "5d Streak",
            title = "Next Bill",
            longText = "5d No-Spend · Electric $118 due 15th",
            streakDays = 5,
            tapIntent = null,
        )
    }

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        WatchStoreAndClient.ensureLoaded(applicationContext)
        val snap = WatchStoreAndClient.snapshot.value
        val streak = snap.noSpendStreakDays.coerceAtLeast(0)

        val shortText = if (snap.hasSyncedOnce) {
            "${streak}d Streak"
        } else {
            "Sync"
        }
        val compactBillTitle = if (snap.hasSyncedOnce) {
            snap.nextBillLabel
                .removePrefix("Next:")
                .removePrefix("Next ")
                .trim()
                .take(12)
                .ifBlank { "HomeKey" }
        } else {
            "HomeKey"
        }
        val longText = if (snap.hasSyncedOnce) {
            "${streak}d No-Spend · ${snap.nextBillLabel}"
        } else {
            "Tap to sync Streak & Next Bill"
        }

        val openIntent = Intent(applicationContext, WatchMainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPi = PendingIntent.getActivity(
            applicationContext,
            9621,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return buildStreakAndBillComplication(
            type = request.complicationType,
            shortText = shortText,
            title = compactBillTitle,
            longText = longText,
            streakDays = streak,
            tapIntent = tapPi,
        )
    }

    private fun buildStreakAndBillComplication(
        type: ComplicationType,
        shortText: String,
        title: String,
        longText: String,
        streakDays: Int,
        tapIntent: PendingIntent?,
    ): ComplicationData? {
        val desc = PlainComplicationText.Builder(longText).build()
        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(
                text = PlainComplicationText.Builder(shortText).build(),
                contentDescription = desc,
            )
                .setTitle(PlainComplicationText.Builder(title).build())
                .setTapAction(tapIntent)
                .build()

            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
                text = PlainComplicationText.Builder(longText).build(),
                contentDescription = desc,
            )
                .setTitle(PlainComplicationText.Builder("Streak & Bills").build())
                .setTapAction(tapIntent)
                .build()

            ComplicationType.RANGED_VALUE -> RangedValueComplicationData.Builder(
                value = streakDays.toFloat().coerceIn(0f, 14f),
                min = 0f,
                max = 14f,
                contentDescription = desc,
            )
                .setText(PlainComplicationText.Builder("${streakDays}d").build())
                .setTitle(PlainComplicationText.Builder("Streak").build())
                .setTapAction(tapIntent)
                .build()

            else -> null
        }
    }
}


