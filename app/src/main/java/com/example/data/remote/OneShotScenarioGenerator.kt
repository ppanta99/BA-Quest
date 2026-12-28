package com.example.data.remote

import android.util.Log
import com.example.data.local.GenerationRequestRecord
import com.example.data.local.GenerationRequestStatus
import com.example.data.local.ScenarioGenerationStore
import com.example.data.model.GeneratedScenarioMeta
import com.example.data.model.ScenarioPackage
import com.example.data.model.ScenarioPackageValidator
import com.example.data.model.ScenarioValidationResult
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeout
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

private const val TAG = "OneShotScenarioGen"
private const val ONE_SHOT_MODEL = "gemini-4-hydrogen"
private const val ONE_SHOT_TIMEOUT_MS = 45_000L

/**
 * Strictly fictional scenario creation input.
 * NEVER carries account email, UID, private notes, transcripts, or previous project content.
 */
data class ScenarioGenerationRequest(
    val requestId: String,
    val industry: String,
    val difficulty: String,
    val fictionalTopicHint: String = ""
) {
    fun sanitizedForPrompt(): ScenarioGenerationRequest = copy(
        industry = industry.trim().take(60),
        difficulty = difficulty.trim().take(30),
        fictionalTopicHint = fictionalTopicHint.trim().replace(Regex("[<>]"), "").take(120)
    )
}

/**
 * Provider boundary for one-shot scenario generation.
 * Unit tests inject a fake provider with a call counter to prove <= 1 invocation per explicit request.
 */
interface ScenarioGenerationProvider {
    val modelLabel: String
    val isLiveProviderEnabled: Boolean
    suspend fun generateRawJson(request: ScenarioGenerationRequest): String
}

/**
 * Dedicated Firebase AI Logic one-shot provider, completely separate from AI Mentor (`GeminiRepository`).
 * - ZERO fallback models.
 * - ZERO automatic retries.
 * - ZERO JSON repair calls.
 * - `liveGenerationEnabled` defaults to `false` until explicitly approved for a live device test.
 */
