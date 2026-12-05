package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.UserSettings
import com.example.model.VoiceProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mgSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mg_ai_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val DEFAULT_LANGUAGE = stringPreferencesKey("default_language")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_replies")
        val VOICE_PROVIDER = stringPreferencesKey("voice_provider")
        val ELEVENLABS_VOICE_ID = stringPreferencesKey("elevenlabs_voice_id")
    }

    val settings: Flow<UserSettings> = context.mgSettingsDataStore.data.map { prefs ->
        val langCode = prefs[Keys.DEFAULT_LANGUAGE] ?: AppLanguage.HINDI.code
        val language = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.HINDI
        val providerName = prefs[Keys.VOICE_PROVIDER] ?: VoiceProvider.ELEVENLABS.name
        val provider = VoiceProvider.entries.firstOrNull { it.name == providerName }
            ?: VoiceProvider.ELEVENLABS

        UserSettings(
            defaultLanguage = language,
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: false,
            voiceProvider = provider,
            elevenLabsVoiceId = prefs[Keys.ELEVENLABS_VOICE_ID].orEmpty()
                .ifBlank { "pNInz6obpgDQGcFmaJgB" }
        )
    }

    suspend fun setDefaultLanguage(language: AppLanguage) {
        context.mgSettingsDataStore.edit { it[Keys.DEFAULT_LANGUAGE] = language.code }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.mgSettingsDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setVoiceProvider(provider: VoiceProvider) {
        context.mgSettingsDataStore.edit { it[Keys.VOICE_PROVIDER] = provider.name }
    }

    suspend fun setElevenLabsVoiceId(voiceId: String) {
        context.mgSettingsDataStore.edit { prefs ->
            prefs[Keys.ELEVENLABS_VOICE_ID] = voiceId.trim().ifBlank { "pNInz6obpgDQGcFmaJgB" }
        }
    }
}
