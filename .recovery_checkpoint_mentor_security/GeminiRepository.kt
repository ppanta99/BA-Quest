package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.AssistantMessage
import com.example.data.model.AssistantMode
import com.example.data.model.BAProject
import com.example.data.model.DiscoveryMentorFeedback
import com.example.data.model.FirstTimeDiscoveryPolicy
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

private const val TAG = "GeminiRepository"
private const val BASE_URL = "https://generativelanguage.googleapis.com/"
private const val PRIMARY_MODEL = "gemini-2.5-flash"
private const val FALLBACK_MODEL_LITE = "gemini-2.5-flash-lite"
private const val FALLBACK_MODEL_20 = "gemini-2.0-flash"

class MissingApiKeyException : IllegalStateException(
    "Gemini API key is missing. Add GEMINI_API_KEY in the AI Studio Secrets panel to enable AI generation."
)

/**
 * Remote Gemini API gateway used EXCLUSIVELY for the optional Live Project Assistant (BA Co-Pilot) chat.
 *
 * Initial project simulation creation runs 100% locally via ProjectScenarioEngine (JSON template library),
 * and all stakeholder interviews, roundtable discussions, mentor tips, Kanban governance, Meeting Log,
 * and scenario quizzes run 100% locally with zero Gemini API dependency.
 */
