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
val DzRoyalBlue = Color(0xFF0E4DA4)
val DzNavyHeader = Color(0xFF093170)
val DzGold = Color(0xFFFACC15)
val DzAmber = Color(0xFFF59E0B)
val DzCrimson = Color(0xFFDC2626)

// Dashboard Card Gradient Pairs
val GradExamPurple = listOf(Color(0xFF6366F1), Color(0xFF4338CA))
val GradLearnBlue = listOf(Color(0xFF2563EB), Color(0xFF0369A1))
val GradSignsGreen = listOf(Color(0xFF16A34A), Color(0xFF059669))
val GradWrongOrange = listOf(Color(0xFFF97316), Color(0xFFEA580C))
val GradFavPink = listOf(Color(0xFFEC4899), Color(0xFFBE185D))
val GradStatsTeal = listOf(Color(0xFF0D9488), Color(0xFF0F766E))
val GradDailyForest = listOf(Color(0xFF15803D), Color(0xFF166534))
val GradAchieveIndigo = listOf(Color(0xFF4F46E5), Color(0xFF3730A3))
val GradGuideNavy = listOf(Color(0xFF1E3A8A), Color(0xFF172554))
val GradSimCyan = listOf(Color(0xFF0284C7), Color(0xFF065F46))

private val LightColorScheme = lightColorScheme(
    primary = DzRoyalBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF0A2E65),
    secondary = DzEmerald,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = Color(0xFFB45309),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = Color(0xFFF2F6FC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE6EEF8),
    onSurfaceVariant = Color(0xFF334155),
    error = DzCrimson,
    onError = Color.White,
    outline = Color(0xFFCBD5E1),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF062047),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = DzEmeraldLight,
    onSecondary = Color(0xFF042F1A),
    secondaryContainer = Color(0xFF065F46),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = DzGold,
    onTertiary = Color(0xFF3B2500),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF131C31),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFFCBD5E1),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    outline = Color(0xFF334155),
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
