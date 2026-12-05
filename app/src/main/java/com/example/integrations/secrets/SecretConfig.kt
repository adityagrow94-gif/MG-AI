package com.example.integrations.secrets

import com.example.BuildConfig

object SecretConfig {
    private const val ELEVENLABS_PLACEHOLDER = "MY_ELEVENLABS_API_KEY"
    private const val YOUTUBE_PLACEHOLDER = "MY_YOUTUBE_DATA_API_KEY"

    fun getElevenLabsApiKey(): String =
        BuildConfig.ELEVENLABS_API_KEY.trim()
            .takeIf { it.isNotBlank() && it != ELEVENLABS_PLACEHOLDER }
            .orEmpty()

    fun getYouTubeDataApiKey(): String =
        BuildConfig.YOUTUBE_DATA_API_KEY.trim()
            .takeIf { it.isNotBlank() && it != YOUTUBE_PLACEHOLDER }
            .orEmpty()

    fun isElevenLabsConfigured(): Boolean = getElevenLabsApiKey().isNotBlank()

    fun isYouTubeApiKeyConfigured(): Boolean = getYouTubeDataApiKey().isNotBlank()

    /**
     * Returns a masked representation suitable for UI status indicators.
     * Never exposes the full secret.
     */
    fun maskSecret(secret: String): String {
        val trimmed = secret.trim()
        if (trimmed.isBlank()) return "Not configured"
        if (trimmed.length <= 6) return "••••••"
        return "••••${trimmed.takeLast(4)}"
    }
}
