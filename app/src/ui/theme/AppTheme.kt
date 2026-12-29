package com.josegarcia.appgym.ui.theme

import android.app.Activity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

object SpotterThemeMode {
    const val SYSTEM = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
    const val LIGHT = AppCompatDelegate.MODE_NIGHT_NO
    const val DARK = AppCompatDelegate.MODE_NIGHT_YES
}

object SpotterColors {
    val VividBlue = Color(0xFF3B82F6)
    val VividBlueLight = Color(0xFF2563EB)
    val VividRed = Color(0xFFEF4444)
    val VividRedLight = Color(0xFFDC2626)
    val VividGreen = Color(0xFF22C55E)
    val VividGreenLight = Color(0xFF16A34A)
    val VividGold = Color(0xFFF59E0B)
    val VividPurple = Color(0xFFA855F7)
    val VividCyan = Color(0xFF06B6D4)
    val VividYellow = Color(0xFFEAB308)

    val ChartPalette = listOf(
        VividBlue,
        VividRed,
        VividGreen,
        VividGold,
        VividPurple,
        VividCyan
    )
}

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF16A34A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCFCE7),
    onSecondaryContainer = Color(0xFF14532D),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFF4F6F9),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE9EDF2),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLow = Color(0xFFFAFBFC),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE9EDF2),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF3B82F6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF22C55E),
    onSecondary = Color(0xFF052E16),
    secondaryContainer = Color(0xFF14532D),
    onSecondaryContainer = Color(0xFFDCFCE7),
    tertiary = Color(0xFFF59E0B),
    onTertiary = Color.Black,
    error = Color(0xFFEF4444),
    onError = Color.White,
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = Color(0xFF050505),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF121212),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF1E1E20),
    onSurfaceVariant = Color(0xFFB0B0B0),
    surfaceContainerLow = Color(0xFF121212),
    surfaceContainer = Color(0xFF1E1E20),
    surfaceContainerHigh = Color(0xFF2A2A2E),
    outline = Color(0xFF3F3F46),
    outlineVariant = Color(0xFF2C2C2E)
)

val LocalIsDarkTheme = compositionLocalOf { true }

internal fun normalizeThemeMode(themeMode: Int): Int =
    if (themeMode == 100) SpotterThemeMode.DARK else themeMode

internal fun resolveIsDarkTheme(themeMode: Int, systemDark: Boolean): Boolean =
    when (normalizeThemeMode(themeMode)) {
        SpotterThemeMode.LIGHT -> false
        SpotterThemeMode.DARK -> true
        else -> systemDark
    }

@Composable
fun SpotterTheme(
    themeMode: Int = SpotterThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = resolveIsDarkTheme(themeMode, systemDark)
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    LaunchedEffect(isDark) {
        if (!view.isInEditMode) {
            val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(LocalIsDarkTheme provides isDark) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
