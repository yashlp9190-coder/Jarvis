package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.JarvisAiService
import com.example.data.JarvisBackupManager
import com.example.data.JarvisSettings
import com.example.data.MEGA_CATEGORIES
import com.example.data.MegaActionKind
import com.example.data.MegaCatalogData
import com.example.data.MegaTool
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberListening
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanContainer
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceStroke
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

private const val CATALOG_PREFS = "jarvis_catalog_prefs"
private const val KEY_PINNED = "pinned_ids"
private const val KEY_RECENT = "recent_ids"

@Composable
fun MegaCatalogHubSection(
    aiService: JarvisAiService,
    getSettings: () -> JarvisSettings,
    onOpenSuiteTab: (Int) -> Unit,
    onSpeak: (String) -> Unit,
    onShare: (String) -> Unit,
    onSaveNote: (title: String, content: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences(CATALOG_PREFS, Context.MODE_PRIVATE) }
    val allTools = remember { MegaCatalogData.allTools }

    var query by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf("All") }
    var pinnedIds by remember {
        mutableStateOf(
            prefs.getString(KEY_PINNED, "").orEmpty()
                .split(",").mapNotNull { it.toIntOrNull() }.toSet()
        )
    }
    var recentIds by remember {
        mutableStateOf(
            prefs.getString(KEY_RECENT, "").orEmpty()
                .split(",").mapNotNull { it.toIntOrNull() }
        )
    }
    var activeAiTool by remember { mutableStateOf<MegaTool?>(null) }

    fun togglePin(id: Int) {
        pinnedIds = if (id in pinnedIds) pinnedIds - id else pinnedIds + id
        prefs.edit().putString(KEY_PINNED, pinnedIds.joinToString(",")).apply()
    }

    fun recordRecent(id: Int) {
        recentIds = (listOf(id) + recentIds.filterNot { it == id }).take(12)
        prefs.edit().putString(KEY_RECENT, recentIds.joinToString(",")).apply()
    }

    fun launchTool(tool: MegaTool) {
        recordRecent(tool.id)
        if (tool.kind == MegaActionKind.SUITE_TAB) {
            onOpenSuiteTab(tool.suiteTabIndex)
        } else {
            activeAiTool = tool
        }
    }

    val filtered by remember(query, selectedCat, pinnedIds) {
        derivedStateOf {
            val q = query.trim().lowercase()
            allTools.filter { tool ->
                val catOk = when (selectedCat) {
                    "All" -> true
                    "Pinned" -> tool.id in pinnedIds
                    else -> tool.category == selectedCat
                }
                val qOk = q.isEmpty() ||
                    tool.title.lowercase().contains(q) ||
                    tool.hint.lowercase().contains(q) ||
                    tool.category.lowercase().contains(q) ||
                    "#${tool.id}".contains(q)
                catOk && qOk
            }
        }
    }

    val filterChips = remember { listOf("All", "Pinned") + MEGA_CATEGORIES.filterNot { it == "All" } }

    Column(modifier = modifier.fillMaxSize()) {
        // Search Header
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "All Tools Directory",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ArcCyanContainer
                ) {
                    Text(
                        "${filtered.size} / ${allTools.size} Tools",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            val online = remember { JarvisBackupManager.isOnline(ctx) }
            if (!online) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AmberContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Offline mode: NATIVE tools (Calcs, Studio, DevLab, Games, Logs, Sensors) work offline; AI tools need internet.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberListening,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search tools, #id, calculators, AI...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ArcCyan) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("catalog_search_input")
            )
        }

        // Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filterChips.forEach { cat ->
                FilterChip(
                    selected = selectedCat == cat,
                    onClick = { selectedCat = cat },
                    label = {
                        Text(if (cat == "Pinned") "Pinned (${pinnedIds.size})" else cat, maxLines = 1)
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ArcCyanContainer,
                        selectedLabelColor = ArcCyan
                    ),
                    modifier = Modifier.testTag("catalog_cat_${cat.lowercase().replace(" ", "_")}")
                )
            }
        }

        // Recent Shelf (when search empty & on All)
        if (query.isBlank() && selectedCat == "All" && recentIds.isNotEmpty()) {
            val recentTools = recentIds.mapNotNull { rid -> allTools.find { it.id == rid } }.take(6)
            if (recentTools.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    recentTools.forEach { tool ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceCard,
                            border = BorderStroke(1.dp, SurfaceStroke),
                            modifier = Modifier.clickable { launchTool(tool) }
                        ) {
                            Text(
                                tool.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Tool List
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    Text(
                        if (selectedCat == "Pinned") "No pinned tools yet. Tap the pin icon on any tool."
                        else "No tools matched \"$query\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            } else {
                items(filtered, key = { it.id }) { tool ->
                    CatalogToolRow(
                        tool = tool,
                        isPinned = tool.id in pinnedIds,
                        onTogglePin = { togglePin(tool.id) },
                        onLaunch = { launchTool(tool) }
                    )
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    activeAiTool?.let { tool ->
        AiWorkbenchDialog(
            tool = tool,
            aiService = aiService,
            getSettings = getSettings,
            onDismiss = { activeAiTool = null },
            onSpeak = onSpeak,
            onShare = onShare,
            onSaveNote = onSaveNote,
            onCopied = { Toast.makeText(ctx, "Copied to clipboard", Toast.LENGTH_SHORT).show() }
        )
    }
}

@Composable
private fun CatalogToolRow(
    tool: MegaTool,
    isPinned: Boolean,
    onTogglePin: () -> Unit,
    onLaunch: () -> Unit
) {
    val isNative = tool.kind == MegaActionKind.SUITE_TAB
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onLaunch)
            .testTag("catalog_tool_${tool.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.dp, SurfaceStroke)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "#${tool.id}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isNative) EmeraldContainer else ArcCyanContainer
                    ) {
                        Text(
                            if (isNative) "NATIVE" else "AI",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isNative) EmeraldReady else ArcCyan,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        tool.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    tool.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    tool.hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onTogglePin,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                    contentDescription = if (isPinned) "Unpin tool" else "Pin tool",
                    tint = if (isPinned) ArcCyan else TextSecondary
                )
            }
            IconButton(
                onClick = onLaunch,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    if (isNative) Icons.Rounded.OpenInNew else Icons.Rounded.AutoAwesome,
                    contentDescription = "Launch ${tool.title}",
                    tint = if (isNative) EmeraldReady else ArcCyan
                )
            }
        }
    }
}

