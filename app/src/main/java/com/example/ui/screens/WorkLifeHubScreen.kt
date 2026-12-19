package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.JarvisAiService
import com.example.data.JarvisSettings
import com.example.data.JarvisToolboxStore
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberListening
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VioletThinking
import com.example.ui.theme.VoidObsidian
import kotlinx.coroutines.launch

@Composable
fun WorkLifeHubSection(
    store: JarvisToolboxStore,
    aiService: JarvisAiService,
    getSettings: () -> JarvisSettings,
    onSaveNote: (String, String) -> Unit,
    onShare: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Flashcards", "Meeting", "Rewriter", "Interview", "Bio/CV", "Grocery", "Fuel")

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(title = "Study, Work & Daily Life", subtitle = "Flashcards, AI writing, interview coach, grocery & fuel")
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEachIndexed { i, t -> FilterChip(selected = subTab == i, onClick = { subTab = i }, label = { Text(t) }) }
            }
        }
        item {
            when (subTab) {
                0 -> FlashcardsCard(store)
                1 -> AiTextWorkbenchCard(
                    title = "Meeting Notes & Action Items",
                    label = "Paste or dictate meeting notes",
                    buttonText = "Extract Actions",
                    promptBuilder = { "Convert these meeting notes into: 1) Summary, 2) Key Decisions, 3) Action Items with checkboxes:\n$it" },
                    aiService = aiService,
                    getSettings = getSettings,
                    onSaveNote = { onSaveNote("Meeting Minutes", it) },
                    onShare = onShare
                )
                2 -> ToneRewriterCard(aiService, getSettings, onShare)
                3 -> AiTextWorkbenchCard(
                    title = "Mock Interview Coach",
                    label = "Enter role + your answer (or just role for a question)",
                    buttonText = "Ask / Evaluate",
                    promptBuilder = { "Act as an expert interviewer. If this looks like a job role only, ask 1 crisp interview question. If it includes an answer, score it /10 and give concise improvement tips:\n$it" },
                    aiService = aiService,
                    getSettings = getSettings,
                    onSaveNote = { onSaveNote("Interview Feedback", it) },
                    onShare = onShare
                )
                4 -> AiTextWorkbenchCard(
                    title = "Bio & Resume Summary Builder",
                    label = "Your name, role, experience & top skills",
                    buttonText = "Build Bio / CV",
                    promptBuilder = { "Write 1 crisp LinkedIn headline, 1 professional resume summary (3 lines), and 3 impactful bullet points based on:\n$it" },
                    aiService = aiService,
                    getSettings = getSettings,
                    onSaveNote = { onSaveNote("Resume Bio", it) },
                    onShare = onShare
                )
                5 -> GroceryCard(store, onShare)
                else -> FuelMileageCard(store)
            }
        }
    }
}

@Composable
private fun FlashcardsCard(store: JarvisToolboxStore) {
    val cards by store.flashcards.collectAsStateWithLifecycle()
    var front by remember { mutableStateOf("") }
    var back by remember { mutableStateOf("") }
    var flippedId by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Flashcards Deck (${cards.count { it.mastered }}/${cards.size} mastered)", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(front, { front = it }, label = { Text("Question / Front") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(back, { back = it }, label = { Text("Answer / Back") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = { if (front.isNotBlank() && back.isNotBlank()) { store.addFlashcard(front, back); front = ""; back = "" } },
                    colors = ButtonDefaults.buttonColors(containerColor = VioletThinking),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add Flashcard") }
            }
        }
        cards.forEach { c ->
            val flipped = flippedId == c.id
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { flippedId = if (flipped) null else c.id },
                shape = RoundedCornerShape(16.dp),
                color = if (flipped) ArcCyan.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, if (c.mastered) EmeraldReady else ArcCyan.copy(alpha = 0.4f))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(if (flipped) "Answer (tap to flip)" else "Question (tap to flip)", if (flipped) EmeraldReady else ArcCyan)
                        IconButton(onClick = { store.deleteFlashcard(c.id) }) { Icon(Icons.Rounded.Delete, "Delete") }
                    }
                    Text(if (flipped) c.back else c.front, style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = { store.toggleFlashcardMastered(c.id) }) {
                        Text(if (c.mastered) "Mastered ✓" else "Mark Mastered")
                    }
                }
            }
        }
    }
}

