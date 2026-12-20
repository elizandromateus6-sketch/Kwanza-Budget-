package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "kwanza_preferences")

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val hideBalances: Boolean = false,
    val pinHash: String? = null,
    val pinSalt: String? = null,
    val lockOnResume: Boolean = true,
    val seedInitialized: Boolean = false,
    val userName: String = "Utilizador",
    val userEmail: String = "",
    val userAvatarPath: String? = null,
) {
    val isPinEnabled: Boolean get() = !pinHash.isNullOrBlank() && !pinSalt.isNullOrBlank()
}

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HIDE_BALANCES = booleanPreferencesKey("hide_balances")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val LOCK_ON_RESUME = booleanPreferencesKey("lock_on_resume")
        val SEED_INITIALIZED = booleanPreferencesKey("seed_initialized")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_AVATAR_PATH = stringPreferencesKey("user_avatar_path")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.DARK)
        UserPreferences(
            themeMode = themeMode,
            hideBalances = prefs[Keys.HIDE_BALANCES] ?: false,
            pinHash = prefs[Keys.PIN_HASH],
            pinSalt = prefs[Keys.PIN_SALT],
            lockOnResume = prefs[Keys.LOCK_ON_RESUME] ?: true,
            seedInitialized = prefs[Keys.SEED_INITIALIZED] ?: false,
            userName = prefs[Keys.USER_NAME]?.takeIf { it.isNotBlank() } ?: "Utilizador",
            userEmail = prefs[Keys.USER_EMAIL] ?: "",
            userAvatarPath = prefs[Keys.USER_AVATAR_PATH]?.takeIf { it.isNotBlank() },
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setHideBalances(hide: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.HIDE_BALANCES] = hide }
    }

    suspend fun setPin(hash: String, salt: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PIN_HASH] = hash
            prefs[Keys.PIN_SALT] = salt
        }
    }

    suspend fun clearPin() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.PIN_HASH)
            prefs.remove(Keys.PIN_SALT)
        }
    }

    suspend fun setLockOnResume(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.LOCK_ON_RESUME] = enabled }
    }

    suspend fun markSeedInitialized() {
        context.dataStore.edit { prefs -> prefs[Keys.SEED_INITIALIZED] = true }
    }

    suspend fun updateProfile(name: String, email: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = name.trim().ifEmpty { "Utilizador" }
            prefs[Keys.USER_EMAIL] = email.trim()
        }
    }

    suspend fun setUserAvatarPath(path: String?) {
        context.dataStore.edit { prefs ->
            if (path.isNullOrBlank()) {
                prefs.remove(Keys.USER_AVATAR_PATH)
            } else {
                prefs[Keys.USER_AVATAR_PATH] = path
            }
        }
    }
}
