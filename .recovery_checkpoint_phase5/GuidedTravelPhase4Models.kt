package com.example.data.model

/**
 * Pure local data models for Phase 4:
 * Adaptive Change (CR1), Delivery Kanban reuse, UAT (T1–T7), E10 Pilot Benefits, and Follow-Up.
 *
 * Strictly offline and isolated from Firestore, `analysisWorkspace`, AI Mentor, Phase 5 scoring,
 * and portfolio export.
 */

data class TravelScopeSnapshot(
    val versionNumber: Int,
    val approvedRequirementIds: List<String>,
    val capacityPoints: Int,
    val deliveryApproach: String,
    val approvalNote: String,
    val sponsorApproved: Boolean,
    val financeApproved: Boolean,
    val opsApproved: Boolean,
    val origin: String, // e.g. "Initial Stage 4 Review Approval" or "CR1 Approved Revision"
    val approvedAtMillis: Long = 0L
)

enum class TravelKanbanColumn(val label: String, val requiredEvidenceHint: String) {
    BACKLOG("Backlog", "Approved scope item ready for sprint start."),
    IN_PROGRESS("In Progress", "Sprint started, scope approved, and no unresolved blocking CR on this item."),
    TESTING_UAT("Testing / UAT", "Implementation summary recorded. Moving a card here does NOT count as a passed test."),
    DONE("Done", "All linked UAT tests verified Pass (including T3 retest if applicable) and no open blocker.")
}

data class TravelDeliveryCard(
    val requirementId: String,
    val title: String,
    val points: Int,
    val ownerId: String,
    val column: String = TravelKanbanColumn.BACKLOG.name,
    val evidenceNote: String = "",
    val linkedTestIds: List<String> = emptyList(),
    val reopenedByChangeId: String? = null,
    val versionIntroduced: Int = 1
) {
    fun columnEnum(): TravelKanbanColumn =
        TravelKanbanColumn.entries.firstOrNull { it.name == column } ?: TravelKanbanColumn.BACKLOG
}

enum class TravelChangeRecommendation(val label: String, val isSafePath: Boolean) {
    UNDECIDED("Select recommendation...", false),
    ACCEPT_AS_IS("Accept as requested (instant confirm & capture)", false),
    REVISE_WITH_SAFE_INTERIM("Revise: pending status & update time (no early capture)", true),
    DEFER("Defer until safe supplier lock mechanism exists", true),
    DECLINE("Decline instant confirmation; keep approved controls", true),
    ESCALATE("Escalate trade-off to Sponsor & Finance", true)
}

enum class TravelSponsorDecision(val label: String) {
    PENDING("Pending review"),
    REJECTED_UNSAFE("Refused — unsafe confirmation/capture"),
    APPROVED_REVISION("Approved revision (new scope version)"),
    DEFERRED("Deferred — approved scope unchanged"),
    REJECTED("Rejected — approved scope unchanged"),
    ESCALATED_HOLD("Held pending escalation — scope unchanged")
}

data class TravelChangeRecord(
    val id: String,
    val originalProposal: String,
    val learnerRecommendation: String,
    val learnerReasoning: String,
    val revisedProposal: String = "",
    val evidenceReviewed: List<String> = emptyList(),
    val affectedRequirementIds: List<String> = emptyList(),
    val r2DependencyNote: String = "",
    val tradeOffCustomers: String = "",
    val tradeOffPaymentRisk: String = "",
    val tradeOffCost: String = "",
    val tradeOffCapacity: String = "",
    val tradeOffTesting: String = "",
    val deliveryEstimate: String = "",
    val financeReview: String = "",
    val sponsorDecision: String = TravelSponsorDecision.PENDING.name,
    val sponsorDecisionNote: String = "",
    val appliedVersionNumber: Int? = null,
    val timestampMillis: Long = 0L
)

enum class TravelUatDecision(val label: String) {
    UNDECIDED("Choose result..."),
    PASS("Pass"),
    FAIL("Fail")
}

data class TravelUatTestAttempt(
    val testId: String,
    val requirementId: String,
    val scenario: String,
    val expected: String,
    val actual: String,
    val severity: String,
    val learnerDecision: String = TravelUatDecision.UNDECIDED.name,
    val discrepancyExplanation: String = "",
    val feedbackRevealed: Boolean = false,
    val feedbackNote: String = "",
    val defectReport: String = "",
    val correctionNote: String = "",
    val retestTriggered: Boolean = false,
    val retestActual: String? = null,
    val retestDecision: String = TravelUatDecision.UNDECIDED.name,
    val retestVerified: Boolean = false,
    val originalFailurePreserved: Boolean = false
)

data class TravelMetricComparisonRow(
    val id: String,
    val name: String,
    val baselineDisplay: String,
    val pilotDisplay: String,
    val targetDisplay: String,
    val deltaDisplay: String,
    val targetMet: Boolean
)

data class TravelPilotComparison(
    val headline: String,
    val targetsMetCount: Int,
    val totalTargetsCount: Int,
    val rows: List<TravelMetricComparisonRow>,
    val evidenceText: String,
    val causationDisclaimer: String
)

data class TravelKanbanMoveResult(
    val isAllowed: Boolean,
    val message: String,
    val requiredEvidence: String
)

data class TravelApproachSwitchAdvice(
    val currentApproach: DeliveryApproachChoice,
    val suggestedApproach: DeliveryApproachChoice,
    val explanation: String
)
