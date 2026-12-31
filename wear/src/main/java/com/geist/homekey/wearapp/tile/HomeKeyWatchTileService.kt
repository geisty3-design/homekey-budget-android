package com.geist.homekey.wearapp.tile

import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.DimensionBuilders.wrap
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.LayoutElementBuilders.Box
import androidx.wear.protolayout.LayoutElementBuilders.Column
import androidx.wear.protolayout.LayoutElementBuilders.FontStyle
import androidx.wear.protolayout.LayoutElementBuilders.Layout
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.LayoutElementBuilders.Row
import androidx.wear.protolayout.LayoutElementBuilders.Spacer
import androidx.wear.protolayout.LayoutElementBuilders.Text
import androidx.wear.protolayout.ModifiersBuilders.Background
import androidx.wear.protolayout.ModifiersBuilders.Clickable
import androidx.wear.protolayout.ModifiersBuilders.Corner
import androidx.wear.protolayout.ModifiersBuilders.Modifiers
import androidx.wear.protolayout.ModifiersBuilders.Padding
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders.Timeline
import androidx.wear.protolayout.TimelineBuilders.TimelineEntry
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders.Tile
import androidx.wear.tiles.TileService
import com.geist.homekey.wearapp.WatchDiamondSnapshot
import com.geist.homekey.wearapp.WatchMainActivity
import com.geist.homekey.wearapp.WatchStoreAndClient
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlin.math.roundToInt

class HomeKeyWatchTileService : TileService() {

