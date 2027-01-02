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

// ============================================================================
// MODERN AIRY BANKING PALETTE (Copilot / Monarch / Linear Aesthetic)
// Keeps legacy symbol names for 100% compatibility across all tool cards while
// upgrading the entire app to crisp Royal Indigo, Fresh Mint, and Cool Slate.
// ============================================================================

// Deep Midnight & Royal Indigo Accent Ramp (replaces muddy swamp-emerald)
val Emerald950 = Color(0xFF0B1120) // Deep Midnight Navy
val Emerald900 = Color(0xFF111C34) // Midnight Indigo Surface
val Emerald800 = Color(0xFF1E3A8A) // Rich Royal Navy
val Emerald700 = Color(0xFF2563EB) // Vibrant Royal Blue (Primary Action)
val Emerald500 = Color(0xFF10B981) // Fresh Modern Mint (Positive Money / Growth)
val Emerald400 = Color(0xFF34D399) // Luminous OLED Mint
val Emerald100 = Color(0xFFD1FAE5) // Soft Mint Tint

// Secondary Indigo / Violet Accent Ramp (replaces muddy yellow-brass)
val Brass700 = Color(0xFF3730A3)
val Brass600 = Color(0xFF4F46E5) // Crisp Indigo
val Brass500 = Color(0xFF6366F1) // Modern Indigo-Violet
val Brass400 = Color(0xFF93C5FD) // Luminous Sky Highlight on Dark Cards
val Brass100 = Color(0xFFE0E7FF) // Airy Indigo Pill Tint

// Semantic Banking Accents
val RoyalBlue = Color(0xFF2563EB)
val RoyalBlueSoft = Color(0xFFDBEAFE)
val VioletFun = Color(0xFF7C3AED)
val VioletFunSoft = Color(0xFFEDE9FE)
val MintPositive = Color(0xFF10B981)
val MintPositiveSoft = Color(0xFFD1FAE5)
val CoralWarn = Color(0xFFF43F5E) // Clean Modern Rose
val AmberWarn = Color(0xFFF59E0B) // Crisp Warm Amber
val TealAccent = Color(0xFF0EA5E9) // Crisp Sky Blue

// Light Mode — Airy Cloud Canvas + Pure Crisp White Cards
private val CloudCanvasLight = Color(0xFFF5F7FB)
private val PureWhiteCard = Color(0xFFFFFFFF)
private val SoftSlateContainer = Color(0xFFEEF2F8)
private val SoftSlateHigh = Color(0xFFE4E9F2)
private val SlateInkLight = Color(0xFF0F172A)
private val SlateMutedLight = Color(0xFF64748B)
private val HairlineLight = Color(0xFFE2E8F0)

// Dark Mode — Sleek Midnight OLED Slate (Zero Swamp Green)
private val MidnightCanvasDark = Color(0xFF0A0E17)
private val MidnightCardDark = Color(0xFF121826)
private val MidnightContainerDark = Color(0xFF172033)
private val MidnightHighDark = Color(0xFF1E293B)
private val MidnightHighestDark = Color(0xFF28354B)
private val SlateInkDark = Color(0xFFF8FAFC)
private val SlateMutedDark = Color(0xFF94A3B8)
private val HairlineDark = Color(0xFF1F2A3D)

private val LightColors = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = Color.White,
    primaryContainer = RoyalBlueSoft,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Brass600,
    onSecondary = Color.White,
    secondaryContainer = Brass100,
    onSecondaryContainer = Color(0xFF1E1B4B),
    tertiary = MintPositive,
    onTertiary = Color.White,
    tertiaryContainer = MintPositiveSoft,
    onTertiaryContainer = Color(0xFF064E3B),
    background = CloudCanvasLight,
    onBackground = SlateInkLight,
    surface = PureWhiteCard,
    onSurface = SlateInkLight,
    surfaceVariant = SoftSlateContainer,
    onSurfaceVariant = SlateMutedLight,
    surfaceContainerLowest = PureWhiteCard,
    surfaceContainerLow = PureWhiteCard,
    surfaceContainer = SoftSlateContainer,
    surfaceContainerHigh = SoftSlateHigh,
    surfaceContainerHighest = Color(0xFFD9E2EC),
    outline = Color(0xFFCBD5E1),
    outlineVariant = HairlineLight,
    error = CoralWarn,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF08142C),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF818CF8),
    onSecondary = Color(0xFF111827),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = Emerald400,
    onTertiary = Color(0xFF052E16),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = MintPositiveSoft,
    background = MidnightCanvasDark,
    onBackground = SlateInkDark,
    surface = MidnightCardDark,
    onSurface = SlateInkDark,
    surfaceVariant = MidnightHighDark,
    onSurfaceVariant = SlateMutedDark,
    surfaceContainerLowest = Color(0xFF070B12),
    surfaceContainerLow = MidnightCardDark,
    surfaceContainer = MidnightContainerDark,
    surfaceContainerHigh = MidnightHighDark,
    surfaceContainerHighest = MidnightHighestDark,
    outline = Color(0xFF334155),
    outlineVariant = HairlineDark,
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519),
    errorContainer = Color(0xFF881337),
    onErrorContainer = Color(0xFFFFE4E6),
)

// Crisp Modern Fintech Typography with Tabular Numerals ("tnum") Enabled Everywhere
private val HomeKeyTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp,
        fontFeatureSettings = "tnum",
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum",
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp,
        fontFeatureSettings = "tnum",
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.05.sp,
        fontFeatureSettings = "tnum",
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = "tnum",
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = "tnum",
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.45.sp,
        fontFeatureSettings = "tnum",
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.25.sp,
        fontFeatureSettings = "tnum",
    ),
)

private val HomeKeyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val SunlightHighContrastColors = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color.Black,
    secondary = Color(0xFF047857),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color.Black,
    tertiary = Color(0xFF4338CA),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0E7FF),
    onTertiaryContainer = Color.Black,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF0F172A),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    surfaceContainerHighest = Color(0xFFCBD5E1),
    outline = Color(0xFF0F172A),
    outlineVariant = Color(0xFF334155),
    error = Color(0xFFB91C1C),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color.Black,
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = HomeKeyTypography,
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
