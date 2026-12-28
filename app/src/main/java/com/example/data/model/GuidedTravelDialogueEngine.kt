package com.example.data.model

import java.util.Locale

/**
 * PESTLE vs Internal Process exercise items grounded in the travel case context.
 * Intentionally avoids leaking Stage 3+ evidence, tests, or pilot outcomes.
 */
data class TravelPestleItem(
    val id: String,
    val statement: String,
    val expectedCategory: String, // "Economic", "Technological", or "Internal process"
    val feedbackNote: String
)

data class TravelStageCheckResult(
    val isValid: Boolean,
    val missingOrFixHints: List<String>,
    val guidingQuestion: String
)

data class TravelDialogueReply(
    val replyText: String,
    val questionStyle: TravelQuestionStyle,
    val coachingNote: String,
    val unlockedDialogueId: String?,
    val unlockedEvidence: TravelEvidence?,
    val isLeadingChallenge: Boolean,
    val isConfirmation: Boolean,
    val optionalFollowUpPrompt: String?
)

data class TravelNextTask(
    val stageLabel: String,
    val title: String,
    val actionLabel: String,
    val targetStage: Int,
    val isPhase2Complete: Boolean = false,
    val whyChanged: String = ""
)

object GuidedTravelDialogueEngine {

    const val MILESTONE_STAGE1_DISCOVERY = "travel_s1_discovery"
    const val MILESTONE_STAGE2_INTERVIEWS = "travel_s2_interviews"
    const val STAGE1_XP = 30
    const val STAGE2_XP = 40

    val pestleCategories: List<String> = listOf(
        "Economic",
        "Technological",
        "Legal",
        "Internal process"
    )

    /**
     * Derives the PESTLE sorting exercise strictly from the JSON's `discovery.contextFactors`
     * without revealing answers up front.
     */
    fun buildPestleItems(pkg: TravelCasePackage): List<TravelPestleItem> =
        pkg.discovery.contextFactors.mapIndexed { idx, factor ->
            val promptText = when (factor.type.lowercase(Locale.ROOT)) {
                "economic" -> "Support staff spending hours on manual checks carries an opportunity cost."
                "technological" -> "The legacy supplier interface cannot lock a vehicle or guide in real time."
                "internal process" -> "Staff retype trip dates and guide details between two emails and a spreadsheet."
                else -> factor.example
            }
            TravelPestleItem(
                id = "cf_$idx",
                statement = promptText,
                expectedCategory = factor.type,
                feedbackNote = factor.example
            )
        }

    fun fiveWhyPrompts(): List<String> = listOf(
        "Why 1: Why might customers leave at the payment page?",
        "Why 2: Why is availability still pending when they reach payment?",
        "Why 3: Why does Support have to check suppliers manually?",
        "Why 4: Why can't the booking form hold a vehicle and guide automatically?",
        "Why 5: What root constraint or rule needs to be confirmed with stakeholders?"
    )

    fun fishboneCategories(): List<String> = listOf(
        "People",
        "Process",
        "Technology",
        "Policy / Suppliers"
    )

    private fun wordCount(text: String): Int =
        text.trim()
            .split(Regex("\\s+"))
            .map { tok -> tok.filter { it.isLetterOrDigit() } }
            .count { it.length >= 2 }

    fun validateStage1Discovery(
        pkg: TravelCasePackage,
        progress: TravelCaseUserProgress
    ): TravelStageCheckResult {
        val issues = mutableListOf<String>()
        if (wordCount(progress.problemStatement) < 5) {
            issues += "Write the business problem in your own words (at least 5 real words)."
        }
        if (wordCount(progress.affectedUsers) < 2) {
            issues += "Identify who is affected (e.g. customers, support staff, operations)."
        }
        if (progress.selectedMeasureId.isBlank() || pkg.metrics.none { it.id == progress.selectedMeasureId }) {
            issues += "Choose one baseline measure (M1, M2, or M3) to track progress."
        }
        if (wordCount(progress.proposedCause) < 4) {
            issues += "Propose one possible cause (treated as a hypothesis, not a proven fact)."
        }
        if (wordCount(progress.interviewPlan) < 4) {
            issues += "Write a short interview plan stating who you will ask and what you want to learn."
        }

        val filledRootCause = progress.rootCauseEntries.values.count { wordCount(it) >= 2 }
        if (filledRootCause < 2) {
            val modeLabel = if (progress.rootCauseMode == "FISHBONE") "Fishbone branches" else "5 Whys steps"
            issues += "Complete at least 2 $modeLabel to trace possible contributing factors."
        }

        val pestleItems = buildPestleItems(pkg)
        val wrongPestle = pestleItems.count { item ->
            val picked = progress.pestleAssignments[item.id]
            picked == null || !picked.equals(item.expectedCategory, ignoreCase = true)
        }
        if (wrongPestle > 0) {
            issues += "Check your PESTLE sorting: distinguish external Economic/Technological factors from an Internal process issue ($wrongPestle remaining)."
        }

        if (wordCount(progress.supportingEvidenceIdea) < 3 || wordCount(progress.challengingEvidenceIdea) < 3) {
            issues += "List what evidence would SUPPORT and what evidence would CHALLENGE your hypothesis."
        }

        val guiding = if (issues.isEmpty()) {
            "Discovery frame verified. Your hypothesis remains open to test during stakeholder interviews—not a proven cause yet."
        } else {
            "Before interviewing stakeholders, separate what Sam Cooper observed from what still needs evidence. Check: ${issues.first()}"
        }

        return TravelStageCheckResult(
            isValid = issues.isEmpty(),
            missingOrFixHints = issues,
            guidingQuestion = guiding
        )
    }

