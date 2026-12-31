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

private val Context.leoPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "leo_local_preferences"
)

enum class LeoPersona(val label: String, val subtitle: String, val directive: String) {
    THOUGHTFUL(
        label = "Thoughtful",
        subtitle = "Calm, nuanced, thorough answers",
        directive = "Respond with calm clarity, thoughtful nuance, and helpful structure without fluff."
    ),
    CONCISE(
        label = "Concise",
        subtitle = "Crisp, scannable, to the point",
        directive = "Keep answers crisp, brief, and directly actionable. Use short bullet points when helpful."
    ),
    DIRECT(
        label = "Direct",
        subtitle = "Candid, practical, no sugarcoating",
        directive = "Be candid, analytical, and practical. State recommendations clearly and flag trade-offs directly."
    ),
    CREATIVE(
        label = "Creative",
        subtitle = "Imaginative, expressive, brainstorming",
        directive = "Offer original angles, vivid phrasing, and fresh ideas while staying grounded and useful."
    );

    companion object {
        fun fromStored(value: String?): LeoPersona =
            entries.firstOrNull { it.name == value } ?: THOUGHTFUL
    }
}

data class UserPreferences(
    val userName: String = "",
    val persona: LeoPersona = LeoPersona.THOUGHTFUL,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val defaultVaultEnabled: Boolean = true,
    val responseLanguage: String = "Auto"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val PERSONA = stringPreferencesKey("persona")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_VAULT = booleanPreferencesKey("default_vault_enabled")
        val RESPONSE_LANGUAGE = stringPreferencesKey("response_language")
    }

    val preferences: Flow<UserPreferences> = context.leoPrefsDataStore.data.map { prefs ->
        UserPreferences(
            userName = prefs[Keys.USER_NAME].orEmpty(),
            persona = LeoPersona.fromStored(prefs[Keys.PERSONA]),
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] }
                ?: ThemeMode.LIGHT,
            defaultVaultEnabled = prefs[Keys.DEFAULT_VAULT] ?: true,
            responseLanguage = prefs[Keys.RESPONSE_LANGUAGE] ?: "Auto"
        )
    }

    suspend fun setUserName(name: String) {
        context.leoPrefsDataStore.edit { it[Keys.USER_NAME] = name.trim() }
    }

    suspend fun setPersona(persona: LeoPersona) {
        context.leoPrefsDataStore.edit { it[Keys.PERSONA] = persona.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.leoPrefsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultVaultEnabled(enabled: Boolean) {
        context.leoPrefsDataStore.edit { it[Keys.DEFAULT_VAULT] = enabled }
    }

    suspend fun setResponseLanguage(language: String) {
        context.leoPrefsDataStore.edit { it[Keys.RESPONSE_LANGUAGE] = language.trim().ifBlank { "Auto" } }
    }

    suspend fun clearAll() {
        context.leoPrefsDataStore.edit { it.clear() }
    }
}
