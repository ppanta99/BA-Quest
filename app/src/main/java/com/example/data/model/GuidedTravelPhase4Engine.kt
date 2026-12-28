package com.example.data.model

/**
 * Pure domain engine for Phase 4:
 * Adaptive Change (CR1), Delivery Kanban rules, UAT (T1–T7), E10 Pilot Benefits, and Follow-Up.
 *
 * Guarantees:
 * - Zero AI or network calls.
 * - Zero automatic switching of delivery approach on a wrong answer.
 * - Unsafe instant confirmation / premature payment capture can NEVER be approved.
 * - Rejected or deferred CR1 leaves the approved scope version unchanged.
 * - Only an approved safe revision creates a new version and selectively reopens affected work.
 * - T3 blocks release acceptance until defect report, correction, and separate retest pass,
 *   preserving the original failure record.
 * - E10, pilot metrics, and final outcomes stay strictly inaccessible until business acceptance.
 * - Phase 4 XP is tracked separately from the 170 XP earned in Stages 1–4.
 */
object GuidedTravelPhase4Engine {

    const val MILESTONE_P4_SCOPE_APPROVED = "travel_p4_scope_approved"
    const val MILESTONE_P4_CR1_RESOLVED = "travel_p4_cr1_resolved"
    const val MILESTONE_P4_UAT_ACCEPTED = "travel_p4_uat_accepted"
    const val MILESTONE_P4_BENEFITS_FOLLOWUP = "travel_p4_benefits_followup"

    const val XP_SCOPE_APPROVED = 20
    const val XP_CR1_RESOLVED = 30
    const val XP_UAT_ACCEPTED = 40
    const val XP_BENEFITS_FOLLOWUP = 30

    const val PILOT_HEADLINE = "Delivery accepted · Two of three business targets met."

    private val phase1To3MilestoneXp = mapOf(
        GuidedTravelDialogueEngine.MILESTONE_STAGE1_DISCOVERY to GuidedTravelDialogueEngine.STAGE1_XP,
        GuidedTravelDialogueEngine.MILESTONE_STAGE2_INTERVIEWS to GuidedTravelDialogueEngine.STAGE2_XP,
        GuidedTravelStage3Engine.MILESTONE_STAGE3_PROCESS to GuidedTravelStage3Engine.STAGE3_XP,
        GuidedTravelStage4Engine.MILESTONE_STAGE4_REQUIREMENTS to GuidedTravelStage4Engine.STAGE4_XP
    )

    private val phase4MilestoneXp = mapOf(
        MILESTONE_P4_SCOPE_APPROVED to XP_SCOPE_APPROVED,
        MILESTONE_P4_CR1_RESOLVED to XP_CR1_RESOLVED,
        MILESTONE_P4_UAT_ACCEPTED to XP_UAT_ACCEPTED,
        MILESTONE_P4_BENEFITS_FOLLOWUP to XP_BENEFITS_FOLLOWUP
    )

    fun stage1To4XpEarned(awardedMilestoneIds: List<String>): Int =
        awardedMilestoneIds.distinct().sumOf { phase1To3MilestoneXp[it] ?: 0 }

    fun phase4XpEarned(awardedMilestoneIds: List<String>): Int =
        awardedMilestoneIds.distinct().sumOf { phase4MilestoneXp[it] ?: 0 }

    private fun wordCount(text: String): Int =
        text.trim()
            .split(Regex("\\s+"))
            .map { tok -> tok.filter { it.isLetterOrDigit() } }
            .count { it.length >= 2 }

    fun validateScopeApproval(
        pkg: TravelCasePackage,
        progress: TravelCaseUserProgress
    ): List<String> {
        val issues = mutableListOf<String>()
        if (!progress.stage4Verified) {
            issues += "Verify Stage 4 requirements before approving delivery scope."
        }
        val capacity = GuidedTravelStage4Engine.calculateCapacity(pkg, progress.selectedSprintRequirementIds)
        if (progress.selectedSprintRequirementIds.isEmpty()) {
            issues += "Select at least the Must requirements for the approved sprint scope."
        } else {
            if (capacity.isOverCapacity) issues += capacity.statusLabel
            if (capacity.missingMustSafeguards.isNotEmpty()) {
                issues += "Cannot approve unsafe scope missing ${capacity.missingMustSafeguards.joinToString(", ")}."
            }
        }
        if (!progress.sponsorApprovalChecked) {
            issues += "Record simulated Sponsor (Sam Cooper) approval."
        }
        if (!progress.financeApprovalChecked) {
            issues += "Record simulated Finance Manager (Maya Green) payment-control approval."
        }
        if (!progress.opsApprovalChecked) {
            issues += "Record simulated Travel Operations Lead (Asha Patel) review."
        }
        if (wordCount(progress.scopeApprovalNote) < 4) {
            issues += "Write a short approval note summarising scope, capacity, and open risks."
        }
        return issues
    }

