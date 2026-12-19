package com.geist.homekey.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.ProjectionPoint
import com.geist.homekey.ui.theme.AmberWarn
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald400
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.MoneyFormat
import com.geist.homekey.ui.theme.TealAccent
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun OnlineSyncStatusPill(
    isOnline: Boolean,
    isSyncing: Boolean,
    pendingOfflineCount: Int,
    onClick: () -> Unit,
) {
    val bgColor = when {
        isSyncing -> Brass500.copy(alpha = 0.18f)
        isOnline && pendingOfflineCount == 0 -> Emerald500.copy(alpha = 0.18f)
        isOnline -> Brass500.copy(alpha = 0.18f)
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val contentColor = when {
        isSyncing -> Brass400
        isOnline && pendingOfflineCount == 0 -> Emerald400
        isOnline -> Brass500
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val icon = when {
        isSyncing -> Icons.Outlined.CloudSync
        isOnline -> Icons.Outlined.CloudDone
        else -> Icons.Outlined.CloudOff
    }
    val label = when {
        isSyncing -> "Syncing..."
        isOnline && pendingOfflineCount > 0 -> "Online · Sync ($pendingOfflineCount)"
        isOnline -> "Online · Synced"
        pendingOfflineCount > 0 -> "Offline · $pendingOfflineCount saved"
        else -> "Offline Ready"
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun HouseProgressRing(
    progressFraction: Float,
    savedDollars: Double,
    goalDollars: Double,
    ringSize: Dp = 176.dp,
) {
    val trackColor = Color.White.copy(alpha = 0.14f)
    val pct = (progressFraction * 100f).roundToInt().coerceIn(0, 100)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(ringSize),
    ) {
        Canvas(modifier = Modifier.size(ringSize)) {
            val strokePx = 15.dp.toPx()
            val inset = strokePx / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)

            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            val sweep = 270f * progressFraction.coerceIn(0f, 1f)
            if (sweep > 0.5f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(Emerald400, Brass400, Emerald400)
                    ),
                    startAngle = 135f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = MoneyFormat.wholeDollars(savedDollars),
                style = MaterialTheme.typography.titleMedium,
                color = Brass400,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "of ${MoneyFormat.compact(goalDollars)}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f),
            )
        }
    }
}

@Composable
fun DualSavingsCurveChart(
    baselineCurve: List<ProjectionPoint>,
    acceleratedCurve: List<ProjectionPoint>,
    targetAmount: Double,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val baselineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
    val accelColor = Emerald400
    val goalLineColor = Brass500

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp),
        ) {
            val maxMonths = max(
                baselineCurve.lastOrNull()?.monthOffset ?: 12,
                acceleratedCurve.lastOrNull()?.monthOffset ?: 12,
            ).coerceAtLeast(6)

            val maxVal = max(
                targetAmount * 1.05,
                max(
                    baselineCurve.maxOfOrNull { it.totalBalance } ?: targetAmount,
                    acceleratedCurve.maxOfOrNull { it.totalBalance } ?: targetAmount,
                )
            ).coerceAtLeast(1.0)

            val padLeft = 8.dp.toPx()
            val padRight = 8.dp.toPx()
            val padTop = 12.dp.toPx()
            val padBottom = 12.dp.toPx()
            val w = (size.width - padLeft - padRight).coerceAtLeast(10f)
            val h = (size.height - padTop - padBottom).coerceAtLeast(10f)

            fun xOf(month: Int): Float = padLeft + (month.toFloat() / maxMonths.toFloat()) * w
            fun yOf(value: Double): Float = padTop + h - ((value / maxVal).toFloat().coerceIn(0f, 1f) * h)

            // Horizontal subtle grid lines
            for (step in 1..3) {
                val gy = padTop + (h * step / 4f)
                drawLine(
                    color = gridColor,
                    start = Offset(padLeft, gy),
                    end = Offset(padLeft + w, gy),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            // Target Cash-to-Close dashed line
            val targetY = yOf(targetAmount)
            drawLine(
                color = goalLineColor,
                start = Offset(padLeft, targetY),
                end = Offset(padLeft + w, targetY),
                strokeWidth = 1.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
            )

            // Baseline curve
            if (baselineCurve.size >= 2) {
                val basePath = Path()
                baselineCurve.forEachIndexed { index, pt ->
                    val px = xOf(pt.monthOffset)
                    val py = yOf(pt.totalBalance)
                    if (index == 0) basePath.moveTo(px, py) else basePath.lineTo(px, py)
                }
                drawPath(
                    path = basePath,
                    color = baselineColor,
                    style = Stroke(
                        width = 2.4.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                    ),
                )
            }

            // Accelerated curve + shaded fill
            if (acceleratedCurve.size >= 2) {
                val linePath = Path()
                val fillPath = Path()
                acceleratedCurve.forEachIndexed { index, pt ->
                    val px = xOf(pt.monthOffset)
                    val py = yOf(pt.totalBalance)
                    if (index == 0) {
                        linePath.moveTo(px, py)
                        fillPath.moveTo(px, padTop + h)
                        fillPath.lineTo(px, py)
                    } else {
                        linePath.lineTo(px, py)
                        fillPath.lineTo(px, py)
                    }
                }
                val lastPt = acceleratedCurve.last()
                fillPath.lineTo(xOf(lastPt.monthOffset), padTop + h)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(accelColor.copy(alpha = 0.28f), accelColor.copy(alpha = 0.02f)),
                        startY = padTop,
                        endY = padTop + h,
                    ),
                )
                drawPath(
                    path = linePath,
                    color = accelColor,
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                )

                drawCircle(
                    color = accelColor,
                    radius = 5.dp.toPx(),
                    center = Offset(xOf(lastPt.monthOffset), yOf(lastPt.totalBalance)),
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            LegendDot(color = Emerald400, label = "Accelerated Path")
            LegendDot(color = MaterialTheme.colorScheme.onSurfaceVariant, label = "Current Plan")
            LegendDot(color = Brass500, label = "Goal (${MoneyFormat.compact(targetAmount)})")
        }
    }
}

@Composable
fun StackedPaymentBar(
    principalInterest: Double,
    propertyTax: Double,
    insurance: Double,
    pmi: Double,
    hoa: Double,
) {
    val total = (principalInterest + propertyTax + insurance + pmi + hoa).coerceAtLeast(1.0)
    val segments = buildList {
        add( Triple("P&I", principalInterest, Emerald500) )
        add( Triple("Tax", propertyTax, Brass500) )
        add( Triple("Ins", insurance, TealAccent) )
        if (pmi > 0.5) add( Triple("PMI", pmi, CoralWarn) )
        if (hoa > 0.5) add( Triple("HOA", hoa, AmberWarn) )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(999.dp)),
        ) {
            for ((_, value, color) in segments) {
                val weight = (value / total).toFloat().coerceAtLeast(0.02f)
                Box(
                    modifier = Modifier
                        .weight(weight)
                        .height(14.dp)
                        .background(color),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            for ((label, value, color) in segments) {
                LegendDot(color = color, label = "$label ${MoneyFormat.wholeDollars(value)}")
            }
        }
    }
}

@Composable
fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
