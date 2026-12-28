package com.example.data.model

/**
 * Pure domain engine for Phase 3 / Stage 3 — Process Modelling.
 *
 * Guarantees:
 * - E09 is revealed ONLY when `bookingTraceInspected == true`.
 * - E10, pilot results, packaged UAT tests, and final outcome are NEVER exposed.
 * - Accepts justified model alternatives (e.g. Swimlane, BPMN with lanes, Value stream map).
 * - Choosing a model alone never completes Stage 3.
 * - Challenges premature payment capture (E04) and real-time API lock assumptions (E05)
 *   without discarding learner drafts.
 * - Labels calculated staff minute reductions strictly as estimates, never measured savings or cash.
 */
data class TravelProcessBenefitEstimate(
    val dailyChecks: Int,
    val minutesSavedPerCheck: Double,
    val estimatedStaffMinutesPerDay: Double,
    val displayLabel: String,
    val disclaimer: String
)

data class TravelProcessChallenge(
    val evidenceId: String,
    val title: String,
    val message: String,
    val affectedArea: String
)

object GuidedTravelStage3Engine {

    const val MILESTONE_STAGE3_PROCESS = "travel_s3_process"
    const val STAGE3_XP = 45

    val knownOwners: List<String> = listOf(
        "Customer",
        "Booking system",
        "Support",
        "Suppliers",
        "Reservations desk"
    )

    private fun wordCount(text: String): Int =
        text.trim()
            .split(Regex("\\s+"))
            .map { tok -> tok.filter { it.isLetterOrDigit() } }
            .count { it.length >= 2 }

    /**
     * Builds the initial deterministic scrambled As-Is steps from the JSON without leaking owner answers.
     */
    fun scrambledAsIsSteps(pkg: TravelCasePackage): List<TravelEditableProcessStep> {
        val nodes = pkg.process?.asIs.orEmpty()
        if (nodes.isEmpty()) return emptyList()
        val scrambleOrder = listOf("A4", "A2", "A7", "A1", "A5", "A3", "A8", "A6")
        val byId = nodes.associateBy { it.id }
        val ordered = scrambleOrder.mapNotNull { byId[it] } + nodes.filter { it.id !in scrambleOrder }
        return ordered.map { node ->
            TravelEditableProcessStep(
                id = node.id,
                label = node.label,
                owner = ""
            )
        }
    }

    /**
     * Returns Stage 3 trace evidence (E09) ONLY if the learner has explicitly inspected the trace.
     */
    fun traceEvidenceIfInspected(pkg: TravelCasePackage, bookingTraceInspected: Boolean): TravelEvidence? {
        if (!bookingTraceInspected) return null
        return TravelCaseValidator.visibleEvidenceForPhase3(pkg, bookingTraceInspected = true)
            .firstOrNull { it.id == "E09" }
    }

    /**
     * Daily checks count comes strictly from baseline metric M2 (48 checks), never pilot values.
     */
    fun baselineDailyChecks(pkg: TravelCasePackage): Int =
        pkg.metrics.firstOrNull { it.id == "M2" }?.baseline?.checks ?: 48

    /**
     * Computes an honest estimate of staff handling minutes released per working day.
     * Always explicitly disclaims that this is an ESTIMATE, NOT measured savings or cash.
     */
    fun calculateBenefitEstimate(pkg: TravelCasePackage, rawMinutesSaved: String): TravelProcessBenefitEstimate? {
        val parsed = rawMinutesSaved.trim().toDoubleOrNull() ?: return null
        if (parsed <= 0.0 || parsed > 120.0) return null
        val checks = baselineDailyChecks(pkg)
        val totalMinutes = checks * parsed
        val formattedSaved = if (parsed % 1.0 == 0.0) parsed.toInt().toString() else String.format("%.1f", parsed)
        val formattedTotal = if (totalMinutes % 1.0 == 0.0) totalMinutes.toInt().toString() else String.format("%.1f", totalMinutes)
        return TravelProcessBenefitEstimate(
            dailyChecks = checks,
            minutesSavedPerCheck = parsed,
            estimatedStaffMinutesPerDay = totalMinutes,
            displayLabel = "$formattedTotal staff minutes per day ($checks checks × $formattedSaved min saved)",
            disclaimer = "Estimate only — staff handling minutes, NOT measured savings or cash saving. Validate against comparable days."
        )
    }

