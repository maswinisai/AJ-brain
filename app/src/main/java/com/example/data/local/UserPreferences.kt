package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "aj_brain_prefs")

data class UserSettings(
    val userName: String = "Ashwin",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val aiLanguage: AiLanguage = AiLanguage.ENGLISH,
    val shareContextWithAi: Boolean = true,
    val remindersEnabled: Boolean = true,
    val vaultPinHash: String? = null,
    val vaultPinSalt: String? = null
)

class UserPreferences(private val context: Context) {
    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AI_LANGUAGE = stringPreferencesKey("ai_language")
        val SHARE_CONTEXT = booleanPreferencesKey("share_context_with_ai")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val VAULT_PIN_SALT = stringPreferencesKey("vault_pin_salt")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            userName = prefs[Keys.USER_NAME] ?: "Ashwin",
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: ThemeMode.SYSTEM,
            aiLanguage = prefs[Keys.AI_LANGUAGE]?.let { name ->
                AiLanguage.entries.firstOrNull { it.name == name }
            } ?: AiLanguage.ENGLISH,
            shareContextWithAi = prefs[Keys.SHARE_CONTEXT] ?: true,
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
            vaultPinHash = prefs[Keys.VAULT_PIN_HASH],
            vaultPinSalt = prefs[Keys.VAULT_PIN_SALT]
        )
    }

    suspend fun setUserName(name: String) {
        context.dataStore.edit { it[Keys.USER_NAME] = name.trim().ifBlank { "Ashwin" } }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAiLanguage(language: AiLanguage) {
        context.dataStore.edit { it[Keys.AI_LANGUAGE] = language.name }
    }

    suspend fun setShareContextWithAi(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHARE_CONTEXT] = enabled }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun setVaultPin(pinHash: String, pinSalt: String) {
        context.dataStore.edit {
            it[Keys.VAULT_PIN_HASH] = pinHash
            it[Keys.VAULT_PIN_SALT] = pinSalt
        }
    }

    suspend fun clearVaultPin() {
        context.dataStore.edit {
            it.remove(Keys.VAULT_PIN_HASH)
            it.remove(Keys.VAULT_PIN_SALT)
        }
    }
}
