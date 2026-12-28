package com.example.data.model

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Versioned schema DTOs for the standalone offline guided case study
 * (`app/src/main/assets/cases/travel_booking_v1.json`).
 *
 * Phase 2 visibility invariant:
 * Evidence with stage > 2 (E09, E10), `tests`, `metrics[].pilot`, and `outcome`
 * are parsed solely for schema/link validation and MUST NEVER be exposed in Stage 1 or Stage 2 UI.
 */
data class TravelCasePackage(
    val schemaVersion: Int,
    val id: String,
    val locale: String,
    val type: String,
    val difficulty: String,
    val company: TravelCompany,
    val title: String,
    val sponsor: TravelSponsor,
    val delivery: TravelDelivery,
    val metrics: List<TravelMetric>,
    val evidence: List<TravelEvidence>,
    val stakeholders: List<TravelStakeholder>,
    val discovery: TravelDiscovery,
    val process: TravelProcess? = null,
    val requirements: List<TravelRequirement> = emptyList(),
    val change: TravelChangeRequest? = null,
    val tests: List<TravelTestCase> = emptyList(),
    val outcome: TravelOutcome? = null,
    val requirementExercises: List<TravelRequirementExercise> = emptyList(),
    val businessCase: TravelBusinessCase? = null
)

data class TravelCompany(val name: String, val description: String)
data class TravelSponsor(val name: String, val role: String, val memo: String)
data class TravelDelivery(
    val approach: String,
    val context: String,
    val sprintGoal: String,
    val capacityPoints: Int,
    val changeAuthority: String,
    val businessAcceptanceOwner: String,
    val daysPerWeek: Int
)

data class TravelMetricValues(
    val count: Int? = null,
    val total: Int? = null,
    val checks: Int? = null,
    val minutesPerCheck: Int? = null
) {
    fun formatBaseline(unit: String): String = when {
        count != null && total != null && total > 0 -> {
            val pct = ((count.toLong() * 1000L + total / 2) / total)
            "$count / $total (${pct / 10}.${pct % 10}%)"
        }
        checks != null && minutesPerCheck != null ->
            "${checks * minutesPerCheck} $unit ($checks checks × $minutesPerCheck min)"
        count != null -> "$count $unit"
        else -> "Not yet measured"
    }
}

data class TravelMetric(
    val id: String,
    val name: String,
    val unit: String,
    val definition: String,
    val baseline: TravelMetricValues,
    val targetMax: Int,
    val pilot: TravelMetricValues? = null // HIDDEN in Phase 2
)

/**
 * Safe Stage 1/2 projection of [TravelMetric] that strips pilot values.
 */
data class TravelMetricBaselineView(
    val id: String,
    val name: String,
    val unit: String,
    val definition: String,
    val baselineLabel: String,
    val targetLabel: String
)

data class TravelEvidence(
    val id: String,
    val stage: Int,
    val source: String,
    val text: String
)

data class TravelDialogueNode(
    val id: String,
    val keywords: List<String>,
    val unlocks: String,
    val requires: String? = null,
    val reply: String? = null
)

data class TravelStakeholder(
    val id: String,
    val name: String,
    val role: String,
    val goal: String,
    val power: String,
    val interest: String,
    val conflict: String,
    val topic: String,
    val dialogue: List<TravelDialogueNode>
)

data class TravelHypothesis(
    val id: String,
    val claim: String,
    val supportedBy: List<String>,
    val limits: String? = null,
    val test: String
)

data class TravelContextFactor(
    val type: String,
    val example: String,
    val evidenceId: String? = null
)

data class TravelDiscovery(
    val hypotheses: List<TravelHypothesis>,
    val contextFactors: List<TravelContextFactor>
)

data class TravelProcessNode(
    val id: String,
    val lane: String,
    val label: String,
    val next: List<String> = emptyList(),
    val conditions: List<String> = emptyList()
)

data class TravelProcess(
    val asIs: List<TravelProcessNode> = emptyList(),
    val toBe: List<TravelProcessNode> = emptyList(),
    val modelTasks: List<TravelModelTask> = emptyList()
)

