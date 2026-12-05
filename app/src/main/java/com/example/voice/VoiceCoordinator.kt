package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.integrations.elevenlabs.ElevenLabsVoiceEngine
import com.example.integrations.secrets.SecretConfig
import com.example.model.AppLanguage
import com.example.model.AudioPlaybackStatus
import com.example.model.ChatAudioState
import com.example.model.UserSettings
import com.example.model.VoiceProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceCoordinator"

class VoiceCoordinator(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    val elevenLabsEngine = ElevenLabsVoiceEngine()

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var playbackJob: Job? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _chatAudioState = MutableStateFlow(ChatAudioState())
    val chatAudioState: StateFlow<ChatAudioState> = _chatAudioState.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    init {
        try {
            tts = TextToSpeech(appContext, this)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TextToSpeech", e)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                    _chatAudioState.value = _chatAudioState.value.copy(
                        status = AudioPlaybackStatus.PLAYING,
                        errorMessage = null
                    )
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                    _chatAudioState.value = ChatAudioState()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                    _chatAudioState.value = _chatAudioState.value.copy(
                        status = AudioPlaybackStatus.ERROR,
                        errorMessage = "Device TTS playback error."
                    )
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _isSpeaking.value = false
                    _chatAudioState.value = _chatAudioState.value.copy(
                        status = AudioPlaybackStatus.ERROR,
                        errorMessage = "Device TTS playback error ($errorCode)."
                    )
                }
            })
        } else {
            Log.w(TAG, "TextToSpeech init failed with status $status")
        }
    }

    fun isSpeechRecognitionSupported(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(appContext)

    fun startListening(
        language: AppLanguage,
        onFinalResult: (String) -> Unit,
        onErrorMessage: (String) -> Unit
    ) {
        if (!isSpeechRecognitionSupported()) {
            val msg = "Speech recognition service is unavailable on this device."
            _voiceError.value = msg
            onErrorMessage(msg)
            return
        }

        stopSpeaking()
        _voiceError.value = null
        _partialTranscript.value = ""

        try {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                    }

                    override fun onBeginningOfSpeech() {
                        _isListening.value = true
                    }

                    override fun onRmsChanged(rmsdB: Float) = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        val readable = mapSpeechError(error)
                        _voiceError.value = readable
                        onErrorMessage(readable)
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull()?.trim().orEmpty()
                        _partialTranscript.value = text
                        if (text.isNotBlank()) {
                            onFinalResult(text)
                        } else {
                            onErrorMessage("Could not catch that. Please try speaking again.")
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            _partialTranscript.value = partial
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.speechLocaleTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            _isListening.value = true
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error starting SpeechRecognizer", e)
            _isListening.value = false
            val msg = e.localizedMessage ?: "Microphone could not start."
            _voiceError.value = msg
            onErrorMessage(msg)
        }
    }

    fun stopListening() {
        _isListening.value = false
        try {
            speechRecognizer?.stopListening()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping recognizer", e)
        }
    }

    fun playMessage(
        messageId: String?,
        text: String,
        settings: UserSettings,
        onComplete: () -> Unit = {}
    ) {
        val cleanText = cleanMarkdownForSpeech(text)
        if (cleanText.isBlank()) return

        stopSpeaking()

        if (settings.voiceProvider == VoiceProvider.ELEVENLABS) {
            val apiKey = SecretConfig.getElevenLabsApiKey()
            if (apiKey.isBlank()) {
                val msg = "ElevenLabs API key not configured in Secrets. Add ELEVENLABS_API_KEY or switch to Device Neural TTS."
                _isSpeaking.value = false
                _chatAudioState.value = ChatAudioState(
                    messageId = messageId,
                    status = AudioPlaybackStatus.ERROR,
                    providerLabel = "ElevenLabs",
                    errorMessage = msg
                )
                _voiceError.value = msg
                onComplete()
                return
            }

            _isSpeaking.value = true
            _chatAudioState.value = ChatAudioState(
                messageId = messageId,
                status = AudioPlaybackStatus.LOADING,
                providerLabel = "ElevenLabs Hindi AI"
            )
            playbackJob = scope.launch {
                elevenLabsEngine.synthesizeAndPlay(
                    context = appContext,
                    text = cleanText,
                    apiKey = apiKey,
                    voiceId = settings.elevenLabsVoiceId,
                    onFinished = {
                        _isSpeaking.value = false
                        _chatAudioState.value = ChatAudioState()
                        onComplete()
                    },
                    onError = { err ->
                        _isSpeaking.value = false
                        _chatAudioState.value = ChatAudioState(
                            messageId = messageId,
                            status = AudioPlaybackStatus.ERROR,
                            providerLabel = "ElevenLabs",
                            errorMessage = err
                        )
                        _voiceError.value = err
                        onComplete()
                    }
                )
                if (elevenLabsEngine.playbackStatus.value == AudioPlaybackStatus.PLAYING) {
                    _chatAudioState.value = ChatAudioState(
                        messageId = messageId,
                        status = AudioPlaybackStatus.PLAYING,
                        providerLabel = "ElevenLabs Hindi AI"
                    )
                }
            }
        } else {
            _chatAudioState.value = ChatAudioState(
                messageId = messageId,
                status = AudioPlaybackStatus.PLAYING,
                providerLabel = "Device Neural TTS"
            )
            speakWithAndroidTts(cleanText, settings.defaultLanguage, onComplete)
        }
    }

    fun pausePlayback() {
        if (elevenLabsEngine.playbackStatus.value == AudioPlaybackStatus.PLAYING) {
            elevenLabsEngine.pause()
            _isSpeaking.value = false
            _chatAudioState.value = _chatAudioState.value.copy(status = AudioPlaybackStatus.PAUSED)
        } else {
            // Device TextToSpeech has no native pause; stop cleanly
            stopSpeaking()
        }
    }

    fun resumePlayback() {
        if (elevenLabsEngine.playbackStatus.value == AudioPlaybackStatus.PAUSED) {
            elevenLabsEngine.resume()
            _isSpeaking.value = true
            _chatAudioState.value = _chatAudioState.value.copy(status = AudioPlaybackStatus.PLAYING)
        }
    }

    fun speak(text: String, settings: UserSettings, onComplete: () -> Unit = {}) {
        playMessage(messageId = null, text = text, settings = settings, onComplete = onComplete)
    }

    private fun speakWithAndroidTts(
        cleanText: String,
        defaultLanguage: AppLanguage,
        onComplete: () -> Unit
    ) {
        if (!ttsReady) {
            _isSpeaking.value = false
            _chatAudioState.value = ChatAudioState(
                status = AudioPlaybackStatus.ERROR,
                providerLabel = "Device Neural TTS",
                errorMessage = "Device Text-to-Speech engine is initializing or unavailable."
            )
            onComplete()
            return
        }
        val containsDevanagari = cleanText.any { it in '\u0900'..'\u097F' }
        val locale = when {
            containsDevanagari || defaultLanguage == AppLanguage.HINDI -> Locale.forLanguageTag("hi-IN")
            else -> Locale.forLanguageTag("en-IN")
        }
        tts?.language = locale
        _isSpeaking.value = true
        val utteranceId = UUID.randomUUID().toString()
        tts?.speak(cleanText.take(3500), TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stopSpeaking() {
        playbackJob?.cancel()
        playbackJob = null
        _isSpeaking.value = false
        elevenLabsEngine.stop()
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping TTS", e)
        }
        _chatAudioState.value = ChatAudioState()
    }

    fun clearError() {
        _voiceError.value = null
        if (_chatAudioState.value.status == AudioPlaybackStatus.ERROR) {
            _chatAudioState.value = ChatAudioState()
        }
    }

    fun release() {
        stopListening()
        stopSpeaking()
        speechRecognizer?.destroy()
        speechRecognizer = null
        tts?.shutdown()
        tts = null
    }

    private fun cleanMarkdownForSpeech(raw: String): String {
        return raw
            .replace(Regex("```[\\s\\S]*?```"), " code snippet ")
            .replace(Regex("[*_#`>]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun mapSpeechError(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
        SpeechRecognizer.ERROR_CLIENT -> "Speech client error."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Network error during voice recognition."
        SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized. Please speak clearly and try again."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Voice recognizer is busy, please wait a moment."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out. Tap the mic to try again."
        else -> "Voice input error ($code)."
    }
}