    fun buildInitialDeliveryCards(
        pkg: TravelCasePackage,
        approvedIds: List<String>,
        versionNumber: Int
    ): List<TravelDeliveryCard> {
        val testsByReq = pkg.tests.groupBy { it.requirement }
        val reqById = pkg.requirements.associateBy { it.id }
        return approvedIds.distinct().mapNotNull { id ->
            val req = reqById[id] ?: return@mapNotNull null
            TravelDeliveryCard(
                requirementId = req.id,
                title = req.title,
                points = req.points,
                ownerId = req.owner,
                column = TravelKanbanColumn.BACKLOG.name,
                evidenceNote = "",
                linkedTestIds = testsByReq[req.id].orEmpty().map { it.id },
                reopenedByChangeId = null,
                versionIntroduced = versionNumber
            )
        }
    }

    fun initialUatAttempts(pkg: TravelCasePackage): Map<String, TravelUatTestAttempt> =
        pkg.tests.associate { test ->
            test.id to TravelUatTestAttempt(
                testId = test.id,
                requirementId = test.requirement,
                scenario = test.scenario,
                expected = test.expected,
                actual = test.actual,
                severity = test.severity
            )
        }

    fun validateKanbanMove(
        card: TravelDeliveryCard,
        targetColumn: TravelKanbanColumn,
        progress: TravelCaseUserProgress
    ): TravelKanbanMoveResult {
        if (!progress.scopeApproved || !progress.sprintStarted) {
            return TravelKanbanMoveResult(
                isAllowed = false,
                message = "Approve scope and start the sprint before moving delivery cards.",
                requiredEvidence = "Simulated Sponsor, Finance, and Operations scope approval."
            )
        }

        val affectedByCr1 = progress.cr1AffectedReqIds.ifEmpty { listOf("R1", "R3", "R4") }
        if (progress.cr1Triggered && !progress.cr1Resolved && card.requirementId in affectedByCr1 &&
            (targetColumn == TravelKanbanColumn.TESTING_UAT || targetColumn == TravelKanbanColumn.DONE)
        ) {
            return TravelKanbanMoveResult(
                isAllowed = false,
                message = "CR1 is open and affects ${card.requirementId}. Assess impact and record Sponsor decision before advancing.",
                requiredEvidence = "Completed CR1 review with Finance & Sponsor decision."
            )
        }

        return when (targetColumn) {
            TravelKanbanColumn.BACKLOG -> TravelKanbanMoveResult(
                isAllowed = true,
                message = "${card.requirementId} returned to Backlog.",
                requiredEvidence = targetColumn.requiredEvidenceHint
            )
            TravelKanbanColumn.IN_PROGRESS -> TravelKanbanMoveResult(
                isAllowed = true,
                message = "${card.requirementId} moved to In Progress.",
                requiredEvidence = targetColumn.requiredEvidenceHint
            )
            TravelKanbanColumn.TESTING_UAT -> {
                if (wordCount(card.evidenceNote) < 3) {
                    TravelKanbanMoveResult(
                        isAllowed = false,
                        message = "Add a brief build/check note before moving ${card.requirementId} to Testing / UAT.",
                        requiredEvidence = "Implementation note (remember: moving a card never counts as a passed test)."
                    )
                } else {
                    TravelKanbanMoveResult(
                        isAllowed = true,
                        message = "${card.requirementId} moved to Testing / UAT. Run its UAT checks (${card.linkedTestIds.joinToString(", ")})—moving the card does NOT pass tests.",
                        requiredEvidence = targetColumn.requiredEvidenceHint
                    )
                }
            }
            TravelKanbanColumn.DONE -> {
                if (card.linkedTestIds.isNotEmpty()) {
                    val unpassed = card.linkedTestIds.filter { testId ->
                        val attempt = progress.uatAttempts[testId]
                        when {
                            attempt == null || !attempt.feedbackRevealed -> true
                            testId == "T3" -> !attempt.retestVerified
                            else -> attempt.learnerDecision != TravelUatDecision.PASS.name
                        }
                    }
                    if (unpassed.isNotEmpty()) {
                        val extra = if ("T3" in unpassed) {
                            " Blocking defect T3 requires a defect report, correction note, and separate passed retest—cannot override to Done."
                        } else {
                            ""
                        }
                        return TravelKanbanMoveResult(
                            isAllowed = false,
                            message = "${card.requirementId} cannot move to Done yet. Pending passed UAT checks: ${unpassed.joinToString(", ")}.$extra",
                            requiredEvidence = "All linked UAT checks verified Pass in Stage 6."
                        )
                    }
                }
                TravelKanbanMoveResult(
                    isAllowed = true,
                    message = "${card.requirementId} verified and moved to Done.",
                    requiredEvidence = targetColumn.requiredEvidenceHint
                )
            }
        }
    }

