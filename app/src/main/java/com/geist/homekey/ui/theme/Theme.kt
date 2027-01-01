package com.geist.homekey.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

// Architectural Emerald & Warm Brass Palette for Pixel 10 Pro XL Super Actua OLED
val Emerald950 = Color(0xFF071913)
val Emerald900 = Color(0xFF0D291F)
val Emerald800 = Color(0xFF153D2E)
val Emerald700 = Color(0xFF1E5641)
val Emerald500 = Color(0xFF2E8564)
val Emerald400 = Color(0xFF52B788)
val Emerald100 = Color(0xFFD8F3E5)

val Brass700 = Color(0xFF8C6214)
val Brass600 = Color(0xFFB07D1E)
val Brass500 = Color(0xFFD49B35)
val Brass400 = Color(0xFFE9BC62)
val Brass100 = Color(0xFFFDF2D8)

val CoralWarn = Color(0xFFE05252)
val AmberWarn = Color(0xFFE59A23)
val TealAccent = Color(0xFF2EC4B6)

// Light Surface Hierarchy
private val AlabasterCanvas = Color(0xFFF4F7F5)
private val CardWhite = Color(0xFFFFFFFF)
private val ContainerSage = Color(0xFFEAF0EC)
private val ContainerSageHigh = Color(0xFFDFE8E2)
private val InkLight = Color(0xFF101C17)
private val InkMutedLight = Color(0xFF495C54)
private val OutlineLight = Color(0xFFC4D3CB)

// True OLED Dark Surface Hierarchy for Pixel 10 Pro XL
private val ObsidianCanvas = Color(0xFF090F0D)
private val ObsidianCard = Color(0xFF111A17)
private val ObsidianContainer = Color(0xFF16231F)
private val ObsidianHigh = Color(0xFF1D2E29)
private val ObsidianHighest = Color(0xFF253A33)
private val InkDark = Color(0xFFECF4F0)
private val InkMutedDark = Color(0xFF9BB2A8)
private val OutlineDark = Color(0xFF2B4039)

private val LightColors = lightColorScheme(
    primary = Emerald800,
    onPrimary = Color.White,
    primaryContainer = Emerald100,
    onPrimaryContainer = Emerald950,
    secondary = Brass600,
    onSecondary = Color.White,
    secondaryContainer = Brass100,
    onSecondaryContainer = Emerald950,
    tertiary = Color(0xFF0F766E),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF042F2E),
    background = AlabasterCanvas,
    onBackground = InkLight,
    surface = AlabasterCanvas,
    onSurface = InkLight,
    surfaceVariant = ContainerSageHigh,
    onSurfaceVariant = InkMutedLight,
    surfaceContainerLowest = CardWhite,
    surfaceContainerLow = CardWhite,
    surfaceContainer = ContainerSage,
    surfaceContainerHigh = ContainerSageHigh,
    surfaceContainerHighest = Color(0xFFD5E1DA),
    outline = OutlineLight,
    outlineVariant = OutlineLight.copy(alpha = 0.55f),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

private val DarkColors = darkColorScheme(
    primary = Brass400,
    onPrimary = Emerald950,
    primaryContainer = Emerald700,
    onPrimaryContainer = Emerald100,
    secondary = Emerald400,
    onSecondary = Emerald950,
    secondaryContainer = Color(0xFF1F362C),
    onSecondaryContainer = Emerald100,
    tertiary = Color(0xFF5EEAD4),
    onTertiary = Color(0xFF053531),
    tertiaryContainer = Color(0xFF114E48),
    onTertiaryContainer = Color(0xFFCCFBF1),
    background = ObsidianCanvas,
    onBackground = InkDark,
    surface = ObsidianCanvas,
    onSurface = InkDark,
    surfaceVariant = ObsidianHigh,
    onSurfaceVariant = InkMutedDark,
    surfaceContainerLowest = Color(0xFF060A09),
    surfaceContainerLow = ObsidianCard,
    surfaceContainer = ObsidianContainer,
    surfaceContainerHigh = ObsidianHigh,
    surfaceContainerHighest = ObsidianHighest,
    outline = OutlineDark,
    outlineVariant = OutlineDark.copy(alpha = 0.6f),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

private val HomeKeyTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.8).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.5.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.5.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.15.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp,
        letterSpacing = 0.2.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.25.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.35.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.85.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.45.sp,
    ),
)

