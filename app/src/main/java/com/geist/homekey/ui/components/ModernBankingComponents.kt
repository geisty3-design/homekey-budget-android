package com.geist.homekey.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Stars
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.geist.homekey.domain.FlagshipV72Engine
import java.util.Locale

/**
 * Crisp, airy Copilot / Monarch card with pure surface color, 0dp muddy shadow,
 * and a razor-sharp 1dp hairline border.
 */
@Composable
fun AiryBankingCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 18.dp,
    verticalSpacing: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = if (onClick != null) {
            modifier
                .fillMaxWidth()
                .clip(shape)
                .clickable(onClick = onClick)
        } else {
            modifier.fillMaxWidth()
        },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Smooth spring-animated rounded pill progress bar (Copilot / Monarch style).
 */
@Composable
fun SmoothPillProgressBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "pillProgress",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor),
    ) {
        if (animatedProgress > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

/**
 * Sleek single-row segmented control (like Copilot / Monarch / Apple Wallet)
 * replacing multi-row filter chip clutter, with subtle Pixel haptic tick.
 */
@Composable
fun CleanSegmentedBar(
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
        ) {
            options.forEach { (key, label) ->
                val selected = key == selectedKey
                Surface(
                    color = if (selected) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                    shadowElevation = if (selected) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (!selected) performPixelScrubTickHaptic(view)
                            onSelect(key)
                        },
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

data class CategoryVisualStyle(
    val icon: ImageVector,
    val accent: Color,
)

fun resolveCategoryVisual(
    categoryId: String,
    title: String = "",
    type: String = "EXPENSE",
): CategoryVisualStyle {
    if (type.equals("INCOME", ignoreCase = true)) {
        return CategoryVisualStyle(Icons.Outlined.TrendingUp, Color(0xFF10B981))
    }
    if (type.equals("HOUSE_DEPOSIT", ignoreCase = true) || categoryId == "house_fund") {
        return CategoryVisualStyle(Icons.Outlined.HomeWork, Color(0xFF2563EB))
    }
    val lower = "${categoryId.lowercase(Locale.US)} ${title.lowercase(Locale.US)}"
    return when {
        lower.contains("rent") || lower.contains("mortgage") || lower.contains("home") ->
            CategoryVisualStyle(Icons.Outlined.HomeWork, Color(0xFF2563EB))
        lower.contains("grocer") || lower.contains("wegmans") || lower.contains("giant") || lower.contains("aldi") || lower.contains("costco") ->
            CategoryVisualStyle(Icons.Outlined.Storefront, Color(0xFF10B981))
        lower.contains("util") || lower.contains("peco") || lower.contains("ppl") || lower.contains("electric") || lower.contains("fiber") || lower.contains("water") ->
            CategoryVisualStyle(Icons.Outlined.Bolt, Color(0xFF0EA5E9))
        lower.contains("transport") || lower.contains("gas") || lower.contains("wawa") || lower.contains("sheetz") || lower.contains("auto") ->
            CategoryVisualStyle(Icons.Outlined.DirectionsCar, Color(0xFFF59E0B))
        lower.contains("debt") || lower.contains("loan") || lower.contains("card") || lower.contains("visa") ->
            CategoryVisualStyle(Icons.Outlined.CreditCard, Color(0xFFF43F5E))
        lower.contains("shop") || lower.contains("amazon") || lower.contains("target") ->
            CategoryVisualStyle(Icons.Outlined.ShoppingBag, Color(0xFFEC4899))
        lower.contains("sub") || lower.contains("fun") || lower.contains("stream") ->
            CategoryVisualStyle(Icons.Outlined.Stars, Color(0xFF8B5CF6))
        lower.contains("dining") || lower.contains("coffee") || lower.contains("starbucks") || lower.contains("chipotle") ->
            CategoryVisualStyle(Icons.Outlined.Storefront, Color(0xFFF97316))
        else ->
            CategoryVisualStyle(Icons.Outlined.ReceiptLong, Color(0xFF6366F1))
    }
}

/**
 * Colorful circular merchant/category badge (Copilot / Monarch / Rocket Money style)
 * upgraded in Wave 11 (v7.2.0) with recognized PA & national signature brand palettes.
 */
@Composable
fun MerchantCategoryBadge(
    title: String,
    categoryId: String,
    type: String = "EXPENSE",
    size: Dp = 42.dp,
) {
    val visual = resolveCategoryVisual(categoryId = categoryId, title = title, type = type)
    val brand = FlagshipV72Engine.resolveBrandVisualIdentity(
        title = title,
        categoryId = categoryId,
        type = type,
    )
    val effectiveAccent = if (brand.isRecognizedBrand && brand.accentHex != 0L) {
        Color(brand.accentHex)
    } else {
        visual.accent
    }

    if (brand.isRecognizedBrand && type == "EXPENSE") {
        // Signature brand badge: rounded squircle/circle with crisp tinted fill & hairline brand border
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(effectiveAccent.copy(alpha = 0.16f))
                .border(1.dp, effectiveAccent.copy(alpha = 0.35f), CircleShape),
        ) {
            Text(
                text = brand.monogram,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = effectiveAccent,
            )
        }
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(effectiveAccent.copy(alpha = 0.14f)),
        ) {
            if (brand.monogram.length >= 2 && type == "EXPENSE") {
                Text(
                    text = brand.monogram,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = effectiveAccent,
                )
            } else {
                Icon(
                    imageVector = visual.icon,
                    contentDescription = null,
                    tint = effectiveAccent,
                    modifier = Modifier.size(size * 0.50f),
                )
            }
        }
    }
}

@Composable
fun AccountTypeBadge(
    accountType: String,
    size: Dp = 42.dp,
) {
    val (icon, color) = when (accountType) {
        "CHECKING" -> Icons.Outlined.AccountBalanceWallet to Color(0xFF2563EB)
        "HOUSE_HYSA" -> Icons.Outlined.HomeWork to Color(0xFF10B981)
        "EMERGENCY_SAVINGS" -> Icons.Outlined.Savings to Color(0xFF0EA5E9)
        "CREDIT_CARD", "LOAN" -> Icons.Outlined.CreditCard to Color(0xFFF43F5E)
        else -> Icons.Outlined.AccountBalance to Color(0xFF6366F1)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f)),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(size * 0.50f),
        )
    }
}