    fun canUnlockCr1Options(progress: TravelCaseUserProgress): Boolean =
        progress.cr1InitialRecommendation != TravelChangeRecommendation.UNDECIDED.name &&
            wordCount(progress.cr1InitialReasoning) >= 5

    fun validateCr1Submission(
        progress: TravelCaseUserProgress
    ): List<String> {
        val issues = mutableListOf<String>()
        if (!canUnlockCr1Options(progress)) {
            issues += "Give your initial recommendation and reasoning (at least 5 words) before reviewing options."
        }
        if ("E04" !in progress.cr1InspectedEvidenceIds || "E05" !in progress.cr1InspectedEvidenceIds) {
            issues += "Inspect both E04 (Finance rule) and E05 (legacy supplier API) before deciding CR1."
        }
        if (wordCount(progress.cr1TradeOffCustomers) < 3) issues += "Explain the customer trade-off."
        if (wordCount(progress.cr1TradeOffPaymentRisk) < 3) issues += "Explain the payment risk trade-off."
        if (wordCount(progress.cr1TradeOffCost) < 2) issues += "Explain the cost/refund impact."
        if (wordCount(progress.cr1TradeOffCapacity) < 2) issues += "Explain the sprint capacity impact."
        if (wordCount(progress.cr1TradeOffTesting) < 2) issues += "Explain the testing/retest impact."

        val rec = runCatching { TravelChangeRecommendation.valueOf(progress.cr1InitialRecommendation) }
            .getOrDefault(TravelChangeRecommendation.UNDECIDED)
        if (rec == TravelChangeRecommendation.REVISE_WITH_SAFE_INTERIM) {
            val lower = progress.cr1RevisedProposal.lowercase()
            val mentionsPending = lower.contains("pending") || lower.contains("update") || lower.contains("status")
            val protectsCapture = lower.contains("no capture") || lower.contains("not capture") ||
                lower.contains("authoris") || lower.contains("authoriz") || lower.contains("wait") || lower.contains("both")
            if (wordCount(progress.cr1RevisedProposal) < 5 || !mentionsPending || !protectsCapture) {
                issues += "In your revised proposal, state a pending status with next-update time and confirm funds are NOT captured until both allocations are recorded."
            }
        }
        return issues
    }

    data class Cr1SimulationOutcome(
        val sponsorDecision: TravelSponsorDecision,
        val deliveryEstimate: String,
        val financeReview: String,
        val sponsorDecisionNote: String,
        val createsNewVersion: Boolean,
        val reopenedRequirementIds: List<String>,
        val reopenedTestIds: List<String>
    )