private val HomeKeyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private val SunlightHighContrastColors = lightColorScheme(
    primary = Color(0xFF004D32),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8F7DC),
    onPrimaryContainer = Color.Black,
    secondary = Color(0xFF6B4700),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE599),
    onSecondaryContainer = Color.Black,
    tertiary = Color(0xFF004B50),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFB8F3F7),
    onTertiaryContainer = Color.Black,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFEDF2EE),
    onSurfaceVariant = Color(0xFF141E19),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7FAF8),
    surfaceContainer = Color(0xFFEDF2EE),
    surfaceContainerHigh = Color(0xFFE0E8E3),
    surfaceContainerHighest = Color(0xFFD0DCD5),
    outline = Color(0xFF1E2B24),
    outlineVariant = Color(0xFF42544B),
    error = Color(0xFF9E0000),
    onError = Color.White,
    errorContainer = Color(0xFFFFD6D6),
    onErrorContainer = Color.Black,
)

private fun Typography.withTabularNumerals(): Typography = Typography(
    displaySmall = displaySmall.copy(fontFeatureSettings = "tnum"),
    headlineMedium = headlineMedium.copy(fontFeatureSettings = "tnum"),
    titleLarge = titleLarge.copy(fontFeatureSettings = "tnum"),
    titleMedium = titleMedium.copy(fontFeatureSettings = "tnum"),
    titleSmall = titleSmall.copy(fontFeatureSettings = "tnum"),
    bodyLarge = bodyLarge.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Medium),
    bodyMedium = bodyMedium.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Medium),
    bodySmall = bodySmall.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Medium),
    labelLarge = labelLarge.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
    labelMedium = labelMedium.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
    labelSmall = labelSmall.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold),
)

@Composable
fun HomeKeyTheme(
    themeMode: String = "system",
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val isSunlight = themeMode == "sunlight"
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light", "sunlight" -> false
        else -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val colorScheme = when {
        isSunlight -> SunlightHighContrastColors
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    val activeTypography = if (isSunlight) HomeKeyTypography.withTabularNumerals() else HomeKeyTypography

    MaterialTheme(
        colorScheme = colorScheme,
        typography = activeTypography,
        shapes = HomeKeyShapes,
        content = content,
    )
}

object MoneyFormat {
    fun wholeDollars(amount: Double): String {
        val fmt = NumberFormat.getCurrencyInstance(Locale.US).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
        return fmt.format(amount)
    }

    fun exactCents(amount: Double): String {
        val fmt = NumberFormat.getCurrencyInstance(Locale.US).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 2
        }
        return fmt.format(amount)
    }

    fun dollars(amount: Double): String = exactCents(amount)

    fun dollarsAndCents(amount: Double): String = exactCents(amount)

    fun maskableWhole(amount: Double, blur: Boolean): String =
        if (blur) "••••••" else wholeDollars(amount)

    fun maskableCents(amount: Double, blur: Boolean): String =
        if (blur) "••••••" else exactCents(amount)

    fun compact(amount: Double): String {
        val sign = if (amount < 0) "-" else ""
        val absVal = abs(amount)
        return when {
            absVal >= 1_000_000.0 -> String.format(Locale.US, "%s$%.2fM", sign, absVal / 1_000_000.0)
            absVal >= 1_000.0 -> String.format(Locale.US, "%s$%.1fk", sign, absVal / 1_000.0)
            else -> wholeDollars(amount)
        }
    }
}
