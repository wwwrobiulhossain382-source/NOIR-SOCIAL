package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.domain.model.DeveloperApiConfig
import com.example.domain.model.SocialPlatform
import com.example.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.noirDataStore: DataStore<Preferences> by preferencesDataStore(name = "noir_social_prefs")

data class PendingOAuthSession(
    val platform: SocialPlatform,
    val state: String,
    val codeVerifier: String,
    val redirectUri: String,
    val startedAtEpochMs: Long
)

data class LocalAppPreferences(
    val themePreference: ThemePreference = ThemePreference.DARK,
    val hapticsEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val demoModeEnabled: Boolean = false,
    val developerConfig: DeveloperApiConfig = DeveloperApiConfig()
)

class AppPreferencesDataStore(context: Context) {
    private val store = context.applicationContext.noirDataStore

    val preferencesFlow: Flow<LocalAppPreferences> = store.data.map { prefs ->
        val themeRaw = prefs[KEY_THEME] ?: ThemePreference.DARK.name
        val theme = enumValues<ThemePreference>().firstOrNull { it.name == themeRaw } ?: ThemePreference.DARK
        val tiktokKey = prefs[KEY_TIKTOK_CLIENT_KEY].orEmpty().ifBlank { BuildConfig.TIKTOK_CLIENT_KEY }
        val igAppId = prefs[KEY_INSTAGRAM_APP_ID].orEmpty().ifBlank { BuildConfig.INSTAGRAM_APP_ID }
        val backendUrl = prefs[KEY_BACKEND_URL].orEmpty().ifBlank { BuildConfig.NOIR_BACKEND_BASE_URL }

        LocalAppPreferences(
            themePreference = theme,
            hapticsEnabled = prefs[KEY_HAPTICS] ?: true,
            notificationsEnabled = prefs[KEY_NOTIFICATIONS] ?: true,
            demoModeEnabled = prefs[KEY_DEMO_MODE] ?: false,
            developerConfig = DeveloperApiConfig(
                tiktokClientKey = tiktokKey.trim(),
                instagramAppId = igAppId.trim(),
                backendBaseUrl = backendUrl.trim().trimEnd('/')
            )
        )
    }

    suspend fun setDemoModeEnabled(enabled: Boolean) {
        store.edit { it[KEY_DEMO_MODE] = enabled }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        store.edit { it[KEY_THEME] = theme.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        store.edit { it[KEY_HAPTICS] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        store.edit { it[KEY_NOTIFICATIONS] = enabled }
    }

    suspend fun saveDeveloperConfig(
        tiktokClientKey: String,
        instagramAppId: String,
        backendBaseUrl: String
    ) {
        store.edit { prefs ->
            prefs[KEY_TIKTOK_CLIENT_KEY] = tiktokClientKey.trim()
            prefs[KEY_INSTAGRAM_APP_ID] = instagramAppId.trim()
            prefs[KEY_BACKEND_URL] = backendBaseUrl.trim().trimEnd('/')
        }
    }

    suspend fun savePendingOAuthSession(session: PendingOAuthSession) {
        store.edit { prefs ->
            prefs[KEY_OAUTH_PLATFORM] = session.platform.name
            prefs[KEY_OAUTH_STATE] = session.state
            prefs[KEY_OAUTH_VERIFIER] = session.codeVerifier
            prefs[KEY_OAUTH_REDIRECT] = session.redirectUri
            prefs[KEY_OAUTH_STARTED] = session.startedAtEpochMs
        }
    }

    suspend fun consumePendingOAuthSession(): PendingOAuthSession? {
        val prefs = store.data.first()
        val platformRaw = prefs[KEY_OAUTH_PLATFORM] ?: return null
        val state = prefs[KEY_OAUTH_STATE] ?: return null
        val verifier = prefs[KEY_OAUTH_VERIFIER] ?: return null
        val redirect = prefs[KEY_OAUTH_REDIRECT] ?: return null
        val started = prefs[KEY_OAUTH_STARTED] ?: 0L
        val platform = enumValues<SocialPlatform>().firstOrNull { it.name == platformRaw } ?: return null

        store.edit {
            it.remove(KEY_OAUTH_PLATFORM)
            it.remove(KEY_OAUTH_STATE)
            it.remove(KEY_OAUTH_VERIFIER)
            it.remove(KEY_OAUTH_REDIRECT)
            it.remove(KEY_OAUTH_STARTED)
        }
        return PendingOAuthSession(platform, state, verifier, redirect, started)
    }

    private companion object {
        val KEY_THEME = stringPreferencesKey("theme_preference")
        val KEY_HAPTICS = booleanPreferencesKey("haptics_enabled")
        val KEY_NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val KEY_DEMO_MODE = booleanPreferencesKey("demo_mode_enabled")
        val KEY_TIKTOK_CLIENT_KEY = stringPreferencesKey("tiktok_client_key")
        val KEY_INSTAGRAM_APP_ID = stringPreferencesKey("instagram_app_id")
        val KEY_BACKEND_URL = stringPreferencesKey("noir_backend_base_url")
        val KEY_OAUTH_PLATFORM = stringPreferencesKey("oauth_pending_platform")
        val KEY_OAUTH_STATE = stringPreferencesKey("oauth_pending_state")
        val KEY_OAUTH_VERIFIER = stringPreferencesKey("oauth_pending_verifier")
        val KEY_OAUTH_REDIRECT = stringPreferencesKey("oauth_pending_redirect")
        val KEY_OAUTH_STARTED = longPreferencesKey("oauth_pending_started")
    }
}