    fun simulateCr1Governance(
        recommendation: TravelChangeRecommendation,
        hasR2Dependency: Boolean,
        pkg: TravelCasePackage
    ): Cr1SimulationOutcome {
        val baseAffected = pkg.change?.affected?.ifEmpty { listOf("R1", "R3", "R4") } ?: listOf("R1", "R3", "R4")
        val affected = if (hasR2Dependency) (baseAffected + "R2").distinct() else baseAffected
        val linkedTests = pkg.tests.filter { it.requirement in affected }.map { it.id }

        return when (recommendation) {
            TravelChangeRecommendation.ACCEPT_AS_IS, TravelChangeRecommendation.UNDECIDED ->
                Cr1SimulationOutcome(
                    sponsorDecision = TravelSponsorDecision.REJECTED_UNSAFE,
                    deliveryEstimate = "Lead Developer (Leo Brooks): Legacy API cannot lock vehicles/guides in real time (E05). Immediate confirmation risks double booking.",
                    financeReview = "Finance Manager (Maya Green): BLOCKED. Capturing funds before both allocations breaks mandatory control E04.",
                    sponsorDecisionNote = "Sponsor (Sam Cooper): Refused. Unsafe confirmation or premature capture cannot be approved. Revise to a safe option (pending status, defer, decline, or escalate).",
                    createsNewVersion = false,
                    reopenedRequirementIds = emptyList(),
                    reopenedTestIds = emptyList()
                )
            TravelChangeRecommendation.REVISE_WITH_SAFE_INTERIM ->
                Cr1SimulationOutcome(
                    sponsorDecision = TravelSponsorDecision.APPROVED_REVISION,
                    deliveryEstimate = "Lead Developer (Leo Brooks): Pending status + clear next-update copy adds ~1 pt wording/state refinement within existing R1/R3/R4 workflow. R2 prefill stays unaffected unless dependency noted.",
                    financeReview = "Finance Manager (Maya Green): Approved. Payment remains authorised only—no capture before vehicle and guide allocation (E04 preserved).",
                    sponsorDecisionNote = "Sponsor (Sam Cooper): Approved safe revision as a new scope version. Only affected items (${affected.joinToString(", ")}) and linked tests (${linkedTests.joinToString(", ")}) are reopened for verification.",
                    createsNewVersion = true,
                    reopenedRequirementIds = affected,
                    reopenedTestIds = linkedTests
                )
            TravelChangeRecommendation.DEFER ->
                Cr1SimulationOutcome(
                    sponsorDecision = TravelSponsorDecision.DEFERRED,
                    deliveryEstimate = "Lead Developer (Leo Brooks): Instant confirmation deferred until supplier platform offers real-time locking (R7 feasibility review).",
                    financeReview = "Finance Manager (Maya Green): Satisfied—existing E04 control stays intact.",
                    sponsorDecisionNote = "Sponsor (Sam Cooper): Deferred CR1. Approved v1 scope remains unchanged.",
                    createsNewVersion = false,
                    reopenedRequirementIds = emptyList(),
                    reopenedTestIds = emptyList()
                )
            TravelChangeRecommendation.DECLINE ->
                Cr1SimulationOutcome(
                    sponsorDecision = TravelSponsorDecision.REJECTED,
                    deliveryEstimate = "Lead Developer (Leo Brooks): No rework required. Keep serialised desk register flow (E05).",
                    financeReview = "Finance Manager (Maya Green): Satisfied—no premature capture risk introduced.",
                    sponsorDecisionNote = "Sponsor (Sam Cooper): Declined CR1. Approved v1 scope remains unchanged.",
                    createsNewVersion = false,
                    reopenedRequirementIds = emptyList(),
                    reopenedTestIds = emptyList()
                )
            TravelChangeRecommendation.ESCALATE ->
                Cr1SimulationOutcome(
                    sponsorDecision = TravelSponsorDecision.ESCALATED_HOLD,
                    deliveryEstimate = "Lead Developer (Leo Brooks): Technical constraint E05 documented for escalation pack.",
                    financeReview = "Finance Manager (Maya Green): Control E04 holds pending executive review.",
                    sponsorDecisionNote = "Sponsor (Sam Cooper): Escalation logged. Pending status remains enforced while alternatives are reviewed; approved scope unchanged.",
                    createsNewVersion = false,
                    reopenedRequirementIds = emptyList(),
                    reopenedTestIds = emptyList()
                )
        }
    }

    /**
     * Checks whether evidence (E04 financial control, E05 fixed supplier API, iterative testing)
     * suggests a Hybrid approach instead of pure Agile or pure Predictive.
     * NEVER switches automatically—returns advice for an explicit learner decision.
     */
    fun buildApproachSwitchAdvice(progress: TravelCaseUserProgress): TravelApproachSwitchAdvice? {
        val current = runCatching { DeliveryApproachChoice.valueOf(progress.deliveryApproach) }
            .getOrDefault(DeliveryApproachChoice.UNDECIDED)
        if (current == DeliveryApproachChoice.HYBRID || current == DeliveryApproachChoice.UNDECIDED) return null
        val explanation = when (current) {
            DeliveryApproachChoice.AGILE ->
                "Evidence E04 (Finance capture gate) and E05/E08 (fixed supplier contract) require formal upfront controls that pure rolling Agile may skip. Hybrid pairs formal payment/contract gates with short workflow iterations."
            DeliveryApproachChoice.PREDICTIVE ->
                "CR1 and the high payment-page abandonment suggest iterating quickly on customer messaging and prefill usability rather than waiting for one big launch. Hybrid keeps Finance gates fixed while iterating status flows."
            DeliveryApproachChoice.HYBRID, DeliveryApproachChoice.UNDECIDED -> return null
        }
        return TravelApproachSwitchAdvice(
            currentApproach = current,
            suggestedApproach = DeliveryApproachChoice.HYBRID,
            explanation = explanation
        )
    }

