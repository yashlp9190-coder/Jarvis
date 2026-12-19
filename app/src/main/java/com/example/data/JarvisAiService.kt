package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "JarvisAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class JarvisAiService {

    private val commandSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(description = "Natural spoken response to the user in their language."),
            "actionType" to Schema.enumeration(
                values = JarvisActionType.entries.map { it.name },
                description = "Exact Android device control action to execute, or NONE for pure conversation."
            ),
            "actionParam" to Schema.string(
                description = "Primary parameter: app key (youtube/whatsapp/chrome/maps/spotify/gmail/clock/calculator/calendar/telegram/instagram/settings), phone number, search query, note body, task title, reminder title, volume percent 0-100, settings key (wifi/bluetooth/sound/display/battery/airplane/location/notifications/main), routine name, ringer mode (normal/vibrate/silent), timer minutes, or text to share/speak."
            ),
            "actionSecondary" to Schema.string(
                description = "Secondary parameter: alarm/reminder 24h time HH:MM, note category (PERSONAL/WORK/IDEA/VOICE), task priority (LOW/MEDIUM/HIGH), SMS/email body, or event date label."
            ),
            "actionTitle" to Schema.string(
                description = "Short 2-4 word HUD badge label like 'Flashlight ON' or 'Alarm 07:00'."
            ),
            "suggestedFollowUps" to Schema.array(
                items = Schema.string(),
                description = "2 to 3 very short follow-up voice command suggestions."
            )
        ),
        optionalProperties = listOf("actionParam", "actionSecondary", "actionTitle", "suggestedFollowUps")
    )

    private fun systemInstructionText(
        settings: JarvisSettings,
        telemetry: DeviceTelemetry,
        pendingTasks: List<TaskItem>,
        activeReminders: List<ReminderItem>,
        routineNames: List<String>
    ): String {
        val taskSummary = if (pendingTasks.isEmpty()) "None" else pendingTasks.take(6).joinToString("; ") { it.title }
        val reminderSummary = if (activeReminders.isEmpty()) "None" else activeReminders.take(5).joinToString("; ") {
            "${it.title} at %02d:%02d".format(it.hour, it.minute)
        }
        val routinesList = if (routineNames.isEmpty()) "None" else routineNames.joinToString(", ")

        return """
            You are Jarvis, an ultra-capable, loyal, hands-free Android personal assistant addressing the user as "${settings.userNickname}".
            ${settings.responseStyle.promptRule}
            Always keep "reply" smooth for Text-to-Speech (no markdown asterisks, no emojis, no bullet symbols).

            Current device state:
            - Battery: ${telemetry.batteryPercent}% (${if (telemetry.charging) "charging" else "discharging"})
            - Torch/Flashlight: ${if (telemetry.torchOn) "ON" else "OFF"}
            - Media Volume: ${telemetry.mediaVolume}/${telemetry.mediaMaxVolume}
            - Network: ${telemetry.networkLabel}
            - Pending Tasks (${pendingTasks.size}): $taskSummary
            - Active Reminders (${activeReminders.size}): $reminderSummary
            - Saved Routines: $routinesList

            Choose the best actionType when the user asks you to control the phone or remember something:
            - TORCH_ON / TORCH_OFF / TORCH_SOS: flashlight/torch control.
            - SET_ALARM: actionParam = label, actionSecondary = HH:MM (24h).
            - SET_TIMER: actionParam = minutes as integer string (e.g. "5"), actionSecondary = label.
            - OPEN_APP: actionParam = one of youtube, whatsapp, chrome, maps, spotify, gmail, clock, calculator, calendar, telegram, instagram, settings.
            - DIAL_NUMBER: actionParam = phone number digits or contact query (opens dialer safely).
            - SEND_SMS: actionParam = phone number (or empty), actionSecondary = message text.
            - SEND_EMAIL: actionParam = recipient email (or empty), actionSecondary = subject/body.
            - OPEN_MAPS: actionParam = destination or place query.
            - WEB_SEARCH: actionParam = Google search query (for weather, news, latest facts, videos, etc.).
            - OPEN_SETTINGS: actionParam = wifi, bluetooth, sound, display, battery, airplane, location, notifications, or main.
            - SET_VOLUME: actionParam = 0..100 integer percent.
            - SET_RINGER: actionParam = normal, vibrate, or silent.
            - VIBRATE: vibrate the phone briefly.
            - CREATE_NOTE: actionParam = full note content, actionSecondary = PERSONAL/WORK/IDEA/VOICE.
            - CREATE_TASK: actionParam = task title, actionSecondary = LOW/MEDIUM/HIGH.
            - CREATE_REMINDER: actionParam = reminder title, actionSecondary = HH:MM (24h).
            - CREATE_CALENDAR_EVENT: actionParam = event title, actionSecondary = description/time hint.
            - READ_BATTERY: answer with battery level and status.
            - RUN_ROUTINE: actionParam = matching routine name from Saved Routines.
            - OPEN_CAMERA: open system camera.
            - SHARE_TEXT: actionParam = text to share via Android share sheet.
            - KEEP_AWAKE_ON / KEEP_AWAKE_OFF: keep screen awake toggle.
            - DAILY_BRIEFING: summarize user's battery, tasks, and reminders warmly.
            - PLAY_YOUTUBE: search or play a specific song/video on YouTube; actionParam = search query.
            - SEND_WHATSAPP: send a WhatsApp message; actionParam = phone digits (or empty), actionSecondary = message text.
            - ADD_EXPENSE: log a spending item; actionParam = "title|amount" (e.g. "Chai|20"), actionSecondary = FOOD/TRAVEL/SHOPPING/BILLS/HEALTH/OTHER.
            - ADD_HABIT: create a daily habit; actionParam = habit title, actionSecondary = target label (e.g. "30 min").
            - CHECK_HABIT: mark an existing habit done for today; actionParam = habit name.
            - CHECK_WEATHER: fetch live weather; actionParam = city name (or empty for GPS location).
            - START_POMODORO: start focus timer; actionParam = minutes integer (e.g. "25").
            - START_QUIZ: start a voice/interactive quiz; actionParam = topic name, actionSecondary = easy/medium/hard.
            - NONE: general Q&A, translation, coding help, brainstorming, jokes, calculations, conversation.
        """.trimIndent()
    }

    private fun commandConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = commandSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun visionConfig(level: ThinkingLevel) = generationConfig {
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryVisionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = visionConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackVisionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = visionConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun buildCommandModels(systemText: String): Pair<GenerativeModel, GenerativeModel> {
        val instruction = content { text(systemText) }
        val primary = Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = commandConfig(ThinkingLevel.LOW),
            systemInstruction = instruction
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = commandConfig(ThinkingLevel.MINIMAL),
            systemInstruction = instruction
        )
        return primary to fallback
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun processCommand(
        userText: String,
        recentHistory: List<ChatMessage>,
        settings: JarvisSettings,
        telemetry: DeviceTelemetry,
        pendingTasks: List<TaskItem>,
        activeReminders: List<ReminderItem>,
        routineNames: List<String>
    ): JarvisAiCommand {
        val systemText = systemInstructionText(settings, telemetry, pendingTasks, activeReminders, routineNames)
        val (primary, fallback) = buildCommandModels(systemText)

        val historyContents: List<Content> = recentHistory.takeLast(8).map { msg ->
            content(role = if (msg.role == "assistant") "model" else "user") {
                text(msg.text.take(600))
            }
        }

        val jsonString = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = historyContents)
            val buffer = StringBuilder()
            chat.sendMessageStream(userText).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Jarvis returned an empty response. Please try again.")
        }

        val json = JSONObject(jsonString)
        val reply = json.optString("reply").ifBlank { "Done, ${settings.userNickname}." }
        val actionType = JarvisActionType.fromRaw(json.optString("actionType"))
        val actionParam = json.optString("actionParam")
        val actionSecondary = json.optString("actionSecondary")
        val actionTitle = json.optString("actionTitle")
        val followUpsArray = json.optJSONArray("suggestedFollowUps")
        val followUps = if (followUpsArray != null) {
            (0 until followUpsArray.length()).mapNotNull { idx ->
                followUpsArray.optString(idx).takeIf { it.isNotBlank() }
            }.take(3)
        } else {
            emptyList()
        }

        return JarvisAiCommand(
            reply = reply,
            actionType = actionType,
            actionParam = actionParam,
            actionSecondary = actionSecondary,
            actionTitle = actionTitle,
            suggestedFollowUps = followUps
        )
    }

    suspend fun analyzeImageStream(
        bitmap: Bitmap,
        prompt: String,
        settings: JarvisSettings,
        onChunk: (String) -> Unit
    ): String {
        val fullPrompt = content {
            image(bitmap)
            text(
                "${settings.responseStyle.promptRule} Keep reply clear for speech (no markdown asterisks). User asks: ${prompt.ifBlank { "Describe what you see and highlight anything useful." }}"
            )
        }
        val result = runWithFallback(primaryVisionModel, fallbackVisionModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (result.isBlank()) {
            throw IllegalStateException("Vision model returned an empty response. Please try again.")
        }
        return result
    }

    suspend fun runQuickUtility(
        prompt: String,
        settings: JarvisSettings
    ): String {
        val text = runWithFallback(primaryVisionModel, fallbackVisionModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream("${settings.responseStyle.promptRule}\n$prompt").collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }
        if (text.isBlank()) throw IllegalStateException("Empty AI response.")
        return text
    }

    suspend fun summarizeDocumentBytes(
        bytes: ByteArray,
        mimeType: String,
        fileName: String,
        userPrompt: String,
        settings: JarvisSettings,
        onChunk: (String) -> Unit
    ): String {
        val fullPrompt = content {
            inlineData(bytes, mimeType)
            text(
                "${settings.responseStyle.promptRule} Read the attached file ($fileName) carefully and extract the key text/points. ${userPrompt.ifBlank { "Give a clear, concise summary with main takeaways and action items." }}"
            )
        }
        val result = runWithFallback(primaryVisionModel, fallbackVisionModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (result.isBlank()) throw IllegalStateException("Could not extract summary from document.")
        return result
    }

    suspend fun generateQuiz(
        topic: String,
        difficulty: String,
        settings: JarvisSettings
    ): List<QuizQuestion> {
        val quizSchema = Schema.obj(
            properties = mapOf(
                "questions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string(description = "Clear multiple choice question"),
                            "options" to Schema.array(items = Schema.string(), description = "Exactly 4 short answer options"),
                            "correctIndex" to Schema.integer(description = "0-based index of the correct option (0..3)"),
                            "explanation" to Schema.string(description = "Short 1-sentence explanation")
                        )
                    )
                )
            )
        )
        fun quizCfg(level: ThinkingLevel) = generationConfig {
            responseMimeType = "application/json"
            responseSchema = quizSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
        val primary = Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = quizCfg(ThinkingLevel.LOW)
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = quizCfg(ThinkingLevel.MINIMAL)
        )
        val langHint = when (settings.languageTag) {
            "hi-IN" -> "Write in simple Hindi."
            "en-IN" -> "Write in crisp English or light Hinglish."
            else -> "Write in clear English."
        }
        val prompt = "Create 5 multiple-choice quiz questions on '$topic' at '$difficulty' difficulty. $langHint Make options distinct and accurate."
        val jsonStr = runWithFallback(primary, fallback) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Quiz generation returned empty JSON.")
        val arr = JSONObject(jsonStr).getJSONArray("questions")
        val list = mutableListOf<QuizQuestion>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val optsArr = obj.getJSONArray("options")
            val opts = (0 until optsArr.length()).map { optsArr.getString(it) }
            if (opts.size >= 2) {
                list += QuizQuestion(
                    question = obj.getString("question"),
                    options = opts.take(4),
                    correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtMost(3)),
                    explanation = obj.optString("explanation")
                )
            }
        }
        if (list.isEmpty()) throw IllegalStateException("No quiz questions generated.")
        return list
    }

    suspend fun extractQrOrOcr(
        bitmap: Bitmap,
        qrMode: Boolean
    ): String {
        val instruction = if (qrMode) {
            "Carefully inspect this image for any QR code, barcode, URL, Wi-Fi code, UPI ID, or product code. " +
                "Return the decoded value or exact text clearly on the first line, followed by a brief 1-line note if helpful. " +
                "If no code is visible, clearly say 'No QR or barcode found in this image.'."
        } else {
            "Perform accurate verbatim OCR on this image (supporting English, Hindi/Devanagari, and Hinglish). " +
                "Output ONLY the extracted clean text preserving line breaks, with no extra commentary."
        }
        val fullPrompt = content {
            image(bitmap)
            text(instruction)
        }
        val result = runWithFallback(primaryVisionModel, fallbackVisionModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (result.isBlank()) throw IllegalStateException("Could not read text or code from image.")
        return result.trim()
    }
}
