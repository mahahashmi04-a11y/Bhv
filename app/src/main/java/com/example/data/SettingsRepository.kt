package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.security.KeyVault
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ghostlyDataStore: DataStore<Preferences> by preferencesDataStore(name = "ghostly_prefs")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val GEMINI_KEY_ENC = stringPreferencesKey("gemini_api_key_enc")
        val GROQ_KEY_ENC = stringPreferencesKey("groq_api_key_enc")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val GROQ_MODEL = stringPreferencesKey("groq_model")
        val GROQ_VISION_MODEL = stringPreferencesKey("groq_vision_model")
        val ENGINE_MODE = stringPreferencesKey("engine_mode")
        val WAKE_PRESET = stringPreferencesKey("wake_preset")
        val CUSTOM_WAKE_WORD = stringPreferencesKey("custom_wake_word")
        val WAKE_ENABLED = booleanPreferencesKey("wake_enabled")
        val VOICE_REPLIES = booleanPreferencesKey("voice_replies")
        val POPUP_CAMERA = booleanPreferencesKey("popup_camera")
        val CONFIRM_SENSITIVE = booleanPreferencesKey("confirm_sensitive")
        val AGENT_SCREENSHOT_VISION = booleanPreferencesKey("agent_screenshot_vision")
        val MAX_STEPS = intPreferencesKey("max_agent_steps")
    }

    val settingsFlow: Flow<GhostlySettings> = context.ghostlyDataStore.data.map { prefs ->
        GhostlySettings(
            geminiApiKey = KeyVault.decrypt(prefs[Keys.GEMINI_KEY_ENC].orEmpty()),
            groqApiKey = KeyVault.decrypt(prefs[Keys.GROQ_KEY_ENC].orEmpty()),
            geminiModel = prefs[Keys.GEMINI_MODEL] ?: AvailableModels.geminiModels.first(),
            groqModel = prefs[Keys.GROQ_MODEL] ?: AvailableModels.groqTextModels.first(),
            groqVisionModel = prefs[Keys.GROQ_VISION_MODEL] ?: AvailableModels.groqVisionModels.first(),
            engineMode = runCatching {
                EngineMode.valueOf(prefs[Keys.ENGINE_MODE] ?: EngineMode.AUTO_DUAL.name)
            }.getOrDefault(EngineMode.AUTO_DUAL),
            wakeWordPreset = runCatching {
                WakeWordPreset.valueOf(prefs[Keys.WAKE_PRESET] ?: WakeWordPreset.HEY_GHOSTLY.name)
            }.getOrDefault(WakeWordPreset.HEY_GHOSTLY),
            customWakeWord = prefs[Keys.CUSTOM_WAKE_WORD] ?: "Hey Ghostly",
            wakeWordEnabled = prefs[Keys.WAKE_ENABLED] ?: false,
            voiceRepliesEnabled = prefs[Keys.VOICE_REPLIES] ?: true,
            popupCameraPreviewEnabled = prefs[Keys.POPUP_CAMERA] ?: true,
            confirmSensitiveActions = prefs[Keys.CONFIRM_SENSITIVE] ?: true,
            agentScreenshotVisionEnabled = prefs[Keys.AGENT_SCREENSHOT_VISION] ?: true,
            maxAgentSteps = (prefs[Keys.MAX_STEPS] ?: 18).coerceIn(8, 30)
        )
    }

    suspend fun saveGeminiKey(key: String) {
        context.ghostlyDataStore.edit { prefs ->
            val trimmed = key.trim()
            prefs[Keys.GEMINI_KEY_ENC] = if (trimmed.isEmpty()) "" else KeyVault.encrypt(trimmed)
        }
    }

    suspend fun saveGroqKey(key: String) {
        context.ghostlyDataStore.edit { prefs ->
            val trimmed = key.trim()
            prefs[Keys.GROQ_KEY_ENC] = if (trimmed.isEmpty()) "" else KeyVault.encrypt(trimmed)
        }
    }

    suspend fun updateGeminiModel(model: String) {
        context.ghostlyDataStore.edit { it[Keys.GEMINI_MODEL] = model }
    }

    suspend fun updateGroqModel(model: String) {
        context.ghostlyDataStore.edit { it[Keys.GROQ_MODEL] = model }
    }

    suspend fun updateGroqVisionModel(model: String) {
        context.ghostlyDataStore.edit { it[Keys.GROQ_VISION_MODEL] = model }
    }

    suspend fun updateEngineMode(mode: EngineMode) {
        context.ghostlyDataStore.edit { it[Keys.ENGINE_MODE] = mode.name }
    }

    suspend fun updateWakeWord(preset: WakeWordPreset, customPhrase: String? = null) {
        context.ghostlyDataStore.edit { prefs ->
            prefs[Keys.WAKE_PRESET] = preset.name
            if (customPhrase != null) {
                prefs[Keys.CUSTOM_WAKE_WORD] = customPhrase.trim()
            }
        }
    }

    suspend fun setWakeWordEnabled(enabled: Boolean) {
        context.ghostlyDataStore.edit { it[Keys.WAKE_ENABLED] = enabled }
    }

    suspend fun setVoiceRepliesEnabled(enabled: Boolean) {
        context.ghostlyDataStore.edit { it[Keys.VOICE_REPLIES] = enabled }
    }

    suspend fun setPopupCameraPreviewEnabled(enabled: Boolean) {
        context.ghostlyDataStore.edit { it[Keys.POPUP_CAMERA] = enabled }
    }

    suspend fun setConfirmSensitiveActions(enabled: Boolean) {
        context.ghostlyDataStore.edit { it[Keys.CONFIRM_SENSITIVE] = enabled }
    }

    suspend fun setAgentScreenshotVisionEnabled(enabled: Boolean) {
        context.ghostlyDataStore.edit { it[Keys.AGENT_SCREENSHOT_VISION] = enabled }
    }

    suspend fun updateMaxAgentSteps(steps: Int) {
        context.ghostlyDataStore.edit { it[Keys.MAX_STEPS] = steps.coerceIn(8, 30) }
    }
}
