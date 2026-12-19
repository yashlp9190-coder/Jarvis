package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sos
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FavContact
import com.example.data.JarvisToolboxStore
import com.example.data.MedicalId
import com.example.device.AudioSynthEngine
import com.example.device.PhoneController
import com.example.device.SynthMode
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberListening
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VoidObsidian
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SafetyHubSection(
    store: JarvisToolboxStore,
    phoneController: PhoneController,
    audioSynth: AudioSynthEngine,
    getLocationText: () -> String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val contacts by store.contacts.collectAsStateWithLifecycle()
    val medId by store.medicalId.collectAsStateWithLifecycle()

    var showAddContact by remember { mutableStateOf(false) }
    var showMedDialog by remember { mutableStateOf(false) }
    var sirenActive by remember { mutableStateOf(audioSynth.activeMode == SynthMode.SIREN) }
    var showFakeCall by remember { mutableStateOf(false) }
    var fakeCallerName by remember { mutableStateOf("Mom") }

    if (showFakeCall) {
        FakeIncomingCallOverlay(
            callerName = fakeCallerName.ifBlank { "Incoming Call" },
            onDismiss = { showFakeCall = false }
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Safety & Emergency",
                subtitle = "SOS GPS link, siren, fake call, contacts & Medical ID"
            )
        }

        // #10 Emergency SOS + #11 Reached Safely + #13 Siren
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val firstPhone = contacts.firstOrNull()?.phone.orEmpty()
                                val loc = getLocationText()
                                val msg = "EMERGENCY SOS! I need help right now. $loc"
                                phoneController.composeSms(firstPhone, msg)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(52.dp).testTag("safety_sos_sms_button")
                        ) {
                            Icon(Icons.Rounded.Sos, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("SOS + GPS")
                        }
                        Button(
                            onClick = {
                                val firstPhone = contacts.firstOrNull()?.phone.orEmpty()
                                val time = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
                                val loc = getLocationText()
                                phoneController.sendWhatsApp(firstPhone, "I reached safely at $time. $loc")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldReady, contentColor = VoidObsidian),
                            modifier = Modifier.weight(1f).height(52.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Safe Check-In")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (sirenActive) {
                                    audioSynth.stop()
                                    sirenActive = false
                                } else {
                                    audioSynth.start(scope, SynthMode.SIREN, 0.9f)
                                    sirenActive = true
                                }
                            },
                            border = BorderStroke(1.dp, if (sirenActive) CoralAlert else AmberListening),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("safety_siren_button")
                        ) {
                            Icon(
                                if (sirenActive) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = if (sirenActive) CoralAlert else AmberListening
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (sirenActive) "Stop Siren" else "Loud Siren", color = if (sirenActive) CoralAlert else AmberListening)
                        }
                        OutlinedButton(
                            onClick = { showFakeCall = true },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("safety_fake_call_button")
                        ) {
                            Icon(Icons.Rounded.PhoneInTalk, contentDescription = null, tint = ArcCyan)
                            Spacer(Modifier.width(6.dp))
                            Text("Fake Call")
                        }
                    }
                    OutlinedTextField(
                        value = fakeCallerName,
                        onValueChange = { fakeCallerName = it.take(24) },
                        label = { Text("Fake caller name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // #14 Medical ID
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.MedicalInformation, contentDescription = null, tint = CoralAlert)
                            Text("Medical ID Card", style = MaterialTheme.typography.titleSmall)
                        }
                        Row {
                            IconButton(onClick = {
                                val txt = "MEDICAL ID\nBlood: ${medId.bloodGroup}\nAllergies: ${medId.allergies}\nConditions: ${medId.conditions}\nMeds: ${medId.medications}\nNote: ${medId.emergencyNote}"
                                phoneController.shareText(txt)
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share Medical ID")
                            }
                            TextButton(onClick = { showMedDialog = true }) { Text("Edit") }
                        }
                    }
                    if (medId.bloodGroup.isBlank() && medId.allergies.isBlank() && medId.conditions.isBlank()) {
                        Text("Tap Edit to save your blood group, allergies & medications.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        if (medId.bloodGroup.isNotBlank()) StatusPill("Blood Group: ${medId.bloodGroup}", CoralAlert)
                        if (medId.allergies.isNotBlank()) Text("Allergies: ${medId.allergies}", style = MaterialTheme.typography.bodySmall)
                        if (medId.conditions.isNotBlank()) Text("Conditions: ${medId.conditions}", style = MaterialTheme.typography.bodySmall)
                        if (medId.medications.isNotBlank()) Text("Medications: ${medId.medications}", style = MaterialTheme.typography.bodySmall)
                        if (medId.emergencyNote.isNotBlank()) Text("Note: ${medId.emergencyNote}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // #9 Favorite Speed-Dial Contacts
        item {
            SectionHeader(
                title = "Favorite Contacts",
                subtitle = "1-tap Dialer & WhatsApp speed dial",
                trailing = {
                    Button(
                        onClick = { showAddContact = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            )
        }

        if (contacts.isEmpty()) {
            item {
                Text(
                    text = "Add family or emergency contacts above for instant Dialer, WhatsApp, and SOS SMS.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(contacts, key = { it.id }) { c ->
                FavoriteContactRow(
                    contact = c,
                    onCall = { phoneController.openDialer(c.phone) },
                    onWhatsApp = { phoneController.sendWhatsApp(c.phone, "") },
                    onDelete = { store.deleteContact(c.id) }
                )
            }
        }
    }

    if (showAddContact) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var rel by remember { mutableStateOf("Family") }
        AlertDialog(
            onDismissRequest = { showAddContact = false },
            title = { Text("Add Trusted Contact") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (+91...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rel, onValueChange = { rel = it }, label = { Text("Relation") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = { store.addContact(name, phone, rel); showAddContact = false },
                    enabled = name.isNotBlank() && phone.any(Char::isDigit)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddContact = false }) { Text("Cancel") } }
        )
    }

    if (showMedDialog) {
        var blood by remember { mutableStateOf(medId.bloodGroup) }
        var allergies by remember { mutableStateOf(medId.allergies) }
        var cond by remember { mutableStateOf(medId.conditions) }
        var meds by remember { mutableStateOf(medId.medications) }
        var note by remember { mutableStateOf(medId.emergencyNote) }
        AlertDialog(
            onDismissRequest = { showMedDialog = false },
            title = { Text("Edit Medical ID") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = blood, onValueChange = { blood = it }, label = { Text("Blood Group (e.g., O+)") }, singleLine = true)
                    OutlinedTextField(value = allergies, onValueChange = { allergies = it }, label = { Text("Allergies") }, singleLine = true)
                    OutlinedTextField(value = cond, onValueChange = { cond = it }, label = { Text("Medical Conditions") }, singleLine = true)
                    OutlinedTextField(value = meds, onValueChange = { meds = it }, label = { Text("Medications") }, singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Emergency Note") }, maxLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    store.saveMedicalId(MedicalId(blood, allergies, cond, meds, note))
                    Toast.makeText(context, "Medical ID saved", Toast.LENGTH_SHORT).show()
                    showMedDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showMedDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun FavoriteContactRow(
    contact: FavContact,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onDelete: () -> Unit
) {
    HudCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(contact.name, style = MaterialTheme.typography.titleSmall)
                Text("${contact.relation} • ${contact.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onCall) { Icon(Icons.Rounded.Call, contentDescription = "Call", tint = EmeraldReady) }
            IconButton(onClick = onWhatsApp) { Icon(Icons.Rounded.Chat, contentDescription = "WhatsApp", tint = ArcCyan) }
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun FakeIncomingCallOverlay(callerName: String, onDismiss: () -> Unit) {
    var accepted by remember { mutableStateOf(false) }
    var elapsed by remember { mutableIntStateOf(0) }
    LaunchedEffect(accepted) {
        if (accepted) {
            while (true) {
                delay(1000L)
                elapsed++
            }
        }
    }
    Box(
        modifier = Modifier.fillMaxSize().background(VoidObsidian).padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 40.dp)) {
                Text(if (accepted) "Connected" else "Incoming Call", style = MaterialTheme.typography.labelLarge, color = if (accepted) EmeraldReady else ArcCyan)
                Spacer(Modifier.height(10.dp))
                Text(callerName, style = MaterialTheme.typography.displaySmall, color = Color.White)
                Spacer(Modifier.height(8.dp))
                if (accepted) {
                    Text("%02d:%02d".format(elapsed / 60, elapsed % 60), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = CoralAlert,
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.CallEnd, contentDescription = "End call", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                }
                if (!accepted) {
                    Surface(
                        onClick = { accepted = true },
                        shape = CircleShape,
                        color = EmeraldReady,
                        modifier = Modifier.size(68.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Call, contentDescription = "Accept call", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                    }
                }
            }
        }
    }
}
