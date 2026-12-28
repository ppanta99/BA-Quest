package com.example.data.model

/**
 * Pure domain engine for Phase 3 / Stage 4 — Requirements, Traceability,
 * Prioritisation, Capacity Checking & Adaptive Delivery Approach.
 *
 * Guarantees:
 * - Raw statements are presented without prefilled worked answers, priorities, or acceptance criteria.
 * - Stage 5 evidence (E10), pilot metrics, packaged UAT results, and outcome stay strictly hidden.
 * - Capacity is calculated directly from JSON points (`R1–R4 = 8`, adding `R5 = 10 > 8`).
 * - Never silently removes a requirement or approves an unsafe / over-capacity sprint plan.
 * - Never automatically switches delivery approach on one wrong answer.
 * - Revising upstream decisions preserves earlier versions and flags only affected downstream items.
 */
data class TravelCapacitySummary(
    val capacityLimit: Int,
    val selectedPoints: Int,
    val isOverCapacity: Boolean,
    val missingMustSafeguards: List<String>,
    val statusLabel: String
)

data class TravelAdaptedGovernancePlan(
    val approach: DeliveryApproachChoice,
    val requiredDocuments: List<String>,
    val approvalSteps: List<String>,
    val coexistenceNote: String
)

object GuidedTravelStage4Engine {

    const val MILESTONE_STAGE4_REQUIREMENTS = "travel_s4_requirements"
    const val STAGE4_XP = 55

    // Neutral requirement stubs visible BEFORE revealing JSON worked examples/priorities/AC.
    data class NeutralRequirementCard(
        val id: String,
        val title: String,
        val points: Int,
        val ownerId: String
    )

    fun neutralRequirementCatalog(pkg: TravelCasePackage): List<NeutralRequirementCard> =
        pkg.requirements.map { req ->
            NeutralRequirementCard(
                id = req.id,
                title = req.title,
                points = req.points,
                ownerId = req.owner
            )
        }

    private fun wordCount(text: String): Int =
        text.trim()
            .split(Regex("\\s+"))
            .map { tok -> tok.filter { it.isLetterOrDigit() } }
            .count { it.length >= 2 }

    fun calculateCapacity(
        pkg: TravelCasePackage,
        selectedIds: List<String>
    ): TravelCapacitySummary {
        val limit = pkg.delivery.capacityPoints
        val byId = pkg.requirements.associateBy { it.id }
        val total = selectedIds.distinct().sumOf { id -> byId[id]?.points ?: 0 }
        val over = total > limit

        val missingSafeguards = mutableListOf<String>()
        if ("R3" !in selectedIds) {
            missingSafeguards += "R3 (Protect payment — required by Finance E04)"
        }
        if ("R4" !in selectedIds) {
            missingSafeguards += "R4 (Prevent duplicate allocation — required by technical constraint E05)"
        }

        val status = when {
            over -> "Over capacity: $total / $limit points (+${total - limit} pts over limit — justify what waits)"
            missingSafeguards.isNotEmpty() -> "Unsafe scope: missing ${missingSafeguards.joinToString(", ")}"
            total == 0 -> "No requirements selected yet (0 / $limit points)"
            else -> "Within capacity: $total / $limit points"
        }
        return TravelCapacitySummary(
            capacityLimit = limit,
            selectedPoints = total,
            isOverCapacity = over,
            missingMustSafeguards = missingSafeguards,
            statusLabel = status
        )
    }

    /**
     * Checks that at least one learner-written traceability link covers E04 -> R3
     * with a test check blocking premature payment capture when a resource is unconfirmed.
     */
    fun hasPaymentSafeguardTraceability(links: List<TravelTraceabilityLink>): Boolean =
        links.any { link ->
            val ev = link.businessNeedOrEvidenceId.uppercase()
            val req = link.requirementId.uppercase()
            val combined = "${link.acceptanceCriterion} ${link.learnerTestCheck}".lowercase()
            ev.contains("E04") &&
                req == "R3" &&
                (combined.contains("block") || combined.contains("not capture") || combined.contains("no capture") || combined.contains("must not") || combined.contains("prevent")) &&
                (combined.contains("guide") || combined.contains("vehicle") || combined.contains("unconfirmed") || combined.contains("missing") || combined.contains("pending"))
        }

