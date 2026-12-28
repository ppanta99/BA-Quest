package com.example.data.remote

import android.util.Log
import com.example.data.model.AssistantMessage
import com.example.data.model.AssistantMode
import com.example.data.model.BAProject
import com.example.data.model.DiscoveryMentorFeedback
import com.example.data.model.FirstTimeDiscoveryPolicy
import com.example.data.model.ProjectStateValidator
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiRepository"

internal object AiMentorModelConfig {
    const val PRIMARY_MODEL = "gemini-4-hydrogen"
    const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    const val PRIMARY_TIMEOUT_MS = 25_000L
    const val FALLBACK_TIMEOUT_MS = 35_000L

    val supportedModels: Set<String> = setOf(PRIMARY_MODEL, FALLBACK_MODEL)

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
        "deadline exceeded"
    )
    private val SETUP_UNAVAILABLE_PHRASES = listOf(
        "app check",
        "appcheck",
        "recaptcha",
        "api has not been used",
        "is disabled",
        "not enabled",
        "permission_denied",
        "permission denied",
        "firebaseapp",
        "firebase ai",
        "unauthenticated",
        "forbidden"
    )

    fun isTransientErrorMessage(message: String): Boolean {
        val lower = message.lowercase()
        if ("app check" in lower || "appcheck" in lower || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(lower)) {
            return false
        }
        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(lower) ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in lower }
    }

    fun isSetupUnavailableMessage(message: String): Boolean {
        val lower = message.lowercase()
        return Regex("\\b(?:401|403)\\b").containsMatchIn(lower) ||
            SETUP_UNAVAILABLE_PHRASES.any { phrase -> phrase in lower }
    }
}

class AiMentorUnavailableException(
    message: String = "Live AI Mentor is not enabled yet. Firebase AI Logic and App Check setup must be completed on this project. Your discovery notes are saved — use the rubric below to self-check your draft.",
    cause: Throwable? = null
) : IllegalStateException(message, cause)

/**
 * Remote AI Mentor gateway backed strictly by Firebase AI Logic (`Firebase.ai`) and
 * Firebase App Check. Contains zero raw Gemini API keys and zero direct REST/Retrofit calls.
 *
 * Project generation, stakeholder interviews, roundtable discussions, Kanban governance,
 * Meeting Log, and scenario quizzes all remain 100% local and never call this repository.
 */
