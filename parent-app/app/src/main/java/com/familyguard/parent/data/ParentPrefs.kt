package com.familyguard.parent.data

import android.content.Context

class ParentPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("family_guard_parent", Context.MODE_PRIVATE)

    var serverBaseUrl: String
        get() = prefs.getString(KEY_URL, "http://10.0.2.2:4000/") ?: ""
        set(v) = prefs.edit().putString(KEY_URL, v).apply()

    var authToken: String?
        get() = prefs.getString(KEY_TOKEN, null)
        set(v) = prefs.edit().putString(KEY_TOKEN, v).apply()

    val isLoggedIn: Boolean get() = authToken != null

    companion object {
        private const val KEY_URL = "server_base_url"
        private const val KEY_TOKEN = "auth_token"
    }
}