data class TravelRequirement(
    val id: String,
    val type: String,
    val priority: String,
    val points: Int,
    val owner: String,
    val title: String,
    val example: String,
    val sources: List<String> = emptyList(),
    val criteria: List<String> = emptyList(),
    val thresholdSource: String? = null
)

data class TravelChangeRequest(
    val id: String,
    val trigger: String,
    val request: String,
    val from: String,
    val tradeOff: String,
    val affected: List<String> = emptyList(),
    val evidence: List<String> = emptyList(),
    val acceptablePaths: List<String> = emptyList(),
    val unsafe: String = ""
)

data class TravelTestCase(
    val id: String,
    val requirement: String,
    val scenario: String,
    val expected: String,
    val actual: String,
    val retest: String? = null,
    val firstRun: String,
    val severity: String
)

data class TravelOutcome(
    val pilotCondition: String,
    val limits: String,
    val suggestedFollowUp: String
)

sealed interface TravelCaseLoadResult {
    data class Valid(val travelCase: TravelCasePackage) : TravelCaseLoadResult
    data class Invalid(val errors: List<String>) : TravelCaseLoadResult
}

/**
 * Validates the travel booking JSON structure and every cross-reference before allowing launch.
 */
object TravelCaseValidator {
    const val SUPPORTED_SCHEMA_VERSION = 1
    const val EXPECTED_CASE_ID = "travel-booking-01"
    const val MAX_PHASE2_EVIDENCE_STAGE = 2

    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(TravelCasePackage::class.java)

    fun parseAndValidate(rawJson: String?): TravelCaseLoadResult {
        if (rawJson.isNullOrBlank()) {
            return TravelCaseLoadResult.Invalid(listOf("Travel case asset file is missing or empty."))
        }
        val parsed = try {
            adapter.fromJson(rawJson)
        } catch (e: Exception) {
            return TravelCaseLoadResult.Invalid(
                listOf("Travel case JSON could not be parsed: ${e.message ?: "malformed JSON"}")
            )
        } ?: return TravelCaseLoadResult.Invalid(listOf("Travel case JSON decoded to null."))

        return validate(parsed)
    }

