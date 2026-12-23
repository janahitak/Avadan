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
        focusRing = Color(0xFFFFD84D),
        cardBorder = Color(0xFF3E4C5E),
        buttonBorder = Color(0xFF7DD3FC),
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
    primary = Color(0xFF0E5A7A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6EEF8),
    onPrimaryContainer = Color(0xFF073144),
    secondary = Color(0xFF2B6CB0),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE1EEFA),
    onSecondaryContainer = Color(0xFF103457),
    background = Color(0xFFF6F8FA),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFEDF2F7),
    onSurfaceVariant = Color(0xFF374151),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE8EEF5),
    surfaceContainerHighest = Color(0xFFE2E8F0),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFB91C1C),
    onError = Color(0xFFFFFFFF)
)

// 2. Modern Standard Dark Theme (balanced & comfortable for general users)
private val StandardDarkScheme = darkColorScheme(
    primary = Color(0xFF0F5C7E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF163A4D),
    onPrimaryContainer = Color(0xFFE0F4FF),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF062533),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFE2E8F0),
    background = Color(0xFF0F141B),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF161D27),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1F2937),
    onSurfaceVariant = Color(0xFFCBD5E1),
    surfaceContainerLowest = Color(0xFF0B0F14),
    surfaceContainerLow = Color(0xFF131922),
    surfaceContainer = Color(0xFF1A222E),
    surfaceContainerHigh = Color(0xFF222C3B),
    surfaceContainerHighest = Color(0xFF2A3648),
    outline = Color(0xFF475569),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A)
)

// 3. Accessibility Dark Low-Glare (WCAG 2.2 AAA: deep dark primary buttons + crisp white text >= 9:1, zero glare)
private val AccessibilityDarkScheme = darkColorScheme(
    primary = Color(0xFF0A4D68),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF0D3B50),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFF1B4D3E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF232931),
    onSecondaryContainer = Color(0xFFF8FAFC),
    background = Color(0xFF121212),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF1B1F24),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF242A32),
    onSurfaceVariant = Color(0xFFE2E8F0),
    surfaceContainerLowest = Color(0xFF0E1013),
    surfaceContainerLow = Color(0xFF171A1F),
    surfaceContainer = Color(0xFF1E232A),
    surfaceContainerHigh = Color(0xFF262D36),
    surfaceContainerHighest = Color(0xFF2F3742),
    outline = Color(0xFF7DD3FC),
    error = Color(0xFF991B1B),
    onError = Color(0xFFFFFFFF)
)

// 4. Accessibility AMOLED High-Contrast (Pure black + deep dark bordered buttons + pure white text >= 11:1)
private val AccessibilityAmoledScheme = darkColorScheme(
    primary = Color(0xFF083D56),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF0B2C3D),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFF154534),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF171A1F),
    onSecondaryContainer = Color(0xFFFFFFFF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF0C0E12),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF161A20),
    onSurfaceVariant = Color(0xFFF1F5F9),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0A0C0F),
    surfaceContainer = Color(0xFF111419),
    surfaceContainerHigh = Color(0xFF191E26),
    surfaceContainerHighest = Color(0xFF222833),
    outline = Color(0xFFE2E8F0),
    error = Color(0xFF991B1B),
    onError = Color(0xFFFFFFFF)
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
            focusRing = Color(0xFF0E5A7A),
            cardBorder = Color(0xFFD1D9E6),
            buttonBorder = Color(0xFF0E5A7A),
            success = Color(0xFF15803D),
            warning = Color(0xFFB45309),
            danger = Color(0xFFB91C1C),
            isDark = false,
            isAccessibilityTheme = false
        )
        AppThemeMode.DARK -> AvadanExtraColors(
            focusRing = Color(0xFF38BDF8),
            cardBorder = Color(0xFF2D3A4B),
            buttonBorder = Color(0xFF38BDF8),
            success = Color(0xFF4ADE80),
            warning = Color(0xFFFBBF24),
            danger = Color(0xFFF87171),
            isDark = true,
            isAccessibilityTheme = false
        )
        AppThemeMode.ACCESSIBILITY_DARK -> AvadanExtraColors(
            focusRing = Color(0xFFFFD84D),
            cardBorder = Color(0xFF4B5C70),
            buttonBorder = Color(0xFF7DD3FC),
            success = Color(0xFF69F0AE),
            warning = Color(0xFFFFD84D),
            danger = Color(0xFFFF8A80),
            isDark = true,
            isAccessibilityTheme = true
        )
        AppThemeMode.ACCESSIBILITY_AMOLED -> AvadanExtraColors(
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
            focusRing = Color(0xFF38BDF8),
            cardBorder = Color(0xFF2D3A4B),
            buttonBorder = Color(0xFF38BDF8),
            success = Color(0xFF4ADE80),
            warning = Color(0xFFFBBF24),
            danger = Color(0xFFF87171),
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
