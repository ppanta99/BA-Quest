package com.example.data.model

/**
 * Genuinely reusable, domain-neutral 5-stage Business Analysis engine.
 * Reads EVERY fact, role, threshold, unit, control evidence ID, change request, blocking defect,
 * retest, pilot outcome, and rubric criterion strictly from the provided [ScenarioPackage].
 *
 * ZERO travel/booking/payment/guide/CR1/T3/E10 assumptions.
 * ZERO AI or network calls.
 */
data class ReusableEvidenceNote(
    val id: String,
    val type: String, // FACT, ASSUMPTION, OPEN_QUESTION
    val text: String,
    val source: String,
    val evidenceId: String? = null
)

data class ReusableInterviewTurn(
    val stakeholderId: String,
    val fromLearner: Boolean,
    val text: String,
    val evidenceId: String? = null,
    val coachingNote: String? = null
)

data class ReusableTestAttempt(
    val testId: String,
    val decision: String = "UNDECIDED", // UNDECIDED, PASS, FAIL
    val explanation: String = "",
    val feedbackRevealed: Boolean = false,
    val defectReport: String = "",
    val correctionNote: String = "",
    val originalFailurePreserved: Boolean = false,
    val retestTriggered: Boolean = false,
    val retestVerified: Boolean = false
)

data class ReusableRubricResult(
    val checkId: String,
    val pillarId: String,
    val pillarName: String,
    val criterion: String,
    val scoreLabel: String, // "Not assessed", "0", "1", "2"
    val isAssessed: Boolean,
    val evidenceNote: String,
    val realBaRoleMeaning: String
)

data class ReusableMetricComparison(
    val metricId: String,
    val name: String,
    val unit: String,
    val baselineText: String,
    val pilotText: String,
    val targetText: String,
    val targetMet: Boolean
)

data class ReusableScenarioProgress(
    val userKey: String = "guest",
    val scenarioId: String = "",
    val activeStage: Int = 1, // 1..6 (6 = debrief & portfolio)
    // Stage 1: Discovery
    val problemStatement: String = "",
    val selectedMeasureId: String = "",
    val proposedCause: String = "",
    val stage1Verified: Boolean = false,
    // Stage 2: Interviews
    val selectedStakeholderId: String = "",
    val unlockedDialogueIds: List<String> = emptyList(),
    val unlockedEvidenceIds: List<String> = emptyList(),
    val confirmedStakeholderIds: List<String> = emptyList(),
    val chatByStakeholder: Map<String, List<ReusableInterviewTurn>> = emptyMap(),
    val powerInterestByStakeholder: Map<String, String> = emptyMap(),
    val notes: List<ReusableEvidenceNote> = emptyList(),
    val stage2Verified: Boolean = false,
    // Stage 3: Process
    val asIsOrderIds: List<String> = emptyList(),
    val delayNodeIds: List<String> = emptyList(),
    val traceInspected: Boolean = false,
    val traceUnderstood: Boolean = false,
    val stage3Verified: Boolean = false,
    // Stage 4: Requirements
    val linkedControlPairs: List<String> = emptyList(), // "evId->reqId"
    val selectedRequirementIds: List<String> = emptyList(),
    val capacityJustification: String = "",
    val stage4Verified: Boolean = false,
    // Stage 5: Delivery, Change, UAT & Value
    val scopeApproved: Boolean = false,
    val approvedScopeVersion: Int = 0,
    val approvalNote: String = "",
    val changeTriggered: Boolean = false,
    val changeRecommendation: String = "UNDECIDED", // SAFE_REVISE, DECLINE, DEFER, ACCEPT_AS_IS
    val changeReasoning: String = "",
    val changeInspectedEvidenceIds: List<String> = emptyList(),
    val changeSponsorOutcome: String = "PENDING",
    val changeResolved: Boolean = false,
    val testAttempts: Map<String, ReusableTestAttempt> = emptyMap(),
    val baAcceptanceRecommendation: String = "UNDECIDED",
    val baAcceptanceReasoning: String = "",
    val businessAcceptanceSigned: Boolean = false,
    val businessAcceptanceNote: String = "",
    val pilotCalculationNote: String = "",
    val pilotComparisonRevealed: Boolean = false,
    val followUpNote: String = "",
    val debriefVisited: Boolean = false,
    val portfolioSavedAtMillis: Long = 0L
)