    fun validate(pkg: TravelCasePackage): TravelCaseLoadResult {
        val errors = mutableListOf<String>()

        if (pkg.schemaVersion != SUPPORTED_SCHEMA_VERSION) {
            errors += "Unsupported schemaVersion ${pkg.schemaVersion} (expected $SUPPORTED_SCHEMA_VERSION)."
        }
        if (pkg.id.isBlank()) errors += "Case id is blank."
        if (pkg.title.isBlank()) errors += "Case title is blank."
        if (pkg.company.name.isBlank()) errors += "Company name is blank."
        if (pkg.sponsor.memo.isBlank()) errors += "Sponsor memo is blank."
        if (pkg.metrics.isEmpty()) errors += "Case must define at least one metric."
        if (pkg.evidence.isEmpty()) errors += "Case must define at least one evidence item."
        if (pkg.stakeholders.size != 4) {
            errors += "Expected 4 stakeholders, found ${pkg.stakeholders.size}."
        }

        val evidenceIds = pkg.evidence.map { it.id }
        val evidenceSet = evidenceIds.toSet()
        if (evidenceIds.size != evidenceSet.size) errors += "Duplicate evidence IDs found."

        val stakeholderIds = pkg.stakeholders.map { it.id }
        val stakeholderSet = stakeholderIds.toSet()
        if (stakeholderIds.size != stakeholderSet.size) errors += "Duplicate stakeholder IDs found."

        val reqIds = pkg.requirements.map { it.id }
        val reqSet = reqIds.toSet()
        if (reqIds.size != reqSet.size) errors += "Duplicate requirement IDs found."

        val dialogueIds = pkg.stakeholders.flatMap { s -> s.dialogue.map { it.id } }
        val dialogueSet = dialogueIds.toSet()
        if (dialogueIds.size != dialogueSet.size) errors += "Duplicate dialogue node IDs found."

        // Validate stakeholder dialogue links
        pkg.stakeholders.forEach { s ->
            if (s.power.lowercase() !in setOf("high", "low")) {
                errors += "Stakeholder ${s.id} has invalid power '${s.power}'."
            }
            if (s.interest.lowercase() !in setOf("high", "low")) {
                errors += "Stakeholder ${s.id} has invalid interest '${s.interest}'."
            }
            s.dialogue.forEach { d ->
                if (d.unlocks !in evidenceSet) {
                    errors += "Dialogue ${d.id} unlocks missing evidence '${d.unlocks}'."
                }
                if (d.requires != null && d.requires !in dialogueSet) {
                    errors += "Dialogue ${d.id} requires missing dialogue node '${d.requires}'."
                }
                if (d.keywords.isEmpty()) {
                    errors += "Dialogue ${d.id} has no trigger keywords."
                }
            }
        }

        // Validate discovery links
        pkg.discovery.hypotheses.forEach { h ->
            h.supportedBy.forEach { evId ->
                if (evId !in evidenceSet) {
                    errors += "Hypothesis ${h.id} references missing evidence '$evId'."
                }
            }
        }
        pkg.discovery.contextFactors.forEach { cf ->
            if (cf.evidenceId != null && cf.evidenceId !in evidenceSet) {
                errors += "Context factor '${cf.type}' references missing evidence '${cf.evidenceId}'."
            }
        }

        // Validate downstream requirement/change/test links
        pkg.requirements.forEach { r ->
            if (r.owner !in stakeholderSet) {
                errors += "Requirement ${r.id} references missing owner '${r.owner}'."
            }
            r.sources.forEach { evId ->
                if (evId !in evidenceSet) {
                    errors += "Requirement ${r.id} references missing evidence '$evId'."
                }
            }
        }
        pkg.change?.let { cr ->
            cr.affected.forEach { reqId ->
                if (reqId !in reqSet) errors += "Change ${cr.id} references missing requirement '$reqId'."
            }
            cr.evidence.forEach { evId ->
                if (evId !in evidenceSet) errors += "Change ${cr.id} references missing evidence '$evId'."
            }
        }
        pkg.tests.forEach { t ->
            if (t.requirement !in reqSet) {
                errors += "Test ${t.id} references missing requirement '${t.requirement}'."
            }
        }

        return if (errors.isEmpty()) {
            TravelCaseLoadResult.Valid(pkg)
        } else {
            TravelCaseLoadResult.Invalid(errors)
        }
    }

    /**
     * Strictly hides Stage 3+ evidence (E09, E10), tests, pilot metrics, and outcome in Phase 2.
     */
    fun visibleEvidence(pkg: TravelCasePackage, maxStage: Int = MAX_PHASE2_EVIDENCE_STAGE): List<TravelEvidence> =
        pkg.evidence.filter { it.stage <= maxStage.coerceAtMost(MAX_PHASE2_EVIDENCE_STAGE) }

    /**
     * Phase 3 evidence helper: reveals Stage 3 trace evidence (E09) ONLY after the learner explicitly
     * inspects the booking trace in Stage 3. Stage 5 pilot evidence (E10) is NEVER exposed.
     */
    fun visibleEvidenceForPhase3(
        pkg: TravelCasePackage,
        bookingTraceInspected: Boolean
    ): List<TravelEvidence> {
        val cap = if (bookingTraceInspected) 3 else MAX_PHASE2_EVIDENCE_STAGE
        return pkg.evidence.filter { it.stage <= cap && !it.id.equals("E10", ignoreCase = true) }
    }

