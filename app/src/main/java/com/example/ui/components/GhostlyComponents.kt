package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AgentRunStatus
import com.example.core.LiveAgentState
import com.example.core.LiveAssistantState
import com.example.ui.theme.EtherealViolet
import com.example.ui.theme.GhostHairline
import com.example.ui.theme.GhostIce
import com.example.ui.theme.GhostMist
import com.example.ui.theme.GhostObsidian
import com.example.ui.theme.GhostSurface
import com.example.ui.theme.GhostSurfaceElevated
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalRose
import com.example.ui.theme.SpectralCyan

@Composable
fun SpectralGlassCard(
    modifier: Modifier = Modifier,
    borderBrush: Brush = Brush.linearGradient(
        listOf(GhostHairline.copy(alpha = 0.9f), GhostHairline.copy(alpha = 0.35f))
    ),
    backgroundColor: Color = GhostSurface.copy(alpha = 0.88f),
    cornerRadius: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderBrush),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    pulsing: Boolean = false
) {
    val transition = rememberInfiniteTransition(label = "pill_pulse")
    val alpha by transition.animateFloat(
        initialValue = if (pulsing) 0.45f else 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pill_alpha"
    )
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.38f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = alpha))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GhostlyOrb(
    size: Dp,
    active: Boolean,
    thinking: Boolean,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "orb_breathe")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = when {
            thinking -> 1.12f
            active -> 1.07f
            else -> 1.025f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(if (thinking) 650 else 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_scale"
    )
    val glowAlpha by transition.animateFloat(
        initialValue = if (active || thinking) 0.38f else 0.18f,
        targetValue = if (active || thinking) 0.72f else 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (thinking) 650 else 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_glow"
    )

    Box(
        modifier = modifier
            .size(size + 28.dp)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size + 20.dp)
                .scale(pulse)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            SpectralCyan.copy(alpha = glowAlpha),
                            EtherealViolet.copy(alpha = glowAlpha * 0.55f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(
                    width = 1.5.dp,
                    brush = Brush.sweepGradient(
                        listOf(SpectralCyan, EtherealViolet, GhostIce.copy(alpha = 0.8f), SpectralCyan)
                    ),
                    shape = CircleShape
                )
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_ghostly_orb),
                contentDescription = "Ghostly assistant core orb",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Gemini-style floating assistant popup anchored cleanly at the bottom-right corner.
 * Expands into a sleek spectral-bordered command card or collapses into a glowing orb pill.
 */
@Composable
fun BottomRightAssistantPopup(
    expanded: Boolean,
    assistantState: LiveAssistantState,
    agentState: LiveAgentState,
    wakePhrase: String,
    onToggleExpanded: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onMicClick: () -> Unit,
    onVisionClick: () -> Unit,
    onSendText: (String) -> Unit,
    onConfirmAgent: (String) -> Unit,
    onStopAgent: () -> Unit,
    onLaunchSystemOverlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    var confirmText by remember { mutableStateOf("") }
    val agentActive = agentState.status == AgentRunStatus.RUNNING ||
        agentState.status == AgentRunStatus.PAUSED ||
        agentState.status == AgentRunStatus.WAITING_USER

    AnimatedContent(
        targetState = expanded,
        transitionSpec = {
            (fadeIn(tween(180)) + scaleIn(initialScale = 0.85f)) togetherWith
                (fadeOut(tween(140)) + scaleOut(targetScale = 0.85f))
        },
        label = "popup_expand",
        modifier = modifier
    ) { isExpanded ->
        if (!isExpanded) {
            Surface(
                onClick = { onToggleExpanded(true) },
                modifier = Modifier
                    .size(62.dp)
                    .testTag("popup_collapsed_orb"),
                shape = CircleShape,
                color = GhostObsidian,
                shadowElevation = 12.dp,
                border = BorderStroke(
                    2.dp,
                    Brush.linearGradient(listOf(SpectralCyan, EtherealViolet))
                )
            ) {
                Image(
                    painter = painterResource(R.drawable.img_ghostly_orb),
                    contentDescription = "Expand Ghostly popup",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            Surface(
                modifier = Modifier
                    .widthIn(min = 286.dp, max = 336.dp)
                    .testTag("popup_expanded_card"),
                shape = RoundedCornerShape(24.dp),
                color = GhostSurfaceElevated.copy(alpha = 0.96f),
                shadowElevation = 16.dp,
                border = BorderStroke(
                    1.5.dp,
                    Brush.linearGradient(
                        listOf(
                            SpectralCyan.copy(alpha = 0.95f),
                            EtherealViolet.copy(alpha = 0.85f),
                            SpectralCyan.copy(alpha = 0.45f)
                        )
                    )
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .border(1.dp, SpectralCyan, CircleShape)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.img_ghostly_orb),
                                contentDescription = "Ghostly orb",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ghostly",
                                style = MaterialTheme.typography.titleMedium,
                                color = GhostIce,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    agentState.status == AgentRunStatus.WAITING_USER -> "Needs your confirmation"
                                    agentActive -> "Step ${agentState.currentStep}/${agentState.maxSteps} • ${agentState.activeProvider.ifBlank { "Agent" }}"
                                    assistantState.isCommandListening -> "Listening…"
                                    assistantState.isSpeaking -> "Speaking…"
                                    assistantState.isThinking -> "Thinking…"
                                    assistantState.latestProvider.isNotBlank() -> assistantState.latestProvider
                                    else -> "Say \"$wakePhrase\""
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    agentState.status == AgentRunStatus.WAITING_USER -> SignalAmber
                                    agentActive -> SignalEmerald
                                    else -> SpectralCyan
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onLaunchSystemOverlay,
                            modifier = Modifier.testTag("popup_pin_overlay_button")
                        ) {
                            Icon(
                                Icons.Rounded.OpenInFull,
                                contentDescription = "Float over other apps",
                                tint = GhostMist,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { onToggleExpanded(false) },
                            modifier = Modifier.testTag("popup_minimize_button")
                        ) {
                            Icon(
                                Icons.Rounded.Remove,
                                contentDescription = "Minimize popup",
                                tint = GhostMist,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("popup_close_button")
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Close popup",
                                tint = GhostMist,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    val bodyMessage = when {
                        agentState.status == AgentRunStatus.WAITING_USER ->
                            agentState.userPromptQuestion.orEmpty()
                        agentActive ->
                            "${agentState.lastAction}\n${agentState.lastThought}".trim()
                        assistantState.isCommandListening && assistantState.partialTranscript.isNotBlank() ->
                            "\"${assistantState.partialTranscript}\""
                        assistantState.latestReply.isNotBlank() -> assistantState.latestReply
                        else -> "Ask me anything, show me your camera, or tell me a task to run on your phone."
                    }

                    Text(
                        text = bodyMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = GhostIce.copy(alpha = 0.92f),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(10.dp))

                    if (agentState.status == AgentRunStatus.WAITING_USER) {
                        OutlinedTextField(
                            value = confirmText,
                            onValueChange = { confirmText = it },
                            placeholder = { Text("Note or reply (optional)", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SignalAmber,
                                unfocusedBorderColor = GhostHairline,
                                focusedTextColor = GhostIce,
                                unfocusedTextColor = GhostIce
                            )
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onConfirmAgent(confirmText)
                                    confirmText = ""
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = SignalAmber, contentColor = GhostObsidian)
                            ) {
                                Text("Continue")
                            }
                            Button(
                                onClick = onStopAgent,
                                colors = ButtonDefaults.buttonColors(containerColor = SignalRose.copy(alpha = 0.2f), contentColor = SignalRose)
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = "Stop", modifier = Modifier.size(16.dp))
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text("Ask Ghostly…", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("popup_input_field"),
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        if (inputText.isNotBlank()) {
                                            onSendText(inputText)
                                            inputText = ""
                                        }
                                    },
                                    modifier = Modifier.testTag("popup_send_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Send",
                                        tint = SpectralCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SpectralCyan,
                                unfocusedBorderColor = GhostHairline,
                                focusedContainerColor = GhostObsidian.copy(alpha = 0.6f),
                                unfocusedContainerColor = GhostObsidian.copy(alpha = 0.45f),
                                focusedTextColor = GhostIce,
                                unfocusedTextColor = GhostIce
                            )
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = onMicClick,
                                shape = RoundedCornerShape(14.dp),
                                color = SpectralCyan.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, SpectralCyan.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("popup_mic_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = SpectralCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Speak", style = MaterialTheme.typography.labelLarge, color = SpectralCyan)
                                }
                            }
                            Surface(
                                onClick = onVisionClick,
                                shape = RoundedCornerShape(14.dp),
                                color = EtherealViolet.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, EtherealViolet.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("popup_vision_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = GhostIce, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("See", style = MaterialTheme.typography.labelLarge, color = GhostIce)
                                }
                            }
                            if (agentActive) {
                                Surface(
                                    onClick = onStopAgent,
                                    shape = RoundedCornerShape(14.dp),
                                    color = SignalRose.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, SignalRose.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("popup_stop_agent_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Stop, contentDescription = "Stop task", tint = SignalRose, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
