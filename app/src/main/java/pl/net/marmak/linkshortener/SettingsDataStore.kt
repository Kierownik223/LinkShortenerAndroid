package pl.net.marmak.linkshortener

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(
    name = "settings"
)

class SettingsDataStore(private val context: Context) {

    companion object {
        val SERVER_URL = stringPreferencesKey("server_url")
        val DYNAMIC_COLOURS = booleanPreferencesKey("dynamic_colours")
    }

    val serverUrl: Flow<String> = context.settingsDataStore.data.map {
        it[SERVER_URL] ?: "https://short.marmak.net.pl/api"
    }

    val dynamicColours: Flow<Boolean> = context.settingsDataStore.data.map {
        it[DYNAMIC_COLOURS] ?: true
    }

    suspend fun setServerUrl(value: String) {
        context.settingsDataStore.edit {
            it[SERVER_URL] = value
        }
    }

    suspend fun setDynamicColours(value: Boolean) {
        context.settingsDataStore.edit {
            it[DYNAMIC_COLOURS] = value
        }
    }
}