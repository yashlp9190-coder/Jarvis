package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class NoteCategory(val label: String) {
    PERSONAL("Personal"),
    WORK("Work"),
    IDEA("Idea"),
    VOICE("Voice");

    companion object {
        fun fromRaw(raw: String?): NoteCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PERSONAL
    }
}

enum class TaskPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun fromRaw(raw: String?): TaskPriority =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class RepeatMode(val label: String) {
    ONCE("Once"),
    DAILY("Daily"),
    WEEKDAYS("Weekdays");

    companion object {
        fun fromRaw(raw: String?): RepeatMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ONCE
    }
}

enum class TorchAction(val label: String) {
    UNCHANGED("Unchanged"),
    ON("Turn ON"),
    OFF("Turn OFF"),
    SOS("SOS Strobe");

    companion object {
        fun fromRaw(raw: String?): TorchAction =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNCHANGED
    }
}

enum class JarvisLanguage(val tag: String, val label: String) {
    HINGLISH("en-IN", "Hinglish / India"),
    HINDI("hi-IN", "Hindi (हिंदी)"),
    ENGLISH("en-US", "English (US)");

    companion object {
        fun fromTag(tag: String?): JarvisLanguage =
            entries.firstOrNull { it.tag == tag } ?: HINGLISH
    }
}

enum class ResponseStyle(val label: String, val promptRule: String) {
    FRIENDLY_HINGLISH("Hinglish Buddy", "Reply naturally in crisp, friendly Hinglish (Hindi+English mix in Roman script unless user speaks pure Hindi or English)."),
    CONCISE("Sharp & Brief", "Reply like a crisp, ultra-concise sci-fi AI assistant in 1-2 short sentences."),
    DETAILED_PRO("Detailed Pro", "Reply thoroughly with helpful, structured details and proactive tips.");

    companion object {
        fun fromRaw(raw: String?): ResponseStyle =
            entries.firstOrNull { it.name == raw } ?: FRIENDLY_HINGLISH
    }
}

enum class JarvisActionType {
    NONE,
    TORCH_ON,
    TORCH_OFF,
    TORCH_SOS,
    SET_ALARM,
    SET_TIMER,
    OPEN_APP,
    DIAL_NUMBER,
    SEND_SMS,
    SEND_EMAIL,
    OPEN_MAPS,
    WEB_SEARCH,
    OPEN_SETTINGS,
    SET_VOLUME,
    SET_RINGER,
    VIBRATE,
    CREATE_NOTE,
    CREATE_TASK,
    CREATE_REMINDER,
    CREATE_CALENDAR_EVENT,
    READ_BATTERY,
    RUN_ROUTINE,
    OPEN_CAMERA,
    SHARE_TEXT,
    KEEP_AWAKE_ON,
    KEEP_AWAKE_OFF,
    DAILY_BRIEFING,
    PLAY_YOUTUBE,
    SEND_WHATSAPP,
    ADD_EXPENSE,
    ADD_HABIT,
    CHECK_HABIT,
    CHECK_WEATHER,
    START_POMODORO,
    START_QUIZ;

    companion object {
        fun fromRaw(raw: String?): JarvisActionType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NONE
    }
}

enum class ExpenseCategory(val label: String) {
    FOOD("Food"),
    TRAVEL("Travel"),
    SHOPPING("Shopping"),
    BILLS("Bills"),
    HEALTH("Health"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: OTHER
    }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val role: String = "user",
    val text: String = "",
    val actionBadge: String? = null,
    val actionExecuted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoteItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = NoteCategory.PERSONAL.name,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val priority: String = TaskPriority.MEDIUM.name,
    val completed: Boolean = false,
    val dueLabel: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReminderItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val hour: Long = 8L,
    val minute: Long = 0L,
    val repeatMode: String = RepeatMode.ONCE.name,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoutineItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val triggerPhrase: String = "",
    val iconKey: String = "bolt",
    val torchAction: String = TorchAction.UNCHANGED.name,
    val targetVolumePercent: Long = -1L,
    val openAppKey: String? = null,
    val timerMinutes: Long = 0L,
    val keepScreenAwake: Boolean = false,
    val speakMessage: String? = null,
    val runCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class JarvisAiCommand(
    val reply: String,
    val actionType: JarvisActionType,
    val actionParam: String,
    val actionSecondary: String,
    val actionTitle: String,
    val suggestedFollowUps: List<String>
)

data class DeviceTelemetry(
    val batteryPercent: Int = 0,
    val charging: Boolean = false,
    val batteryTempC: Float = 0f,
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val storageUsedGb: Float = 0f,
    val storageTotalGb: Float = 0f,
    val mediaVolume: Int = 0,
    val mediaMaxVolume: Int = 15,
    val ringVolume: Int = 0,
    val ringMaxVolume: Int = 7,
    val alarmVolume: Int = 0,
    val alarmMaxVolume: Int = 7,
    val ringerMode: Int = 2,
    val networkLabel: String = "Checking...",
    val torchOn: Boolean = false,
    val hasFlash: Boolean = false,
    val deviceModel: String = ""
)

data class JarvisSettings(
    val handsFreeLoop: Boolean = false,
    val autoSpeakReplies: Boolean = true,
    val languageTag: String = JarvisLanguage.HINGLISH.tag,
    val responseStyle: ResponseStyle = ResponseStyle.FRIENDLY_HINGLISH,
    val userNickname: String = "Boss",
    val speechRate: Float = 1.02f,
    val speechPitch: Float = 0.96f,
    val keepScreenAwake: Boolean = false,
    val monthlyBudget: Float = 0f
)

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class ExpenseItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val category: String = ExpenseCategory.OTHER.name,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HabitItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val targetLabel: String = "Daily",
    val streak: Long = 0L,
    val lastDoneDay: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class WeatherSnapshot(
    val locationName: String = "",
    val tempC: Double = 0.0,
    val feelsLikeC: Double = 0.0,
    val humidityPercent: Int = 0,
    val windKmh: Double = 0.0,
    val highC: Double = 0.0,
    val lowC: Double = 0.0,
    val condition: String = "",
    val daytime: Boolean = true,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)

data class SensorTelemetry(
    val azimuthDeg: Float = 0f,
    val tiltXDeg: Float = 0f,
    val tiltYDeg: Float = 0f,
    val lightLux: Float = 0f,
    val speedKmh: Float = 0f,
    val altitudeMeters: Double? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val hasAccelerometer: Boolean = false,
    val hasMagnetometer: Boolean = false,
    val hasLightSensor: Boolean = false,
    val gpsActive: Boolean = false
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class QuizSessionState(
    val topic: String = "",
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOption: Int? = null,
    val score: Int = 0,
    val loading: Boolean = false,
    val error: String? = null
) {
    val finished: Boolean get() = questions.isNotEmpty() && currentIndex >= questions.size
}
