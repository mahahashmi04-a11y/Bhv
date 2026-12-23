package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.core.SpeechTtsManager
import com.example.data.GhostlyRepository
import com.example.data.GhostlySettings
import com.example.data.SettingsRepository
import com.example.data.db.GhostlyDatabase
import com.example.network.DualAiRouter
import com.example.service.DeviceAgentController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class GhostlyApplication : Application() {

    companion object {
        const val CHANNEL_WAKE = "ghostly_wake_channel"
        const val CHANNEL_OVERLAY = "ghostly_overlay_channel"
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var repository: GhostlyRepository
        private set
    lateinit var aiRouter: DualAiRouter
        private set
    lateinit var tts: SpeechTtsManager
        private set
    lateinit var agentController: DeviceAgentController
        private set

    @Volatile
    var currentSettings: GhostlySettings = GhostlySettings()
        private set

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()

        settingsRepository = SettingsRepository(this)
        val db = GhostlyDatabase.getInstance(this)
        repository = GhostlyRepository(db.chatDao(), db.agentDao())
        aiRouter = DualAiRouter()
        tts = SpeechTtsManager(this)
        agentController = DeviceAgentController(
            repository = repository,
            aiRouter = aiRouter,
            tts = tts,
            settingsProvider = { currentSettings }
        )

        appScope.launch {
            settingsRepository.settingsFlow.collectLatest { settings ->
                currentSettings = settings
            }
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_WAKE,
                    getString(R.string.notif_channel_wake_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.notif_channel_wake_desc)
                }
            )
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_OVERLAY,
                    getString(R.string.notif_channel_overlay_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.notif_channel_overlay_desc)
                }
            )
        }
    }

    override fun onTerminate() {
        tts.shutdown()
        super.onTerminate()
    }
}
