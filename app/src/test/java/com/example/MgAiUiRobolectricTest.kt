package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.local.ChatMessageEntity
import com.example.integrations.elevenlabs.ElevenLabsHindiPresets
import com.example.model.ApiStatusOverview
import com.example.model.AppLanguage
import com.example.model.AudioPlaybackStatus
import com.example.model.ChatAudioState
import com.example.model.ServiceConnectionStatus
import com.example.model.ServiceHealthState
import com.example.model.UserSettings
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MgAiTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MgAiUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `api settings page shows all service statuses and triggers connection tests`() {
        var geminiTested = false
        var elevenTested = false
        var ytTested = false

        val status = ApiStatusOverview(
            gemini = ServiceHealthState(
                status = ServiceConnectionStatus.CONNECTED,
                detail = "Firebase AI Logic + App Check active"
            ),
            elevenLabs = ServiceHealthState(
                status = ServiceConnectionStatus.NOT_CONFIGURED,
                detail = "ELEVENLABS_API_KEY not set"
            ),
            youTubeData = ServiceHealthState(
                status = ServiceConnectionStatus.CONNECTED,
                detail = "Connected (••••4321)"
            ),
            youTubeOAuth = ServiceHealthState(
                status = ServiceConnectionStatus.DISABLED,
                detail = "Google OAuth 2.0 was declined"
            )
        )

        composeRule.setContent {
            MgAiTheme {
                SettingsScreen(
                    settings = UserSettings(),
                    apiStatus = status,
                    elevenLabsVoices = ElevenLabsHindiPresets.presets,
                    onSelectLanguage = {},
                    onSetAutoSpeak = {},
                    onSelectVoiceProvider = {},
                    onSelectElevenLabsVoiceId = {},
                    onTestGemini = { geminiTested = true },
                    onTestElevenLabs = { elevenTested = true },
                    onTestYouTube = { ytTested = true },
                    onClearHistory = {}
                )
            }
        }

        composeRule.waitForIdle()
        val list = composeRule.onNodeWithTag("settings_lazy_column")

        list.performScrollToNode(hasTestTag("api_status_gemini"))
        composeRule.onNodeWithTag("api_status_gemini").assertIsDisplayed()
        composeRule.onNodeWithTag("test_gemini_button").performClick()

        list.performScrollToNode(hasTestTag("api_status_elevenlabs"))
        composeRule.onNodeWithTag("api_status_elevenlabs").assertIsDisplayed()
        composeRule.onNodeWithTag("test_elevenlabs_button").performClick()

        list.performScrollToNode(hasTestTag("api_status_youtube"))
        composeRule.onNodeWithTag("api_status_youtube").assertIsDisplayed()
        composeRule.onNodeWithTag("test_youtube_button").performClick()

        list.performScrollToNode(hasTestTag("api_status_youtube_oauth"))
        composeRule.onNodeWithTag("api_status_youtube_oauth").assertIsDisplayed()
        composeRule.waitForIdle()

        assertTrue(geminiTested)
        assertTrue(elevenTested)
        assertTrue(ytTested)
    }

    @Test
    fun `chat screen displays play pause and stop audio controls inside chat`() {
        var pauseClicked = false
        var stopClicked = false

        val sampleMessages = listOf(
            ChatMessageEntity(
                id = "msg_1",
                sessionId = "s_1",
                role = "model",
                content = "नमस्ते! मैं MG AI हूँ।"
            )
        )

        composeRule.setContent {
            MgAiTheme {
                ChatScreen(
                    messages = sampleMessages,
                    chatInput = "",
                    streamingReply = null,
                    isGenerating = false,
                    isListeningMic = false,
                    chatAudioState = ChatAudioState(
                        messageId = "msg_1",
                        status = AudioPlaybackStatus.PLAYING,
                        providerLabel = "ElevenLabs Hindi AI"
                    ),
                    errorMessage = null,
                    defaultLanguage = AppLanguage.HINDI,
                    onInputChange = {},
                    onSend = {},
                    onQuickPrompt = {},
                    onMicClick = {},
                    onVoiceInteractionClick = {},
                    onPlayMessage = { _, _ -> },
                    onPauseAudio = { pauseClicked = true },
                    onResumeAudio = {},
                    onStopAudio = { stopClicked = true },
                    onDismissAudioError = {},
                    onDismissError = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_audio_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Playing • ElevenLabs Hindi AI").assertIsDisplayed()
        composeRule.onNodeWithTag("bubble_pause_msg_1").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("bubble_stop_msg_1").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertTrue(pauseClicked)
        assertTrue(stopClicked)
    }
}