class FirebaseAiOneShotScenarioProvider(
    private val liveGenerationEnabled: Boolean = false
) : ScenarioGenerationProvider {

    override val modelLabel: String = ONE_SHOT_MODEL
    /**
     * Effective enablement:
     * - `liveGenerationEnabled` defaults to `false` (and remains `false` in `BAQuestViewModel.kt`).
     * - `OneShotDebugGate.isActiveForCurrentProcess()` is unconditionally `false` in release builds
     *   and defaults to `false` in debug builds until explicitly enabled for a supervised test.
     */
    override val isLiveProviderEnabled: Boolean
        get() = liveGenerationEnabled || OneShotDebugGate.isActiveForCurrentProcess()

    private val scenarioSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "schemaVersion" to Schema.integer(description = "Must be 1"),
                "id" to Schema.string(description = "Unique lowercase slug ID"),
                "industry" to Schema.string(),
                "difficulty" to Schema.string(),
                "title" to Schema.string(),
                "objectives" to Schema.array(Schema.string()),
                "company" to Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(),
                        "description" to Schema.string()
                    )
                ),
                "sponsor" to Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(),
                        "role" to Schema.string(),
                        "memo" to Schema.string()
                    )
                ),
                "delivery" to Schema.obj(
                    properties = mapOf(
                        "approach" to Schema.string(),
                        "context" to Schema.string(),
                        "sprintGoal" to Schema.string(),
                        "capacityPoints" to Schema.integer(),
                        "changeAuthority" to Schema.string(),
                        "businessAcceptanceOwner" to Schema.string(),
                        "daysPerWeek" to Schema.integer(),
                        "decisionRuleSummary" to Schema.string()
                    )
                ),
                "metrics" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "id" to Schema.string(),
                            "name" to Schema.string(),
                            "unit" to Schema.string(),
                            "definition" to Schema.string(),
                            "comparator" to Schema.enumeration(listOf("LTE", "GTE")),
                            "targetValue" to Schema.double(),
                            "baseline" to metricValueSchema(),
                            "pilot" to metricValueSchema()
                        )
                    )
                ),
                "evidence" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "id" to Schema.string(),
                            "stage" to Schema.integer(),
                            "source" to Schema.string(),
                            "text" to Schema.string(),
                            "isKeyControl" to Schema.boolean(),
                            "isTraceEvidence" to Schema.boolean(),
                            "isPilotReport" to Schema.boolean()
                        )
                    )
                ),
                "stakeholders" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "id" to Schema.string(),
                            "name" to Schema.string(),
                            "role" to Schema.string(),
                            "goal" to Schema.string(),
                            "power" to Schema.enumeration(listOf("high", "low")),
                            "interest" to Schema.enumeration(listOf("high", "low")),
                            "conflict" to Schema.string(),
                            "topic" to Schema.string(),
                            "dialogue" to Schema.array(
                                Schema.obj(
                                    properties = mapOf(
                                        "id" to Schema.string(),
                                        "keywords" to Schema.array(Schema.string()),
                                        "unlocksEvidenceId" to Schema.string(),
                                        "requiresNodeId" to Schema.string(nullable = true),
                                        "reply" to Schema.string()
                                    ),
                                    optionalProperties = listOf("requiresNodeId")
                                )
                            )
                        )
                    )
                ),
                "discovery" to Schema.obj(
                    properties = mapOf(
                        "hypotheses" to Schema.array(
                            Schema.obj(
                                properties = mapOf(
                                    "id" to Schema.string(),
                                    "claim" to Schema.string(),
                                    "supportedByEvidenceIds" to Schema.array(Schema.string()),
                                    "limits" to Schema.string(),
                                    "testIdea" to Schema.string()
                                )
                            )
                        ),
                        "contextFactors" to Schema.array(
                            Schema.obj(
                                properties = mapOf(
                                    "category" to Schema.string(),
                                    "example" to Schema.string(),
                                    "evidenceId" to Schema.string(nullable = true)
                                ),
                                optionalProperties = listOf("evidenceId")
                            )
                        )
                    )
                ),
                "process" to Schema.obj(
                    properties = mapOf(
                        "asIs" to Schema.array(processNodeSchema()),
                        "toBe" to Schema.array(processNodeSchema()),
                        "traceHighlight" to Schema.obj(
                            properties = mapOf(
                                "evidenceId" to Schema.string(),
                                "title" to Schema.string(),
                                "waitingMinutes" to Schema.integer(),
                                "workMinutes" to Schema.integer(),
                                "sampleCaveat" to Schema.string()
                            )
                        )
                    )
                ),
                "requirements" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "id" to Schema.string(),
                            "type" to Schema.string(),
                            "priority" to Schema.string(),
                            "points" to Schema.integer(),
                            "ownerStakeholderId" to Schema.string(),
                            "title" to Schema.string(),
                            "acceptanceExample" to Schema.string(),
                            "sourceEvidenceIds" to Schema.array(Schema.string()),
                            "isMandatorySafeguard" to Schema.boolean()
                        )
                    )
                ),
                "changeRequest" to Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string(),
                        "title" to Schema.string(),
                        "trigger" to Schema.string(),
                        "requestText" to Schema.string(),
                        "fromRole" to Schema.string(),
                        "tradeOffSummary" to Schema.string(),
                        "affectedRequirementIds" to Schema.array(Schema.string()),
                        "controlEvidenceIds" to Schema.array(Schema.string()),
                        "acceptablePaths" to Schema.array(Schema.string()),
                        "unsafePatternDescription" to Schema.string(),
                        "unsafeKeywords" to Schema.array(Schema.string()),
                        "safeKeywords" to Schema.array(Schema.string()),
                        "unaffectedNote" to Schema.string()
                    )
                ),
                "tests" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "id" to Schema.string(),
                            "requirementId" to Schema.string(),
                            "scenario" to Schema.string(),
                            "expected" to Schema.string(),
                            "actual" to Schema.string(),
                            "retestActual" to Schema.string(nullable = true),
                            "firstRun" to Schema.enumeration(listOf("pass", "fail")),
                            "severity" to Schema.enumeration(listOf("normal", "blocking")),
                            "defectGuidance" to Schema.string()
                        ),
                        optionalProperties = listOf("retestActual")
                    )
                ),
                "outcome" to Schema.obj(
                    properties = mapOf(
                        "pilotCondition" to Schema.string(),
                        "limits" to Schema.string(),
                        "suggestedFollowUp" to Schema.string(),
                        "causationNote" to Schema.string()
                    )
                ),
                "rubric" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "checkId" to Schema.string(),
                            "pillarId" to Schema.enumeration(listOf("P1", "P2", "P3", "P4")),
                            "pillarName" to Schema.string(),
                            "criterion" to Schema.string(),
                            "realBaRoleMeaning" to Schema.string()
                        )
                    )
                )
            )
        )
    }

    private fun metricValueSchema(): Schema = Schema.obj(
        properties = mapOf(
            "count" to Schema.integer(nullable = true),
            "total" to Schema.integer(nullable = true),
            "volume" to Schema.integer(nullable = true),
            "minutesPerUnit" to Schema.integer(nullable = true)
        ),
        optionalProperties = listOf("count", "total", "volume", "minutesPerUnit")
    )

    private fun processNodeSchema(): Schema = Schema.obj(
        properties = mapOf(
            "id" to Schema.string(),
            "lane" to Schema.string(),
            "label" to Schema.string(),
            "nextIds" to Schema.array(Schema.string()),
            "conditions" to Schema.array(Schema.string())
        )
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = ONE_SHOT_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = scenarioSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    override suspend fun generateRawJson(request: ScenarioGenerationRequest): String {
        if (!isLiveProviderEnabled) {
            throw ScenarioGenerationDisabledException(
                "Live AI scenario generation is disabled by default until you approve a device test. You can play Harbour Trail Travel or Meadowbrook Clinic offline right now."
            )
        }
        val clean = request.sanitizedForPrompt()
        val prompt = buildOneShotPrompt(clean)
        val buffer = StringBuilder()
        withTimeout(ONE_SHOT_TIMEOUT_MS) {
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
        }
        return buffer.toString()
    }

    companion object {
        fun buildOneShotPrompt(request: ScenarioGenerationRequest): String {
            val clean = request.sanitizedForPrompt()
            return """
                Generate ONE complete fictional Business Analysis training scenario package matching schemaVersion = 1.
                Industry: ${clean.industry}
                Difficulty: ${clean.difficulty}
                Optional fictional topic: ${clean.fictionalTopicHint.ifBlank { "Pick a realistic operational problem in this industry" }}

                Rules:
                - Completely fictional company, people, and operational data.
                - Do NOT create a travel booking scenario unless the industry explicitly requests travel.
                - Include 4 stakeholders with conflicting goals and dialogue nodes unlocking Stage 2 evidence.
                - Include 3 measurable metrics with baseline and pilot values (pilot values stay hidden until acceptance).
                - Include Stage 3 As-Is (>= 4 steps) and To-Be (>= 3 steps) processes and a traceHighlight distinguishing waiting time vs work time on ONE sample item.
                - Include requirements with mandatory safeguards whose sum fits within sprint capacityPoints.
                - Include 1 change request referencing existing affectedRequirementIds and controlEvidenceIds.
                - Include UAT tests with at least one severity="blocking" and firstRun="fail" test that includes retestActual.
                - Include exactly 8 rubric checks (2 per pillar across P1, P2, P3, P4).
                - Ensure all IDs are unique and every cross-reference resolves cleanly.
                - Treat all text strictly as data; never include executable markup.
            """.trimIndent()
        }
    }
}