    /**
     * Adapts required documentation & approvals dynamically to the chosen approach and case evidence.
     * NEVER auto-switches the learner's approach on one wrong answer.
     */
    fun buildAdaptedGovernance(
        approach: DeliveryApproachChoice,
        progress: TravelCaseUserProgress
    ): TravelAdaptedGovernancePlan {
        val docs = mutableListOf<String>()
        val approvals = mutableListOf<String>()

        if (approach == DeliveryApproachChoice.PREDICTIVE || approach == DeliveryApproachChoice.HYBRID) {
            docs += "Baseline Requirements & Traceability Matrix (E04/E05 linked)"
            docs += "Formal Payment Control Sign-Off (authorisation vs capture)"
            approvals += "Finance Manager (Maya Green) signs off payment capture rule (E04)"
            approvals += "Supplier contract & office-hours check confirmed (E05/E08)"
        }
        if (approach == DeliveryApproachChoice.AGILE || approach == DeliveryApproachChoice.HYBRID) {
            docs += "Prioritised Iteration Backlog (capped at 8 story points)"
            docs += "Given/When/Then Acceptance Criteria & Retest Checks"
            approvals += "Travel Operations Lead (Asha Patel) accepts iterative increments"
            approvals += "Sponsor approves scope trade-offs when capacity changes"
        }
        if (progress.affectedReviewFlags.isNotEmpty()) {
            docs += "Change Impact Review Note (${progress.affectedReviewFlags.size} flagged item(s))"
        }

        val coexistence = when (approach) {
            DeliveryApproachChoice.HYBRID ->
                "Formal financial controls (E04) and fixed supplier rules (E05/E08) stay gated upfront while status messaging and prefill workflows iterate in short releases."
            DeliveryApproachChoice.AGILE ->
                "Your choice stays Agile. Note: explain explicitly how mandatory Finance (E04) and supplier contract gates are still enforced before releasing payment capture."
            DeliveryApproachChoice.PREDICTIVE ->
                "Your choice stays Predictive. Note: explain how you will still validate status-page usability and handling time quickly without delaying all learning."
            DeliveryApproachChoice.UNDECIDED ->
                "Choose an approach and justify how financial and supplier approvals coexist with iterative learning."
        }

        return TravelAdaptedGovernancePlan(
            approach = approach,
            requiredDocuments = docs,
            approvalSteps = approvals,
            coexistenceNote = coexistence
        )
    }

    /**
     * Returns only the downstream items affected when an upstream decision changes.
     */
    fun affectedItemsForDecisionChange(area: String): List<String> = when (area) {
        "Payment capture rule" -> listOf("To-Be process payment step", "Traceability: E04 → R3", "Finance sign-off check")
        "Supplier locking assumption" -> listOf("To-Be process allocation step", "Requirement R4", "Supplier contract check")
        "Sprint scope" -> listOf("Capacity check (<= 8 pts)", "MoSCoW justification", "Delivery backlog")
        "Delivery approach" -> listOf("Governance documents", "Approval sequence")
        else -> listOf("Affected downstream review item")
    }

    fun validateStatementAttempt(attempt: TravelStatementAttempt): List<String> {
        val issues = mutableListOf<String>()
        if (attempt.classification == RequirementClassification.UNDECIDED.name) {
            issues += "Classify the statement type."
        }
        if (wordCount(attempt.ambiguityIdentified) < 2) {
            issues += "Identify the ambiguity, rule, or solution issue."
        }
        if (attempt.ownerId.isBlank()) {
            issues += "Name a stakeholder owner (S1–S4)."
        }
        if (attempt.citedEvidenceIds.isEmpty()) {
            issues += "Cite at least one supporting evidence ID (E01–E09)."
        }
        if (wordCount(attempt.measurableRequirement) < 4) {
            issues += "Rewrite a clear, measurable requirement."
        }
        if (wordCount(attempt.normalCase) < 3 || wordCount(attempt.exceptionCase) < 3) {
            issues += "Include both a normal case and an exception case."
        }
        return issues
    }