    fun evaluateUatFirstRun(
        test: TravelTestCase,
        decision: TravelUatDecision,
        explanation: String
    ): Pair<Boolean, String> {
        if (decision == TravelUatDecision.UNDECIDED) {
            return false to "Choose Pass or Fail before revealing feedback."
        }
        if (wordCount(explanation) < 3) {
            return false to "Explain the expected vs actual discrepancy (or match) in your own words first."
        }
        val expectedFail = test.firstRun.equals("fail", ignoreCase = true)
        val learnerMatches = (expectedFail && decision == TravelUatDecision.FAIL) ||
            (!expectedFail && decision == TravelUatDecision.PASS)

        val feedback = if (learnerMatches) {
            if (expectedFail) {
                "Correct—${test.id} is a BLOCKING FAIL. Expected '${test.expected}' but actual was '${test.actual}'. File a defect report, record the fix, and trigger a separate retest before acceptance."
            } else {
                "Correct—${test.id} passed (${test.actual})."
            }
        } else {
            if (expectedFail) {
                "Review carefully: ${test.id} MUST FAIL! Expected '${test.expected}', actual '${test.actual}'. Funds were captured while the guide was still pending, violating Finance rule E04."
            } else {
                "Compare expected vs actual for ${test.id}: Expected '${test.expected}' and actual was '${test.actual}', so this check passes."
            }
        }
        return learnerMatches to feedback
    }

    fun canTriggerT3Retest(attempt: TravelUatTestAttempt): List<String> {
        val issues = mutableListOf<String>()
        if (attempt.learnerDecision != TravelUatDecision.FAIL.name || !attempt.feedbackRevealed) {
            issues += "First record T3 as Fail and review the blocking discrepancy."
        }
        if (wordCount(attempt.defectReport) < 5) {
            issues += "Write a defect report citing the broken control (E04 / R3: funds captured while guide pending)."
        }
        if (wordCount(attempt.correctionNote) < 5) {
            issues += "Record the correction applied before triggering a separate retest."
        }
        return issues
    }

    fun canSignBusinessAcceptance(
        pkg: TravelCasePackage,
        progress: TravelCaseUserProgress
    ): List<String> {
        val issues = mutableListOf<String>()
        pkg.tests.forEach { test ->
            val attempt = progress.uatAttempts[test.id]
            when {
                attempt == null || !attempt.feedbackRevealed ->
                    issues += "Evaluate ${test.id} (Pass/Fail + explanation) first."
                test.id == "T3" && !attempt.retestVerified ->
                    issues += "Blocking defect T3 must have a defect report, correction, and separate passed retest."
                test.id != "T3" && attempt.learnerDecision != TravelUatDecision.PASS.name ->
                    issues += "Review ${test.id}: expected vs actual passed."
            }
        }
        if (progress.cr1Triggered && !progress.cr1Resolved) {
            issues += "Resolve CR1 before business acceptance sign-off."
        }
        return issues
    }

