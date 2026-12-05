package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.MgAiEngine
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatRepository
import com.example.data.local.ChatSessionEntity
import com.example.data.local.MgAiDatabase
import com.example.data.local.SettingsRepository
import com.example.integrations.elevenlabs.ElevenLabsHindiPresets
import com.example.integrations.secrets.SecretConfig
import com.example.integrations.youtube.YouTubeDataRepository
import com.example.model.AiTaskState
import com.example.model.AiToolType
import com.example.model.ApiStatusOverview
import com.example.model.AppLanguage
import com.example.model.ChatAudioState
import com.example.model.ElevenLabsVoicePreset
import com.example.model.MgDestination
import com.example.model.ServiceConnectionStatus
import com.example.model.ServiceHealthState
import com.example.model.UserSettings
import com.example.model.VoiceInteractionState
import com.example.model.VoiceProvider
import com.example.model.YouTubeSearchVideoResult
import com.example.model.YouTubeToolType
import com.example.voice.VoiceCoordinator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "MgAiViewModel"

@OptIn(ExperimentalCoroutinesApi::class)
class MgAiViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val database = MgAiDatabase.getInstance(application)
    private val chatRepository = ChatRepository(database.chatDao())
    private val settingsRepository = SettingsRepository(application)
    private val aiEngine = MgAiEngine()
    private val youTubeRepository = YouTubeDataRepository()
    val voiceCoordinator = VoiceCoordinator(application)

    private val _currentDestination = MutableStateFlow(MgDestination.DASHBOARD)
    val currentDestination: StateFlow<MgDestination> = _currentDestination.asStateFlow()

    val settings: StateFlow<UserSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserSettings()
    )

    val sessions: StateFlow<List<ChatSessionEntity>> = chatRepository.sessions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _activeSessionId = MutableStateFlow(UUID.randomUUID().toString())
    val activeSessionId: StateFlow<String> = _activeSessionId.asStateFlow()

    val messages: StateFlow<List<ChatMessageEntity>> = _activeSessionId
        .flatMapLatest { sessionId -> chatRepository.observeMessages(sessionId) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _chatInput = MutableStateFlow("")
    val chatInput: StateFlow<String> = _chatInput.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isChatGenerating = MutableStateFlow(false)
    val isChatGenerating: StateFlow<Boolean> = _isChatGenerating.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    val chatAudioState: StateFlow<ChatAudioState> = voiceCoordinator.chatAudioState

    // Voice Interaction Mode
    private val _isVoiceOverlayVisible = MutableStateFlow(false)
    val isVoiceOverlayVisible: StateFlow<Boolean> = _isVoiceOverlayVisible.asStateFlow()

    private val _voiceThinking = MutableStateFlow(false)
    private val _voiceLastReply = MutableStateFlow("")
    val voiceLastReply: StateFlow<String> = _voiceLastReply.asStateFlow()

    private val _voiceOverlayError = MutableStateFlow<String?>(null)
    val voiceOverlayError: StateFlow<String?> = _voiceOverlayError.asStateFlow()

    val voiceInteractionState: StateFlow<VoiceInteractionState> = combine(
        voiceCoordinator.isListening,
        _voiceThinking,
        voiceCoordinator.isSpeaking
    ) { listening, thinking, speaking ->
        when {
            listening -> VoiceInteractionState.LISTENING
            thinking -> VoiceInteractionState.THINKING
            speaking -> VoiceInteractionState.SPEAKING
            else -> VoiceInteractionState.IDLE
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = VoiceInteractionState.IDLE
    )

    // API Status & Voices
    private val _apiStatus = MutableStateFlow(buildInitialApiStatus())
    val apiStatus: StateFlow<ApiStatusOverview> = _apiStatus.asStateFlow()

    private val _availableElevenLabsVoices = MutableStateFlow(ElevenLabsHindiPresets.presets)
    val availableElevenLabsVoices: StateFlow<List<ElevenLabsVoicePreset>> =
        _availableElevenLabsVoices.asStateFlow()

    // YouTube Studio State
    private val _selectedYouTubeTool = MutableStateFlow(YouTubeToolType.VIDEO_IDEAS)
    val selectedYouTubeTool: StateFlow<YouTubeToolType> = _selectedYouTubeTool.asStateFlow()

    private val _youTubeTaskState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val youTubeTaskState: StateFlow<AiTaskState> = _youTubeTaskState.asStateFlow()

    private val _youTubeLiveResults = MutableStateFlow<List<YouTubeSearchVideoResult>>(emptyList())
    val youTubeLiveResults: StateFlow<List<YouTubeSearchVideoResult>> = _youTubeLiveResults.asStateFlow()

    private val _youTubeLookupNotice = MutableStateFlow<String?>(null)
    val youTubeLookupNotice: StateFlow<String?> = _youTubeLookupNotice.asStateFlow()

    // AI Tools State
    private val _selectedAiTool = MutableStateFlow(AiToolType.STEP_BY_STEP_GUIDE)
    val selectedAiTool: StateFlow<AiToolType> = _selectedAiTool.asStateFlow()

    private val _aiToolTaskState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val aiToolTaskState: StateFlow<AiTaskState> = _aiToolTaskState.asStateFlow()

    private var chatJob: Job? = null
    private var studioJob: Job? = null
    private var toolJob: Job? = null

    private fun buildInitialApiStatus(): ApiStatusOverview {
        val elevenKey = SecretConfig.getElevenLabsApiKey()
        val ytKey = SecretConfig.getYouTubeDataApiKey()
        return ApiStatusOverview(
            gemini = ServiceHealthState(
                status = ServiceConnectionStatus.CONNECTED,
                detail = "Firebase AI Logic + App Check active (Server-side managed, zero client key)"
            ),
            elevenLabs = if (elevenKey.isNotBlank()) {
                ServiceHealthState(
                    status = ServiceConnectionStatus.CONNECTED,
                    detail = "Key configured in Secrets (${SecretConfig.maskSecret(elevenKey)})"
                )
            } else {
                ServiceHealthState(
                    status = ServiceConnectionStatus.NOT_CONFIGURED,
                    detail = "ELEVENLABS_API_KEY not set in AI Studio Secrets"
                )
            },
            youTubeData = if (ytKey.isNotBlank()) {
                ServiceHealthState(
                    status = ServiceConnectionStatus.CONNECTED,
                    detail = "Key configured in Secrets (${SecretConfig.maskSecret(ytKey)})"
                )
            } else {
                ServiceHealthState(
                    status = ServiceConnectionStatus.NOT_CONFIGURED,
                    detail = "YOUTUBE_DATA_API_KEY not set in AI Studio Secrets"
                )
            },
            youTubeOAuth = ServiceHealthState(
                status = ServiceConnectionStatus.DISABLED,
                detail = "Google OAuth 2.0 was declined; channel management & upload stay disabled"
            )
        )
    }

    fun navigateTo(destination: MgDestination) {
        _currentDestination.value = destination
    }

    fun updateChatInput(value: String) {
        _chatInput.value = value
    }

    fun startNewChat() {
        chatJob?.cancel()
        _isChatGenerating.value = false
        _streamingReply.value = null
        _chatError.value = null
        _activeSessionId.value = UUID.randomUUID().toString()
        _currentDestination.value = MgDestination.CHAT
    }

    fun openChatSession(sessionId: String) {
        chatJob?.cancel()
        _isChatGenerating.value = false
        _streamingReply.value = null
        _chatError.value = null
        _activeSessionId.value = sessionId
        _currentDestination.value = MgDestination.CHAT
    }

    fun deleteChatSession(sessionId: String) {
        viewModelScope.launch {
            chatRepository.deleteSession(sessionId)
            if (_activeSessionId.value == sessionId) {
                _activeSessionId.value = UUID.randomUUID().toString()
            }
        }
    }

    fun clearAllChatHistory() {
        viewModelScope.launch {
            chatRepository.clearAll()
            _activeSessionId.value = UUID.randomUUID().toString()
        }
    }

    fun launchQuickPromptInChat(prompt: String) {
        startNewChat()
        sendChatMessage(prompt)
    }

    fun sendChatMessage(overrideText: String? = null, fromVoiceInteraction: Boolean = false) {
        val text = (overrideText ?: _chatInput.value).trim()
        if (text.isBlank() || _isChatGenerating.value) return

        if (overrideText == null) {
            _chatInput.value = ""
        }
        _chatError.value = null
        _voiceOverlayError.value = null
        val sessionId = _activeSessionId.value
        val currentSettings = settings.value

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            _isChatGenerating.value = true
            if (fromVoiceInteraction) {
                _voiceThinking.value = true
            }
            _streamingReply.value = ""

            try {
                val priorHistory = chatRepository.getMessagesOnce(sessionId)
                chatRepository.ensureSession(
                    sessionId = sessionId,
                    initialPrompt = text,
                    languageHint = currentSettings.defaultLanguage.displayName
                )
                chatRepository.appendMessage(
                    sessionId = sessionId,
                    role = "user",
                    content = text
                )

                var finalReply = ""
                aiEngine.streamChatReply(
                    historyMessages = priorHistory,
                    userMessage = text,
                    defaultLanguage = currentSettings.defaultLanguage
                ).collect { partial ->
                    finalReply = partial
                    _streamingReply.value = partial
                }

                if (finalReply.isNotBlank()) {
                    chatRepository.appendMessage(
                        sessionId = sessionId,
                        role = "model",
                        content = finalReply
                    )
                    val refreshedMessages = chatRepository.getMessagesOnce(sessionId)
                    val lastModelMsgId = refreshedMessages.lastOrNull { it.role == "model" }?.id
                    if (fromVoiceInteraction) {
                        _voiceLastReply.value = finalReply
                        _voiceThinking.value = false
                        voiceCoordinator.playMessage(lastModelMsgId, finalReply, currentSettings)
                    } else if (currentSettings.autoSpeakReplies) {
                        voiceCoordinator.playMessage(lastModelMsgId, finalReply, currentSettings)
                    }
                } else {
                    _chatError.value = "MG AI returned an empty response."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat generation timed out", e)
                val msg = "Response timed out. Please check your connection and try again."
                _chatError.value = msg
                if (fromVoiceInteraction) _voiceOverlayError.value = msg
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                val msg = e.localizedMessage ?: "Failed to connect to Gemini AI."
                _chatError.value = msg
                if (fromVoiceInteraction) _voiceOverlayError.value = msg
            } finally {
                _isChatGenerating.value = false
                _voiceThinking.value = false
                _streamingReply.value = null
            }
        }
    }

    fun dismissChatError() {
        _chatError.value = null
    }

    // Audio playback controls inside Chat & Tools
    fun playChatMessage(messageId: String?, text: String) {
        voiceCoordinator.playMessage(messageId, text, settings.value)
    }

    fun pauseAudioPlayback() {
        voiceCoordinator.pausePlayback()
    }

    fun resumeAudioPlayback() {
        voiceCoordinator.resumePlayback()
    }

    fun stopAudioPlayback() {
        voiceCoordinator.stopSpeaking()
    }

    fun dismissAudioError() {
        voiceCoordinator.clearError()
    }

    fun speakMessage(text: String) {
        voiceCoordinator.playMessage(null, text, settings.value)
    }

    // Voice dictation & Voice Interaction overlay
    fun startMicDictationIntoChat() {
        voiceCoordinator.clearError()
        voiceCoordinator.startListening(
            language = settings.value.defaultLanguage,
            onFinalResult = { recognized ->
                val current = _chatInput.value
                _chatInput.value = if (current.isBlank()) recognized else "$current $recognized"
            },
            onErrorMessage = { err ->
                _chatError.value = err
            }
        )
    }

    fun openVoiceInteractionOverlay() {
        _voiceOverlayError.value = null
        _voiceLastReply.value = ""
        _isVoiceOverlayVisible.value = true
    }

    fun closeVoiceInteractionOverlay() {
        voiceCoordinator.stopListening()
        voiceCoordinator.stopSpeaking()
        _voiceThinking.value = false
        _isVoiceOverlayVisible.value = false
    }

    fun toggleVoiceInteractionCapture() {
        when (voiceInteractionState.value) {
            VoiceInteractionState.LISTENING -> voiceCoordinator.stopListening()
            VoiceInteractionState.SPEAKING -> voiceCoordinator.stopSpeaking()
            VoiceInteractionState.THINKING -> Unit
            VoiceInteractionState.IDLE -> {
                _voiceOverlayError.value = null
                voiceCoordinator.startListening(
                    language = settings.value.defaultLanguage,
                    onFinalResult = { spoken ->
                        _currentDestination.value = MgDestination.CHAT
                        sendChatMessage(overrideText = spoken, fromVoiceInteraction = true)
                    },
                    onErrorMessage = { err ->
                        _voiceOverlayError.value = err
                    }
                )
            }
        }
    }

    // API Health Checks (Live requests, no fake responses)
    fun testGeminiConnection() {
        viewModelScope.launch {
            _apiStatus.update {
                it.copy(
                    gemini = ServiceHealthState(
                        status = ServiceConnectionStatus.CHECKING,
                        detail = "Testing Gemini via Firebase AI Logic…"
                    )
                )
            }
            val result = aiEngine.testGeminiConnection()
            _apiStatus.update { it.copy(gemini = result) }
        }
    }

    fun testElevenLabsConnection() {
        val apiKey = SecretConfig.getElevenLabsApiKey()
        if (apiKey.isBlank()) {
            _apiStatus.update {
                it.copy(
                    elevenLabs = ServiceHealthState(
                        status = ServiceConnectionStatus.NOT_CONFIGURED,
                        detail = "Add ELEVENLABS_API_KEY in AI Studio Secrets to connect."
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            _apiStatus.update {
                it.copy(
                    elevenLabs = ServiceHealthState(
                        status = ServiceConnectionStatus.CHECKING,
                        detail = "Verifying ElevenLabs /v1/voices (${SecretConfig.maskSecret(apiKey)})…"
                    )
                )
            }
            val startMs = System.currentTimeMillis()
            val res = voiceCoordinator.elevenLabsEngine.testConnection(apiKey)
            val elapsed = System.currentTimeMillis() - startMs
            res.fold(
                onSuccess = { remoteVoices ->
                    if (remoteVoices.isNotEmpty()) {
                        _availableElevenLabsVoices.value =
                            (ElevenLabsHindiPresets.presets + remoteVoices).distinctBy { it.voiceId }
                    }
                    _apiStatus.update {
                        it.copy(
                            elevenLabs = ServiceHealthState(
                                status = ServiceConnectionStatus.CONNECTED,
                                detail = "Connected (${SecretConfig.maskSecret(apiKey)}) • ${remoteVoices.size} voices available",
                                latencyMs = elapsed
                            )
                        )
                    }
                },
                onFailure = { err ->
                    _apiStatus.update {
                        it.copy(
                            elevenLabs = ServiceHealthState(
                                status = ServiceConnectionStatus.ERROR,
                                detail = err.localizedMessage ?: "ElevenLabs connection failed."
                            )
                        )
                    }
                }
            )
        }
    }

    fun testYouTubeDataConnection() {
        val apiKey = SecretConfig.getYouTubeDataApiKey()
        if (apiKey.isBlank()) {
            _apiStatus.update {
                it.copy(
                    youTubeData = ServiceHealthState(
                        status = ServiceConnectionStatus.NOT_CONFIGURED,
                        detail = "Add YOUTUBE_DATA_API_KEY in AI Studio Secrets to connect."
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            _apiStatus.update {
                it.copy(
                    youTubeData = ServiceHealthState(
                        status = ServiceConnectionStatus.CHECKING,
                        detail = "Testing YouTube Data API v3 (${SecretConfig.maskSecret(apiKey)})…"
                    )
                )
            }
            val startMs = System.currentTimeMillis()
            val res = youTubeRepository.testConnection()
            val elapsed = System.currentTimeMillis() - startMs
            res.fold(
                onSuccess = { msg ->
                    _apiStatus.update {
                        it.copy(
                            youTubeData = ServiceHealthState(
                                status = ServiceConnectionStatus.CONNECTED,
                                detail = "$msg • ${SecretConfig.maskSecret(apiKey)}",
                                latencyMs = elapsed
                            )
                        )
                    }
                },
                onFailure = { err ->
                    _apiStatus.update {
                        it.copy(
                            youTubeData = ServiceHealthState(
                                status = ServiceConnectionStatus.ERROR,
                                detail = err.localizedMessage ?: "YouTube API connection failed."
                            )
                        )
                    }
                }
            )
        }
    }

    // YouTube Studio
    fun selectYouTubeTool(toolType: YouTubeToolType) {
        _selectedYouTubeTool.value = toolType
        _youTubeTaskState.value = AiTaskState.Idle
        _youTubeLiveResults.value = emptyList()
        _youTubeLookupNotice.value = null
    }

    fun runYouTubeTool(primaryInput: String, secondaryInput: String) {
        val cleanPrimary = primaryInput.trim()
        if (cleanPrimary.isBlank()) {
            _youTubeTaskState.value = AiTaskState.Error("Please enter a topic, title, video ID, or URL first.")
            return
        }

        val tool = _selectedYouTubeTool.value
        val currentSettings = settings.value
        studioJob?.cancel()
        studioJob = viewModelScope.launch {
            _youTubeTaskState.value = AiTaskState.Loading
            _youTubeLiveResults.value = emptyList()
            _youTubeLookupNotice.value = null

            try {
                if (tool == YouTubeToolType.VIDEO_IDEAS) {
                    val structured = aiEngine.generateStructuredYouTubeIdeas(
                        topicInput = cleanPrimary,
                        audienceInput = secondaryInput.trim(),
                        defaultLanguage = currentSettings.defaultLanguage
                    )
                    val summaryText = buildString {
                        appendLine(structured.nicheSummary)
                        appendLine()
                        structured.ideas.forEachIndexed { i, item ->
                            appendLine("${i + 1}. ${item.title} [${item.format}]")
                            appendLine("Hook: ${item.hook}")
                            appendLine("Thumbnail: ${item.thumbnailIdea}")
                            appendLine("Why it works: ${item.whyItWorks}")
                            appendLine()
                        }
                    }.trim()
                    _youTubeTaskState.value = AiTaskState.Success(
                        text = summaryText,
                        structuredIdeas = structured
                    )
                } else {
                    var liveResults = emptyList<YouTubeSearchVideoResult>()
                    if (tool == YouTubeToolType.CONTENT_ANALYZER) {
                        if (youTubeRepository.isLiveApiConnected()) {
                            val lookup = youTubeRepository.searchOrInspect(cleanPrimary)
                            lookup.onSuccess { list ->
                                liveResults = list
                                _youTubeLiveResults.value = list
                                if (list.isEmpty()) {
                                    _youTubeLookupNotice.value = "YouTube Data API returned 0 matching videos."
                                }
                            }.onFailure { err ->
                                _youTubeLookupNotice.value =
                                    "YouTube API error: ${err.localizedMessage ?: "lookup failed"}. Running Gemini analysis."
                            }
                        } else {
                            _youTubeLookupNotice.value =
                                "YOUTUBE_DATA_API_KEY not set in Secrets — showing Gemini strategic analysis only."
                        }
                    }

                    var finalText = ""
                    aiEngine.streamYouTubeTool(
                        toolType = tool,
                        primaryInput = cleanPrimary,
                        secondaryInput = secondaryInput.trim(),
                        liveSearchResults = liveResults,
                        defaultLanguage = currentSettings.defaultLanguage
                    ).collect { partial ->
                        finalText = partial
                        _youTubeTaskState.value = AiTaskState.Streaming(partial)
                    }
                    _youTubeTaskState.value = AiTaskState.Success(text = finalText)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "YouTube Studio generation timed out", e)
                _youTubeTaskState.value = AiTaskState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "YouTube Studio generation failed", e)
                _youTubeTaskState.value = AiTaskState.Error(
                    e.localizedMessage ?: "Failed to generate YouTube content."
                )
            }
        }
    }

    // AI Tools
    fun selectAiTool(toolType: AiToolType) {
        _selectedAiTool.value = toolType
        _aiToolTaskState.value = AiTaskState.Idle
    }

    fun runAiTool(primaryInput: String, secondaryInput: String) {
        val cleanPrimary = primaryInput.trim()
        if (cleanPrimary.isBlank()) {
            _aiToolTaskState.value = AiTaskState.Error("Please enter your prompt or text first.")
            return
        }

        val tool = _selectedAiTool.value
        val currentSettings = settings.value
        toolJob?.cancel()
        toolJob = viewModelScope.launch {
            _aiToolTaskState.value = AiTaskState.Loading
            try {
                var finalText = ""
                aiEngine.streamAiTool(
                    toolType = tool,
                    primaryInput = cleanPrimary,
                    secondaryInput = secondaryInput.trim(),
                    defaultLanguage = currentSettings.defaultLanguage
                ).collect { partial ->
                    finalText = partial
                    _aiToolTaskState.value = AiTaskState.Streaming(partial)
                }
                _aiToolTaskState.value = AiTaskState.Success(text = finalText)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Tool generation timed out", e)
                _aiToolTaskState.value = AiTaskState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Tool generation failed", e)
                _aiToolTaskState.value = AiTaskState.Error(
                    e.localizedMessage ?: "Failed to run AI tool."
                )
            }
        }
    }

    fun sendGeneratedContentToChat(title: String, generatedBody: String) {
        val followUpPrompt = "I generated this in $title. Please help me refine or expand it:\n\n$generatedBody"
        launchQuickPromptInChat(followUpPrompt)
    }

    // Settings mutations
    fun setDefaultLanguage(language: AppLanguage) {
        viewModelScope.launch { settingsRepository.setDefaultLanguage(language) }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoSpeak(enabled) }
    }

    fun setVoiceProvider(provider: VoiceProvider) {
        viewModelScope.launch { settingsRepository.setVoiceProvider(provider) }
    }

    fun setElevenLabsVoiceId(voiceId: String) {
        viewModelScope.launch { settingsRepository.setElevenLabsVoiceId(voiceId) }
    }

    fun isYouTubeLiveConnected(): Boolean = youTubeRepository.isLiveApiConnected()

    override fun onCleared() {
        super.onCleared()
        voiceCoordinator.release()
    }
}
