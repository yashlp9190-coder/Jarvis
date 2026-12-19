package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.data.DataUiState
import com.example.data.ExpenseCategory
import com.example.data.ExpenseItem
import com.example.data.HabitItem
import com.example.data.JarvisAiService
import com.example.data.JarvisRepository
import com.example.data.JarvisSettings
import com.example.data.NoteCategory
import com.example.data.NoteItem
import com.example.data.QuizSessionState
import com.example.data.SensorTelemetry
import com.example.data.WeatherSnapshot
import com.example.device.PhoneController
import com.example.device.SensorHudEngine
import com.example.device.WeatherService
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "JarvisSuiteController"
private const val MAX_DOC_BYTES = 8 * 1024 * 1024 // 8 MB inline safety guard

class JarvisSuiteController(
    private val appContext: Context,
    private val scope: CoroutineScope,
    private val repository: JarvisRepository,
    private val aiService: JarvisAiService,
    private val phoneController: PhoneController,
    private val weatherService: WeatherService,
    private val sensorEngine: SensorHudEngine,
    private val getSettings: () -> JarvisSettings,
    private val notifyBanner: (String) -> Unit,
    private val speakIfAllowed: (String) -> Unit
) {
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
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val expensesState: StateFlow<DataUiState<List<ExpenseItem>>> = repository.observeExpenses().asUiState("expenses")
    val habitsState: StateFlow<DataUiState<List<HabitItem>>> = repository.observeHabits().asUiState("habits")
    val sensorTelemetry: StateFlow<SensorTelemetry> = sensorEngine.telemetry

    private val _weather = MutableStateFlow<WeatherSnapshot?>(null)
    val weather: StateFlow<WeatherSnapshot?> = _weather.asStateFlow()

    private val _weatherBusy = MutableStateFlow(false)
    val weatherBusy: StateFlow<Boolean> = _weatherBusy.asStateFlow()

    private val _weatherError = MutableStateFlow<String?>(null)
    val weatherError: StateFlow<String?> = _weatherError.asStateFlow()

    // Pomodoro Focus Timer
    private val _pomodoroTotalSec = MutableStateFlow(25 * 60)
    val pomodoroTotalSec: StateFlow<Int> = _pomodoroTotalSec.asStateFlow()

    private val _pomodoroLeftSec = MutableStateFlow(25 * 60)
    val pomodoroLeftSec: StateFlow<Int> = _pomodoroLeftSec.asStateFlow()

    private val _pomodoroRunning = MutableStateFlow(false)
    val pomodoroRunning: StateFlow<Boolean> = _pomodoroRunning.asStateFlow()

    private val _pomodoroLabel = MutableStateFlow("Focus Sprint")
    val pomodoroLabel: StateFlow<String> = _pomodoroLabel.asStateFlow()

    private var pomodoroJob: Job? = null

    // AI Quiz Coach
    private val _quizState = MutableStateFlow(QuizSessionState())
    val quizState: StateFlow<QuizSessionState> = _quizState.asStateFlow()

    // Document / PDF Summarizer
    private val _docBusy = MutableStateFlow(false)
    val docBusy: StateFlow<Boolean> = _docBusy.asStateFlow()

    private val _docFileName = MutableStateFlow<String?>(null)
    val docFileName: StateFlow<String?> = _docFileName.asStateFlow()

    private val _docSummary = MutableStateFlow<String?>(null)
    val docSummary: StateFlow<String?> = _docSummary.asStateFlow()

    private val _docError = MutableStateFlow<String?>(null)
    val docError: StateFlow<String?> = _docError.asStateFlow()

    // QR / Barcode & OCR Scanner
    private val _scanBusy = MutableStateFlow(false)
    val scanBusy: StateFlow<Boolean> = _scanBusy.asStateFlow()

    private val _scanOutput = MutableStateFlow<String?>(null)
    val scanOutput: StateFlow<String?> = _scanOutput.asStateFlow()

    private val _scanError = MutableStateFlow<String?>(null)
    val scanError: StateFlow<String?> = _scanError.asStateFlow()

    private val _scanIsQr = MutableStateFlow(true)
    val scanIsQr: StateFlow<Boolean> = _scanIsQr.asStateFlow()

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    fun monthKey(): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

    // --- Expenses ---

    fun addExpense(title: String, amount: Double, category: ExpenseCategory, note: String? = null) {
        scope.launch {
            val res = repository.addExpense(title, amount, category, note)
            notifyBanner(
                if (res.isSuccess) "Logged ₹%.0f for $title".format(amount)
                else (res.exceptionOrNull()?.localizedMessage ?: "Failed to save expense.")
            )
        }
    }

    fun deleteExpense(id: String) {
        scope.launch { repository.deleteExpense(id) }
    }

    // --- Habits ---

    fun addHabit(title: String, targetLabel: String) {
        scope.launch {
            val res = repository.addHabit(title, targetLabel)
            notifyBanner(if (res.isSuccess) "Habit '$title' added." else "Failed to add habit.")
        }
    }

    fun checkInHabit(habit: HabitItem) {
        val today = todayKey()
        if (habit.lastDoneDay == today) {
            notifyBanner("${habit.title} already checked in today!")
            return
        }
        scope.launch {
            val res = repository.checkInHabit(habit.id, habit.streak + 1L, today)
            if (res.isSuccess) {
                phoneController.vibratePulse(120L)
                notifyBanner("${habit.title}: ${habit.streak + 1} day streak!")
            }
        }
    }

    fun deleteHabit(id: String) {
        scope.launch { repository.deleteHabit(id) }
    }

    // --- Weather ---

    fun fetchWeatherByCity(city: String, speakResult: Boolean = false) {
        val clean = city.trim()
        if (clean.isEmpty()) return
        scope.launch {
            _weatherBusy.value = true
            _weatherError.value = null
            val res = weatherService.fetchByCity(clean)
            _weatherBusy.value = false
            res.onSuccess { snap ->
                _weather.value = snap
                if (speakResult) {
                    speakIfAllowed("${snap.locationName} mein ${snap.condition} hai, temperature %.0f degree Celsius, humidity ${snap.humidityPercent} percent.".format(snap.tempC))
                }
            }.onFailure { err ->
                _weatherError.value = err.localizedMessage ?: "Weather lookup failed."
            }
        }
    }

    fun fetchWeatherFromGps(speakResult: Boolean = false) {
        if (!sensorEngine.hasLocationPermission()) {
            _weatherError.value = "Grant location permission or search a city name above."
            return
        }
        val loc = sensorEngine.getLastLocationOrNull()
        if (loc == null) {
            sensorEngine.startGpsSpeed()
            _weatherError.value = "Waiting for GPS lock — or enter a city name directly."
            return
        }
        scope.launch {
            _weatherBusy.value = true
            _weatherError.value = null
            val res = weatherService.fetchByCoordinates(loc.latitude, loc.longitude, "Your Location")
            _weatherBusy.value = false
            res.onSuccess { snap ->
                _weather.value = snap
                if (speakResult) {
                    speakIfAllowed("Current temperature %.0f degree Celsius, ${snap.condition}, wind %.0f kilometers per hour.".format(snap.tempC, snap.windKmh))
                }
            }.onFailure { err ->
                _weatherError.value = err.localizedMessage ?: "Weather lookup failed."
            }
        }
    }

    // --- Sensors ---

    fun startSensors() = sensorEngine.startSensors()
    fun startGpsSpeed() = sensorEngine.startGpsSpeed()
    fun stopSensors() = sensorEngine.stopAll()
    fun hasLocationPermission(): Boolean = sensorEngine.hasLocationPermission()

    // --- Pomodoro Timer ---

    fun setPomodoroPreset(minutes: Int, label: String) {
        pausePomodoro()
        val secs = (minutes.coerceIn(1, 120) * 60)
        _pomodoroTotalSec.value = secs
        _pomodoroLeftSec.value = secs
        _pomodoroLabel.value = label
    }

    fun startOrResumePomodoro() {
        if (_pomodoroRunning.value) return
        if (_pomodoroLeftSec.value <= 0) {
            _pomodoroLeftSec.value = _pomodoroTotalSec.value
        }
        _pomodoroRunning.value = true
        pomodoroJob?.cancel()
        pomodoroJob = scope.launch {
            while (_pomodoroLeftSec.value > 0 && _pomodoroRunning.value) {
                delay(1000L)
                _pomodoroLeftSec.value = (_pomodoroLeftSec.value - 1).coerceAtLeast(0)
            }
            if (_pomodoroLeftSec.value == 0 && _pomodoroRunning.value) {
                _pomodoroRunning.value = false
                phoneController.vibratePulse(450L)
                val msg = "${_pomodoroLabel.value} completed, ${getSettings().userNickname}!"
                notifyBanner(msg)
                speakIfAllowed(msg)
            }
        }
    }

    fun pausePomodoro() {
        _pomodoroRunning.value = false
        pomodoroJob?.cancel()
        pomodoroJob = null
    }

    fun resetPomodoro() {
        pausePomodoro()
        _pomodoroLeftSec.value = _pomodoroTotalSec.value
    }

    // --- Quiz Coach ---

    fun startQuiz(topic: String, difficulty: String = "medium", speakFirst: Boolean = true) {
        val cleanTopic = topic.trim().ifBlank { "General Knowledge" }
        scope.launch {
            _quizState.value = QuizSessionState(topic = cleanTopic, loading = true)
            try {
                val questions = aiService.generateQuiz(cleanTopic, difficulty, getSettings())
                _quizState.value = QuizSessionState(topic = cleanTopic, questions = questions, currentIndex = 0)
                if (speakFirst) speakIfAllowed("Quiz started on $cleanTopic. ${questions.first().question}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz failed", e)
                _quizState.value = QuizSessionState(topic = cleanTopic, error = e.localizedMessage ?: "Failed to generate quiz.")
            }
        }
    }

    fun selectQuizAnswer(optionIndex: Int) {
        val state = _quizState.value
        if (state.finished || state.selectedOption != null) return
        val q = state.questions.getOrNull(state.currentIndex) ?: return
        val isCorrect = optionIndex == q.correctIndex
        _quizState.value = state.copy(
            selectedOption = optionIndex,
            score = if (isCorrect) state.score + 1 else state.score
        )
        if (isCorrect) phoneController.vibratePulse(80L)
        speakIfAllowed(if (isCorrect) "Correct! ${q.explanation}" else "Not quite. ${q.explanation}")
    }

    fun nextQuizQuestion() {
        val state = _quizState.value
        val nextIdx = state.currentIndex + 1
        _quizState.value = state.copy(currentIndex = nextIdx, selectedOption = null)
        val nextQ = state.questions.getOrNull(nextIdx)
        if (nextQ != null) {
            speakIfAllowed(nextQ.question)
        } else {
            speakIfAllowed("Quiz finished! You scored ${state.score} out of ${state.questions.size}.")
        }
    }

    fun clearQuiz() {
        _quizState.value = QuizSessionState()
    }

    // --- PDF / Document Reader ---

    fun summarizeDocumentUri(uri: Uri, userPrompt: String) {
        scope.launch {
            _docBusy.value = true
            _docError.value = null
            _docSummary.value = ""
            try {
                val (fileName, mimeType, bytes) = withContext(Dispatchers.IO) {
                    val cr = appContext.contentResolver
                    val mime = cr.getType(uri) ?: "application/pdf"
                    var name = "document"
                    cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            name = cursor.getString(0) ?: name
                        }
                    }
                    val rawBytes = cr.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Could not open selected file.")
                    if (rawBytes.size > MAX_DOC_BYTES) {
                        throw IllegalStateException("File exceeds 8 MB limit. Choose a smaller PDF or image.")
                    }
                    Triple(name, mime, rawBytes)
                }
                _docFileName.value = fileName
                val summary = aiService.summarizeDocumentBytes(
                    bytes = bytes,
                    mimeType = mimeType,
                    fileName = fileName,
                    userPrompt = userPrompt,
                    settings = getSettings(),
                    onChunk = { partial -> _docSummary.value = partial }
                )
                _docSummary.value = summary
                speakIfAllowed("Summary ready for $fileName.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Document summarize failed", e)
                _docError.value = e.localizedMessage ?: "Failed to read document."
            } finally {
                _docBusy.value = false
            }
        }
    }

    fun saveDocSummaryAsNote() {
        val summary = _docSummary.value?.takeIf { it.isNotBlank() } ?: return
        val name = _docFileName.value ?: "Document Summary"
        scope.launch {
            val res = repository.addNote(title = "Summary: $name".take(120), content = summary, category = NoteCategory.WORK)
            notifyBanner(if (res.isSuccess) "Summary saved to Notes." else "Failed to save note.")
        }
    }

    fun readDocSummaryAloud() {
        _docSummary.value?.takeIf { it.isNotBlank() }?.let { speakIfAllowed(it) }
    }

    // --- QR / Barcode & OCR Scanner ---

    fun setScannerMode(qrMode: Boolean) {
        _scanIsQr.value = qrMode
    }

    fun runScanner(bitmap: Bitmap, qrMode: Boolean = _scanIsQr.value) {
        scope.launch {
            _scanBusy.value = true
            _scanError.value = null
            _scanOutput.value = null
            try {
                val result = aiService.extractQrOrOcr(bitmap, qrMode)
                _scanOutput.value = result
                phoneController.vibratePulse(90L)
                notifyBanner(if (qrMode) "Code decoded." else "Text extracted.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scanner failed", e)
                _scanError.value = e.localizedMessage ?: "Failed to scan image."
            } finally {
                _scanBusy.value = false
            }
        }
    }

    fun saveScanAsNote() {
        val text = _scanOutput.value?.takeIf { it.isNotBlank() } ?: return
        val label = if (_scanIsQr.value) "QR / Code Scan" else "OCR Extract"
        scope.launch {
            val res = repository.addNote(title = label, content = text, category = NoteCategory.IDEA)
            notifyBanner(if (res.isSuccess) "Scan saved to Notes." else "Could not save note.")
        }
    }

    fun readScanAloud() {
        _scanOutput.value?.takeIf { it.isNotBlank() }?.let { speakIfAllowed(it) }
    }

    fun clearScan() {
        _scanOutput.value = null
        _scanError.value = null
    }

    // --- CSV & Report Export ---

    fun exportExpensesCsv() {
        val list = (expensesState.value as? DataUiState.Success)?.data.orEmpty()
        if (list.isEmpty()) {
            notifyBanner("No expenses to export yet.")
            return
        }
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        fun esc(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
        val sb = StringBuilder("Date,Title,Category,Amount_INR,Note\n")
        list.forEach { item ->
            val date = item.createdAt?.toDate()?.let { fmt.format(it) } ?: ""
            sb.append(esc(date)).append(',')
                .append(esc(item.title)).append(',')
                .append(esc(item.category)).append(',')
                .append("%.2f".format(Locale.US, item.amount)).append(',')
                .append(esc(item.note.orEmpty())).append('\n')
        }
        phoneController.shareText(sb.toString())
        notifyBanner("Expense CSV ready to share (${list.size} rows).")
    }

    fun exportNotesReport(notes: List<NoteItem>) {
        if (notes.isEmpty()) {
            notifyBanner("No notes to export yet.")
            return
        }
        val sb = StringBuilder("Jarvis Notes Export\n===================\n\n")
        notes.forEach { n ->
            sb.append("## ").append(n.title).append(" [").append(n.category).append("]\n")
            sb.append(n.content).append("\n\n")
        }
        phoneController.shareText(sb.toString().trim())
        notifyBanner("Exported ${notes.size} notes.")
    }

    fun release() {
        pausePomodoro()
        sensorEngine.stopAll()
    }
}
