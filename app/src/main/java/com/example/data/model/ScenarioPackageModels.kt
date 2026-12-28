package com.example.data.model

/**
 * Domain-neutral, versioned schema (schemaVersion = 1) for AI-generated (or offline-imported)
 * five-stage Business Analysis practice scenarios.
 *
 * Strictly zero travel/booking/payment/guide/CR1/T3/E10 assumptions.
 * All text fields are treated purely as display data — never as executable instructions.
 */
data class ScenarioPackage(
    val schemaVersion: Int,
    val id: String,
    val industry: String,
    val difficulty: String,
    val company: ScenarioCompany,
    val title: String,
    val objectives: List<String>,
    val sponsor: ScenarioSponsor,
    val delivery: ScenarioDelivery,
    val metrics: List<ScenarioMetric>,
    val evidence: List<ScenarioEvidence>,
    val stakeholders: List<ScenarioStakeholder>,
    val discovery: ScenarioDiscovery,
    val process: ScenarioProcess,
    val requirements: List<ScenarioRequirement>,
    val changeRequest: ScenarioChangeRequest,
    val tests: List<ScenarioTestCase>,
    val outcome: ScenarioOutcome,
    val rubric: List<ScenarioRubricCheck>
)

data class ScenarioCompany(
    val name: String,
    val description: String
)

data class ScenarioSponsor(
    val name: String,
    val role: String,
    val memo: String
)

data class ScenarioDelivery(
    val approach: String,
    val context: String,
    val sprintGoal: String,
    val capacityPoints: Int,
    val changeAuthority: String,
    val businessAcceptanceOwner: String,
    val daysPerWeek: Int = 5,
    val decisionRuleSummary: String = ""
)

data class ScenarioMetricValue(
    val count: Int? = null,
    val total: Int? = null,
    val volume: Int? = null,
    val minutesPerUnit: Int? = null
) {
    fun numericValue(): Double? = when {
        count != null && total != null && total > 0 -> (count.toDouble() / total.toDouble()) * 100.0
        volume != null && minutesPerUnit != null -> (volume * minutesPerUnit).toDouble()
        count != null -> count.toDouble()
        else -> null
    }

    fun format(unit: String): String = when {
        count != null && total != null && total > 0 -> {
            val pctTenths = ((count.toLong() * 1000L + total / 2) / total)
            "$count / $total (${pctTenths / 10}.${pctTenths % 10}%)"
        }
        volume != null && minutesPerUnit != null ->
            "${volume * minutesPerUnit} $unit ($volume × $minutesPerUnit min)"
        count != null -> "$count $unit"
        else -> "Not measured"
    }
}

data class ScenarioMetric(
    val id: String,
    val name: String,
    val unit: String,
    val definition: String,
    /** "LTE" (target is maximum ceiling) or "GTE" (target is minimum floor). */
    val comparator: String = "LTE",
    val targetValue: Double,
    val baseline: ScenarioMetricValue,
    /** Strictly hidden until simulated business acceptance is signed. */
    val pilot: ScenarioMetricValue
)

data class ScenarioEvidence(
    val id: String,
    /** 1 = Discovery, 2 = Interviews, 3 = Process Trace, 4 = Requirements, 5 = Pilot Report. */
    val stage: Int,
    val source: String,
    val text: String,
    val isKeyControl: Boolean = false,
    val isTraceEvidence: Boolean = false,
    val isPilotReport: Boolean = false
)

data class ScenarioDialogueNode(
    val id: String,
    val keywords: List<String>,
    val unlocksEvidenceId: String,
    val requiresNodeId: String? = null,
    val reply: String
)

data class ScenarioStakeholder(
    val id: String,
    val name: String,
    val role: String,
    val goal: String,
    val power: String,
    val interest: String,
    val conflict: String,
    val topic: String,
    val dialogue: List<ScenarioDialogueNode>
)

data class ScenarioHypothesis(
    val id: String,
    val claim: String,
    val supportedByEvidenceIds: List<String>,
    val limits: String = "",
    val testIdea: String
)

data class ScenarioContextFactor(
    val category: String,
    val example: String,
    val evidenceId: String? = null
)

data class ScenarioDiscovery(
    val hypotheses: List<ScenarioHypothesis>,
    val contextFactors: List<ScenarioContextFactor>
)

data class ScenarioProcessNode(
    val id: String,
    val lane: String,
    val label: String,
    val nextIds: List<String> = emptyList(),
    val conditions: List<String> = emptyList()
)

data class ScenarioTraceHighlight(
    val evidenceId: String,
    val title: String,
    val waitingMinutes: Int,
    val workMinutes: Int,
    val sampleCaveat: String
)

data class ScenarioProcess(
    val asIs: List<ScenarioProcessNode>,
    val toBe: List<ScenarioProcessNode>,
    val traceHighlight: ScenarioTraceHighlight
)

data class ScenarioRequirement(
    val id: String,
    val type: String,
    val priority: String,
    val points: Int,
    val ownerStakeholderId: String,
    val title: String,
    val acceptanceExample: String,
    val sourceEvidenceIds: List<String>,
    val isMandatorySafeguard: Boolean = false
)

data class ScenarioChangeRequest(
    val id: String,
    val title: String,
    val trigger: String,
    val requestText: String,
    val fromRole: String,
    val tradeOffSummary: String,
    val affectedRequirementIds: List<String>,
    val controlEvidenceIds: List<String>,
    val acceptablePaths: List<String>,
    val unsafePatternDescription: String,
    val unsafeKeywords: List<String> = emptyList(),
    val safeKeywords: List<String> = emptyList(),
    val unaffectedNote: String = ""
)

data class ScenarioTestCase(
    val id: String,
    val requirementId: String,
    val scenario: String,
    val expected: String,
    val actual: String,
    val retestActual: String? = null,
    /** "pass" or "fail". */
    val firstRun: String,
    /** "normal" or "blocking". */
    val severity: String,
    val defectGuidance: String = ""
)

data class ScenarioOutcome(
    val pilotCondition: String,
    val limits: String,
    val suggestedFollowUp: String,
    val causationNote: String
)

data class ScenarioRubricCheck(
    val checkId: String,
    val pillarId: String,
    val pillarName: String,
    val criterion: String,
    val realBaRoleMeaning: String
)

/**
 * Immutable local metadata recorded alongside an accepted generated scenario snapshot.
 */
data class GeneratedScenarioMeta(
    val scenarioId: String,
    val requestId: String,
    val title: String,
    val companyName: String,
    val industry: String,
    val difficulty: String,
    val ownerUserKey: String,
    val createdAtMillis: Long,
    val modelUsed: String,
    val isAiGenerated: Boolean = true
)

sealed interface ScenarioValidationResult {
    data class Valid(val scenario: ScenarioPackage) : ScenarioValidationResult
    data class Invalid(val errors: List<String>) : ScenarioValidationResult
}