object ReusableScenarioEngine {

    const val PORTFOLIO_LABEL = "Simulated BA practice — not client work"

    /** Strictly hides Stage 3+ trace until inspected, and pilot report until acceptance signed. */
    fun visibleEvidence(
        pkg: ScenarioPackage,
        progress: ReusableScenarioProgress
    ): List<ScenarioEvidence> = pkg.evidence.filter { ev ->
        when {
            ev.isPilotReport -> progress.businessAcceptanceSigned
            ev.stage >= 5 -> progress.businessAcceptanceSigned
            ev.isTraceEvidence -> progress.traceInspected
            ev.stage == 2 -> ev.id in progress.unlockedEvidenceIds
            else -> true
        }
    }

    fun answerStakeholderQuestion(
        pkg: ScenarioPackage,
        stakeholder: ScenarioStakeholder,
        question: String,
        unlockedDialogueIds: Set<String>
    ): Pair<ScenarioDialogueNode?, String> {
        val lower = question.trim().lowercase()
        val isConfirmation = listOf("confirm", "right that", "is it true", "just to check", "correct?").any { it in lower }

        val match = stakeholder.dialogue.firstOrNull { node ->
            node.keywords.any { kw -> kw.isNotBlank() && lower.contains(kw.lowercase()) }
        }
        if (match == null) {
            val hint = if (isConfirmation) {
                "That helps confirm understanding — try asking specifically about ${stakeholder.topic}."
            } else {
                "Good open start. Ask ${stakeholder.name} specifically about ${stakeholder.topic}."
            }
            return null to hint
        }
        val req = match.requiresNodeId
        if (req != null && req !in unlockedDialogueIds) {
            return null to "You need to ask an earlier foundational question before ${stakeholder.name} can give that detail."
        }
        return match to match.reply
    }

    fun validateStage1(pkg: ScenarioPackage, p: ReusableScenarioProgress): List<String> {
        val issues = mutableListOf<String>()
        if (wordCount(p.problemStatement) < 5) issues += "State the operational problem in your own words (5+ words)."
        if (pkg.metrics.none { it.id == p.selectedMeasureId }) issues += "Choose one baseline metric from this project."
        if (wordCount(p.proposedCause) < 4) issues += "Propose one testable possible cause before moving on."
        return issues
    }

    fun validateStage2(pkg: ScenarioPackage, p: ReusableScenarioProgress): List<String> {
        val issues = mutableListOf<String>()
        if (p.unlockedEvidenceIds.isEmpty()) issues += "Interview stakeholders to unlock at least one Stage 2 evidence item."
        if (p.powerInterestByStakeholder.size < pkg.stakeholders.size) {
            issues += "Place all ${pkg.stakeholders.size} stakeholders on the Power/Interest grid."
        }
        return issues
    }

    fun validateStage3(pkg: ScenarioPackage, p: ReusableScenarioProgress): List<String> {
        val issues = mutableListOf<String>()
        if (!p.traceInspected) issues += "Inspect the process trace (${pkg.process.traceHighlight.title})."
        if (!p.traceUnderstood) issues += "Confirm the difference between waiting time and active work time."
        return issues
    }

    fun capacityStatus(pkg: ScenarioPackage, selectedReqIds: List<String>): Triple<Int, Boolean, List<String>> {
        val selected = pkg.requirements.filter { it.id in selectedReqIds }
        val points = selected.sumOf { it.points }
        val missingMandatory = pkg.requirements
            .filter { it.isMandatorySafeguard && it.id !in selectedReqIds }
            .map { it.id }
        return Triple(points, points > pkg.delivery.capacityPoints, missingMandatory)
    }

