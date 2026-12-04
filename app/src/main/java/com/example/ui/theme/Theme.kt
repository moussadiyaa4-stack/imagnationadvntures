package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalQalamPalette = staticCompositionLocalOf { paletteFor(AppColorTheme.NEUTRAL, isDark = true) }
val LocalReducedMotion = staticCompositionLocalOf { false }

val QalamShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun QalamTheme(
    appearanceMode: AppearanceMode = AppearanceMode.DARK,
    colorTheme: AppColorTheme = AppColorTheme.NEUTRAL,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (appearanceMode) {
        AppearanceMode.AUTO -> systemDark
        AppearanceMode.LIGHT -> false
        AppearanceMode.DARK -> true
    }

    val target = paletteFor(colorTheme, isDark)
    val animDuration = if (reducedMotion) 0 else 280

    val bg by animateColorAsState(target.background, tween(animDuration), label = "bg")
    val surface by animateColorAsState(target.surface, tween(animDuration), label = "surface")
    val elevated by animateColorAsState(target.surfaceElevated, tween(animDuration), label = "elevated")
    val textPrimary by animateColorAsState(target.textPrimary, tween(animDuration), label = "textPrimary")
    val textSecondary by animateColorAsState(target.textSecondary, tween(animDuration), label = "textSecondary")
    val accent by animateColorAsState(target.accent, tween(animDuration), label = "accent")
    val accentSoft by animateColorAsState(target.accentSoft, tween(animDuration), label = "accentSoft")
    val accentGlow by animateColorAsState(target.accentGlow, tween(animDuration), label = "accentGlow")
    val divider by animateColorAsState(target.divider, tween(animDuration), label = "divider")

    val animatedPalette = target.copy(
        background = bg,
        surface = surface,
        surfaceElevated = elevated,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        accent = accent,
        accentSoft = accentSoft,
        accentGlow = accentGlow,
        divider = divider
    )

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = animatedPalette.accent,
            onPrimary = animatedPalette.onAccent,
            primaryContainer = animatedPalette.accentSoft,
            onPrimaryContainer = animatedPalette.textPrimary,
            secondary = animatedPalette.coinGold,
            onSecondary = Color(0xFF17191D),
            tertiary = animatedPalette.diamondBlue,
            background = animatedPalette.background,
            onBackground = animatedPalette.textPrimary,
            surface = animatedPalette.surface,
            onSurface = animatedPalette.textPrimary,
            surfaceVariant = animatedPalette.surfaceElevated,
            onSurfaceVariant = animatedPalette.textSecondary,
            outline = animatedPalette.divider
        )
    } else {
        lightColorScheme(
            primary = animatedPalette.accent,
            onPrimary = animatedPalette.onAccent,
            primaryContainer = animatedPalette.accentSoft,
            onPrimaryContainer = animatedPalette.textPrimary,
            secondary = animatedPalette.coinGold,
            onSecondary = Color.White,
            tertiary = animatedPalette.diamondBlue,
            background = animatedPalette.background,
            onBackground = animatedPalette.textPrimary,
            surface = animatedPalette.surface,
            onSurface = animatedPalette.textPrimary,
            surfaceVariant = animatedPalette.surfaceElevated,
            onSurfaceVariant = animatedPalette.textSecondary,
            outline = animatedPalette.divider
        )
    }

    CompositionLocalProvider(
        LocalQalamPalette provides animatedPalette,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = QalamTypography,
            shapes = QalamShapes,
            content = content
        )
    }
}
