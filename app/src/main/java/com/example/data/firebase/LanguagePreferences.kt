package com.example.data.firebase

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sokoLinkDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sokolink_preferences"
)

enum class AppThemeMode(val code: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        fun fromCode(code: String?): AppThemeMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
    }
}

class LanguagePreferences(private val context: Context) {
    private val langKey = stringPreferencesKey("preferred_language")
    private val themeKey = stringPreferencesKey("preferred_theme_mode")

    val languageFlow: Flow<AppLanguage> = context.applicationContext.sokoLinkDataStore.data
        .map { prefs -> AppLanguage.fromCode(prefs[langKey]) }

    val themeModeFlow: Flow<AppThemeMode> = context.applicationContext.sokoLinkDataStore.data
        .map { prefs -> AppThemeMode.fromCode(prefs[themeKey]) }

    suspend fun setLanguage(language: AppLanguage) {
        context.applicationContext.sokoLinkDataStore.edit { prefs ->
            prefs[langKey] = language.code
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.applicationContext.sokoLinkDataStore.edit { prefs ->
            prefs[themeKey] = mode.code
        }
    }
}
