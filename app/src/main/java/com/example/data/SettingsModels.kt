package com.example.data

enum class EngineMode(val label: String, val subtitle: String) {
    AUTO_DUAL("Auto Dual", "Groq for fast actions, Gemini for vision & reasoning"),
    GEMINI_ONLY("Gemini", "Always route chat, vision, and agent steps to Gemini"),
    GROQ_ONLY("Groq", "Always route chat, vision, and agent steps to Groq")
}

enum class WakeWordPreset(val phrase: String, val label: String) {
    HEY_GHOSTLY("Hey Ghostly", "Hey Ghostly"),
    HEY_JARVIS("Hey Jarvis", "Hey Jarvis"),
    CUSTOM("Hey Ghostly", "Custom")
}

object AvailableModels {
    val geminiModels = listOf(
        "gemini-2.5-flash",
        "gemini-2.5-pro",
        "gemini-2.0-flash"
    )
    val groqTextModels = listOf(
        "llama-3.3-70b-versatile",
        "llama-3.1-8b-instant",
        "mixtral-8x7b-32768"
    )
    val groqVisionModels = listOf(
        "meta-llama/llama-4-scout-17b-16e-instruct",
        "llama-3.2-90b-vision-preview",
        "llama-3.2-11b-vision-preview"
    )
}

data class GhostlySettings(
    val geminiApiKey: String = "",
    val groqApiKey: String = "",
    val geminiModel: String = AvailableModels.geminiModels.first(),
    val groqModel: String = AvailableModels.groqTextModels.first(),
    val groqVisionModel: String = AvailableModels.groqVisionModels.first(),
    val engineMode: EngineMode = EngineMode.AUTO_DUAL,
    val wakeWordPreset: WakeWordPreset = WakeWordPreset.HEY_GHOSTLY,
    val customWakeWord: String = "Hey Ghostly",
    val wakeWordEnabled: Boolean = false,
    val voiceRepliesEnabled: Boolean = true,
    val popupCameraPreviewEnabled: Boolean = true,
    val confirmSensitiveActions: Boolean = true,
    val agentScreenshotVisionEnabled: Boolean = true,
    val maxAgentSteps: Int = 18
) {
    val activeWakePhrase: String
        get() = when (wakeWordPreset) {
            WakeWordPreset.HEY_GHOSTLY -> "Hey Ghostly"
            WakeWordPreset.HEY_JARVIS -> "Hey Jarvis"
            WakeWordPreset.CUSTOM -> customWakeWord.trim().ifBlank { "Hey Ghostly" }
        }

    val hasGeminiKey: Boolean get() = geminiApiKey.isNotBlank()
    val hasGroqKey: Boolean get() = groqApiKey.isNotBlank()
    val hasAnyKey: Boolean get() = hasGeminiKey || hasGroqKey
}
