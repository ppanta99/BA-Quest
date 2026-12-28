package com.example.data.model

/**
 * Pure local models for Phase 5:
 * Skills assessment (8 bundled rubric checks), separate debrief outcomes, privacy-safe portfolio
 * summary export, and the separate offline transfer diagnostic case.
 *
 * Strictly offline and isolated from Firestore, Auth, `analysisWorkspace`, AI Mentor, XP/badges,
 * and the career roadmap.
 */

enum class TravelRubricScore(val code: Int?, val label: String) {
    NOT_ASSESSED(null, "Not assessed"),
    ZERO(0, "0 · Missing or unsafe"),
    ONE(1, "1 · Partial or completed with support"),
    TWO(2, "2 · Independently demonstrated with evidence")
}

enum class TravelIndependenceStatus(val label: String) {
    INDEPENDENT("Independent attempt"),
    ASSISTED_WITH_EXAMPLE("Assisted (worked example shown)"),
    GUIDED_QUESTION_ONLY("Guiding question only (not penalised)"),
    NOT_RECORDED("Independence not recorded")
}

enum class TravelSelfReviewChoice(val label: String) {
    NOT_REVIEWED("Not self-reviewed"),
    MET_WITH_EVIDENCE("Self-review: Clear & evidenced"),
    PARTIAL("Self-review: Partly clear"),
    NEEDS_WORK("Self-review: Needs revision")
}

enum class TravelBaAcceptanceRecommendation(val label: String) {
    UNDECIDED("Select BA recommendation..."),
    RECOMMEND_ACCEPT("Recommend acceptance (conditions met)"),
    RECOMMEND_REJECT("Recommend rejection / hold (blockers open)")
}

data class TravelRubricCheckResult(
    val checkId: String,
    val pillarId: String,
    val pillarName: String,
    val criterion: String,
    val score: TravelRubricScore,
    val isAssessed: Boolean,
    val independenceStatus: TravelIndependenceStatus,
    val learnerAction: String,
    val supportingEvidence: String,
    val whyResult: String,
    val firstAttemptNote: String,
    val assistanceUsed: String,
    val revisionNote: String,
    val selfReviewPrompt: String,
    val realBaRoleMeaning: String
)

data class TravelSkillDebrief(
    val checks: List<TravelRubricCheckResult>,
    val assessedCount: Int,
    val totalChecks: Int,
    val isCompleteAssessment: Boolean,
    val strengthHeadline: String,
    val gapHeadline: String,
    val recommendedPracticeTask: String,
    val recommendedPillarId: String,
    val deliveryOutcomeTitle: String,
    val deliveryOutcomeDetail: String,
    val businessOutcomeTitle: String,
    val businessOutcomeDetail: String,
    val whyAbandonmentMissed: String,
    val followUpSummary: String,
    val causationCaution: String
)

data class TravelBaLevelComplexity(
    val level: String,
    val complexityFocus: String,
    val exampleShift: String
)

/**
 * Separate offline Transfer Diagnostic Case (Healthcare Outpatient Intake).
 * Intentionally less guided, conflicting evidence, different industry, separate from travel project.
 */
data class TravelTransferEvidenceItem(
    val id: String,
    val source: String,
    val text: String
)

enum class TravelTransferActionChoice(val label: String, val isSafeAndEvidenced: Boolean) {
    UNDECIDED("Select your decision...", false),
    AUTO_SEND_FULL_DETAILS("Send full appointment & clinic reason by SMS immediately", false),
    MINIMAL_PROMPT_WITH_LINK("Send neutral reminder without health details; require verified portal check", true),
    STOP_ALL_REMINDERS("Stop all appointment reminders completely", false),
    ESCALATE_WITH_OPTIONS("Document conflict, hold full-detail SMS, and escalate options to Privacy & Ops", true)
}

data class TravelTransferComparison(
    val canCompare: Boolean,
    val summary: String,
    val earlierAttemptLabel: String,
    val transferAttemptLabel: String
)
