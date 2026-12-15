package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppThemeMode(val storageValue: String) {
    LIGHT("light"),
    DARK("dark")
}

private val Context.themeDataStore by preferencesDataStore(name = "sajim_tools_prefs")

class ThemePreferencesRepository(private val context: Context) {
    private val themeKey = stringPreferencesKey("sajim_v1_theme")

    val themeModeFlow: Flow<AppThemeMode> = context.themeDataStore.data.map { prefs ->
        when (prefs[themeKey]) {
            AppThemeMode.DARK.storageValue -> AppThemeMode.DARK
            else -> AppThemeMode.LIGHT
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.themeDataStore.edit { prefs ->
            prefs[themeKey] = mode.storageValue
        }
    }
}
