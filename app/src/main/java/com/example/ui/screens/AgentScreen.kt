package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AgentRunStatus
import com.example.core.LiveAgentState
import com.example.core.PermissionSnapshot
import com.example.data.db.AgentStepEntity
import com.example.data.db.AgentTaskEntity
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
fun AgentScreen(
    permissions: PermissionSnapshot,
    agentState: LiveAgentState,
    tasks: List<AgentTaskEntity>,
    recentSteps: List<AgentStepEntity>,
    onStartTask: (String) -> Unit,
    onPauseTask: () -> Unit,
    onResumeTask: () -> Unit,
    onStopTask: () -> Unit,
    onConfirmPrompt: (String) -> Unit,
    onOpenAccessibilityDisclosure: () -> Unit,
    onDeleteTask: (Long) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var goalInput by remember { mutableStateOf("") }
    var confirmNote by remember { mutableStateOf("") }

    val isRunning = agentState.status == AgentRunStatus.RUNNING
    val isPaused = agentState.status == AgentRunStatus.PAUSED
    val isWaiting = agentState.status == AgentRunStatus.WAITING_USER
    val isActive = isRunning || isPaused || isWaiting

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(GhostObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Device Agent", style = MaterialTheme.typography.headlineLarge, color = GhostIce)
                    Text("Autonomous clicks, typing, scrolling & Play Store tasks", style = MaterialTheme.typography.bodySmall, color = GhostMist)
                }
                StatusPill(
                    label = if (permissions.hasAccessibility) "Control Ready" else "Enable Access",
                    color = if (permissions.hasAccessibility) SignalEmerald else SignalAmber,
                    pulsing = isRunning
                )
            }
        }

        // Accessibility Status Card
        if (!permissions.hasAccessibility) {
            item {
                SpectralGlassCard(
                    borderBrush = Brush.linearGradient(listOf(SignalAmber.copy(alpha = 0.7f), GhostHairline)),
                    backgroundColor = SignalAmber.copy(alpha = 0.08f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Task Agent Accessibility", style = MaterialTheme.typography.titleMedium, color = GhostIce)
                            Text(
                                "Lets Ghostly inspect screen controls, tap Install/Open in Play Store, type text, and navigate apps when you command it.",
                                style = MaterialTheme.typography.bodySmall,
                                color = GhostMist
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onOpenAccessibilityDisclosure,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SignalAmber, contentColor = GhostObsidian),
                        modifier = Modifier.fillMaxWidth().testTag("agent_enable_accessibility_button")
                    ) {
                        Text("Review & Enable")
                    }
                }
            }
        }

        // Task Goal Composer
        item {
            SpectralGlassCard(
                borderBrush = Brush.linearGradient(listOf(SpectralCyan.copy(alpha = 0.55f), EtherealViolet.copy(alpha = 0.4f)))
            ) {
                Text("ASSIGN A TASK", style = MaterialTheme.typography.labelMedium, color = SpectralCyan)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = goalInput,
                    onValueChange = { goalInput = it },
                    placeholder = {
                        Text(
                            "e.g. Go to Play Store, search Spotify, install it, open it and start sign up",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("agent_goal_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpectralCyan,
                        unfocusedBorderColor = GhostHairline,
                        focusedContainerColor = GhostObsidian,
                        unfocusedContainerColor = GhostObsidian,
                        focusedTextColor = GhostIce,
                        unfocusedTextColor = GhostIce
                    )
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            if (goalInput.isNotBlank()) {
                                onStartTask(goalInput)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SpectralCyan, contentColor = GhostObsidian),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("agent_start_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Run Task", style = MaterialTheme.typography.titleSmall)
                    }
                    if (isActive) {
                        Button(
                            onClick = onStopTask,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SignalRose.copy(alpha = 0.2f), contentColor = SignalRose),
                            modifier = Modifier.height(48.dp).testTag("agent_stop_button")
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = "Stop", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        // Automation Templates
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("PLAY STORE & DEVICE TEMPLATES", style = MaterialTheme.typography.labelMedium, color = GhostMist)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val templates = listOf(
                        "Go to Play Store, search Spotify, install and open it",
                        "Open Play Store, search Telegram, tap Install and wait",
                        "Open Settings, go to Display, and scroll down",
                        "Open Play Store and search Notion"
                    )
                    templates.forEach { template ->
                        Surface(
                            onClick = { goalInput = template },
                            shape = RoundedCornerShape(14.dp),
                            color = GhostSurfaceElevated,
                            border = BorderStroke(1.dp, GhostHairline),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Shop, contentDescription = null, tint = SpectralCyan, modifier = Modifier.size(16.dp))
                                Text(template, style = MaterialTheme.typography.bodySmall, color = GhostIce, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Live Execution Monitor
        if (agentState.status != AgentRunStatus.IDLE) {
            item {
                val accent = when (agentState.status) {
                    AgentRunStatus.RUNNING -> SpectralCyan
                    AgentRunStatus.WAITING_USER -> SignalAmber
                    AgentRunStatus.COMPLETED -> SignalEmerald
                    AgentRunStatus.FAILED, AgentRunStatus.STOPPED -> SignalRose
                    else -> GhostMist
                }
                SpectralGlassCard(
                    borderBrush = Brush.linearGradient(listOf(accent.copy(alpha = 0.8f), GhostHairline))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(label = agentState.status.name.replace('_', ' '), color = accent, pulsing = isRunning)
                        Text(
                            text = "Step ${agentState.currentStep}/${agentState.maxSteps}",
                            style = MaterialTheme.typography.labelMedium,
                            color = GhostMist
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(agentState.goal, style = MaterialTheme.typography.titleMedium, color = GhostIce)
                    if (isActive) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (agentState.currentStep.toFloat() / agentState.maxSteps.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = accent,
                            trackColor = GhostHairline
                        )
                    }
                    if (agentState.lastAction.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text("Action: ${agentState.lastAction}", style = MaterialTheme.typography.labelMedium, color = SpectralCyan)
                    }
                    if (agentState.lastThought.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(agentState.lastThought, style = MaterialTheme.typography.bodySmall, color = GhostMist)
                    }
                    if (agentState.summary.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(agentState.summary, style = MaterialTheme.typography.bodyMedium, color = GhostIce)
                    }

                    if (isWaiting && agentState.userPromptQuestion != null) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SignalAmber.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("USER INPUT REQUIRED", style = MaterialTheme.typography.labelSmall, color = SignalAmber)
                                Spacer(Modifier.height(4.dp))
                                Text(agentState.userPromptQuestion, style = MaterialTheme.typography.bodyMedium, color = GhostIce)
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = confirmNote,
                                    onValueChange = { confirmNote = it },
                                    placeholder = { Text("Done / note for Ghostly") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        onConfirmPrompt(confirmNote)
                                        confirmNote = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SignalAmber, contentColor = GhostObsidian),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("I Completed This Step — Continue")
                                }
                            }
                        }
                    } else if (isActive) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = if (isPaused) onResumeTask else onPauseTask,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = GhostSurfaceElevated, contentColor = GhostIce)
                            ) {
                                Icon(if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isPaused) "Resume" else "Pause")
                            }
                            Button(
                                onClick = onStopTask,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = SignalRose.copy(alpha = 0.18f), contentColor = SignalRose)
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Stop")
                            }
                        }
                    }
                }
            }
        }

        // Live Step Trace
        if (recentSteps.isNotEmpty()) {
            item {
                Text("LIVE EXECUTION TRACE", style = MaterialTheme.typography.labelMedium, color = GhostMist)
            }
            items(recentSteps.take(8), key = { "step_${it.id}" }) { step ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GhostSurfaceElevated.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, GhostHairline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            when (step.status) {
                                "OK" -> Icons.Rounded.CheckCircle
                                "ERROR" -> Icons.Rounded.ErrorOutline
                                else -> Icons.Rounded.SmartToy
                            },
                            contentDescription = null,
                            tint = when (step.status) {
                                "OK" -> SignalEmerald
                                "ERROR" -> SignalRose
                                else -> SignalAmber
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "#${step.stepIndex}  ${step.actionType.uppercase()} • ${step.actionDetail}",
                                style = MaterialTheme.typography.labelMedium,
                                color = GhostIce,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                step.thought,
                                style = MaterialTheme.typography.bodySmall,
                                color = GhostMist,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Task History
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("TASK HISTORY", style = MaterialTheme.typography.labelMedium, color = GhostMist)
                if (tasks.isNotEmpty()) {
                    IconButton(onClick = onClearHistory, modifier = Modifier.testTag("agent_clear_history_button")) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear history", tint = GhostMist, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (tasks.isEmpty()) {
            item {
                SpectralGlassCard {
                    Text(
                        "No automated tasks yet. Give Ghostly a multi-step goal above — it will open apps, tap buttons, monitor installs, and ask before sensitive sign-up steps.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = GhostMist
                    )
                }
            }
        } else {
            items(tasks, key = { "task_${it.id}" }) { task ->
                SpectralGlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.goal, style = MaterialTheme.typography.titleSmall, color = GhostIce, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${task.status} • ${task.stepCount} steps${if (task.provider.isNotBlank()) " • ${task.provider}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = when (task.status) {
                                    "COMPLETED" -> SignalEmerald
                                    "FAILED", "STOPPED" -> SignalRose
                                    else -> SpectralCyan
                                }
                            )
                            if (task.summary.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(task.summary, style = MaterialTheme.typography.bodySmall, color = GhostMist, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        IconButton(onClick = { onDeleteTask(task.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = GhostMist, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
