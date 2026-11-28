package com.tw.browser.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val TwLightColorScheme = lightColorScheme(
    primary = TwBlueLight,
    onPrimary = Color.White,
    primaryContainer = TwBlueContainerLight,
    onPrimaryContainer = TwOnBlueContainerLight,
    secondary = Color(0xFF5F6368),
    onSecondary = Color.White,
    secondaryContainer = TwSurfaceContainerHighLight,
    onSecondaryContainer = TwOnSurfaceLight,
    background = TwSurfaceLight,
    onBackground = TwOnSurfaceLight,
    surface = TwSurfaceLight,
    onSurface = TwOnSurfaceLight,
    surfaceVariant = TwSurfaceVariantLight,
    onSurfaceVariant = TwOnSurfaceVariantLight,
    surfaceContainerLow = TwSurfaceContainerLight,
    surfaceContainer = TwSurfaceVariantLight,
    surfaceContainerHigh = TwSurfaceContainerHighLight,
    outline = TwOutlineLight,
    outlineVariant = Color(0xFFE8EAED),
    error = Color(0xFFB3261E),
)

private val TwDarkColorScheme = darkColorScheme(
    primary = TwBlueDark,
    onPrimary = Color(0xFF062E6F),
    primaryContainer = TwBlueContainerDark,
    onPrimaryContainer = TwOnBlueContainerDark,
    secondary = Color(0xFF9AA0A6),
    onSecondary = Color(0xFF202124),
    secondaryContainer = TwSurfaceContainerHighDark,
    onSecondaryContainer = TwOnSurfaceDark,
    background = TwSurfaceDark,
    onBackground = TwOnSurfaceDark,
    surface = TwSurfaceDark,
    onSurface = TwOnSurfaceDark,
    surfaceVariant = TwSurfaceVariantDark,
    onSurfaceVariant = TwOnSurfaceVariantDark,
    surfaceContainerLow = TwSurfaceContainerDark,
    surfaceContainer = TwSurfaceVariantDark,
    surfaceContainerHigh = TwSurfaceContainerHighDark,
    outline = TwOutlineDark,
    outlineVariant = Color(0xFF3C4043),
    error = Color(0xFFF2B8B5),
)

// Warm Sand Material You palette matching the reference TW layouts
private val WarmSandLightColorScheme = lightColorScheme(
    primary = Color(0xFF8C4A22),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBC7),
    onPrimaryContainer = Color(0xFF331200),
    secondary = Color(0xFF745848),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3E4CE),
    onSecondaryContainer = Color(0xFF2B170A),
    background = Color(0xFFFBF6EE),
    onBackground = Color(0xFF221A14),
    surface = Color(0xFFFCF8F2),
    onSurface = Color(0xFF221A14),
    surfaceVariant = Color(0xFFEEE2CE),
    onSurfaceVariant = Color(0xFF51443A),
    surfaceContainerLow = Color(0xFFFAF3E8),
    surfaceContainer = Color(0xFFF3E6CE),
    surfaceContainerHigh = Color(0xFFEDE0C8),
    outline = Color(0xFF847469),
    outlineVariant = Color(0xFFD8C8B2),
    error = Color(0xFFBA1A1A),
)

private val WarmSandDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFB68D),
    onPrimary = Color(0xFF532200),
    primaryContainer = Color(0xFF703410),
    onPrimaryContainer = Color(0xFFFFDBC7),
    secondary = Color(0xFFE3C0AC),
    onSecondary = Color(0xFF422B1D),
    background = Color(0xFF1A1410),
    onBackground = Color(0xFFF0E4D8),
    surface = Color(0xFF1F1914),
    onSurface = Color(0xFFF0E4D8),
    surfaceVariant = Color(0xFF362C25),
    onSurfaceVariant = Color(0xFFD4C4B7),
    surfaceContainerLow = Color(0xFF261F1A),
    surfaceContainer = Color(0xFF2B231D),
    surfaceContainerHigh = Color(0xFF362D26),
    outline = Color(0xFF9E8E81),
    outlineVariant = Color(0xFF4E4239),
    error = Color(0xFFFFB4AB),
)

