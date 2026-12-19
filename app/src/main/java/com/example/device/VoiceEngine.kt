package com.example.device

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceEngine"

class VoiceEngine(
    private val context: Context,
    private val onFinalTranscript: (String) -> Unit,
    private val onSpeechFinished: () -> Unit,
    private val onErrorMessage: (String) -> Unit,
    private val onPermissionMissing: () -> Unit = {}
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var pendingSpeak: (() -> Unit)? = null
    @Volatile
    private var manuallyStopped: Boolean = false

    private val _listening = MutableStateFlow(false)
    val listening: StateFlow<Boolean> = _listening.asStateFlow()

    private val _speaking = MutableStateFlow(false)
    val speaking: StateFlow<Boolean> = _speaking.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                if (ttsReady) {
                    runCatching {
                        tts?.setAudioAttributes(
                            android.media.AudioAttributes.Builder()
                                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                    }
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _speaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _speaking.value = false
                            mainHandler.post { onSpeechFinished() }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _speaking.value = false
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _speaking.value = false
                        }
                    })
                    val queued = pendingSpeak
                    pendingSpeak = null
                    if (queued != null) {
                        mainHandler.post { queued() }
                    }
                } else {
                    pendingSpeak = null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "TTS init failed", e)
        }
    }

    fun isRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context)

    fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun startListening(languageTag: String) {
        mainHandler.post {
            stopSpeaking()
            if (!hasAudioPermission()) {
                _listening.value = false
                onPermissionMissing()
                onErrorMessage("Microphone permission required for voice control.")
                return@post
            }
            if (!isRecognitionAvailable()) {
                onErrorMessage("Speech recognition service unavailable on this device. You can type commands below.")
                return@post
            }
            try {
                manuallyStopped = false
                destroyRecognizerOnly()
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                speechRecognizer = recognizer
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _listening.value = true
                        _partialText.value = ""
                    }

                    override fun onBeginningOfSpeech() {
                        _listening.value = true
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        _rmsLevel.value = normalized
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _listening.value = false
                        _rmsLevel.value = 0f
                    }

                    override fun onError(error: Int) {
                        _listening.value = false
                        _rmsLevel.value = 0f
                        _partialText.value = ""
                        if (manuallyStopped) {
                            manuallyStopped = false
                            return
                        }
                        if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                            onPermissionMissing()
                        }
                        val message = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Tap mic and try again."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during voice capture."
                            SpeechRecognizer.ERROR_AUDIO -> "Audio recording issue."
                            else -> null
                        }
                        if (message != null && error != SpeechRecognizer.ERROR_CLIENT) {
                            onErrorMessage(message)
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        _listening.value = false
                        _rmsLevel.value = 0f
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull()?.trim().orEmpty()
                        _partialText.value = ""
                        if (text.isNotEmpty()) {
                            onFinalTranscript(text)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val partial = matches?.firstOrNull()?.trim().orEmpty()
                        if (partial.isNotEmpty()) {
                            _partialText.value = partial
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                recognizer.startListening(intent)
                _listening.value = true
            } catch (e: Exception) {
                Log.e(TAG, "startListening failed", e)
                _listening.value = false
                onErrorMessage(e.localizedMessage ?: "Could not start voice listener.")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            manuallyStopped = true
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            } catch (_: Exception) {}
            _listening.value = false
            _rmsLevel.value = 0f
            _partialText.value = ""
        }
    }

    fun speak(text: String, languageTag: String, rate: Float, pitch: Float) {
        if (text.isBlank()) {
            mainHandler.post { onSpeechFinished() }
            return
        }
        if (!ttsReady) {
            pendingSpeak = { speak(text, languageTag, rate, pitch) }
            if (tts == null) initTts()
            return
        }
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
            if (am != null && am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) == 0) {
                onErrorMessage("Media volume is 0! Increase volume to hear Jarvis.")
            }
        }
        val clean = text
            .replace("*", "")
            .replace("#", "")
            .replace("`", "")
            .trim()
            .take(1500)
        try {
            val candidates = listOf(
                Locale.forLanguageTag(languageTag),
                Locale.forLanguageTag("en-IN"),
                Locale.getDefault(),
                Locale.ENGLISH,
                Locale.US
            )
            for (loc in candidates) {
                val res = tts?.setLanguage(loc)
                if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                    break
                }
            }
            tts?.setSpeechRate(rate.coerceIn(0.6f, 1.8f))
            tts?.setPitch(pitch.coerceIn(0.6f, 1.5f))
            val utteranceId = UUID.randomUUID().toString()
            _speaking.value = true
            val speakResult = tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            if (speakResult == TextToSpeech.ERROR) {
                _speaking.value = false
                onErrorMessage("Text-to-Speech failed on this device.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "TTS speak failed", e)
            _speaking.value = false
        }
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Exception) {}
        _speaking.value = false
    }

    private fun destroyRecognizerOnly() {
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {}
        speechRecognizer = null
    }

    fun release() {
        mainHandler.post {
            destroyRecognizerOnly()
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (_: Exception) {}
            tts = null
            ttsReady = false
            _listening.value = false
            _speaking.value = false
        }
    }
}
