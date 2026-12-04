package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ReadingBackground
import com.example.localization.AppLanguage
import com.example.ui.theme.AppColorTheme
import com.example.ui.theme.AppearanceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.qalamDataStore: DataStore<Preferences> by preferencesDataStore(name = "qalam_prefs")

data class StoredPreferences(
    val appearanceMode: AppearanceMode = AppearanceMode.DARK,
    val colorTheme: AppColorTheme = AppColorTheme.NEUTRAL,
    val language: AppLanguage = AppLanguage.ARABIC,
    val reducedMotion: Boolean = false,
    val readingBackground: ReadingBackground = ReadingBackground.THEME_DEFAULT,
    val nightReadingMode: Boolean = false,
    val savedNovelIds: Set<String> = emptySet(),
    val libraryNovelIds: Set<String> = emptySet(),
    val lastReadPages: Map<String, Int> = emptyMap()
)

class AppPreferencesRepository(private val context: Context) {

    private object Keys {
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
        val COLOR_THEME = stringPreferencesKey("color_theme")
        val LANGUAGE = stringPreferencesKey("language")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val READING_BG = stringPreferencesKey("reading_bg")
        val NIGHT_READING = booleanPreferencesKey("night_reading")
        val SAVED_NOVELS = stringSetPreferencesKey("saved_novels")
        val LIBRARY_NOVELS = stringSetPreferencesKey("library_novels")
        val LAST_READ_PREFIX = "last_page_"
    }

    val preferencesFlow: Flow<StoredPreferences> = context.qalamDataStore.data.map { prefs ->
        val appearance = prefs[Keys.APPEARANCE_MODE]?.let {
            runCatching { AppearanceMode.valueOf(it) }.getOrNull()
        } ?: AppearanceMode.DARK

        val theme = prefs[Keys.COLOR_THEME]?.let {
            runCatching { AppColorTheme.valueOf(it) }.getOrNull()
        } ?: AppColorTheme.NEUTRAL

        val lang = prefs[Keys.LANGUAGE]?.let {
            runCatching { AppLanguage.valueOf(it) }.getOrNull()
        } ?: AppLanguage.ARABIC

        val bg = prefs[Keys.READING_BG]?.let {
            runCatching { ReadingBackground.valueOf(it) }.getOrNull()
        } ?: ReadingBackground.THEME_DEFAULT

        val lastPages = buildMap {
            prefs.asMap().forEach { (key, value) ->
                if (key.name.startsWith(Keys.LAST_READ_PREFIX) && value is Int) {
                    put(key.name.removePrefix(Keys.LAST_READ_PREFIX), value)
                }
            }
        }

        StoredPreferences(
            appearanceMode = appearance,
            colorTheme = theme,
            language = lang,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            readingBackground = bg,
            nightReadingMode = prefs[Keys.NIGHT_READING] ?: false,
            savedNovelIds = prefs[Keys.SAVED_NOVELS] ?: emptySet(),
            libraryNovelIds = prefs[Keys.LIBRARY_NOVELS] ?: emptySet(),
            lastReadPages = lastPages
        )
    }

    suspend fun setAppearanceMode(mode: AppearanceMode) {
        context.qalamDataStore.edit { it[Keys.APPEARANCE_MODE] = mode.name }
    }

    suspend fun setColorTheme(theme: AppColorTheme) {
        context.qalamDataStore.edit { it[Keys.COLOR_THEME] = theme.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.qalamDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.qalamDataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setReadingBackground(bg: ReadingBackground) {
        context.qalamDataStore.edit { it[Keys.READING_BG] = bg.name }
    }

    suspend fun setNightReadingMode(enabled: Boolean) {
        context.qalamDataStore.edit { it[Keys.NIGHT_READING] = enabled }
    }

    suspend fun toggleSavedNovel(novelId: String) {
        context.qalamDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_NOVELS] ?: emptySet()
            prefs[Keys.SAVED_NOVELS] = if (novelId in current) current - novelId else current + novelId
        }
    }

    suspend fun toggleLibraryNovel(novelId: String) {
        context.qalamDataStore.edit { prefs ->
            val current = prefs[Keys.LIBRARY_NOVELS] ?: emptySet()
            prefs[Keys.LIBRARY_NOVELS] = if (novelId in current) current - novelId else current + novelId
        }
    }

    suspend fun saveLastReadPage(novelId: String, chapterId: String, pageIndex: Int) {
        context.qalamDataStore.edit { prefs ->
            prefs[intPreferencesKey("${Keys.LAST_READ_PREFIX}$novelId:$chapterId")] = pageIndex
        }
    }
}
