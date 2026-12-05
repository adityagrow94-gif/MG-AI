package com.example.ai

import android.util.Log
import com.example.data.local.ChatMessageEntity
import com.example.model.AiToolType
import com.example.model.AppLanguage
import com.example.model.ServiceConnectionStatus
import com.example.model.ServiceHealthState
import com.example.model.YouTubeIdeaItem
import com.example.model.YouTubeIdeasStructuredResult
import com.example.model.YouTubeSearchVideoResult
import com.example.model.YouTubeToolType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "MgAiEngine"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class MgAiEngine {

    private fun buildSystemInstruction(defaultLanguage: AppLanguage): Content = content("system") {
        text(
            """
            You are MG AI, an intelligent, charismatic, and highly capable personal AI assistant & YouTube Creator strategist.
            
            LANGUAGE & SCRIPT RULES (CRITICAL):
            1. The user's configured default language is ${defaultLanguage.displayName} (overall app default is Hindi).
            2. You natively understand Hindi (Devanagari script), Hinglish (Hindi written in Latin/Roman script, e.g. "bhai ek video idea do"), and English.
            3. ALWAYS reply in the EXACT SAME language and script as the user's latest message:
               - If the user writes in Hindi (Devanagari), reply in clear, natural Hindi (Devanagari).
               - If the user writes in Hinglish (Roman Hindi mix), reply in natural, engaging Hinglish.
               - If the user writes in English, reply in crisp, natural English.
               - If the user explicitly asks you to switch or output in a specific language, honor that immediately.
               - When generating standalone tool outputs where the user input is a short topic without clear script cues, use ${defaultLanguage.displayName}.
            
            ASSISTANT BEHAVIOR:
            - Be sharp, practical, warm, and genuinely helpful—like a smart personal assistant and creative co-pilot.
            - Remember and reference earlier turns in the conversation history seamlessly.
            - When giving instructions, workflows, or tutorials, provide clear numbered step-by-step instructions.
            - Keep formatting clean with headings, bullet points, or numbered steps so it is easy to scan on mobile.
            """.trimIndent()
        )
    }

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        defaultLanguage: AppLanguage
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = buildSystemInstruction(defaultLanguage)
    )

    private fun createIdeasStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        defaultLanguage: AppLanguage
    ): GenerativeModel {
        val ideasSchema = Schema.obj(
            properties = mapOf(
                "nicheSummary" to Schema.string(description = "Brief strategy insight in the user's language"),
                "ideas" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string(description = "Catchy high-CTR YouTube title"),
                            "hook" to Schema.string(description = "Opening 5-second hook line"),
                            "format" to Schema.string(description = "Video format e.g. Deep Dive, Listicle, Short, Case Study"),
                            "thumbnailIdea" to Schema.string(description = "Visual thumbnail concept and 2-3 word text overlay"),
                            "whyItWorks" to Schema.string(description = "Audience psychology & retention reason")
                        )
                    ),
                    description = "4 distinct high-potential YouTube video ideas"
                )
            )
        )
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = ideasSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = buildSystemInstruction(defaultLanguage)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun testGeminiConnection(): ServiceHealthState {
        val startMs = System.currentTimeMillis()
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, AppLanguage.ENGLISH)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, AppLanguage.ENGLISH)
        return try {
            val response = runWithFallback(primary, fallback) { model ->
                model.generateContent("Reply with OK.")
            }
            val elapsed = System.currentTimeMillis() - startMs
            val reply = response.text.orEmpty().trim()
            if (reply.isNotBlank()) {
                ServiceHealthState(
                    status = ServiceConnectionStatus.CONNECTED,
                    detail = "Firebase AI Logic + App Check active (Server-side managed, zero client key)",
                    latencyMs = elapsed
                )
            } else {
                ServiceHealthState(
                    status = ServiceConnectionStatus.ERROR,
                    detail = "Gemini returned an empty health check response."
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini connection check failed", e)
            ServiceHealthState(
                status = ServiceConnectionStatus.ERROR,
                detail = e.localizedMessage ?: "Gemini connection failed."
            )
        }
    }

    fun streamChatReply(
        historyMessages: List<ChatMessageEntity>,
        userMessage: String,
        defaultLanguage: AppLanguage
    ): Flow<String> = flow {
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, defaultLanguage)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, defaultLanguage)

        val geminiHistory = historyMessages.map { msg ->
            content(if (msg.role == "user") "user" else "model") {
                text(msg.content)
            }
        }

        var emittedAny = false
        val fullText = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = geminiHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emittedAny = true
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (!emittedAny && fullText.isNotBlank()) {
            emit(fullText)
        } else if (fullText.isBlank()) {
            throw IllegalStateException("MG AI returned an empty response. Please try again.")
        }
    }

    suspend fun generateStructuredYouTubeIdeas(
        topicInput: String,
        audienceInput: String,
        defaultLanguage: AppLanguage
    ): YouTubeIdeasStructuredResult {
        val primary = createIdeasStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, defaultLanguage)
        val fallback = createIdeasStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, defaultLanguage)

        val prompt = """
            Generate 4 high-CTR YouTube video ideas for:
            Topic / Niche: $topicInput
            Target Audience / Format Note: ${audienceInput.ifBlank { "General Hindi/Hinglish/English creators" }}
            Reply in the same language/script as the Topic input (default to ${defaultLanguage.displayName} if neutral).
        """.trimIndent()

        val jsonString = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Model returned empty structured response.")
        }

        val root = JSONObject(jsonString)
        val summary = root.optString("nicheSummary")
        val arr = root.getJSONArray("ideas")
        val items = (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            YouTubeIdeaItem(
                title = obj.optString("title"),
                hook = obj.optString("hook"),
                format = obj.optString("format"),
                thumbnailIdea = obj.optString("thumbnailIdea"),
                whyItWorks = obj.optString("whyItWorks")
            )
        }
        return YouTubeIdeasStructuredResult(nicheSummary = summary, ideas = items)
    }

    fun streamYouTubeTool(
        toolType: YouTubeToolType,
        primaryInput: String,
        secondaryInput: String,
        liveSearchResults: List<YouTubeSearchVideoResult>,
        defaultLanguage: AppLanguage
    ): Flow<String> = flow {
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, defaultLanguage)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, defaultLanguage)

        val prompt = buildYouTubeToolPrompt(toolType, primaryInput, secondaryInput, liveSearchResults, defaultLanguage)

        val fullText = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (fullText.isBlank()) {
            throw IllegalStateException("Empty response from Gemini.")
        }
    }

    fun streamAiTool(
        toolType: AiToolType,
        primaryInput: String,
        secondaryInput: String,
        defaultLanguage: AppLanguage
    ): Flow<String> = flow {
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, defaultLanguage)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, defaultLanguage)

        val prompt = when (toolType) {
            AiToolType.STEP_BY_STEP_GUIDE -> """
                Create a crystal-clear, numbered step-by-step action plan for:
                Goal: $primaryInput
                Context / Level: ${secondaryInput.ifBlank { "Practical & beginner-friendly to pro" }}
                Include prerequisites, numbered steps with clear actions, common mistakes to avoid, and next milestone.
                Match the language/script of the Goal (default ${defaultLanguage.displayName}).
            """.trimIndent()

            AiToolType.PROMPT_ARCHITECT -> """
                Act as an elite Prompt Engineer. Transform the user's rough idea into:
                1. Master AI Prompt (detailed, structured, production-ready)
                2. Short / Fast Prompt Variant
                3. Camera / Style / Negative Constraints (if applicable for video/image)
                4. Quick tips to iterate.
                Rough Idea: $primaryInput
                Target Model / Platform: ${secondaryInput.ifBlank { "AI Video / Image / LLM" }}
                Keep prompts crystal clear and match language context (default ${defaultLanguage.displayName}).
            """.trimIndent()

            AiToolType.LANGUAGE_REWRITER -> """
                Translate & rewrite the following text smoothly:
                Input Text: $primaryInput
                Target Language / Tone: ${secondaryInput.ifBlank { "Provide Hindi, Hinglish, and polished English versions" }}
                Preserve meaning, emotion, and natural phrasing.
            """.trimIndent()
        }

        val fullText = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (fullText.isBlank()) {
            throw IllegalStateException("Empty response from Gemini.")
        }
    }

    private fun buildYouTubeToolPrompt(
        toolType: YouTubeToolType,
        primaryInput: String,
        secondaryInput: String,
        liveSearchResults: List<YouTubeSearchVideoResult>,
        defaultLanguage: AppLanguage
    ): String {
        val languageNote = "Match the user's language/script (default ${defaultLanguage.displayName} if neutral)."
        return when (toolType) {
            YouTubeToolType.VIDEO_IDEAS -> """
                Generate viral YouTube video ideas for: $primaryInput. Notes: $secondaryInput. $languageNote
            """.trimIndent()

            YouTubeToolType.SCRIPT_WRITER -> """
                Write a complete, engaging YouTube video script.
                Topic & Duration: $primaryInput
                Tone / Audience: ${secondaryInput.ifBlank { "Engaging, high-retention creator style" }}
                Structure with:
                - 0:00–0:15 Hook (curiosity gap + visual cue)
                - Intro & Promise
                - Main Sections (with B-roll / on-screen text cues)
                - Mid-roll engagement prompt
                - Strong CTA & Outro.
                $languageNote
            """.trimIndent()

            YouTubeToolType.TITLE_DESCRIPTION -> """
                Create a complete YouTube SEO packaging kit:
                Topic / Draft: $primaryInput
                Target Keywords / Notes: ${secondaryInput.ifBlank { "High CTR + Search SEO" }}
                Deliver:
                1. 5 High-CTR Title variations (curiosity, benefit, list/how-to)
                2. Ready-to-paste YouTube Description (strong first 2 lines, summary, chapter timestamps template, CTA, 5 hashtags)
                3. 15 Comma-separated SEO Tags.
                $languageNote
            """.trimIndent()

            YouTubeToolType.VIDEO_THUMBNAIL_PROMPTS -> """
                Create production-grade AI generation prompts for YouTube:
                Concept: $primaryInput
                Visual Mood / Tool: ${secondaryInput.ifBlank { "Cinematic 4K, dramatic lighting" }}
                Deliver:
                1. AI Video Generation Prompt (Veo / Runway / Sora ready: subject, motion, camera movement, lighting, atmosphere)
                2. 2 High-CTR Thumbnail Image Prompts (subject expression, bold contrast, composition, clean negative space for text)
                3. Short 2-4 word Thumbnail Text Overlay ideas + color palette recommendation.
                $languageNote
            """.trimIndent()

            YouTubeToolType.CONTENT_ANALYZER -> {
                val liveContext = if (liveSearchResults.isNotEmpty()) {
                    buildString {
                        appendLine("LIVE YOUTUBE DATA API RESULTS:")
                        liveSearchResults.forEachIndexed { idx, v ->
                            appendLine("${idx + 1}. Title: ${v.title} | Channel: ${v.channelTitle} | Views: ${v.viewCount ?: "N/A"} | Published: ${v.publishedAt}")
                            appendLine("   Description: ${v.description.take(220)}")
                        }
                    }
                } else {
                    "No live YouTube API key/OAuth token connected yet—perform deep strategic content, keyword, and competitor gap analysis based on the query/video info provided."
                }
                """
                Analyze YouTube content & search opportunity:
                Query / Video Title / URL: $primaryInput
                Creator Goal: ${secondaryInput.ifBlank { "Maximize CTR, retention, and search discovery" }}
                
                $liveContext
                
                Provide:
                1. Content & Search Intent Breakdown
                2. Title & Thumbnail CTR Audit / Winning Angles
                3. Audience Retention & Pacing Recommendations
                4. Content Gap & Differentiation Strategy (step-by-step action items).
                $languageNote
                """.trimIndent()
            }
        }
    }
}