    fun validateStage4(pkg: ScenarioPackage, p: ReusableScenarioProgress): List<String> {
        val issues = mutableListOf<String>()
        val (points, overCap, missingMandatory) = capacityStatus(pkg, p.selectedRequirementIds)
        if (p.selectedRequirementIds.isEmpty()) issues += "Select sprint requirements within ${pkg.delivery.capacityPoints} points."
        if (overCap) issues += "Selected scope ($points pts) exceeds capacity (${pkg.delivery.capacityPoints} pts)."
        if (missingMandatory.isNotEmpty()) {
            issues += "Keep mandatory safeguard(s) in scope: ${missingMandatory.joinToString(", ")}."
        }
        val keyControlIds = pkg.evidence.filter { it.isKeyControl }.map { it.id }.toSet()
        val hasControlTrace = p.linkedControlPairs.any { pair ->
            val evId = pair.substringBefore("->")
            val reqId = pair.substringAfter("->")
            evId in keyControlIds && pkg.requirements.any { it.id == reqId && it.isMandatorySafeguard }
        }
        if (!hasControlTrace) {
            issues += "Link at least one key control evidence item (${keyControlIds.joinToString(", ")}) to a mandatory safeguard requirement."
        }
        if (wordCount(p.capacityJustification) < 4) issues += "Explain your capacity trade-off in your own words."
        return issues
    }

    fun evaluateChangeRequest(
        pkg: ScenarioPackage,
        recommendation: String,
        reasoning: String,
        inspectedEvidenceIds: List<String>
    ): Pair<Boolean, String> {
        val cr = pkg.changeRequest
        val missingControls = cr.controlEvidenceIds.filterNot { it in inspectedEvidenceIds }
        if (missingControls.isNotEmpty()) {
            return false to "Inspect control evidence first: ${missingControls.joinToString(", ")}."
        }
        if (wordCount(reasoning) < 5) {
            return false to "Explain your recommendation and trade-offs (5+ words) first."
        }
        val lower = reasoning.lowercase()
        val hitsUnsafe = recommendation == "ACCEPT_AS_IS" ||
            cr.unsafeKeywords.any { kw -> kw.isNotBlank() && lower.contains(kw.lowercase()) && recommendation == "ACCEPT_AS_IS" }
        if (hitsUnsafe) {
            return false to "Refused by ${pkg.delivery.changeAuthority}: unsafe change violates ${cr.controlEvidenceIds.joinToString(", ")}. ${cr.unsafePatternDescription}"
        }
        return true to "Accepted governance outcome by ${pkg.delivery.changeAuthority}: protected controls ${cr.controlEvidenceIds.joinToString(", ")}."
    }

    fun blockingTestIds(pkg: ScenarioPackage): List<String> =
        pkg.tests.filter {
            it.severity.equals("blocking", ignoreCase = true) && it.firstRun.equals("fail", ignoreCase = true)
        }.map { it.id }

    fun canSignBusinessAcceptance(pkg: ScenarioPackage, p: ReusableScenarioProgress): List<String> {
        val issues = mutableListOf<String>()
        if (!p.scopeApproved) issues += "Approve scope before acceptance."
        if (!p.changeResolved) issues += "Resolve ${pkg.changeRequest.id} before acceptance."
        val blocking = blockingTestIds(pkg).toSet()
        pkg.tests.forEach { t ->
            val attempt = p.testAttempts[t.id]
            when {
                attempt == null || !attempt.feedbackRevealed ->
                    issues += "Review UAT test ${t.id}."
                t.id in blocking && (!attempt.originalFailurePreserved || attempt.defectReport.isBlank() || !attempt.retestVerified) ->
                    issues += "Blocking defect ${t.id} needs defect report, correction note, and verified separate retest."
                t.id !in blocking && attempt.decision != "PASS" ->
                    issues += "UAT test ${t.id} is not verified Pass."
            }
        }
        return issues
    }

    fun computeMetricComparisons(pkg: ScenarioPackage): List<ReusableMetricComparison> =
        pkg.metrics.map { m ->
            val pilotNum = m.pilot.numericValue() ?: 0.0
            val met = if (m.comparator.equals("GTE", ignoreCase = true)) {
                pilotNum >= m.targetValue
            } else {
                pilotNum <= m.targetValue
            }
            val op = if (m.comparator.equals("GTE", ignoreCase = true)) ">=" else "<="
            ReusableMetricComparison(
                metricId = m.id,
                name = m.name,
                unit = m.unit,
                baselineText = m.baseline.format(m.unit),
                pilotText = m.pilot.format(m.unit),
                targetText = "$op ${m.targetValue} ${m.unit}",
                targetMet = met
            )
        }

