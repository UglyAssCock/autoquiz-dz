package com.autoquizdz.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.autoquizdz.app.data.preferences.FontScaleMode
import com.autoquizdz.app.data.preferences.ThemeMode

// Brand Palette inspired by AutoQUIZ DZ Driving Prep Dashboard & Algerian Identity
val DzEmerald = Color(0xFF159947)
val DzEmeraldDark = Color(0xFF0B6E31)
val DzEmeraldLight = Color(0xFF34D399)
val DzRoyalBlue = Color(0xFF1D4ED8)
val DzNavyHeader = Color(0xFF0C1A33)
val DzGold = Color(0xFFFACC15)
val DzAmber = Color(0xFFF59E0B)
val DzCrimson = Color(0xFFDC2626)

// Dashboard Card Gradient Pairs
val GradExamPurple = listOf(Color(0xFF1D4ED8), Color(0xFF0F2A57))
val GradLearnBlue = listOf(Color(0xFF2563EB), Color(0xFF122445))
val GradSignsGreen = listOf(Color(0xFF0E7C66), Color(0xFF0C2E3A))
val GradWrongOrange = listOf(Color(0xFFC2410C), Color(0xFF3A1D12))
val GradFavPink = listOf(Color(0xFFB45309), Color(0xFF2B1F0F))
val GradStatsTeal = listOf(Color(0xFF0E7490), Color(0xFF0C1F33))
val GradDailyForest = listOf(Color(0xFF15803D), Color(0xFF0C2A1E))
val GradAchieveIndigo = listOf(Color(0xFF3B5BDB), Color(0xFF14183F))
val GradGuideNavy = listOf(Color(0xFF1A3260), Color(0xFF081226))
val GradSimCyan = listOf(Color(0xFF0369A1), Color(0xFF081226))

private val LightColorScheme = lightColorScheme(
    primary = DzRoyalBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7FB),
    onPrimaryContainer = Color(0xFF0A2E65),
    secondary = DzEmerald,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = Color(0xFFB45309),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = Color(0xFFF1F4F9),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE5EBF4),
    onSurfaceVariant = Color(0xFF334155),
    error = DzCrimson,
    onError = Color.White,
    outline = Color(0xFFCBD5E1),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF062047),
    primaryContainer = Color(0xFF1A3260),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = DzEmeraldLight,
    onSecondary = Color(0xFF042F1A),
    secondaryContainer = Color(0xFF065F46),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = DzGold,
    onTertiary = Color(0xFF3B2500),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF081226),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0F1E3A),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF16284A),
    onSurfaceVariant = Color(0xFFB4C2D8),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    outline = Color(0xFF2A3F66),
)

private val AutoQuizTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 27.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 23.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    ),
)

@Composable
fun AutoQuizTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    fontScaleMode: FontScaleMode = FontScaleMode.NORMAL,
    content: @Composable () -> Unit,
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme
    val baseDensity = LocalDensity.current
    val adjustedDensity = Density(
        density = baseDensity.density,
        fontScale = baseDensity.fontScale * fontScaleMode.multiplier
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides adjustedDensity,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AutoQuizTypography,
            content = content,
        )
    }
}
