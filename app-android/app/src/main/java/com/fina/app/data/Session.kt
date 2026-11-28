package com.fina.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.dataStore by preferencesDataStore("fina_session")

data class SessionData(val baseUrl: String, val token: String?, val name: String?)

class SessionStore(private val context: Context) {
    private val tokenKey = stringPreferencesKey("token")
    private val nameKey = stringPreferencesKey("name")
    private val urlKey = stringPreferencesKey("base_url")

    suspend fun load(defaultUrl: String): SessionData {
        val prefs = context.dataStore.data.first()
        return SessionData(prefs[urlKey] ?: defaultUrl, prefs[tokenKey], prefs[nameKey])
    }

    suspend fun save(baseUrl: String, token: String?, name: String?) {
        context.dataStore.edit { prefs ->
            prefs[urlKey] = baseUrl
            if (token == null) prefs.remove(tokenKey) else prefs[tokenKey] = token
            if (name == null) prefs.remove(nameKey) else prefs[nameKey] = name
        }
    }
}
