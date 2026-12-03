package com.fina.app.data

import android.content.Context

/** Guarda só o endereço da API; a v1 não tem login. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("fina_settings", Context.MODE_PRIVATE)

    fun baseUrl(default: String): String = prefs.getString("base_url", null) ?: default
    fun saveBaseUrl(url: String) = prefs.edit().putString("base_url", url).apply()
}