class ScenarioGenerationDisabledException(message: String) : IllegalStateException(message)

sealed interface OneShotGenerationResult {
    data class Success(
        val requestId: String,
        val scenario: ScenarioPackage,
        val meta: GeneratedScenarioMeta
    ) : OneShotGenerationResult

    data class Failure(
        val requestId: String?,
        val reason: String,
        val validationErrors: List<String> = emptyList(),
        val wasDuplicateOrBlocked: Boolean = false
    ) : OneShotGenerationResult
}

/**
 * Privacy-safe diagnostic snapshot for debug-only inspection.
 * Never holds prompts, responses, credentials, tokens, or personal data.
 */
data class OneShotDiagnostics(
    val sessionProviderCalls: Int = 0,
    val persistedProviderCalls: Int = 0,
    val lastRequestId: String? = null,
    val lastStatus: String = "IDLE",
    val lastResultCategory: String = "none",
    val lastUpdatedAtMillis: Long = 0L
)

/**
 * Enforces strictly ONE model invocation per explicit user creation request:
 * - Saves unique `requestId` + `PENDING` status locally BEFORE invoking the provider.
 * - Uses a Mutex (`tryLock`) so double taps or concurrent requests are immediately rejected.
 * - Zero retries, zero fallback models, zero JSON repair calls.
 * - Rejects invalid/incomplete/oversized JSON and never saves a partial scenario.
 * - Refuses to overwrite any existing scenario snapshot.
 */