    /**
     * Phase 4 evidence helper: keeps E10 strictly hidden until the simulated business owner
     * accepts the release after T1–T7 and T3 retest pass.
     */
    fun visibleEvidenceForPhase4(
        pkg: TravelCasePackage,
        bookingTraceInspected: Boolean,
        businessAcceptanceSigned: Boolean
    ): List<TravelEvidence> {
        if (businessAcceptanceSigned) {
            return pkg.evidence.filter { it.stage <= 5 }
        }
        return visibleEvidenceForPhase3(pkg, bookingTraceInspected)
    }

    fun baselineMetrics(pkg: TravelCasePackage): List<TravelMetricBaselineView> =
        pkg.metrics.map { m ->
            TravelMetricBaselineView(
                id = m.id,
                name = m.name,
                unit = m.unit,
                definition = m.definition,
                baselineLabel = m.baseline.formatBaseline(m.unit),
                targetLabel = "Target: <= ${m.targetMax} ${m.unit}"
            )
        }
}

/**
 * Local Evidence & Notes drawer item categories.
 */
enum class EvidenceEntryType(val label: String) {
    FACT("Fact"),
    ASSUMPTION("Assumption"),
    OPEN_QUESTION("Open Question"),
    DECISION("Decision")
}

data class EvidenceNoteEntry(
    val id: String,
    val projectId: String,
    val entryType: EvidenceEntryType,
    val text: String,
    val source: String,
    val questionAsked: String = "",
    val evidenceId: String? = null,
    val createdAtMillis: Long = 0L
)

enum class PowerInterestQuadrant(val label: String, val guidance: String) {
    MANAGE_CLOSELY("Manage Closely", "High Power · High Interest"),
    KEEP_SATISFIED("Keep Satisfied", "High Power · Low Interest"),
    KEEP_INFORMED("Keep Informed", "Low Power · High Interest"),
    MONITOR("Monitor", "Low Power · Low Interest");

    companion object {
        fun expectedFor(stakeholder: TravelStakeholder): PowerInterestQuadrant = when {
            stakeholder.power.equals("high", true) && stakeholder.interest.equals("high", true) -> MANAGE_CLOSELY
            stakeholder.power.equals("high", true) -> KEEP_SATISFIED
            stakeholder.interest.equals("high", true) -> KEEP_INFORMED
            else -> MONITOR
        }

        fun fromKey(raw: String?): PowerInterestQuadrant? = entries.firstOrNull { it.name == raw }
    }
}

enum class TravelQuestionStyle(val label: String) {
    OPEN("Open question"),
    PROBING("Probing follow-up"),
    CLOSED("Closed confirmation"),
    LEADING("Leading assumption"),
    UNCLEAR("Needs clearer question")
}

data class TravelInterviewMessage(
    val id: String,
    val stakeholderId: String,
    val fromLearner: Boolean,
    val text: String,
    val questionStyle: TravelQuestionStyle? = null,
    val coachingNote: String? = null,
    val evidenceId: String? = null,
    val evidenceSource: String? = null,
    val questionTrigger: String? = null,
    val timestampMillis: Long = 0L
)

/**
 * Isolated per-user local state for the offline Travel Booking guided project.
 * NEVER stored in Firestore or the 12-field ProjectAnalysisWorkspace.
 */
