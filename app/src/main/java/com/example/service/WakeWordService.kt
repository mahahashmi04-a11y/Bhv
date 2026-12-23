package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.GhostlyApplication
import com.example.MainActivity
import com.example.R
import com.example.core.GhostlyRuntimeBus
import com.example.core.WakeWordMatcher
import com.example.network.AiResult
import com.example.network.ChatTurn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class WakeWordService : Service() {

    companion object {
        const val ACTION_START = "com.example.action.WAKE_START"
        const val ACTION_STOP = "com.example.action.WAKE_STOP"
        const val ACTION_TRIGGER_COMMAND = "com.example.action.WAKE_TRIGGER_COMMAND"
        const val ACTION_REFRESH_NOTIF = "com.example.action.WAKE_REFRESH_NOTIF"
        private const val NOTIFICATION_ID = 1001
        private const val WAKE_COOLDOWN_MS = 2500L

        fun start(context: Context) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                GhostlyRuntimeBus.updateAssistant {
                    it.copy(errorLine = "Grant Microphone permission to enable wake word listening.")
                }
                return
            }
            val intent = Intent(context, WakeWordService::class.java).setAction(ACTION_START)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, WakeWordService::class.java))
            }
            GhostlyRuntimeBus.updateAssistant {
                it.copy(
                    isWakeServiceActive = false,
                    isWakeListening = false,
                    isCommandListening = false,
                    statusLine = "Standing by"
                )
            }
        }

        fun refreshNotification(context: Context) {
            if (!GhostlyRuntimeBus.assistant.value.isWakeServiceActive) return
            runCatching {
                context.startService(Intent(context, WakeWordService::class.java).setAction(ACTION_REFRESH_NOTIF))
            }
        }

        fun listenForCommandNow(context: Context) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                GhostlyRuntimeBus.updateAssistant {
                    it.copy(errorLine = "Grant Microphone permission to speak to Ghostly.")
                }
                return
            }
            val intent = Intent(context, WakeWordService::class.java).setAction(ACTION_TRIGGER_COMMAND)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var recognizer: SpeechRecognizer? = null
    private var running = false
    private var commandMode = false
    private var lastWakeTriggerMs = 0L

    private val restartRunnable = Runnable {
        if (running) startListeningCycle()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!hasMicPermission()) {
            stopSelf()
            return
        }
        startForegroundSafely()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!hasMicPermission()) {
            GhostlyRuntimeBus.updateAssistant {
                it.copy(isWakeServiceActive = false, errorLine = "Microphone permission required for listening.")
            }
            stopSelf()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_STOP -> {
                running = false
                GhostlyRuntimeBus.updateAssistant {
                    it.copy(isWakeServiceActive = false, isWakeListening = false, isCommandListening = false, statusLine = "Standing by")
                }
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_REFRESH_NOTIF -> {
                startForegroundSafely()
                getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, buildNotification())
            }

            ACTION_TRIGGER_COMMAND -> {
                running = true
                commandMode = true
                startForegroundSafely()
                (application as GhostlyApplication).tts.stop()
                val phrase = (application as GhostlyApplication).currentSettings.activeWakePhrase
                GhostlyRuntimeBus.notifyWakeTriggered(phrase)
                restartListeningSoon(180L)
            }

            else -> {
                running = true
                commandMode = false
                startForegroundSafely()
                val phrase = (application as GhostlyApplication).currentSettings.activeWakePhrase
                GhostlyRuntimeBus.updateAssistant {
                    it.copy(isWakeServiceActive = true, statusLine = "Listening for \"$phrase\"", errorLine = null)
                }
                if (SpeechRecognizer.isRecognitionAvailable(this)) {
                    restartListeningSoon(250L)
                } else {
                    GhostlyRuntimeBus.updateAssistant {
                        it.copy(errorLine = "Speech recognition service unavailable on this device.")
                    }
                }
            }
        }
        return START_STICKY
    }

    private fun hasMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }

    private fun startForegroundSafely() {
        val notif = buildNotification()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                )
            } else {
                startForeground(NOTIFICATION_ID, notif)
            }
        }
    }

    private fun buildNotification(): Notification {
        val phrase = (application as GhostlyApplication).currentSettings.activeWakePhrase
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, WakeWordService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, GhostlyApplication.CHANNEL_WAKE)
            .setSmallIcon(R.drawable.ic_stat_ghostly)
            .setContentTitle("Ghostly is listening")
            .setContentText("Say \"$phrase\" anytime to summon popup")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun restartListeningSoon(delayMs: Long) {
        handler.removeCallbacks(restartRunnable)
        handler.postDelayed(restartRunnable, delayMs)
    }

    private fun startListeningCycle() {
        if (!running || !hasMicPermission()) return
        // Avoid hearing Ghostly's own TTS speech (echo loop prevention)
        if (!commandMode && GhostlyRuntimeBus.assistant.value.isSpeaking) {
            restartListeningSoon(700L)
            return
        }
        handler.post {
            runCatching {
                recognizer?.destroy()
                recognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                    setRecognitionListener(listener)
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
                }
                recognizer?.startListening(intent)
                GhostlyRuntimeBus.updateAssistant {
                    it.copy(
                        isWakeServiceActive = true,
                        isWakeListening = !commandMode,
                        isCommandListening = commandMode
                    )
                }
            }.onFailure {
                restartListeningSoon(1800L)
            }
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}

        override fun onError(error: Int) {
            if (!running) return
            if (commandMode && error == SpeechRecognizer.ERROR_NO_MATCH) {
                commandMode = false
                GhostlyRuntimeBus.updateAssistant { it.copy(isCommandListening = false) }
            }
            val delay = when (error) {
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 1400L
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> 5000L
                else -> 700L
            }
            restartListeningSoon(delay)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (!commandMode && GhostlyRuntimeBus.assistant.value.isSpeaking) return
            val texts = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            val best = texts.firstOrNull().orEmpty()
            if (best.isBlank()) return

            val targetPhrase = (application as GhostlyApplication).currentSettings.activeWakePhrase
            if (commandMode) {
                GhostlyRuntimeBus.updateAssistant { it.copy(partialTranscript = best) }
            } else if (WakeWordMatcher.matches(best, targetPhrase)) {
                triggerWake(best, allowImmediateCommand = false)
            }
        }

        override fun onResults(results: Bundle?) {
            if (!commandMode && GhostlyRuntimeBus.assistant.value.isSpeaking) {
                restartListeningSoon(700L)
                return
            }
            val texts = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            val best = texts.firstOrNull().orEmpty()
            val targetPhrase = (application as GhostlyApplication).currentSettings.activeWakePhrase

            if (commandMode) {
                commandMode = false
                if (best.isNotBlank()) {
                    handleCommandText(best)
                } else {
                    GhostlyRuntimeBus.updateAssistant { it.copy(isCommandListening = false) }
                }
                restartListeningSoon(900L)
            } else {
                val matched = texts.firstOrNull { WakeWordMatcher.matches(it, targetPhrase) }
                if (matched != null) {
                    triggerWake(matched, allowImmediateCommand = true)
                }
                restartListeningSoon(600L)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun triggerWake(heardText: String, allowImmediateCommand: Boolean) {
        val now = System.currentTimeMillis()
        if (now - lastWakeTriggerMs < WAKE_COOLDOWN_MS) return
        lastWakeTriggerMs = now

        val phrase = (application as GhostlyApplication).currentSettings.activeWakePhrase
        pulseHaptic()
        (application as GhostlyApplication).tts.stop()
        commandMode = true
        GhostlyRuntimeBus.notifyWakeTriggered(phrase)
        if (Settings.canDrawOverlays(this)) {
            GhostlyOverlayService.showExpanded(this)
        }
        if (allowImmediateCommand) {
            val trailing = WakeWordMatcher.stripWakePhrase(heardText, phrase)
            if (trailing.length > 4) {
                commandMode = false
                handleCommandText(trailing)
            }
        }
    }

    private fun handleCommandText(command: String) {
        val app = application as GhostlyApplication
        val settings = app.currentSettings
        GhostlyRuntimeBus.updateAssistant {
            it.copy(
                partialTranscript = command,
                isCommandListening = false,
                isThinking = true,
                statusLine = "Processing command…"
            )
        }

        if (WakeWordMatcher.looksLikeDeviceTask(command) && GhostlyAccessibilityService.instance != null) {
            GhostlyRuntimeBus.updateAssistant {
                it.copy(isThinking = false, latestReply = "Starting device task: $command", latestProvider = "Agent")
            }
            app.agentController.startTask(command)
            return
        }

        serviceScope.launch {
            val recentTurns = runCatching {
                app.repository.messages.first()
                    .takeLast(6)
                    .map { ChatTurn(role = it.role, content = it.content) }
            }.getOrDefault(emptyList())

            app.repository.addMessage("user", command, "Voice")
            when (val res = app.aiRouter.chat(settings, command, history = recentTurns)) {
                is AiResult.Success -> {
                    app.repository.addMessage("assistant", res.value.text, res.value.provider)
                    GhostlyRuntimeBus.updateAssistant {
                        it.copy(
                            isThinking = false,
                            latestReply = res.value.text,
                            latestProvider = res.value.provider,
                            statusLine = "Listening for \"${settings.activeWakePhrase}\"",
                            errorLine = null
                        )
                    }
                    if (settings.voiceRepliesEnabled) {
                        app.tts.speak(res.value.text)
                    }
                }
                is AiResult.Error -> {
                    GhostlyRuntimeBus.updateAssistant {
                        it.copy(
                            isThinking = false,
                            latestReply = res.message,
                            statusLine = "Listening for \"${settings.activeWakePhrase}\"",
                            errorLine = res.message
                        )
                    }
                }
            }
        }
    }

    private fun pulseHaptic() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(55, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(55)
            }
        }
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        recognizer = null
        serviceScope.cancel()
        GhostlyRuntimeBus.updateAssistant {
            it.copy(isWakeServiceActive = false, isWakeListening = false, isCommandListening = false)
        }
        super.onDestroy()
    }
}
