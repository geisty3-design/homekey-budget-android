package com.geist.homekey.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Clean, zero-photo modern fintech hero surface (replaces stock-photo headers
 * everywhere in the app with a sleek deep midnight-indigo gradient card).
 */
@Composable
fun PhotoHeroCard(
    @DrawableRes imageRes: Int = 0,
    contentDescription: String = "",
    modifier: Modifier = Modifier,
    scrimTopAlpha: Float = 0.42f,
    scrimBottomAlpha: Float = 0.90f,
    content: @Composable BoxScope.() -> Unit,
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
        border = BorderStroke(1.dp, Color(0xFF1E293B)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0F172A),
                            Color(0xFF172554),
                        )
                    )
                ),
        ) {
            content()
        }
    }
}

@Composable
fun DataSourcePill(
    isLiveLinked: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (isLiveLinked) Color(0xFF10B981).copy(alpha = 0.16f) else Color(0xFF3B82F6).copy(alpha = 0.16f),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier,
    ) {
        Text(
            text = if (isLiveLinked) "● Live Bank Sync" else "Connect Bank",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp,
            ),
            color = if (isLiveLinked) Color(0xFF10B981) else Color(0xFF60A5FA),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}
