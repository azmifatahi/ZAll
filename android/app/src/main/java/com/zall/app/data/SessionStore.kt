package com.zall.app.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists the Supabase session and the NFC/HCE broadcast URL on-device.
 *
 * Two separate preference files on purpose:
 *  - "zall_session": auth tokens (private to the app process + UI layer)
 *  - "zall_nfc":     the profile URL the HCE service broadcasts. The HCE
 *                    service runs in-process and must answer APDUs in
 *                    milliseconds with NO network call, so the URL is cached
 *                    here by the app whenever the profile/active mode changes.
 *
 * Production hardening: move tokens to EncryptedSharedPreferences /
 * Android Keystore-backed storage (see docs/SECURITY.md).
 */
class SessionStore(context: Context) {

    private val sessionPrefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("zall_session", Context.MODE_PRIVATE)

    private val nfcPrefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("zall_nfc", Context.MODE_PRIVATE)

    private val settingsPrefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("zall_settings", Context.MODE_PRIVATE)

    fun saveSession(session: Session) {
        sessionPrefs.edit()
            .putString(KEY_USER_ID, session.userId)
            .putString(KEY_EMAIL, session.email)
            .putString(KEY_ACCESS_TOKEN, session.accessToken)
            .putString(KEY_REFRESH_TOKEN, session.refreshToken)
            .apply()
    }

    fun loadSession(): Session? {
        val userId = sessionPrefs.getString(KEY_USER_ID, null) ?: return null
        val token = sessionPrefs.getString(KEY_ACCESS_TOKEN, null) ?: return null
        return Session(
            userId = userId,
            email = sessionPrefs.getString(KEY_EMAIL, "") ?: "",
            accessToken = token,
            refreshToken = sessionPrefs.getString(KEY_REFRESH_TOKEN, null),
        )
    }

    fun clearSession() {
        sessionPrefs.edit().clear().apply()
    }

    /** Called by the UI/ViewModel after every profile or mode change. */
    fun saveNfcProfileUrl(url: String) {
        nfcPrefs.edit().putString(KEY_NFC_URL, url).apply()
    }

    fun loadNfcProfileUrl(): String? = nfcPrefs.getString(KEY_NFC_URL, null)

    // ------------------------------------------------------------- Settings

    /** ThemeMode name: SYSTEM / LIGHT / DARK (default SYSTEM). */
    fun saveThemeMode(mode: String) {
        settingsPrefs.edit().putString(KEY_THEME_MODE, mode).apply()
    }

    fun loadThemeMode(): String =
        settingsPrefs.getString(KEY_THEME_MODE, "SYSTEM") ?: "SYSTEM"

    // ------------------------------------------------------------ OAuth PKCE

    /** code_verifier for the in-flight Google PKCE sign-in (single use). */
    fun saveOAuthVerifier(verifier: String?) {
        val edit = settingsPrefs.edit()
        if (verifier == null) edit.remove(KEY_OAUTH_VERIFIER) else edit.putString(KEY_OAUTH_VERIFIER, verifier)
        edit.apply()
    }

    fun loadOAuthVerifier(): String? =
        settingsPrefs.getString(KEY_OAUTH_VERIFIER, null)

    companion object {
        private const val KEY_USER_ID = "user_id"
        private const val KEY_EMAIL = "email"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_OAUTH_VERIFIER = "oauth_verifier"
        const val KEY_NFC_URL = "profile_url"
    }
}
