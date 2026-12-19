package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DataUiState
import com.example.data.RoutineItem
import com.example.data.TorchAction
import com.example.ui.JarvisViewModel
import com.example.ui.components.HudCard
import com.example.ui.components.HudEmptyState
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberListening
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VoidObsidian

@Composable
fun RoutinesScreen(
    viewModel: JarvisViewModel,
    modifier: Modifier = Modifier
) {
    val routinesState by viewModel.routinesState.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = androidx.compose.ui.graphics.Color.Transparent
    ) {
        androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SectionHeader(
                        title = "Automation Routines",
                        subtitle = "Speak trigger phrases or run multi-step macros"
                    )
                }

                when (val state = routinesState) {
                    is DataUiState.Loading -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalArrangement = Arrangement.Center
                            ) { CircularProgressIndicator(color = ArcCyan) }
                        }
                    }
                    is DataUiState.Error -> {
                        item {
                            Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    is DataUiState.Success -> {
                        if (state.data.isEmpty()) {
                            item {
                                HudEmptyState(
                                    icon = Icons.Rounded.Bolt,
                                    title = "No Routines Yet",
                                    subtitle = "Install ready-made Jarvis macros for morning briefing, night mode, focus timer, and SOS beacon — or build your own.",
                                    action = {
                                        Button(
                                            onClick = { viewModel.installStarterRoutines() },
                                            colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                                            modifier = Modifier.testTag("install_starters_button")
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Install 4 Starter Routines")
                                        }
                                    }
                                )
                            }
                        } else {
                            items(state.data, key = { it.id }) { routine ->
                                RoutineCard(
                                    routine = routine,
                                    onRun = { viewModel.runRoutine(routine) },
                                    onDelete = { viewModel.deleteRoutine(routine.id) }
                                )
                            }
                        }
                    }
                }
            }

            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = ArcCyan,
                contentColor = VoidObsidian,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_routine_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create new routine")
            }
        }
    }

    if (showCreateDialog) {
        CreateRoutineDialog(
            onDismiss = { showCreateDialog = false },
            onSave = { name, trigger, torch, vol, app, timer, awake, speak ->
                viewModel.createRoutine(name, trigger, torch, vol, app, timer, awake, speak)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun RoutineCard(
    routine: RoutineItem,
    onRun: () -> Unit,
    onDelete: () -> Unit
) {
    val icon = when (routine.iconKey) {
        "wb_sunny" -> Icons.Rounded.WbSunny
        "bedtime" -> Icons.Rounded.Bedtime
        "school" -> Icons.Rounded.School
        "warning" -> Icons.Rounded.Warning
        else -> Icons.Rounded.Bolt
    }
    val accent = when (routine.iconKey) {
        "wb_sunny" -> AmberListening
        "bedtime" -> ArcCyan
        "school" -> EmeraldReady
        "warning" -> CoralAlert
        else -> ArcCyan
    }

    val badges = buildList {
        val torch = TorchAction.fromRaw(routine.torchAction)
        if (torch != TorchAction.UNCHANGED) add("Torch ${torch.label}")
        if (routine.targetVolumePercent >= 0) add("Vol ${routine.targetVolumePercent}%")
        if (routine.timerMinutes > 0) add("${routine.timerMinutes}m Timer")
        if (!routine.openAppKey.isNullOrBlank()) add("Open ${routine.openAppKey}")
        if (routine.keepScreenAwake) add("Screen Awake")
    }

    HudCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.size(44.dp)
                ) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(routine.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Say: \"${routine.triggerPhrase}\" • ${routine.runCount} runs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete routine", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (badges.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = badges.joinToString("  •  "),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(
                    onClick = onRun,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = VoidObsidian)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Run Now")
                }
            }
        }
    }
}

@Composable
private fun CreateRoutineDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, TorchAction, Int, String?, Int, Boolean, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var trigger by remember { mutableStateOf("") }
    var torchAction by remember { mutableStateOf(TorchAction.UNCHANGED) }
    var volume by remember { mutableFloatStateOf(50f) }
    var setVolume by remember { mutableStateOf(true) }
    var openApp by remember { mutableStateOf("") }
    var timerMins by remember { mutableStateOf("0") }
    var keepAwake by remember { mutableStateOf(false) }
    var speakMsg by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Jarvis Routine") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Routine Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = trigger, onValueChange = { trigger = it }, label = { Text("Voice Trigger Phrase") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Flashlight Action", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(TorchAction.UNCHANGED, TorchAction.ON, TorchAction.OFF).forEach { opt ->
                        FilterChip(
                            selected = torchAction == opt,
                            onClick = { torchAction = opt },
                            label = { Text(if (opt == TorchAction.UNCHANGED) "Keep" else opt.name) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Adjust Media Volume", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = setVolume, onCheckedChange = { setVolume = it })
                }
                if (setVolume) {
                    Text("Target Volume: ${volume.toInt()}%", style = MaterialTheme.typography.labelSmall)
                    Slider(value = volume, onValueChange = { volume = it }, valueRange = 0f..100f)
                }
                OutlinedTextField(value = openApp, onValueChange = { openApp = it }, label = { Text("App to open (optional, e.g. youtube)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = timerMins, onValueChange = { timerMins = it.filter(Char::isDigit) }, label = { Text("Timer minutes (0 = none)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Keep Screen Awake", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = keepAwake, onCheckedChange = { keepAwake = it })
                }
                OutlinedTextField(value = speakMsg, onValueChange = { speakMsg = it }, label = { Text("Spoken Announcement (optional)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeName = name.trim()
                    if (safeName.isNotEmpty()) {
                        onSave(
                            safeName,
                            trigger.trim().ifBlank { safeName.lowercase() },
                            torchAction,
                            if (setVolume) volume.toInt() else -1,
                            openApp.trim().takeIf { it.isNotEmpty() },
                            timerMins.toIntOrNull() ?: 0,
                            keepAwake,
                            speakMsg.trim().takeIf { it.isNotEmpty() }
                        )
                    }
                },
                enabled = name.isNotBlank()
            ) { Text("Save Routine") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
