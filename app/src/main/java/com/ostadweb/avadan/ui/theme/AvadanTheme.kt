package com.ostadweb.avadan.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.ostadweb.avadan.R
import com.ostadweb.avadan.data.A11ySettings
import com.ostadweb.avadan.data.AppThemeMode

data class AvadanExtraColors(
    val primaryButtonContainer: Color,
    val primaryButtonContent: Color,
    val secondaryButtonContainer: Color,
    val secondaryButtonContent: Color,
    val inputContainer: Color,
    val accentBorder: Color,
    val focusRing: Color,
    val cardBorder: Color,
    val buttonBorder: Color,
    val primaryLink: Color,
    val bannerWarningContainer: Color,
    val bannerWarningBorder: Color,
    val bannerWarningContent: Color,
    val aiButtonContainer: Color,
    val aiButtonBorder: Color,
    val aiButtonContent: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val isDark: Boolean,
    val isAccessibilityTheme: Boolean
)

val LocalAvadanColors = staticCompositionLocalOf {
    AvadanExtraColors(
        primaryButtonContainer = Color(0xFF4338CA),
        primaryButtonContent = Color(0xFFFFFFFF),
        secondaryButtonContainer = Color(0xFF171D2B),
        secondaryButtonContent = Color(0xFFE8EBF5),
        inputContainer = Color(0xFF0E1119),
        accentBorder = Color(0xFF7C5CFF),
        focusRing = Color(0xFFFFD84D),
        cardBorder = Color(0xFF2A3248),
        buttonBorder = Color(0xFF6366F1),
        primaryLink = Color(0xFF9A80FF),
        bannerWarningContainer = Color(0x1FF59E0B),
        bannerWarningBorder = Color(0x66F59E0B),
        bannerWarningContent = Color(0xFFFCD34D),
        aiButtonContainer = Color(0x337C3AED),
        aiButtonBorder = Color(0x887C3AED),
        aiButtonContent = Color(0xFFC4B5FD),
        success = Color(0xFF69F0AE),
        warning = Color(0xFFFCD34D),
        danger = Color(0xFFFF8A80),
        isDark = true,
        isAccessibilityTheme = true
    )
}

// 100% offline bundled Vazirmatn-UI font family (zero dependency on Play Services / internet)
val VazirmatnFamily: FontFamily = FontFamily(
    Font(resId = R.font.vazirmatn_regular, weight = FontWeight.Normal),
    Font(resId = R.font.vazirmatn_medium, weight = FontWeight.Medium),
    Font(resId = R.font.vazirmatn_bold, weight = FontWeight.Bold)
)

// 1. Modern Standard Light Theme (for general users)
private val StandardLightScheme = lightColorScheme(
    primary = Color(0xFF4338CA),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Color(0xFF4F46E5),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEEF2FF),
    onSecondaryContainer = Color(0xFF1E1B4B),
    background = Color(0xFFF6F7FB),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFEDEFF7),
    onSurfaceVariant = Color(0xFF374151),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF1F5F9),
    surfaceContainerHighest = Color(0xFFE2E8F0),
    outline = Color(0xFF64748B),
    error = Color(0xFFB91C1C),
    onError = Color(0xFFFFFFFF)
)

// 2. Modern Standard Dark Theme — aligned with live tools.skillvid.com/voice/
//    (--bg: #070810, --bg-soft: #0E1119, --card: #101520, --card-2: #171D2B, --text: #E8EBF5, --text-dim: #98A3BA)
private val StandardDarkScheme = darkColorScheme(
    primary = Color(0xFFA5B4FC),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF2A245E),
    onPrimaryContainer = Color(0xFFE8EBF5),
    secondary = Color(0xFFC4B5FD),
    onSecondary = Color(0xFF2E1065),
    secondaryContainer = Color(0xFF171D2B),
    onSecondaryContainer = Color(0xFFE8EBF5),
    background = Color(0xFF070810),
    onBackground = Color(0xFFE8EBF5),
    surface = Color(0xFF101520),
    onSurface = Color(0xFFE8EBF5),
    surfaceVariant = Color(0xFF171D2B),
    onSurfaceVariant = Color(0xFF98A3BA),
    surfaceContainerLowest = Color(0xFF0E1119),
    surfaceContainerLow = Color(0xFF0B0E17),
    surfaceContainer = Color(0xFF101520),
    surfaceContainerHigh = Color(0xFF171D2B),
    surfaceContainerHighest = Color(0xFF1E2538),
    outline = Color(0xFF2A3248),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A)
)

