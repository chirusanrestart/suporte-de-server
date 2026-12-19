package br.com.chirusanrestart.suportedserver.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "app_settings")

object ApiSettingsStore {
    const val DEFAULT_API_URL = "https://melissa-api-server.hostless.app"
    private val apiUrlKey = stringPreferencesKey("api_base_url")

    fun apiBaseUrl(context: Context): Flow<String> =
        context.settingsDataStore.data.map { preferences ->
            preferences[apiUrlKey] ?: DEFAULT_API_URL
        }

    suspend fun saveApiBaseUrl(context: Context, value: String) {
        context.settingsDataStore.edit { preferences ->
            preferences[apiUrlKey] = value.trim().trimEnd('/')
        }
    }
}
