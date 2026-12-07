package com.shanto.protube.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shanto.protube.data.model.AppLanguage
import com.shanto.protube.data.model.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pro_tube_prefs")

data class UserSettings(
    val hasSeenWelcome: Boolean = false,
    val language: AppLanguage = AppLanguage.BENGALI,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val defaultQuality: String = "720p",
    val backgroundPlayEnabled: Boolean = true,
    val autoplayEnabled: Boolean = true,
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val HAS_SEEN_WELCOME = booleanPreferencesKey("has_seen_welcome")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_QUALITY = stringPreferencesKey("default_quality")
        val BACKGROUND_PLAY = booleanPreferencesKey("background_play")
        val AUTOPLAY = booleanPreferencesKey("autoplay")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            hasSeenWelcome = prefs[Keys.HAS_SEEN_WELCOME] ?: false,
            language = when (prefs[Keys.LANGUAGE]) {
                AppLanguage.ENGLISH.code -> AppLanguage.ENGLISH
                else -> AppLanguage.BENGALI
            },
            themeMode = when (prefs[Keys.THEME_MODE]) {
                AppThemeMode.LIGHT.id -> AppThemeMode.LIGHT
                AppThemeMode.SYSTEM.id -> AppThemeMode.SYSTEM
                else -> AppThemeMode.DARK
            },
            defaultQuality = prefs[Keys.DEFAULT_QUALITY] ?: "720p",
            backgroundPlayEnabled = prefs[Keys.BACKGROUND_PLAY] ?: true,
            autoplayEnabled = prefs[Keys.AUTOPLAY] ?: true,
        )
    }

    suspend fun markWelcomeSeen() {
        context.dataStore.edit { it[Keys.HAS_SEEN_WELCOME] = true }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(themeMode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = themeMode.id }
    }

    suspend fun setDefaultQuality(quality: String) {
        context.dataStore.edit { it[Keys.DEFAULT_QUALITY] = quality }
    }

    suspend fun setBackgroundPlayEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BACKGROUND_PLAY] = enabled }
    }

    suspend fun setAutoplayEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTOPLAY] = enabled }
    }
}