    private val resourcesVersion = "homekey_tile_v540"

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<Tile> {
        WatchStoreAndClient.ensureLoaded(applicationContext)
        val snap = WatchStoreAndClient.snapshot.value
        val root = buildTileLayout(snap)

        val tile = Tile.Builder()
            .setResourcesVersion(resourcesVersion)
            .setFreshnessIntervalMillis(120_000L)
            .setTileTimeline(
                Timeline.Builder()
                    .addTimelineEntry(
                        TimelineEntry.Builder()
                            .setLayout(Layout.Builder().setRoot(root).build())
                            .build()
                    )
                    .build()
            )
            .build()

        return Futures.immediateFuture(tile)
    }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest,
    ): ListenableFuture<ResourceBuilders.Resources> {
        return Futures.immediateFuture(
            ResourceBuilders.Resources.Builder()
                .setVersion(resourcesVersion)
                .build()
        )
    }

    private fun launchAppClickable(id: String, quickAction: String = ""): Clickable {
        val actBuilder = ActionBuilders.AndroidActivity.Builder()
            .setPackageName(packageName)
            .setClassName(WatchMainActivity::class.java.name)
        if (quickAction.isNotBlank()) {
            actBuilder.addKeyToExtraMapping(
                "quickTileAction",
                ActionBuilders.AndroidStringExtra.Builder().setValue(quickAction).build(),
            )
        }
        return Clickable.Builder()
            .setId(id)
            .setOnClick(
                ActionBuilders.LaunchAction.Builder()
                    .setAndroidActivity(actBuilder.build())
                    .build()
            )
            .build()
    }

    private fun buildTileLayout(snap: WatchDiamondSnapshot): LayoutElement {
        val gold = 0xFFE9BC62.toInt()
        val darkInk = 0xFF071913.toInt()
        val forestCard = 0xFF132C21.toInt()
        val slateCard = 0xFF1D2B24.toInt()
        val emerald = 0xFF52B788.toInt()
        val coral = 0xFFF87171.toInt()
        val white = 0xFFF4F7F5.toInt()
        val muted = 0xFFA6B8AE.toInt()

        val homePct = snap.homeProgressPct.roundToInt().coerceIn(0, 100)
        val effChecking = if (snap.hasSyncedOnce) snap.trueAvailableChecking else snap.checkingBalance
        val topCapsuleText = if (snap.noSpendStreakDays >= 2) {
            "HOMEKEY · ${snap.noSpendStreakDays}d STREAK"
        } else {
            "HOMEKEY · DIAMOND"
        }
        val checkingLabel = "CHK ${WatchDiamondSnapshot.fmtWhole(effChecking)} · 30d ${WatchDiamondSnapshot.fmtWhole(snap.lowestBalance30d)}"
        val hasThreeAcct = snap.threeAcctBillsDollars > 0.0 || snap.threeAcctFunLeftDollars > 0.0 || snap.threeAcctSaveDebtDollars > 0.0
        val pulseLine = if (hasThreeAcct) {
            "Fun ${WatchDiamondSnapshot.fmtWhole(snap.threeAcctFunLeftDollars)} · Bills ${WatchDiamondSnapshot.fmtWhole(snap.threeAcctBillsDollars)} · Home $homePct%"
        } else {
            "7d ${WatchDiamondSnapshot.fmtWhole(snap.sevenDaySpent)} · ${WatchDiamondSnapshot.fmtWhole(snap.leftToSpendPerDay)}/d · Home $homePct%"
        }
        val billLine = if (snap.nextBillLabel.isNotBlank()) {
            "Next: ${snap.nextBillLabel.take(24)}"
        } else {
            "Tap to sync Pixel"
        }
        val lowIsTight = snap.hasSyncedOnce && snap.lowestBalance30d < 250.0

        return Box.Builder()
            .setModifiers(
                Modifiers.Builder()
                    .setBackground(Background.Builder().setColor(argb(0xFF000000.toInt())).build())
                    .setPadding(
                        Padding.Builder()
                            .setStart(dp(14f))
                            .setEnd(dp(14f))
                            .setTop(dp(15f))
                            .setBottom(dp(15f))
                            .build()
                    )
                    .build()
            )
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
            .addContent(
                Column.Builder()
                    .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                    .addContent(
                        Box.Builder()
                            .setModifiers(
                                Modifiers.Builder()
                                    .setClickable(launchAppClickable("open_top"))
                                    .setBackground(
                                        Background.Builder()
                                            .setColor(argb(forestCard))
                                            .setCorner(Corner.Builder().setRadius(dp(99f)).build())
                                            .build()
                                    )
                                    .setPadding(
                                        Padding.Builder()
                                            .setStart(dp(10f))
                                            .setEnd(dp(10f))
                                            .setTop(dp(3f))
                                            .setBottom(dp(3f))
                                            .build()
                                    )
                                    .build()
                            )
                            .addContent(
                                Text.Builder()
                                    .setText(topCapsuleText)
                                    .setFontStyle(
                                        FontStyle.Builder()
                                            .setSize(sp(10f))
                                            .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                            .setColor(argb(gold))
                                            .build()
                                    )
                                    .build()
                            )
                            .build()
                    )
                    .addContent(Spacer.Builder().setHeight(dp(6f)).build())
                    .addContent(
                        Box.Builder()
                            .setModifiers(
                                Modifiers.Builder()
                                    .setClickable(launchAppClickable("open_card"))
                                    .setBackground(
                                        Background.Builder()
                                            .setColor(argb(forestCard))
                                            .setCorner(Corner.Builder().setRadius(dp(18f)).build())
                                            .build()
                                    )
                                    .setPadding(
                                        Padding.Builder()
                                            .setStart(dp(12f))
                                            .setEnd(dp(12f))
                                            .setTop(dp(8f))
                                            .setBottom(dp(8f))
                                            .build()
                                    )
                                    .build()
                            )
                            .addContent(
                                Column.Builder()
                                    .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                                    .addContent(
                                        Text.Builder()
                                            .setText(checkingLabel)
                                            .setMaxLines(1)
                                            .setFontStyle(
                                                FontStyle.Builder()
                                                    .setSize(sp(13.5f))
                                                    .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                                    .setColor(argb(if (lowIsTight) coral else white))
                                                    .build()
                                            )
                                            .build()
                                    )
                                    .addContent(Spacer.Builder().setHeight(dp(2f)).build())
                                    .addContent(
                                        Text.Builder()
                                            .setText(pulseLine)
                                            .setMaxLines(1)
                                            .setFontStyle(
                                                FontStyle.Builder()
                                                    .setSize(sp(10.5f))
                                                    .setColor(argb(if (snap.leftToSpendPerDay >= 0) emerald else muted))
                                                    .build()
                                            )
                                            .build()
                                    )
                                    .addContent(Spacer.Builder().setHeight(dp(2f)).build())
                                    .addContent(
                                        Text.Builder()
                                            .setText(billLine)
                                            .setMaxLines(1)
                                            .setFontStyle(
                                                FontStyle.Builder()
                                                    .setSize(sp(10f))
                                                    .setColor(argb(gold))
                                                    .build()
                                            )
                                            .build()
                                    )
                                    .build()
                            )
                            .build()
                    )
                    .addContent(Spacer.Builder().setHeight(dp(6f)).build())
                    .addContent(
                        Row.Builder()
                            .setWidth(wrap())
                            .addContent(
                                Box.Builder()
                                    .setModifiers(
                                        Modifiers.Builder()
                                            .setClickable(launchAppClickable("tile_spend_check", "open_spend_check"))
                                            .setBackground(
                                                Background.Builder()
                                                    .setColor(argb(slateCard))
                                                    .setCorner(Corner.Builder().setRadius(dp(99f)).build())
                                                    .build()
                                            )
                                            .setPadding(
                                                Padding.Builder()
                                                    .setStart(dp(10f))
                                                    .setEnd(dp(10f))
                                                    .setTop(dp(5f))
                                                    .setBottom(dp(5f))
                                                    .build()
                                            )
                                            .build()
                                    )
                                    .addContent(
                                        Text.Builder()
                                            .setText("Can I Buy?")
                                            .setFontStyle(
                                                FontStyle.Builder()
                                                    .setSize(sp(10.5f))
                                                    .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                                    .setColor(argb(white))
                                                    .build()
                                            )
                                            .build()
                                    )
                                    .build()
                            )
                            .addContent(Spacer.Builder().setWidth(dp(6f)).build())
                            .addContent(
                                Box.Builder()
                                    .setModifiers(
                                        Modifiers.Builder()
                                            .setClickable(launchAppClickable("tile_set_aside", "quick_set_aside"))
                                            .setBackground(
                                                Background.Builder()
                                                    .setColor(argb(gold))
                                                    .setCorner(Corner.Builder().setRadius(dp(99f)).build())
                                                    .build()
                                            )
                                            .setPadding(
                                                Padding.Builder()
                                                    .setStart(dp(10f))
                                                    .setEnd(dp(10f))
                                                    .setTop(dp(5f))
                                                    .setBottom(dp(5f))
                                                    .build()
                                            )
                                            .build()
                                    )
                                    .addContent(
                                        Text.Builder()
                                            .setText("+$100 Home")
                                            .setFontStyle(
                                                FontStyle.Builder()
                                                    .setSize(sp(10.5f))
                                                    .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                                    .setColor(argb(darkInk))
                                                    .build()
                                            )
                                            .build()
                                    )
                                    .build()
                            )
                            .build()
                    )
                    .build()
            )
            .build()
    }
}
