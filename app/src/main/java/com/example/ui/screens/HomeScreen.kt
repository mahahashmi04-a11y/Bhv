package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.LiveAssistantState
import com.example.core.PermissionSnapshot
import com.example.data.GhostlySettings
import com.example.data.db.ChatMessageEntity
import com.example.ui.components.GhostlyOrb
import com.example.ui.components.SpectralGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.EtherealViolet
import com.example.ui.theme.GhostHairline
import com.example.ui.theme.GhostIce
import com.example.ui.theme.GhostMist
import com.example.ui.theme.GhostObsidian
import com.example.ui.theme.GhostSurface
import com.example.ui.theme.GhostSurfaceElevated
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SpectralCyan

@Composable
fun HomeScreen(
    settings: GhostlySettings,
    assistantState: LiveAssistantState,
    permissions: PermissionSnapshot,
    messages: List<ChatMessageEntity>,
    onSendCommand: (String, Boolean) -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onListenNow: () -> Unit,
    onOpenPopup: () -> Unit,
    onOpenSystemOverlay: () -> Unit,
    onGoToVision: () -> Unit,
    onGoToAgent: () -> Unit,
    onGoToSettings: () -> Unit,
    onStopSpeaking: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    var commandText by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(GhostObsidian)
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Brand Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "GHOSTLY",
                            style = MaterialTheme.typography.headlineLarge,
                            color = GhostIce
                        )
                        Text(
                            text = "Wake phrase: \"${settings.activeWakePhrase}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = GhostMist
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(
                            label = when {
                                settings.hasGeminiKey && settings.hasGroqKey -> "Gemini + Groq"
                                settings.hasGeminiKey -> "Gemini"
                                settings.hasGroqKey -> "Groq"
                                else -> "No API Key"
                            },
                            color = if (settings.hasAnyKey) SpectralCyan else SignalAmber,
                            pulsing = assistantState.isWakeListening || assistantState.isCommandListening
                        )
                        IconButton(
                            onClick = onStopSpeaking,
                            modifier = Modifier.testTag("home_mute_tts_button")
                        ) {
                            Icon(
                                Icons.Rounded.VolumeOff,
                                contentDescription = "Stop speaking",
                                tint = GhostMist,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Hero Orb Card with Ambient Backdrop
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(
                            listOf(SpectralCyan.copy(alpha = 0.55f), EtherealViolet.copy(alpha = 0.45f), GhostHairline)
                        )
                    ),
                    color = GhostSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(R.drawable.img_ghostly_hero_bg),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alpha = 0.52f,
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(26.dp))
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            GhostObsidian.copy(alpha = 0.85f),
                                            GhostObsidian.copy(alpha = 0.42f)
                                        )
                                    )
                                )
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusPill(
                                    label = when {
                                        assistantState.isCommandListening -> "Listening…"
                                        assistantState.isSpeaking -> "Speaking…"
                                        assistantState.isThinking -> "Thinking…"
                                        assistantState.isWakeServiceActive -> "Armed • Mic On"
                                        else -> "Standby"
                                    },
                                    color = when {
                                        assistantState.isCommandListening || assistantState.isSpeaking -> SignalEmerald
                                        assistantState.isWakeServiceActive -> SpectralCyan
                                        else -> GhostMist
                                    },
                                    pulsing = assistantState.isWakeServiceActive || assistantState.isCommandListening || assistantState.isSpeaking
                                )
                                Text(
                                    text = if (assistantState.isCommandListening && assistantState.partialTranscript.isNotBlank()) {
                                        "\"${assistantState.partialTranscript}\""
                                    } else {
                                        "Summon with\n\"${settings.activeWakePhrase}\""
                                    },
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = GhostIce,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onToggleWakeWord(!assistantState.isWakeServiceActive) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (assistantState.isWakeServiceActive) {
                                                GhostSurfaceElevated
                                            } else {
                                                SpectralCyan
                                            },
                                            contentColor = if (assistantState.isWakeServiceActive) {
                                                GhostIce
                                            } else {
                                                GhostObsidian
                                            }
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier.testTag("home_wake_toggle_button")
                                    ) {
                                        Icon(
                                            if (assistantState.isWakeServiceActive) Icons.Rounded.MicOff else Icons.Rounded.GraphicEq,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (assistantState.isWakeServiceActive) "Disarm" else "Arm Wake",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }

                            GhostlyOrb(
                                size = 96.dp,
                                active = assistantState.isWakeServiceActive || assistantState.isCommandListening,
                                thinking = assistantState.isThinking,
                                onClick = onListenNow,
                                modifier = Modifier.testTag("home_orb_button")
                            )
                        }
                    }
                }
            }

            // Setup Readiness Banner (if keys or permissions missing)
            if (!settings.hasAnyKey || !permissions.hasAccessibility || !permissions.hasOverlay) {
                item {
                    SpectralGlassCard(
                        borderBrush = Brush.linearGradient(
                            listOf(SignalAmber.copy(alpha = 0.6f), GhostHairline)
                        ),
                        backgroundColor = SignalAmber.copy(alpha = 0.08f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(SignalAmber.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = SignalAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (!settings.hasAnyKey) {
                                        "Add Gemini & Groq API Keys"
                                    } else {
                                        "Finish Device Control Setup (${permissions.readyCount}/${permissions.totalCount})"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = GhostIce
                                )
                                Text(
                                    text = if (!settings.hasAnyKey) {
                                        "Keys are encrypted locally with Android Keystore."
                                    } else {
                                        "Enable Overlay & Accessibility for full popup & task automation."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GhostMist
                                )
                            }
                            Button(
                                onClick = onGoToSettings,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SignalAmber,
                                    contentColor = GhostObsidian
                                ),
                                modifier = Modifier.testTag("home_setup_button")
                            ) {
                                Text("Setup")
                            }
                        }
                    }
                }
            }

            // Quick Capability Tiles
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = "Popup",
                        subtitle = "Bottom-right",
                        icon = Icons.Rounded.Layers,
                        accent = SpectralCyan,
                        onClick = onOpenPopup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_popup_tile")
                    )
                    QuickActionTile(
                        title = "Float",
                        subtitle = "Over apps",
                        icon = Icons.Rounded.PlayArrow,
                        accent = EtherealViolet,
                        onClick = onOpenSystemOverlay,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_overlay_tile")
                    )
                    QuickActionTile(
                        title = "Vision",
                        subtitle = "See you",
                        icon = Icons.Rounded.CameraAlt,
                        accent = SignalEmerald,
                        onClick = onGoToVision,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_vision_tile")
                    )
                }
            }

            // Quick Command Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "QUICK COMMANDS",
                        style = MaterialTheme.typography.labelMedium,
                        color = GhostMist
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val suggestions = listOf(
                            "Open Play Store and search Spotify",
                            "What can you automate on my phone?",
                            "Open Settings and scroll down"
                        )
                        suggestions.forEachIndexed { idx, prompt ->
                            Surface(
                                onClick = {
                                    val isTask = idx != 1
                                    onSendCommand(prompt, isTask)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = GhostSurfaceElevated,
                                border = BorderStroke(1.dp, GhostHairline),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        if (idx == 1) Icons.Rounded.AutoAwesome else Icons.Rounded.SmartToy,
                                        contentDescription = null,
                                        tint = if (idx == 1) EtherealViolet else SpectralCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GhostIce,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Conversation History Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RECENT SESSION",
                        style = MaterialTheme.typography.labelMedium,
                        color = GhostMist
                    )
                    if (messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier.testTag("home_clear_chat_button")
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Clear conversation",
                                tint = GhostMist,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (messages.isEmpty()) {
                item {
                    SpectralGlassCard {
                        Text(
                            text = "Tap the orb, say \"${settings.activeWakePhrase}\", or type a command below. Ghostly routes vision to Gemini and ultra-fast tasks to Groq automatically.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = GhostMist
                        )
                    }
                }
            } else {
                items(messages.takeLast(14), key = { it.id }) { msg ->
                    val isUser = msg.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (isUser) 18.dp else 4.dp,
                                bottomEnd = if (isUser) 4.dp else 18.dp
                            ),
                            color = if (isUser) {
                                SpectralCyan.copy(alpha = 0.16f)
                            } else {
                                GhostSurfaceElevated
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isUser) SpectralCyan.copy(alpha = 0.35f) else GhostHairline
                            ),
                            modifier = Modifier.padding(
                                start = if (isUser) 42.dp else 0.dp,
                                end = if (isUser) 0.dp else 32.dp
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = msg.provider.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isUser) SpectralCyan else EtherealViolet
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = GhostIce
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }

        // Bottom Command Composer
        Surface(
            color = GhostSurface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, GhostHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onListenNow,
                    shape = CircleShape,
                    color = SpectralCyan.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, SpectralCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_voice_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Mic,
                            contentDescription = "Speak command",
                            tint = SpectralCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = commandText,
                    onValueChange = { commandText = it },
                    placeholder = { Text("Ask Ghostly or give a task…", style = MaterialTheme.typography.bodyMedium) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_command_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpectralCyan,
                        unfocusedBorderColor = GhostHairline,
                        focusedContainerColor = GhostObsidian,
                        unfocusedContainerColor = GhostObsidian,
                        focusedTextColor = GhostIce,
                        unfocusedTextColor = GhostIce
                    )
                )
                Surface(
                    onClick = {
                        if (commandText.isNotBlank()) {
                            onSendCommand(commandText, false)
                            commandText = ""
                        }
                    },
                    shape = CircleShape,
                    color = SpectralCyan,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send command",
                            tint = GhostObsidian,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = GhostSurfaceElevated.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier.height(82.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = GhostIce,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = GhostMist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