    /**
     * Classifies a learner's stakeholder interview question to coach elicitation technique.
     */
    fun classifyQuestion(rawQuestion: String): TravelQuestionStyle {
        val q = rawQuestion.trim().lowercase(Locale.ROOT)
        if (wordCount(q) < 2) return TravelQuestionStyle.UNCLEAR

        val leadingPhrases = listOf(
            "isn't it true",
            "isnt it true",
            "don't you think",
            "dont you think",
            "shouldn't we just",
            "shouldnt we just",
            "obviously",
            "clearly we should",
            "just replace",
            "we should replace",
            "must confirm immediately",
            "just confirm immediately",
            "you agree that"
        )
        if (leadingPhrases.any { q.contains(it) }) {
            return TravelQuestionStyle.LEADING
        }

        val confirmingPhrases = listOf(
            "so you mean",
            "to confirm",
            "if i understand",
            "do i have that right",
            "does that mean",
            "are you saying"
        )
        if (confirmingPhrases.any { q.contains(it) }) {
            return TravelQuestionStyle.CLOSED
        }

        val probingTokens = listOf("why", "tell me more", "example", "what happens", "how does", "how do", "evidence", "impact", "when else", "after hours", "exception")
        if (probingTokens.any { q.contains(it) }) {
            return TravelQuestionStyle.PROBING
        }

        val closedStarters = listOf("is ", "are ", "do ", "does ", "did ", "can ", "could ", "will ", "would ", "have ", "has ")
        if (closedStarters.any { q.startsWith(it) }) {
            return TravelQuestionStyle.CLOSED
        }

        val openStarters = listOf("what ", "how ", "which ", "who ", "where ", "when ", "describe", "explain", "walk me")
        if (openStarters.any { q.startsWith(it) }) {
            return TravelQuestionStyle.OPEN
        }

        return TravelQuestionStyle.OPEN
    }

    /**
     * Generates a purely local, deterministic stakeholder reply grounded ONLY in Stage 1/2 evidence.
     * Stage 3+ evidence (E09, E10), tests, pilot outcomes, and final results are strictly unreachable.
     */
    fun respondToQuestion(
        pkg: TravelCasePackage,
        stakeholder: TravelStakeholder,
        rawQuestion: String,
        alreadyUnlockedDialogueIds: Set<String>
    ): TravelDialogueReply {
        val style = classifyQuestion(rawQuestion)
        val tokens = rawQuestion.lowercase(Locale.ROOT)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.isNotBlank() }
            .toSet()

        if (style == TravelQuestionStyle.UNCLEAR) {
            return TravelDialogueReply(
                replyText = "I'm happy to help—could you ask a full question about ${stakeholder.topic.lowercase(Locale.ROOT)}?",
                questionStyle = style,
                coachingNote = "Try an open question in your own words starting with 'What' or 'How'.",
                unlockedDialogueId = null,
                unlockedEvidence = null,
                isLeadingChallenge = false,
                isConfirmation = false,
                optionalFollowUpPrompt = stakeholder.topic
            )
        }

