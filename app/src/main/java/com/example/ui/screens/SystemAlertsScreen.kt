package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SettingsVoice
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.JarvisToolboxStore
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.JarvisBackupManager
import com.example.ui.theme.AmberListening
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VoidObsidian

@Composable
fun SystemHubSection(
    store: JarvisToolboxStore,
    onOpenChatMic: () -> Unit,
    onShare: (String) -> Unit = {},
    onSaveBackupNote: (title: String, content: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cfg by store.alertsConfig.collectAsStateWithLifecycle()
    val online = remember { JarvisBackupManager.isOnline(context) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var restoreJson by remember { mutableStateOf("") }

    val restoreFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val count = JarvisBackupManager.importAllJson(context, text, store)
                Toast.makeText(context, "Restored $count saved entries!", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(context, "Restore failed: ${err.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "System & Smart Alerts",
                subtitle = "Shake launch, voice alerts, quick tile & cloud backup"
            )
        }
        item {
            StatusPill(
                if (online) "Online • AI, Cloud Sync & Live Feeds Ready"
                else "Offline • Calcs, Studio, DevLab, Games & Logs Ready",
                if (online) EmeraldReady else AmberListening
            )
        }

        // #3 Shake to launch
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.ScreenRotation, contentDescription = null, tint = ArcCyan, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Shake-to-Launch Mic", style = MaterialTheme.typography.titleSmall)
                        Text("Shake phone firmly while Jarvis is active to start listening", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = cfg.shakeEnabled,
                        onCheckedChange = { store.saveAlertsConfig(cfg.copy(shakeEnabled = it)) },
                        modifier = Modifier.testTag("shake_launch_switch")
                    )
                }
            }
        }

        // #5 Battery Voice Alert
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.BatteryAlert, contentDescription = null, tint = EmeraldReady, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Battery Voice Alerts", style = MaterialTheme.typography.titleSmall)
                            Text("Speak aloud on custom low / full charge levels", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = cfg.batteryVoiceAlert,
                            onCheckedChange = { store.saveAlertsConfig(cfg.copy(batteryVoiceAlert = it)) }
                        )
                    }
                    Text("Low alert at ${cfg.lowBatteryPct}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = cfg.lowBatteryPct.toFloat(),
                        onValueChange = { store.saveAlertsConfig(cfg.copy(lowBatteryPct = it.toInt())) },
                        valueRange = 10f..40f
                    )
                    Text("High / Full alert at ${cfg.highBatteryPct}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = cfg.highBatteryPct.toFloat(),
                        onValueChange = { store.saveAlertsConfig(cfg.copy(highBatteryPct = it.toInt())) },
                        valueRange = 70f..100f
                    )
                }
            }
        }

        // #6 Charger Greeting & #7 Bluetooth/Headset Greeting
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Power, contentDescription = null, tint = ArcCyan, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Charger Connect Greeting", style = MaterialTheme.typography.titleSmall)
                            Text("Announces charge status when plugged or unplugged", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = cfg.chargerGreeting,
                            onCheckedChange = { store.saveAlertsConfig(cfg.copy(chargerGreeting = it)) }
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.BluetoothAudio, contentDescription = null, tint = ArcCyan, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Headset & BT Announcement", style = MaterialTheme.typography.titleSmall)
                            Text("Speaks when headphones or Bluetooth connect", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = cfg.bluetoothGreeting,
                            onCheckedChange = { store.saveAlertsConfig(cfg.copy(bluetoothGreeting = it)) }
                        )
                    }
                }
            }
        }

        // #1 Quick Settings Tile, #2 Shortcuts, #4 Split-screen, #8 Default Assistant
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = EmeraldReady, modifier = Modifier.size(20.dp))
                        Text("Quick Tile, Shortcuts & Assistant", style = MaterialTheme.typography.titleSmall)
                    }
                    StatusPill("Quick Tile: Swipe Shade -> Edit -> Jarvis Mic", ArcCyan)
                    Text(
                        text = "• Long-press the Jarvis app icon for instant shortcuts: Mic, SOS, Calcs & Scan.\n" +
                            "• Split-screen / Mini HUD: Open Recents, tap the Jarvis icon and choose Split screen for floating chat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            try {
                                context.startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            } catch (_: Exception) {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }.onFailure {
                                    Toast.makeText(context, "Cannot open device settings.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.SettingsVoice, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Set Default Voice Assistant")
                    }
                    OutlinedButton(onClick = onOpenChatMic, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Splitscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open Jarvis Voice Chat")
                    }
                }
            }
        }

        // Full Local-to-Cloud Backup & Restore Hub
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = ArcCyan, modifier = Modifier.size(20.dp))
                        Text("Backup & Sync Local Data", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        "Back up all 19 Logs, Parking Pin, Pinned/Recent tools, Medical ID, Contacts, Health & Work stores to Cloud Notes or export JSON.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            val json = JarvisBackupManager.exportAllJson(context)
                            onSaveBackupNote("Jarvis Local Backup JSON", json)
                            Toast.makeText(context, "Backup saved to Cloud Notes!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldReady, contentColor = VoidObsidian),
                        modifier = Modifier.fillMaxWidth().testTag("backup_cloud_note_btn")
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save Backup to Cloud Notes")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val json = JarvisBackupManager.exportAllJson(context)
                                onShare(json)
                            },
                            modifier = Modifier.weight(1f).testTag("backup_export_json_btn")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export JSON", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showRestoreDialog = true },
                            modifier = Modifier.weight(1f).testTag("backup_restore_json_btn")
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Restore", maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("Restore Jarvis Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Pick a .json/.txt backup file or paste the JSON from your Cloud Backup Note.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = {
                            showRestoreDialog = false
                            restoreFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Pick Backup File") }
                    OutlinedTextField(
                        value = restoreJson,
                        onValueChange = { restoreJson = it },
                        label = { Text("Paste Backup JSON") },
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    runCatching {
                        val count = JarvisBackupManager.importAllJson(context, restoreJson, store)
                        Toast.makeText(context, "Restored $count saved entries!", Toast.LENGTH_SHORT).show()
                        restoreJson = ""
                        showRestoreDialog = false
                    }.onFailure { err ->
                        Toast.makeText(context, "Restore failed: ${err.message}", Toast.LENGTH_LONG).show()
                    }
                }) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) { Text("Cancel") }
            }
        )
    }
}