    /**
     * Challenges To-Be designs that violate Finance (E04) or legacy supplier API (E05) evidence.
     */
    fun evaluateDesignChallenges(progress: TravelCaseUserProgress): List<TravelProcessChallenge> {
        val challenges = mutableListOf<TravelProcessChallenge>()
        val capture = runCatching { PaymentCaptureRule.valueOf(progress.paymentCaptureRule) }
            .getOrDefault(PaymentCaptureRule.UNDECIDED)
        if (capture == PaymentCaptureRule.CAPTURE_AT_PAYMENT || capture == PaymentCaptureRule.CAPTURE_AFTER_ONE_RESOURCE) {
            challenges += TravelProcessChallenge(
                evidenceId = "E04",
                title = "Payment capture rule conflicts with Finance (E04)",
                message = "Maya Green confirmed we may authorise a payment, but must NOT capture funds until BOTH the vehicle and guide are allocated. Revise only the payment capture rule.",
                affectedArea = "Payment capture"
            )
        }
        val lock = runCatching { SupplierLockAssumption.valueOf(progress.supplierLockAssumption) }
            .getOrDefault(SupplierLockAssumption.UNDECIDED)
        if (lock == SupplierLockAssumption.REALTIME_API_LOCK) {
            challenges += TravelProcessChallenge(
                evidenceId = "E05",
                title = "Locking assumption conflicts with technical constraint (E05)",
                message = "Leo Brooks confirmed the legacy supplier API cannot lock a vehicle or guide in real time. Use the serialised shared desk register instead.",
                affectedArea = "Resource allocation"
            )
        }
        return challenges
    }

    /**
     * Evaluates whether the learner's chosen model is acceptable given a reasoned justification.
     * Accepts Swimlane, BPMN with lanes, and justified alternatives like Value stream map or BPMN.
     */
    fun isModelChoiceAcceptable(modelName: String, justification: String): Boolean {
        if (modelName.isBlank() || wordCount(justification) < 4) return false
        val parsed = runCatching { TravelProcessModelChoice.valueOf(modelName) }.getOrNull() ?: return false
        val j = justification.lowercase()
        return when (parsed) {
            TravelProcessModelChoice.SWIMLANE,
            TravelProcessModelChoice.BPMN_WITH_LANES -> true
            TravelProcessModelChoice.BPMN -> j.contains("exception") || j.contains("timeout") || j.contains("parallel") || j.contains("event") || j.contains("lane") || j.contains("handoff") || j.contains("owner")
            TravelProcessModelChoice.VALUE_STREAM_MAP -> j.contains("wait") || j.contains("delay") || j.contains("lead") || j.contains("work") || j.contains("time") || j.contains("bottleneck")
            TravelProcessModelChoice.SIPOC -> j.contains("boundary") || j.contains("scope") || j.contains("input") || j.contains("output") || j.contains("supplier")
            TravelProcessModelChoice.FLOWCHART,
            TravelProcessModelChoice.DECISION_TREE -> j.contains("decision") || j.contains("rule") || j.contains("yes") || j.contains("branch") || j.contains("simple")
        }
    }

    /**
     * Recommends which interview to revisit if key evidence is missing while preserving Stage 3 drafts.
     */
    fun missingEvidenceInterviewSuggestions(progress: TravelCaseUserProgress): List<Pair<String, String>> {
        val suggestions = mutableListOf<Pair<String, String>>()
        if ("E04" !in progress.unlockedEvidenceIds) suggestions += "S2" to "Interview Maya Green (S2) to confirm payment capture rule (E04)."
        if ("E05" !in progress.unlockedEvidenceIds) suggestions += "S3" to "Interview Leo Brooks (S3) to confirm supplier API locking constraint (E05)."
        if ("E06" !in progress.unlockedEvidenceIds) suggestions += "S4" to "Interview Ruth Hall (S4) to confirm manual retyping effort (E06)."
        if ("E03" !in progress.unlockedEvidenceIds) suggestions += "S1" to "Interview Asha Patel (S1) to confirm customer waiting experience (E03)."
        return suggestions
    }

