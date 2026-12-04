package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class AppearanceMode {
    AUTO,
    LIGHT,
    DARK
}

enum class AppColorTheme {
    NEUTRAL,
    GREEN,
    PURPLE,
    PINK,
    CYAN,
    RED
}

@Immutable
data class QalamPalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentGlow: Color,
    val onAccent: Color,
    val divider: Color,
    val coinGold: Color,
    val diamondBlue: Color,
    val freeBadge: Color,
    val lockedSlate: Color,
    val warningAmber: Color,
    val isDark: Boolean
)

val AccentCrimson = Color(0xFFB51224)
val CoinGoldColor = Color(0xFFE5A93B)
val DiamondCyanColor = Color(0xFF38BDF8)

fun paletteFor(theme: AppColorTheme, isDark: Boolean): QalamPalette {
    return when (theme) {
        AppColorTheme.NEUTRAL -> if (isDark) {
            QalamPalette(
                background = Color(0xFF17191D),
                surface = Color(0xFF25282E),
                surfaceElevated = Color(0xFF2E3239),
                textPrimary = Color(0xFFFFFFFF),
                textSecondary = Color(0xFFA6A9B0),
                accent = AccentCrimson,
                accentSoft = Color(0xFF3B1920),
                accentGlow = Color(0x66B51224),
                onAccent = Color(0xFFFFFFFF),
                divider = Color(0xFF343841),
                coinGold = CoinGoldColor,
                diamondBlue = DiamondCyanColor,
                freeBadge = Color(0xFF22C55E),
                lockedSlate = Color(0xFF64748B),
                warningAmber = Color(0xFFF59E0B),
                isDark = true
            )
        } else {
            QalamPalette(
                background = Color(0xFFF5F5F5),
                surface = Color(0xFFFFFFFF),
                surfaceElevated = Color(0xFFECEEF2),
                textPrimary = Color(0xFF17191D),
                textSecondary = Color(0xFF686B72),
                accent = AccentCrimson,
                accentSoft = Color(0xFFFDE8EB),
                accentGlow = Color(0x4DB51224),
                onAccent = Color(0xFFFFFFFF),
                divider = Color(0xFFE2E4E9),
                coinGold = Color(0xFFC88A16),
                diamondBlue = Color(0xFF0284C7),
                freeBadge = Color(0xFF16A34A),
                lockedSlate = Color(0xFF64748B),
                warningAmber = Color(0xFFD97706),
                isDark = false
            )
        }

        AppColorTheme.GREEN -> if (isDark) {
            QalamPalette(
                background = Color(0xFF111815),
                surface = Color(0xFF1B2722),
                surfaceElevated = Color(0xFF24342D),
                textPrimary = Color(0xFFF2FBF6),
                textSecondary = Color(0xFF9AB3A7),
                accent = Color(0xFF1F9D68),
                accentSoft = Color(0xFF153829),
                accentGlow = Color(0x661F9D68),
                onAccent = Color(0xFFFFFFFF),
                divider = Color(0xFF2A3D34),
                coinGold = CoinGoldColor,
                diamondBlue = DiamondCyanColor,
                freeBadge = Color(0xFF34D399),
                lockedSlate = Color(0xFF64748B),
                warningAmber = Color(0xFFF59E0B),
                isDark = true
            )
        } else {
            QalamPalette(
                background = Color(0xFFF1F7F4),
                surface = Color(0xFFFFFFFF),
                surfaceElevated = Color(0xFFE5F1EB),
                textPrimary = Color(0xFF12211A),
                textSecondary = Color(0xFF566E62),
                accent = Color(0xFF157F53),
                accentSoft = Color(0xFFDDF5E9),
                accentGlow = Color(0x4D157F53),
                onAccent = Color(0xFFFFFFFF),
                divider = Color(0xFFD5E5DC),
                coinGold = Color(0xFFC88A16),
                diamondBlue = Color(0xFF0284C7),
                freeBadge = Color(0xFF16A34A),
                lockedSlate = Color(0xFF64748B),
                warningAmber = Color(0xFFD97706),
                isDark = false
            )
        }

        AppColorTheme.PURPLE -> if (isDark) {
            QalamPalette(
                background = Color(0xFF15131E),
                surface = Color(0xFF211E30),
                surfaceElevated = Color(0xFF2C2840),
                textPrimary = Color(0xFFF7F5FF),
                textSecondary = Color(0xFFA7A0C2),
                accent = Color(0xFF8B5CF6),
                accentSoft = Color(0xFF2F214E),
                accentGlow = Color(0x668B5CF6),
                onAccent = Color(0xFFFFFFFF),
                divider = Color(0xFF35304B),
                coinGold = CoinGoldColor,
                diamondBlue = DiamondCyanColor,
                freeBadge = Color(0xFF22C55E),
                lockedSlate = Color(0xFF64748B),
                warningAmber = Color(0xFFF59E0B),
                isDark = true
            )
        } else {
            QalamPalette(
                background = Color(0xFFF5F3FA),
                surface = Color(0xFFFFFFFF),
                surfaceElevated = Color(0xFFECE7F7),
                textPrimary = Color(0xFF1B172B),
                textSecondary = Color(0xFF635D7C),
                accent = Color(0xFF6D3CE2),
                accentSoft = Color(0xFFEBE3FD),
                accentGlow = Color(0x4D6D3CE2),
                onAccent = Color(0xFFFFFFFF),
                divider = Color(0xFFDFDAF0),
                coinGold = Color(0xFFC88A16),
                diamondBlue = Color(0xFF0284C7),
                freeBadge = Color(0xFF16A34A),
                lockedSlate = Color(0xFF64748B),
                warningAmber = Color(0xFFD97706),
                isDark = false
            )
        }

        AppColorTheme.PINK -> if (isDark) {
            QalamPalette(
                background = Color(0xFF1B1318),
                surface = Color(0xFF2A1D25),
                surfaceElevated = Color(0xFF362630),
                textPrimary = Color(0xFFFFF5FA),
                textSecondary = Color(0xFFBEA0B1),
                accent = Color(0xFFE14B82),
                accentSoft = Color(0xFF471C2E),
                accentGlow = Color(0x66E14B82),
                onAccent = Color(0xFFFFFFFF),
                divider = Color(0xFF442F3B),
                coinGold = CoinGoldColor,
                diamondBlue = DiamondCyanColor,
                freeBadge = Color(0xFF22C55E),
                lockedSlate = Color(0xFF64748B),
                warningAmber = Color(0xFFF59E0B),
                isDark = true
            )
        } else {
            QalamPalette(
                background = Color(0xFFFBF3F7),
                surface = Color(0xFFFFFFFF),
                surfaceElevated = Color(0xFFF6E6EE),
                textPrimary = Color(0xFF271520),
                textSecondary = Color(0xFF76596A),
                accent = Color(0xFFC9326A),
                accentSoft = Color(0xFFFCE2EC),
                accentGlow = Color(0x4DC9326A),
                onAccent = Color(0xFFFFFFFF),
                divider = Color(0xFFECD8E3),
                coinGold = Color(0xFFC88A16),
                diamondBlue = Color(0xFF0284C7),
                freeBadge = Color(0xFF16A34A),
                lockedSlate = Color(0xFF64748B),
                warningAmber = Color(0xFFD97706),
                isDark = false
            )
        }

        AppColorTheme.CYAN -> if (isDark) {
            QalamPalette(
                background = Color(0xFF10181C),
                surface = Color(0xFF1A272E),
                surfaceElevated = Color(0xFF22333C),
                textPrimary = Color(0xFFF1FBFF),
                textSecondary = Color(0xFF94B0BD),
                accent = Color(0xFF0EA5C6),
                accentSoft = Color(0xFF123742),
                accentGlow = Color(0x660EA5C6),
                onAccent = Color(0xFFFFFFFF),
                divider = Color(0xFF293C46),
                coinGold = CoinGoldColor,
                diamondBlue = DiamondCyanColor,
                freeBadge = Color(0xFF22C55E),
                lockedSlate = Color(0xFF64748B),
                warningAmber = Color(0xFFF59E0B),
                isDark = true
            )
        } else {
            QalamPalette(
                background = Color(0xFFF1F8FA),
                surface = Color(0xFFFFFFFF),
                surfaceElevated = Color(0xFFE3F1F5),
                textPrimary = Color(0xFF112229),
                textSecondary = Color(0xFF546D78),
                accent = Color(0xFF0985A2),
                accentSoft = Color(0xFFDDF4FA),
                accentGlow = Color(0x4D0985A2),
                onAccent = Color(0xFFFFFFFF),
                divider = Color(0xFFD3E5EC),
                coinGold = Color(0xFFC88A16),
                diamondBlue = Color(0xFF0284C7),
                freeBadge = Color(0xFF16A34A),
                lockedSlate = Color(0xFF64748B),
                warningAmber = Color(0xFFD97706),
                isDark = false
            )
        }

        AppColorTheme.RED -> if (isDark) {
            QalamPalette(
                background = Color(0xFF1C1315),
                surface = Color(0xFF2B1D20),
                surfaceElevated = Color(0xFF382529),
                textPrimary = Color(0xFFFFF5F6),
                textSecondary = Color(0xFFBE9EA3),
                accent = Color(0xFFD92638),
                accentSoft = Color(0xFF471820),
                accentGlow = Color(0x66D92638),
                onAccent = Color(0xFFFFFFFF),
                divider = Color(0xFF442E33),
                coinGold = CoinGoldColor,
                diamondBlue = DiamondCyanColor,
                freeBadge = Color(0xFF22C55E),
                lockedSlate = Color(0xFF64748B),
                warningAmber = Color(0xFFF59E0B),
                isDark = true
            )
        } else {
            QalamPalette(
                background = Color(0xFFFAF3F4),
                surface = Color(0xFFFFFFFF),
                surfaceElevated = Color(0xFFF5E5E7),
                textPrimary = Color(0xFF261417),
                textSecondary = Color(0xFF73575C),
                accent = Color(0xFFB51224),
                accentSoft = Color(0xFFFCE2E5),
                accentGlow = Color(0x4DB51224),
                onAccent = Color(0xFFFFFFFF),
                divider = Color(0xFFEBD6D9),
                coinGold = Color(0xFFC88A16),
                diamondBlue = Color(0xFF0284C7),
                freeBadge = Color(0xFF16A34A),
                lockedSlate = Color(0xFF64748B),
                warningAmber = Color(0xFFD97706),
                isDark = false
            )
        }
    }
}
