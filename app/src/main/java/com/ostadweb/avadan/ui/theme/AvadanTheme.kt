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
    val accentBorder: Color,
    val focusRing: Color,
    val cardBorder: Color,
    val buttonBorder: Color,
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
        secondaryButtonContainer = Color(0xFF1D2133),
        secondaryButtonContent = Color(0xFFF8FAFC),
        accentBorder = Color(0xFF818CF8),
        focusRing = Color(0xFFFFD84D),
        cardBorder = Color(0xFF343B58),
        buttonBorder = Color(0xFF6366F1),
        success = Color(0xFF69F0AE),
        warning = Color(0xFFFFD84D),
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
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE8ECF7),
    surfaceContainerHighest = Color(0xFFE2E8F0),
    outline = Color(0xFF64748B),
    error = Color(0xFFB91C1C),
    onError = Color(0xFFFFFFFF)
)

// 2. Modern Standard Dark Theme (Midnight Indigo-Slate + Vibrant Indigo-Violet accents)
private val StandardDarkScheme = darkColorScheme(
    primary = Color(0xFFA5B4FC),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF312E81),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFFC4B5FD),
    onSecondary = Color(0xFF2E1065),
    secondaryContainer = Color(0xFF23273D),
    onSecondaryContainer = Color(0xFFF8FAFC),
    background = Color(0xFF0D0F18),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF141724),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1D2133),
    onSurfaceVariant = Color(0xFFCBD5E1),
    surfaceContainerLowest = Color(0xFF090B12),
    surfaceContainerLow = Color(0xFF111420),
    surfaceContainer = Color(0xFF161926),
    surfaceContainerHigh = Color(0xFF1D2133),
    surfaceContainerHighest = Color(0xFF252A40),
    outline = Color(0xFF3B4261),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A)
)

// 3. Accessibility Dark Low-Glare (WCAG 2.2 AAA: deep midnight indigo-slate + deep indigo #4338CA buttons
//    with pure white text >= 8.9:1, crisp bright labels/borders >= 9.5:1, zero glare)
private val AccessibilityDarkScheme = darkColorScheme(
    primary = Color(0xFFA5B4FC),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF2E2A6E),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFC4B5FD),
    onSecondary = Color(0xFF1E1B4B),
    secondaryContainer = Color(0xFF22273D),
    onSecondaryContainer = Color(0xFFF8FAFC),
    background = Color(0xFF0D0F18),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF141724),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1D2133),
    onSurfaceVariant = Color(0xFFE2E8F0),
    surfaceContainerLowest = Color(0xFF090B12),
    surfaceContainerLow = Color(0xFF111420),
    surfaceContainer = Color(0xFF161926),
    surfaceContainerHigh = Color(0xFF1D2133),
    surfaceContainerHighest = Color(0xFF262B42),
    outline = Color(0xFF818CF8),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF2B0000)
)

// 4. Accessibility AMOLED High-Contrast (Pure black + deep indigo bordered buttons + pure white text >= 11:1)
private val AccessibilityAmoledScheme = darkColorScheme(
    primary = Color(0xFFC7D2FE),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF262262),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFDDD6FE),
    onSecondary = Color(0xFF1E1B4B),
    secondaryContainer = Color(0xFF161926),
    onSecondaryContainer = Color(0xFFFFFFFF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF0A0C12),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF141724),
    onSurfaceVariant = Color(0xFFF1F5F9),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF090B11),
    surfaceContainer = Color(0xFF10131E),
    surfaceContainerHigh = Color(0xFF181C2B),
    surfaceContainerHighest = Color(0xFF21263B),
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
            primaryButtonContainer = Color(0xFF4F46E5),
            primaryButtonContent = Color(0xFFFFFFFF),
            secondaryButtonContainer = Color(0xFFFFFFFF),
            secondaryButtonContent = Color(0xFF111827),
            accentBorder = Color(0xFF4F46E5),
            focusRing = Color(0xFF4338CA),
            cardBorder = Color(0xFFD1D5DB),
            buttonBorder = Color(0xFFCBD5E1),
            success = Color(0xFF15803D),
            warning = Color(0xFFB45309),
            danger = Color(0xFFB91C1C),
            isDark = false,
            isAccessibilityTheme = false
        )
        AppThemeMode.DARK -> AvadanExtraColors(
            primaryButtonContainer = Color(0xFF5B5CE6),
            primaryButtonContent = Color(0xFFFFFFFF),
            secondaryButtonContainer = Color(0xFF1D2133),
            secondaryButtonContent = Color(0xFFF8FAFC),
            accentBorder = Color(0xFF6366F1),
            focusRing = Color(0xFF818CF8),
            cardBorder = Color(0xFF2B3048),
            buttonBorder = Color(0xFF3A4160),
            success = Color(0xFF4ADE80),
            warning = Color(0xFFFBBF24),
            danger = Color(0xFFF87171),
            isDark = true,
            isAccessibilityTheme = false
        )
        AppThemeMode.ACCESSIBILITY_DARK -> AvadanExtraColors(
            primaryButtonContainer = Color(0xFF4338CA),
            primaryButtonContent = Color(0xFFFFFFFF),
            secondaryButtonContainer = Color(0xFF1D2133),
            secondaryButtonContent = Color(0xFFFFFFFF),
            accentBorder = Color(0xFF818CF8),
            focusRing = Color(0xFFFFD84D),
            cardBorder = Color(0xFF3C4466),
            buttonBorder = Color(0xFF818CF8),
            success = Color(0xFF69F0AE),
            warning = Color(0xFFFFD84D),
            danger = Color(0xFFFF8A80),
            isDark = true,
            isAccessibilityTheme = true
        )
        AppThemeMode.ACCESSIBILITY_AMOLED -> AvadanExtraColors(
            primaryButtonContainer = Color(0xFF3730A3),
            primaryButtonContent = Color(0xFFFFFFFF),
            secondaryButtonContainer = Color(0xFF141826),
            secondaryButtonContent = Color(0xFFFFFFFF),
            accentBorder = Color(0xFFA5B4FC),
            focusRing = Color(0xFFFFEE33),
            cardBorder = Color(0xFFCBD5E1),
            buttonBorder = Color(0xFFFFFFFF),
            success = Color(0xFF76FF03),
            warning = Color(0xFFFFEE33),
            danger = Color(0xFFFF9E9E),
            isDark = true,
            isAccessibilityTheme = true
        )
        AppThemeMode.SYSTEM -> AvadanExtraColors(
            primaryButtonContainer = if (systemDark) Color(0xFF5B5CE6) else Color(0xFF4F46E5),
            primaryButtonContent = Color(0xFFFFFFFF),
            secondaryButtonContainer = if (systemDark) Color(0xFF1D2133) else Color(0xFFFFFFFF),
            secondaryButtonContent = if (systemDark) Color(0xFFF8FAFC) else Color(0xFF111827),
            accentBorder = if (systemDark) Color(0xFF6366F1) else Color(0xFF4F46E5),
            focusRing = if (systemDark) Color(0xFF818CF8) else Color(0xFF4338CA),
            cardBorder = if (systemDark) Color(0xFF2B3048) else Color(0xFFD1D5DB),
            buttonBorder = if (systemDark) Color(0xFF3A4160) else Color(0xFFCBD5E1),
            success = if (systemDark) Color(0xFF4ADE80) else Color(0xFF15803D),
            warning = if (systemDark) Color(0xFFFBBF24) else Color(0xFFB45309),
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