data class TravelCaseUserProgress(
    val schemaVersion: Int = 1,
    val userKey: String = "guest",
    val caseId: String = TravelCaseValidator.EXPECTED_CASE_ID,
    val activeStage: Int = 1, // 1 = Discovery, 2 = Interviews
    // Stage 1 — Discovery drafts & completion
    val problemStatement: String = "",
    val affectedUsers: String = "",
    val selectedMeasureId: String = "",
    val proposedCause: String = "",
    val interviewPlan: String = "",
    val rootCauseMode: String = "5_WHYS", // "5_WHYS" or "FISHBONE"
    val rootCauseEntries: Map<String, String> = emptyMap(),
    val pestleAssignments: Map<String, String> = emptyMap(),
    val supportingEvidenceIdea: String = "",
    val challengingEvidenceIdea: String = "",
    val stage1Verified: Boolean = false,
    val stage1Assisted: Boolean = false,
    // Stage 2 — Stakeholder Interviews & Power/Interest Grid
    val selectedStakeholderId: String = "S1",
    val chatMessagesByStakeholder: Map<String, List<TravelInterviewMessage>> = emptyMap(),
    val unlockedDialogueIds: List<String> = emptyList(),
    val unlockedEvidenceIds: List<String> = emptyList(),
    val confirmedStakeholderIds: List<String> = emptyList(),
    val stakeholderSummaries: Map<String, String> = emptyMap(),
    val powerInterestPlacements: Map<String, String> = emptyMap(),
    val stage2Verified: Boolean = false,
    val stage2Assisted: Boolean = false,
    // Evidence & Notes drawer
    val notesAndEvidence: List<EvidenceNoteEntry> = emptyList(),
    // Duplicate XP prevention
    val awardedMilestoneIds: List<String> = emptyList(),
    val lastUpdatedMillis: Long = 0L,

    // --- Phase 3 / Stage 3: Process Modelling (all defaulted for Phase 2 save compatibility) ---
    val processInvestigationPlan: String = "",
    val selectedProcessModel: String = "",
    val processModelJustification: String = "",
    val asIsSteps: List<TravelEditableProcessStep> = emptyList(),
    val asIsVersion: Int = 1,
    val bookingTraceInspected: Boolean = false,
    val waitingVsWorkAnswer: String = TraceInterpretationChoice.UNDECIDED.name,
    val traceIsAverageAnswer: String = TraceSampleChoice.UNDECIDED.name,
    val toBeSteps: List<TravelEditableProcessStep> = emptyList(),
    val toBeCopiedFromAsIs: Boolean = false,
    val toBeVersion: Int = 1,
    val handlesSupplierDelay: Boolean = false,
    val handlesMissingAllocation: Boolean = false,
    val handlesPaymentFailure: Boolean = false,
    val paymentCaptureRule: String = PaymentCaptureRule.UNDECIDED.name,
    val supplierLockAssumption: String = SupplierLockAssumption.UNDECIDED.name,
    val processRevisionNotes: String = "",
    val selectedBusinessOptionId: String = "",
    val proposedMinutesSavedPerCheck: String = "",
    val businessCaseAssumptions: String = "",
    val businessCaseCostAndRisk: String = "",
    val businessCaseTestPlan: String = "",
    val stage3Verified: Boolean = false,
    val stage3Assisted: Boolean = false,

    // --- Phase 3 / Stage 4: Requirements, Traceability, Prioritisation & Delivery ---
    val currentStatementIndex: Int = 0,
    val statementAttempts: Map<String, TravelStatementAttempt> = emptyMap(),
    val selectedRequirementModel: String = "",
    val requirementModelJustification: String = "",
    val builtRequirementModelText: String = "",
    val traceabilityLinks: List<TravelTraceabilityLink> = emptyList(),
    val moscowChoices: Map<String, String> = emptyMap(),
    val valueEffortChoices: Map<String, String> = emptyMap(),
    val kanoChoices: Map<String, String> = emptyMap(),
    val selectedSprintRequirementIds: List<String> = emptyList(),
    val capacityJustification: String = "",
    val deliveryApproach: String = DeliveryApproachChoice.UNDECIDED.name,
    val deliveryApproachJustification: String = "",
    val stage4Verified: Boolean = false,
    val stage4Assisted: Boolean = false,

    // --- Change / revision tracking (preserves earlier versions; flags only affected items) ---
    val affectedReviewFlags: List<String> = emptyList(),
    val decisionHistory: List<TravelDecisionRevision> = emptyList(),

    // --- Phase 4: Adaptive Change (CR1), Delivery Kanban, UAT (T1–T7), E10 Pilot & Follow-Up ---
    // All defaulted so Phase 2 & Phase 3 saves reopen cleanly without resetting progress or 170 XP.
    val scopeApproved: Boolean = false,
    val approvedScopeVersion: Int = 0,
    val approvedScopeHistory: List<TravelScopeSnapshot> = emptyList(),
    val scopeApprovalNote: String = "",
    val sponsorApprovalChecked: Boolean = false,
    val financeApprovalChecked: Boolean = false,
    val opsApprovalChecked: Boolean = false,
    val sprintStarted: Boolean = false,
    val deliveryCards: List<TravelDeliveryCard> = emptyList(),

    // CR1
    val cr1Triggered: Boolean = false,
    val cr1InitialRecommendation: String = TravelChangeRecommendation.UNDECIDED.name,
    val cr1InitialReasoning: String = "",
    val cr1OptionsUnlocked: Boolean = false,
    val cr1InspectedEvidenceIds: List<String> = emptyList(),
    val cr1AffectedReqIds: List<String> = emptyList(),
    val cr1R2DependencyNote: String = "",
    val cr1TradeOffCustomers: String = "",
    val cr1TradeOffPaymentRisk: String = "",
    val cr1TradeOffCost: String = "",
    val cr1TradeOffCapacity: String = "",
    val cr1TradeOffTesting: String = "",
    val cr1RevisedProposal: String = "",
    val cr1SponsorDecision: String = "",
    val cr1DecisionHistory: List<TravelChangeRecord> = emptyList(),
    val cr1Resolved: Boolean = false,

    // Approach switch prompt (never auto-switches)
    val approachSwitchPrompted: Boolean = false,
    val approachSwitchDecisionMade: Boolean = false,

    // UAT (T1–T7) & Business Acceptance
    val uatAttempts: Map<String, TravelUatTestAttempt> = emptyMap(),
    val businessAcceptanceSigned: Boolean = false,
    val businessAcceptanceNote: String = "",
    val businessAcceptanceOwner: String = "",
    val stage5DeliveryVerified: Boolean = false,

    // E10 Pilot Results & Benefits (locked until businessAcceptanceSigned == true)
    val pilotUnlocked: Boolean = false,
    val learnerM1BaselinePct: String = "",
    val learnerM1PilotPct: String = "",
    val learnerM1GapPoints: String = "",
    val learnerM2BaselineMins: String = "",
    val learnerM2PilotMins: String = "",
    val learnerM3PilotCount: String = "",
    val learnerPilotInterpretation: String = "",
    val pilotComparisonRevealed: Boolean = false,
    val benefitsVerified: Boolean = false,

    // Same-project Follow-Up Investigation
    val followUpQuestion: String = "",
    val followUpEvidenceNeeded: String = "",
    val followUpOwner: String = "",
    val followUpReviewWhen: String = "",
    val followUpHintsShown: Boolean = false,
    val followUpOpened: Boolean = false,
    val phase4Assisted: Boolean = false,
    val phase4Completed: Boolean = false,
    val lastNextTaskReason: String = "",

    // --- Phase 5: Skills Debrief, Self-Review, Privacy-Safe Portfolio & Transfer Diagnostic ---
    // Defaulted so older saves load cleanly with recordHasIndependenceMetadata = false.
    val recordHasIndependenceMetadata: Boolean = false,
    val baAcceptanceRecommendation: String = TravelBaAcceptanceRecommendation.UNDECIDED.name,
    val baAcceptanceReasoning: String = "",
    val selfReviewChoices: Map<String, String> = emptyMap(),
    val debriefVisited: Boolean = false,
    val portfolioLastSavedAtMillis: Long = 0L,

    // Separate Transfer Diagnostic Case (Meadowbrook Outpatient Clinic)
    val transferTargetPillarId: String = "",
    val transferChoice: String = TravelTransferActionChoice.UNDECIDED.name,
    val transferReasoning: String = "",
    val transferHintsShown: Boolean = false,
    val transferCompleted: Boolean = false,
    val transferResultSafe: Boolean = false,
    val transferFeedbackNote: String = ""
)

data class TravelMilestoneEvent(
    val eventId: String,
    val milestoneId: String,
    val title: String,
    val skillPractised: String,
    val nextTaskLabel: String,
    val xpAwarded: Int,
    val wasAssisted: Boolean
)