    fun evaluateRubric(pkg: ScenarioPackage, p: ReusableScenarioProgress): List<ReusableRubricResult> {
        val blockingIds = blockingTestIds(pkg)
        val blockingHandled = blockingIds.isNotEmpty() && blockingIds.all { id ->
            val a = p.testAttempts[id]
            a != null && a.originalFailurePreserved && a.defectReport.isNotBlank() && a.retestVerified
        }
        val (points, overCap, missingMandatory) = capacityStatus(pkg, p.selectedRequirementIds)
        val traceDone = p.traceInspected && p.traceUnderstood
        val reqTraceOk = p.linkedControlPairs.isNotEmpty() && !overCap && missingMandatory.isEmpty()

        return pkg.rubric.mapIndexed { idx, check ->
            val assessed: Boolean
            val score: String
            val note: String
            when (idx) {
                0 -> {
                    assessed = p.chatByStakeholder.isNotEmpty() || p.stage2Verified
                    score = if (!assessed) "Not assessed" else if (p.unlockedEvidenceIds.size >= 2) "2" else if (p.unlockedEvidenceIds.isNotEmpty()) "1" else "0"
                    note = "Unlocked ${p.unlockedEvidenceIds.size} evidence item(s) across interviews."
                }
                1 -> {
                    assessed = p.confirmedStakeholderIds.isNotEmpty() || p.notes.isNotEmpty() || p.stage2Verified
                    score = if (!assessed) "Not assessed" else if (p.notes.isNotEmpty() && p.confirmedStakeholderIds.isNotEmpty()) "2" else "1"
                    note = "${p.notes.size} sourced note(s), ${p.confirmedStakeholderIds.size} confirmation(s)."
                }
                2 -> {
                    assessed = p.stage1Verified || p.traceInspected
                    score = if (!assessed) "Not assessed" else if (p.stage1Verified && traceDone) "2" else "1"
                    note = "Discovery verified: ${p.stage1Verified}; trace (${pkg.process.traceHighlight.evidenceId}) understood: $traceDone."
                }
                3 -> {
                    assessed = p.asIsOrderIds.isNotEmpty() || p.stage3Verified
                    score = if (!assessed) "Not assessed" else if (p.stage3Verified && p.delayNodeIds.isNotEmpty()) "2" else "1"
                    note = "Tagged ${p.delayNodeIds.size} bottleneck step(s) in ${pkg.process.asIs.size}-step process."
                }
                4 -> {
                    assessed = p.linkedControlPairs.isNotEmpty() || p.stage4Verified
                    score = if (!assessed) "Not assessed" else if (reqTraceOk) "2" else "1"
                    note = "Control links recorded: ${p.linkedControlPairs.size}."
                }
                5 -> {
                    assessed = p.selectedRequirementIds.isNotEmpty() || p.scopeApproved
                    score = if (!assessed) "Not assessed" else if (overCap || missingMandatory.isNotEmpty()) "0" else if (p.scopeApproved) "2" else "1"
                    note = "Scope $points/${pkg.delivery.capacityPoints} pts (missing mandatory: ${missingMandatory.size})."
                }
                6 -> {
                    assessed = p.scopeApproved || p.changeResolved
                    score = if (!assessed) "Not assessed" else if (p.scopeApproved && p.changeResolved) "2" else "1"
                    note = "Authority: ${pkg.delivery.changeAuthority}; ${pkg.changeRequest.id} resolved: ${p.changeResolved}."
                }
                else -> {
                    assessed = p.changeResolved || blockingIds.any { p.testAttempts[it]?.feedbackRevealed == true }
                    score = if (!assessed) "Not assessed" else if (p.changeResolved && blockingHandled) "2" else "1"
                    note = "Blocking defect(s) ${blockingIds.joinToString(", ")} handled & retested: $blockingHandled."
                }
            }
            ReusableRubricResult(
                checkId = check.checkId,
                pillarId = check.pillarId,
                pillarName = check.pillarName,
                criterion = check.criterion,
                scoreLabel = score,
                isAssessed = assessed,
                evidenceNote = note,
                realBaRoleMeaning = check.realBaRoleMeaning
            )
        }
    }

