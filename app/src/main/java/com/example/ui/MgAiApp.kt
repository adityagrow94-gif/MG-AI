package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.MgDestination
import com.example.ui.components.MgSidebarContent
import com.example.ui.components.MgTopBar
import com.example.ui.components.VoiceInteractionOverlay
import com.example.ui.screens.AiToolsScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.YouTubeStudioScreen
import com.example.ui.theme.LocalMgGlow
import com.example.viewmodel.MgAiViewModel
import kotlinx.coroutines.launch

private enum class PendingAudioAction {
    NONE,
    MIC_DICTATION,
    VOICE_OVERLAY
}

@Composable
fun MgAiApp(
    viewModel: MgAiViewModel = viewModel()
) {
    val context = LocalContext.current
    val glow = LocalMgGlow.current
    val scope = rememberCoroutineScope()

    val currentDestination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val activeSessionId by viewModel.activeSessionId.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val chatInput by viewModel.chatInput.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val isChatGenerating by viewModel.isChatGenerating.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val chatAudioState by viewModel.chatAudioState.collectAsStateWithLifecycle()

    val apiStatus by viewModel.apiStatus.collectAsStateWithLifecycle()
    val elevenLabsVoices by viewModel.availableElevenLabsVoices.collectAsStateWithLifecycle()

    val isListening by viewModel.voiceCoordinator.isListening.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.voiceCoordinator.partialTranscript.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceInteractionState.collectAsStateWithLifecycle()
    val isVoiceOverlayVisible by viewModel.isVoiceOverlayVisible.collectAsStateWithLifecycle()
    val voiceLastReply by viewModel.voiceLastReply.collectAsStateWithLifecycle()
    val voiceOverlayError by viewModel.voiceOverlayError.collectAsStateWithLifecycle()

    val selectedYouTubeTool by viewModel.selectedYouTubeTool.collectAsStateWithLifecycle()
    val youTubeTaskState by viewModel.youTubeTaskState.collectAsStateWithLifecycle()
    val youTubeLiveResults by viewModel.youTubeLiveResults.collectAsStateWithLifecycle()
    val youTubeLookupNotice by viewModel.youTubeLookupNotice.collectAsStateWithLifecycle()

    val selectedAiTool by viewModel.selectedAiTool.collectAsStateWithLifecycle()
    val aiToolTaskState by viewModel.aiToolTaskState.collectAsStateWithLifecycle()

    var pendingAudioAction by remember { mutableStateOf(PendingAudioAction.NONE) }
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            when (pendingAudioAction) {
                PendingAudioAction.MIC_DICTATION -> viewModel.startMicDictationIntoChat()
                PendingAudioAction.VOICE_OVERLAY -> {
                    viewModel.openVoiceInteractionOverlay()
                    viewModel.toggleVoiceInteractionCapture()
                }
                PendingAudioAction.NONE -> Unit
            }
        } else {
            Toast.makeText(
                context,
                "Microphone permission is needed for voice input.",
                Toast.LENGTH_SHORT
            ).show()
        }
        pendingAudioAction = PendingAudioAction.NONE
    }

    fun requestMicDictation() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            if (isListening) {
                viewModel.voiceCoordinator.stopListening()
            } else {
                viewModel.startMicDictationIntoChat()
            }
        } else {
            pendingAudioAction = PendingAudioAction.MIC_DICTATION
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun requestVoiceInteractionOverlay() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.openVoiceInteractionOverlay()
        } else {
            pendingAudioAction = PendingAudioAction.VOICE_OVERLAY
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    BackHandler(enabled = drawerState.isOpen || currentDestination != MgDestination.DASHBOARD) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else if (currentDestination != MgDestination.DASHBOARD) {
            viewModel.navigateTo(MgDestination.DASHBOARD)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.material3.MaterialTheme.colorScheme.background)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glow.royalIndigo.copy(alpha = 0.16f),
                            glow.neonPurple.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, 0f),
                        radius = size.maxDimension * 0.65f
                    ),
                    center = Offset(size.width * 0.5f, 0f),
                    radius = size.maxDimension * 0.65f
                )
            }
    ) {
        val isExpandedScreen = maxWidth >= 840.dp

        val mainContent: @Composable (showMenuButton: Boolean) -> Unit = { showMenuButton ->
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    MgTopBar(
                        title = currentDestination.label,
                        currentLanguage = settings.defaultLanguage,
                        showMenuButton = showMenuButton,
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onVoiceInteractionClick = { requestVoiceInteractionOverlay() }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentDestination) {
                        MgDestination.DASHBOARD -> {
                            DashboardScreen(
                                settings = settings,
                                sessions = sessions,
                                onSelectLanguage = viewModel::setDefaultLanguage,
                                onOpenChat = { viewModel.navigateTo(MgDestination.CHAT) },
                                onLaunchQuickPrompt = viewModel::launchQuickPromptInChat,
                                onOpenVoiceMode = { requestVoiceInteractionOverlay() },
                                onNavigate = viewModel::navigateTo,
                                onSelectSession = viewModel::openChatSession
                            )
                        }

                        MgDestination.CHAT -> {
                            ChatScreen(
                                messages = messages,
                                chatInput = chatInput,
                                streamingReply = streamingReply,
                                isGenerating = isChatGenerating,
                                isListeningMic = isListening && !isVoiceOverlayVisible,
                                chatAudioState = chatAudioState,
                                errorMessage = chatError,
                                defaultLanguage = settings.defaultLanguage,
                                onInputChange = viewModel::updateChatInput,
                                onSend = { viewModel.sendChatMessage() },
                                onQuickPrompt = { prompt -> viewModel.sendChatMessage(prompt) },
                                onMicClick = { requestMicDictation() },
                                onVoiceInteractionClick = { requestVoiceInteractionOverlay() },
                                onPlayMessage = viewModel::playChatMessage,
                                onPauseAudio = viewModel::pauseAudioPlayback,
                                onResumeAudio = viewModel::resumeAudioPlayback,
                                onStopAudio = viewModel::stopAudioPlayback,
                                onDismissAudioError = viewModel::dismissAudioError,
                                onDismissError = viewModel::dismissChatError
                            )
                        }

                        MgDestination.YOUTUBE_STUDIO -> {
                            YouTubeStudioScreen(
                                selectedTool = selectedYouTubeTool,
                                taskState = youTubeTaskState,
                                liveResults = youTubeLiveResults,
                                lookupNotice = youTubeLookupNotice,
                                isYouTubeConnected = viewModel.isYouTubeLiveConnected(),
                                onSelectTool = viewModel::selectYouTubeTool,
                                onGenerate = viewModel::runYouTubeTool,
                                onOpenSettings = { viewModel.navigateTo(MgDestination.SETTINGS) },
                                onSpeak = viewModel::speakMessage,
                                onContinueInChat = viewModel::sendGeneratedContentToChat
                            )
                        }

                        MgDestination.AI_TOOLS -> {
                            AiToolsScreen(
                                selectedTool = selectedAiTool,
                                taskState = aiToolTaskState,
                                onSelectTool = viewModel::selectAiTool,
                                onRunTool = viewModel::runAiTool,
                                onSpeak = viewModel::speakMessage,
                                onContinueInChat = viewModel::sendGeneratedContentToChat
                            )
                        }

                        MgDestination.SETTINGS -> {
                            SettingsScreen(
                                settings = settings,
                                apiStatus = apiStatus,
                                elevenLabsVoices = elevenLabsVoices,
                                onSelectLanguage = viewModel::setDefaultLanguage,
                                onSetAutoSpeak = viewModel::setAutoSpeak,
                                onSelectVoiceProvider = viewModel::setVoiceProvider,
                                onSelectElevenLabsVoiceId = viewModel::setElevenLabsVoiceId,
                                onTestGemini = viewModel::testGeminiConnection,
                                onTestElevenLabs = viewModel::testElevenLabsConnection,
                                onTestYouTube = viewModel::testYouTubeDataConnection,
                                onClearHistory = viewModel::clearAllChatHistory
                            )
                        }
                    }
                }
            }
        }

        if (isExpandedScreen) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(
                        drawerContainerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
                        modifier = Modifier.width(300.dp)
                    ) {
                        MgSidebarContent(
                            currentDestination = currentDestination,
                            currentLanguage = settings.defaultLanguage,
                            sessions = sessions,
                            activeSessionId = activeSessionId,
                            onNavigate = viewModel::navigateTo,
                            onNewChat = viewModel::startNewChat,
                            onSelectSession = viewModel::openChatSession,
                            onDeleteSession = viewModel::deleteChatSession
                        )
                    }
                }
            ) {
                mainContent(false)
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
                        modifier = Modifier.width(304.dp)
                    ) {
                        MgSidebarContent(
                            currentDestination = currentDestination,
                            currentLanguage = settings.defaultLanguage,
                            sessions = sessions,
                            activeSessionId = activeSessionId,
                            onNavigate = { dest ->
                                viewModel.navigateTo(dest)
                                scope.launch { drawerState.close() }
                            },
                            onNewChat = {
                                viewModel.startNewChat()
                                scope.launch { drawerState.close() }
                            },
                            onSelectSession = { sessionId ->
                                viewModel.openChatSession(sessionId)
                                scope.launch { drawerState.close() }
                            },
                            onDeleteSession = viewModel::deleteChatSession
                        )
                    }
                }
            ) {
                mainContent(true)
            }
        }
    }

    if (isVoiceOverlayVisible) {
        VoiceInteractionOverlay(
            voiceState = voiceState,
            partialTranscript = partialTranscript,
            lastReply = voiceLastReply,
            errorMessage = voiceOverlayError,
            defaultLanguage = settings.defaultLanguage,
            onOrbClick = {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    viewModel.toggleVoiceInteractionCapture()
                } else {
                    pendingAudioAction = PendingAudioAction.VOICE_OVERLAY
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            onClose = viewModel::closeVoiceInteractionOverlay
        )
    }
}
