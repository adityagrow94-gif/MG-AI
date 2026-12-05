package com.example

import com.example.integrations.elevenlabs.ElevenLabsApi
import com.example.integrations.elevenlabs.ElevenLabsTtsRequest
import com.example.integrations.elevenlabs.ElevenLabsVoiceEngine
import com.example.integrations.secrets.SecretConfig
import com.example.integrations.youtube.YouTubeDataApi
import com.example.integrations.youtube.YouTubeDataRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class ApiIntegrationsUnitTest {

    private fun buildMoshi(): Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    @Test
    fun `maskSecret never exposes full api key`() {
        assertEquals("Not configured", SecretConfig.maskSecret(""))
        assertEquals("••••••", SecretConfig.maskSecret("abc"))
        val secret = "sk_test_super_secret_987654321"
        val masked = SecretConfig.maskSecret(secret)
        assertEquals("••••4321", masked)
        assertFalse(masked.contains("super_secret"))
    }

    @Test
    fun `youtube url and id extraction handles watch shorts and search queries`() {
        assertEquals(
            "dQw4w9WgXcQ",
            YouTubeDataRepository.extractYouTubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            YouTubeDataRepository.extractYouTubeVideoId("https://youtu.be/dQw4w9WgXcQ")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            YouTubeDataRepository.extractYouTubeVideoId("https://youtube.com/shorts/dQw4w9WgXcQ")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            YouTubeDataRepository.extractYouTubeVideoId("dQw4w9WgXcQ")
        )
        assertNull(YouTubeDataRepository.extractYouTubeVideoId("hindi ai tools tutorial"))
    }

    @Test
    fun `youtube repository fails fast when api key is missing`() = runTest {
        val repo = YouTubeDataRepository(apiKeyProvider = { "" })
        val testRes = repo.testConnection()
        assertTrue(testRes.isFailure)
        val searchRes = repo.searchOrInspect("AI news")
        assertTrue(searchRes.isFailure)
    }

    @Test
    fun `youtube repository searches videos and parses video statistics`() = runTest {
        val capturedPaths = mutableListOf<String>()
        val interceptor = Interceptor { chain ->
            val req = chain.request()
            capturedPaths += req.url.toString()
            val bodyJson = when {
                req.url.encodedPath.endsWith("v3/search") -> """
                    {
                      "items": [
                        {
                          "id": { "videoId": "abc12345678" },
                          "snippet": {
                            "title": "Hindi AI Guide",
                            "channelTitle": "MG Creator",
                            "publishedAt": "2026-12-01T10:00:00Z",
                            "description": "Step by step AI guide"
                          }
                        }
                      ]
                    }
                """.trimIndent()
                req.url.encodedPath.endsWith("v3/videos") -> """
                    {
                      "items": [
                        {
                          "id": "abc12345678",
                          "snippet": {
                            "title": "Hindi AI Guide",
                            "channelTitle": "MG Creator",
                            "publishedAt": "2026-12-01T10:00:00Z",
                            "description": "Step by step AI guide"
                          },
                          "statistics": {
                            "viewCount": "15200",
                            "likeCount": "940",
                            "commentCount": "85"
                          },
                          "contentDetails": {
                            "duration": "PT8M12S"
                          }
                        }
                      ]
                    }
                """.trimIndent()
                else -> "{}"
            }
            Response.Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(bodyJson.toResponseBody("application/json".toMediaType()))
                .build()
        }

        val client = OkHttpClient.Builder().addInterceptor(interceptor).build()
        val api = Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/youtube/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(buildMoshi()))
            .build()
            .create(YouTubeDataApi::class.java)

        val repo = YouTubeDataRepository(
            customApi = api,
            apiKeyProvider = { "yt_test_key_1234" }
        )

        val result = repo.searchOrInspect("Hindi AI Guide")
        assertTrue(result.isSuccess)
        val videos = result.getOrThrow()
        assertEquals(1, videos.size)
        assertEquals("abc12345678", videos.first().videoId)
        assertEquals("15200", videos.first().viewCount)
        assertEquals("940", videos.first().likeCount)
        assertEquals("PT8M12S", videos.first().duration)
        assertTrue(capturedPaths.any { it.contains("key=yt_test_key_1234") })
    }

    @Test
    fun `youtube repository surfaces HTTP error cleanly`() = runTest {
        val interceptor = Interceptor { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(403)
                .message("Forbidden")
                .body("""{"error":{"code":403}}""".toResponseBody("application/json".toMediaType()))
                .build()
        }
        val api = Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/youtube/")
            .client(OkHttpClient.Builder().addInterceptor(interceptor).build())
            .addConverterFactory(MoshiConverterFactory.create(buildMoshi()))
            .build()
            .create(YouTubeDataApi::class.java)

        val repo = YouTubeDataRepository(customApi = api, apiKeyProvider = { "bad_key" })
        val result = repo.testConnection()
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("403") == true)
    }

    @Test
    fun `elevenlabs engine validates missing api key and parses voices response`() = runTest {
        var capturedHeaderKey: String? = null
        val interceptor = Interceptor { chain ->
            val req = chain.request()
            capturedHeaderKey = req.header("xi-api-key")
            val json = """
                {
                  "voices": [
                    { "voice_id": "v_hindi_1", "name": "Aarav", "category": "multilingual" }
                  ]
                }
            """.trimIndent()
            Response.Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(json.toResponseBody("application/json".toMediaType()))
                .build()
        }
        val api = Retrofit.Builder()
            .baseUrl("https://api.elevenlabs.io/")
            .client(OkHttpClient.Builder().addInterceptor(interceptor).build())
            .addConverterFactory(MoshiConverterFactory.create(buildMoshi()))
            .build()
            .create(ElevenLabsApi::class.java)

        val engine = ElevenLabsVoiceEngine(customApi = api)
        assertTrue(engine.testConnection("").isFailure)

        val res = engine.testConnection("el_test_key_9999")
        assertTrue(res.isSuccess)
        assertEquals("el_test_key_9999", capturedHeaderKey)
        assertEquals("Aarav", res.getOrThrow().first().name)
    }

    @Test
    fun `elevenlabs tts sends multilingual v2 model for hindi input`() = runTest {
        var capturedBody = ""
        val interceptor = Interceptor { chain ->
            val req = chain.request()
            val buffer = Buffer()
            req.body?.writeTo(buffer)
            capturedBody = buffer.readUtf8()
            Response.Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(byteArrayOf(1, 2, 3).toResponseBody("audio/mpeg".toMediaType()))
                .build()
        }
        val api = Retrofit.Builder()
            .baseUrl("https://api.elevenlabs.io/")
            .client(OkHttpClient.Builder().addInterceptor(interceptor).build())
            .addConverterFactory(MoshiConverterFactory.create(buildMoshi()))
            .build()
            .create(ElevenLabsApi::class.java)

        val resp = api.synthesizeSpeech(
            voiceId = "pNInz6obpgDQGcFmaJgB",
            apiKey = "el_key_abc",
            body = ElevenLabsTtsRequest(
                text = "नमस्ते, मैं MG AI हूँ।",
                modelId = "eleven_multilingual_v2"
            )
        )
        assertTrue(resp.isSuccessful)
        assertTrue(capturedBody.contains("eleven_multilingual_v2"))
        assertTrue(capturedBody.contains("नमस्ते"))
    }
}
