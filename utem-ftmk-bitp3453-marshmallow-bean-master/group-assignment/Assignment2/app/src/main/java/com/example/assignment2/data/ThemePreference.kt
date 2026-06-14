package com.example.assignment2.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

class ThemePreference(private val context: Context) {

    private val KEY_DARK = booleanPreferencesKey("dark_mode")

    val darkModeFlow = context.dataStore.data.map {
        it[KEY_DARK] ?: false
    }

    suspend fun setDarkMode(value: Boolean) {
        context.dataStore.edit {
            it[KEY_DARK] = value
        }
    }
}