package com.example.data.model

/**
 * Scenario-Adaptive End-to-End Business Analysis Career Lifecycle:
 * Core Phases 1–6 cover the full BA journey on every generated project,
 * Phase 7 adapts dynamically to the project's industry domain (Fintech, HealthTech, Logistics, E-Commerce, SaaS, EdTech),
 * and Phase 8 unlocks automatically for complex Professional, Enterprise & Capstone scenarios.
 */
enum class BALifecyclePhase(
    val phaseNumber: Int,
    val title: String,
    val shortTitle: String,
    val mainQuestion: String,
    val officeTimeTag: String,
    val typicalOutputs: List<String>
) {
    PROBLEM_DISCOVERY(
        phaseNumber = 1,
        title = "Problem Discovery",
        shortTitle = "1. Discovery",
        mainQuestion = "What is wrong and why?",
        officeTimeTag = "09:00 · Ops & Data Desk",
        typicalOutputs = listOf("Funnel analysis", "5 Whys hypothesis", "Data critique", "Problem statement", "Sponsor charter")
    ),
    REQUIREMENTS_ELICITATION(
        phaseNumber = 2,
        title = "Requirements Elicitation",
        shortTitle = "2. Elicitation",
        mainQuestion = "What do stakeholders need?",
        officeTimeTag = "10:30 · Stakeholder Rooms",
        typicalOutputs = listOf("Power-Interest Grid", "RACI matrix", "FR & NFR catalogue", "MoSCoW", "RTM", "Scope & RAID Guard")
    ),
    STRATEGIC_BUSINESS_CASE(
        phaseNumber = 3,
        title = "Strategic Analysis & Business Case",
        shortTitle = "3. Strategy",
        mainQuestion = "Is the change worth doing?",
        officeTimeTag = "11:45 · Steering Committee",
        typicalOutputs = listOf("PESTEL", "SWOT", "Force Field Analysis", "Validated ROI model", "Go / No-Go Business Case")
    ),
    PROCESS_MODELLING(
        phaseNumber = 4,
        title = "Process Modelling",
        shortTitle = "4. BPMN",
        mainQuestion = "How should the process work?",
        officeTimeTag = "13:30 · Architecture Board",
        typicalOutputs = listOf("As-Is BPMN", "Bottleneck map", "To-Be BPMN", "Exception paths", "Engineering & Business sign-off")
    ),
    AGILE_SCRUM_EXECUTION(
        phaseNumber = 5,
        title = "Agile Scrum Execution",
        shortTitle = "5. Delivery",
        mainQuestion = "How will we deliver it?",
        officeTimeTag = "15:00 · Sprint Squad Room",
        typicalOutputs = listOf("Epics & 4 Cs stories", "Given/When/Then AC", "Backlog & Sprint rules", "UAT & Defect Log", "Rollback Gate")
    ),
    CHANGE_MANAGEMENT(
        phaseNumber = 6,
        title = "Change Management & Value",
        shortTitle = "6. Adoption",
        mainQuestion = "How will people adopt it & how is value measured?",
        officeTimeTag = "16:30 · Launch & Benefits",
        typicalOutputs = listOf("Impact assessment", "ADKAR plan", "Updated SOPs & training", "Post-launch KPIs", "Hypercare & Closure")
    ),
    DOMAIN_DATA_COMPLIANCE(
        phaseNumber = 7,
        title = "Domain Data, Risk & Compliance",
        shortTitle = "7. Domain",
        mainQuestion = "What industry regulations, data contracts & edge safeguards apply?",
        officeTimeTag = "17:15 · Risk & Data Review",
        typicalOutputs = listOf("Domain regulatory checklist", "Data contract & privacy guardrails", "Domain edge-case controls")
    ),
    ENTERPRISE_SCALE_GOVERNANCE(
        phaseNumber = 8,
        title = "Enterprise Integration & Scaling",
        shortTitle = "8. Scale",
        mainQuestion = "How do cross-team dependencies, vendor SLAs & cutover stay safe?",
        officeTimeTag = "18:00 · Program Governance",
        typicalOutputs = listOf("Cross-team dependency matrix", "Vendor SLA governance", "Cutover & business continuity plan")
    )
}

/**
 * Interactive micro-lab embedded directly inside each BA lifecycle step so users learn
 * by doing real company BA work rather than passively reading text.
 */
enum class InteractiveLabType {
    FUNNEL_INSPECTOR,
    FACT_VS_HYPOTHESIS,
    POWER_INTEREST_RACI,
    FR_NFR_CLASSIFIER,
    RTM_TRACEABILITY_CHECK,
    FORCE_FIELD_SLIDERS,
    ROI_FINANCE_LAB,
    BPMN_BOTTLENECK_MAP,
    UAT_DEFECT_TRIAGE,
    ADKAR_SOP_SWITCHER,
    POST_LAUNCH_KPI_DELTA,
    CHECKLIST_ARTIFACT
}

data class StepDecisionOption(
    val label: String,
    val isBestBaChoice: Boolean,
    val mentorFeedback: String,
    val redirectHint: String
)

data class StepDecisionChallenge(
    val prompt: String,
    val options: List<StepDecisionOption>
)

data class StepActionRedirect(
    val label: String,
    val target: ConfusionActionTarget,
    val prefillQuestion: String? = null
)

/**
 * A single interactable step within one of the 6 BA Lifecycle Phases.
 */