private val EmeraldLightColorScheme = lightColorScheme(
    primary = Color(0xFF146C2E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC4EED0),
    onPrimaryContainer = Color(0xFF072711),
    background = Color(0xFFF7FBF7),
    onBackground = Color(0xFF191C19),
    surface = Color(0xFFFCFFFC),
    onSurface = Color(0xFF191C19),
    surfaceVariant = Color(0xFFE6F0E7),
    onSurfaceVariant = Color(0xFF414942),
    surfaceContainerLow = Color(0xFFF1F7F2),
    surfaceContainer = Color(0xFFE9F2EA),
    surfaceContainerHigh = Color(0xFFDFEBE0),
    outlineVariant = Color(0xFFC8D6C9),
)

private val RoseLightColorScheme = lightColorScheme(
    primary = Color(0xFFA8325F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9E3),
    onPrimaryContainer = Color(0xFF3E001D),
    background = Color(0xFFFFF8F9),
    onBackground = Color(0xFF22191C),
    surface = Color(0xFFFFFBFC),
    onSurface = Color(0xFF22191C),
    surfaceVariant = Color(0xFFF5E3E8),
    onSurfaceVariant = Color(0xFF524347),
    surfaceContainerLow = Color(0xFFFCF0F3),
    surfaceContainer = Color(0xFFF6E7EB),
    surfaceContainerHigh = Color(0xFFEFDCE1),
    outlineVariant = Color(0xFFDDC6CC),
)

private val TwIncognitoColorScheme = darkColorScheme(
    primary = IncognitoAccent,
    onPrimary = Color(0xFF202124),
    primaryContainer = Color(0xFF3C4043),
    onPrimaryContainer = IncognitoOnSurface,
    secondary = IncognitoSecondary,
    onSecondary = IncognitoBackground,
    secondaryContainer = IncognitoOmnibox,
    onSecondaryContainer = IncognitoOnSurface,
    background = IncognitoBackground,
    onBackground = IncognitoOnSurface,
    surface = IncognitoToolbar,
    onSurface = IncognitoOnSurface,
    surfaceVariant = IncognitoOmnibox,
    onSurfaceVariant = IncognitoSecondary,
    surfaceContainerLow = IncognitoCard,
    surfaceContainer = IncognitoOmnibox,
    surfaceContainerHigh = Color(0xFF3C4043),
    outline = Color(0xFF5F6368),
    outlineVariant = Color(0xFF3C4043),
    error = Color(0xFFF28B82),
)

enum class ThemeMode(val label: String) {
    SYSTEM("System default"),
    LIGHT("Light"),
    DARK("Dark"),
}

enum class TwAccentTheme(val label: String) {
    DYNAMIC("Material You (Dynamic wallpaper)"),
    WARM_SAND("Warm Sand (Material You)"),
    TW_BLUE("TW Blue"),
    EMERALD("Emerald Green"),
    ROSE("Rose Quartz"),
}

@Composable
fun TwBrowserTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentTheme: TwAccentTheme = TwAccentTheme.DYNAMIC,
    isIncognito: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val useDark = when {
        isIncognito -> true
        themeMode == ThemeMode.DARK -> true
        themeMode == ThemeMode.LIGHT -> false
        else -> systemDark
    }

    val colorScheme = when {
        isIncognito -> TwIncognitoColorScheme
        accentTheme == TwAccentTheme.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        accentTheme == TwAccentTheme.WARM_SAND -> {
            if (useDark) WarmSandDarkColorScheme else WarmSandLightColorScheme
        }
        accentTheme == TwAccentTheme.EMERALD && !useDark -> EmeraldLightColorScheme
        accentTheme == TwAccentTheme.ROSE && !useDark -> RoseLightColorScheme
        useDark -> TwDarkColorScheme
        else -> TwLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}
