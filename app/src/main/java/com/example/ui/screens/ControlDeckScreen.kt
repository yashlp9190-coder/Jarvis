package com.example.ui.screens

import android.media.AudioManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.JarvisViewModel
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberListening
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VoidObsidian

@Composable
fun ControlDeckScreen(
    viewModel: JarvisViewModel,
    modifier: Modifier = Modifier
) {
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val utilityOutput by viewModel.utilityOutput.collectAsStateWithLifecycle()
    val utilityBusy by viewModel.utilityBusy.collectAsStateWithLifecycle()

    var toolInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Phone Command Deck",
                subtitle = "${telemetry.deviceModel.ifBlank { "Android Device" }} • ${telemetry.networkLabel}",
                trailing = {
                    OutlinedButton(onClick = { viewModel.refreshTelemetry() }) {
                        Text("Refresh", style = MaterialTheme.typography.labelMedium)
                    }
                }
            )
        }

        // Live Telemetry Metrics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val ramPct = if (telemetry.ramTotalMb > 0) (telemetry.ramUsedMb.toFloat() / telemetry.ramTotalMb).coerceIn(0f, 1f) else 0f
                val storPct = if (telemetry.storageTotalGb > 0) (telemetry.storageUsedGb / telemetry.storageTotalGb).coerceIn(0f, 1f) else 0f

                TelemetryCard(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = "Battery",
                    value = "${telemetry.batteryPercent}%",
                    detail = if (telemetry.charging) "Charging • ${telemetry.batteryTempC}°C" else "${telemetry.batteryTempC}°C",
                    progress = telemetry.batteryPercent / 100f,
                    accent = if (telemetry.batteryPercent <= 20) CoralAlert else EmeraldReady,
                    modifier = Modifier.weight(1f)
                )
                TelemetryCard(
                    icon = Icons.Rounded.Memory,
                    title = "RAM",
                    value = "${(ramPct * 100).toInt()}%",
                    detail = "%.1f / %.1f GB".format(telemetry.ramUsedMb / 1024f, telemetry.ramTotalMb / 1024f),
                    progress = ramPct,
                    accent = ArcCyan,
                    modifier = Modifier.weight(1f)
                )
                TelemetryCard(
                    icon = Icons.Rounded.Storage,
                    title = "Storage",
                    value = "${(storPct * 100).toInt()}%",
                    detail = "%.0f / %.0f GB".format(telemetry.storageUsedGb, telemetry.storageTotalGb),
                    progress = storPct,
                    accent = AmberListening,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Hardware Instant Controls
        item {
            SectionHeader(title = "Hardware Toggles", subtitle = "Direct on-device control")
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ActionGridTile(
                    icon = if (telemetry.torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                    label = if (telemetry.torchOn) "Torch ON" else "Torch OFF",
                    accent = if (telemetry.torchOn) AmberListening else ArcCyan,
                    highlighted = telemetry.torchOn,
                    onClick = { viewModel.toggleTorch() },
                    modifier = Modifier.weight(1f).testTag("toggle_torch_button")
                )
                ActionGridTile(
                    icon = Icons.Rounded.Warning,
                    label = "SOS Strobe",
                    accent = CoralAlert,
                    highlighted = false,
                    onClick = { viewModel.triggerSosStrobe() },
                    modifier = Modifier.weight(1f).testTag("sos_strobe_button")
                )
                ActionGridTile(
                    icon = Icons.Rounded.Vibration,
                    label = "Vibrate",
                    accent = ArcCyan,
                    highlighted = false,
                    onClick = { viewModel.pingVibrate() },
                    modifier = Modifier.weight(1f).testTag("vibrate_button")
                )
                ActionGridTile(
                    icon = Icons.Rounded.LightMode,
                    label = if (settings.keepScreenAwake) "Awake ON" else "Keep Awake",
                    accent = if (settings.keepScreenAwake) EmeraldReady else ArcCyan,
                    highlighted = settings.keepScreenAwake,
                    onClick = { viewModel.setKeepScreenAwake(!settings.keepScreenAwake) },
                    modifier = Modifier.weight(1f).testTag("keep_awake_button")
                )
            }
        }

        // Audio & Ringer Deck
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = ArcCyan, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Audio & Ringer Control", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val systemMediaPct = (telemetry.mediaVolume * 100f / telemetry.mediaMaxVolume.coerceAtLeast(1))
                    var mediaDragPct by remember(telemetry.mediaVolume, telemetry.mediaMaxVolume) { mutableFloatStateOf(systemMediaPct) }
                    Text(
                        text = "Media Volume: ${mediaDragPct.toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = mediaDragPct,
                        onValueChange = { mediaDragPct = it },
                        onValueChangeFinished = { viewModel.setVolume(AudioManager.STREAM_MUSIC, mediaDragPct.toInt()) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(thumbColor = ArcCyan, activeTrackColor = ArcCyan)
                    )

                    val systemRingPct = (telemetry.ringVolume * 100f / telemetry.ringMaxVolume.coerceAtLeast(1))
                    var ringDragPct by remember(telemetry.ringVolume, telemetry.ringMaxVolume) { mutableFloatStateOf(systemRingPct) }
                    Text(
                        text = "Ring Volume: ${ringDragPct.toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = ringDragPct,
                        onValueChange = { ringDragPct = it },
                        onValueChangeFinished = { viewModel.setVolume(AudioManager.STREAM_RING, ringDragPct.toInt()) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(thumbColor = EmeraldReady, activeTrackColor = EmeraldReady)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = telemetry.ringerMode == AudioManager.RINGER_MODE_NORMAL,
                            onClick = { viewModel.setRinger("normal") },
                            label = { Text("Normal") },
                            leadingIcon = { Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = telemetry.ringerMode == AudioManager.RINGER_MODE_VIBRATE,
                            onClick = { viewModel.setRinger("vibrate") },
                            label = { Text("Vibrate") },
                            leadingIcon = { Icon(Icons.Rounded.Vibration, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = telemetry.ringerMode == AudioManager.RINGER_MODE_SILENT,
                            onClick = { viewModel.setRinger("silent") },
                            label = { Text("Silent") },
                            leadingIcon = { Icon(Icons.Rounded.NotificationsOff, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // System Settings Panels
        item {
            SectionHeader(title = "System Panels & Connectivity", subtitle = "Open Android controls in one tap")
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionGridTile(Icons.Rounded.Wifi, "Wi-Fi", ArcCyan, false, { viewModel.openSystemAction("Wi-Fi") { it.openSettings("wifi") } }, Modifier.weight(1f))
                    ActionGridTile(Icons.Rounded.Bluetooth, "Bluetooth", ArcCyan, false, { viewModel.openSystemAction("Bluetooth") { it.openSettings("bluetooth") } }, Modifier.weight(1f))
                    ActionGridTile(Icons.Rounded.Brightness6, "Display", AmberListening, false, { viewModel.openSystemAction("Display") { it.openSettings("display") } }, Modifier.weight(1f))
                    ActionGridTile(Icons.Rounded.Flight, "Airplane", CoralAlert, false, { viewModel.openSystemAction("Airplane") { it.openSettings("airplane") } }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionGridTile(Icons.Rounded.LocationOn, "GPS", EmeraldReady, false, { viewModel.openSystemAction("Location") { it.openSettings("location") } }, Modifier.weight(1f))
                    ActionGridTile(Icons.Rounded.BatteryChargingFull, "Power", EmeraldReady, false, { viewModel.openSystemAction("Battery") { it.openSettings("battery") } }, Modifier.weight(1f))
                    ActionGridTile(Icons.Rounded.VolumeUp, "Sound", ArcCyan, false, { viewModel.openSystemAction("Sound") { it.openSettings("sound") } }, Modifier.weight(1f))
                    ActionGridTile(Icons.Rounded.Settings, "Settings", MaterialTheme.colorScheme.onSurfaceVariant, false, { viewModel.openSystemAction("Settings") { it.openSettings("main") } }, Modifier.weight(1f))
                }
            }
        }

        // Quick Phone Actions & Apps
        item {
            SectionHeader(title = "Phone Actions & App Launcher", subtitle = "Hands-free shortcuts")
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionGridTile(Icons.Rounded.Call, "Dialer", EmeraldReady, false, { viewModel.openSystemAction("Dialer") { it.openDialer("") } }, Modifier.weight(1f))
                    ActionGridTile(Icons.Rounded.Sms, "SMS", ArcCyan, false, { viewModel.openSystemAction("SMS") { it.composeSms("", "") } }, Modifier.weight(1f))
                    ActionGridTile(Icons.Rounded.Email, "Email", AmberListening, false, { viewModel.openSystemAction("Email") { it.composeEmail("", "") } }, Modifier.weight(1f))
                    ActionGridTile(Icons.Rounded.CameraAlt, "Camera", CoralAlert, false, { viewModel.openSystemAction("Camera") { it.openCamera() } }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionGridTile(Icons.Rounded.Alarm, "Alarm 7AM", AmberListening, false, { viewModel.openSystemAction("Alarm") { it.setAlarm(7, 0, "Jarvis Morning Alarm") } }, Modifier.weight(1f))
                    ActionGridTile(Icons.Rounded.Timer, "Timer 5m", ArcCyan, false, { viewModel.openSystemAction("Timer") { it.setTimer(5, "Quick Timer") } }, Modifier.weight(1f))
                    ActionGridTile(Icons.Rounded.CalendarMonth, "Calendar", EmeraldReady, false, { viewModel.openSystemAction("Calendar") { it.launchApp("calendar") } }, Modifier.weight(1f))
                    ActionGridTile(Icons.Rounded.Calculate, "Calculator", MaterialTheme.colorScheme.onSurfaceVariant, false, { viewModel.openSystemAction("Calculator") { it.launchApp("calculator") } }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionGridTile(Icons.Rounded.PlayArrow, "YouTube", CoralAlert, false, { viewModel.openSystemAction("YouTube") { it.launchApp("youtube") } }, Modifier.weight(1f))
                    ActionGridTile(Icons.Rounded.Map, "Maps", EmeraldReady, false, { viewModel.openSystemAction("Maps") { it.openMaps("restaurants near me") } }, Modifier.weight(1f))
                    ActionGridTile(Icons.Rounded.MusicNote, "Spotify", EmeraldReady, false, { viewModel.openSystemAction("Spotify") { it.launchApp("spotify") } }, Modifier.weight(1f))
                    ActionGridTile(Icons.Rounded.Public, "Chrome", ArcCyan, false, { viewModel.openSystemAction("Chrome") { it.launchApp("chrome") } }, Modifier.weight(1f))
                }
            }
        }

        // Instant AI Utility Toolbox
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ArcCyan, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Jarvis Instant AI Toolbox", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = toolInput,
                        onValueChange = { toolInput = it },
                        placeholder = { Text("Enter text to translate, summarize, solve or search...") },
                        modifier = Modifier.fillMaxWidth().testTag("ai_tool_input"),
                        maxLines = 3
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (toolInput.isNotBlank()) {
                                    viewModel.runQuickAiTool(
                                        "Translate",
                                        "If this is Hindi/Hinglish translate to natural English; if English translate to natural Hindi (Roman Hinglish): $toolInput"
                                    )
                                }
                            },
                            enabled = !utilityBusy && toolInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Translate", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                if (toolInput.isNotBlank()) {
                                    viewModel.runQuickAiTool(
                                        "Summarize",
                                        "Summarize this cleanly in 2-3 bullet points: $toolInput"
                                    )
                                }
                            },
                            enabled = !utilityBusy && toolInput.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Summarize", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                if (toolInput.isNotBlank()) {
                                    viewModel.openSystemAction("Search") { it.webSearch(toolInput) }
                                }
                            },
                            enabled = toolInput.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Web", maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val query = toolInput.trim().ifBlank { "lofi focus music" }
                                viewModel.openSystemAction("YouTube") { it.searchYouTube(query) }
                            },
                            modifier = Modifier.weight(1f).testTag("control_youtube_search_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("YT Play", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val msg = toolInput.trim()
                                viewModel.openSystemAction("WhatsApp") { it.sendWhatsApp("", msg) }
                            },
                            modifier = Modifier.weight(1f).testTag("control_whatsapp_button")
                        ) {
                            Icon(Icons.Rounded.Chat, contentDescription = null, tint = EmeraldReady, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("WhatsApp", maxLines = 1)
                        }
                    }

                    if (utilityBusy) {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ArcCyan)
                            Text("Running Jarvis AI tool...", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    if (!utilityOutput.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = utilityOutput.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { viewModel.clearUtilityOutput() }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close output", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryCard(
    icon: ImageVector,
    title: String,
    value: String,
    detail: String,
    progress: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground, maxLines = 1)
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(4.dp),
                color = accent,
                trackColor = accent.copy(alpha = 0.16f)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActionGridTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(78.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (highlighted) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
