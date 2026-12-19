package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.JarvisAiService
import com.example.data.JarvisSettings
import com.example.data.JarvisToolboxStore
import com.example.device.AudioSynthEngine
import com.example.device.SynthMode
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberListening
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VoidObsidian
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AudioFunHubSection(
    store: JarvisToolboxStore,
    audioSynth: AudioSynthEngine,
    aiService: JarvisAiService,
    getSettings: () -> JarvisSettings,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onVibrate: () -> Unit,
    onSaveNote: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableIntStateOf(0) }
    var deadPixelColor by remember { mutableStateOf<Color?>(null) }
    val tabs = listOf("Focus Audio", "Story/TTS", "Recorder", "Speaker Test", "Recipe AI", "Trip Plan")

    val activePixel = deadPixelColor
    if (activePixel != null) {
        val cycle = listOf(Color.Red, Color.Green, Color.Blue, Color.White, Color.Black)
        Box(
            modifier = Modifier.fillMaxSize().background(activePixel).clickable {
                val idx = cycle.indexOf(activePixel)
                deadPixelColor = if (idx < 0 || idx == cycle.lastIndex) null else cycle[idx + 1]
            },
            contentAlignment = Alignment.Center
        ) {
            Text("Tap to cycle colors • exits after Black", color = if (activePixel == Color.White) Color.Black else Color.White)
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(title = "Audio, Fun & Lifestyle", subtitle = "Focus sounds, recorder, diagnostics, recipes & trips")
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEachIndexed { i, t -> FilterChip(selected = subTab == i, onClick = { subTab = i }, label = { Text(t) }) }
            }
        }
        item {
            when (subTab) {
                0 -> FocusSoundsCard(audioSynth)
                1 -> AudiobookReaderCard(aiService, getSettings, onSpeak, onStopSpeak)
                2 -> VoiceRecorderCard()
                3 -> DiagnosticsCard(audioSynth, onVibrate) { deadPixelColor = Color.Red }
                4 -> RecipeAiCard(aiService, getSettings, onSaveNote)
                else -> TripPlannerCard(store, aiService, getSettings, onSaveNote)
            }
        }
    }
}

@Composable
private fun FocusSoundsCard(audioSynth: AudioSynthEngine) {
    val scope = rememberCoroutineScope()
    var active by remember { mutableStateOf(audioSynth.activeMode) }
    var vol by remember { mutableFloatStateOf(audioSynth.volume) }

    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.GraphicEq, null, tint = ArcCyan)
                Text("Offline Focus Sounds Mixer", style = MaterialTheme.typography.titleSmall)
            }
            Text("Synthesized live in memory — zero downloads needed!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf(SynthMode.RAIN_NOISE, SynthMode.WHITE_NOISE, SynthMode.BROWN_NOISE).forEach { mode ->
                val isPlaying = active == mode
                Button(
                    onClick = {
                        if (isPlaying) { audioSynth.stop(); active = SynthMode.NONE }
                        else { audioSynth.start(scope, mode, vol); active = mode }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPlaying) EmeraldReady else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (isPlaying) VoidObsidian else MaterialTheme.colorScheme.onBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text(mode.label)
                }
            }
            Text("Volume: ${(vol * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
            Slider(vol, { vol = it; audioSynth.volume = it }, valueRange = 0.1f..1f)
        }
    }
}

