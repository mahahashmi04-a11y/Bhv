package com.example.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AgentRunStatus {
    IDLE,
    RUNNING,
    PAUSED,
    WAITING_USER,
    COMPLETED,
    STOPPED,
    FAILED
}

data class LiveAgentState(
    val status: AgentRunStatus = AgentRunStatus.IDLE,
    val taskId: Long? = null,
    val goal: String = "",
    val currentStep: Int = 0,
    val maxSteps: Int = 18,
    val lastThought: String = "",
    val lastAction: String = "",
    val activeProvider: String = "",
    val activePackage: String = "",
    val userPromptQuestion: String? = null,
    val isSensitivePrompt: Boolean = false,
    val summary: String = ""
)

data class LiveAssistantState(
    val isWakeServiceActive: Boolean = false,
    val isWakeListening: Boolean = false,
    val isCommandListening: Boolean = false,
    val isOverlayServiceActive: Boolean = false,
    val isPopupVisible: Boolean = false,
    val isPopupExpanded: Boolean = true,
    val isThinking: Boolean = false,
    val isSpeaking: Boolean = false,
    val partialTranscript: String = "",
    val latestReply: String = "",
    val latestProvider: String = "",
    val statusLine: String = "Standing by",
    val errorLine: String? = null,
    val wakeEventCounter: Long = 0L
)

/**
 * Shared in-process state bus keeping MainActivity, WakeWordService, GhostlyOverlayService,
 * and GhostlyAccessibilityService synchronized in real time.
 */
object GhostlyRuntimeBus {
    private val _assistant = MutableStateFlow(LiveAssistantState())
    val assistant: StateFlow<LiveAssistantState> = _assistant.asStateFlow()

    private val _agent = MutableStateFlow(LiveAgentState())
    val agent: StateFlow<LiveAgentState> = _agent.asStateFlow()

    private val _accessibilityConnected = MutableStateFlow(false)
    val accessibilityConnected: StateFlow<Boolean> = _accessibilityConnected.asStateFlow()

    fun updateAssistant(transform: (LiveAssistantState) -> LiveAssistantState) {
        _assistant.update(transform)
    }

    fun updateAgent(transform: (LiveAgentState) -> LiveAgentState) {
        _agent.update(transform)
    }

    fun setAccessibilityConnected(connected: Boolean) {
        _accessibilityConnected.value = connected
    }

    fun notifyWakeTriggered(wakePhrase: String) {
        _assistant.update {
            it.copy(
                isPopupVisible = true,
                isPopupExpanded = true,
                isCommandListening = true,
                statusLine = "Awake • \"$wakePhrase\"",
                partialTranscript = "",
                errorLine = null,
                wakeEventCounter = it.wakeEventCounter + 1L
            )
        }
    }
}
