package com.example.data.local

import com.example.data.model.GeneratedScenarioMeta
import com.example.data.model.ScenarioPackage
import com.example.data.model.ScenarioPackageValidator
import com.example.data.model.ScenarioValidationResult
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File

enum class GenerationRequestStatus {
    PENDING,
    SUCCEEDED,
    FAILED,
    UNCERTAIN_INTERRUPTED
}

data class GenerationRequestRecord(
    val requestId: String,
    val userKey: String,
    val industry: String,
    val difficulty: String,
    val status: String = GenerationRequestStatus.PENDING.name,
    val createdAtMillis: Long = 0L,
    val finishedAtMillis: Long = 0L,
    val scenarioId: String? = null,
    val failureReason: String? = null
) {
    fun statusEnum(): GenerationRequestStatus =
        GenerationRequestStatus.entries.firstOrNull { it.name == status }
            ?: GenerationRequestStatus.UNCERTAIN_INTERRUPTED
}

/**
 * Privacy-safe diagnostic metadata only.
 * NEVER stores prompts, responses, topic hints, credentials, tokens, emails, or UIDs.
 */
data class GenerationDiagnostics(
    val persistedProviderCalls: Int = 0,
    val lastRequestId: String? = null,
    val lastStatus: String = "IDLE",
    val lastResultCategory: String = "none",
    val lastUpdatedAtMillis: Long = 0L
)

/**
 * Local, offline-only storage for Phase 6 one-shot AI scenarios:
 * - Immutable accepted snapshots (`snapshots/<scenarioId>.json`) — NEVER overwritten.
 * - Per-user metadata index (`meta/<userKey>_index.json`).
 * - Per-user request ledger (`requests/<userKey>_ledger.json`) — persists PENDING before network call
 *   so restarts convert uncertain in-flight requests into UNCERTAIN_INTERRUPTED without auto-retry.
 * - Per-owner, per-project learner work (`progress/<userKey>_<scenarioId>.json`).
 *
 * Strictly isolated from Harbour Trail Travel, Meadowbrook, Firestore, and `analysisWorkspace`.
 */
