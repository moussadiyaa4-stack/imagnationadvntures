package com.example.localization

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.LayoutDirection

enum class AppLanguage(
    val code: String,
    val displayName: String,
    val isRtl: Boolean
) {
    ARABIC("ar", "العربية", true),
    ENGLISH("en", "English", false),
    FRENCH("fr", "Français", false);

    val layoutDirection: LayoutDirection
        get() = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
}

data class LocalizedText(
    val ar: String,
    val en: String,
    val fr: String
) {
    fun get(language: AppLanguage): String = when (language) {
        AppLanguage.ARABIC -> ar
        AppLanguage.ENGLISH -> en
        AppLanguage.FRENCH -> fr
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ARABIC }
