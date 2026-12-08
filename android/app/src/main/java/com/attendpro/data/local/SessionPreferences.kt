package com.attendpro.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.attendpro.BuildConfig
import com.attendpro.domain.model.ThemeMode
import com.attendpro.domain.model.UserProfile
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "attendpro_settings")

class SessionPreferences(private val context: Context) {

    private val gson = Gson()

    private val securePrefs: SharedPreferences by lazy {
        runCatching {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                "attendpro_secure_tokens",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }.getOrElse {
            context.getSharedPreferences("attendpro_secure_fallback", Context.MODE_PRIVATE)
        }
    }

    private val _currentUser = MutableStateFlow<UserProfile?>(loadStoredUser())
    val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    private val _sessionExpiredEvent = MutableStateFlow(false)
    val sessionExpiredEvent: StateFlow<Boolean> = _sessionExpiredEvent.asStateFlow()

    @Volatile
    var cachedBaseUrl: String = BuildConfig.DEFAULT_BASE_URL
        private set

    val baseUrlFlow: Flow<String> = context.settingsDataStore.data.map { prefs ->
        (prefs[KEY_BASE_URL] ?: BuildConfig.DEFAULT_BASE_URL).also { cachedBaseUrl = it }
    }

    val themeModeFlow: Flow<ThemeMode> = context.settingsDataStore.data.map { prefs ->
        val raw = prefs[KEY_THEME_MODE] ?: ThemeMode.DARK.name
        runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.DARK)
    }

    val onboardingDoneFlow: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[KEY_ONBOARDING_DONE] ?: false
    }

    val barcodePatternFlow: Flow<String> = context.settingsDataStore.data.map { prefs ->
        prefs[KEY_BARCODE_PATTERN] ?: "^AP-ID-[A-Z0-9-]{4,32}$"
    }

    fun getAccessToken(): String? = securePrefs.getString(KEY_ACCESS_TOKEN, null)
    fun getRefreshToken(): String? = securePrefs.getString(KEY_REFRESH_TOKEN, null)

    fun saveSession(accessToken: String, refreshToken: String, user: UserProfile) {
        securePrefs.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .putString(KEY_USER_JSON, gson.toJson(user))
            .apply()
        _currentUser.value = user
        _sessionExpiredEvent.value = false
    }

    fun updateUser(user: UserProfile) {
        securePrefs.edit().putString(KEY_USER_JSON, gson.toJson(user)).apply()
        _currentUser.value = user
    }

    fun clearSession(expired: Boolean = false) {
        securePrefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_USER_JSON)
            .apply()
        _currentUser.value = null
        if (expired) {
            _sessionExpiredEvent.value = true
        }
    }

    fun acknowledgeSessionExpired() {
        _sessionExpiredEvent.value = false
    }

    suspend fun setBaseUrl(url: String) {
        val normalized = if (url.endsWith("/")) url else "$url/"
        cachedBaseUrl = normalized
        context.settingsDataStore.edit { it[KEY_BASE_URL] = normalized }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.settingsDataStore.edit { it[KEY_ONBOARDING_DONE] = done }
    }

    suspend fun setBarcodePattern(regex: String) {
        context.settingsDataStore.edit { it[KEY_BARCODE_PATTERN] = regex }
    }

    private fun loadStoredUser(): UserProfile? {
        val json = securePrefs.getString(KEY_USER_JSON, null) ?: return null
        return runCatching { gson.fromJson(json, UserProfile::class.java) }.getOrNull()
    }

    companion object {
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USER_JSON = "user_json"

        private val KEY_BASE_URL = stringPreferencesKey("base_url")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        private val KEY_BARCODE_PATTERN = stringPreferencesKey("barcode_pattern")
    }
}