data class BALifecycleStep(
    val id: String,
    val stepCode: String,
    val phase: BALifecyclePhase,
    val title: String,
    val skillTag: String,
    val isAddedEnhancement: Boolean = false,
    val whenToUse: String,
    val companyMission: String,
    val deliverableOutput: String,
    val decisionChallenge: StepDecisionChallenge,
    val labType: InteractiveLabType,
    val labChecklistItems: List<String> = emptyList(),
    val reflectionPrompt: String,
    val reflectionStarter: String,
    val recommendedPersona: StakeholderPersona,
    val redirectActions: List<StepActionRedirect>,
    val xpReward: Int = 20
)

data class FunnelStageMetric(
    val stageName: String,
    val usersCount: Int,
    val dropPercentFromPrevious: Int,
    val isPrimaryBottleneck: Boolean
)

data class FactHypothesisItem(
    val id: String,
    val statement: String,
    val expectedCategory: String, // "Fact", "Hypothesis", or "Assumption"
    val explanation: String
)

data class FrNfrQuizItem(
    val id: String,
    val code: String,
    val requirementText: String,
    val isNonFunctional: Boolean,
    val reason: String
)

data class BpmnProcessNode(
    val stepNumber: Int,
    val asIsTitle: String,
    val isBottleneck: Boolean,
    val bottleneckNote: String,
    val toBeUpgrade: String
)

data class UatCaseItem(
    val id: String,
    val scenario: String,
    val expectedOutcome: String,
    val observedOutcome: String,
    val shouldFailAndLogDefect: Boolean,
    val defectGuidance: String
)

data class KpiDeltaItem(
    val metricName: String,
    val beforeLabel: String,
    val afterLabel: String,
    val beforeFraction: Float,
    val afterFraction: Float,
    val improvementBadge: String
)

data class BALifecycleProgressSnapshot(
    val activePhases: List<BALifecyclePhase> = BALifecyclePhase.entries.take(6),
    val totalSteps: Int,
    val completedStepsCount: Int,
    val answeredChallengesCount: Int,
    val bestDecisionsCount: Int,
    val baStreak: Int,
    val phaseCompletionMap: Map<BALifecyclePhase, Pair<Int, Int>>,
    val activeRecommendedPhase: BALifecyclePhase,
    val nextStep: BALifecycleStep?
) {
    val overallProgressFraction: Float
        get() = if (totalSteps == 0) 0f else completedStepsCount.toFloat() / totalSteps.toFloat()

    val isAllPhasesComplete: Boolean
        get() = totalSteps > 0 && completedStepsCount >= totalSteps
}

/**
 * Computed metrics for a transition from one funnel stage to the next.
 * Used for both percentage loss and absolute count loss comparisons (including ties).
 */
data class FunnelStageTransition(
    val stageIndex: Int,
    val fromStageName: String,
    val toStageName: String,
    val previousCount: Int,
    val currentCount: Int,
    val absoluteLoss: Int,
    val dropPercentTenths: Int
) {
    val dropPercent: Double
        get() = dropPercentTenths / 10.0

    val formattedDropPercent: String
        get() = "${dropPercentTenths / 10}.${dropPercentTenths % 10}%"
}

/**
 * Pure funnel comparison summary distinguishing percentage drop-off, absolute drop-off, and ties.
 */
data class FunnelComparisonSummary(
    val transitions: List<FunnelStageTransition>,
    val highestPercentDropIndices: List<Int>,
    val highestAbsoluteDropIndices: List<Int>,
    val maxPercentDropTenths: Int,
    val maxAbsoluteLoss: Int
) {
    val hasPercentTie: Boolean get() = highestPercentDropIndices.size > 1
    val hasAbsoluteTie: Boolean get() = highestAbsoluteDropIndices.size > 1
}

/**
 * Distinguishes funnel exit counts from elapsed step duration (time-to-complete).
 */
enum class FunnelTimingAnswer(val label: String) {
    PROVES_SLOWEST_STEP("Counts prove which step takes the longest time"),
    ONLY_SHOWS_DROP_OFF_NOT_DURATION("Counts only show where users leave, not how long a step takes"),
    SUM_OF_COUNTS("Adding stage counts reveals total processing time");

    companion object {
        fun fromKey(raw: String?): FunnelTimingAnswer? = entries.firstOrNull { it.name == raw }
    }
}

/**
 * Domain-layer validation outcome for the first discovery funnel exercise (p1_funnel).
 */
data class FunnelValidationResult(
    val isValid: Boolean,
    val isStageCorrect: Boolean,
    val isTimingCorrect: Boolean,
    val isObservationMeaningful: Boolean,
    val isEvidenceRequestMeaningful: Boolean,
    val guidingFeedback: String,
    val comparison: FunnelComparisonSummary
)

/**
 * Existing analysisWorkspace.lifecycleLabData keys for the funnel discovery exercise.
 * Reuses the existing map so no Firestore schema or rule changes are required.
 */
object FunnelLabKeys {
    const val SELECTED_STAGE = "funnel_selected_stage"
    const val OBSERVATION = "funnel_observation"
    const val EVIDENCE_REQUEST = "funnel_evidence_request"
    const val TIMING_ANSWER = "funnel_timing_answer"
    const val SUBMITTED = "funnel_submitted"
    const val ASSISTED = "funnel_assisted"
}

/**
 * One-shot completion event emitted ONLY on a genuine incomplete -> complete transition.
 */
data class LifecycleCompletionFeedback(
    val eventId: String,
    val projectId: String,
    val stepId: String,
    val stepCode: String,
    val stepTitle: String,
    val skillTag: String,
    val unlockedSummary: String,
    val xpAwarded: Int,
    val wasAssisted: Boolean = false
)
