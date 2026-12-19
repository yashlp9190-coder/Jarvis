package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.JarvisAiService
import com.example.data.JarvisSettings
import com.example.data.JarvisToolboxStore
import com.example.data.RepeatMode
import com.example.device.ReminderScheduler
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberListening
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VioletThinking
import com.example.ui.theme.VoidObsidian
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WellnessHubSection(
    store: JarvisToolboxStore,
    aiService: JarvisAiService,
    getSettings: () -> JarvisSettings,
    onVibrate: () -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Water", "Sleep", "Mood", "Breathe", "Meds", "Workout", "Books")

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(title = "Health & Journal", subtitle = "Water, sleep, mood diary, breathing, meds & workouts")
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEachIndexed { i, t -> FilterChip(selected = subTab == i, onClick = { subTab = i }, label = { Text(t) }) }
            }
        }
        item {
            when (subTab) {
                0 -> WaterCard(store)
                1 -> SleepCard(store)
                2 -> MoodJournalCard(store, aiService, getSettings)
                3 -> BreathingCard()
                4 -> MedicineCard(store)
                5 -> WorkoutCard(store, onVibrate)
                else -> BooksCard(store)
            }
        }
    }
}

@Composable
private fun WaterCard(store: JarvisToolboxStore) {
    val count by store.waterGlasses.collectAsStateWithLifecycle()
    val goal by store.waterGoal.collectAsStateWithLifecycle()
    val progress = (count.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f)
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Water Intake Today", style = MaterialTheme.typography.titleMedium)
            Text("$count / $goal glasses", style = MaterialTheme.typography.displaySmall, color = ArcCyan)
            Text("≈ %.2f L drunk".format(count * 0.25), style = MaterialTheme.typography.bodySmall, color = EmeraldReady)
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(10.dp), color = ArcCyan)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(onClick = { store.addWater(-1) }) { Icon(Icons.Rounded.Remove, "Remove glass") }
                Button(
                    onClick = { store.addWater(1) },
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian)
                ) { Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(4.dp)); Text("+1 Glass") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(6, 8, 10, 12).forEach { g -> FilterChip(selected = goal == g, onClick = { store.setWaterGoal(g) }, label = { Text("$g goal") }) }
            }
        }
    }
}

@Composable
private fun SleepCard(store: JarvisToolboxStore) {
    val logs by store.sleepLogs.collectAsStateWithLifecycle()
    var bed by remember { mutableStateOf("23:00") }
    var wake by remember { mutableStateOf("07:00") }
    var hrs by remember { mutableStateOf("8.0") }
    val avg = if (logs.isNotEmpty()) logs.map { it.hours }.average() else 0.0
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sleep Log (Avg: %.1f hrs)".format(avg), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(bed, { bed = it }, label = { Text("Bed") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(wake, { wake = it }, label = { Text("Wake") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(hrs, { hrs = it }, label = { Text("Hrs") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(0.8f))
                }
                Button(
                    onClick = { store.addSleepLog(bed, wake, hrs.toFloatOrNull() ?: 7f) },
                    colors = ButtonDefaults.buttonColors(containerColor = VioletThinking),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Log Sleep") }
            }
        }
        logs.forEach { s ->
            HudCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${s.date} • ${s.hours} hrs", style = MaterialTheme.typography.titleSmall, color = ArcCyan)
                        Text("${s.bedTime} → ${s.wakeTime}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { store.deleteSleepLog(s.id) }) { Icon(Icons.Rounded.Delete, "Delete") }
                }
            }
        }
    }
}

