package com.example.ui

import android.app.Application
import android.content.Context
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.GhostlyApplication
import com.example.core.AgentRunStatus
import com.example.core.GhostlyRuntimeBus
import com.example.core.LiveAgentState
import com.example.core.LiveAssistantState
import com.example.core.PermissionHelper
import com.example.core.PermissionSnapshot
import com.example.core.WakeWordMatcher
import com.example.data.EngineMode
import com.example.data.GhostlySettings
import com.example.data.WakeWordPreset
import com.example.data.db.AgentStepEntity
import com.example.data.db.AgentTaskEntity
import com.example.data.db.ChatMessageEntity
import com.example.network.AiResult
import com.example.network.ChatTurn
import com.example.network.ConnectionTestResult
import com.example.service.GhostlyAccessibilityService
import com.example.service.GhostlyOverlayService
import com.example.service.WakeWordService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class VisionUiState(
    val isAnalyzing: Boolean = false,
    val lastQuestion: String = "",
    val lastAnswer: String = "",
    val lastProvider: String = "",
    val error: String? = null,
    val useFrontCamera: Boolean = true
)

class GhostlyViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as GhostlyApplication
    private val settingsRepo = app.settingsRepository
    private val repository = app.repository
    private val aiRouter = app.aiRouter
    private val tts = app.tts
    private val agentController = app.agentController

    val settings: StateFlow<GhostlySettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, GhostlySettings())

    val messages: StateFlow<List<ChatMessageEntity>> = repository.messages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<AgentTaskEntity>> = repository.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSteps: StateFlow<List<AgentStepEntity>> = repository.recentSteps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val assistantState: StateFlow<LiveAssistantState> = GhostlyRuntimeBus.assistant
    val agentState: StateFlow<LiveAgentState> = GhostlyRuntimeBus.agent
    val accessibilityConnected: StateFlow<Boolean> = GhostlyRuntimeBus.accessibilityConnected

    private val _permissions = MutableStateFlow(PermissionHelper.snapshot(application))
    val permissions: StateFlow<PermissionSnapshot> = _permissions.asStateFlow()

    private val _geminiTest = MutableStateFlow<ConnectionTestResult?>(null)
    val geminiTest: StateFlow<ConnectionTestResult?> = _geminiTest.asStateFlow()

    private val _groqTest = MutableStateFlow<ConnectionTestResult?>(null)
    val groqTest: StateFlow<ConnectionTestResult?> = _groqTest.asStateFlow()

    private val _isTestingGemini = MutableStateFlow(false)
    val isTestingGemini: StateFlow<Boolean> = _isTestingGemini.asStateFlow()

    private val _isTestingGroq = MutableStateFlow(false)
    val isTestingGroq: StateFlow<Boolean> = _isTestingGroq.asStateFlow()

    private val _visionState = MutableStateFlow(VisionUiState())
    val visionState: StateFlow<VisionUiState> = _visionState.asStateFlow()

    private val _inAppPopupVisible = MutableStateFlow(false)
    val inAppPopupVisible: StateFlow<Boolean> = _inAppPopupVisible.asStateFlow()

    private val _inAppPopupExpanded = MutableStateFlow(true)
    val inAppPopupExpanded: StateFlow<Boolean> = _inAppPopupExpanded.asStateFlow()

    fun refreshPermissions() {
        val snap = PermissionHelper.snapshot(app)
        _permissions.value = snap
        GhostlyRuntimeBus.setAccessibilityConnected(snap.hasAccessibility)
    }

    fun showInAppPopup(expanded: Boolean = true) {
        _inAppPopupVisible.value = true
        _inAppPopupExpanded.value = expanded
        GhostlyRuntimeBus.updateAssistant {
            it.copy(isPopupVisible = true, isPopupExpanded = expanded)
        }
    }

    fun setInAppPopupExpanded(expanded: Boolean) {
        _inAppPopupExpanded.value = expanded
        GhostlyRuntimeBus.updateAssistant { it.copy(isPopupExpanded = expanded) }
    }

    fun hideInAppPopup() {
        _inAppPopupVisible.value = false
        GhostlyRuntimeBus.updateAssistant { it.copy(isPopupVisible = false) }
    }

    fun sendCommand(text: String, forceAgent: Boolean = false) {
        val prompt = text.trim()
        if (prompt.isEmpty()) return
        val current = settings.value

        showInAppPopup(expanded = true)

        val shouldUseAgent = forceAgent || (
            GhostlyAccessibilityService.instance != null && WakeWordMatcher.looksLikeDeviceTask(prompt)
            )

        if (shouldUseAgent) {
            viewModelScope.launch {
                repository.addMessage("user", prompt, "Task")
                repository.addMessage("assistant", "Launching autonomous task agent: \"$prompt\"", "Agent")
            }
            agentController.startTask(prompt)
            return
        }

        val recentTurns = messages.value
            .filter { it.role == "user" || it.role == "assistant" }
            .takeLast(6)
            .map { ChatTurn(role = it.role, content = it.content) }

        GhostlyRuntimeBus.updateAssistant {
            it.copy(
                isThinking = true,
                partialTranscript = prompt,
                statusLine = "Thinking…",
                errorLine = null
            )
        }

        viewModelScope.launch {
            repository.addMessage("user", prompt, "You")
            when (val res = aiRouter.chat(current, prompt, history = recentTurns)) {
                is AiResult.Success -> {
                    repository.addMessage("assistant", res.value.text, res.value.provider)
                    GhostlyRuntimeBus.updateAssistant {
                        it.copy(
                            isThinking = false,
                            latestReply = res.value.text,
                            latestProvider = res.value.provider,
                            statusLine = "Ready",
                            errorLine = null
                        )
                    }
                    if (current.voiceRepliesEnabled) tts.speak(res.value.text)
                }
                is AiResult.Error -> {
                    repository.addMessage("assistant", res.message, "System")
                    GhostlyRuntimeBus.updateAssistant {
                        it.copy(
                            isThinking = false,
                            latestReply = res.message,
                            statusLine = "Action needed",
                            errorLine = res.message
                        )
                    }
                }
            }
        }
    }

    fun analyzeCameraFrame(question: String, jpegBytes: ByteArray) {
        val prompt = question.trim().ifBlank { "Describe what you see concisely and helpfully." }
        val current = settings.value
        _visionState.value = _visionState.value.copy(
            isAnalyzing = true,
            lastQuestion = prompt,
            error = null
        )

        viewModelScope.launch {
            repository.addMessage("user", "[Vision] $prompt", "Camera", hasImage = true)
            when (val res = aiRouter.chat(current, prompt, imageJpegBytes = jpegBytes)) {
                is AiResult.Success -> {
                    _visionState.value = _visionState.value.copy(
                        isAnalyzing = false,
                        lastAnswer = res.value.text,
                        lastProvider = res.value.provider,
                        error = null
                    )
                    repository.addMessage("assistant", res.value.text, "${res.value.provider} Vision", hasImage = true)
                    GhostlyRuntimeBus.updateAssistant {
                        it.copy(latestReply = res.value.text, latestProvider = "${res.value.provider} Vision")
                    }
                    if (current.voiceRepliesEnabled) tts.speak(res.value.text)
                }
                is AiResult.Error -> {
                    _visionState.value = _visionState.value.copy(
                        isAnalyzing = false,
                        error = res.message
                    )
                }
            }
        }
    }

    fun toggleCameraFacing() {
        _visionState.value = _visionState.value.copy(
            useFrontCamera = !_visionState.value.useFrontCamera
        )
    }

    fun reportVisionError(message: String) {
        _visionState.value = _visionState.value.copy(isAnalyzing = false, error = message)
    }

    fun clearVisionResult() {
        _visionState.value = _visionState.value.copy(lastAnswer = "", lastProvider = "", error = null)
    }

    fun testVoiceOutput() {
        tts.speak("Hey, I am ${settings.value.activeWakePhrase.removePrefix("Hey ").trim()}. Systems are online.")
    }

    fun stopSpeaking() {
        tts.stop()
    }

    fun clearChat() {
        viewModelScope.launch { repository.clearMessages() }
    }

    // --- Agent Controls ---
    fun startAgentTask(goal: String) {
        agentController.startTask(goal)
    }

    fun pauseAgentTask() = agentController.pauseTask()
    fun resumeAgentTask() = agentController.resumeTask()
    fun stopAgentTask() = agentController.stopTask()
    fun confirmAgentPrompt(reply: String) = agentController.submitUserConfirmation(reply)

    fun deleteTask(taskId: Long) {
        viewModelScope.launch { repository.deleteTask(taskId) }
    }

    fun clearTaskHistory() {
        viewModelScope.launch { repository.clearTasks() }
    }

    // --- Settings & Key Vault ---
    fun saveGeminiKey(key: String) {
        viewModelScope.launch {
            settingsRepo.saveGeminiKey(key)
            _geminiTest.value = null
        }
    }

    fun saveGroqKey(key: String) {
        viewModelScope.launch {
            settingsRepo.saveGroqKey(key)
            _groqTest.value = null
        }
    }

    fun testGeminiKey(keyOverride: String? = null) {
        val key = keyOverride?.trim() ?: settings.value.geminiApiKey
        viewModelScope.launch {
            _isTestingGemini.value = true
            _geminiTest.value = aiRouter.gemini.testKey(key)
            _isTestingGemini.value = false
        }
    }

    fun testGroqKey(keyOverride: String? = null) {
        val key = keyOverride?.trim() ?: settings.value.groqApiKey
        viewModelScope.launch {
            _isTestingGroq.value = true
            _groqTest.value = aiRouter.groq.testKey(key)
            _isTestingGroq.value = false
        }
    }

    fun setGeminiModel(model: String) {
        viewModelScope.launch { settingsRepo.updateGeminiModel(model) }
    }

    fun setGroqModel(model: String) {
        viewModelScope.launch { settingsRepo.updateGroqModel(model) }
    }

    fun setGroqVisionModel(model: String) {
        viewModelScope.launch { settingsRepo.updateGroqVisionModel(model) }
    }

    fun setEngineMode(mode: EngineMode) {
        viewModelScope.launch { settingsRepo.updateEngineMode(mode) }
    }

    fun setWakeWordPreset(preset: WakeWordPreset, customPhrase: String? = null) {
        viewModelScope.launch {
            settingsRepo.updateWakeWord(preset, customPhrase)
            WakeWordService.refreshNotification(app)
        }
    }

    fun setVoiceReplies(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setVoiceRepliesEnabled(enabled) }
    }

    fun setPopupCameraPreview(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setPopupCameraPreviewEnabled(enabled) }
    }

    fun setConfirmSensitiveActions(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setConfirmSensitiveActions(enabled) }
    }

    fun setAgentScreenshotVision(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAgentScreenshotVisionEnabled(enabled) }
    }

    fun setMaxAgentSteps(steps: Int) {
        viewModelScope.launch { settingsRepo.updateMaxAgentSteps(steps) }
    }

    fun toggleWakeWordService(context: Context, enable: Boolean) {
        viewModelScope.launch { settingsRepo.setWakeWordEnabled(enable) }
        if (enable) {
            if (PermissionHelper.snapshot(context).hasMic) {
                WakeWordService.start(context)
            }
        } else {
            WakeWordService.stop(context)
        }
    }

    fun triggerVoiceCommandNow(context: Context) {
        showInAppPopup(expanded = true)
        if (PermissionHelper.snapshot(context).hasMic) {
            WakeWordService.listenForCommandNow(context)
        }
    }

    fun launchSystemOverlay(context: Context, expanded: Boolean = true) {
        if (Settings.canDrawOverlays(context)) {
            if (expanded) GhostlyOverlayService.showExpanded(context)
            else GhostlyOverlayService.showCollapsed(context)
        } else {
            PermissionHelper.openOverlaySettings(context)
        }
    }

    fun hideSystemOverlay(context: Context) {
        GhostlyOverlayService.hide(context)
    }

    fun isAgentBusy(): Boolean {
        return when (agentState.value.status) {
            AgentRunStatus.RUNNING, AgentRunStatus.PAUSED, AgentRunStatus.WAITING_USER -> true
            else -> false
        }
    }
}
