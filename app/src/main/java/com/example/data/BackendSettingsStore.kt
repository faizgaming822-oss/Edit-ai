package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "editor_backend_settings"
)

data class BackendConfig(
    val customBackendUrl: String = "",
    val openAiApiKey: String = "",
    val replicateApiKey: String = "",
    val runwayApiKey: String = ""
) {
    val hasCustomBackend: Boolean get() = customBackendUrl.isNotBlank()
    val hasOpenAiKey: Boolean get() = openAiApiKey.isNotBlank()
    val hasReplicateKey: Boolean get() = replicateApiKey.isNotBlank()
    val hasRunwayKey: Boolean get() = runwayApiKey.isNotBlank()
}

class BackendSettingsStore(private val context: Context) {
    private object Keys {
        val CUSTOM_BACKEND_URL = stringPreferencesKey("custom_backend_url")
        val OPENAI_API_KEY = stringPreferencesKey("openai_api_key")
        val REPLICATE_API_KEY = stringPreferencesKey("replicate_api_key")
        val RUNWAY_API_KEY = stringPreferencesKey("runway_api_key")
    }

    val configFlow: Flow<BackendConfig> = context.settingsDataStore.data.map { prefs ->
        BackendConfig(
            customBackendUrl = prefs[Keys.CUSTOM_BACKEND_URL].orEmpty(),
            openAiApiKey = prefs[Keys.OPENAI_API_KEY].orEmpty(),
            replicateApiKey = prefs[Keys.REPLICATE_API_KEY].orEmpty(),
            runwayApiKey = prefs[Keys.RUNWAY_API_KEY].orEmpty()
        )
    }

    suspend fun saveConfig(config: BackendConfig) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_BACKEND_URL] = config.customBackendUrl.trim()
            prefs[Keys.OPENAI_API_KEY] = config.openAiApiKey.trim()
            prefs[Keys.REPLICATE_API_KEY] = config.replicateApiKey.trim()
            prefs[Keys.RUNWAY_API_KEY] = config.runwayApiKey.trim()
        }
    }
}
