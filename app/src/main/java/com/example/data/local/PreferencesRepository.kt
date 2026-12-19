package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.exploreDataStore by preferencesDataStore(name = "explorex_prefs")

class PreferencesRepository(private val context: Context) {
    private val keyDarkTheme = booleanPreferencesKey("dark_theme_enabled")
    private val keyTravelerName = stringPreferencesKey("local_traveler_name")

    val isDarkTheme: Flow<Boolean> = context.exploreDataStore.data.map { prefs ->
        prefs[keyDarkTheme] ?: true
    }

    val travelerName: Flow<String> = context.exploreDataStore.data.map { prefs ->
        prefs[keyTravelerName] ?: "Explorer"
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.exploreDataStore.edit { it[keyDarkTheme] = enabled }
    }

    suspend fun setTravelerName(name: String) {
        context.exploreDataStore.edit { it[keyTravelerName] = name.trim().ifBlank { "Explorer" } }
    }
}