    fun validateStage3Process(
        pkg: TravelCasePackage,
        progress: TravelCaseUserProgress
    ): TravelStageCheckResult {
        val issues = mutableListOf<String>()

        if (wordCount(progress.processInvestigationPlan) < 4) {
            issues += "Explain how you would investigate delays and handoffs before choosing a model."
        }
        if (progress.selectedProcessModel.isBlank()) {
            issues += "Choose a process modelling notation suited to the task."
        } else if (!isModelChoiceAcceptable(progress.selectedProcessModel, progress.processModelJustification)) {
            issues += "Justify why your chosen model fits delays, handoffs, waiting time, exceptions, or decision rules."
        }

        // As-Is build checks
        val asIs = progress.asIsSteps
        if (asIs.size < 4) {
            issues += "Build the current (As-Is) process steps."
        } else {
            val ownersAssigned = asIs.count { it.owner.isNotBlank() }
            if (ownersAssigned < asIs.size) {
                issues += "Assign an owner to every As-Is process step ($ownersAssigned/${asIs.size} assigned)."
            }
            val orderIds = asIs.map { it.id }
            val a1Idx = orderIds.indexOf("A1")
            val a3Idx = orderIds.indexOf("A3")
            val a4Idx = orderIds.indexOf("A4")
            val a6Idx = orderIds.indexOf("A6")
            val a7Idx = orderIds.indexOf("A7")
            if (a1Idx >= 0 && a3Idx >= 0 && a1Idx > a3Idx) {
                issues += "Reorder As-Is: the customer must enter trip details (A1) before Support retypes emails (A3)."
            }
            if (a3Idx >= 0 && a4Idx >= 0 && a3Idx > a4Idx) {
                issues += "Reorder As-Is: Support sends requests (A3) before Suppliers reply (A4)."
            }
            if (a4Idx >= 0 && a6Idx >= 0 && a4Idx > a6Idx) {
                issues += "Reorder As-Is: Suppliers reply (A4) before the Reservations desk decides allocation (A6)."
            }
            if (a6Idx >= 0 && a7Idx >= 0 && a6Idx > a7Idx) {
                issues += "Reorder As-Is: allocation check (A6) happens before payment confirmation (A7)."
            }
            if (asIs.none { it.isDelay }) {
                issues += "Tag at least one delay/waiting bottleneck in the As-Is process."
            }
            if (asIs.none { it.isDuplicateEntry }) {
                issues += "Tag at least one duplicate manual entry step in the As-Is process."
            }
            if (asIs.none { it.missingPathNote.trim().length >= 4 }) {
                issues += "Note at least one missing or unclear path in the As-Is process (e.g. after-hours/pending status)."
            }
        }

        // E09 Booking Trace inspection & understanding
        if (!progress.bookingTraceInspected) {
            issues += "Inspect the observed booking trace (E09) to compare waiting time vs staff work."
        } else {
            if (progress.waitingVsWorkAnswer != TraceInterpretationChoice.WAITING_NOT_WORK.name) {
                issues += "Check E09 interpretation: separate supplier waiting (18 min) from staff handling time (5 min)."
            }
            if (progress.traceIsAverageAnswer != TraceSampleChoice.SINGLE_EXAMPLE_ONLY.name) {
                issues += "Check E09 sample limit: confirm whether 18 min is an average or one observed booking."
            }
        }

        // To-Be copy & safeguards (E04, E05)
        if (!progress.toBeCopiedFromAsIs || progress.toBeSteps.isEmpty()) {
            issues += "Copy your As-Is process to design an improved (To-Be) version while keeping both versions."
        }
        val challenges = evaluateDesignChallenges(progress)
        challenges.forEach { ch -> issues += ch.message }

        if (progress.paymentCaptureRule != PaymentCaptureRule.CAPTURE_AFTER_BOTH_ALLOCATED.name) {
            issues += "Choose a payment capture rule that protects funds until both vehicle and guide are allocated (E04)."
        }
        if (progress.supplierLockAssumption != SupplierLockAssumption.SERIALISED_DESK_REGISTER.name) {
            issues += "Choose an allocation approach that works with the legacy supplier API (E05)."
        }
        if (!progress.handlesSupplierDelay || !progress.handlesMissingAllocation || !progress.handlesPaymentFailure) {
            issues += "Confirm your improved To-Be process handles supplier delays, missing allocations, and payment failure."
        }

        // Options comparison & benefit estimate
        if (progress.selectedBusinessOptionId.isBlank() || pkg.businessCase?.options?.none { it.id == progress.selectedBusinessOptionId } == true) {
            issues += "Compare the options (e.g. do nothing vs proposed improvement) and select your recommendation."
        }
        if (wordCount(progress.businessCaseAssumptions) < 3 || wordCount(progress.businessCaseTestPlan) < 3) {
            issues += "Record your assumptions and how you would test the proposed change."
        }
        if (progress.selectedBusinessOptionId == "O2" && calculateBenefitEstimate(pkg, progress.proposedMinutesSavedPerCheck) == null) {
            issues += "Enter a realistic estimate for staff minutes saved per check (e.g. 3 minutes) to label the estimate clearly."
        }

        val guiding = if (issues.isEmpty()) {
            "Stage 3 verified! Both As-Is and To-Be processes are preserved, E09 waiting vs work is understood, E04/E05 safeguards hold, and the option estimate is clearly labelled."
        } else {
            "Revise only the affected area—your draft is saved. Next: ${issues.first()}"
        }

        return TravelStageCheckResult(
            isValid = issues.isEmpty(),
            missingOrFixHints = issues,
            guidingQuestion = guiding
        )
    }
}
