package com.example.model

enum class AppLanguage(
    val code: String,
    val displayName: String,
    val nativeLabel: String,
    val speechLocaleTag: String
) {
    HINDI(
        code = "hi",
        displayName = "Hindi",
        nativeLabel = "हिन्दी (Default)",
        speechLocaleTag = "hi-IN"
    ),
    HINGLISH(
        code = "hinglish",
        displayName = "Hinglish",
        nativeLabel = "Hinglish (Roman Hindi)",
        speechLocaleTag = "hi-IN"
    ),
    ENGLISH(
        code = "en",
        displayName = "English",
        nativeLabel = "English",
        speechLocaleTag = "en-IN"
    )
}

enum class MgDestination(val route: String, val label: String) {
    DASHBOARD("dashboard", "Dashboard"),
    CHAT("chat", "MG AI Chat"),
    YOUTUBE_STUDIO("youtube_studio", "YouTube Studio"),
    AI_TOOLS("ai_tools", "AI Tools"),
    SETTINGS("settings", "API & Settings")
}

enum class YouTubeToolType(
    val title: String,
    val subtitle: String,
    val inputLabel: String,
    val inputHint: String
) {
    VIDEO_IDEAS(
        title = "Video Ideas",
        subtitle = "High-retention concepts & hooks",
        inputLabel = "Channel Niche or Topic",
        inputHint = "e.g., AI tools for Indian students, Tech reviews..."
    ),
    SCRIPT_WRITER(
        title = "Script Writer",
        subtitle = "Full hook-to-outro script",
        inputLabel = "Video Topic & Target Duration",
        inputHint = "e.g., 8 min video on How to grow a faceless YouTube channel"
    ),
    TITLE_DESCRIPTION(
        title = "Title & SEO",
        subtitle = "CTR titles, description & tags",
        inputLabel = "Video Summary or Draft Title",
        inputHint = "e.g., Best budget camera phone under 20000 in 2026"
    ),
    VIDEO_THUMBNAIL_PROMPTS(
        title = "Video & Thumb Prompts",
        subtitle = "AI video + high-CTR thumbnail prompts",
        inputLabel = "Scene or Concept",
        inputHint = "e.g., Cinematic neon AI studio setup, shocked creator reaction"
    ),
    CONTENT_ANALYZER(
        title = "Search & Analyze",
        subtitle = "Search YouTube videos, details & AI strategy",
        inputLabel = "Search Query, Video ID, or YouTube URL",
        inputHint = "e.g., AI automation workflow OR https://youtube.com/watch?v=..."
    )
}

enum class AiToolType(
    val title: String,
    val subtitle: String,
    val inputLabel: String,
    val inputHint: String
) {
    STEP_BY_STEP_GUIDE(
        title = "Step-by-Step Guide",
        subtitle = "Clear actionable blueprint for any goal",
        inputLabel = "What do you want to accomplish?",
        inputHint = "e.g., Podcast channel launch kaise karein step by step"
    ),
    PROMPT_ARCHITECT(
        title = "Prompt Architect",
        subtitle = "Turn rough ideas into pro AI prompts",
        inputLabel = "Your Idea & Target AI (Video / Image / Code)",
        inputHint = "e.g., Cinematic reel intro for tech channel in cyberpunk style"
    ),
    LANGUAGE_REWRITER(
        title = "Hindi / Hinglish / EN",
        subtitle = "Translate & polish tone effortlessly",
        inputLabel = "Text to Translate or Rewrite",
        inputHint = "Paste text in Hindi, Hinglish, or English..."
    )
}

enum class VoiceProvider(val label: String, val subtitle: String) {
    ELEVENLABS(
        label = "ElevenLabs Hindi & Multilingual AI",
        subtitle = "Studio voice via ELEVENLABS_API_KEY secret (Play/Pause/Stop)"
    ),
    ANDROID_TTS(
        label = "Device Neural TTS",
        subtitle = "On-device Hindi & English speech fallback"
    )
}

data class ElevenLabsVoicePreset(
    val voiceId: String,
    val name: String,
    val description: String
)

enum class AudioPlaybackStatus {
    IDLE,
    LOADING,
    PLAYING,
    PAUSED,
    ERROR
}

data class ChatAudioState(
    val messageId: String? = null,
    val status: AudioPlaybackStatus = AudioPlaybackStatus.IDLE,
    val providerLabel: String = "",
    val errorMessage: String? = null
)

enum class VoiceInteractionState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING
}

enum class ServiceConnectionStatus {
    UNKNOWN,
    CHECKING,
    CONNECTED,
    NOT_CONFIGURED,
    DISABLED,
    ERROR
}

data class ServiceHealthState(
    val status: ServiceConnectionStatus = ServiceConnectionStatus.UNKNOWN,
    val detail: String = "",
    val latencyMs: Long? = null
)

data class ApiStatusOverview(
    val gemini: ServiceHealthState = ServiceHealthState(
        status = ServiceConnectionStatus.CONNECTED,
        detail = "Firebase AI Logic + App Check active (no client API key exposed)"
    ),
    val elevenLabs: ServiceHealthState = ServiceHealthState(),
    val youTubeData: ServiceHealthState = ServiceHealthState(),
    val youTubeOAuth: ServiceHealthState = ServiceHealthState(
        status = ServiceConnectionStatus.DISABLED,
        detail = "Google OAuth 2.0 was declined; channel management & upload stay disabled"
    )
)

data class UserSettings(
    val defaultLanguage: AppLanguage = AppLanguage.HINDI,
    val autoSpeakReplies: Boolean = false,
    val voiceProvider: VoiceProvider = VoiceProvider.ELEVENLABS,
    val elevenLabsVoiceId: String = "pNInz6obpgDQGcFmaJgB" // Adam - Multilingual v2 (supports Hindi)
)

data class YouTubeSearchVideoResult(
    val videoId: String,
    val title: String,
    val channelTitle: String,
    val publishedAt: String,
    val description: String,
    val viewCount: String? = null,
    val likeCount: String? = null,
    val commentCount: String? = null,
    val duration: String? = null
)

data class YouTubeIdeaItem(
    val title: String,
    val hook: String,
    val format: String,
    val thumbnailIdea: String,
    val whyItWorks: String
)

data class YouTubeIdeasStructuredResult(
    val nicheSummary: String,
    val ideas: List<YouTubeIdeaItem>
)

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data object Loading : AiTaskState
    data class Streaming(val text: String) : AiTaskState
    data class Success(val text: String, val structuredIdeas: YouTubeIdeasStructuredResult? = null) : AiTaskState
    data class Error(val message: String) : AiTaskState
}