@Composable
private fun AudiobookReaderCard(
    aiService: JarvisAiService,
    getSettings: () -> JarvisSettings,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var storyTopic by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Audiobook & Story Reader Mode", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(storyTopic, { storyTopic = it }, label = { Text("Generate short story topic (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedButton(
                onClick = {
                    scope.launch {
                        busy = true
                        text = try {
                            aiService.runQuickUtility("Write an engaging 2-minute spoken short story about '${storyTopic.ifBlank { "a clever space traveler" }}' without markdown symbols.", getSettings())
                        } catch (e: Exception) { "Could not generate story." }
                        busy = false
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (busy) "Writing Story..." else "Write AI Story") }
            OutlinedTextField(text, { text = it }, label = { Text("Paste article or story to read aloud") }, minLines = 5, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { if (text.isNotBlank()) onSpeak(text.take(3500)) },
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                    modifier = Modifier.weight(1f)
                ) { Icon(Icons.Rounded.VolumeUp, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Read Aloud") }
                OutlinedButton(onClick = onStopSpeak, modifier = Modifier.weight(1f)) { Icon(Icons.Rounded.Stop, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Stop") }
            }
        }
    }
}

@Composable
private fun VoiceRecorderCard() {
    val context = LocalContext.current
    val dir = remember { File(context.filesDir, "jarvis_recordings").apply { mkdirs() } }
    var clips by remember { mutableStateOf(dir.listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()) }
    var recording by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var playingPath by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            try { if (recording) recorder?.stop() } catch (_: Exception) {}
            try { recorder?.release() } catch (_: Exception) {}
            try { player?.release() } catch (_: Exception) {}
        }
    }

    fun startRec() {
        var r: MediaRecorder? = null
        try {
            val file = File(dir, "jarvis_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.m4a")
            r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setOutputFile(file.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            recording = true
        } catch (e: Exception) {
            try { r?.release() } catch (_: Exception) {}
            recorder = null
            recording = false
            Toast.makeText(context, "Recorder failed: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    fun stopRec() {
        try { recorder?.stop() } catch (_: Exception) {}
        try { recorder?.release() } catch (_: Exception) {}
        recorder = null
        recording = false
        clips = dir.listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startRec() else Toast.makeText(context, "Mic permission required.", Toast.LENGTH_SHORT).show()
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Voice Recorder & Clips", style = MaterialTheme.typography.titleSmall)
                if (recording) StatusPill("Recording audio...", CoralAlert)
                Button(
                    onClick = {
                        if (recording) stopRec()
                        else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startRec()
                        else permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (recording) CoralAlert else ArcCyan, contentColor = if (recording) Color.White else VoidObsidian),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(if (recording) Icons.Rounded.Stop else Icons.Rounded.Mic, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (recording) "Stop & Save Clip" else "Start Recording")
                }
            }
        }
        clips.forEach { file ->
            val isPlaying = playingPath == file.absolutePath
            HudCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(file.name, style = MaterialTheme.typography.bodyMedium)
                        Text("${file.length() / 1024} KB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        try { player?.release() } catch (_: Exception) {}
                        if (isPlaying) {
                            player = null; playingPath = null
                        } else {
                            try {
                                player = MediaPlayer().apply {
                                    setDataSource(file.absolutePath)
                                    prepare()
                                    setOnCompletionListener { playingPath = null }
                                    start()
                                }
                                playingPath = file.absolutePath
                            } catch (_: Exception) { Toast.makeText(context, "Playback error", Toast.LENGTH_SHORT).show() }
                        }
                    }) { Icon(if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, "Play", tint = EmeraldReady) }
                    IconButton(onClick = {
                        if (isPlaying) { try { player?.release() } catch (_: Exception) {}; player = null; playingPath = null }
                        file.delete()
                        clips = dir.listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()
                    }) { Icon(Icons.Rounded.Delete, "Delete") }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticsCard(audioSynth: AudioSynthEngine, onVibrate: () -> Unit, onStartDeadPixelTest: () -> Unit) {
    val scope = rememberCoroutineScope()
    var active by remember { mutableStateOf(audioSynth.activeMode) }
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Hardware & Speaker Diagnostics", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (active == SynthMode.TONE_440) { audioSynth.stop(); active = SynthMode.NONE }
                        else { audioSynth.start(scope, SynthMode.TONE_440, 0.7f); active = SynthMode.TONE_440 }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                    modifier = Modifier.weight(1f)
                ) { Text(if (active == SynthMode.TONE_440) "Stop Tone" else "440Hz Tone") }
                Button(
                    onClick = {
                        if (active == SynthMode.DUST_EJECT) { audioSynth.stop(); active = SynthMode.NONE }
                        else { audioSynth.start(scope, SynthMode.DUST_EJECT, 0.9f); active = SynthMode.DUST_EJECT }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberListening, contentColor = VoidObsidian),
                    modifier = Modifier.weight(1f)
                ) { Text(if (active == SynthMode.DUST_EJECT) "Stop 165Hz" else "Dust-Eject") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onVibrate, modifier = Modifier.weight(1f)) { Text("Test Vibrator") }
                OutlinedButton(onClick = onStartDeadPixelTest, modifier = Modifier.weight(1f)) { Text("Pixel Screen Test") }
            }
        }
    }
}

@Composable
private fun RecipeAiCard(aiService: JarvisAiService, getSettings: () -> JarvisSettings, onSaveNote: (String, String) -> Unit) {
    val scope = rememberCoroutineScope()
    var ingredients by remember { mutableStateOf("") }
    var recipe by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("AI Recipe Generator", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(ingredients, { ingredients = it }, label = { Text("Ingredients (e.g., paneer, onion, tomato)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        recipe = try {
                            aiService.runQuickUtility("Create 1 delicious, practical recipe using these ingredients: $ingredients. Include Prep Time, Ingredients list, and short numbered Steps.", getSettings())
                        } catch (e: Exception) { "Error: ${e.localizedMessage}" }
                        busy = false
                    }
                },
                enabled = !busy && ingredients.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldReady, contentColor = VoidObsidian),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (busy) "Cooking Idea..." else "Generate Recipe") }
            recipe?.let { r ->
                Text(r, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { onSaveNote("Recipe: $ingredients".take(60), r) }) {
                    Icon(Icons.Rounded.BookmarkAdd, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Save Recipe to Notes")
                }
            }
        }
    }
}

@Composable
private fun TripPlannerCard(
    store: JarvisToolboxStore,
    aiService: JarvisAiService,
    getSettings: () -> JarvisSettings,
    onSaveNote: (String, String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val savedPlan by store.tripPlan.collectAsStateWithLifecycle()
    var dest by remember { mutableStateOf("") }
    var days by remember { mutableStateOf("3") }
    var busy by remember { mutableStateOf(false) }
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Trip Itinerary & Packing Builder", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(dest, { dest = it }, label = { Text("Destination (e.g., Jaipur)") }, singleLine = true, modifier = Modifier.weight(1.6f))
                OutlinedTextField(days, { days = it.filter(Char::isDigit).take(2) }, label = { Text("Days") }, singleLine = true, modifier = Modifier.weight(0.7f))
            }
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        val plan = try {
                            aiService.runQuickUtility("Create a realistic ${days.ifBlank { "3" }}-day trip itinerary for $dest with daily highlights, food tips, and a short packing checklist.", getSettings())
                        } catch (e: Exception) { "Error: ${e.localizedMessage}" }
                        store.saveTripPlan(plan)
                        busy = false
                    }
                },
                enabled = !busy && dest.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (busy) "Planning..." else "Build Trip Plan") }
            if (savedPlan.isNotBlank()) {
                Text(savedPlan, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { onSaveNote("Trip Plan: ${dest.ifBlank { "Saved" }}", savedPlan) }) {
                    Icon(Icons.Rounded.BookmarkAdd, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Save to Notes")
                }
            }
        }
    }
}