// 3. Accessibility Dark Low-Glare (WCAG 2.2 AAA + tools.skillvid.com/voice/ obsidian palette:
//    --bg #070810, --card #101520, --bg-soft #0E1119, deep indigo #4338CA primary buttons with #FFFFFF >= 7.9:1,
//    bright primary #A5B4FC for labels/icons, zero glare)
private val AccessibilityDarkScheme = darkColorScheme(
    primary = Color(0xFFA5B4FC),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF26225E),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFC4B5FD),
    onSecondary = Color(0xFF1E1B4B),
    secondaryContainer = Color(0xFF171D2B),
    onSecondaryContainer = Color(0xFFFFFFFF),
    background = Color(0xFF070810),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF101520),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF171D2B),
    onSurfaceVariant = Color(0xFFCBD5E1),
    surfaceContainerLowest = Color(0xFF0E1119),
    surfaceContainerLow = Color(0xFF0B0E17),
    surfaceContainer = Color(0xFF101520),
    surfaceContainerHigh = Color(0xFF171D2B),
    surfaceContainerHighest = Color(0xFF20283D),
    outline = Color(0xFF7C5CFF),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF2B0000)
)

// 4. Accessibility AMOLED High-Contrast (Pure black + deep indigo bordered buttons + pure white text >= 9.9:1)
private val AccessibilityAmoledScheme = darkColorScheme(
    primary = Color(0xFFC7D2FE),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF231F5C),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFDDD6FE),
    onSecondary = Color(0xFF1E1B4B),
    secondaryContainer = Color(0xFF121622),
    onSecondaryContainer = Color(0xFFFFFFFF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF090C14),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF121726),
    onSurfaceVariant = Color(0xFFF1F5F9),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF070910),
    surfaceContainer = Color(0xFF0C101B),
    surfaceContainerHigh = Color(0xFF141A29),
    surfaceContainerHighest = Color(0xFF1D2438),
    outline = Color(0xFFE2E8F0),
    error = Color(0xFFFF9E9E),
    onError = Color(0xFF2B0000)
)

