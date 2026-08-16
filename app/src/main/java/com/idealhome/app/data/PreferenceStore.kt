package com.idealhome.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class AiCloudConfig(
    val baseUrl: String = "https://api.openai.com/v1",
    val model: String = "gpt-4o-mini",
    val apiKey: String = ""
)

data class WebDavConfig(
    val url: String = "",
    val user: String = "",
    val password: String = ""
)

/** 设置持久化（DataStore） */
class PreferenceStore(private val context: Context) {

    private object Keys {
        val THEME = booleanPreferencesKey("dark_theme")
        val AI_MODE = stringPreferencesKey("ai_mode") // local / cloud
        val XF_ON = booleanPreferencesKey("xf_on")
        val CLOUD_URL = stringPreferencesKey("cloud_url")
        val CLOUD_MODEL = stringPreferencesKey("cloud_model")
        val CLOUD_KEY = stringPreferencesKey("cloud_key")
        val DAV_URL = stringPreferencesKey("dav_url")
        val DAV_USER = stringPreferencesKey("dav_user")
        val DAV_PASS = stringPreferencesKey("dav_pass")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync")
        val LAST_SYNC_AT = longPreferencesKey("last_sync_at")
        val BUDGET = stringPreferencesKey("monthly_budget")
    }

    val darkTheme: Flow<Boolean> = context.dataStore.data.map { it[Keys.THEME] ?: false }
    val aiMode: Flow<String> = context.dataStore.data.map { it[Keys.AI_MODE] ?: "local" }
    val xfOn: Flow<Boolean> = context.dataStore.data.map { it[Keys.XF_ON] ?: true }
    val cloudConfig: Flow<AiCloudConfig> = context.dataStore.data.map {
        AiCloudConfig(
            baseUrl = it[Keys.CLOUD_URL] ?: "https://api.openai.com/v1",
            model = it[Keys.CLOUD_MODEL] ?: "gpt-4o-mini",
            apiKey = it[Keys.CLOUD_KEY] ?: ""
        )
    }
    val webDav: Flow<WebDavConfig> = context.dataStore.data.map {
        WebDavConfig(it[Keys.DAV_URL] ?: "", it[Keys.DAV_USER] ?: "", it[Keys.DAV_PASS] ?: "")
    }
    val autoSync: Flow<Boolean> = context.dataStore.data.map { it[Keys.AUTO_SYNC] ?: true }
    val lastSyncAt: Flow<Long> = context.dataStore.data.map { it[Keys.LAST_SYNC_AT] ?: 0L }
    val monthlyBudget: Flow<Double> = context.dataStore.data.map { it[Keys.BUDGET]?.toDoubleOrNull() ?: 0.0 }

    suspend fun setBudget(v: Double) = context.dataStore.edit { it[Keys.BUDGET] = v.toString() }

    suspend fun setDarkTheme(v: Boolean) = context.dataStore.edit { it[Keys.THEME] = v }
    suspend fun setAiMode(m: String) = context.dataStore.edit { it[Keys.AI_MODE] = m }
    suspend fun setXfOn(v: Boolean) = context.dataStore.edit { it[Keys.XF_ON] = v }
    suspend fun setCloud(url: String, model: String, key: String) = context.dataStore.edit {
        it[Keys.CLOUD_URL] = url; it[Keys.CLOUD_MODEL] = model; it[Keys.CLOUD_KEY] = key
    }
    suspend fun setWebDav(url: String, user: String, pass: String) = context.dataStore.edit {
        it[Keys.DAV_URL] = url; it[Keys.DAV_USER] = user; it[Keys.DAV_PASS] = pass
    }
    suspend fun setAutoSync(v: Boolean) = context.dataStore.edit { it[Keys.AUTO_SYNC] = v }
    suspend fun setLastSyncAt(v: Long) = context.dataStore.edit { it[Keys.LAST_SYNC_AT] = v }
}