@Composable
private fun MoodJournalCard(store: JarvisToolboxStore, aiService: JarvisAiService, getSettings: () -> JarvisSettings) {
    val scope = rememberCoroutineScope()
    val moods by store.moods.collectAsStateWithLifecycle()
    var picked by remember { mutableStateOf("Happy") }
    var note by remember { mutableStateOf("") }
    var reflection by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Daily Mood Journal", style = MaterialTheme.typography.titleSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Happy", "Calm", "Focused", "Tired", "Stressed").forEach { m ->
                        FilterChip(selected = picked == m, onClick = { picked = m }, label = { Text(m) })
                    }
                }
                OutlinedTextField(note, { note = it }, label = { Text("How was your day?") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { if (note.isNotBlank()) { store.addMood(picked, note); note = "" } },
                        colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                        modifier = Modifier.weight(1f)
                    ) { Text("Save Entry") }
                    OutlinedButton(
                        onClick = {
                            if (moods.isNotEmpty()) scope.launch {
                                busy = true
                                val summaryInput = moods.take(10).joinToString("; ") { "${it.date} (${it.mood}): ${it.note}" }
                                reflection = try {
                                    aiService.runQuickUtility("Give a warm 3-line weekly mood reflection and 1 practical wellness tip from these diary entries: $summaryInput", getSettings())
                                } catch (e: Exception) { "Could not generate reflection." }
                                busy = false
                            }
                        },
                        enabled = !busy && moods.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) { Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("AI Reflect") }
                }
                reflection?.let { StatusPill("AI Weekly Reflection", EmeraldReady); Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        }
        moods.forEach { m ->
            HudCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${m.date} • ${m.mood}", style = MaterialTheme.typography.titleSmall, color = AmberListening)
                        Text(m.note, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { store.deleteMood(m.id) }) { Icon(Icons.Rounded.Delete, "Delete") }
                }
            }
        }
    }
}

@Composable
private fun BreathingCard() {
    var running by remember { mutableStateOf(false) }
    var boxMode by remember { mutableStateOf(true) }
    var phase by remember { mutableStateOf("Ready") }
    var secLeft by remember { mutableIntStateOf(0) }
    val targetScale = when (phase) { "Inhale" -> 1f; "Hold" -> 0.95f; "Exhale" -> 0.42f; else -> 0.6f }
    val scale by animateFloatAsState(targetScale, tween(1200), label = "breath_orb")

    LaunchedEffect(running, boxMode) {
        val steps = if (boxMode) listOf("Inhale" to 4, "Hold" to 4, "Exhale" to 4, "Hold" to 4)
        else listOf("Inhale" to 4, "Hold" to 7, "Exhale" to 8)
        while (running) {
            for ((label, dur) in steps) {
                if (!running) break
                phase = label
                for (s in dur downTo 1) {
                    if (!running) break
                    secLeft = s
                    delay(1000L)
                }
            }
        }
        if (!running) { phase = "Ready"; secLeft = 0 }
    }

    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = boxMode, onClick = { boxMode = true }, label = { Text("Box 4-4-4-4") })
                FilterChip(selected = !boxMode, onClick = { boxMode = false }, label = { Text("Calm 4-7-8") })
            }
            Box(Modifier.size(180.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = (size.minDimension / 2f) * scale
                    drawCircle(color = ArcCyan.copy(alpha = 0.25f), radius = r * 1.1f)
                    drawCircle(color = ArcCyan.copy(alpha = 0.65f), radius = r)
                }
                Text(if (secLeft > 0) "$phase\n$secLeft" else "Ready", style = MaterialTheme.typography.titleLarge, color = VoidObsidian)
            }
            Button(
                onClick = { running = !running },
                colors = ButtonDefaults.buttonColors(containerColor = if (running) CoralAlert else EmeraldReady, contentColor = VoidObsidian)
            ) { Text(if (running) "Stop" else "Start Breathing") }
        }
    }
}