class GeminiRepository(
    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
) {
    private val service: GeminiApiService by lazy {
        val logger = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(logger)
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    private fun requireApiKey(): String {
        val key = BuildConfig.GEMINI_API_KEY.trim()
        if (key.isEmpty() || key == "MY_GEMINI_API_KEY") {
            throw MissingApiKeyException()
        }
        return key
    }

    private suspend fun executeWithModelFallback(
        candidateModels: List<String>,
        request: GeminiGenerateRequest
    ): Pair<GeminiGenerateResponse, String> = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey()
        var lastHttpError: HttpException? = null

        for ((index, modelId) in candidateModels.distinct().withIndex()) {
            try {
                val response = service.generateContent(
                    model = modelId,
                    apiKey = apiKey,
                    request = request
                )
                return@withContext response to modelId
            } catch (http: HttpException) {
                val code = http.code()
                if (code == 404 || code == 429 || code == 503) {
                    Log.w(TAG, "Model $modelId returned HTTP $code, falling back if another model is available")
                    lastHttpError = http
                    if (code == 429 && index < candidateModels.lastIndex) {
                        delay(1200L)
                    }
                } else {
                    throw http
                }
            }
        }

        throw lastHttpError ?: IllegalStateException("Unable to reach Gemini right now. Please try again.")
    }

    /**
     * Live AI Project Assistant (BA Co-Pilot) powered by Gemini API with automatic model fallback on 429/404/503.
     * Uses the canonical Shared Project Context so responses stay 100% consistent with stakeholder decisions,
     * requirements statuses, MoSCoW scope, KPIs, and current BA lifecycle progress (BUG-003, BUG-004, BUG-009).
     */
    suspend fun sendAssistantMessage(
        project: BAProject?,
        mode: AssistantMode,
        history: List<AssistantMessage>,
        userMessage: String
    ): Pair<String, String> {
        val projectContext = if (project != null) {
            com.example.data.model.ProjectStateValidator.buildSharedProjectContext(project)
        } else {
            "No active project is currently loaded. Help the user with general Business Analysis techniques, BABOK concepts, requirements gathering, Agile Scrum practices, or getting started on their first project."
        }

        val systemPrompt = """
            You are the BA Quest Project Assistant, an expert Business Analysis mentor and co-pilot built directly into the BA Quest app.
            ${mode.roleDirective}
            
            $projectContext
            
            Strict Grounding & Coaching Guidelines:
            - Treat the ACTIVE SHARED PROJECT STATE above as the single source of truth. Never contradict the company name, business goal, constraints, KPIs, or Pinned Stakeholder Decisions.
            - Ground every recommendation in the active project's verified facts, KPIs, and current lifecycle phase.
            - Coach like a real senior BA mentor: guide the learner with structured questions, hints, frameworks (5 Whys, MoSCoW, Given/When/Then, RAID), and actionable next steps rather than prematurely giving away hidden quiz answers or doing all discovery thinking for them.
            - Never advise approving or locking requirements before real stakeholder discovery has happened.
            - Keep formatting clean and mobile-friendly (short paragraphs and concise bullet points).
        """.trimIndent()

        val recentHistory = history.takeLast(14).map { msg ->
            GeminiContent(
                role = if (msg.isUser) "user" else "model",
                parts = listOf(GeminiPart(msg.text))
            )
        }
        val contents = recentHistory + GeminiContent(
            role = "user",
            parts = listOf(GeminiPart(userMessage))
        )

        val request = GeminiGenerateRequest(
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(systemPrompt))),
            contents = contents,
            generationConfig = GeminiGenerationConfig(
                temperature = if (mode == AssistantMode.DEEP_REASONING) 0.45 else 0.7
            )
        )

        val candidateModels = listOf(mode.modelId, PRIMARY_MODEL, FALLBACK_MODEL_LITE, FALLBACK_MODEL_20)
        val (response, usedModel) = executeWithModelFallback(
            candidateModels = candidateModels,
            request = request
        )

        val rawReply = response.candidates
            ?.firstOrNull()
            ?.content
            ?.parts
            ?.joinToString("") { it.text }

        val replyText = com.example.data.model.ProjectStateValidator.sanitizeAiReply(rawReply)
            ?: throw IllegalStateException("Gemini returned an empty or invalid response. Your workspace was safely preserved — please try again.")

        return replyText to usedModel
    }

    /**
     * Coaches the learner's own discovery problem statement using the existing AI Mentor Gemini gateway.
     * Strictly returns one strength, one missing point, and one follow-up question — never writing
     * or rewriting the answer for the learner.
     */
    suspend fun reviewDiscoveryProblemStatement(
        project: BAProject,
        transcriptSummary: String,
        learnerProblemStatement: String
    ): DiscoveryMentorFeedback {
        val projectContext = com.example.data.model.ProjectStateValidator.buildSharedProjectContext(project)

        val systemPrompt = """
            You are the BA Quest AI Mentor, coaching a learner practicing their first Business Analysis Problem Discovery task.

            $projectContext

            Stakeholder Interview Transcript:
            $transcriptSummary

            Strict Coaching Rules:
            - Evaluate ONLY the learner's draft problem statement against the scenario facts, KPIs, and stakeholder transcript.
            - NEVER write, rewrite, or provide a model problem statement answer for the learner.
            - Keep your feedback crisp, encouraging, and practical (1–2 short sentences per item).
            - Respond using EXACTLY these three lines and no extra preamble:
              Strength: <one specific thing the learner captured well>
              Missing point: <one specific gap, missing KPI/affected group, or premature solution jump>
              Follow-up question: <one useful question the learner should investigate or reflect on next>
        """.trimIndent()

        val request = GeminiGenerateRequest(
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(systemPrompt))),
            contents = listOf(
                GeminiContent(
                    role = "user",
                    parts = listOf(
                        GeminiPart("Learner's problem statement draft:\n$learnerProblemStatement")
                    )
                )
            ),
            generationConfig = GeminiGenerationConfig(temperature = 0.35)
        )

        val (response, usedModel) = executeWithModelFallback(
            candidateModels = listOf(PRIMARY_MODEL, FALLBACK_MODEL_LITE, FALLBACK_MODEL_20),
            request = request
        )

        val rawReply = response.candidates
            ?.firstOrNull()
            ?.content
            ?.parts
            ?.joinToString("") { it.text }

        val sanitized = com.example.data.model.ProjectStateValidator.sanitizeAiReply(rawReply)
            ?: throw IllegalStateException("AI Mentor returned an empty response. Your discovery note is safely saved.")

        return FirstTimeDiscoveryPolicy.parseMentorFeedback(
            rawReply = sanitized,
            modelUsed = usedModel
        )
    }
}
