package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ChatMessage
import com.example.data.DataUiState
import com.example.ui.JarvisOrbMode
import com.example.ui.JarvisViewModel
import com.example.ui.components.ArcReactorOrb
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberListening
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VioletThinking
import com.example.ui.theme.VoidObsidian

@Composable
fun JarvisHomeScreen(
    viewModel: JarvisViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.rmsLevel.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val errorText by viewModel.errorText.collectAsStateWithLifecycle()
    val followUps by viewModel.followUps.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    var micNotice by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    val messages = (messagesState as? DataUiState.Success)?.data.orEmpty()

    LaunchedEffect(messages.size, streamingReply) {
        val total = messages.size + if (streamingReply.isNotEmpty()) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem((total - 1).coerceAtLeast(0))
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micNotice = null
            viewModel.startListening()
        } else {
            micNotice = "Microphone permission denied. Type commands below or enable mic access in Settings."
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                val bitmap: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                        decoder.isMutableRequired = true
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        val maxSide = maxOf(info.size.width, info.size.height)
                        if (maxSide > 1024) {
                            val ratio = 1024f / maxSide.toFloat()
                            decoder.setTargetSize(
                                (info.size.width * ratio).toInt().coerceAtLeast(1),
                                (info.size.height * ratio).toInt().coerceAtLeast(1)
                            )
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                val scaled = scaleBitmapDown(bitmap, 1024)
                viewModel.analyzeImage(scaled, inputText)
                inputText = ""
            } catch (e: Exception) {
                micNotice = e.localizedMessage ?: "Could not read selected photo."
            }
        }
    }

    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val scaled = scaleBitmapDown(bitmap, 1024)
            viewModel.analyzeImage(scaled, inputText)
            inputText = ""
        }
    }

    fun triggerVoiceCapture() {
        if (isListening || isSpeaking) {
            viewModel.stopAllVoiceAndSos()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            micNotice = null
            viewModel.startListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val orbMode = when {
        !errorText.isNullOrBlank() -> JarvisOrbMode.ERROR
        isThinking -> JarvisOrbMode.THINKING
        isListening -> JarvisOrbMode.LISTENING
        isSpeaking -> JarvisOrbMode.SPEAKING
        else -> JarvisOrbMode.IDLE
    }
    val statusText = when (orbMode) {
        JarvisOrbMode.LISTENING -> "Listening..."
        JarvisOrbMode.THINKING -> "Processing..."
        JarvisOrbMode.SPEAKING -> "Speaking..."
        JarvisOrbMode.ERROR -> "Attention"
        JarvisOrbMode.IDLE -> if (settings.handsFreeLoop) "Hands-Free Armed" else "Online • Ready"
    }
    val statusColor = when (orbMode) {
        JarvisOrbMode.LISTENING -> AmberListening
        JarvisOrbMode.THINKING -> VioletThinking
        JarvisOrbMode.SPEAKING -> ArcCyan
        JarvisOrbMode.ERROR -> CoralAlert
        JarvisOrbMode.IDLE -> EmeraldReady
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top HUD Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "JARVIS",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Hello, ${settings.userNickname}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BatteryChargingFull,
                            contentDescription = "Battery",
                            tint = EmeraldReady,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${telemetry.batteryPercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
                StatusPill(label = statusText, dotColor = statusColor)
            }
        }

        // Voice Orb + Hands-Free Control Deck
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = if (settings.handsFreeLoop) ArcCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Hands-Free Loop",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Switch(
                        checked = settings.handsFreeLoop,
                        onCheckedChange = { enable ->
                            viewModel.toggleHandsFreeLoop(enable)
                            if (enable) triggerVoiceCapture()
                        },
                        modifier = Modifier.testTag("hands_free_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = VoidObsidian,
                            checkedTrackColor = ArcCyan
                        )
                    )
                }

                val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                ArcReactorOrb(
                    mode = orbMode,
                    rmsLevel = rmsLevel,
                    onClick = { triggerVoiceCapture() },
                    size = if (imeVisible) 96.dp else 152.dp
                )

                val helperLine = when {
                    isListening && partialTranscript.isNotBlank() -> "\"$partialTranscript\""
                    isListening -> "Speak now in Hindi, Hinglish, or English..."
                    isThinking -> "Executing command & thinking..."
                    isSpeaking -> "Speaking reply — tap orb to interrupt"
                    else -> "Tap the orb and tell Jarvis what to do"
                }
                Text(
                    text = helperLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isListening) AmberListening else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (isListening || isSpeaking) {
                    Spacer(Modifier.height(4.dp))
                    AssistChip(
                        onClick = { viewModel.stopAllVoiceAndSos() },
                        label = { Text("Stop", style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = {
                            Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = CoralAlert.copy(alpha = 0.16f),
                            labelColor = CoralAlert,
                            leadingIconContentColor = CoralAlert
                        ),
                        modifier = Modifier.testTag("stop_voice_chip")
                    )
                }
            }
        }

        // Error or permission notice
        AnimatedVisibility(visible = !errorText.isNullOrBlank() || !micNotice.isNullOrBlank()) {
            val text = errorText ?: micNotice.orEmpty()
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            viewModel.clearError()
                            micNotice = null
                        }
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Dismiss error",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Quick Voice Suggestion Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            followUps.forEach { chip ->
                AssistChip(
                    onClick = { viewModel.submitCommand(chip) },
                    label = { Text(chip, style = MaterialTheme.typography.bodySmall, maxLines = 1) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        labelColor = MaterialTheme.colorScheme.onBackground,
                        leadingIconContentColor = ArcCyan
                    )
                )
            }
        }

        // Conversation Stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty() && streamingReply.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ArcCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Try saying or typing:", style = MaterialTheme.typography.titleSmall, color = ArcCyan)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "• \"Torch jala do\" / \"Turn on flashlight\"\n• \"Alarm laga do subah 6:30 baje ka\"\n• \"YouTube khol do\" / \"Volume 50% kar do\"\n• \"Note likh kal office meeting hai\"\n• \"Task add karo gym jana hai high priority\"\n• Attach a photo for instant Vision AI analysis",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = messages,
                    key = { index, msg -> msg.id.ifBlank { "pending_${index}_${msg.role}" } }
                ) { _, msg ->
                    ChatBubble(msg)
                }
            }

            if (streamingReply.isNotEmpty()) {
                item(key = "streaming_bubble") {
                    ChatBubble(
                        ChatMessage(
                            id = "streaming",
                            role = "assistant",
                            text = streamingReply,
                            actionBadge = "Vision Streaming...",
                            actionExecuted = false
                        )
                    )
                }
            }
        }

        // Command Input Dock
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 8.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("attach_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = "Analyze photo from gallery",
                        tint = ArcCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = {
                        try {
                            cameraPreviewLauncher.launch(null)
                        } catch (e: Exception) {
                            micNotice = "Camera is unavailable on this device. Pick a photo from gallery instead."
                        }
                    },
                    modifier = Modifier.testTag("camera_vision_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = "Quick camera vision scan",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            "Command Jarvis...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                        unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank()) {
                                viewModel.submitCommand(inputText)
                                inputText = ""
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("command_input_field")
                )
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            viewModel.submitCommand(inputText)
                            inputText = ""
                        } else {
                            triggerVoiceCapture()
                        }
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ArcCyan.copy(alpha = 0.16f))
                        .testTag("send_or_mic_button")
                ) {
                    Icon(
                        imageVector = if (inputText.isNotBlank()) Icons.AutoMirrored.Rounded.Send else Icons.Rounded.Mic,
                        contentDescription = if (inputText.isNotBlank()) "Send command" else "Speak command",
                        tint = ArcCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(
                1.dp,
                if (isUser) ArcCyan.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
            )
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (!message.actionBadge.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(bottom = 5.dp)
                    ) {
                        Icon(
                            imageVector = if (message.actionExecuted) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (message.actionExecuted) EmeraldReady else ArcCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = message.actionBadge.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (message.actionExecuted) EmeraldReady else ArcCyan
                        )
                    }
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

private fun scaleBitmapDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
    val maxSide = maxOf(bitmap.width, bitmap.height)
    if (maxSide <= maxDimension) return bitmap
    val ratio = maxDimension.toFloat() / maxSide.toFloat()
    val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
    val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, w, h, true)
}
