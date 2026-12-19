package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jarvisDataStore: DataStore<Preferences> by preferencesDataStore(name = "jarvis_settings")

class JarvisPreferences(private val context: Context) {
    private object Keys {
        val HANDS_FREE_LOOP = booleanPreferencesKey("hands_free_loop")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val LANGUAGE_TAG = stringPreferencesKey("language_tag")
        val RESPONSE_STYLE = stringPreferencesKey("response_style")
        val NICKNAME = stringPreferencesKey("user_nickname")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val KEEP_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val MONTHLY_BUDGET = floatPreferencesKey("monthly_budget")
    }

    val settings: Flow<JarvisSettings> = context.jarvisDataStore.data.map { prefs ->
        JarvisSettings(
            handsFreeLoop = prefs[Keys.HANDS_FREE_LOOP] ?: false,
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: true,
            languageTag = prefs[Keys.LANGUAGE_TAG] ?: JarvisLanguage.HINGLISH.tag,
            responseStyle = ResponseStyle.fromRaw(prefs[Keys.RESPONSE_STYLE]),
            userNickname = prefs[Keys.NICKNAME]?.takeIf { it.isNotBlank() } ?: "Boss",
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.02f).coerceIn(0.6f, 1.8f),
            speechPitch = (prefs[Keys.SPEECH_PITCH] ?: 0.96f).coerceIn(0.6f, 1.5f),
            keepScreenAwake = prefs[Keys.KEEP_AWAKE] ?: false,
            monthlyBudget = (prefs[Keys.MONTHLY_BUDGET] ?: 0f).coerceAtLeast(0f)
        )
    }

    suspend fun setHandsFreeLoop(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.HANDS_FREE_LOOP] = enabled }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setLanguageTag(tag: String) {
        context.jarvisDataStore.edit { it[Keys.LANGUAGE_TAG] = tag }
    }

    suspend fun setResponseStyle(style: ResponseStyle) {
        context.jarvisDataStore.edit { it[Keys.RESPONSE_STYLE] = style.name }
    }

    suspend fun setNickname(name: String) {
        context.jarvisDataStore.edit { it[Keys.NICKNAME] = name.trim().take(24).ifBlank { "Boss" } }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.jarvisDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.8f) }
    }

    suspend fun setSpeechPitch(pitch: Float) {
        context.jarvisDataStore.edit { it[Keys.SPEECH_PITCH] = pitch.coerceIn(0.6f, 1.5f) }
    }

    suspend fun setKeepScreenAwake(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.KEEP_AWAKE] = enabled }
    }

    suspend fun setMonthlyBudget(budget: Float) {
        context.jarvisDataStore.edit { it[Keys.MONTHLY_BUDGET] = budget.coerceAtLeast(0f) }
    }
}
