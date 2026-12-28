package com.familyguard.child.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Minimal persisted device state: the server base URL and the device_token
 * issued at pairing time. A real build should move the token into
 * EncryptedSharedPreferences; left as plain prefs here to keep the sample
 * readable.
 */
class DevicePrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("family_guard_device", Context.MODE_PRIVATE)

    var serverBaseUrl: String
        get() = prefs.getString(KEY_SERVER_URL, "http://10.0.2.2:4000/") ?: ""
        set(value) = prefs.edit().putString(KEY_SERVER_URL, value).apply()

    var deviceToken: String?
        get() = prefs.getString(KEY_DEVICE_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_DEVICE_TOKEN, value).apply()

    var childName: String?
        get() = prefs.getString(KEY_CHILD_NAME, null)
        set(value) = prefs.edit().putString(KEY_CHILD_NAME, value).apply()

    val isPaired: Boolean get() = deviceToken != null

    companion object {
        private const val KEY_SERVER_URL = "server_base_url"
        private const val KEY_DEVICE_TOKEN = "device_token"
        private const val KEY_CHILD_NAME = "child_name"
    }
}
