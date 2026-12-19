package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ChatMessage
import com.example.data.DataUiState
import com.example.data.DeviceTelemetry
import com.example.data.ExpenseCategory
import com.example.data.JarvisActionType
import com.example.data.JarvisAiService
import com.example.data.JarvisPreferences
import com.example.data.JarvisRepository
import com.example.data.JarvisSettings
import com.example.data.JarvisToolboxStore
import com.example.data.NoteCategory
import com.example.data.NoteItem
import com.example.data.ReminderItem
import com.example.data.RepeatMode
import com.example.data.ResponseStyle
import com.example.data.RoutineItem
import com.example.data.TaskItem
import com.example.data.TaskPriority
import com.example.data.TorchAction
import com.example.device.ActionResult
import com.example.device.AudioSynthEngine
import com.example.device.JarvisEventMonitor
import com.example.device.LiveFeedsService
import com.example.device.PhoneController
import com.example.device.ReminderScheduler
import com.example.device.SensorHudEngine
import com.example.device.VoiceEngine
import com.example.device.WeatherService
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "JarvisViewModel"

enum class JarvisOrbMode { IDLE, LISTENING, THINKING, SPEAKING, ERROR }

class JarvisViewModel(
    private val appContext: Context,
    private val repository: JarvisRepository,
    private val preferences: JarvisPreferences,
    private val aiService: JarvisAiService,
    private val phoneController: PhoneController
) : ViewModel() {

    private fun <T> Flow<List<T>>.asUiState(label: String): StateFlow<DataUiState<List<T>>> =
        this.map<List<T>, DataUiState<List<T>>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(DataUiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataUiState.Loading
            )

    val messagesState: StateFlow<DataUiState<List<ChatMessage>>> = repository.observeMessages().asUiState("messages")
    val notesState: StateFlow<DataUiState<List<NoteItem>>> = repository.observeNotes().asUiState("notes")
    val tasksState: StateFlow<DataUiState<List<TaskItem>>> = repository.observeTasks().asUiState("tasks")
    val remindersState: StateFlow<DataUiState<List<ReminderItem>>> = repository.observeReminders().asUiState("reminders")
    val routinesState: StateFlow<DataUiState<List<RoutineItem>>> = repository.observeRoutines().asUiState("routines")

    val settings: StateFlow<JarvisSettings> = preferences.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = JarvisSettings()
    )

    private val _telemetry = MutableStateFlow(phoneController.readTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _errorText = MutableStateFlow<String?>(null)
    val errorText: StateFlow<String?> = _errorText.asStateFlow()

    private val _followUps = MutableStateFlow(
        listOf("Torch on", "Battery status", "Morning briefing", "Set alarm 7:00")
    )
    val followUps: StateFlow<List<String>> = _followUps.asStateFlow()

    private val _utilityOutput = MutableStateFlow<String?>(null)
    val utilityOutput: StateFlow<String?> = _utilityOutput.asStateFlow()

    private val _utilityBusy = MutableStateFlow(false)
    val utilityBusy: StateFlow<Boolean> = _utilityBusy.asStateFlow()

    val voiceEngine: VoiceEngine = VoiceEngine(
        context = appContext,
        onFinalTranscript = { transcript -> submitCommand(transcript) },
        onSpeechFinished = {
            if (settings.value.handsFreeLoop && !_isThinking.value && voiceEngine.hasAudioPermission()) {
                viewModelScope.launch {
                    delay(480L)
                    if (settings.value.handsFreeLoop && !_isThinking.value && voiceEngine.hasAudioPermission()) {
                        startListening()
                    }
                }
            }
        },
        onErrorMessage = { msg -> _statusBanner.value = msg },
        onPermissionMissing = {
            viewModelScope.launch { preferences.setHandsFreeLoop(false) }
        }
    )

    val isListening: StateFlow<Boolean> = voiceEngine.listening
    val isSpeaking: StateFlow<Boolean> = voiceEngine.speaking
    val partialTranscript: StateFlow<String> = voiceEngine.partialText
    val rmsLevel: StateFlow<Float> = voiceEngine.rmsLevel

    private val weatherService = WeatherService()
    private val sensorEngine = SensorHudEngine(appContext)
    val toolboxStore = JarvisToolboxStore(appContext)
    val audioSynth = AudioSynthEngine()
    val liveFeeds = LiveFeedsService()
    val jarvisAi: JarvisAiService get() = aiService
    val jarvisPhone: PhoneController get() = phoneController

    private val _pendingOpenChat = MutableStateFlow(false)
    val pendingOpenChat: StateFlow<Boolean> = _pendingOpenChat.asStateFlow()

    fun requestOpenChatAndListen() {
        _pendingOpenChat.value = true
    }

    fun consumePendingOpenChat() {
        _pendingOpenChat.value = false
    }

    fun locationShareText(): String {
        val loc = sensorEngine.getLastLocationOrNull()
        return if (loc != null) {
            "My location: https://maps.google.com/?q=%.5f,%.5f".format(java.util.Locale.US, loc.latitude, loc.longitude)
        } else {
            "Location unavailable (please enable GPS)."
        }
    }

    private val eventMonitor = JarvisEventMonitor(
        context = appContext,
        onShake = {
            phoneController.vibratePulse(130L)
            requestOpenChatAndListen()
        },
        onSpeakAlert = { msg ->
            val s = settings.value
            voiceEngine.speak(msg, s.languageTag, s.speechRate, s.speechPitch)
        }
    )

    val suite: JarvisSuiteController = JarvisSuiteController(
        appContext = appContext,
        scope = viewModelScope,
        repository = repository,
        aiService = aiService,
        phoneController = phoneController,
        weatherService = weatherService,
        sensorEngine = sensorEngine,
        getSettings = { settings.value },
        notifyBanner = { msg -> _statusBanner.value = msg },
        speakIfAllowed = { msg ->
            val s = settings.value
            if (s.autoSpeakReplies) {
                voiceEngine.speak(msg, s.languageTag, s.speechRate, s.speechPitch)
            }
        }
    )

    private val _selectedSuiteTab = MutableStateFlow(0)
    val selectedSuiteTab: StateFlow<Int> = _selectedSuiteTab.asStateFlow()

    private val _pendingOpenSuite = MutableStateFlow(false)
    val pendingOpenSuite: StateFlow<Boolean> = _pendingOpenSuite.asStateFlow()

    fun selectSuiteTab(index: Int) {
        _selectedSuiteTab.value = index.coerceIn(0, 21)
    }

    fun requestOpenSuiteTab(index: Int) {
        _selectedSuiteTab.value = index.coerceIn(0, 21)
        _pendingOpenSuite.value = true
    }

    fun consumePendingOpenSuite() {
        _pendingOpenSuite.value = false
    }

    init {
        viewModelScope.launch {
            toolboxStore.alertsConfig.collect { cfg ->
                eventMonitor.applyConfig(cfg)
            }
        }
        viewModelScope.launch {
            while (true) {
                _telemetry.value = phoneController.readTelemetry()
                delay(4500L)
            }
        }
    }

    fun refreshTelemetry() {
        _telemetry.value = phoneController.readTelemetry()
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun clearError() {
        _errorText.value = null
    }

    fun startListening() {
        _errorText.value = null
        voiceEngine.startListening(settings.value.languageTag)
    }

    fun stopAllVoiceAndSos() {
        voiceEngine.stopListening()
        voiceEngine.stopSpeaking()
        phoneController.stopSos()
        refreshTelemetry()
        _statusBanner.value = "Standing by."
    }

    fun toggleHandsFreeLoop(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setHandsFreeLoop(enabled)
            if (enabled) {
                _statusBanner.value = "Hands-free loop enabled."
            } else {
                voiceEngine.stopListening()
            }
        }
    }

    fun submitCommand(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        _errorText.value = null
        voiceEngine.stopListening()
        voiceEngine.stopSpeaking()

        val lower = text.lowercase()
        // Instant zero-latency stop commands
        if (lower in listOf("stop", "jarvis stop", "chup", "chup ho jao", "quiet", "silence")) {
            stopAllVoiceAndSos()
            viewModelScope.launch { preferences.setHandsFreeLoop(false) }
            return
        }

        // Instant zero-latency routine trigger check
        val routines = (routinesState.value as? DataUiState.Success)?.data.orEmpty()
        val matchedRoutine = routines.firstOrNull { routine ->
            val phrase = routine.triggerPhrase.trim().lowercase()
            phrase.length >= 3 && lower.contains(phrase)
        }
        if (matchedRoutine != null) {
            viewModelScope.launch {
                repository.addMessage(role = "user", text = text)
                repository.addMessage(
                    role = "assistant",
                    text = matchedRoutine.speakMessage?.takeIf { it.isNotBlank() }
                        ?: "${matchedRoutine.name} activated, ${settings.value.userNickname}.",
                    actionBadge = "Routine: ${matchedRoutine.name}",
                    actionExecuted = true
                )
            }
            runRoutine(matchedRoutine, announce = true)
            return
        }

        viewModelScope.launch {
            _isThinking.value = true
            _streamingReply.value = ""
            val userMsgResult = repository.addMessage(role = "user", text = text)
            if (userMsgResult.isFailure) {
                _statusBanner.value = "Warning: could not save message to cloud."
            }

            try {
                val currentSettings = settings.value
                val currentTelemetry = phoneController.readTelemetry()
                _telemetry.value = currentTelemetry
                val history = (messagesState.value as? DataUiState.Success)?.data.orEmpty()
                val pendingTasks = (tasksState.value as? DataUiState.Success)?.data.orEmpty().filter { !it.completed }
                val activeReminders = (remindersState.value as? DataUiState.Success)?.data.orEmpty().filter { it.enabled }

                val command = aiService.processCommand(
                    userText = text,
                    recentHistory = history,
                    settings = currentSettings,
                    telemetry = currentTelemetry,
                    pendingTasks = pendingTasks,
                    activeReminders = activeReminders,
                    routineNames = routines.map { it.name }
                )

                val execResult = executeAction(command.actionType, command.actionParam, command.actionSecondary, routines)
                val badge = when {
                    command.actionType == JarvisActionType.NONE -> null
                    command.actionTitle.isNotBlank() && execResult.executed -> command.actionTitle
                    else -> execResult.badge
                }

                repository.addMessage(
                    role = "assistant",
                    text = command.reply,
                    actionBadge = badge,
                    actionExecuted = execResult.executed
                )

                if (command.suggestedFollowUps.isNotEmpty()) {
                    _followUps.value = command.suggestedFollowUps
                }
                if (badge != null) {
                    _statusBanner.value = "$badge — ${execResult.detail}"
                }
                refreshTelemetry()

                if (currentSettings.autoSpeakReplies) {
                    voiceEngine.speak(
                        text = command.reply,
                        languageTag = currentSettings.languageTag,
                        rate = currentSettings.speechRate,
                        pitch = currentSettings.speechPitch
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Jarvis AI timed out", e)
                _errorText.value = "Response timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Jarvis command failed", e)
                _errorText.value = e.localizedMessage ?: "Jarvis hit an error processing your request."
            } finally {
                _isThinking.value = false
                _streamingReply.value = ""
            }
        }
    }

    fun analyzeImage(bitmap: Bitmap, prompt: String) {
        viewModelScope.launch {
            _isThinking.value = true
            _errorText.value = null
            _streamingReply.value = ""
            val userPrompt = prompt.trim().ifBlank { "Analyze this image and explain key details." }
            repository.addMessage(role = "user", text = "[Photo] $userPrompt")
            try {
                val reply = aiService.analyzeImageStream(
                    bitmap = bitmap,
                    prompt = userPrompt,
                    settings = settings.value,
                    onChunk = { partial -> _streamingReply.value = partial }
                )
                repository.addMessage(
                    role = "assistant",
                    text = reply,
                    actionBadge = "Vision Analyzed",
                    actionExecuted = true
                )
                if (settings.value.autoSpeakReplies) {
                    voiceEngine.speak(reply, settings.value.languageTag, settings.value.speechRate, settings.value.speechPitch)
                }
            } catch (e: TimeoutCancellationException) {
                _errorText.value = "Vision analysis timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Vision analysis failed", e)
                _errorText.value = e.localizedMessage ?: "Failed to analyze photo."
            } finally {
                _isThinking.value = false
                _streamingReply.value = ""
            }
        }
    }

    fun runQuickAiTool(toolTitle: String, prompt: String) {
        viewModelScope.launch {
            _utilityBusy.value = true
            _utilityOutput.value = null
            try {
                val result = aiService.runQuickUtility(prompt, settings.value)
                _utilityOutput.value = result
                _statusBanner.value = "$toolTitle completed."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quick AI utility failed", e)
                _utilityOutput.value = "Error: ${e.localizedMessage ?: "Request failed."}"
            } finally {
                _utilityBusy.value = false
            }
        }
    }

    fun clearUtilityOutput() {
        _utilityOutput.value = null
    }

    private suspend fun executeAction(
        type: JarvisActionType,
        param: String,
        secondary: String,
        routines: List<RoutineItem>
    ): ActionResult {
        return when (type) {
            JarvisActionType.NONE -> ActionResult(false, "", "")
            JarvisActionType.TORCH_ON -> phoneController.setTorch(true)
            JarvisActionType.TORCH_OFF -> phoneController.setTorch(false)
            JarvisActionType.TORCH_SOS -> phoneController.startTorchSos(viewModelScope)
            JarvisActionType.SET_ALARM -> {
                val (h, m) = parseHourMinute(secondary.ifBlank { param })
                phoneController.setAlarm(h, m, param.ifBlank { "Jarvis Alarm" })
            }
            JarvisActionType.SET_TIMER -> {
                val mins = param.filter { it.isDigit() }.toIntOrNull() ?: 5
                phoneController.setTimer(mins, secondary.ifBlank { "Jarvis Timer" })
            }
            JarvisActionType.OPEN_APP -> phoneController.launchApp(param)
            JarvisActionType.DIAL_NUMBER -> phoneController.openDialer(param)
            JarvisActionType.SEND_SMS -> phoneController.composeSms(param, secondary)
            JarvisActionType.SEND_EMAIL -> phoneController.composeEmail(param, secondary)
            JarvisActionType.OPEN_MAPS -> phoneController.openMaps(param)
            JarvisActionType.WEB_SEARCH -> phoneController.webSearch(param)
            JarvisActionType.OPEN_SETTINGS -> phoneController.openSettings(param)
            JarvisActionType.SET_VOLUME -> {
                val pct = param.filter { it.isDigit() }.toIntOrNull() ?: 60
                phoneController.setStreamVolumePercent(AudioManager.STREAM_MUSIC, pct)
            }
            JarvisActionType.SET_RINGER -> phoneController.setRingerMode(param)
            JarvisActionType.VIBRATE -> phoneController.vibratePulse(240L)
            JarvisActionType.OPEN_CAMERA -> phoneController.openCamera()
            JarvisActionType.SHARE_TEXT -> phoneController.shareText(param)
            JarvisActionType.CREATE_CALENDAR_EVENT -> phoneController.createCalendarEvent(param, secondary)
            JarvisActionType.READ_BATTERY -> {
                val t = phoneController.readTelemetry()
                ActionResult(true, "Battery ${t.batteryPercent}%", if (t.charging) "Charging" else "On Battery")
            }
            JarvisActionType.KEEP_AWAKE_ON -> {
                preferences.setKeepScreenAwake(true)
                ActionResult(true, "Screen Awake ON", "Screen will stay awake in Jarvis.")
            }
            JarvisActionType.KEEP_AWAKE_OFF -> {
                preferences.setKeepScreenAwake(false)
                ActionResult(true, "Screen Awake OFF", "Normal sleep timeout restored.")
            }
            JarvisActionType.CREATE_NOTE -> {
                val content = param.ifBlank { secondary }
                val title = content.take(40).ifBlank { "Voice Note" }
                val cat = NoteCategory.fromRaw(secondary.ifBlank { "VOICE" })
                val res = repository.addNote(title = title, content = content, category = cat)
                if (res.isSuccess) ActionResult(true, "Note Saved", title)
                else ActionResult(false, "Note Failed", res.exceptionOrNull()?.localizedMessage ?: "Error")
            }
            JarvisActionType.CREATE_TASK -> {
                val title = param.ifBlank { secondary }
                val prio = TaskPriority.fromRaw(secondary)
                val res = repository.addTask(title = title, priority = prio)
                if (res.isSuccess) ActionResult(true, "Task Added", title)
                else ActionResult(false, "Task Failed", res.exceptionOrNull()?.localizedMessage ?: "Error")
            }
            JarvisActionType.CREATE_REMINDER -> {
                val title = param.ifBlank { "Reminder" }
                val (h, m) = parseHourMinute(secondary)
                val res = repository.addReminder(title = title, hour = h, minute = m, repeatMode = RepeatMode.ONCE)
                if (res.isSuccess) {
                    res.getOrNull()?.let { id ->
                        ReminderScheduler.schedule(appContext, id, title, h, m, RepeatMode.ONCE)
                    }
                    ActionResult(true, "Reminder %02d:%02d".format(h, m), title)
                } else ActionResult(false, "Reminder Failed", res.exceptionOrNull()?.localizedMessage ?: "Error")
            }
            JarvisActionType.RUN_ROUTINE -> {
                val target = routines.firstOrNull {
                    it.name.equals(param, ignoreCase = true) ||
                        it.name.contains(param, ignoreCase = true) ||
                        it.triggerPhrase.contains(param, ignoreCase = true)
                }
                if (target != null) {
                    runRoutine(target, announce = false)
                    ActionResult(true, "Routine: ${target.name}", "Executed routine steps.")
                } else {
                    ActionResult(false, "Routine Not Found", "No routine matched '$param'.")
                }
            }
            JarvisActionType.DAILY_BRIEFING -> {
                val t = phoneController.readTelemetry()
                val taskCount = (tasksState.value as? DataUiState.Success)?.data?.count { !it.completed } ?: 0
                val remCount = (remindersState.value as? DataUiState.Success)?.data?.count { it.enabled } ?: 0
                ActionResult(true, "Daily Briefing", "${t.batteryPercent}% battery • $taskCount tasks • $remCount reminders")
            }
            JarvisActionType.PLAY_YOUTUBE -> phoneController.searchYouTube(param)
            JarvisActionType.SEND_WHATSAPP -> phoneController.sendWhatsApp(param, secondary)
            JarvisActionType.ADD_EXPENSE -> {
                val (title, amount) = parseExpenseParam(param)
                val cat = ExpenseCategory.fromRaw(secondary)
                if (amount > 0.0) {
                    val res = repository.addExpense(title, amount, cat)
                    if (res.isSuccess) {
                        requestOpenSuiteTab(1)
                        ActionResult(true, "Expense ₹%.0f".format(amount), "$title (${cat.label})")
                    } else {
                        ActionResult(false, "Expense Failed", res.exceptionOrNull()?.localizedMessage ?: "Error")
                    }
                } else {
                    ActionResult(false, "Invalid Amount", "Say an amount like 'Chai 20 rupaye add karo'.")
                }
            }
            JarvisActionType.ADD_HABIT -> {
                val title = param.ifBlank { "Daily Habit" }
                val target = secondary.ifBlank { "Daily" }
                val res = repository.addHabit(title, target)
                if (res.isSuccess) {
                    requestOpenSuiteTab(2)
                    ActionResult(true, "Habit Added", "$title ($target)")
                } else {
                    ActionResult(false, "Habit Failed", res.exceptionOrNull()?.localizedMessage ?: "Error")
                }
            }
            JarvisActionType.CHECK_HABIT -> {
                val habits = (suite.habitsState.value as? DataUiState.Success)?.data.orEmpty()
                val match = habits.firstOrNull {
                    it.title.equals(param, ignoreCase = true) ||
                        it.title.contains(param, ignoreCase = true) ||
                        param.contains(it.title, ignoreCase = true)
                }
                if (match != null) {
                    suite.checkInHabit(match)
                    requestOpenSuiteTab(2)
                    ActionResult(true, "Habit Checked", "${match.title} streak updated!")
                } else {
                    ActionResult(false, "Habit Not Found", "No habit matched '$param'.")
                }
            }
            JarvisActionType.CHECK_WEATHER -> {
                requestOpenSuiteTab(5)
                if (param.isNotBlank()) {
                    suite.fetchWeatherByCity(param, speakResult = true)
                    ActionResult(true, "Weather: $param", "Fetching live forecast...")
                } else {
                    suite.fetchWeatherFromGps(speakResult = true)
                    ActionResult(true, "Live Weather", "Checking forecast for your location...")
                }
            }
            JarvisActionType.START_POMODORO -> {
                val mins = param.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 120) ?: 25
                val label = secondary.ifBlank { "Focus Sprint" }
                suite.setPomodoroPreset(mins, label)
                suite.startOrResumePomodoro()
                requestOpenSuiteTab(3)
                ActionResult(true, "Focus ${mins}m", "$label started.")
            }
            JarvisActionType.START_QUIZ -> {
                val topic = param.ifBlank { "General Knowledge" }
                val diff = secondary.ifBlank { "medium" }
                suite.startQuiz(topic, diff, speakFirst = true)
                requestOpenSuiteTab(6)
                ActionResult(true, "Quiz: $topic", "Generating $diff quiz...")
            }
        }
    }

    private fun parseExpenseParam(raw: String): Pair<String, Double> {
        val trimmed = raw.trim()
        if (trimmed.contains("|")) {
            val parts = trimmed.split("|", limit = 2)
            val title = parts[0].trim().ifBlank { "Expense" }
            val amt = Regex("(\\d+(?:\\.\\d+)?)").find(parts[1])?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
            return title to amt
        }
        val numMatch = Regex("(\\d+(?:\\.\\d+)?)").findAll(trimmed).lastOrNull()
        val amt = numMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
        val title = if (numMatch != null) {
            trimmed.removeRange(numMatch.range).replace(Regex("(?i)\\b(rs|inr|rupees?|rupaye|₹)\\b"), "").trim()
        } else {
            trimmed
        }
        return title.ifBlank { "Expense" } to amt
    }

    private fun parseHourMinute(raw: String): Pair<Int, Int> {
        val isPm = raw.contains("pm", ignoreCase = true)
        val isAm = raw.contains("am", ignoreCase = true)
        val match = Regex("(\\d{1,2})[:.](\\d{2})").find(raw)
        if (match != null) {
            var h = match.groupValues[1].toInt().coerceIn(0, 23)
            val m = match.groupValues[2].toInt().coerceIn(0, 59)
            if (isPm && h in 1..11) h += 12
            if (isAm && h == 12) h = 0
            return h to m
        }
        val singleHour = Regex("(\\d{1,2})").find(raw)?.groupValues?.get(1)?.toIntOrNull() ?: 7
        var h = singleHour.coerceIn(0, 23)
        if (isPm && h in 1..11) h += 12
        if (isAm && h == 12) h = 0
        return h to 0
    }

    // --- Direct Hardware Controls ---

    fun toggleTorch() {
        val next = !phoneController.isTorchOn()
        val result = phoneController.setTorch(next)
        _statusBanner.value = "${result.badge} — ${result.detail}"
        refreshTelemetry()
    }

    fun triggerSosStrobe() {
        val result = phoneController.startTorchSos(viewModelScope)
        _statusBanner.value = "${result.badge} — ${result.detail}"
        refreshTelemetry()
    }

    fun setVolume(streamType: Int, percent: Int) {
        phoneController.setStreamVolumePercent(streamType, percent)
        refreshTelemetry()
    }

    fun setRinger(modeKey: String) {
        val result = phoneController.setRingerMode(modeKey)
        _statusBanner.value = result.detail
        refreshTelemetry()
    }

    fun pingVibrate() {
        val result = phoneController.vibratePulse(220L)
        _statusBanner.value = result.badge
    }

    fun openSystemAction(label: String, block: (PhoneController) -> ActionResult) {
        val result = block(phoneController)
        _statusBanner.value = "${label}: ${result.detail}"
    }

    // --- Routines ---

    fun runRoutine(routine: RoutineItem, announce: Boolean = true) {
        viewModelScope.launch {
            val steps = mutableListOf<String>()
            when (TorchAction.fromRaw(routine.torchAction)) {
                TorchAction.ON -> {
                    phoneController.setTorch(true)
                    steps += "Torch ON"
                }
                TorchAction.OFF -> {
                    phoneController.setTorch(false)
                    steps += "Torch OFF"
                }
                TorchAction.SOS -> {
                    phoneController.startTorchSos(viewModelScope)
                    steps += "SOS Strobe"
                }
                TorchAction.UNCHANGED -> Unit
            }
            if (routine.targetVolumePercent in 0..100) {
                phoneController.setStreamVolumePercent(AudioManager.STREAM_MUSIC, routine.targetVolumePercent.toInt())
                steps += "Vol ${routine.targetVolumePercent}%"
            }
            preferences.setKeepScreenAwake(routine.keepScreenAwake)
            if (routine.timerMinutes > 0) {
                phoneController.setTimer(routine.timerMinutes.toInt(), routine.name)
                steps += "Timer ${routine.timerMinutes}m"
            }
            if (!routine.openAppKey.isNullOrBlank()) {
                phoneController.launchApp(routine.openAppKey)
                steps += "Open ${routine.openAppKey}"
            }
            if (routine.id.isNotBlank()) {
                repository.incrementRoutineRunCount(routine.id, routine.runCount)
            }
            refreshTelemetry()
            val summary = if (steps.isEmpty()) "Activated" else steps.joinToString(" • ")
            _statusBanner.value = "${routine.name}: $summary"
            val spoken = routine.speakMessage?.takeIf { it.isNotBlank() }
                ?: "${routine.name} activated, ${settings.value.userNickname}."
            if (announce && settings.value.autoSpeakReplies) {
                voiceEngine.speak(spoken, settings.value.languageTag, settings.value.speechRate, settings.value.speechPitch)
            }
        }
    }

    fun installStarterRoutines() {
        viewModelScope.launch {
            val starters = listOf(
                Triple("Morning Briefing", "good morning", Triple("wb_sunny", TorchAction.OFF, 75)),
                Triple("Night Sleep", "good night", Triple("bedtime", TorchAction.OFF, 15)),
                Triple("Focus Study", "focus mode", Triple("school", TorchAction.UNCHANGED, 25)),
                Triple("Emergency SOS", "sos help", Triple("warning", TorchAction.SOS, 100))
            )
            starters.forEachIndexed { idx, (name, phrase, cfg) ->
                repository.addRoutine(
                    name = name,
                    triggerPhrase = phrase,
                    iconKey = cfg.first,
                    torchAction = cfg.second,
                    targetVolumePercent = cfg.third,
                    openAppKey = if (idx == 0) "calendar" else null,
                    timerMinutes = if (idx == 2) 25 else 0,
                    keepScreenAwake = idx == 2,
                    speakMessage = when (idx) {
                        0 -> "Good morning! Your phone is ready for the day."
                        1 -> "Night mode enabled. Flashlight off and volume lowered. Good night."
                        2 -> "Focus mode started with a 25 minute timer."
                        else -> "Emergency SOS strobe activated."
                    }
                )
            }
            _statusBanner.value = "4 starter routines added."
        }
    }

    fun createRoutine(
        name: String,
        triggerPhrase: String,
        torchAction: TorchAction,
        targetVolumePercent: Int,
        openAppKey: String?,
        timerMinutes: Int,
        keepScreenAwake: Boolean,
        speakMessage: String?
    ) {
        viewModelScope.launch {
            val res = repository.addRoutine(
                name = name,
                triggerPhrase = triggerPhrase,
                iconKey = "bolt",
                torchAction = torchAction,
                targetVolumePercent = targetVolumePercent,
                openAppKey = openAppKey,
                timerMinutes = timerMinutes,
                keepScreenAwake = keepScreenAwake,
                speakMessage = speakMessage
            )
            _statusBanner.value = if (res.isSuccess) "Routine '$name' saved." else (res.exceptionOrNull()?.localizedMessage ?: "Failed to save routine.")
        }
    }

    fun deleteRoutine(id: String) {
        viewModelScope.launch { repository.deleteRoutine(id) }
    }

    // --- Memory (Notes / Tasks / Reminders) ---

    fun addNote(title: String, content: String, category: NoteCategory) {
        viewModelScope.launch {
            val res = repository.addNote(title, content, category)
            if (res.isFailure) _errorText.value = res.exceptionOrNull()?.localizedMessage
            else _statusBanner.value = "Note saved."
        }
    }

    fun toggleNotePin(note: NoteItem) {
        viewModelScope.launch { repository.toggleNotePinned(note.id, !note.pinned) }
    }

    fun deleteNote(id: String) {
        viewModelScope.launch { repository.deleteNote(id) }
    }

    fun addTask(title: String, priority: TaskPriority, dueLabel: String?) {
        viewModelScope.launch {
            val res = repository.addTask(title, priority, dueLabel)
            if (res.isFailure) _errorText.value = res.exceptionOrNull()?.localizedMessage
            else _statusBanner.value = "Task added."
        }
    }

    fun toggleTask(task: TaskItem) {
        viewModelScope.launch { repository.toggleTaskCompleted(task.id, !task.completed) }
    }

    fun deleteTask(id: String) {
        viewModelScope.launch { repository.deleteTask(id) }
    }

    fun addReminder(title: String, hour: Int, minute: Int, repeatMode: RepeatMode, alsoSetAlarm: Boolean) {
        viewModelScope.launch {
            val res = repository.addReminder(title, hour, minute, repeatMode)
            if (res.isSuccess) {
                res.getOrNull()?.let { id ->
                    ReminderScheduler.schedule(appContext, id, title, hour, minute, repeatMode)
                }
                if (alsoSetAlarm) phoneController.setAlarm(hour, minute, title)
                _statusBanner.value = "Reminder notification set for %02d:%02d".format(hour, minute)
            } else {
                _errorText.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun toggleReminder(reminder: ReminderItem) {
        viewModelScope.launch {
            val next = !reminder.enabled
            repository.toggleReminderEnabled(reminder.id, next)
            if (next) {
                ReminderScheduler.scheduleItem(appContext, reminder.copy(enabled = true))
            } else {
                ReminderScheduler.cancel(appContext, reminder.id)
            }
        }
    }

    fun deleteReminder(id: String) {
        viewModelScope.launch {
            ReminderScheduler.cancel(appContext, id)
            repository.deleteReminder(id)
        }
    }

    fun triggerAlarmFromReminder(reminder: ReminderItem) {
        val result = phoneController.setAlarm(reminder.hour.toInt(), reminder.minute.toInt(), reminder.title)
        _statusBanner.value = result.detail
    }

    fun triggerDailyBriefing() {
        submitCommand("Give me my daily briefing including battery, pending tasks, and active reminders.")
    }

    // --- Settings ---

    fun setAutoSpeak(enabled: Boolean) { viewModelScope.launch { preferences.setAutoSpeak(enabled) } }
    fun setLanguage(tag: String) { viewModelScope.launch { preferences.setLanguageTag(tag) } }
    fun setResponseStyle(style: ResponseStyle) { viewModelScope.launch { preferences.setResponseStyle(style) } }
    fun setNickname(name: String) { viewModelScope.launch { preferences.setNickname(name) } }
    fun setSpeechRate(rate: Float) { viewModelScope.launch { preferences.setSpeechRate(rate) } }
    fun setSpeechPitch(pitch: Float) { viewModelScope.launch { preferences.setSpeechPitch(pitch) } }
    fun setKeepScreenAwake(enabled: Boolean) { viewModelScope.launch { preferences.setKeepScreenAwake(enabled) } }
    fun setMonthlyBudget(budget: Float) { viewModelScope.launch { preferences.setMonthlyBudget(budget) } }

    fun testVoice() {
        val s = settings.value
        voiceEngine.speak(
            "Hello ${s.userNickname}, Jarvis systems are online and ready to control your phone.",
            s.languageTag,
            s.speechRate,
            s.speechPitch
        )
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            val res = repository.clearMessages()
            _statusBanner.value = if (res.isSuccess) "Conversation history cleared." else "Could not clear history."
        }
    }

    override fun onCleared() {
        eventMonitor.release()
        audioSynth.stop()
        suite.release()
        phoneController.release()
        voiceEngine.release()
        super.onCleared()
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val appCtx = context.applicationContext
                return JarvisViewModel(
                    appContext = appCtx,
                    repository = JarvisRepository(appCtx),
                    preferences = JarvisPreferences(appCtx),
                    aiService = JarvisAiService(),
                    phoneController = PhoneController(appCtx)
                ) as T
            }
        }
    }
}
