package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanContainer
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceStroke
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private data class LogEntry(
    val id: String,
    val title: String,
    val value: String,
    val done: Boolean,
    val createdAt: Long
)

private val TRACKER_CATS = listOf(
    "Income", "Udhaar", "Bills", "BP Log", "Glucose", "Weight", "Fasting",
    "Gratitude", "Vehicle", "Warranty", "Plants", "Pets", "Jobs",
    "Watchlist", "Society", "Maid/Staff", "LPG/Recharge", "FASTag", "Clips"
)

private const val LOGS_PREFS = "jarvis_universal_logs_v1"

@Composable
fun UniversalTrackersSection(
    onShare: (String) -> Unit,
    onSaveNote: (title: String, content: String) -> Unit,
    getLocationText: () -> String,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences(LOGS_PREFS, Context.MODE_PRIVATE) }

    var selectedCat by remember { mutableStateOf(TRACKER_CATS.first()) }
    var entries by remember(selectedCat) { mutableStateOf(loadEntries(prefs, selectedCat)) }
    var titleIn by remember { mutableStateOf("") }
    var valueIn by remember { mutableStateOf("") }

    // Saved parking pin
    var parkingPin by remember { mutableStateOf(prefs.getString("parking_pin", "").orEmpty()) }
    var parkingTime by remember { mutableStateOf(prefs.getString("parking_time", "").orEmpty()) }

    // Fasting timer state
    var fastStartMs by remember { mutableLongStateOf(prefs.getLong("fast_start_ms", 0L)) }
    var fastGoalHours by remember { mutableIntStateOf(prefs.getInt("fast_goal_hours", 16)) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(fastStartMs) {
        if (fastStartMs > 0L) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    val fmtTime = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TRACKER_CATS.forEach { cat ->
                FilterChip(
                    selected = selectedCat == cat,
                    onClick = { selectedCat = cat },
                    label = { Text(cat, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ArcCyanContainer,
                        selectedLabelColor = ArcCyan
                    ),
                    modifier = Modifier.testTag("tracker_cat_${cat.lowercase(Locale.US).replace('/', '_')}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Always show Saved Parking GPS Pin card at top for instant 1-tap access
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    border = BorderStroke(1.dp, SurfaceStroke)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = ArcCyan)
                            Text("Saved Parking GPS Pin", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        }
                        Text(
                            if (parkingPin.isBlank()) "No parking spot saved yet."
                            else "$parkingPin\nSaved: $parkingTime",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val loc = getLocationText()
                                    val ts = fmtTime.format(Date())
                                    parkingPin = loc
                                    parkingTime = ts
                                    prefs.edit().putString("parking_pin", loc).putString("parking_time", ts).apply()
                                },
                                modifier = Modifier.testTag("save_parking_pin_btn")
                            ) { Text("Save Pin") }
                            if (parkingPin.contains("https://maps.google.com")) {
                                OutlinedButton(onClick = {
                                    val url = Regex("https://\\S+").find(parkingPin)?.value?.trim().orEmpty()
                                    if (url.isNotEmpty()) {
                                        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                    }
                                }) {
                                    Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Maps")
                                }
                                IconButton(onClick = { onShare(parkingPin) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share parking pin", tint = ArcCyan)
                                }
                            }
                        }
                    }
                }
            }

            // Fasting live countdown card when Fasting tab is active
            if (selectedCat == "Fasting") {
                item {
                    val elapsedSec = if (fastStartMs > 0L) ((nowMs - fastStartMs) / 1000L).coerceAtLeast(0L) else 0L
                    val goalSec = fastGoalHours * 3600L
                    val remSec = (goalSec - elapsedSec).coerceAtLeast(0L)
                    val hh = remSec / 3600L
                    val mm = (remSec % 3600L) / 60L
                    val ss = remSec % 60L
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                        border = BorderStroke(1.dp, EmeraldReady.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Intermittent Fasting Timer ($fastGoalHours:${24 - fastGoalHours})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                if (fastStartMs == 0L) "Ready to start"
                                else if (remSec == 0L) "Goal reached! (${elapsedSec / 3600L}h elapsed)"
                                else String.format(Locale.US, "%02d:%02d:%02d remaining", hh, mm, ss),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldReady
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(16, 18, 20).forEach { hrs ->
                                    FilterChip(
                                        selected = fastGoalHours == hrs,
                                        onClick = {
                                            fastGoalHours = hrs
                                            prefs.edit().putInt("fast_goal_hours", hrs).apply()
                                        },
                                        label = { Text("${hrs}h") }
                                    )
                                }
                                Button(onClick = {
                                    if (fastStartMs == 0L) {
                                        fastStartMs = System.currentTimeMillis()
                                        prefs.edit().putLong("fast_start_ms", fastStartMs).apply()
                                    } else {
                                        val mins = ((System.currentTimeMillis() - fastStartMs) / 60000L)
                                        val newEntry = LogEntry(UUID.randomUUID().toString(), "Fast completed ($fastGoalHours:${24 - fastGoalHours})", "${mins / 60}h ${mins % 60}m", true, System.currentTimeMillis())
                                        entries = listOf(newEntry) + entries
                                        saveEntries(prefs, selectedCat, entries)
                                        fastStartMs = 0L
                                        prefs.edit().putLong("fast_start_ms", 0L).apply()
                                    }
                                }) {
                                    Text(if (fastStartMs == 0L) "Start" else "End & Log")
                                }
                                if (fastStartMs > 0L) {
                                    OutlinedButton(onClick = {
                                        fastStartMs = 0L
                                        prefs.edit().putLong("fast_start_ms", 0L).apply()
                                    }) { Text("Reset") }
                                }
                            }
                        }
                    }
                }
            }

            // Add entry form
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    border = BorderStroke(1.dp, SurfaceStroke)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Add to $selectedCat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        OutlinedTextField(
                            value = titleIn,
                            onValueChange = { titleIn = it },
                            label = { Text(hintFor(selectedCat).first) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("tracker_title_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = valueIn,
                                onValueChange = { valueIn = it },
                                label = { Text(hintFor(selectedCat).second) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("tracker_value_input")
                            )
                            Button(
                                onClick = {
                                    val t = titleIn.trim()
                                    if (t.isNotEmpty()) {
                                        val next = listOf(
                                            LogEntry(UUID.randomUUID().toString(), t, valueIn.trim(), false, System.currentTimeMillis())
                                        ) + entries
                                        entries = next
                                        saveEntries(prefs, selectedCat, next)
                                        titleIn = ""
                                        valueIn = ""
                                    }
                                },
                                modifier = Modifier.height(52.dp).testTag("tracker_add_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add entry")
                                Spacer(Modifier.size(4.dp))
                                Text("Add")
                            }
                        }
                        if (entries.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    val report = buildString {
                                        appendLine("Jarvis $selectedCat Log")
                                        entries.forEach { e ->
                                            appendLine("${if (e.done) "[x]" else "[ ]"} ${e.title}${if (e.value.isNotBlank()) " — ${e.value}" else ""}")
                                        }
                                    }
                                    onShare(report)
                                }) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Share List")
                                }
                                OutlinedButton(onClick = {
                                    val report = entries.joinToString("\n") { "• ${it.title}${if (it.value.isNotBlank()) " (${it.value})" else ""}" }
                                    onSaveNote("$selectedCat Log", report)
                                }) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Save Note")
                                }
                            }
                        }
                    }
                }
            }

            if (entries.isEmpty()) {
                item {
                    Text(
                        "No entries in $selectedCat yet. Add your first item above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            } else {
                items(entries, key = { it.id }) { entry ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                        border = BorderStroke(1.dp, SurfaceStroke)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    entries = entries.map { if (it.id == entry.id) it.copy(done = !it.done) else it }
                                    saveEntries(prefs, selectedCat, entries)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    if (entry.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = "Toggle done",
                                    tint = if (entry.done) EmeraldReady else TextSecondary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    entry.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = if (entry.done) TextSecondary else TextPrimary,
                                    textDecoration = if (entry.done) TextDecoration.LineThrough else TextDecoration.None
                                )
                                val meta = listOfNotNull(
                                    entry.value.takeIf { it.isNotBlank() },
                                    fmtTime.format(Date(entry.createdAt))
                                ).joinToString(" • ")
                                Text(meta, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            IconButton(
                                onClick = {
                                    entries = entries.filterNot { it.id == entry.id }
                                    saveEntries(prefs, selectedCat, entries)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete entry", tint = CoralAlert)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

private fun hintFor(cat: String): Pair<String, String> = when (cat) {
    "Income" -> "Source (e.g., Salary)" to "Amount (₹)"
    "Udhaar" -> "Person & Given/Taken" to "Amount (₹)"
    "Bills" -> "Bill name (e.g., Wi-Fi)" to "Amount / Due date"
    "BP Log" -> "Reading (e.g., 120/80 mmHg)" to "Pulse / Note"
    "Glucose" -> "Level (e.g., 96 mg/dL)" to "Fasting / Post-meal"
    "Weight" -> "Weight (e.g., 72.4 kg)" to "Note"
    "Fasting" -> "Fast note" to "Duration"
    "Gratitude" -> "3 good things today" to "Mood"
    "Vehicle" -> "Service / Fuel note" to "Odometer / ₹"
    "Warranty" -> "Product name" to "Expiry date"
    "Plants" -> "Plant name" to "Water every N days"
    "Pets" -> "Pet task / Vaccine" to "Due date"
    "Jobs" -> "Company & Role" to "Status"
    "Watchlist" -> "Movie / Show / Book" to "Platform / Note"
    "Society" -> "Month / Maintenance" to "Amount (₹)"
    "Maid/Staff" -> "Name & Attendance" to "Payout (₹)"
    "LPG/Recharge" -> "Cylinder / SIM / DTH" to "Due / ₹"
    "FASTag" -> "Trip / Recharge" to "Balance / ₹"
    "Clips" -> "Snippet / Template" to "Tag"
    else -> "Title" to "Value / Note"
}

private fun loadEntries(prefs: android.content.SharedPreferences, cat: String): List<LogEntry> {
    val raw = prefs.getString("cat_$cat", null) ?: return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            LogEntry(
                id = o.optString("id", UUID.randomUUID().toString()),
                title = o.optString("title"),
                value = o.optString("value"),
                done = o.optBoolean("done", false),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }
    }.getOrDefault(emptyList())
}

private fun saveEntries(prefs: android.content.SharedPreferences, cat: String, list: List<LogEntry>) {
    val arr = JSONArray()
    list.forEach { e ->
        arr.put(
            JSONObject()
                .put("id", e.id)
                .put("title", e.title)
                .put("value", e.value)
                .put("done", e.done)
                .put("createdAt", e.createdAt)
        )
    }
    prefs.edit().putString("cat_$cat", arr.toString()).apply()
}
