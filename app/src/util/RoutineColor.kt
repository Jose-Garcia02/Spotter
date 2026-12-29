package com.josegarcia.appgym.util

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import com.josegarcia.appgym.R

object RoutineColor {
    const val PRIMARY_ACCENT = "primary_accent"
    const val SECONDARY_ACCENT = "secondary_accent"
    const val VIVID_BLUE = "vivid_blue"
    const val VIVID_RED = "vivid_red"
    const val VIVID_GREEN = "vivid_green"
    const val VIVID_GOLD = "vivid_gold"
    const val VIVID_PURPLE = "vivid_purple"
    const val VIVID_CYAN = "vivid_cyan"
    const val VIVID_YELLOW = "vivid_yellow"

    val allColorKeys: List<String> = listOf(
        VIVID_BLUE,
        VIVID_RED,
        VIVID_GREEN,
        VIVID_GOLD,
        VIVID_PURPLE,
        VIVID_CYAN,
        VIVID_YELLOW
    )

    fun resolveComposeColor(colorKey: String?, isDark: Boolean = true): Color {
        if (colorKey?.startsWith("#") == true) {
            return try {
                Color(AndroidColor.parseColor(colorKey))
            } catch (_: IllegalArgumentException) {
                if (isDark) Color(0xFF3B82F6) else Color(0xFF2563EB)
            }
        }
        return when (colorKey) {
            PRIMARY_ACCENT, VIVID_BLUE -> if (isDark) Color(0xFF3B82F6) else Color(0xFF2563EB)
            SECONDARY_ACCENT, VIVID_RED -> if (isDark) Color(0xFFEF4444) else Color(0xFFDC2626)
            VIVID_GREEN -> if (isDark) Color(0xFF22C55E) else Color(0xFF16A34A)
            VIVID_GOLD -> if (isDark) Color(0xFFF59E0B) else Color(0xFFD97706)
            VIVID_PURPLE -> if (isDark) Color(0xFFA855F7) else Color(0xFF9333EA)
            VIVID_CYAN -> if (isDark) Color(0xFF06B6D4) else Color(0xFF0891B2)
            VIVID_YELLOW -> if (isDark) Color(0xFFEAB308) else Color(0xFFCA8A04)
            else -> if (isDark) Color(0xFF3B82F6) else Color(0xFF2563EB)
        }
    }

    @JvmStatic
    fun resolveColor(context: Context, colorKey: String?): Int {
        if (colorKey?.startsWith("#") == true) {
            return try {
                AndroidColor.parseColor(colorKey)
            } catch (_: IllegalArgumentException) {
                ContextCompat.getColor(context, R.color.primary_accent)
            }
        }

        val resId = when (colorKey) {
            PRIMARY_ACCENT -> R.color.primary_accent
            SECONDARY_ACCENT -> R.color.secondary_accent
            VIVID_BLUE -> R.color.vivid_blue
            VIVID_RED -> R.color.vivid_red
            VIVID_GREEN -> R.color.vivid_green
            VIVID_GOLD -> R.color.vivid_gold
            VIVID_PURPLE -> R.color.vivid_purple
            VIVID_CYAN -> R.color.vivid_cyan
            VIVID_YELLOW -> R.color.vivid_yellow
            else -> R.color.primary_accent
        }
        return ContextCompat.getColor(context, resId)
    }
}