    /**
     * Strictly hides E10 and pilot metrics until `businessAcceptanceSigned == true`.
     */
    fun computePilotComparison(
        pkg: TravelCasePackage,
        businessAcceptanceSigned: Boolean
    ): TravelPilotComparison? {
        if (!businessAcceptanceSigned) return null

        val m1 = pkg.metrics.firstOrNull { it.id == "M1" }
        val m2 = pkg.metrics.firstOrNull { it.id == "M2" }
        val m3 = pkg.metrics.firstOrNull { it.id == "M3" }
        val e10 = pkg.evidence.firstOrNull { it.id.equals("E10", ignoreCase = true) }

        val rows = mutableListOf<TravelMetricComparisonRow>()
        if (m1 != null && m1.pilot != null) {
            val basePct = pctInt(m1.baseline.count, m1.baseline.total)
            val pilotPct = pctInt(m1.pilot.count, m1.pilot.total)
            val gap = pilotPct - m1.targetMax
            rows += TravelMetricComparisonRow(
                id = "M1",
                name = m1.name,
                baselineDisplay = "${m1.baseline.count}/${m1.baseline.total} ($basePct%)",
                pilotDisplay = "${m1.pilot.count}/${m1.pilot.total} ($pilotPct%)",
                targetDisplay = "<= ${m1.targetMax}%",
                deltaDisplay = "${pilotPct - basePct}% (still $gap pp above ${m1.targetMax}% ceiling)",
                targetMet = pilotPct <= m1.targetMax
            )
        }
        if (m2 != null && m2.pilot != null) {
            val baseMins = (m2.baseline.checks ?: 0) * (m2.baseline.minutesPerCheck ?: 0)
            val pilotMins = (m2.pilot.checks ?: 0) * (m2.pilot.minutesPerCheck ?: 0)
            rows += TravelMetricComparisonRow(
                id = "M2",
                name = m2.name,
                baselineDisplay = "$baseMins min/day",
                pilotDisplay = "$pilotMins min/day",
                targetDisplay = "<= ${m2.targetMax} min/day",
                deltaDisplay = "${pilotMins - baseMins} min/day (meets ceiling)",
                targetMet = pilotMins <= m2.targetMax
            )
        }
        if (m3 != null && m3.pilot != null) {
            val baseCount = m3.baseline.count ?: 0
            val pilotCount = m3.pilot.count ?: 0
            rows += TravelMetricComparisonRow(
                id = "M3",
                name = m3.name,
                baselineDisplay = "$baseCount observed",
                pilotDisplay = "$pilotCount observed",
                targetDisplay = "<= ${m3.targetMax}",
                deltaDisplay = "Zero observed (meets target)",
                targetMet = pilotCount <= m3.targetMax
            )
        }

        val metCount = rows.count { it.targetMet }
        return TravelPilotComparison(
            headline = PILOT_HEADLINE,
            targetsMetCount = metCount,
            totalTargetsCount = rows.size,
            rows = rows,
            evidenceText = e10?.text.orEmpty(),
            causationDisclaimer = pkg.outcome?.limits
                ?: "One simulated pilot does not establish causation or prove cash savings. Review comparable traffic, supplier hours, and payment decline rates."
        )
    }

    private fun pctInt(count: Int?, total: Int?): Int {
        if (count == null || total == null || total <= 0) return 0
        return ((count.toLong() * 100L + total / 2) / total).toInt()
    }

    fun validatePilotCalculationAttempt(progress: TravelCaseUserProgress): List<String> {
        val issues = mutableListOf<String>()
        if (progress.learnerM1BaselinePct.trim().isEmpty() || progress.learnerM1PilotPct.trim().isEmpty()) {
            issues += "Calculate M1 baseline and pilot abandonment percentages first."
        }
        if (progress.learnerM1GapPoints.trim().isEmpty()) {
            issues += "Calculate how many percentage points M1 remains above the 15% ceiling."
        }
        if (progress.learnerM2BaselineMins.trim().isEmpty() || progress.learnerM2PilotMins.trim().isEmpty()) {
            issues += "Calculate M2 baseline and pilot staff handling minutes per working day."
        }
        if (progress.learnerM3PilotCount.trim().isEmpty()) {
            issues += "Record observed M3 duplicate confirmed allocations in the pilot."
        }
        if (wordCount(progress.learnerPilotInterpretation) < 5) {
            issues += "Write your interpretation of what met target, what missed, and whether this proves causation."
        }
        return issues
    }

    fun validateFollowUp(progress: TravelCaseUserProgress): List<String> {
        val issues = mutableListOf<String>()
        if (wordCount(progress.followUpQuestion) < 4) {
            issues += "State what remains unexplained (e.g. remaining 19% abandonment)."
        }
        if (wordCount(progress.followUpEvidenceNeeded) < 4) {
            issues += "List what evidence you will gather to investigate."
        }
        if (wordCount(progress.followUpOwner) < 2) {
            issues += "Name who should investigate this follow-up."
        }
        if (wordCount(progress.followUpReviewWhen) < 2) {
            issues += "State when the follow-up should be reviewed."
        }
        return issues
    }
}
