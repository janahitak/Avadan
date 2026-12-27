package com.ostadweb.avadan.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.ostadweb.avadan.R
import com.ostadweb.avadan.data.A11ySettings
import com.ostadweb.avadan.data.AppThemeMode

data class AvadanExtraColors(
    val focusRing: Color,
    val cardBorder: Color,
    val success: Color,
    val warning: Color,
    val danger: Color
)

val LocalAvadanColors = staticCompositionLocalOf {
    AvadanExtraColors(
        focusRing = Color(0xFFFFD84D),
        cardBorder = Color(0xFF556070),
        success = Color(0xFF66F2A6),
        warning = Color(0xFFFFD84D),
        danger = Color(0xFFFF8A80)
    )
}

private val googleFontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

private val vazirmatnFont = GoogleFont("Vazirmatn")

val VazirmatnFamily: FontFamily = FontFamily(
    Font(googleFont = vazirmatnFont, fontProvider = googleFontProvider, weight = FontWeight.Normal),
    Font(googleFont = vazirmatnFont, fontProvider = googleFontProvider, weight = FontWeight.Medium),
    Font(googleFont = vazirmatnFont, fontProvider = googleFontProvider, weight = FontWeight.Bold)
)

// WCAG 2.2 AAA (>= 7:1 contrast) color palettes
private val DarkLowGlareScheme = darkColorScheme(
    primary = Color(0xFF66D9FF),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF004B66),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFFFD84D),
    onSecondary = Color(0xFF000000),
    background = Color(0xFF121212),
    onBackground = Color(0xFFF5F7FA),
    surface = Color(0xFF1E1E1E),
    onSurface = Color(0xFFF5F7FA),
    surfaceVariant = Color(0xFF2B2B2B),
    onSurfaceVariant = Color(0xFFE0E6ED),
    outline = Color(0xFF8A96A8),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF000000)
)

private val AmoledBlackScheme = darkColorScheme(
    primary = Color(0xFF7CE8FF),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF003B4D),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFFFEE33),
    onSecondary = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF0D0D0D),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = Color(0xFFF2F2F2),
    outline = Color(0xFFB8C2CC),
    error = Color(0xFFFF9E9E),
    onError = Color(0xFF000000)
)

private val YellowOnBlackScheme = darkColorScheme(
    primary = Color(0xFFFFEE33),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF332E00),
    onPrimaryContainer = Color(0xFFFFEE33),
    secondary = Color(0xFFFFFFFF),
    onSecondary = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFEE33),
    surface = Color(0xFF111100),
    onSurface = Color(0xFFFFEE33),
    surfaceVariant = Color(0xFF1F1D00),
    onSurfaceVariant = Color(0xFFFFF580),
    outline = Color(0xFFFFEE33),
    error = Color(0xFFFF9E80),
    onError = Color(0xFF000000)
)

@Composable
fun AvadanTheme(
    settings: A11ySettings,
    content: @Composable () -> Unit
) {
    val colorScheme = when (settings.themeMode) {
        AppThemeMode.DARK_LOW_GLARE -> DarkLowGlareScheme
        AppThemeMode.AMOLED_BLACK -> AmoledBlackScheme
        AppThemeMode.YELLOW_ON_BLACK -> YellowOnBlackScheme
    }

    val extraColors = when (settings.themeMode) {
        AppThemeMode.DARK_LOW_GLARE -> AvadanExtraColors(
            focusRing = Color(0xFFFFD84D),
            cardBorder = Color(0xFF5A6577),
            success = Color(0xFF69F0AE),
            warning = Color(0xFFFFD84D),
            danger = Color(0xFFFF8A80)
        )
        AppThemeMode.AMOLED_BLACK -> AvadanExtraColors(
            focusRing = Color(0xFFFFEE33),
            cardBorder = Color(0xFFFFFFFF),
            success = Color(0xFF76FF03),
            warning = Color(0xFFFFEE33),
            danger = Color(0xFFFF9E9E)
        )
        AppThemeMode.YELLOW_ON_BLACK -> AvadanExtraColors(
            focusRing = Color(0xFFFFFFFF),
            cardBorder = Color(0xFFFFEE33),
            success = Color(0xFFCCFF90),
            warning = Color(0xFFFFFFFF),
            danger = Color(0xFFFF9E80)
        )
    }

    val lineMult = if (settings.extraLineSpacing) 2.0f else 1.65f
    val typography = Typography(
        headlineMedium = TextStyle(
            fontFamily = VazirmatnFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = (24f * lineMult).sp
        ),
        titleLarge = TextStyle(
            fontFamily = VazirmatnFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
            lineHeight = (21f * lineMult).sp
        ),
        titleMedium = TextStyle(
            fontFamily = VazirmatnFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            lineHeight = (19f * lineMult).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = VazirmatnFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 18.sp,
            lineHeight = (18f * lineMult).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = VazirmatnFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 18.sp,
            lineHeight = (18f * lineMult).sp
        ),
        labelLarge = TextStyle(
            fontFamily = VazirmatnFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = (18f * 1.45f).sp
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
