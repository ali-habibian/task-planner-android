package io.github.alihabibian.taskchin.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.preferencesDataStore by preferencesDataStore(name = "taskchin_settings")

class AppPreferences(context: Context) {
    private val dataStore = context.applicationContext.preferencesDataStore
    private val languageKey = stringPreferencesKey("app_language")

    val language: Flow<String> = dataStore.data.map { preferences ->
        preferences[languageKey] ?: "system"
    }

    suspend fun setLanguage(language: String) {
        dataStore.edit { preferences -> preferences[languageKey] = language }
    }
}
