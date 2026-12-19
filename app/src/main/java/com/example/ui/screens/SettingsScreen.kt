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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.auth.performSignOut
import com.example.data.JarvisLanguage
import com.example.data.ResponseStyle
import com.example.ui.JarvisViewModel
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VoidObsidian
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun SettingsScreen(
    viewModel: JarvisViewModel,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val user = Firebase.auth.currentUser
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var nicknameDraft by remember(settings.userNickname) { mutableStateOf(settings.userNickname) }
    var showCheatSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(title = "Jarvis Settings", subtitle = "Voice engine, persona & cloud account")
        }

        // Google Profile Card
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (user?.photoUrl != null) {
                        AsyncImage(
                            model = user.photoUrl,
                            contentDescription = "Profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(54.dp).clip(CircleShape)
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = ArcCyan.copy(alpha = 0.16f),
                            modifier = Modifier.size(54.dp)
                        ) {
                            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = ArcCyan)
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user?.displayName ?: "Jarvis User", style = MaterialTheme.typography.titleMedium)
                        Text(user?.email ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        StatusPill(label = "Cloud Synced", dotColor = EmeraldReady)
                    }
                }
            }
        }

        // Voice Engine & Language
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = ArcCyan, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Voice Language", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        JarvisLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.languageTag == lang.tag,
                                onClick = { viewModel.setLanguage(lang.tag) },
                                label = { Text(lang.label.substringBefore(" "), maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Speak Replies (TTS)", style = MaterialTheme.typography.titleSmall)
                            Text("Jarvis speaks every response aloud", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = settings.autoSpeakReplies, onCheckedChange = { viewModel.setAutoSpeak(it) })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hands-Free Continuous Loop", style = MaterialTheme.typography.titleSmall)
                            Text("Keep listening after Jarvis finishes speaking", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = settings.handsFreeLoop, onCheckedChange = { viewModel.toggleHandsFreeLoop(it) })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Keep Screen Awake", style = MaterialTheme.typography.titleSmall)
                            Text("Prevent sleep while Jarvis is open", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = settings.keepScreenAwake, onCheckedChange = { viewModel.setKeepScreenAwake(it) })
                    }

                    Text("Speech Speed: %.2fx".format(settings.speechRate), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(value = settings.speechRate, onValueChange = { viewModel.setSpeechRate(it) }, valueRange = 0.7f..1.6f)

                    Text("Voice Pitch: %.2f".format(settings.speechPitch), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(value = settings.speechPitch, onValueChange = { viewModel.setSpeechPitch(it) }, valueRange = 0.7f..1.4f)

                    Button(
                        onClick = { viewModel.testVoice() },
                        colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                        modifier = Modifier.fillMaxWidth().testTag("test_voice_button")
                    ) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Test Jarvis Voice")
                    }
                }
            }
        }

        // Persona & Nickname
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ArcCyan, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Assistant Persona", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = nicknameDraft,
                            onValueChange = { nicknameDraft = it.take(24) },
                            label = { Text("Call me...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = { viewModel.setNickname(nicknameDraft) }) {
                            Text("Save")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ResponseStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.responseStyle == style,
                                onClick = { viewModel.setResponseStyle(style) },
                                label = { Text(style.label.substringBefore(" "), maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Utilities & Account Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { showCheatSheet = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Voice Commands Guide")
                }
                OutlinedButton(
                    onClick = { viewModel.clearChatHistory() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Clear Chat History")
                }
                OutlinedButton(
                    onClick = {
                        viewModel.stopAllVoiceAndSos()
                        performSignOut(credentialManager, scope, onSignedOut)
                    },
                    border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert),
                    modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }

    if (showCheatSheet) {
        AlertDialog(
            onDismissRequest = { showCheatSheet = false },
            title = { Text("All Jarvis Voice Commands") },
            text = {
                Text(
                    text = "• Hardware: \"Torch on\", \"Torch off\", \"SOS strobe\", \"Volume 70%\", \"Phone vibrate\", \"Silent mode\"\n" +
                        "• Apps: \"YouTube khol do\", \"WhatsApp open karo\", \"Chrome\", \"Spotify\", \"Maps\", \"Camera\"\n" +
                        "• Clock: \"Alarm laga do 6:30 AM\", \"5 minute ka timer lagao\"\n" +
                        "• Comms: \"Dial 9876543210\", \"Send SMS\", \"Open email\", \"Share this\"\n" +
                        "• Settings: \"Wi-Fi panel kholo\", \"Bluetooth settings\", \"Display brightness\", \"Battery saver\"\n" +
                        "• Memory: \"Note likh...\", \"Task add karo...\", \"Reminder set karo...\", \"Daily briefing\"\n" +
                        "• Vision: Tap Gallery or Camera icon in chat to analyze photos with AI\n" +
                        "• Stop: \"Stop\", \"Chup ho jao\", \"Quiet\"",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(onClick = { showCheatSheet = false }) { Text("Got It") }
            }
        )
    }
}