class ScenarioGenerationStore(
    private val baseDir: File,
    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
) {
    private val snapshotsDir = File(baseDir, "snapshots")
    private val metaDir = File(baseDir, "meta")
    private val requestsDir = File(baseDir, "requests")
    private val progressDir = File(baseDir, "progress")
    private val diagnosticsDir = File(baseDir, "diagnostics")

    private val metaListType = Types.newParameterizedType(List::class.java, GeneratedScenarioMeta::class.java)
    private val metaListAdapter = moshi.adapter<List<GeneratedScenarioMeta>>(metaListType)
    private val ledgerListType = Types.newParameterizedType(List::class.java, GenerationRequestRecord::class.java)
    private val ledgerListAdapter = moshi.adapter<List<GenerationRequestRecord>>(ledgerListType)
    private val diagnosticsAdapter = moshi.adapter(GenerationDiagnostics::class.java)

    private fun safeKey(raw: String): String {
        val cleaned = raw.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        return if (cleaned.isBlank()) "guest" else cleaned.take(64)
    }

    private fun atomicWrite(target: File, content: String) {
        target.parentFile?.let { if (!it.exists()) it.mkdirs() }
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(content, Charsets.UTF_8)
            tmp.delete()
        }
    }

    // --- Request Ledger (one-request enforcement) ---
    private fun ledgerFile(userKey: String): File =
        File(requestsDir, "${safeKey(userKey)}_ledger.json")

    @Synchronized
    fun loadLedger(userKey: String): List<GenerationRequestRecord> {
        val file = ledgerFile(userKey)
        if (!file.exists()) return emptyList()
        return runCatching {
            ledgerListAdapter.fromJson(file.readText(Charsets.UTF_8)).orEmpty()
        }.getOrDefault(emptyList())
    }

    @Synchronized
    private fun saveLedger(userKey: String, records: List<GenerationRequestRecord>) {
        atomicWrite(ledgerFile(userKey), ledgerListAdapter.toJson(records))
    }

    @Synchronized
    fun hasPendingRequest(userKey: String): Boolean =
        loadLedger(userKey).any { it.statusEnum() == GenerationRequestStatus.PENDING }

    /**
     * Converts any leftover PENDING requests from a previous process crash/restart into
     * UNCERTAIN_INTERRUPTED. NEVER resumes or retries them automatically.
     */
    @Synchronized
    fun reconcileInterruptedRequests(userKey: String): GenerationRequestRecord? {
        val current = loadLedger(userKey)
        var interrupted: GenerationRequestRecord? = null
        val updated = current.map { rec ->
            if (rec.statusEnum() == GenerationRequestStatus.PENDING) {
                val fixed = rec.copy(
                    status = GenerationRequestStatus.UNCERTAIN_INTERRUPTED.name,
                    finishedAtMillis = System.currentTimeMillis(),
                    failureReason = "Previous generation request (${rec.requestId}) was interrupted before finishing. No automatic retry was sent."
                )
                interrupted = fixed
                fixed
            } else {
                rec
            }
        }
        if (interrupted != null) {
            saveLedger(userKey, updated)
            recordDiagnosticOutcome(
                userKey = userKey,
                requestId = interrupted.requestId,
                status = GenerationRequestStatus.UNCERTAIN_INTERRUPTED.name,
                resultCategory = "interrupted_no_retry"
            )
        }
        return interrupted
    }

    @Synchronized
    fun recordPendingRequest(record: GenerationRequestRecord) {
        val existing = loadLedger(record.userKey)
        saveLedger(record.userKey, listOf(record.copy(status = GenerationRequestStatus.PENDING.name)) + existing.take(49))
    }

    @Synchronized
    fun completeRequest(
        userKey: String,
        requestId: String,
        status: GenerationRequestStatus,
        scenarioId: String? = null,
        failureReason: String? = null
    ) {
        val updated = loadLedger(userKey).map { rec ->
            if (rec.requestId == requestId) {
                rec.copy(
                    status = status.name,
                    finishedAtMillis = System.currentTimeMillis(),
                    scenarioId = scenarioId ?: rec.scenarioId,
                    failureReason = failureReason
                )
            } else {
                rec
            }
        }
        saveLedger(userKey, updated)
    }

    // --- Immutable Accepted Scenario Snapshots ---
    private fun snapshotFile(scenarioId: String): File =
        File(snapshotsDir, "${safeKey(scenarioId)}.json")

    @Synchronized
    fun snapshotExists(scenarioId: String): Boolean = snapshotFile(scenarioId).exists()

    /**
     * Persists a validated scenario snapshot ONCE. Refuses to overwrite any existing scenario.
     */
    @Synchronized
    fun saveImmutableSnapshot(
        pkg: ScenarioPackage,
        meta: GeneratedScenarioMeta
    ): Boolean {
        val target = snapshotFile(pkg.id)
        if (target.exists()) {
            return false // Strict immutability: never overwrite an existing project
        }
        val json = ScenarioPackageValidator.serialize(pkg)
        atomicWrite(target, json)

        val currentMeta = listUserScenarios(meta.ownerUserKey)
        val updatedMeta = listOf(meta) + currentMeta.filterNot { it.scenarioId == meta.scenarioId }
        atomicWrite(File(metaDir, "${safeKey(meta.ownerUserKey)}_index.json"), metaListAdapter.toJson(updatedMeta))
        return true
    }

    @Synchronized
    fun loadSnapshot(scenarioId: String): ScenarioValidationResult {
        val file = snapshotFile(scenarioId)
        if (!file.exists()) {
            return ScenarioValidationResult.Invalid(listOf("Saved scenario '$scenarioId' was not found offline."))
        }
        return ScenarioPackageValidator.parseAndValidate(file.readText(Charsets.UTF_8))
    }

    @Synchronized
    fun listUserScenarios(userKey: String): List<GeneratedScenarioMeta> {
        val file = File(metaDir, "${safeKey(userKey)}_index.json")
        if (!file.exists()) return emptyList()
        return runCatching {
            metaListAdapter.fromJson(file.readText(Charsets.UTF_8)).orEmpty()
        }.getOrDefault(emptyList())
    }

    // --- Per-Owner, Per-Project Progress Storage ---
    fun progressFile(userKey: String, scenarioId: String): File =
        File(progressDir, "${safeKey(userKey)}_${safeKey(scenarioId)}.json")

    @Synchronized
    fun loadProgressJson(userKey: String, scenarioId: String): String? {
        val file = progressFile(userKey, scenarioId)
        return if (file.exists()) file.readText(Charsets.UTF_8) else null
    }

    @Synchronized
    fun saveProgressJson(userKey: String, scenarioId: String, json: String) {
        atomicWrite(progressFile(userKey, scenarioId), json)
    }

    // --- Privacy-Safe Diagnostic Call Counter (metadata only) ---
    private fun diagnosticsFile(userKey: String): File =
        File(diagnosticsDir, "${safeKey(userKey)}_diag.json")

    @Synchronized
    fun loadDiagnostics(userKey: String): GenerationDiagnostics {
        val file = diagnosticsFile(userKey)
        if (!file.exists()) return GenerationDiagnostics()
        return runCatching {
            diagnosticsAdapter.fromJson(file.readText(Charsets.UTF_8)) ?: GenerationDiagnostics()
        }.getOrDefault(GenerationDiagnostics())
    }

    @Synchronized
    fun saveDiagnostics(userKey: String, diagnostics: GenerationDiagnostics) {
        atomicWrite(diagnosticsFile(userKey), diagnosticsAdapter.toJson(diagnostics))
    }

    @Synchronized
    fun recordProviderCallStart(userKey: String, requestId: String): GenerationDiagnostics {
        val current = loadDiagnostics(userKey)
        val updated = current.copy(
            persistedProviderCalls = current.persistedProviderCalls + 1,
            lastRequestId = requestId,
            lastStatus = GenerationRequestStatus.PENDING.name,
            lastResultCategory = "in_progress",
            lastUpdatedAtMillis = System.currentTimeMillis()
        )
        saveDiagnostics(userKey, updated)
        return updated
    }

    @Synchronized
    fun recordDiagnosticOutcome(
        userKey: String,
        requestId: String?,
        status: String,
        resultCategory: String
    ): GenerationDiagnostics {
        val current = loadDiagnostics(userKey)
        val updated = current.copy(
            lastRequestId = requestId ?: current.lastRequestId,
            lastStatus = status,
            lastResultCategory = resultCategory,
            lastUpdatedAtMillis = System.currentTimeMillis()
        )
        saveDiagnostics(userKey, updated)
        return updated
    }
}