        // Challenge leading assumptions before giving away evidence!
        if (style == TravelQuestionStyle.LEADING) {
            return TravelDialogueReply(
                replyText = "Hold on—I don't want to agree with that assumption before we look at the actual constraints. Ask me neutrally about what happens today, and I'll share the facts.",
                questionStyle = style,
                coachingNote = "Leading questions push stakeholders toward a preset solution. Rephrase as a neutral open question (what happens, when, or why?).",
                unlockedDialogueId = null,
                unlockedEvidence = null,
                isLeadingChallenge = true,
                isConfirmation = false,
                optionalFollowUpPrompt = stakeholder.topic
            )
        }

        val visibleEvidenceById = TravelCaseValidator.visibleEvidence(pkg, maxStage = 2)
            .associateBy { it.id }

        // Find best eligible dialogue node whose `requires` prerequisite is met
        val matchedNode = stakeholder.dialogue
            .filter { node -> node.requires == null || node.requires in alreadyUnlockedDialogueIds }
            .map { node ->
                val hitCount = node.keywords.count { kw ->
                    val normalizedKw = kw.lowercase(Locale.ROOT)
                    normalizedKw in tokens || rawQuestion.lowercase(Locale.ROOT).contains(normalizedKw)
                }
                val preferUnseenBonus = if (node.id !in alreadyUnlockedDialogueIds) 100 else 0
                Triple(node, hitCount, hitCount + if (hitCount > 0) preferUnseenBonus else 0)
            }
            .filter { it.second > 0 }
            .maxByOrNull { it.third }
            ?.first

        if (matchedNode != null) {
            val ev = visibleEvidenceById[matchedNode.unlocks]
            val reply = matchedNode.reply ?: ev?.text
                ?: "Here is what I can share on ${stakeholder.topic.lowercase(Locale.ROOT)}."
            val coaching = when (style) {
                TravelQuestionStyle.CLOSED ->
                    "Good confirmation check! You confirmed a specific detail—pair closed checks with an open follow-up to uncover edge cases."
                TravelQuestionStyle.PROBING ->
                    "Strong probing follow-up! You dug beneath the first answer and surfaced attributable evidence."
                else ->
                    "Good open question. Now try a probing follow-up (ask for an example, exception, or evidence)."
            }
            val followUp = if (matchedNode.requires == null && stakeholder.dialogue.size > 1) {
                "Ask a follow-up about evidence, examples, exceptions, or timing."
            } else {
                null
            }
            return TravelDialogueReply(
                replyText = reply,
                questionStyle = style,
                coachingNote = coaching,
                unlockedDialogueId = matchedNode.id,
                unlockedEvidence = ev,
                isLeadingChallenge = false,
                isConfirmation = style == TravelQuestionStyle.CLOSED,
                optionalFollowUpPrompt = followUp
            )
        }

        // Check if learner jumped straight to a follow-up requiring an earlier node
        val lockedFollowUp = stakeholder.dialogue.firstOrNull {
            it.requires != null && it.requires !in alreadyUnlockedDialogueIds
        }
        val fallbackReply = if (style == TravelQuestionStyle.CLOSED && stakeholder.dialogue.any { it.id in alreadyUnlockedDialogueIds }) {
            "Yes—that aligns with what I just shared. Feel free to summarise it in your own words and save the key fact to your Evidence & Notes drawer."
        } else if (lockedFollowUp != null) {
            "Before we dive into that detail, start with the basics: ${stakeholder.topic}"
        } else {
            "Good point to raise. For my role (${stakeholder.role}), the main goal is: ${stakeholder.goal} Ask me specifically about what happens step by step or any constraints."
        }