    /**
     * Privacy-safe plain-text export strictly from THIS scenario package and learner progress.
     * Excludes account details, private notes, raw transcripts, and hidden pilot results until earned.
     */
    fun buildPortfolioSummary(
        pkg: ScenarioPackage,
        p: ReusableScenarioProgress,
        includePrivateNotes: Boolean = false
    ): String = buildString {
        val comparisons = if (p.businessAcceptanceSigned && p.pilotComparisonRevealed) computeMetricComparisons(pkg) else emptyList()
        val rubric = evaluateRubric(pkg, p)
        val assessed = rubric.count { it.isAssessed }

        appendLine("========================================")
        appendLine(PORTFOLIO_LABEL.uppercase())
        appendLine("========================================")
        appendLine("Project: ${pkg.title} (${pkg.company.name})")
        appendLine("Industry: ${pkg.industry} | Difficulty: ${pkg.difficulty} | Scenario ID: ${pkg.id}")
        appendLine()
        appendLine("1. PROBLEM & MEASURE")
        appendLine(p.problemStatement.trim().ifBlank { "Not recorded yet." })
        if (p.selectedMeasureId.isNotBlank()) appendLine("Selected metric: ${p.selectedMeasureId}")
        appendLine()
        appendLine("2. PROCESS TRACE (${pkg.process.traceHighlight.evidenceId})")
        if (p.traceInspected) {
            appendLine("${pkg.process.traceHighlight.title}: ${pkg.process.traceHighlight.waitingMinutes} min wait vs ${pkg.process.traceHighlight.workMinutes} min work (${pkg.process.traceHighlight.sampleCaveat})")
        } else {
            appendLine("Trace not inspected yet.")
        }
        appendLine()
        appendLine("3. REQUIREMENTS & SCOPE")
        appendLine("Selected: ${p.selectedRequirementIds.sorted().joinToString(", ").ifBlank { "None" }}")
        appendLine("Control links: ${p.linkedControlPairs.joinToString(", ").ifBlank { "None" }}")
        appendLine("Approved scope version: ${if (p.approvedScopeVersion > 0) "v${p.approvedScopeVersion}" else "Not approved"}")
        appendLine()
        appendLine("4. CHANGE REQUEST (${pkg.changeRequest.id})")
        appendLine("Title: ${pkg.changeRequest.title}")
        appendLine("BA recommendation: ${p.changeRecommendation}")
        appendLine("Simulated outcome (${pkg.delivery.changeAuthority}): ${p.changeSponsorOutcome}")
        appendLine()
        appendLine("5. UAT & ACCEPTANCE")
        appendLine("Blocking test(s): ${blockingTestIds(pkg).joinToString(", ")}")
        appendLine("BA acceptance recommendation: ${p.baAcceptanceRecommendation}")
        appendLine("Simulated business decision (${pkg.delivery.businessAcceptanceOwner}): ${if (p.businessAcceptanceSigned) "ACCEPTED" else "PENDING"}")
        appendLine()
        appendLine("6. PILOT TARGETS")
        if (comparisons.isEmpty()) {
            appendLine("Pilot report hidden until business acceptance and calculation review.")
        } else {
            val met = comparisons.count { it.targetMet }
            appendLine("Targets met: $met of ${comparisons.size}")
            comparisons.forEach { c ->
                appendLine("- ${c.metricId} ${c.name}: ${c.baselineText} -> ${c.pilotText} (target ${c.targetText}) [${if (c.targetMet) "MET" else "MISSED"}]")
            }
            appendLine("Caution: ${pkg.outcome.causationNote}")
        }
        appendLine()
        appendLine("7. RUBRIC ($assessed/${rubric.size} CHECKS ASSESSED)")
        rubric.forEach { r ->
            appendLine("- ${r.checkId} (${r.pillarName}): ${r.scoreLabel} — ${r.evidenceNote}")
        }
        if (includePrivateNotes && p.notes.isNotEmpty()) {
            appendLine()
            appendLine("[Optional Private Notes]")
            p.notes.forEach { n -> appendLine("- [${n.type}] ${n.text} (${n.source})") }
        }
        appendLine()
        appendLine("Note: Account email/UID, raw transcripts, private notes, and hidden pilot facts are excluded by default.")
    }

    private fun wordCount(text: String): Int =
        text.trim().split(Regex("\\s+")).count { it.length >= 2 }
}