@Composable
private fun AiWorkbenchDialog(
    tool: MegaTool,
    aiService: JarvisAiService,
    getSettings: () -> JarvisSettings,
    onDismiss: () -> Unit,
    onSpeak: (String) -> Unit,
    onShare: (String) -> Unit,
    onSaveNote: (title: String, content: String) -> Unit,
    onCopied: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var userInput by remember(tool.id) { mutableStateOf("") }
    var busy by remember(tool.id) { mutableStateOf(false) }
    var result by remember(tool.id) { mutableStateOf("") }
    var errorMsg by remember(tool.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("#${tool.id} • ${tool.category}", style = MaterialTheme.typography.labelSmall, color = ArcCyan)
                Text(tool.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(tool.hint, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                OutlinedTextField(
                    value = userInput,
                    onValueChange = { userInput = it },
                    label = { Text("Enter details / topic / text") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("ai_workbench_input")
                )
                Button(
                    onClick = {
                        if (busy) return@Button
                        val promptText = if (tool.aiPromptTemplate.contains("{input}")) {
                            tool.aiPromptTemplate.replace("{input}", userInput.ifBlank { tool.title })
                        } else {
                            "${tool.aiPromptTemplate}\n\n${userInput.ifBlank { tool.title }}"
                        }
                        busy = true
                        errorMsg = null
                        scope.launch {
                            runCatching {
                                aiService.runQuickUtility(promptText, getSettings())
                            }.onSuccess { out ->
                                result = out
                            }.onFailure { err ->
                                errorMsg = err.message ?: "AI request failed. Please try again."
                            }
                            busy = false
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("ai_workbench_run_btn")
                ) {
                    if (busy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.size(8.dp))
                        Text("Running...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Run with Jarvis AI")
                    }
                }
                errorMsg?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = CoralAlert)
                }
                if (result.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, SurfaceStroke),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            result,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = { onSpeak(result) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = "Read aloud", tint = ArcCyan)
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(result))
                            onCopied()
                        }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy result", tint = ArcCyan)
                        }
                        IconButton(onClick = { onShare("${tool.title}\n\n$result") }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share result", tint = ArcCyan)
                        }
                        OutlinedButton(
                            onClick = { onSaveNote(tool.title, result) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Save Note", maxLines = 1)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