@Composable
fun AvadanTheme(
    settings: A11ySettings,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveMode = when (settings.themeMode) {
        AppThemeMode.SYSTEM -> if (systemDark) AppThemeMode.DARK else AppThemeMode.LIGHT
        else -> settings.themeMode
    }

    val colorScheme = when (effectiveMode) {
        AppThemeMode.LIGHT -> StandardLightScheme
        AppThemeMode.DARK -> StandardDarkScheme
        AppThemeMode.ACCESSIBILITY_DARK -> AccessibilityDarkScheme
        AppThemeMode.ACCESSIBILITY_AMOLED -> AccessibilityAmoledScheme
        AppThemeMode.SYSTEM -> if (systemDark) StandardDarkScheme else StandardLightScheme
    }

    val extraColors = when (effectiveMode) {
        AppThemeMode.LIGHT -> AvadanExtraColors(
            primaryButtonContainer = Color(0xFF5B5CE6),
            primaryButtonContent = Color(0xFFFFFFFF),
            secondaryButtonContainer = Color(0xFFF8FAFC),
            secondaryButtonContent = Color(0xFF111827),
            inputContainer = Color(0xFFF8FAFC),
            accentBorder = Color(0xFF5B5CE6),
            focusRing = Color(0xFF4338CA),
            cardBorder = Color(0xFFD1D5DB),
            buttonBorder = Color(0xFFCBD5E1),
            primaryLink = Color(0xFF4F46E5),
            bannerWarningContainer = Color(0xFFFEF3C7),
            bannerWarningBorder = Color(0xFFD97706),
            bannerWarningContent = Color(0xFF92400E),
            aiButtonContainer = Color(0xFFEDE9FE),
            aiButtonBorder = Color(0xFF7C3AED),
            aiButtonContent = Color(0xFF4C1D95),
            success = Color(0xFF15803D),
            warning = Color(0xFFB45309),
            danger = Color(0xFFB91C1C),
            isDark = false,
            isAccessibilityTheme = false
        )
        AppThemeMode.DARK -> AvadanExtraColors(
            primaryButtonContainer = Color(0xFF5B5CE6),
            primaryButtonContent = Color(0xFFFFFFFF),
            secondaryButtonContainer = Color(0xFF171D2B),
            secondaryButtonContent = Color(0xFFE8EBF5),
            inputContainer = Color(0xFF0E1119),
            accentBorder = Color(0xFF7C5CFF),
            focusRing = Color(0xFF9A80FF),
            cardBorder = Color(0xFF23293A),
            buttonBorder = Color(0xFF2D354B),
            primaryLink = Color(0xFF9A80FF),
            bannerWarningContainer = Color(0x1FF59E0B),
            bannerWarningBorder = Color(0x66F59E0B),
            bannerWarningContent = Color(0xFFFCD34D),
            aiButtonContainer = Color(0x337C3AED),
            aiButtonBorder = Color(0x887C3AED),
            aiButtonContent = Color(0xFFC4B5FD),
            success = Color(0xFF4ADE80),
            warning = Color(0xFFFCD34D),
            danger = Color(0xFFF87171),
            isDark = true,
            isAccessibilityTheme = false
        )
        AppThemeMode.ACCESSIBILITY_DARK -> AvadanExtraColors(
            primaryButtonContainer = Color(0xFF4338CA),
            primaryButtonContent = Color(0xFFFFFFFF),
            secondaryButtonContainer = Color(0xFF171D2B),
            secondaryButtonContent = Color(0xFFFFFFFF),
            inputContainer = Color(0xFF0E1119),
            accentBorder = Color(0xFF7C5CFF),
            focusRing = Color(0xFFFFD84D),
            cardBorder = Color(0xFF343D5A),
            buttonBorder = Color(0xFF7C5CFF),
            primaryLink = Color(0xFFA78BFA),
            bannerWarningContainer = Color(0x26F59E0B),
            bannerWarningBorder = Color(0x99F59E0B),
            bannerWarningContent = Color(0xFFFDE68A),
            aiButtonContainer = Color(0x3B7C3AED),
            aiButtonBorder = Color(0xAA8B5CF6),
            aiButtonContent = Color(0xFFDDD6FE),
            success = Color(0xFF69F0AE),
            warning = Color(0xFFFFD84D),
            danger = Color(0xFFFF8A80),
            isDark = true,
            isAccessibilityTheme = true
        )
        AppThemeMode.ACCESSIBILITY_AMOLED -> AvadanExtraColors(
            primaryButtonContainer = Color(0xFF3730A3),
            primaryButtonContent = Color(0xFFFFFFFF),
            secondaryButtonContainer = Color(0xFF121726),
            secondaryButtonContent = Color(0xFFFFFFFF),
            inputContainer = Color(0xFF080A12),
            accentBorder = Color(0xFFA5B4FC),
            focusRing = Color(0xFFFFEE33),
            cardBorder = Color(0xFFCBD5E1),
            buttonBorder = Color(0xFFFFFFFF),
            primaryLink = Color(0xFFC4B5FD),
            bannerWarningContainer = Color(0x26F59E0B),
            bannerWarningBorder = Color(0xFFFFEE33),
            bannerWarningContent = Color(0xFFFFEE33),
            aiButtonContainer = Color(0x405B21B6),
            aiButtonBorder = Color(0xFFC4B5FD),
            aiButtonContent = Color(0xFFFFFFFF),
            success = Color(0xFF76FF03),
            warning = Color(0xFFFFEE33),
            danger = Color(0xFFFF9E9E),
            isDark = true,
            isAccessibilityTheme = true
        )
        AppThemeMode.SYSTEM -> AvadanExtraColors(
            primaryButtonContainer = Color(0xFF5B5CE6),
            primaryButtonContent = Color(0xFFFFFFFF),
            secondaryButtonContainer = if (systemDark) Color(0xFF171D2B) else Color(0xFFF8FAFC),
            secondaryButtonContent = if (systemDark) Color(0xFFE8EBF5) else Color(0xFF111827),
            inputContainer = if (systemDark) Color(0xFF0E1119) else Color(0xFFF8FAFC),
            accentBorder = if (systemDark) Color(0xFF7C5CFF) else Color(0xFF5B5CE6),
            focusRing = if (systemDark) Color(0xFF9A80FF) else Color(0xFF4338CA),
            cardBorder = if (systemDark) Color(0xFF23293A) else Color(0xFFD1D5DB),
            buttonBorder = if (systemDark) Color(0xFF2D354B) else Color(0xFFCBD5E1),
            primaryLink = if (systemDark) Color(0xFF9A80FF) else Color(0xFF4F46E5),
            bannerWarningContainer = if (systemDark) Color(0x1FF59E0B) else Color(0xFFFEF3C7),
            bannerWarningBorder = if (systemDark) Color(0x66F59E0B) else Color(0xFFD97706),
            bannerWarningContent = if (systemDark) Color(0xFFFCD34D) else Color(0xFF92400E),
            aiButtonContainer = if (systemDark) Color(0x337C3AED) else Color(0xFFEDE9FE),
            aiButtonBorder = if (systemDark) Color(0x887C3AED) else Color(0xFF7C3AED),
            aiButtonContent = if (systemDark) Color(0xFFC4B5FD) else Color(0xFF4C1D95),
            success = if (systemDark) Color(0xFF4ADE80) else Color(0xFF15803D),
            warning = if (systemDark) Color(0xFFFCD34D) else Color(0xFFB45309),
            danger = if (systemDark) Color(0xFFF87171) else Color(0xFFB91C1C),
            isDark = systemDark,
            isAccessibilityTheme = false
        )
    }

    val isA11y = extraColors.isAccessibilityTheme
    val lineMult = if (settings.extraLineSpacing) 1.95f else 1.6f
    val baseBodySize = if (isA11y) 17f else 15.5f
    val baseLabelSize = if (isA11y) 16.5f else 15f

    val typography = Typography(
        headlineMedium = TextStyle(
            fontFamily = VazirmatnFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            lineHeight = (22f * lineMult).sp
        ),
        titleLarge = TextStyle(
            fontFamily = VazirmatnFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = (20f * lineMult).sp
        ),
        titleMedium = TextStyle(
            fontFamily = VazirmatnFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.5.sp,
            lineHeight = (17.5f * lineMult).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = VazirmatnFamily,
            fontWeight = FontWeight.Normal,
            fontSize = baseBodySize.sp,
            lineHeight = (baseBodySize * lineMult).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = VazirmatnFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (baseBodySize - 1f).sp,
            lineHeight = ((baseBodySize - 1f) * lineMult).sp
        ),
        labelLarge = TextStyle(
            fontFamily = VazirmatnFamily,
            fontWeight = FontWeight.Bold,
            fontSize = baseLabelSize.sp,
            lineHeight = (baseLabelSize * 1.4f).sp
        ),
        labelMedium = TextStyle(
            fontFamily = VazirmatnFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.5.sp,
            lineHeight = 19.sp
        )
    )

    val baseDensity = LocalDensity.current
    val combinedFontScale = (baseDensity.fontScale * settings.fontScale).coerceIn(1.0f, 2.2f)

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalAvadanColors provides extraColors,
        LocalDensity provides Density(density = baseDensity.density, fontScale = combinedFontScale)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
