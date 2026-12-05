package com.example.integrations.elevenlabs

import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import com.example.model.AudioPlaybackStatus
import com.example.model.ElevenLabsVoicePreset
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path
import java.io.File
import java.util.concurrent.TimeUnit

private const val TAG = "ElevenLabsEngine"

@JsonClass(generateAdapter = true)
data class ElevenLabsVoiceSettings(
    @Json(name = "stability") val stability: Double = 0.5,
    @Json(name = "similarity_boost") val similarityBoost: Double = 0.78
)

@JsonClass(generateAdapter = true)
data class ElevenLabsTtsRequest(
    @Json(name = "text") val text: String,
    @Json(name = "model_id") val modelId: String = "eleven_multilingual_v2",
    @Json(name = "voice_settings") val voiceSettings: ElevenLabsVoiceSettings = ElevenLabsVoiceSettings()
)

@JsonClass(generateAdapter = true)
data class ElevenLabsVoicesResponse(
    @Json(name = "voices") val voices: List<ElevenLabsRemoteVoice> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ElevenLabsRemoteVoice(
    @Json(name = "voice_id") val voiceId: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "category") val category: String? = null
)

interface ElevenLabsApi {
    @Headers("Accept: audio/mpeg", "Content-Type: application/json")
    @POST("v1/text-to-speech/{voice_id}")
    suspend fun synthesizeSpeech(
        @Path("voice_id") voiceId: String,
        @Header("xi-api-key") apiKey: String,
        @Body body: ElevenLabsTtsRequest
    ): Response<ResponseBody>

    @Headers("Accept: application/json")
    @GET("v1/voices")
    suspend fun getVoices(
        @Header("xi-api-key") apiKey: String
    ): Response<ElevenLabsVoicesResponse>
}

object ElevenLabsHindiPresets {
    val presets = listOf(
        ElevenLabsVoicePreset(
            voiceId = "pNInz6obpgDQGcFmaJgB",
            name = "Adam (Hindi Multilingual)",
            description = "Deep clear male voice • eleven_multilingual_v2"
        ),
        ElevenLabsVoicePreset(
            voiceId = "EXAVITQu4vr4xnSDxMaL",
            name = "Sarah (Hindi Multilingual)",
            description = "Warm expressive female voice • eleven_multilingual_v2"
        ),
        ElevenLabsVoicePreset(
            voiceId = "21m00Tcm4TlvDq8ikWAM",
            name = "Rachel (Multilingual)",
            description = "Balanced studio narration • eleven_multilingual_v2"
        )
    )
}

class ElevenLabsVoiceEngine(
    private val customApi: ElevenLabsApi? = null
) {
    private var mediaPlayer: MediaPlayer? = null

    private val _playbackStatus = MutableStateFlow(AudioPlaybackStatus.IDLE)
    val playbackStatus: StateFlow<AudioPlaybackStatus> = _playbackStatus.asStateFlow()

    private val api: ElevenLabsApi by lazy {
        customApi ?: createDefaultApi()
    }

    suspend fun testConnection(apiKey: String): Result<List<ElevenLabsVoicePreset>> =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("ELEVENLABS_API_KEY is not configured in Secrets.")
                )
            }
            try {
                val response = api.getVoices(apiKey.trim())
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("ElevenLabs API error (${response.code()})")
                    )
                }
                val remoteVoices = response.body()?.voices.orEmpty().map {
                    ElevenLabsVoicePreset(
                        voiceId = it.voiceId,
                        name = it.name,
                        description = it.category ?: "ElevenLabs voice"
                    )
                }
                Result.success(remoteVoices)
            } catch (e: Exception) {
                Log.e(TAG, "ElevenLabs connection check failed", e)
                Result.failure(e)
            }
        }

    suspend fun synthesizeAndPlay(
        context: Context,
        text: String,
        apiKey: String,
        voiceId: String,
        onFinished: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (apiKey.isBlank() || voiceId.isBlank()) {
            val msg = "ELEVENLABS_API_KEY is not configured in AI Studio Secrets."
            _playbackStatus.value = AudioPlaybackStatus.ERROR
            onError(msg)
            return
        }

        stop()
        _playbackStatus.value = AudioPlaybackStatus.LOADING

        val audioFile = withContext(Dispatchers.IO) {
            try {
                val response = api.synthesizeSpeech(
                    voiceId = voiceId.trim(),
                    apiKey = apiKey.trim(),
                    body = ElevenLabsTtsRequest(
                        text = text.take(2500),
                        modelId = "eleven_multilingual_v2"
                    )
                )
                if (!response.isSuccessful) {
                    val code = response.code()
                    Log.e(TAG, "ElevenLabs TTS HTTP $code")
                    return@withContext Result.failure<File>(
                        IllegalStateException("ElevenLabs TTS failed (HTTP $code)")
                    )
                }
                val bytes = response.body()?.bytes()
                if (bytes == null || bytes.isEmpty()) {
                    return@withContext Result.failure<File>(
                        IllegalStateException("ElevenLabs returned empty audio.")
                    )
                }
                val outFile = File(context.cacheDir, "mg_elevenlabs_tts.mp3")
                outFile.writeBytes(bytes)
                Result.success(outFile)
            } catch (e: Exception) {
                Log.e(TAG, "ElevenLabs synthesis failed", e)
                Result.failure(e)
            }
        }

        audioFile.fold(
            onSuccess = { file ->
                withContext(Dispatchers.Main) {
                    try {
                        mediaPlayer = MediaPlayer().apply {
                            setDataSource(file.absolutePath)
                            setOnCompletionListener {
                                stop()
                                onFinished()
                            }
                            setOnErrorListener { _, what, _ ->
                                Log.e(TAG, "MediaPlayer error: $what")
                                stop()
                                _playbackStatus.value = AudioPlaybackStatus.ERROR
                                onError("Audio playback error ($what).")
                                true
                            }
                            prepare()
                            start()
                            _playbackStatus.value = AudioPlaybackStatus.PLAYING
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to play ElevenLabs MP3", e)
                        _playbackStatus.value = AudioPlaybackStatus.ERROR
                        onError(e.localizedMessage ?: "Audio playback failed.")
                    }
                }
            },
            onFailure = { err ->
                withContext(Dispatchers.Main) {
                    _playbackStatus.value = AudioPlaybackStatus.ERROR
                    onError(err.localizedMessage ?: "ElevenLabs request failed.")
                }
            }
        )
    }

    fun pause() {
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.pause()
                    _playbackStatus.value = AudioPlaybackStatus.PAUSED
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error pausing ElevenLabs player", e)
        }
    }

    fun resume() {
        try {
            mediaPlayer?.let { player ->
                if (!player.isPlaying && _playbackStatus.value == AudioPlaybackStatus.PAUSED) {
                    player.start()
                    _playbackStatus.value = AudioPlaybackStatus.PLAYING
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error resuming ElevenLabs player", e)
        }
    }

    fun stop() {
        try {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping MediaPlayer", e)
        } finally {
            mediaPlayer = null
            _playbackStatus.value = AudioPlaybackStatus.IDLE
        }
    }

    companion object {
        fun createDefaultApi(baseUrl: String = "https://api.elevenlabs.io/"): ElevenLabsApi {
            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build()
            return Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(ElevenLabsApi::class.java)
        }
    }
}
