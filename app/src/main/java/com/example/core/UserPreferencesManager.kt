package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "forsati_prefs")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppPreferences(
    val language: String = if (Locale.getDefault().language == "ar") "ar" else "en",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val largeText: Boolean = false,
    val alertsEnabled: Boolean = true,
    val lastSyncedTimestamp: Long = 0L
)

class UserPreferencesManager(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LARGE_TEXT = booleanPreferencesKey("large_text")
        val ALERTS_ENABLED = booleanPreferencesKey("alerts_enabled")
        val LAST_SYNCED = stringPreferencesKey("last_synced")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        val defaultLang = if (Locale.getDefault().language == "ar") "ar" else "en"
        val lang = prefs[Keys.LANGUAGE] ?: defaultLang
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val theme = ThemeMode.entries.firstOrNull { it.name == themeStr } ?: ThemeMode.SYSTEM
        val largeText = prefs[Keys.LARGE_TEXT] ?: false
        val alerts = prefs[Keys.ALERTS_ENABLED] ?: true
        val synced = prefs[Keys.LAST_SYNCED]?.toLongOrNull() ?: 0L
        AppPreferences(
            language = lang,
            themeMode = theme,
            largeText = largeText,
            alertsEnabled = alerts,
            lastSyncedTimestamp = synced
        )
    }

    suspend fun setLanguage(language: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = if (language == "ar") "ar" else "en" }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLargeText(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LARGE_TEXT] = enabled }
    }

    suspend fun setAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ALERTS_ENABLED] = enabled }
    }

    suspend fun setLastSyncedTimestamp(millis: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNCED] = millis.toString() }
    }
}
