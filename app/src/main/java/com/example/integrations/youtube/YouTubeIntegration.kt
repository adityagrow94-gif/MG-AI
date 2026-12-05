package com.example.integrations.youtube

import android.util.Log
import com.example.integrations.secrets.SecretConfig
import com.example.model.YouTubeSearchVideoResult
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

private const val TAG = "YouTubeIntegration"
private const val DATA_API_BASE_URL = "https://www.googleapis.com/youtube/"

@JsonClass(generateAdapter = true)
data class YtSearchResponse(
    @Json(name = "items") val items: List<YtSearchItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class YtSearchItem(
    @Json(name = "id") val id: YtVideoId? = null,
    @Json(name = "snippet") val snippet: YtSnippet? = null
)

@JsonClass(generateAdapter = true)
data class YtVideoId(
    @Json(name = "videoId") val videoId: String? = null
)

@JsonClass(generateAdapter = true)
data class YtSnippet(
    @Json(name = "title") val title: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "channelTitle") val channelTitle: String? = null,
    @Json(name = "publishedAt") val publishedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class YtVideosResponse(
    @Json(name = "items") val items: List<YtVideoDetailItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class YtVideoDetailItem(
    @Json(name = "id") val id: String? = null,
    @Json(name = "snippet") val snippet: YtSnippet? = null,
    @Json(name = "statistics") val statistics: YtStatistics? = null,
    @Json(name = "contentDetails") val contentDetails: YtContentDetails? = null
)

@JsonClass(generateAdapter = true)
data class YtStatistics(
    @Json(name = "viewCount") val viewCount: String? = null,
    @Json(name = "likeCount") val likeCount: String? = null,
    @Json(name = "commentCount") val commentCount: String? = null
)

@JsonClass(generateAdapter = true)
data class YtContentDetails(
    @Json(name = "duration") val duration: String? = null
)

interface YouTubeDataApi {
    @GET("v3/search")
    suspend fun searchVideos(
        @Query("part") part: String = "snippet",
        @Query("type") type: String = "video",
        @Query("maxResults") maxResults: Int = 5,
        @Query("q") query: String,
        @Query("key") apiKey: String
    ): Response<YtSearchResponse>

    @GET("v3/videos")
    suspend fun getVideoDetails(
        @Query("part") part: String = "snippet,statistics,contentDetails",
        @Query("id") videoIds: String,
        @Query("key") apiKey: String
    ): Response<YtVideosResponse>
}

class YouTubeDataRepository(
    private val customApi: YouTubeDataApi? = null,
    private val apiKeyProvider: () -> String = { SecretConfig.getYouTubeDataApiKey() }
) {
    private val api: YouTubeDataApi by lazy {
        customApi ?: createDefaultApi()
    }

    fun isLiveApiConnected(): Boolean = apiKeyProvider().isNotBlank()

    suspend fun testConnection(): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = apiKeyProvider()
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("YOUTUBE_DATA_API_KEY is not configured in Secrets.")
            )
        }
        try {
            val response = api.searchVideos(
                maxResults = 1,
                query = "technology",
                apiKey = apiKey
            )
            if (!response.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException("YouTube Data API error (${response.code()})")
                )
            }
            val count = response.body()?.items?.size ?: 0
            Result.success("YouTube Data API v3 connected ($count sample result returned)")
        } catch (e: Exception) {
            Log.e(TAG, "YouTube Data API test failed", e)
            Result.failure(e)
        }
    }

    suspend fun searchOrInspect(
        queryOrUrl: String
    ): Result<List<YouTubeSearchVideoResult>> = withContext(Dispatchers.IO) {
        val apiKey = apiKeyProvider()
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("YOUTUBE_DATA_API_KEY is not configured in Secrets.")
            )
        }

        try {
            val extractedVideoId = extractYouTubeVideoId(queryOrUrl)
            if (extractedVideoId != null) {
                val resp = api.getVideoDetails(
                    videoIds = extractedVideoId,
                    apiKey = apiKey
                )
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("YouTube videos API error (${resp.code()})")
                    )
                }
                return@withContext Result.success(
                    resp.body()?.items.orEmpty().map(::mapDetailItem)
                )
            }

            val searchResp = api.searchVideos(
                query = queryOrUrl.trim(),
                apiKey = apiKey
            )
            if (!searchResp.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException("YouTube search API error (${searchResp.code()})")
                )
            }
            val searchItems = searchResp.body()?.items.orEmpty()
            val ids = searchItems.mapNotNull { it.id?.videoId }.joinToString(",")
            if (ids.isBlank()) {
                return@withContext Result.success(emptyList())
            }
            val detailsResp = api.getVideoDetails(
                videoIds = ids,
                apiKey = apiKey
            )
            val results = if (detailsResp.isSuccessful) {
                detailsResp.body()?.items.orEmpty().map(::mapDetailItem)
            } else {
                searchItems.map { item ->
                    YouTubeSearchVideoResult(
                        videoId = item.id?.videoId.orEmpty(),
                        title = item.snippet?.title.orEmpty(),
                        channelTitle = item.snippet?.channelTitle.orEmpty(),
                        publishedAt = item.snippet?.publishedAt.orEmpty(),
                        description = item.snippet?.description.orEmpty()
                    )
                }
            }
            Result.success(results)
        } catch (e: Exception) {
            Log.e(TAG, "YouTube Data API lookup failed", e)
            Result.failure(e)
        }
    }

    private fun mapDetailItem(item: YtVideoDetailItem): YouTubeSearchVideoResult =
        YouTubeSearchVideoResult(
            videoId = item.id.orEmpty(),
            title = item.snippet?.title.orEmpty(),
            channelTitle = item.snippet?.channelTitle.orEmpty(),
            publishedAt = item.snippet?.publishedAt.orEmpty(),
            description = item.snippet?.description.orEmpty(),
            viewCount = item.statistics?.viewCount,
            likeCount = item.statistics?.likeCount,
            commentCount = item.statistics?.commentCount,
            duration = item.contentDetails?.duration
        )

    companion object {
        fun extractYouTubeVideoId(input: String): String? {
            val trimmed = input.trim()
            if (trimmed.matches(Regex("^[A-Za-z0-9_-]{11}$"))) {
                return trimmed
            }
            val watchRegex = Regex("(?:v=|youtu\\.be/|shorts/)([A-Za-z0-9_-]{11})")
            return watchRegex.find(trimmed)?.groupValues?.getOrNull(1)
        }

        fun createDefaultApi(baseUrl: String = DATA_API_BASE_URL): YouTubeDataApi {
            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build()
            return Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(YouTubeDataApi::class.java)
        }
    }
}