@Composable
private fun MedicineCard(store: JarvisToolboxStore) {
    val context = LocalContext.current
    val meds by store.medicines.collectAsStateWithLifecycle()
    val today = store.todayKey()
    var name by remember { mutableStateOf("") }
    var dose by remember { mutableStateOf("1 tablet") }
    var time by remember { mutableStateOf("09:00") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Medicine Schedule", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(name, { name = it }, label = { Text("Medicine name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(dose, { dose = it }, label = { Text("Dose") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(time, { time = it }, label = { Text("HH:MM") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        val parts = time.split(":")
                        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
                        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
                        val item = store.addMedicine(name, dose, h, m)
                        ReminderScheduler.schedule(context, "med_${item.id}", "Medicine: ${item.name} (${item.dose})", h, m, RepeatMode.DAILY)
                        name = ""
                    },
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldReady, contentColor = VoidObsidian),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add & Schedule Daily Alert") }
            }
        }
        meds.forEach { m ->
            val taken = m.lastTakenDay == today
            HudCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(start = 6.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { store.toggleMedicineTaken(m.id) }) {
                        Icon(if (taken) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, "Taken", tint = if (taken) EmeraldReady else ArcCyan)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(m.name, style = MaterialTheme.typography.titleSmall)
                        Text("${m.dose} • %02d:%02d daily".format(m.hour, m.minute), style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = {
                        ReminderScheduler.cancel(context, "med_${m.id}")
                        store.deleteMedicine(m.id)
                    }) { Icon(Icons.Rounded.Delete, "Delete") }
                }
            }
        }
    }
}

@Composable
private fun WorkoutCard(store: JarvisToolboxStore, onVibrate: () -> Unit) {
    val logs by store.workouts.collectAsStateWithLifecycle()
    var ex by remember { mutableStateOf("") }
    var sets by remember { mutableStateOf("3") }
    var reps by remember { mutableStateOf("12") }
    var kg by remember { mutableStateOf("20") }
    var restSec by remember { mutableIntStateOf(0) }

    LaunchedEffect(restSec) {
        if (restSec > 0) {
            delay(1000L)
            restSec--
            if (restSec == 0) onVibrate()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Workout Logger & Rest Timer", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(ex, { ex = it }, label = { Text("Exercise (e.g., Pushups, Squat)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(sets, { sets = it }, label = { Text("Sets") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(reps, { reps = it }, label = { Text("Reps") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(kg, { kg = it }, label = { Text("Kg") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = { if (ex.isNotBlank()) { store.addWorkout(ex, sets.toIntOrNull() ?: 3, reps.toIntOrNull() ?: 10, kg.toFloatOrNull() ?: 0f); ex = "" } },
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Log Set") }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf(30, 60, 90).forEach { s -> OutlinedButton(onClick = { restSec = s }, modifier = Modifier.weight(1f)) { Text("${s}s Rest") } }
                }
                if (restSec > 0) StatusPill("Rest Timer: ${restSec}s remaining", AmberListening)
            }
        }
        logs.forEach { w ->
            HudCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(w.exercise, style = MaterialTheme.typography.titleSmall)
                        Text("${w.sets}×${w.reps} @ ${w.weightKg}kg • ${w.date}", style = MaterialTheme.typography.bodySmall, color = ArcCyan)
                    }
                    IconButton(onClick = { store.deleteWorkout(w.id) }) { Icon(Icons.Rounded.Delete, "Delete") }
                }
            }
        }
    }
}

@Composable
private fun BooksCard(store: JarvisToolboxStore) {
    val books by store.books.collectAsStateWithLifecycle()
    var title by remember { mutableStateOf("") }
    var total by remember { mutableStateOf("250") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Book Reading Progress", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Book title") }, singleLine = true, modifier = Modifier.weight(1.6f))
                    OutlinedTextField(total, { total = it.filter(Char::isDigit) }, label = { Text("Pages") }, singleLine = true, modifier = Modifier.weight(0.8f))
                }
                Button(
                    onClick = { if (title.isNotBlank()) { store.addBook(title, total.toIntOrNull() ?: 100); title = "" } },
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add Book") }
            }
        }
        books.forEach { b ->
            val pct = (b.currentPage.toFloat() / b.totalPages.coerceAtLeast(1)).coerceIn(0f, 1f)
            HudCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(b.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { store.deleteBook(b.id) }) { Icon(Icons.Rounded.Delete, "Delete") }
                    }
                    LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth().height(6.dp), color = EmeraldReady)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Page ${b.currentPage} / ${b.totalPages} (${(pct * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(onClick = { store.updateBookPage(b.id, b.currentPage + 10) }) { Text("+10p") }
                            OutlinedButton(onClick = { store.updateBookPage(b.id, b.currentPage + 25) }) { Text("+25p") }
                        }
                    }
                }
            }
        }
    }
}
