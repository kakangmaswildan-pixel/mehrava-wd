package com.mumtaziawildan.mehrava.utils

import android.content.Context
import android.content.SharedPreferences

/**
 * Caches minimal non-sensitive session routing info (UID and role) locally
 * so an authenticated user can still be routed smoothly when opening the app offline,
 * and ensures all cached session state is cleared on logout.
 */
class SessionManager(private val prefs: SharedPreferences) {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    fun saveSession(uid: String, role: String) {
        prefs.edit()
            .putString(KEY_UID, uid)
            .putString(KEY_ROLE, role)
            .apply()
    }

    fun getCachedRole(uid: String): String? {
        val cachedUid = prefs.getString(KEY_UID, null) ?: return null
        if (cachedUid != uid) return null
        return prefs.getString(KEY_ROLE, null)
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "mehrava_auth_session"
        private const val KEY_UID = "cached_uid"
        private const val KEY_ROLE = "cached_role"
    }
}
