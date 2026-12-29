package com.josegarcia.appgym

import androidx.compose.ui.graphics.Color
import com.josegarcia.appgym.ui.theme.SpotterThemeMode
import com.josegarcia.appgym.ui.theme.normalizeThemeMode
import com.josegarcia.appgym.ui.theme.resolveIsDarkTheme
import com.josegarcia.appgym.util.RoutineColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineColorAndThemeTest {

    @Test
    fun resolveComposeColor_distinguishesDarkAndLightPalette() {
        assertEquals(Color(0xFF3B82F6), RoutineColor.resolveComposeColor(RoutineColor.VIVID_BLUE, isDark = true))
        assertEquals(Color(0xFF2563EB), RoutineColor.resolveComposeColor(RoutineColor.VIVID_BLUE, isDark = false))
        assertEquals(Color(0xFF3B82F6), RoutineColor.resolveComposeColor(RoutineColor.PRIMARY_ACCENT, isDark = true))
        assertEquals(Color(0xFF2563EB), RoutineColor.resolveComposeColor(RoutineColor.PRIMARY_ACCENT, isDark = false))

        assertEquals(Color(0xFFEF4444), RoutineColor.resolveComposeColor(RoutineColor.VIVID_RED, isDark = true))
        assertEquals(Color(0xFFDC2626), RoutineColor.resolveComposeColor(RoutineColor.VIVID_RED, isDark = false))
        assertEquals(Color(0xFFEF4444), RoutineColor.resolveComposeColor(RoutineColor.SECONDARY_ACCENT, isDark = true))
        assertEquals(Color(0xFFDC2626), RoutineColor.resolveComposeColor(RoutineColor.SECONDARY_ACCENT, isDark = false))

        assertEquals(Color(0xFF22C55E), RoutineColor.resolveComposeColor(RoutineColor.VIVID_GREEN, isDark = true))
        assertEquals(Color(0xFF16A34A), RoutineColor.resolveComposeColor(RoutineColor.VIVID_GREEN, isDark = false))

        assertEquals(Color(0xFFF59E0B), RoutineColor.resolveComposeColor(RoutineColor.VIVID_GOLD, isDark = true))
        assertEquals(Color(0xFFD97706), RoutineColor.resolveComposeColor(RoutineColor.VIVID_GOLD, isDark = false))

        assertEquals(Color(0xFFA855F7), RoutineColor.resolveComposeColor(RoutineColor.VIVID_PURPLE, isDark = true))
        assertEquals(Color(0xFF9333EA), RoutineColor.resolveComposeColor(RoutineColor.VIVID_PURPLE, isDark = false))

        assertEquals(Color(0xFF06B6D4), RoutineColor.resolveComposeColor(RoutineColor.VIVID_CYAN, isDark = true))
        assertEquals(Color(0xFF0891B2), RoutineColor.resolveComposeColor(RoutineColor.VIVID_CYAN, isDark = false))

        assertEquals(Color(0xFFEAB308), RoutineColor.resolveComposeColor(RoutineColor.VIVID_YELLOW, isDark = true))
        assertEquals(Color(0xFFCA8A04), RoutineColor.resolveComposeColor(RoutineColor.VIVID_YELLOW, isDark = false))
    }

    @Test
    fun resolveComposeColor_fallsBackToBlueForNullOrUnknownKey() {
        assertEquals(Color(0xFF3B82F6), RoutineColor.resolveComposeColor(null, isDark = true))
        assertEquals(Color(0xFF2563EB), RoutineColor.resolveComposeColor(null, isDark = false))
        assertEquals(Color(0xFF3B82F6), RoutineColor.resolveComposeColor("unknown_key", isDark = true))
        assertEquals(Color(0xFF2563EB), RoutineColor.resolveComposeColor("unknown_key", isDark = false))
    }

    @Test
    fun allColorKeys_containsSevenExpectedKeys() {
        assertEquals(
            listOf(
                RoutineColor.VIVID_BLUE,
                RoutineColor.VIVID_RED,
                RoutineColor.VIVID_GREEN,
                RoutineColor.VIVID_GOLD,
                RoutineColor.VIVID_PURPLE,
                RoutineColor.VIVID_CYAN,
                RoutineColor.VIVID_YELLOW
            ),
            RoutineColor.allColorKeys
        )
    }

    @Test
    fun normalizeThemeMode_mapsLegacyAmoled100ToDark() {
        assertEquals(SpotterThemeMode.DARK, normalizeThemeMode(100))
        assertEquals(SpotterThemeMode.DARK, normalizeThemeMode(SpotterThemeMode.DARK))
        assertEquals(SpotterThemeMode.LIGHT, normalizeThemeMode(SpotterThemeMode.LIGHT))
        assertEquals(SpotterThemeMode.SYSTEM, normalizeThemeMode(SpotterThemeMode.SYSTEM))
    }

    @Test
    fun resolveIsDarkTheme_handlesLightDarkSystemAndLegacyAmoled() {
        assertFalse(resolveIsDarkTheme(SpotterThemeMode.LIGHT, systemDark = true))
        assertFalse(resolveIsDarkTheme(SpotterThemeMode.LIGHT, systemDark = false))
        assertTrue(resolveIsDarkTheme(SpotterThemeMode.DARK, systemDark = true))
        assertTrue(resolveIsDarkTheme(SpotterThemeMode.DARK, systemDark = false))
        assertTrue(resolveIsDarkTheme(100, systemDark = false))
        assertTrue(resolveIsDarkTheme(100, systemDark = true))
        assertTrue(resolveIsDarkTheme(SpotterThemeMode.SYSTEM, systemDark = true))
        assertFalse(resolveIsDarkTheme(SpotterThemeMode.SYSTEM, systemDark = false))
    }
}
