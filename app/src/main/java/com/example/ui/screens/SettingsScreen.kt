package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.PermissionSnapshot
import com.example.data.AvailableModels
import com.example.data.EngineMode
import com.example.data.GhostlySettings
import com.example.data.WakeWordPreset
import com.example.network.ConnectionTestResult
import com.example.ui.components.SpectralGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.EtherealViolet
import com.example.ui.theme.GhostHairline
import com.example.ui.theme.GhostIce
import com.example.ui.theme.GhostMist
import com.example.ui.theme.GhostObsidian
import com.example.ui.theme.GhostSurfaceElevated
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalRose
import com.example.ui.theme.SpectralCyan

@Composable
fun SettingsScreen(
    settings: GhostlySettings,
    permissions: PermissionSnapshot,
    geminiTest: ConnectionTestResult?,
    groqTest: ConnectionTestResult?,
    isTestingGemini: Boolean,
    isTestingGroq: Boolean,
    onSaveGeminiKey: (String) -> Unit,
    onSaveGroqKey: (String) -> Unit,
    onTestGeminiKey: (String) -> Unit,
    onTestGroqKey: (String) -> Unit,
    onSelectGeminiModel: (String) -> Unit,
    onSelectGroqModel: (String) -> Unit,
    onSelectGroqVisionModel: (String) -> Unit,
    onSelectEngineMode: (EngineMode) -> Unit,
    onSelectWakeWord: (WakeWordPreset, String?) -> Unit,
    onToggleWakeService: (Boolean) -> Unit,
    onToggleVoiceReplies: (Boolean) -> Unit,
    onTestVoice: () -> Unit,
    onTogglePopupCamera: (Boolean) -> Unit,
    onToggleConfirmSensitive: (Boolean) -> Unit,
    onToggleAgentScreenshotVision: (Boolean) -> Unit,
    onChangeMaxAgentSteps: (Int) -> Unit,
    onRequestMic: () -> Unit,
    onRequestCamera: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenAccessibilityDisclosure: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onShowOverlayNow: () -> Unit,
    onHideOverlayNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    var geminiInput by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var groqInput by remember(settings.groqApiKey) { mutableStateOf(settings.groqApiKey) }
    var showGemini by remember { mutableStateOf(false) }
    var showGroq by remember { mutableStateOf(false) }
    var customWakeInput by remember(settings.customWakeWord) { mutableStateOf(settings.customWakeWord) }
    var savedBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(savedBanner) {
        if (savedBanner != null) {
            kotlinx.coroutines.delay(2600)
            savedBanner = null
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(GhostObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Settings", style = MaterialTheme.typography.headlineLarge, color = GhostIce)
                Text("Encrypted API vault, wake word & full device permissions", style = MaterialTheme.typography.bodySmall, color = GhostMist)
            }
        }

        // API KEY VAULT
        item {
            SpectralGlassCard(
                borderBrush = Brush.linearGradient(listOf(SpectralCyan.copy(alpha = 0.6f), EtherealViolet.copy(alpha = 0.45f)))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = SpectralCyan, modifier = Modifier.size(20.dp))
                        Text("API Key Vault", style = MaterialTheme.typography.titleLarge, color = GhostIce)
                    }
                    StatusPill(label = "AES-256", color = SignalEmerald)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Keys are stored on-device using Android Keystore encryption and never logged.",
                    style = MaterialTheme.typography.bodySmall,
                    color = GhostMist
                )

                Spacer(Modifier.height(14.dp))

                // Gemini Key
                Text("GEMINI API KEY", style = MaterialTheme.typography.labelMedium, color = SpectralCyan)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = geminiInput,
                    onValueChange = { geminiInput = it },
                    placeholder = { Text("AIza…", style = MaterialTheme.typography.bodyMedium) },
                    singleLine = true,
                    visualTransformation = if (showGemini) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (geminiInput.isNotEmpty()) {
                                IconButton(onClick = {
                                    geminiInput = ""
                                    onSaveGeminiKey("")
                                    savedBanner = "Gemini key cleared"
                                }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear Gemini key", tint = GhostMist)
                                }
                            }
                            IconButton(onClick = { showGemini = !showGemini }) {
                                Icon(
                                    if (showGemini) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle Gemini key visibility",
                                    tint = GhostMist
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_gemini_key_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpectralCyan,
                        unfocusedBorderColor = GhostHairline,
                        focusedContainerColor = GhostObsidian,
                        unfocusedContainerColor = GhostObsidian,
                        focusedTextColor = GhostIce,
                        unfocusedTextColor = GhostIce
                    )
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            onSaveGeminiKey(geminiInput)
                            savedBanner = "Gemini key saved securely"
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SpectralCyan, contentColor = GhostObsidian),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_save_gemini_button")
                    ) { Text("Save Gemini") }
                    OutlinedButton(
                        onClick = { onTestGeminiKey(geminiInput) },
                        enabled = !isTestingGemini,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SpectralCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_test_gemini_button")
                    ) {
                        if (isTestingGemini) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = SpectralCyan)
                        } else {
                            Text("Test Key", color = SpectralCyan)
                        }
                    }
                }
                geminiTest?.let { res ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = res.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (res.success) SignalEmerald else SignalRose
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AvailableModels.geminiModels.forEach { model ->
                        FilterChip(
                            selected = settings.geminiModel == model,
                            onClick = { onSelectGeminiModel(model) },
                            label = { Text(model, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SpectralCyan.copy(alpha = 0.2f),
                                selectedLabelColor = SpectralCyan
                            )
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Groq Key
                Text("GROQ API KEY", style = MaterialTheme.typography.labelMedium, color = EtherealViolet)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = groqInput,
                    onValueChange = { groqInput = it },
                    placeholder = { Text("gsk_…", style = MaterialTheme.typography.bodyMedium) },
                    singleLine = true,
                    visualTransformation = if (showGroq) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (groqInput.isNotEmpty()) {
                                IconButton(onClick = {
                                    groqInput = ""
                                    onSaveGroqKey("")
                                    savedBanner = "Groq key cleared"
                                }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear Groq key", tint = GhostMist)
                                }
                            }
                            IconButton(onClick = { showGroq = !showGroq }) {
                                Icon(
                                    if (showGroq) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle Groq key visibility",
                                    tint = GhostMist
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_groq_key_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EtherealViolet,
                        unfocusedBorderColor = GhostHairline,
                        focusedContainerColor = GhostObsidian,
                        unfocusedContainerColor = GhostObsidian,
                        focusedTextColor = GhostIce,
                        unfocusedTextColor = GhostIce
                    )
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            onSaveGroqKey(groqInput)
                            savedBanner = "Groq key saved securely"
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EtherealViolet, contentColor = GhostIce),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_save_groq_button")
                    ) { Text("Save Groq") }
                    OutlinedButton(
                        onClick = { onTestGroqKey(groqInput) },
                        enabled = !isTestingGroq,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EtherealViolet.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_test_groq_button")
                    ) {
                        if (isTestingGroq) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = EtherealViolet)
                        } else {
                            Text("Test Key", color = EtherealViolet)
                        }
                    }
                }
                groqTest?.let { res ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = res.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (res.success) SignalEmerald else SignalRose
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AvailableModels.groqTextModels.forEach { model ->
                        FilterChip(
                            selected = settings.groqModel == model,
                            onClick = { onSelectGroqModel(model) },
                            label = { Text(model, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EtherealViolet.copy(alpha = 0.25f),
                                selectedLabelColor = GhostIce
                            )
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("GROQ VISION MODEL", style = MaterialTheme.typography.labelSmall, color = GhostMist)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AvailableModels.groqVisionModels.forEach { model ->
                        FilterChip(
                            selected = settings.groqVisionModel == model,
                            onClick = { onSelectGroqVisionModel(model) },
                            label = { Text(model.substringAfterLast("/"), style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EtherealViolet.copy(alpha = 0.25f),
                                selectedLabelColor = GhostIce
                            )
                        )
                    }
                }

                savedBanner?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = SignalEmerald)
                }

                Spacer(Modifier.height(14.dp))
                Text("AI ROUTING MODE", style = MaterialTheme.typography.labelMedium, color = GhostMist)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    EngineMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.engineMode == mode,
                            onClick = { onSelectEngineMode(mode) },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SpectralCyan.copy(alpha = 0.2f),
                                selectedLabelColor = SpectralCyan
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Text(settings.engineMode.subtitle, style = MaterialTheme.typography.bodySmall, color = GhostMist)
            }
        }

        // WAKE WORD ENGINE
        item {
            SpectralGlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = SpectralCyan, modifier = Modifier.size(20.dp))
                    Text("Wake Word", style = MaterialTheme.typography.titleLarge, color = GhostIce)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Default is \"Hey Ghostly\". Switch anytime to \"Hey Jarvis\" or your own phrase.",
                    style = MaterialTheme.typography.bodySmall,
                    color = GhostMist
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    WakeWordPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.wakeWordPreset == preset,
                            onClick = { onSelectWakeWord(preset, if (preset == WakeWordPreset.CUSTOM) customWakeInput else null) },
                            label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SpectralCyan.copy(alpha = 0.22f),
                                selectedLabelColor = SpectralCyan
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (settings.wakeWordPreset == WakeWordPreset.CUSTOM) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = customWakeInput,
                            onValueChange = { customWakeInput = it },
                            placeholder = { Text("Custom wake phrase") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SpectralCyan,
                                unfocusedBorderColor = GhostHairline,
                                focusedTextColor = GhostIce,
                                unfocusedTextColor = GhostIce
                            )
                        )
                        Button(
                            onClick = { onSelectWakeWord(WakeWordPreset.CUSTOM, customWakeInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = SpectralCyan, contentColor = GhostObsidian),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Set") }
                    }
                }

                Spacer(Modifier.height(12.dp))
                SettingSwitchRow(
                    title = "Background wake listening",
                    subtitle = "Keeps mic active in foreground service",
                    checked = settings.wakeWordEnabled,
                    onCheckedChange = onToggleWakeService
                )
                SettingSwitchRow(
                    title = "Spoken voice replies",
                    subtitle = "Read Ghostly answers aloud via TTS",
                    checked = settings.voiceRepliesEnabled,
                    onCheckedChange = onToggleVoiceReplies
                )
                OutlinedButton(
                    onClick = onTestVoice,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GhostHairline),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_test_voice_button")
                ) {
                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = SpectralCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Test Voice Output", color = GhostIce)
                }
            }
        }

        // FLOATING POPUP & SAFETY
        item {
            SpectralGlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Layers, contentDescription = null, tint = EtherealViolet, modifier = Modifier.size(20.dp))
                    Text("Popup, Agent & Safety", style = MaterialTheme.typography.titleLarge, color = GhostIce)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onShowOverlayNow,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SpectralCyan, contentColor = GhostObsidian),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_show_overlay_button")
                    ) { Text("Show Overlay") }
                    OutlinedButton(
                        onClick = onHideOverlayNow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GhostHairline),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_hide_overlay_button")
                    ) { Text("Hide Overlay", color = GhostIce) }
                }
                Spacer(Modifier.height(10.dp))
                SettingSwitchRow(
                    title = "Camera vision in popup",
                    subtitle = "Allow instant See & Ask capture",
                    checked = settings.popupCameraPreviewEnabled,
                    onCheckedChange = onTogglePopupCamera
                )
                SettingSwitchRow(
                    title = "Screenshot vision for agent",
                    subtitle = "Attach screen snapshots for Play Store & complex UIs",
                    checked = settings.agentScreenshotVisionEnabled,
                    onCheckedChange = onToggleAgentScreenshotVision
                )
                SettingSwitchRow(
                    title = "Pause for sensitive actions",
                    subtitle = "Ask before passwords, OTPs, payments & deletions",
                    checked = settings.confirmSensitiveActions,
                    onCheckedChange = onToggleConfirmSensitive
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Max Agent Steps: ${settings.maxAgentSteps}",
                    style = MaterialTheme.typography.titleSmall,
                    color = GhostIce
                )
                Slider(
                    value = settings.maxAgentSteps.toFloat(),
                    onValueChange = { onChangeMaxAgentSteps(it.toInt()) },
                    valueRange = 8f..30f,
                    steps = 21,
                    colors = SliderDefaults.colors(
                        thumbColor = SpectralCyan,
                        activeTrackColor = SpectralCyan,
                        inactiveTrackColor = GhostHairline
                    )
                )
            }
        }

        // PERMISSIONS & FULL DEVICE ACCESS
        item {
            SpectralGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = SignalEmerald, modifier = Modifier.size(20.dp))
                        Text("Device Access", style = MaterialTheme.typography.titleLarge, color = GhostIce)
                    }
                    StatusPill(
                        label = "${permissions.readyCount}/${permissions.totalCount} Ready",
                        color = if (permissions.readyCount == permissions.totalCount) SignalEmerald else SignalAmber
                    )
                }
                Spacer(Modifier.height(10.dp))
                PermissionRow(
                    icon = Icons.Rounded.Mic,
                    title = "Microphone",
                    subtitle = "Wake word & voice commands",
                    granted = permissions.hasMic,
                    onAction = onRequestMic
                )
                PermissionRow(
                    icon = Icons.Rounded.CameraAlt,
                    title = "Camera",
                    subtitle = "Live vision so Ghostly can see",
                    granted = permissions.hasCamera,
                    onAction = onRequestCamera
                )
                PermissionRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Notifications",
                    subtitle = "Background listener & overlay status",
                    granted = permissions.hasNotifications,
                    onAction = onRequestNotifications
                )
                PermissionRow(
                    icon = Icons.Rounded.Layers,
                    title = "Draw Over Other Apps",
                    subtitle = "Bottom-right popup over Play Store & apps",
                    granted = permissions.hasOverlay,
                    onAction = onOpenOverlaySettings
                )
                PermissionRow(
                    icon = Icons.Rounded.AccessibilityNew,
                    title = "Accessibility Task Agent",
                    subtitle = "Taps, typing, scrolling & full app automation",
                    granted = permissions.hasAccessibility,
                    onAction = onOpenAccessibilityDisclosure
                )
                PermissionRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = "Unrestricted Battery",
                    subtitle = "Prevents OS from pausing wake listening",
                    granted = permissions.ignoringBatteryOptimizations,
                    onAction = onOpenBatterySettings
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = GhostIce)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = GhostMist)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = GhostObsidian,
                checkedTrackColor = SpectralCyan,
                uncheckedThumbColor = GhostMist,
                uncheckedTrackColor = GhostSurfaceElevated
            )
        )
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (granted) SignalEmerald else SignalAmber, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = GhostIce)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = GhostMist)
        }
        if (granted) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = "Granted", tint = SignalEmerald, modifier = Modifier.size(22.dp))
        } else {
            OutlinedButton(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.6f)),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Enable", color = SignalAmber, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
