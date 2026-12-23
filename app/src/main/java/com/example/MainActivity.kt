package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.PermissionHelper
import com.example.ui.GhostlyViewModel
import com.example.ui.components.BottomRightAssistantPopup
import com.example.ui.screens.AgentScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VisionScreen
import com.example.ui.theme.GhostHairline
import com.example.ui.theme.GhostIce
import com.example.ui.theme.GhostMist
import com.example.ui.theme.GhostObsidian
import com.example.ui.theme.GhostSurface
import com.example.ui.theme.GhostSurfaceElevated
import com.example.ui.theme.GhostlyTheme
import com.example.ui.theme.SpectralCyan

private enum class GhostlyTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("Ghostly", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_home"),
    VISION("Vision", Icons.Rounded.CameraAlt, Icons.Outlined.CameraAlt, "nav_vision"),
    AGENT("Agent", Icons.Rounded.SmartToy, Icons.Outlined.SmartToy, "nav_agent"),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GhostlyTheme {
                GhostlyApp()
            }
        }
    }
}

@Composable
private fun GhostlyApp(viewModel: GhostlyViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val recentSteps by viewModel.recentSteps.collectAsStateWithLifecycle()
    val assistantState by viewModel.assistantState.collectAsStateWithLifecycle()
    val agentState by viewModel.agentState.collectAsStateWithLifecycle()
    val visionState by viewModel.visionState.collectAsStateWithLifecycle()
    val geminiTest by viewModel.geminiTest.collectAsStateWithLifecycle()
    val groqTest by viewModel.groqTest.collectAsStateWithLifecycle()
    val isTestingGemini by viewModel.isTestingGemini.collectAsStateWithLifecycle()
    val isTestingGroq by viewModel.isTestingGroq.collectAsStateWithLifecycle()
    val popupVisible by viewModel.inAppPopupVisible.collectAsStateWithLifecycle()
    val popupExpanded by viewModel.inAppPopupExpanded.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(GhostlyTab.HOME) }
    var showAccessibilityDisclosure by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.refreshPermissions()
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.refreshPermissions()
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.refreshPermissions()
    }

    // Refresh live permission & AccessibilityService state whenever user returns from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(GhostObsidian)
    ) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = GhostObsidian,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = GhostSurface.copy(alpha = 0.96f),
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        GhostlyTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = GhostObsidian,
                                    selectedTextColor = SpectralCyan,
                                    indicatorColor = SpectralCyan,
                                    unselectedIconColor = GhostMist,
                                    unselectedTextColor = GhostMist
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = GhostSurface,
                            header = {}
                        ) {
                            GhostlyTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = GhostObsidian,
                                        selectedTextColor = SpectralCyan,
                                        indicatorColor = SpectralCyan,
                                        unselectedIconColor = GhostMist,
                                        unselectedTextColor = GhostMist
                                    ),
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (currentTab) {
                            GhostlyTab.HOME -> HomeScreen(
                                settings = settings,
                                assistantState = assistantState,
                                permissions = permissions,
                                messages = messages,
                                onSendCommand = { text, forceAgent ->
                                    viewModel.sendCommand(text, forceAgent)
                                },
                                onToggleWakeWord = { enable ->
                                    if (enable && !permissions.hasMic) {
                                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    } else {
                                        viewModel.toggleWakeWordService(context, enable)
                                    }
                                },
                                onListenNow = {
                                    if (!permissions.hasMic) {
                                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    } else {
                                        viewModel.triggerVoiceCommandNow(context)
                                    }
                                },
                                onOpenPopup = { viewModel.showInAppPopup(expanded = true) },
                                onOpenSystemOverlay = { viewModel.launchSystemOverlay(context, expanded = true) },
                                onGoToVision = { currentTab = GhostlyTab.VISION },
                                onGoToAgent = { currentTab = GhostlyTab.AGENT },
                                onGoToSettings = { currentTab = GhostlyTab.SETTINGS },
                                onStopSpeaking = { viewModel.stopSpeaking() },
                                onClearChat = { viewModel.clearChat() }
                            )

                            GhostlyTab.VISION -> VisionScreen(
                                settings = settings,
                                permissions = permissions,
                                visionState = visionState,
                                onRequestCameraPermission = {
                                    cameraLauncher.launch(Manifest.permission.CAMERA)
                                },
                                onToggleFacing = { viewModel.toggleCameraFacing() },
                                onAnalyzeFrame = { q, jpeg ->
                                    viewModel.analyzeCameraFrame(q, jpeg)
                                },
                                onCaptureError = { viewModel.reportVisionError(it) },
                                onClearResult = { viewModel.clearVisionResult() },
                                onGoToSettings = { currentTab = GhostlyTab.SETTINGS }
                            )

                            GhostlyTab.AGENT -> AgentScreen(
                                permissions = permissions,
                                agentState = agentState,
                                tasks = tasks,
                                recentSteps = recentSteps,
                                onStartTask = { goal ->
                                    viewModel.showInAppPopup(expanded = true)
                                    viewModel.startAgentTask(goal)
                                },
                                onPauseTask = { viewModel.pauseAgentTask() },
                                onResumeTask = { viewModel.resumeAgentTask() },
                                onStopTask = { viewModel.stopAgentTask() },
                                onConfirmPrompt = { reply -> viewModel.confirmAgentPrompt(reply) },
                                onOpenAccessibilityDisclosure = { showAccessibilityDisclosure = true },
                                onDeleteTask = { viewModel.deleteTask(it) },
                                onClearHistory = { viewModel.clearTaskHistory() }
                            )

                            GhostlyTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                permissions = permissions,
                                geminiTest = geminiTest,
                                groqTest = groqTest,
                                isTestingGemini = isTestingGemini,
                                isTestingGroq = isTestingGroq,
                                onSaveGeminiKey = { viewModel.saveGeminiKey(it) },
                                onSaveGroqKey = { viewModel.saveGroqKey(it) },
                                onTestGeminiKey = { viewModel.testGeminiKey(it) },
                                onTestGroqKey = { viewModel.testGroqKey(it) },
                                onSelectGeminiModel = { viewModel.setGeminiModel(it) },
                                onSelectGroqModel = { viewModel.setGroqModel(it) },
                                onSelectGroqVisionModel = { viewModel.setGroqVisionModel(it) },
                                onSelectEngineMode = { viewModel.setEngineMode(it) },
                                onSelectWakeWord = { preset, custom -> viewModel.setWakeWordPreset(preset, custom) },
                                onToggleWakeService = { enable ->
                                    if (enable && !permissions.hasMic) {
                                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    } else {
                                        viewModel.toggleWakeWordService(context, enable)
                                    }
                                },
                                onToggleVoiceReplies = { viewModel.setVoiceReplies(it) },
                                onTestVoice = { viewModel.testVoiceOutput() },
                                onTogglePopupCamera = { viewModel.setPopupCameraPreview(it) },
                                onToggleConfirmSensitive = { viewModel.setConfirmSensitiveActions(it) },
                                onToggleAgentScreenshotVision = { viewModel.setAgentScreenshotVision(it) },
                                onChangeMaxAgentSteps = { viewModel.setMaxAgentSteps(it) },
                                onRequestMic = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                onRequestCamera = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                                onRequestNotifications = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onOpenOverlaySettings = { PermissionHelper.openOverlaySettings(context) },
                                onOpenAccessibilityDisclosure = { showAccessibilityDisclosure = true },
                                onOpenBatterySettings = { PermissionHelper.openBatteryOptimizationSettings(context) },
                                onShowOverlayNow = { viewModel.launchSystemOverlay(context, expanded = true) },
                                onHideOverlayNow = { viewModel.hideSystemOverlay(context) }
                            )
                        }
                    }
                }

                // Gemini-style Bottom-Right Floating Assistant Popup (in-app live overlay)
                AnimatedVisibility(
                    visible = popupVisible,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 14.dp)
                ) {
                    BottomRightAssistantPopup(
                        expanded = popupExpanded,
                        assistantState = assistantState,
                        agentState = agentState,
                        wakePhrase = settings.activeWakePhrase,
                        onToggleExpanded = { viewModel.setInAppPopupExpanded(it) },
                        onDismiss = { viewModel.hideInAppPopup() },
                        onMicClick = {
                            if (!permissions.hasMic) {
                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } else {
                                viewModel.triggerVoiceCommandNow(context)
                            }
                        },
                        onVisionClick = {
                            viewModel.setInAppPopupExpanded(false)
                            currentTab = GhostlyTab.VISION
                        },
                        onSendText = { viewModel.sendCommand(it, false) },
                        onConfirmAgent = { viewModel.confirmAgentPrompt(it) },
                        onStopAgent = { viewModel.stopAgentTask() },
                        onLaunchSystemOverlay = { viewModel.launchSystemOverlay(context, expanded = true) }
                    )
                }
            }
        }
    }

    // Prominent Accessibility Disclosure Dialog (Play Policy Transparent Consent)
    if (showAccessibilityDisclosure) {
        AlertDialog(
            onDismissRequest = { showAccessibilityDisclosure = false },
            containerColor = GhostSurfaceElevated,
            titleContentColor = GhostIce,
            textContentColor = GhostMist,
            title = { Text("Ghostly Task Agent Disclosure") },
            text = {
                Text(
                    "To perform multi-step tasks you request (like searching Play Store, tapping Install, opening apps, scrolling, and typing), Ghostly uses Android's AccessibilityService API to read on-screen UI controls and execute taps/gestures.\n\n" +
                        "• Runs only when you explicitly start a task.\n" +
                        "• Pauses for your confirmation before passwords, sign-up details, or payments.\n" +
                        "• You can stop any task immediately from the popup or Agent screen."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAccessibilityDisclosure = false
                        PermissionHelper.openAccessibilitySettings(context)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SpectralCyan, contentColor = GhostObsidian)
                ) {
                    Text("Open Accessibility Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccessibilityDisclosure = false }) {
                    Text("Not Now", color = GhostMist)
                }
            }
        )
    }
}