@Composable
private fun AiTextWorkbenchCard(
    title: String,
    label: String,
    buttonText: String,
    promptBuilder: (String) -> String,
    aiService: JarvisAiService,
    getSettings: () -> JarvisSettings,
    onSaveNote: (String) -> Unit,
    onShare: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(input, { input = it }, label = { Text(label) }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        output = try { aiService.runQuickUtility(promptBuilder(input), getSettings()) } catch (e: Exception) { "Error: ${e.localizedMessage}" }
                        busy = false
                    }
                },
                enabled = !busy && input.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = VoidObsidian)
                else Text(buttonText)
            }
            output?.let { res ->
                Text(res, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText(title, res))
                        Toast.makeText(context, "Copied!", Toast.LENGTH_SHORT).show()
                    }, modifier = Modifier.weight(1f)) { Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Copy") }
                    OutlinedButton(onClick = { onShare(res) }, modifier = Modifier.weight(1f)) { Text("Share") }
                    Button(onClick = { onSaveNote(res) }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldReady, contentColor = VoidObsidian), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.BookmarkAdd, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun ToneRewriterCard(aiService: JarvisAiService, getSettings: () -> JarvisSettings, onShare: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var tone by remember { mutableStateOf("Formal") }
    var output by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Email / WhatsApp Tone Rewriter", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(input, { input = it }, label = { Text("Paste draft message") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Formal", "Friendly", "Short & Crisp", "Hinglish", "Polite Apology").forEach { t ->
                    FilterChip(selected = tone == t, onClick = { tone = t }, label = { Text(t) })
                }
            }
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        output = try {
                            aiService.runQuickUtility("Rewrite this message in a '$tone' tone. Return ONLY the rewritten message:\n$input", getSettings())
                        } catch (e: Exception) { "Error: ${e.localizedMessage}" }
                        busy = false
                    }
                },
                enabled = !busy && input.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (busy) "Rewriting..." else "Rewrite Message") }
            output?.let { res ->
                Text(res, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Rewrite", res))
                        Toast.makeText(context, "Copied!", Toast.LENGTH_SHORT).show()
                    }, modifier = Modifier.weight(1f)) { Text("Copy") }
                    Button(onClick = { onShare(res) }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldReady, contentColor = VoidObsidian), modifier = Modifier.weight(1f)) { Text("Share") }
                }
            }
        }
    }
}

@Composable
private fun GroceryCard(store: JarvisToolboxStore, onShare: (String) -> Unit) {
    val items by store.groceries.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("1") }
    var price by remember { mutableStateOf("") }
    val estTotal = items.sumOf { it.price }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Grocery Checklist • Est. ₹%.0f".format(estTotal), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Item") }, singleLine = true, modifier = Modifier.weight(1.5f))
                    OutlinedTextField(qty, { qty = it }, label = { Text("Qty") }, singleLine = true, modifier = Modifier.weight(0.7f))
                    OutlinedTextField(price, { price = it }, label = { Text("₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(0.8f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { if (name.isNotBlank()) { store.addGrocery(name, qty, price.toDoubleOrNull() ?: 0.0); name = ""; price = "" } },
                        colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                        modifier = Modifier.weight(1f)
                    ) { Text("Add") }
                    OutlinedButton(onClick = {
                        val txt = items.joinToString("\n") { "${if (it.checked) "[x]" else "[ ]"} ${it.name} (${it.qty}) - ₹%.0f".format(it.price) }
                        if (txt.isNotBlank()) onShare("Grocery List (Est ₹%.0f):\n$txt".format(estTotal))
                    }, modifier = Modifier.weight(1f)) { Text("Share List") }
                }
            }
        }
        items.forEach { g ->
            HudCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(start = 6.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { store.toggleGrocery(g.id) }) {
                        Icon(if (g.checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank, "Toggle", tint = if (g.checked) EmeraldReady else ArcCyan)
                    }
                    Text(
                        "${g.name} (${g.qty})",
                        textDecoration = if (g.checked) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f)
                    )
                    Text("₹%.0f".format(g.price), color = AmberListening, style = MaterialTheme.typography.labelLarge)
                    IconButton(onClick = { store.deleteGrocery(g.id) }) { Icon(Icons.Rounded.Delete, "Delete") }
                }
            }
        }
    }
}

@Composable
private fun FuelMileageCard(store: JarvisToolboxStore) {
    val logs by store.fuelLogs.collectAsStateWithLifecycle()
    var vehicle by remember { mutableStateOf("Bike") }
    var odo by remember { mutableStateOf("") }
    var liters by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }

    val avgMileage = remember(logs) {
        if (logs.size < 2) null else {
            val sorted = logs.sortedBy { it.odoKm }
            val dist = sorted.last().odoKm - sorted.first().odoKm
            val totalFuel = sorted.drop(1).sumOf { it.liters }
            if (dist > 0 && totalFuel > 0) dist / totalFuel else null
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.LocalGasStation, null, tint = AmberListening)
                    Text("Fuel Mileage & Service Log", style = MaterialTheme.typography.titleSmall)
                }
                if (avgMileage != null) StatusPill("Avg Mileage: %.1f km/L".format(avgMileage), EmeraldReady)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(vehicle, { vehicle = it }, label = { Text("Vehicle") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(odo, { odo = it }, label = { Text("Odo km") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(liters, { liters = it }, label = { Text("Liters") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(cost, { cost = it }, label = { Text("Cost ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        val o = odo.toDoubleOrNull() ?: 0.0
                        val l = liters.toDoubleOrNull() ?: 0.0
                        val c = cost.toDoubleOrNull() ?: 0.0
                        if (o > 0 && l > 0) { store.addFuelLog(vehicle, o, l, c); odo = ""; liters = ""; cost = "" }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Log Refuel") }
            }
        }
        logs.forEach { f ->
            HudCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${f.vehicle} • %.0f km (${f.date})".format(f.odoKm), style = MaterialTheme.typography.titleSmall)
                        Text("%.2f L • ₹%.0f (₹%.1f/L)".format(f.liters, f.cost, if (f.liters > 0) f.cost / f.liters else 0.0), style = MaterialTheme.typography.bodySmall, color = AmberListening)
                    }
                    IconButton(onClick = { store.deleteFuelLog(f.id) }) { Icon(Icons.Rounded.Delete, "Delete") }
                }
            }
        }
    }
}
