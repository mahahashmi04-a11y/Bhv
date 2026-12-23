package com.example.service

import com.example.core.AgentRunStatus
import com.example.core.GhostlyRuntimeBus
import com.example.core.SensitiveActionGuard
import com.example.core.SpeechTtsManager
import com.example.data.GhostlyRepository
import com.example.data.GhostlySettings
import com.example.network.AgentAction
import com.example.network.AiResult
import com.example.network.DualAiRouter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

class DeviceAgentController(
    private val repository: GhostlyRepository,
    private val aiRouter: DualAiRouter,
    private val tts: SpeechTtsManager,
    private val settingsProvider: () -> GhostlySettings
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var runJob: Job? = null

    @Volatile
    private var activeTaskId: Long? = null

    @Volatile
    private var paused = false

    @Volatile
    private var waitingForUser = false

    @Volatile
    private var pendingUserReply: String? = null

    private val historyLines = mutableListOf<String>()
    private var currentGoal = ""
    private var currentStep = 0
    private var lastFailedSignature = ""
    private var repeatedFailureCount = 0

    fun startTask(goal: String) {
        val trimmed = goal.trim()
        if (trimmed.isEmpty()) return

        stopTask()
        val settings = settingsProvider()
        if (!settings.hasAnyKey) {
            GhostlyRuntimeBus.updateAgent {
                it.copy(
                    status = AgentRunStatus.FAILED,
                    goal = trimmed,
                    summary = "Add a Gemini or Groq API key in Settings first."
                )
            }
            return
        }

        val service = GhostlyAccessibilityService.instance
        if (service == null) {
            GhostlyRuntimeBus.updateAgent {
                it.copy(
                    status = AgentRunStatus.FAILED,
                    goal = trimmed,
                    summary = "Enable Ghostly Task Agent in Android Accessibility Settings to allow device control."
                )
            }
            return
        }

        paused = false
        waitingForUser = false
        pendingUserReply = null
        currentGoal = trimmed
        currentStep = 0
        lastFailedSignature = ""
        repeatedFailureCount = 0
        historyLines.clear()

        runJob = scope.launch {
            val taskId = repository.createTask(trimmed, settings.engineMode.label)
            activeTaskId = taskId
            GhostlyRuntimeBus.updateAgent {
                it.copy(
                    status = AgentRunStatus.RUNNING,
                    taskId = taskId,
                    goal = trimmed,
                    currentStep = 0,
                    maxSteps = settings.maxAgentSteps,
                    lastThought = "Scanning active screen…",
                    lastAction = "Initializing agent",
                    userPromptQuestion = null,
                    isSensitivePrompt = false,
                    summary = ""
                )
            }
            if (settings.voiceRepliesEnabled) {
                tts.speak("On it. Starting task.")
            }

            try {
                runLoop(taskId)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                failTask(taskId, "Agent stopped safely: ${e.localizedMessage ?: "unexpected error"}")
            }
        }
    }

    fun pauseTask() {
        paused = true
        GhostlyRuntimeBus.updateAgent { it.copy(status = AgentRunStatus.PAUSED, lastAction = "Paused by you") }
        activeTaskId?.let { id ->
            scope.launch {
                repository.updateTask(id, "PAUSED", "Paused", currentStep, GhostlyRuntimeBus.agent.value.activeProvider)
            }
        }
    }

    fun resumeTask() {
        if (activeTaskId == null) return
        paused = false
        waitingForUser = false
        GhostlyRuntimeBus.updateAgent {
            it.copy(status = AgentRunStatus.RUNNING, userPromptQuestion = null, lastAction = "Resuming…")
        }
    }

    fun submitUserConfirmation(reply: String = "Continue") {
        pendingUserReply = reply.trim().ifEmpty { "Confirmed by user" }
        waitingForUser = false
        paused = false
        GhostlyRuntimeBus.updateAgent {
            it.copy(status = AgentRunStatus.RUNNING, userPromptQuestion = null, isSensitivePrompt = false)
        }
    }

    fun stopTask() {
        runJob?.cancel()
        runJob = null
        paused = false
        waitingForUser = false
        val id = activeTaskId
        activeTaskId = null
        if (id != null) {
            scope.launch {
                repository.updateTask(
                    taskId = id,
                    status = "STOPPED",
                    summary = "Stopped by user at step $currentStep",
                    stepCount = currentStep,
                    provider = GhostlyRuntimeBus.agent.value.activeProvider
                )
            }
        }
        GhostlyRuntimeBus.updateAgent {
            if (it.status == AgentRunStatus.RUNNING || it.status == AgentRunStatus.PAUSED || it.status == AgentRunStatus.WAITING_USER) {
                it.copy(
                    status = AgentRunStatus.STOPPED,
                    lastAction = "Stopped",
                    userPromptQuestion = null,
                    summary = "Task stopped by you."
                )
            } else {
                it
            }
        }
    }

    private suspend fun runLoop(taskId: Long) {
        val maxSteps = settingsProvider().maxAgentSteps.coerceIn(8, 30)

        while (currentStep < maxSteps) {
            currentCoroutineContext().ensureActive()
            while (paused || waitingForUser) {
                currentCoroutineContext().ensureActive()
                delay(280)
            }

            val service = GhostlyAccessibilityService.instance
            if (service == null) {
                failTask(taskId, "Accessibility service disconnected.")
                return
            }

            currentStep++
            val settings = settingsProvider()
            pendingUserReply?.let { reply ->
                historyLines.add("USER_CONFIRMED: $reply")
                pendingUserReply = null
            }

            val snapshot = service.captureScreenSnapshot()
            val screenshotBytes = if (
                settings.agentScreenshotVisionEnabled &&
                settings.hasGeminiKey &&
                (snapshot.nodes.size < 10 || snapshot.packageName.contains("vending"))
            ) {
                service.captureScreenshotJpeg()
            } else {
                null
            }

            GhostlyRuntimeBus.updateAgent {
                it.copy(
                    status = AgentRunStatus.RUNNING,
                    currentStep = currentStep,
                    activePackage = snapshot.packageName,
                    lastThought = "Thinking with ${settings.engineMode.label}…"
                )
            }

            val decisionResult = aiRouter.decideNextAgentStep(
                settings = settings,
                goal = currentGoal,
                historyText = historyLines.takeLast(12).joinToString("\n"),
                screenPackage = snapshot.packageName,
                uiTreeText = snapshot.serializedTree,
                stepIndex = currentStep,
                screenshotJpeg = screenshotBytes
            )

            currentCoroutineContext().ensureActive()

            val decision = when (decisionResult) {
                is AiResult.Success -> decisionResult.value
                is AiResult.Error -> {
                    repository.addStep(taskId, currentStep, "error", decisionResult.message, "Model request failed", "ERROR")
                    failTask(taskId, decisionResult.message)
                    return
                }
            }

            GhostlyRuntimeBus.updateAgent {
                it.copy(
                    lastThought = decision.thought,
                    lastAction = decision.actionLabel,
                    activeProvider = decision.provider
                )
            }

            when (val action = decision.action) {
                is AgentAction.Done -> {
                    repository.addStep(taskId, currentStep, "done", action.summary, decision.thought, "OK")
                    repository.updateTask(taskId, "COMPLETED", action.summary, currentStep, decision.provider)
                    GhostlyRuntimeBus.updateAgent {
                        it.copy(status = AgentRunStatus.COMPLETED, summary = action.summary, lastAction = "Done")
                    }
                    GhostlyRuntimeBus.updateAssistant {
                        it.copy(latestReply = action.summary, latestProvider = decision.provider, statusLine = "Task completed")
                    }
                    if (settings.voiceRepliesEnabled) tts.speak(action.summary)
                    activeTaskId = null
                    return
                }

                is AgentAction.AskUser -> {
                    pauseForUser(taskId, action.question, decision.thought, decision.provider, true)
                }

                is AgentAction.OpenApp -> {
                    val ok = service.openApp(action.target)
                    recordOutcome(taskId, "open_app", action.target, decision.thought, ok)
                    delay(1700)
                }

                is AgentAction.PlayStoreSearch -> {
                    val ok = service.openPlayStoreSearch(action.query)
                    recordOutcome(taskId, "play_store_search", action.query, decision.thought, ok)
                    delay(2400)
                }

                is AgentAction.TapNode -> {
                    val node = snapshot.nodes.firstOrNull { it.id == action.nodeId }
                    val guardReason = if (settings.confirmSensitiveActions && node != null) {
                        SensitiveActionGuard.sensitiveTapReason(node.label, node.resourceId)
                    } else null
                    if (guardReason != null) {
                        pauseForUser(taskId, guardReason, decision.thought, decision.provider, true)
                    } else {
                        val ok = service.clickNode(action.nodeId)
                        recordOutcome(taskId, "tap_node", "Node #${action.nodeId}", decision.thought, ok)
                        delay(1400)
                    }
                }

                is AgentAction.TapCoordinates -> {
                    val ok = service.tapAt(action.x, action.y)
                    recordOutcome(taskId, "tap_xy", "(${action.x.toInt()}, ${action.y.toInt()})", decision.thought, ok)
                    delay(1400)
                }

                is AgentAction.TypeText -> {
                    val node = if (action.nodeId != null) {
                        snapshot.nodes.firstOrNull { it.id == action.nodeId }
                    } else {
                        snapshot.nodes.firstOrNull { it.isEditable }
                    }
                    val guardReason = if (settings.confirmSensitiveActions && node != null) {
                        SensitiveActionGuard.sensitiveTypingReason(node.isPassword, node.label, node.resourceId)
                    } else if (node?.isPassword == true) {
                        SensitiveActionGuard.sensitiveTypingReason(true, node.label, node.resourceId)
                    } else null

                    if (guardReason != null) {
                        pauseForUser(taskId, guardReason, decision.thought, decision.provider, true)
                    } else {
                        val ok = service.typeText(action.nodeId, action.text, action.submit)
                        recordOutcome(taskId, "type_text", action.text.take(36), decision.thought, ok)
                        delay(1200)
                    }
                }

                is AgentAction.Scroll -> {
                    val ok = service.scroll(action.direction)
                    recordOutcome(taskId, "scroll", action.direction, decision.thought, ok)
                    delay(1200)
                }

                is AgentAction.GlobalAction -> {
                    val ok = service.executeGlobal(action.name)
                    recordOutcome(taskId, "global_action", action.name, decision.thought, ok)
                    delay(1200)
                }

                is AgentAction.Wait -> {
                    historyLines.add("[$currentStep] wait(${action.ms}ms)")
                    repository.addStep(taskId, currentStep, "wait", "${action.ms / 1000.0}s", decision.thought, "OK")
                    delay(action.ms)
                }

                is AgentAction.Unknown -> {
                    recordOutcome(taskId, "unknown", action.raw.take(80), decision.thought, false)
                    delay(900)
                }
            }

            if (repeatedFailureCount >= 3) {
                failTask(taskId, "Paused after repeated identical action failures. Try scrolling or clarifying the goal.")
                return
            }
        }

        failTask(taskId, "Reached maximum step limit ($maxSteps). Raise the limit in Settings or narrow your task.")
    }

    private suspend fun pauseForUser(
        taskId: Long,
        question: String,
        thought: String,
        provider: String,
        sensitive: Boolean
    ) {
        repository.addStep(taskId, currentStep, "ask_user", question, thought, "WAITING")
        repository.updateTask(taskId, "WAITING_USER", question, currentStep, provider)
        waitingForUser = true
        GhostlyRuntimeBus.updateAgent {
            it.copy(
                status = AgentRunStatus.WAITING_USER,
                userPromptQuestion = question,
                isSensitivePrompt = sensitive
            )
        }
        if (settingsProvider().voiceRepliesEnabled) tts.speak(question)
    }

    private suspend fun recordOutcome(
        taskId: Long,
        actionType: String,
        detail: String,
        thought: String,
        ok: Boolean
    ) {
        val signature = "$actionType|$detail"
        if (!ok) {
            if (signature == lastFailedSignature) {
                repeatedFailureCount++
            } else {
                lastFailedSignature = signature
                repeatedFailureCount = 1
            }
        } else {
            lastFailedSignature = ""
            repeatedFailureCount = 0
        }
        historyLines.add("[$currentStep] $actionType($detail) -> ${if (ok) "ok" else "failed"}")
        repository.addStep(taskId, currentStep, actionType, detail, thought, if (ok) "OK" else "ERROR")
    }

    private suspend fun failTask(taskId: Long, reason: String) {
        repository.updateTask(taskId, "FAILED", reason, currentStep, GhostlyRuntimeBus.agent.value.activeProvider)
        GhostlyRuntimeBus.updateAgent {
            it.copy(
                status = AgentRunStatus.FAILED,
                summary = reason,
                lastAction = "Stopped",
                userPromptQuestion = null
            )
        }
        activeTaskId = null
    }
}
