package com.cardvault.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore by preferencesDataStore(name = "theme_settings")

enum class AppTheme {
    SYSTEM, LIGHT, DARK
}

class ThemePreferences(private val context: Context) {
    private val themeKey = stringPreferencesKey("app_theme")
    private val blockScreenshotsKey = booleanPreferencesKey("block_screenshots")
    private val appLockEnabledKey = booleanPreferencesKey("app_lock_enabled")
    private val hapticsEnabledKey = booleanPreferencesKey("haptics_enabled")

    val themeFlow: Flow<AppTheme> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            when (preferences[themeKey]) {
                AppTheme.LIGHT.name -> AppTheme.LIGHT
                AppTheme.DARK.name -> AppTheme.DARK
                else -> AppTheme.SYSTEM
            }
        }

    val blockScreenshotsFlow: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences[blockScreenshotsKey] ?: false
        }

    val appLockEnabledFlow: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences[appLockEnabledKey] ?: true
        }

    val hapticsEnabledFlow: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences[hapticsEnabledKey] ?: true
        }

    suspend fun setTheme(theme: AppTheme) {
        runCatching {
            context.dataStore.edit { preferences ->
                preferences[themeKey] = theme.name
            }
        }
    }

    suspend fun setBlockScreenshots(block: Boolean) {
        runCatching {
            context.dataStore.edit { preferences ->
                preferences[blockScreenshotsKey] = block
            }
        }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        runCatching {
            context.dataStore.edit { preferences ->
                preferences[appLockEnabledKey] = enabled
            }
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        runCatching {
            context.dataStore.edit { preferences ->
                preferences[hapticsEnabledKey] = enabled
            }
        }
    }
}