        return TravelDialogueReply(
            replyText = fallbackReply,
            questionStyle = style,
            coachingNote = if (style == TravelQuestionStyle.CLOSED) {
                "Confirmation recorded. Make sure you verify the exact source in your Evidence & Notes drawer."
            } else {
                "Try asking specifically about ${stakeholder.topic.lowercase(Locale.ROOT)}."
            },
            unlockedDialogueId = null,
            unlockedEvidence = null,
            isLeadingChallenge = false,
            isConfirmation = style == TravelQuestionStyle.CLOSED,
            optionalFollowUpPrompt = stakeholder.topic
        )
    }

    fun validateStage2Interviews(
        pkg: TravelCasePackage,
        progress: TravelCaseUserProgress
    ): TravelStageCheckResult {
        val issues = mutableListOf<String>()

        val interviewedCount = pkg.stakeholders.count { s ->
            progress.chatMessagesByStakeholder[s.id]?.any { it.fromLearner } == true
        }
        if (interviewedCount < pkg.stakeholders.size) {
            issues += "Interview all 4 stakeholders (${interviewedCount}/4 asked so far)."
        }

        val summariesDone = pkg.stakeholders.count { s ->
            wordCount(progress.stakeholderSummaries[s.id].orEmpty()) >= 4
        }
        if (summariesDone < pkg.stakeholders.size) {
            issues += "Summarise what you heard from all 4 stakeholders (${summariesDone}/4 summarised)."
        }

        val factCount = progress.notesAndEvidence.count { it.entryType == EvidenceEntryType.FACT }
        if (factCount < 2) {
            issues += "Save at least 2 discovered facts into the Evidence & Notes drawer (with source & question)."
        }

        val misplacedGrid = pkg.stakeholders.count { s ->
            val expected = PowerInterestQuadrant.expectedFor(s)
            val placed = PowerInterestQuadrant.fromKey(progress.powerInterestPlacements[s.id])
            placed == null || placed != expected
        }
        if (misplacedGrid > 0) {
            issues += "Place all 4 stakeholders correctly on the Power/Interest Grid ($misplacedGrid to review)."
        }

        val guiding = if (issues.isEmpty()) {
            "Stage 2 verified! All 4 stakeholders interviewed, evidence traced, summaries written, and Power/Interest placements accurate. Stop here before Phase 3."
        } else {
            "Keep gathering verifiable evidence before forming a recommendation. Next: ${issues.first()}"
        }

        return TravelStageCheckResult(
            isValid = issues.isEmpty(),
            missingOrFixHints = issues,
            guidingQuestion = guiding
        )
    }

    /**
     * Single source of truth for the travel project's next task across Home, Studio, and the Case screen.
     */
    fun resolveNextTask(
        pkg: TravelCasePackage,
        progress: TravelCaseUserProgress
    ): TravelNextTask {
        if (!progress.stage1Verified) {
            return TravelNextTask(
                stageLabel = "Stage 1 · Discovery",
                title = "Read Sam Cooper's memo, frame the problem, and test your hypothesis",
                actionLabel = "Continue Discovery",
                targetStage = 1
            )
        }
        if (!progress.stage2Verified) {
            val interviewed = pkg.stakeholders.count { s ->
                progress.chatMessagesByStakeholder[s.id]?.any { it.fromLearner } == true
            }
            val title = when {
                interviewed < pkg.stakeholders.size ->
                    "Interview remaining stakeholders (${interviewed}/4 done)"
                progress.notesAndEvidence.count { it.entryType == EvidenceEntryType.FACT } < 2 ->
                    "Save discovered facts with sources into Evidence & Notes"
                progress.stakeholderSummaries.values.count { wordCount(it) >= 4 } < pkg.stakeholders.size ->
                    "Summarise what you heard from all 4 stakeholders"
                else ->
                    "Place stakeholders on the Power/Interest Grid and verify Stage 2"
            }
            return TravelNextTask(
                stageLabel = "Stage 2 · Interviews",
                title = title,
                actionLabel = "Continue Interviews",
                targetStage = 2
            )
        }
        if (!progress.stage3Verified) {
            val title = when {
                wordCount(progress.processInvestigationPlan) < 4 || progress.selectedProcessModel.isBlank() ->
                    "Plan how to investigate delays and choose a process model"
                progress.asIsSteps.isEmpty() || progress.asIsSteps.any { it.owner.isBlank() } ->
                    "Build the As-Is process, assign owners, and tag delays"
                !progress.bookingTraceInspected ->
                    "Inspect the booking trace (E09) to compare waiting vs staff work"
                !progress.toBeCopiedFromAsIs ->
                    "Copy As-Is to design an improved To-Be process"
                GuidedTravelStage3Engine.evaluateDesignChallenges(progress).isNotEmpty() ->
                    "Resolve E04/E05 safeguard warnings in your To-Be process"
                else ->
                    "Compare options, verify benefit estimate, and complete Stage 3"
            }
            return TravelNextTask(
                stageLabel = "Stage 3 · Process Model",
                title = title,
                actionLabel = "Continue Process Modelling",
                targetStage = 3
            )
        }
        if (!progress.stage4Verified) {
            val exCount = pkg.requirementExercises.size.coerceAtLeast(1)
            val exDone = (0 until exCount).count { idx ->
                val attempt = progress.statementAttempts[idx.toString()] ?: return@count false
                GuidedTravelStage4Engine.validateStatementAttempt(attempt).isEmpty()
            }
            val title = when {
                exDone < exCount ->
                    "Classify & rewrite raw requirement statements ($exDone/$exCount done)"
                progress.traceabilityLinks.size < 2 ->
                    "Build your requirement model and traceability links"
                progress.selectedSprintRequirementIds.isEmpty() ->
                    "Prioritise requirements and fit scope within 8 points"
                progress.deliveryApproach == DeliveryApproachChoice.UNDECIDED.name ->
                    "Justify your delivery approach (Agile, Predictive, or Hybrid)"
                else ->
                    "Verify Stage 4 requirements and review readiness"
            }
            return TravelNextTask(
                stageLabel = "Stage 4 · Requirements",
                title = title,
                actionLabel = "Continue Requirements",
                targetStage = 4
            )
        }
        if (!progress.scopeApproved || !progress.sprintStarted) {
            return TravelNextTask(
                stageLabel = "Phase 3 Complete · Review Ready",
                title = "Inspect scope, capacity & approvals to start delivery for ${pkg.company.name}",
                actionLabel = "Open Review & Approve Scope",
                targetStage = 5,
                isPhase2Complete = true,
                whyChanged = "Stage 4 requirements verified; explicit Sponsor, Finance & Operations approval is required before starting delivery."
            )
        }
        if (!progress.cr1Resolved && progress.cr1Triggered) {
            return TravelNextTask(
                stageLabel = "Stage 5 · CR1 Change Review",
                title = "Assess Operations' instant-confirmation change request (CR1) before advancing affected cards",
                actionLabel = "Review CR1",
                targetStage = 6,
                isPhase2Complete = true,
                whyChanged = progress.lastNextTaskReason.ifBlank {
                    "CR1 was triggered after scope approval and sprint start, pausing affected items (R1, R3, R4)."
                }
            )
        }
        if (!progress.businessAcceptanceSigned) {
            val t3 = progress.uatAttempts["T3"]
            val title = when {
                t3 != null && t3.feedbackRevealed && !t3.retestVerified ->
                    "Resolve blocking defect T3 (defect report, correction & retest) before acceptance"
                progress.uatAttempts.values.count { it.feedbackRevealed } < pkg.tests.size ->
                    "Evaluate UAT scenarios T1–T7 (${progress.uatAttempts.values.count { it.feedbackRevealed }}/${pkg.tests.size} reviewed)"
                else ->
                    "Recommend acceptance/rejection as BA so Travel Operations Lead can decide"
            }
            return TravelNextTask(
                stageLabel = "Stage 5 · Delivery & UAT",
                title = title,
                actionLabel = "Open UAT T1–T7",
                targetStage = 7,
                isPhase2Complete = true,
                whyChanged = progress.lastNextTaskReason.ifBlank {
                    "CR1 is resolved; delivery verification and acceptance checks (T1–T7) are now next."
                }
            )
        }
        if (!progress.benefitsVerified) {
            return TravelNextTask(
                stageLabel = "Stage 5 · Pilot Results (E10)",
                title = "Calculate and interpret pilot results before viewing the target comparison",
                actionLabel = "Open E10 Benefits",
                targetStage = 8,
                isPhase2Complete = true,
                whyChanged = progress.lastNextTaskReason.ifBlank {
                    "Business acceptance signed; pilot report E10 is now unlocked to separate delivery from business value."
                }
            )
        }
        if (!progress.debriefVisited) {
            return TravelNextTask(
                stageLabel = "Stage 5 · Project Debrief Ready",
                title = "Review your skills debrief, portfolio summary & follow-up on ${pkg.company.name}",
                actionLabel = "View my project debrief",
                targetStage = 9,
                isPhase2Complete = true,
                whyChanged = progress.lastNextTaskReason.ifBlank {
                    "Benefits review completed (2/3 targets met). Your evidence-based debrief and portfolio summary are ready."
                }
            )
        }
        if (!progress.followUpOpened) {
            return TravelNextTask(
                stageLabel = "Stage 5 · Follow-Up Investigation",
                title = "Open a same-project follow-up on the remaining 19% payment-page abandonment",
                actionLabel = "Plan Follow-Up",
                targetStage = 8,
                isPhase2Complete = true,
                whyChanged = progress.lastNextTaskReason.ifBlank {
                    "Two of three business targets were met; remaining abandonment needs a follow-up investigation."
                }
            )
        }
        return TravelNextTask(
            stageLabel = "Stage 5 · Debrief & Portfolio Ready",
            title = GuidedTravelPhase4Engine.PILOT_HEADLINE,
            actionLabel = "View my project debrief",
            targetStage = 9,
            isPhase2Complete = true,
            whyChanged = "Follow-up opened on the same project while preserving accepted release, pilot results, and debrief."
        )
    }
}