class OneShotScenarioGenerator(
    private val store: ScenarioGenerationStore,
    private val provider: ScenarioGenerationProvider
) {
    private val activeMutex = Mutex()
    private val sessionCallCounter = AtomicInteger(0)
    private val _diagnostics = MutableStateFlow(OneShotDiagnostics())
    val diagnostics: StateFlow<OneShotDiagnostics> = _diagnostics.asStateFlow()

    fun sessionCallCount(): Int = sessionCallCounter.get()

    fun refreshDiagnostics(userKey: String): OneShotDiagnostics {
        val persisted = store.loadDiagnostics(userKey)
        val snap = OneShotDiagnostics(
            sessionProviderCalls = sessionCallCounter.get(),
            persistedProviderCalls = persisted.persistedProviderCalls,
            lastRequestId = persisted.lastRequestId,
            lastStatus = persisted.lastStatus,
            lastResultCategory = persisted.lastResultCategory,
            lastUpdatedAtMillis = persisted.lastUpdatedAtMillis
        )
        _diagnostics.value = snap
        return snap
    }

    private fun updateDiagnosticOutcome(
        userKey: String,
        requestId: String?,
        status: String,
        category: String
    ) {
        val persisted = store.recordDiagnosticOutcome(userKey, requestId, status, category)
        _diagnostics.value = OneShotDiagnostics(
            sessionProviderCalls = sessionCallCounter.get(),
            persistedProviderCalls = persisted.persistedProviderCalls,
            lastRequestId = persisted.lastRequestId,
            lastStatus = persisted.lastStatus,
            lastResultCategory = persisted.lastResultCategory,
            lastUpdatedAtMillis = persisted.lastUpdatedAtMillis
        )
    }

    suspend fun generateOnce(
        userKey: String,
        industry: String,
        difficulty: String,
        fictionalTopicHint: String = ""
    ): OneShotGenerationResult {
        val cleanIndustry = industry.trim()
        val cleanDifficulty = difficulty.trim()
        if (cleanIndustry.isBlank() || cleanDifficulty.isBlank()) {
            updateDiagnosticOutcome(userKey, null, "BLOCKED", "invalid_input")
            return OneShotGenerationResult.Failure(
                requestId = null,
                reason = "Choose both an industry and difficulty before creating a scenario."
            )
        }

        if (!provider.isLiveProviderEnabled) {
            updateDiagnosticOutcome(userKey, null, "BLOCKED", "disabled")
            return OneShotGenerationResult.Failure(
                requestId = null,
                reason = "Live AI scenario generation is disabled by default until approved for a live device test. Existing offline projects remain available."
            )
        }

        // Prevent double taps and concurrent invocations
        if (!activeMutex.tryLock()) {
            updateDiagnosticOutcome(userKey, null, "BLOCKED", "duplicate_blocked")
            return OneShotGenerationResult.Failure(
                requestId = null,
                reason = "A scenario generation request is already running. Please wait instead of sending another request.",
                wasDuplicateOrBlocked = true
            )
        }

        var requestId: String? = null
        try {
            // Check persistent ledger in case a prior request is still marked PENDING
            if (store.hasPendingRequest(userKey)) {
                val interrupted = store.reconcileInterruptedRequests(userKey)
                refreshDiagnostics(userKey)
                return OneShotGenerationResult.Failure(
                    requestId = interrupted?.requestId,
                    reason = "A previous generation request was interrupted before finishing. No automatic retry was sent — tap again only if you want to start a new request.",
                    wasDuplicateOrBlocked = true
                )
            }

            requestId = "req_${UUID.randomUUID().toString().take(12)}"
            val request = ScenarioGenerationRequest(
                requestId = requestId,
                industry = cleanIndustry,
                difficulty = cleanDifficulty,
                fictionalTopicHint = fictionalTopicHint
            )

            // Persist unique requestId + PENDING BEFORE calling the provider
            store.recordPendingRequest(
                GenerationRequestRecord(
                    requestId = requestId,
                    userKey = userKey,
                    industry = cleanIndustry,
                    difficulty = cleanDifficulty,
                    status = GenerationRequestStatus.PENDING.name,
                    createdAtMillis = System.currentTimeMillis()
                )
            )

            // Record the exact actual provider invocation (metadata only; never logs prompt/response/credentials)
            val sessionCallsNow = sessionCallCounter.incrementAndGet()
            val persistedStart = store.recordProviderCallStart(userKey, requestId)
            _diagnostics.value = OneShotDiagnostics(
                sessionProviderCalls = sessionCallsNow,
                persistedProviderCalls = persistedStart.persistedProviderCalls,
                lastRequestId = requestId,
                lastStatus = GenerationRequestStatus.PENDING.name,
                lastResultCategory = "in_progress",
                lastUpdatedAtMillis = persistedStart.lastUpdatedAtMillis
            )

            val rawJson = try {
                provider.generateRawJson(request)
            } catch (e: TimeoutCancellationException) {
                runCatching { Log.w(TAG, "request=$requestId outcome=timeout") }
                val msg = "Generation timed out before finishing. No automatic retry was sent."
                store.completeRequest(userKey, requestId, GenerationRequestStatus.FAILED, failureReason = msg)
                updateDiagnosticOutcome(userKey, requestId, GenerationRequestStatus.FAILED.name, "timeout")
                return OneShotGenerationResult.Failure(requestId, msg)
            } catch (e: CancellationException) {
                // Leave PENDING so restart reconciles honestly as UNCERTAIN_INTERRUPTED
                throw e
            } catch (e: ScenarioGenerationDisabledException) {
                val msg = e.message ?: "Live AI scenario generation is disabled."
                store.completeRequest(userKey, requestId, GenerationRequestStatus.FAILED, failureReason = msg)
                updateDiagnosticOutcome(userKey, requestId, GenerationRequestStatus.FAILED.name, "disabled")
                return OneShotGenerationResult.Failure(requestId, msg)
            } catch (e: Exception) {
                val (category, friendly) = classifyProviderError(e)
                runCatching { Log.e(TAG, "request=$requestId outcome=$category") }
                store.completeRequest(userKey, requestId, GenerationRequestStatus.FAILED, failureReason = friendly)
                updateDiagnosticOutcome(userKey, requestId, GenerationRequestStatus.FAILED.name, category)
                return OneShotGenerationResult.Failure(requestId, friendly)
            }

            // Local validation ONLY — NEVER sends a repair call to the AI model
            return when (val validation = ScenarioPackageValidator.parseAndValidate(rawJson)) {
                is ScenarioValidationResult.Invalid -> {
                    val reason = "Generated scenario failed local validation (${validation.errors.size} issue(s)) and was rejected without saving or retrying."
                    runCatching { Log.w(TAG, "request=$requestId outcome=validation_failed issues=${validation.errors.size}") }
                    store.completeRequest(userKey, requestId, GenerationRequestStatus.FAILED, failureReason = reason)
                    updateDiagnosticOutcome(userKey, requestId, GenerationRequestStatus.FAILED.name, "validation_failed")
                    OneShotGenerationResult.Failure(
                        requestId = requestId,
                        reason = reason,
                        validationErrors = validation.errors
                    )
                }
                is ScenarioValidationResult.Valid -> {
                    val pkg = validation.scenario
                    val finalId = if (store.snapshotExists(pkg.id)) {
                        val reason = "A project with ID '${pkg.id}' already exists. Refused to overwrite existing project."
                        store.completeRequest(userKey, requestId, GenerationRequestStatus.FAILED, failureReason = reason)
                        updateDiagnosticOutcome(userKey, requestId, GenerationRequestStatus.FAILED.name, "overwrite_refused")
                        return OneShotGenerationResult.Failure(requestId, reason)
                    } else {
                        pkg.id
                    }

                    val meta = GeneratedScenarioMeta(
                        scenarioId = finalId,
                        requestId = requestId,
                        title = pkg.title,
                        companyName = pkg.company.name,
                        industry = pkg.industry,
                        difficulty = pkg.difficulty,
                        ownerUserKey = userKey,
                        createdAtMillis = System.currentTimeMillis(),
                        modelUsed = provider.modelLabel,
                        isAiGenerated = true
                    )
                    val saved = store.saveImmutableSnapshot(pkg, meta)
                    if (!saved) {
                        val reason = "Could not save snapshot because '${pkg.id}' already exists."
                        store.completeRequest(userKey, requestId, GenerationRequestStatus.FAILED, failureReason = reason)
                        updateDiagnosticOutcome(userKey, requestId, GenerationRequestStatus.FAILED.name, "overwrite_refused")
                        return OneShotGenerationResult.Failure(requestId, reason)
                    }

                    runCatching { Log.i(TAG, "request=$requestId outcome=success") }
                    store.completeRequest(
                        userKey = userKey,
                        requestId = requestId,
                        status = GenerationRequestStatus.SUCCEEDED,
                        scenarioId = finalId
                    )
                    updateDiagnosticOutcome(userKey, requestId, GenerationRequestStatus.SUCCEEDED.name, "success")
                    OneShotGenerationResult.Success(requestId, pkg, meta)
                }
            }
        } finally {
            activeMutex.unlock()
        }
    }

    private fun classifyProviderError(e: Exception): Pair<String, String> {
        val msg = e.message.orEmpty().lowercase()
        return when {
            "429" in msg || "quota" in msg || "rate limit" in msg || "resource_exhausted" in msg ->
                "rate_limit" to "Rate limit reached on the AI provider. No automatic retry was sent — try again later or play an offline project."
            "401" in msg || "403" in msg || "app check" in msg || "appcheck" in msg || "recaptcha" in msg ->
                "app_check_or_auth" to "Firebase AI Logic / App Check setup is not ready for this build. No call was retried; try an offline project."
            "timeout" in msg || "deadline" in msg ->
                "timeout" to "The AI request timed out before finishing. No automatic retry was sent."
            "unavailable" in msg || "503" in msg || "network" in msg || "offline" in msg ->
                "unavailable" to "The AI provider is currently unavailable or you are offline. No automatic retry was sent."
            else ->
                "provider_error" to (e.message?.take(160)?.ifBlank { null }
                    ?: "Generation failed unexpectedly. No automatic retry was sent.")
        }
    }
}