class GeminiRepository {

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String,
        temperature: Float
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            this.temperature = temperature
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content {
            text(systemPrompt)
        }
    )

    private fun isTransientAiFailure(e: Throwable): Boolean = when (e) {
        is RequestTimeoutException, is QuotaExceededException -> true
        is ServerException -> AiMentorModelConfig.isTransientErrorMessage(e.message.orEmpty())
        else -> false
    }

    private fun isSetupUnavailableFailure(e: Throwable): Boolean =
        e is IllegalStateException && AiMentorModelConfig.isSetupUnavailableMessage(e.message.orEmpty()) ||
            e is ServerException && AiMentorModelConfig.isSetupUnavailableMessage(e.message.orEmpty()) ||
            AiMentorModelConfig.isSetupUnavailableMessage(e.message.orEmpty())

    private suspend fun executeStreamWithFailover(
        useLitePrimary: Boolean,
        systemPrompt: String,
        temperature: Float,
        block: suspend (GenerativeModel) -> String
    ): Pair<String, String> {
        val primaryName = if (useLitePrimary) {
            AiMentorModelConfig.FALLBACK_MODEL
        } else {
            AiMentorModelConfig.PRIMARY_MODEL
        }
        val primaryLevel = if (useLitePrimary) ThinkingLevel.MINIMAL else ThinkingLevel.LOW

        val primaryModel = try {
            createModel(
                modelName = primaryName,
                level = primaryLevel,
                systemPrompt = systemPrompt,
                temperature = temperature
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI Logic initialization failed", e)
            throw AiMentorUnavailableException(cause = e)
        }

        if (useLitePrimary) {
            return try {
                val text = withTimeout(AiMentorModelConfig.FALLBACK_TIMEOUT_MS) {
                    block(primaryModel)
                }
                text to primaryName
            } catch (e: TimeoutCancellationException) {
                throw e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isSetupUnavailableFailure(e)) {
                    Log.e(TAG, "AI Mentor unavailable due to Firebase AI Logic / App Check setup", e)
                    throw AiMentorUnavailableException(cause = e)
                }
                throw e
            }
        }

        try {
            val text = withTimeout(AiMentorModelConfig.PRIMARY_TIMEOUT_MS) {
                block(primaryModel)
            }
            return text to primaryName
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model $primaryName timed out; failing over to ${AiMentorModelConfig.FALLBACK_MODEL}", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isSetupUnavailableFailure(e)) {
                Log.e(TAG, "AI Mentor unavailable due to Firebase AI Logic / App Check setup", e)
                throw AiMentorUnavailableException(cause = e)
            }
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model $primaryName hit transient failure; failing over to ${AiMentorModelConfig.FALLBACK_MODEL}", e)
        }

        val fallbackModel = try {
            createModel(
                modelName = AiMentorModelConfig.FALLBACK_MODEL,
                level = ThinkingLevel.MINIMAL,
                systemPrompt = systemPrompt,
                temperature = temperature
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Fallback Firebase AI Logic initialization failed", e)
            throw AiMentorUnavailableException(cause = e)
        }

        return try {
            val text = withTimeout(AiMentorModelConfig.FALLBACK_TIMEOUT_MS) {
                block(fallbackModel)
            }
            text to AiMentorModelConfig.FALLBACK_MODEL
        } catch (e: TimeoutCancellationException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isSetupUnavailableFailure(e)) {
                Log.e(TAG, "AI Mentor unavailable on fallback due to Firebase AI Logic / App Check setup", e)
                throw AiMentorUnavailableException(cause = e)
            }
            throw e
        }
    }

    /**
     * Live AI Mentor chat powered by Firebase AI Logic with App Check attestation.
     * Uses the canonical Shared Project Context so responses stay consistent with stakeholder
     * decisions, requirements statuses, MoSCoW scope, KPIs, and current BA lifecycle progress.
     */
    suspend fun sendAssistantMessage(
        project: BAProject?,
        mode: AssistantMode,
        history: List<AssistantMessage>,
        userMessage: String
    ): Pair<String, String> {
        val projectContext = if (project != null) {
            ProjectStateValidator.buildSharedProjectContext(project)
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

        val chatHistory: List<Content> = history.takeLast(14).map { msg ->
            content(role = if (msg.isUser) "user" else "model") {
                text(msg.text)
            }
        }

        val temperature = if (mode == AssistantMode.DEEP_REASONING) 0.45f else 0.7f
        val (rawReply, usedModel) = executeStreamWithFailover(
            useLitePrimary = (mode == AssistantMode.FAST),
            systemPrompt = systemPrompt,
            temperature = temperature
        ) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        val replyText = ProjectStateValidator.sanitizeAiReply(rawReply)
            ?: throw IllegalStateException("AI Mentor returned an empty or invalid response. Your workspace was safely preserved — please try again.")

        return replyText to usedModel
    }

    /**
     * Coaches the learner's own discovery problem statement using Firebase AI Logic with App Check.
     * Strictly returns one strength, one missing point, and one follow-up question — never writing
     * or rewriting the answer for the learner.
     */
    suspend fun reviewDiscoveryProblemStatement(
        project: BAProject,
        transcriptSummary: String,
        learnerProblemStatement: String
    ): DiscoveryMentorFeedback {
        val projectContext = ProjectStateValidator.buildSharedProjectContext(project)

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

        val (rawReply, usedModel) = executeStreamWithFailover(
            useLitePrimary = false,
            systemPrompt = systemPrompt,
            temperature = 0.35f
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(
                "Learner's problem statement draft:\n$learnerProblemStatement"
            ).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        val sanitized = ProjectStateValidator.sanitizeAiReply(rawReply)
            ?: throw IllegalStateException("AI Mentor returned an empty response. Your discovery note is safely saved.")

        return FirstTimeDiscoveryPolicy.parseMentorFeedback(
            rawReply = sanitized,
            modelUsed = usedModel
        )
    }
}
