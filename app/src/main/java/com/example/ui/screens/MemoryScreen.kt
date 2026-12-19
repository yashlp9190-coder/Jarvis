package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TaskAlt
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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DataUiState
import com.example.data.NoteCategory
import com.example.data.NoteItem
import com.example.data.ReminderItem
import com.example.data.RepeatMode
import com.example.data.TaskItem
import com.example.data.TaskPriority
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
fun MemoryScreen(
    viewModel: JarvisViewModel,
    onJumpToChatBriefing: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }

    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val notesState by viewModel.notesState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                SectionHeader(
                    title = "Jarvis Memory",
                    subtitle = "Cloud-synced tasks, notes & reminders",
                    trailing = {
                        OutlinedButton(
                            onClick = {
                                viewModel.triggerDailyBriefing()
                                onJumpToChatBriefing()
                            },
                            modifier = Modifier.testTag("daily_briefing_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Brief Me", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                )
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Tasks") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Notes") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Reminders") })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    0 -> when (val s = tasksState) {
                        is DataUiState.Loading -> item { CenteredLoader() }
                        is DataUiState.Error -> item { Text(s.message, color = MaterialTheme.colorScheme.error) }
                        is DataUiState.Success -> {
                            if (s.data.isEmpty()) {
                                item {
                                    HudEmptyState(
                                        Icons.Rounded.TaskAlt,
                                        "No Tasks Saved",
                                        "Tap + or tell Jarvis: \"Task add karo gym jana hai high priority\"."
                                    )
                                }
                            } else {
                                items(s.data, key = { it.id }) { task ->
                                    TaskRow(task, onToggle = { viewModel.toggleTask(task) }, onDelete = { viewModel.deleteTask(task.id) })
                                }
                            }
                        }
                    }
                    1 -> when (val s = notesState) {
                        is DataUiState.Loading -> item { CenteredLoader() }
                        is DataUiState.Error -> item { Text(s.message, color = MaterialTheme.colorScheme.error) }
                        is DataUiState.Success -> {
                            if (s.data.isEmpty()) {
                                item {
                                    HudEmptyState(
                                        Icons.Rounded.NoteAlt,
                                        "No Notes Saved",
                                        "Tap + or tell Jarvis: \"Note likh meeting tomorrow at 5 PM\"."
                                    )
                                }
                            } else {
                                item {
                                    OutlinedButton(
                                        onClick = { viewModel.suite.exportNotesReport(s.data) },
                                        modifier = Modifier.fillMaxWidth().testTag("export_notes_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Export All Notes (${s.data.size})")
                                    }
                                }
                                val sorted = s.data.sortedByDescending { it.pinned }
                                items(sorted, key = { it.id }) { note ->
                                    NoteRow(
                                        note = note,
                                        onPin = { viewModel.toggleNotePin(note) },
                                        onShare = { viewModel.openSystemAction("Share") { it.shareText("${note.title}\n\n${note.content}") } },
                                        onDelete = { viewModel.deleteNote(note.id) }
                                    )
                                }
                            }
                        }
                    }
                    else -> when (val s = remindersState) {
                        is DataUiState.Loading -> item { CenteredLoader() }
                        is DataUiState.Error -> item { Text(s.message, color = MaterialTheme.colorScheme.error) }
                        is DataUiState.Success -> {
                            if (s.data.isEmpty()) {
                                item {
                                    HudEmptyState(
                                        Icons.Rounded.Alarm,
                                        "No Reminders Yet",
                                        "Tap + or say: \"Subah 7 baje ka alarm reminder set kar do\"."
                                    )
                                }
                            } else {
                                items(s.data, key = { it.id }) { reminder ->
                                    ReminderRow(
                                        reminder = reminder,
                                        onToggle = { viewModel.toggleReminder(reminder) },
                                        onSetAlarm = { viewModel.triggerAlarmFromReminder(reminder) },
                                        onDelete = { viewModel.deleteReminder(reminder.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = ArcCyan,
            contentColor = VoidObsidian,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_memory_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add item")
        }
    }

    if (showAddDialog) {
        when (selectedTab) {
            0 -> AddTaskDialog(
                onDismiss = { showAddDialog = false },
                onSave = { title, prio, due ->
                    viewModel.addTask(title, prio, due)
                    showAddDialog = false
                }
            )
            1 -> AddNoteDialog(
                onDismiss = { showAddDialog = false },
                onSave = { title, content, cat ->
                    viewModel.addNote(title, content, cat)
                    showAddDialog = false
                }
            )
            else -> AddReminderDialog(
                onDismiss = { showAddDialog = false },
                onSave = { title, h, m, repeat, setAlarm ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    viewModel.addReminder(title, h, m, repeat, setAlarm)
                    showAddDialog = false
                }
            )
        }
    }
}

@Composable
private fun CenteredLoader() {
    Row(modifier = Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) {
        CircularProgressIndicator(color = ArcCyan)
    }
}

@Composable
private fun TaskRow(task: TaskItem, onToggle: () -> Unit, onDelete: () -> Unit) {
    val prioColor = when (TaskPriority.fromRaw(task.priority)) {
        TaskPriority.HIGH -> CoralAlert
        TaskPriority.MEDIUM -> AmberListening
        TaskPriority.LOW -> EmeraldReady
    }
    HudCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (task.completed) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                    contentDescription = if (task.completed) "Mark incomplete" else "Mark complete",
                    tint = if (task.completed) EmeraldReady else ArcCyan
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                    color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(task.priority, style = MaterialTheme.typography.labelSmall, color = prioColor)
                    if (!task.dueLabel.isNullOrBlank()) {
                        Text(task.dueLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun NoteRow(note: NoteItem, onPin: () -> Unit, onShare: () -> Unit, onDelete: () -> Unit) {
    HudCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(note.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(note.category, style = MaterialTheme.typography.labelSmall, color = ArcCyan)
                }
                IconButton(onClick = onPin) {
                    Icon(Icons.Rounded.PushPin, contentDescription = "Pin note", tint = if (note.pinned) AmberListening else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share note", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(note.content, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ReminderRow(
    reminder: ReminderItem,
    onToggle: () -> Unit,
    onSetAlarm: () -> Unit,
    onDelete: () -> Unit
) {
    val timeText = "%02d:%02d".format(reminder.hour, reminder.minute)
    HudCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ArcCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.4f))
                ) {
                    Text(timeText, style = MaterialTheme.typography.titleLarge, color = ArcCyan, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(reminder.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(reminder.repeatMode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = reminder.enabled, onCheckedChange = { onToggle() })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onSetAlarm) {
                    Icon(Icons.Rounded.Alarm, contentDescription = null, tint = AmberListening, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Set Alarm", color = AmberListening)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete reminder", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AddTaskDialog(onDismiss: () -> Unit, onSave: (String, TaskPriority, String?) -> Unit) {
    var title by remember { mutableStateOf("") }
    var due by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("Due label (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.label) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title.trim(), priority, due.trim().takeIf { it.isNotEmpty() }) }, enabled = title.isNotBlank()) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddNoteDialog(onDismiss: () -> Unit, onSave: (String, String, NoteCategory) -> Unit) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(NoteCategory.PERSONAL) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Content") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NoteCategory.entries.forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title.trim().ifBlank { "Quick Note" }, content.trim(), category) }, enabled = content.isNotBlank()) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddReminderDialog(onDismiss: () -> Unit, onSave: (String, Int, Int, RepeatMode, Boolean) -> Unit) {
    var title by remember { mutableStateOf("") }
    var hourText by remember { mutableStateOf("07") }
    var minText by remember { mutableStateOf("30") }
    var repeat by remember { mutableStateOf(RepeatMode.DAILY) }
    var pushAlarm by remember { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Reminder Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = hourText, onValueChange = { hourText = it.filter(Char::isDigit).take(2) }, label = { Text("Hour (0-23)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = minText, onValueChange = { minText = it.filter(Char::isDigit).take(2) }, label = { Text("Minute (0-59)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RepeatMode.entries.forEach { r ->
                        FilterChip(selected = repeat == r, onClick = { repeat = r }, label = { Text(r.label) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Also set Android Alarm", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = pushAlarm, onCheckedChange = { pushAlarm = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val h = (hourText.toIntOrNull() ?: 7).coerceIn(0, 23)
                    val m = (minText.toIntOrNull() ?: 0).coerceIn(0, 59)
                    onSave(title.trim().ifBlank { "Jarvis Reminder" }, h, m, repeat, pushAlarm)
                },
                enabled = title.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
