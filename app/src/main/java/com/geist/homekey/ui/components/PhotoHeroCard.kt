package com.geist.homekey.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.geist.homekey.ui.theme.Brass400
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald950

/**
 * Editorial photography hero card with an emerald-obsidian scrim so
 * bold financial figures and brass accents remain razor-sharp on OLED.
 */
@Composable
fun PhotoHeroCard(
    @DrawableRes imageRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    scrimTopAlpha: Float = 0.42f,
    scrimBottomAlpha: Float = 0.90f,
    content: @Composable BoxScope.() -> Unit,
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Emerald950),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Emerald950.copy(alpha = scrimTopAlpha),
                                Color(0xFF0A1F17).copy(alpha = (scrimTopAlpha + scrimBottomAlpha) / 2f),
                                Emerald950.copy(alpha = scrimBottomAlpha),
                            )
                        )
                    )
            )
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
        color = if (isLiveLinked) Emerald500.copy(alpha = 0.28f) else Brass400.copy(alpha = 0.22f),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier,
    ) {
        Text(
            text = if (isLiveLinked) "LIVE DIAMOND SYNC" else "SAMPLE PREVIEW · LINK PLAID",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
            ),
            color = if (isLiveLinked) Color(0xFFD8F3E5) else Brass400,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}