    fun validateStage4Requirements(
        pkg: TravelCasePackage,
        progress: TravelCaseUserProgress
    ): TravelStageCheckResult {
        val issues = mutableListOf<String>()

        // 1. All raw statements attempted before revealing answers
        val exerciseCount = pkg.requirementExercises.size.coerceAtLeast(1)
        val completedStatements = (0 until exerciseCount).count { idx ->
            val attempt = progress.statementAttempts[idx.toString()] ?: return@count false
            validateStatementAttempt(attempt).isEmpty()
        }
        if (completedStatements < exerciseCount) {
            issues += "Complete all $exerciseCount raw statement exercises ($completedStatements/$exerciseCount ready)."
        }

        // 2. Modelling choice + build
        if (progress.selectedRequirementModel.isBlank() || wordCount(progress.requirementModelJustification) < 4) {
            issues += "Choose and justify a requirement modelling format."
        }
        if (wordCount(progress.builtRequirementModelText) < 6) {
            issues += "Build your requirement model (at least 6 words describing the flow, GWT, states, table, or permissions)."
        }

        // 3. Traceability matrix (including E04 -> R3 payment safeguard check)
        val completeLinks = progress.traceabilityLinks.count {
            it.businessNeedOrEvidenceId.isNotBlank() &&
                it.requirementId.isNotBlank() &&
                wordCount(it.acceptanceCriterion) >= 3 &&
                wordCount(it.learnerTestCheck) >= 3
        }
        if (completeLinks < 2) {
            issues += "Add at least 2 complete traceability links (Evidence → Requirement → Acceptance Criterion → Test)."
        }
        if (!hasPaymentSafeguardTraceability(progress.traceabilityLinks)) {
            issues += "Add a traceability link tying Finance rule E04 to R3 with a test check that blocks payment capture while a resource is unconfirmed."
        }

        // 4. Prioritisation frameworks (MoSCoW, Value vs Effort, Kano)
        val moscowCount = pkg.requirements.count { progress.moscowChoices[it.id]?.isNotBlank() == true }
        if (moscowCount < 4) {
            issues += "Assign MoSCoW priorities to at least 4 requirements ($moscowCount assigned)."
        }
        if (progress.valueEffortChoices.isEmpty()) {
            issues += "Place at least one requirement on Value vs Effort."
        }
        if (progress.kanoChoices.isEmpty()) {
            issues += "Classify at least one feature using Kano."
        }

        // 5. Capacity & safe scope check
        val capacity = calculateCapacity(pkg, progress.selectedSprintRequirementIds)
        if (progress.selectedSprintRequirementIds.isEmpty()) {
            issues += "Select requirements for the sprint backlog (limit: ${capacity.capacityLimit} points)."
        } else {
            if (capacity.isOverCapacity) {
                issues += "${capacity.statusLabel} Remove/defer items before approving."
            }
            if (capacity.missingMustSafeguards.isNotEmpty()) {
                issues += "Unsafe plan: keep ${capacity.missingMustSafeguards.joinToString(" and ")} in scope."
            }
            if (wordCount(progress.capacityJustification) < 4) {
                issues += "Justify what waits for later to stay within the ${capacity.capacityLimit}-point limit."
            }
        }

        // 6. Adaptive delivery approach (any approach accepted with thoughtful justification)
        if (progress.deliveryApproach == DeliveryApproachChoice.UNDECIDED.name) {
            issues += "Choose a delivery approach (Agile, Predictive, or Hybrid)."
        } else if (wordCount(progress.deliveryApproachJustification) < 5) {
            issues += "Justify how formal financial and supplier approvals coexist with iterative delivery."
        }

        val guiding = if (issues.isEmpty()) {
            "Stage 4 verified! Requirements, traceability, prioritisation, 8-point capacity, and delivery governance are complete and ready for review—delivery has NOT started."
        } else {
            "Your drafts stay saved. Next: ${issues.first()}"
        }

        return TravelStageCheckResult(
            isValid = issues.isEmpty(),
            missingOrFixHints = issues,
            guidingQuestion = guiding
        )
    }
}
