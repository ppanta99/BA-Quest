package com.example.data.model

/**
 * Pure domain engine for Phase 5:
 * - Assesses all 8 checks from the bundled `travel_booking_v1.json` rubric using ONLY verifiable actions
 *   (never grading writing by word count or keywords).
 * - Keeps `NOT_ASSESSED` separate from `0` and flags older saves as `Independence not recorded`.
 * - Tracks first attempt, assistance used, and later revisions separately.
 * - Credits sound judgement on T3 defect detection/retest (simulated defect is NOT learner's mistake).
 * - Builds privacy-safe plain-text Portfolio Summaries labeled "Simulated BA practice — not client work".
 * - Drives the separate offline Transfer Diagnostic Case ("Meadowbrook Outpatient Clinic").
 *
 * Guarantees: zero AI/network calls, zero XP/badge mutations, zero invented work.
 */
object GuidedTravelPhase5Engine {

    const val PORTFOLIO_LABEL = "Simulated BA practice — not client work"
    const val TRANSFER_CASE_ID = "transfer-clinic-intake-01"
    const val TRANSFER_CASE_TITLE = "Meadowbrook Outpatient Clinic · SMS Reminder Conflict"

    private const val NOT_RECORDED_HINT = "Older save lacks attempt/hint history — independence not recorded."

    val transferEvidence: List<TravelTransferEvidenceItem> = listOf(
        TravelTransferEvidenceItem(
            id = "C01",
            source = "Reception Supervisor",
            text = "24% of patients missed follow-up appointments last month. Staff say sending full clinic name, clinician and reason in SMS will cut no-shows quickly."
        ),
        TravelTransferEvidenceItem(
            id = "C02",
            source = "Privacy & Compliance Officer",
            text = "Shared family phones are common. Unencrypted SMS must NEVER include diagnosis, department or sensitive clinic details before identity verification."
        ),
        TravelTransferEvidenceItem(
            id = "C03",
            source = "Clinic Operations Lead",
            text = "Two-week check-in audit: 18 missed slots followed wrong mobile numbers; 9 followed unclear reschedule instructions; remaining reasons were unrecorded."
        )
    )

    val baLevelComplexities: List<TravelBaLevelComplexity> = listOf(
        TravelBaLevelComplexity(
            level = "Junior BA",
            complexityFocus = "Clear problem framing, structured elicitation, basic process & exception mapping, and traceable requirements with guidance.",
            exampleShift = "Single workflow, 3–4 stakeholders, known constraints (E04/E05), verifying one blocking defect before acceptance."
        ),
        TravelBaLevelComplexity(
            level = "Mid-Level BA",
            complexityFocus = "Managing conflicting stakeholder goals, trade-offs under fixed capacity, ambiguous legacy dependencies, and partial pilot outcomes.",
            exampleShift = "Evaluating competing metrics (e.g. no-shows vs privacy risk), choosing between interim fixes and deferral, separating correlation from causation."
        ),
        TravelBaLevelComplexity(
            level = "Senior BA",
            complexityFocus = "Leading multi-team governance, shaping solution strategy across systems, challenging unverified assumptions, and owning benefits governance.",
            exampleShift = "Structuring cross-department decision authority, defining measurable discovery experiments for unexplained residual loss, and aligning policy/platform roadmaps."
        )
    )

    fun evaluateDebrief(
        pkg: TravelCasePackage,
        progress: TravelCaseUserProgress
    ): TravelSkillDebrief {
        val checks = buildRubricChecks(pkg, progress)
        val assessed = checks.count { it.isAssessed }
        val isComplete = assessed == checks.size

        // Pick one strength (highest assessed score), one gap (lowest assessed score or unassessed), and one task.
        val strength = checks
            .filter { it.isAssessed && it.score == TravelRubricScore.TWO }
            .firstOrNull()
            ?: checks.filter { it.isAssessed && it.score == TravelRubricScore.ONE }.firstOrNull()

        val gap = checks
            .filter { it.isAssessed && it.score == TravelRubricScore.ZERO }
            .firstOrNull()
            ?: checks.filter { it.isAssessed && it.score == TravelRubricScore.ONE }.firstOrNull()
            ?: checks.firstOrNull { !it.isAssessed }

        val strengthHeadline = strength?.let {
            "Strength: ${it.pillarName} — ${it.criterion}"
        } ?: "Strength: Not enough assessed checks yet — complete the next stage to generate evidence."

        val gapHeadline = when {
            gap == null -> "Gap: All 8 checks independently demonstrated with recorded evidence."
            !gap.isAssessed -> "Unassessed area: ${gap.pillarName} — ${gap.criterion} (Not assessed yet, not scored as zero)."
            gap.score == TravelRubricScore.ZERO -> "Priority gap: ${gap.pillarName} — ${gap.criterion} (missing or unsafe)."
            else -> "Growth area: ${gap.pillarName} — ${gap.criterion} (partial or completed with support)."
        }

        val recommendedPillarId = gap?.pillarId ?: "P4"
        val recommendedTask = when (recommendedPillarId) {
            "P1" -> "Practice asking a neutral open question, one probing follow-up, and a source-linked confirmation in the Transfer Diagnostic Case."
            "P2" -> "Separate observed facts from unverified claims and define a falsifiable check in the Transfer Diagnostic Case."
            "P3" -> "Write one traceable rule covering both normal and exception behaviour within constraints."
            else -> "Resolve the conflicting goals in the Meadowbrook Outpatient Clinic diagnostic without violating privacy controls."
        }

        val deliveryTitle = when {
            progress.businessAcceptanceSigned -> "Delivery accepted"
            progress.uatAttempts["T3"]?.let { it.feedbackRevealed && !it.retestVerified } == true ->
                "Delivery blocked (T3 defect pending retest)"
            !progress.scopeApproved -> "Delivery not started (scope awaiting approval)"
            else -> "Delivery in progress (acceptance pending)"
        }
        val deliveryDetail = when {
            progress.businessAcceptanceSigned ->
                "Simulated decision by ${pkg.delivery.businessAcceptanceOwner}: Accepted after T1–T7 review and verified T3 retest (original failure preserved)."
            progress.uatAttempts["T3"]?.let { it.feedbackRevealed && !it.retestVerified } == true ->
                "Blocking defect T3 (funds captured while guide pending) remains unresolved; acceptance cannot be granted."
            else -> "You act as the BA recommending acceptance or rejection; ${pkg.delivery.businessAcceptanceOwner} owns the business decision."
        }

        val comparison = GuidedTravelPhase4Engine.computePilotComparison(pkg, progress.businessAcceptanceSigned)
        val businessTitle = if (comparison != null && progress.pilotComparisonRevealed) {
            "${comparison.targetsMetCount} of ${comparison.totalTargetsCount} business targets met"
        } else if (progress.businessAcceptanceSigned) {
            "Pilot report (E10) unlocked — awaiting calculation"
        } else {
            "Pilot targets not yet measured (E10 locked)"
        }
        val businessDetail = if (comparison != null && progress.pilotComparisonRevealed) {
            "Delivery acceptance does not guarantee every business target. M2 (96 <= 120 min/day) and M3 (0 duplicates) met target; M1 (19% vs <= 15% ceiling) did not."
        } else {
            "Separate business value from delivery acceptance. Pilot figures stay locked until business acceptance is signed."
        }

        val whyMissed = if (comparison != null && progress.pilotComparisonRevealed) {
            "Payment-page abandonment improved from 27% (270/1,000) to 19% (190/1,000), which is still 4 percentage points above the 15% ceiling."
        } else {
            "Abandonment gap will be reviewed once E10 pilot calculations are completed."
        }

        val followUpSummary = if (progress.followUpOpened) {
            "Follow-up open on ${pkg.id}: Owner ${progress.followUpOwner.ifBlank { "unassigned" }} · Review: ${progress.followUpReviewWhen.ifBlank { "TBD" }}."
        } else {
            "No follow-up opened yet on ${pkg.id}."
        }

        return TravelSkillDebrief(
            checks = checks,
            assessedCount = assessed,
            totalChecks = checks.size,
            isCompleteAssessment = isComplete,
            strengthHeadline = strengthHeadline,
            gapHeadline = gapHeadline,
            recommendedPracticeTask = recommendedTask,
            recommendedPillarId = recommendedPillarId,
            deliveryOutcomeTitle = deliveryTitle,
            deliveryOutcomeDetail = deliveryDetail,
            businessOutcomeTitle = businessTitle,
            businessOutcomeDetail = businessDetail,
            whyAbandonmentMissed = whyMissed,
            followUpSummary = followUpSummary,
            causationCaution = "A single simulated pilot does not establish causation or prove cash savings. Review comparable traffic, supplier hours, and payment decline rates before claiming impact."
        )
    }

    private fun buildRubricChecks(
        pkg: TravelCasePackage,
        p: TravelCaseUserProgress
    ): List<TravelRubricCheckResult> {
        val hasModernMeta = p.recordHasIndependenceMetadata
        val followUpNodeIds = setOf("S1b", "S2b", "S3b", "S4b")
        val allMsgs = p.chatMessagesByStakeholder.values.flatten()
        val learnerMsgs = allMsgs.filter { it.fromLearner }
        val openOrProbingCount = learnerMsgs.count {
            it.questionStyle == TravelQuestionStyle.OPEN || it.questionStyle == TravelQuestionStyle.PROBING
        }
        val unlockedFollowUps = p.unlockedDialogueIds.filter { it in followUpNodeIds }
        val leadingCount = learnerMsgs.count { it.questionStyle == TravelQuestionStyle.LEADING }

        val p11Assessed = learnerMsgs.isNotEmpty() || p.stage2Verified
        val p11Ind = when {
            !p11Assessed -> TravelIndependenceStatus.NOT_RECORDED
            p.stage2Assisted -> TravelIndependenceStatus.ASSISTED_WITH_EXAMPLE
            !hasModernMeta -> TravelIndependenceStatus.NOT_RECORDED
            else -> TravelIndependenceStatus.INDEPENDENT
        }
        val p11Score = when {
            !p11Assessed -> TravelRubricScore.NOT_ASSESSED
            openOrProbingCount >= 1 && unlockedFollowUps.isNotEmpty() && !p.stage2Assisted -> TravelRubricScore.TWO
            openOrProbingCount >= 1 || p.stage2Verified -> TravelRubricScore.ONE
            else -> TravelRubricScore.ZERO
        }

        // P1.2: Confirm interpretation & identify source
        val factNotesWithSource = p.notesAndEvidence.filter {
            it.entryType == EvidenceEntryType.FACT && it.source.isNotBlank()
        }
        val p12Assessed = p.confirmedStakeholderIds.isNotEmpty() || factNotesWithSource.isNotEmpty() || p.stage2Verified
        val p12Score = when {
            !p12Assessed -> TravelRubricScore.NOT_ASSESSED
            p.confirmedStakeholderIds.isNotEmpty() && factNotesWithSource.size >= 2 && !p.stage2Assisted -> TravelRubricScore.TWO
            factNotesWithSource.isNotEmpty() || p.confirmedStakeholderIds.isNotEmpty() -> TravelRubricScore.ONE
            else -> TravelRubricScore.ZERO
        }

        // P2.1: Facts vs hypothesis & propose a test (Stage 1 + Stage 3 E09 trace)
        val p21Assessed = p.stage1Verified || p.bookingTraceInspected
        val e09Correct = p.bookingTraceInspected &&
            p.waitingVsWorkAnswer == TraceInterpretationChoice.WAITING_NOT_WORK.name &&
            p.traceIsAverageAnswer == TraceSampleChoice.SINGLE_EXAMPLE_ONLY.name
        val p21Ind = when {
            !p21Assessed -> TravelIndependenceStatus.NOT_RECORDED
            p.stage1Assisted -> TravelIndependenceStatus.ASSISTED_WITH_EXAMPLE
            !hasModernMeta -> TravelIndependenceStatus.NOT_RECORDED
            else -> TravelIndependenceStatus.INDEPENDENT
        }
        val p21Score = when {
            !p21Assessed -> TravelRubricScore.NOT_ASSESSED
            p.stage1Verified && e09Correct && !p.stage1Assisted -> TravelRubricScore.TWO
            p.stage1Verified || e09Correct -> TravelRubricScore.ONE
            else -> TravelRubricScore.ZERO
        }

        // P2.2: Model fit & bottleneck
        val p22Assessed = p.selectedProcessModel.isNotBlank() || p.stage3Verified
        val validModelFit = p.selectedProcessModel in setOf("SWIMLANE", "BPMN_WITH_LANES", "BPMN", "VALUE_STREAM_MAP")
        val hasBottleneckTag = p.asIsSteps.any { it.isDelay } && p.asIsSteps.any { it.isDuplicateEntry }
        val p22Ind = when {
            !p22Assessed -> TravelIndependenceStatus.NOT_RECORDED
            p.stage3Assisted -> TravelIndependenceStatus.ASSISTED_WITH_EXAMPLE
            !hasModernMeta -> TravelIndependenceStatus.NOT_RECORDED
            else -> TravelIndependenceStatus.INDEPENDENT
        }
        val p22Score = when {
            !p22Assessed -> TravelRubricScore.NOT_ASSESSED
            validModelFit && hasBottleneckTag && p.toBeCopiedFromAsIs && !p.stage3Assisted -> TravelRubricScore.TWO
            validModelFit || hasBottleneckTag -> TravelRubricScore.ONE
            else -> TravelRubricScore.ZERO
        }

        // P3.1: Traceable, measurable requirement with exception (copied worked example NEVER gets 2!)
        val anyExampleCopied = p.statementAttempts.values.any { it.workedExampleShown }
        val hasE04Trace = GuidedTravelStage4Engine.hasPaymentSafeguardTraceability(p.traceabilityLinks)
        val p31Assessed = p.traceabilityLinks.isNotEmpty() || p.statementAttempts.isNotEmpty() || p.stage4Verified
        val p31Ind = when {
            !p31Assessed -> TravelIndependenceStatus.NOT_RECORDED
            anyExampleCopied || p.stage4Assisted -> TravelIndependenceStatus.ASSISTED_WITH_EXAMPLE
            !hasModernMeta -> TravelIndependenceStatus.NOT_RECORDED
            else -> TravelIndependenceStatus.INDEPENDENT
        }
        val p31Score = when {
            !p31Assessed -> TravelRubricScore.NOT_ASSESSED
            hasE04Trace && p.traceabilityLinks.size >= 2 && !anyExampleCopied && !p.stage4Assisted -> TravelRubricScore.TWO
            hasE04Trace || p.traceabilityLinks.isNotEmpty() -> TravelRubricScore.ONE
            else -> TravelRubricScore.ZERO
        }

        // P3.2: Release scope within capacity
        val cap = GuidedTravelStage4Engine.calculateCapacity(pkg, p.selectedSprintRequirementIds)
        val p32Assessed = p.selectedSprintRequirementIds.isNotEmpty() || p.scopeApproved
        val p32Score = when {
            !p32Assessed -> TravelRubricScore.NOT_ASSESSED
            cap.isOverCapacity || cap.missingMustSafeguards.isNotEmpty() -> TravelRubricScore.ZERO
            p.scopeApproved && !p.stage4Assisted -> TravelRubricScore.TWO
            !cap.isOverCapacity && cap.missingMustSafeguards.isEmpty() -> TravelRubricScore.ONE
            else -> TravelRubricScore.ZERO
        }

        // P4.1: Resolve conflicting goals & identify decision owner
        val cr1Rec = runCatching { TravelChangeRecommendation.valueOf(p.cr1InitialRecommendation) }
            .getOrDefault(TravelChangeRecommendation.UNDECIDED)
        val p41Assessed = p.scopeApproved || p.cr1DecisionHistory.isNotEmpty()
        val unsafeTriedOnly = p.cr1DecisionHistory.any {
            it.sponsorDecision == TravelSponsorDecision.REJECTED_UNSAFE.name
        } && !p.cr1Resolved
        val allSignOffsRecorded = p.sponsorApprovalChecked && p.financeApprovalChecked && p.opsApprovalChecked
        val p41Score = when {
            !p41Assessed -> TravelRubricScore.NOT_ASSESSED
            unsafeTriedOnly -> TravelRubricScore.ZERO
            allSignOffsRecorded && p.cr1Resolved && cr1Rec.isSafePath && p.cr1DecisionHistory.none { it.sponsorDecision == TravelSponsorDecision.REJECTED_UNSAFE.name } -> TravelRubricScore.TWO
            allSignOffsRecorded || p.cr1Resolved -> TravelRubricScore.ONE
            else -> TravelRubricScore.ZERO
        }

        // P4.2: Change impact, protect controls & request retest (T3 failure is NOT learner's mistake!)
        val t3 = p.uatAttempts["T3"]
        val t3JudgedSoundly = t3 != null && t3.originalFailurePreserved && t3.defectReport.isNotBlank() && t3.retestVerified
        val e04E05Checked = "E04" in p.cr1InspectedEvidenceIds && "E05" in p.cr1InspectedEvidenceIds
        val p42Assessed = p.cr1Resolved || (t3?.feedbackRevealed == true)
        val p42Score = when {
            !p42Assessed -> TravelRubricScore.NOT_ASSESSED
            p.cr1Resolved && e04E05Checked && t3JudgedSoundly -> TravelRubricScore.TWO
            p.cr1Resolved || (t3?.feedbackRevealed == true && t3.defectReport.isNotBlank()) -> TravelRubricScore.ONE
            t3?.feedbackRevealed == true && !t3.retestVerified -> TravelRubricScore.ONE
            else -> TravelRubricScore.ZERO
        }

        val firstCr1Attempt = p.cr1DecisionHistory.lastOrNull()?.let {
            "First CR1 choice: ${it.learnerRecommendation.replace('_', ' ')} (${it.sponsorDecision.replace('_', ' ')})"
        } ?: "No CR1 attempt yet"

        return listOf(
            TravelRubricCheckResult(
                checkId = "P1_1", pillarId = "P1", pillarName = "Elicitation & questioning",
                criterion = "Ask an open question and a relevant follow-up.",
                score = p11Score, isAssessed = p11Assessed, independenceStatus = p11Ind,
                learnerAction = "${learnerMsgs.size} question(s) asked ($openOrProbingCount open/probing, $leadingCount leading).",
                supportingEvidence = if (unlockedFollowUps.isEmpty()) "No prerequisite follow-up unlocked." else "Unlocked follow-ups: ${unlockedFollowUps.joinToString(", ")}.",
                whyResult = if (p11Score == TravelRubricScore.TWO) "You asked open/probing questions and followed up to unlock deeper evidence." else "Combine an open question with a probing follow-up node.",
                firstAttemptNote = learnerMsgs.firstOrNull()?.text ?: "No question recorded",
                assistanceUsed = if (p.stage2Assisted) "Optional interview examples shown" else if (!hasModernMeta) NOT_RECORDED_HINT else "No worked examples used",
                revisionNote = if (leadingCount > 0) "Rephrased after leading-question coaching." else "No leading-question block recorded.",
                selfReviewPrompt = "Self-review: Were my questions neutral and focused on facts rather than preset solutions?",
                realBaRoleMeaning = "In a real BA role, neutral open and follow-up questions prevent stakeholders from agreeing with wrong assumptions."
            ),
            TravelRubricCheckResult(
                checkId = "P1_2", pillarId = "P1", pillarName = "Elicitation & questioning",
                criterion = "Confirm an interpretation and identify its source.",
                score = p12Score, isAssessed = p12Assessed, independenceStatus = p11Ind,
                learnerAction = "${p.confirmedStakeholderIds.size} stakeholder confirmation(s); ${factNotesWithSource.size} source-linked fact(s) saved.",
                supportingEvidence = factNotesWithSource.take(3).joinToString("; ") { "${it.evidenceId ?: "Note"} (${it.source})" }.ifBlank { "No sourced facts saved." },
                whyResult = if (p12Score == TravelRubricScore.TWO) "You confirmed understanding and traced facts to named sources." else "Use a closed confirmation check and save facts with their source.",
                firstAttemptNote = factNotesWithSource.firstOrNull()?.text ?: "No fact saved yet",
                assistanceUsed = if (p.stage2Assisted) "Supported during Stage 2" else if (!hasModernMeta) NOT_RECORDED_HINT else "No worked examples used",
                revisionNote = "Preserved in Evidence & Notes drawer.",
                selfReviewPrompt = "Self-review: Did I separate observed facts from assumptions in my notes?",
                realBaRoleMeaning = "Tracing every claim back to a named source keeps decisions defensible during audits and sign-offs."
            ),
            TravelRubricCheckResult(
                checkId = "P2_1", pillarId = "P2", pillarName = "Process & analytical thinking",
                criterion = "Distinguish observed facts from a hypothesis and propose a test.",
                score = p21Score, isAssessed = p21Assessed, independenceStatus = p21Ind,
                learnerAction = "Stage 1 verified: ${p.stage1Verified}; E09 trace correctly interpreted: $e09Correct.",
                supportingEvidence = "E09 check: waiting vs work = ${p.waitingVsWorkAnswer}, single example = ${p.traceIsAverageAnswer}.",
                whyResult = if (p21Score == TravelRubricScore.TWO) "You framed a testable hypothesis and separated 18 min wait from 5 min work (single booking)." else "Complete Stage 1 and E09 trace interpretation.",
                firstAttemptNote = if (p.selectedMeasureId.isNotBlank()) "Measure chosen: ${p.selectedMeasureId}" else "Not started",
                assistanceUsed = if (p.stage1Assisted) "Stage 1 hint/example used" else if (!hasModernMeta) NOT_RECORDED_HINT else "Independent",
                revisionNote = "Both supporting and challenging evidence ideas kept.",
                selfReviewPrompt = "Self-review (not auto-scored): Does my test idea actually check whether my hypothesis could be false?",
                realBaRoleMeaning = "Real BAs resist jumping to root causes from small samples or confusing wait time with staff effort."
            ),
            TravelRubricCheckResult(
                checkId = "P2_2", pillarId = "P2", pillarName = "Process & analytical thinking",
                criterion = "Choose a model for a purpose and explain a bottleneck.",
                score = p22Score, isAssessed = p22Assessed, independenceStatus = p22Ind,
                learnerAction = "Model: ${p.selectedProcessModel.ifBlank { "None" }}; As-Is v${p.asIsVersion}, To-Be v${p.toBeVersion}.",
                supportingEvidence = "Delay steps tagged: ${p.asIsSteps.count { it.isDelay }}; Duplicate entry tagged: ${p.asIsSteps.count { it.isDuplicateEntry }}.",
                whyResult = if (p22Score == TravelRubricScore.TWO) "Model fits handoff/delay analysis and preserves both As-Is and To-Be versions." else "Select a lane/flow model, tag delays/duplicates, and design To-Be from As-Is.",
                firstAttemptNote = "Initial As-Is build seeded scrambled.",
                assistanceUsed = if (p.stage3Assisted) "Stage 3 guidance/example used" else if (!hasModernMeta) NOT_RECORDED_HINT else "Independent",
                revisionNote = "Preserved As-Is v${p.asIsVersion} alongside To-Be v${p.toBeVersion}.",
                selfReviewPrompt = "Self-review (not auto-scored): Did my explanation clearly link the bottleneck to ownership and handoffs?",
                realBaRoleMeaning = "Picking the right diagram prevents over-engineering simple rules or hiding exception paths."
            ),
            TravelRubricCheckResult(
                checkId = "P3_1", pillarId = "P3", pillarName = "Requirements & prioritisation",
                criterion = "Write a traceable, measurable requirement with an exception.",
                score = p31Score, isAssessed = p31Assessed, independenceStatus = p31Ind,
                learnerAction = "${p.traceabilityLinks.size} traceability link(s); E04 → R3 safeguard linked: $hasE04Trace.",
                supportingEvidence = if (anyExampleCopied) "Worked example viewed during raw-statement exercise (marked assisted)." else "No worked example copied.",
                whyResult = when {
                    p31Score == TravelRubricScore.NOT_ASSESSED -> "Not yet attempted."
                    anyExampleCopied -> "Worked example was shown, so score is capped at 1 (supported) instead of 2 (independent)."
                    p31Score == TravelRubricScore.TWO -> "Independently linked E04 → R3 safeguard with testable exception check."
                    else -> "Add complete traceability linking E04 → R3 with a blocking exception check."
                },
                firstAttemptNote = "${p.statementAttempts.size} raw statement attempt(s) saved.",
                assistanceUsed = if (anyExampleCopied || p.stage4Assisted) "Worked example shown (capped at 1)" else if (!hasModernMeta) NOT_RECORDED_HINT else "Independent (guiding questions do not penalise)",
                revisionNote = "${p.decisionHistory.size} upstream revision(s) recorded.",
                selfReviewPrompt = "Self-review (not auto-scored): Is every requirement unambiguous, measurable, and testable on failure?",
                realBaRoleMeaning = "Traceable requirements with exception rules protect teams from building half-specified happy paths."
            ),
            TravelRubricCheckResult(
                checkId = "P3_2", pillarId = "P3", pillarName = "Requirements & prioritisation",
                criterion = "Justify the release scope within capacity.",
                score = p32Score, isAssessed = p32Assessed, independenceStatus = p31Ind,
                learnerAction = "Scope selected: ${p.selectedSprintRequirementIds.sorted().joinToString(", ").ifBlank { "None" }} (${cap.selectedPoints}/${cap.capacityLimit} pts).",
                supportingEvidence = if (p.approvedScopeHistory.isNotEmpty()) "${p.approvedScopeHistory.size} frozen scope version(s) preserved." else cap.statusLabel,
                whyResult = if (p32Score == TravelRubricScore.TWO) "Scope stayed within 8 pts with Must safeguards (R3/R4) and formal approval." else cap.statusLabel,
                firstAttemptNote = "Latest capacity check: ${cap.statusLabel}",
                assistanceUsed = if (p.stage4Assisted) "Stage 4 assisted" else if (!hasModernMeta) NOT_RECORDED_HINT else "Independent",
                revisionNote = if (p.approvedScopeVersion > 1) "Updated to Scope v${p.approvedScopeVersion} after CR1." else "Single baseline version.",
                selfReviewPrompt = "Self-review (not auto-scored): Did I clearly explain why Should/Could items waited?",
                realBaRoleMeaning = "Defensible capacity trade-offs stop teams from quietly dropping mandatory controls to hit deadlines."
            ),
            TravelRubricCheckResult(
                checkId = "P4_1", pillarId = "P4", pillarName = "Stakeholder & change handling",
                criterion = "Resolve conflicting goals and identify the decision owner.",
                score = p41Score, isAssessed = p41Assessed, independenceStatus = if (!hasModernMeta && p41Assessed) TravelIndependenceStatus.NOT_RECORDED else TravelIndependenceStatus.INDEPENDENT,
                learnerAction = "Approvals recorded (Sponsor=${p.sponsorApprovalChecked}, Finance=${p.financeApprovalChecked}, Ops=${p.opsApprovalChecked}); BA acceptance rec: ${p.baAcceptanceRecommendation}.",
                supportingEvidence = "CR1 decision authority respected; simulated sign-offs attributed to Sponsor, Finance & Travel Operations Lead.",
                whyResult = if (p41Score == TravelRubricScore.TWO) "Respected decision authority and resolved competing Operations vs Finance goals safely." else "Complete sign-offs and choose a safe CR1 path protecting E04/E05.",
                firstAttemptNote = firstCr1Attempt,
                assistanceUsed = "No worked example copied",
                revisionNote = if (p.cr1DecisionHistory.size > 1) "Revised safely after initial refusal." else "Single decision path recorded.",
                selfReviewPrompt = "Self-review (not auto-scored): Did I stay in the BA advisory role rather than approving unilaterally?",
                realBaRoleMeaning = "Senior BAs broker trade-offs and route approval to accountable owners instead of absorbing risk silently."
            ),
            TravelRubricCheckResult(
                checkId = "P4_2", pillarId = "P4", pillarName = "Stakeholder & change handling",
                criterion = "Explain the change impact, protect controls and request retest when needed.",
                score = p42Score, isAssessed = p42Assessed, independenceStatus = if (!hasModernMeta && p42Assessed) TravelIndependenceStatus.NOT_RECORDED else TravelIndependenceStatus.INDEPENDENT,
                learnerAction = "CR1 E04/E05 inspected: $e04E05Checked; T3 failure preserved & retested: $t3JudgedSoundly.",
                supportingEvidence = "Simulated T3 defect is NOT your mistake—identifying the failure, logging the defect, and requesting a separate retest earned credit.",
                whyResult = if (p42Score == TravelRubricScore.TWO) "Protected E04/E05 controls through CR1 and handled T3 defect/retest cleanly." else "Inspect E04/E05 for CR1 and complete T3 defect report, fix note, and separate retest.",
                firstAttemptNote = if (t3?.originalFailurePreserved == true) "T3 initial failure preserved in audit trail." else "T3 not yet verified.",
                assistanceUsed = "Deterministic case rules only (no AI)",
                revisionNote = if (p.approvedScopeVersion > 1) "Selective reopen applied only to CR1-affected items." else "Approved scope preserved unchanged.",
                selfReviewPrompt = "Self-review (not auto-scored): Did I clearly separate change impact across R1, R3, R4 while keeping R2 untouched?",
                realBaRoleMeaning = "Calling out a blocking defect and requiring retest protects customers and financial integrity."
            )
        )
    }

    /**
     * Generates a privacy-safe, factual plain-text portfolio summary from actual learner records ONLY.
     * Excludes account email/UID, private notes, raw interview transcripts, and hidden case facts by default.
     * Never invents missing work. Never uploads or shares automatically.
     */
    fun buildPortfolioSummary(
        pkg: TravelCasePackage,
        progress: TravelCaseUserProgress,
        debrief: TravelSkillDebrief,
        includePrivateNotes: Boolean = false,
        includeRawTranscripts: Boolean = false
    ): String = buildString {
        appendLine("========================================")
        appendLine(PORTFOLIO_LABEL.uppercase())
        appendLine("========================================")
        appendLine("Project: ${pkg.title} (${pkg.company.name})")
        appendLine("Case ID: ${pkg.id} | Difficulty: ${pkg.difficulty}")
        appendLine()

        appendLine("1. BUSINESS PROBLEM")
        appendLine(progress.problemStatement.trim().ifBlank { "Not recorded yet." })
        if (progress.affectedUsers.isNotBlank()) appendLine("Affected groups: ${progress.affectedUsers.trim()}")
        if (progress.selectedMeasureId.isNotBlank()) appendLine("Primary measure: ${progress.selectedMeasureId}")
        appendLine()

        appendLine("2. DISCOVERED EVIDENCE (SOURCES)")
        val facts = progress.notesAndEvidence.filter { it.entryType == EvidenceEntryType.FACT }
        if (facts.isEmpty()) {
            appendLine("No sourced facts saved yet.")
        } else {
            facts.forEach { f ->
                appendLine("- [${f.evidenceId ?: "Note"}] ${f.text} (Source: ${f.source})")
            }
        }
        appendLine()

        appendLine("3. PROCESS CHANGES")
        appendLine("Model chosen: ${progress.selectedProcessModel.ifBlank { "Not selected" }}")
        appendLine("As-Is steps preserved: ${progress.asIsSteps.size} (v${progress.asIsVersion})")
        appendLine("To-Be steps designed: ${progress.toBeSteps.size} (v${progress.toBeVersion})")
        if (progress.bookingTraceInspected) {
            appendLine("Observed trace (E09): 18 min supplier waiting vs 5 min staff work (single example, not an average).")
        }
        appendLine()

        appendLine("4. REQUIREMENTS & SCOPE TRADE-OFFS")
        appendLine("Traceability links: ${progress.traceabilityLinks.size}")
        appendLine("Selected sprint scope: ${progress.selectedSprintRequirementIds.sorted().joinToString(", ").ifBlank { "None" }}")
        appendLine("Approved scope version: ${if (progress.approvedScopeVersion > 0) "v${progress.approvedScopeVersion}" else "Not approved yet"}")
        appendLine("Delivery approach: ${progress.deliveryApproach}")
        if (progress.capacityJustification.isNotBlank()) {
            appendLine("Trade-off rationale: ${progress.capacityJustification.trim()}")
        }
        appendLine()

        appendLine("5. CHANGE REQUEST CR1 (BA RECOMMENDATION vs SIMULATED DECISION)")
        if (progress.cr1DecisionHistory.isEmpty()) {
            appendLine("CR1 not yet resolved.")
        } else {
            val latest = progress.cr1DecisionHistory.first()
            appendLine("Original proposal: ${latest.originalProposal}")
            appendLine("BA recommendation: ${latest.learnerRecommendation.replace('_', ' ')}")
            appendLine("BA reasoning: ${latest.learnerReasoning}")
            if (latest.revisedProposal.isNotBlank()) appendLine("Revised proposal: ${latest.revisedProposal}")
            appendLine("Simulated Sponsor decision: ${latest.sponsorDecision.replace('_', ' ')}")
        }
        appendLine()

        appendLine("6. UAT FINDINGS, T3 RETEST & ACCEPTANCE")
        val reviewedCount = progress.uatAttempts.values.count { it.feedbackRevealed }
        appendLine("Scenarios reviewed: $reviewedCount / ${pkg.tests.size}")
        val t3 = progress.uatAttempts["T3"]
        if (t3?.originalFailurePreserved == true) {
            appendLine("T3 first run (preserved): FAIL — ${t3.actual}")
            if (t3.defectReport.isNotBlank()) appendLine("T3 defect report: ${t3.defectReport}")
            if (t3.retestVerified) appendLine("T3 separate retest: PASS — ${t3.retestActual ?: "No funds captured."}")
        }
        appendLine("BA acceptance recommendation: ${progress.baAcceptanceRecommendation.replace('_', ' ')}")
        appendLine("Simulated business decision (${pkg.delivery.businessAcceptanceOwner}): ${if (progress.businessAcceptanceSigned) "ACCEPTED" else "PENDING / NOT ACCEPTED"}")
        appendLine()

        appendLine("7. PILOT RESULTS & NEXT ACTION")
        if (progress.businessAcceptanceSigned && progress.pilotComparisonRevealed) {
            appendLine("Outcome: ${GuidedTravelPhase4Engine.PILOT_HEADLINE}")
            appendLine("- M1 Payment-page abandonment: 27% -> 19% (still 4 pp above <=15% ceiling)")
            appendLine("- M2 Staff handling time: 240 -> 96 min/working day (meets <=120 ceiling)")
            appendLine("- M3 Duplicate confirmed allocations: 0 observed (meets 0 target)")
            appendLine("Caution: ${debrief.causationCaution}")
        } else {
            appendLine("Pilot results (E10) hidden until business acceptance and calculation review.")
        }
        appendLine("Follow-up next action: ${debrief.followUpSummary}")
        appendLine()

        appendLine("8. RUBRIC EVIDENCE (${debrief.assessedCount}/${debrief.totalChecks} CHECKS ASSESSED)")
        appendLine(debrief.strengthHeadline)
        appendLine(debrief.gapHeadline)
        debrief.checks.forEach { chk ->
            appendLine("- ${chk.checkId} (${chk.pillarName}): ${chk.score.label} [${chk.independenceStatus.label}]")
        }

        if (includePrivateNotes) {
            appendLine()
            appendLine("[Optional Private Notes Included]")
            progress.notesAndEvidence.filter { it.entryType != EvidenceEntryType.FACT }.forEach { n ->
                appendLine("- [${n.entryType.label}] ${n.text}")
            }
        }
        if (includeRawTranscripts) {
            appendLine()
            appendLine("[Optional Raw Transcripts Included]")
            progress.chatMessagesByStakeholder.forEach { (sid, msgs) ->
                msgs.forEach { m -> appendLine("$sid (${if (m.fromLearner) "BA" else "Stakeholder"}): ${m.text}") }
            }
        }
        appendLine()
        appendLine("Note: Account email/UID, private notes, raw transcripts, and hidden case facts are excluded by default.")
    }

    fun evaluateTransferAttempt(
        choice: TravelTransferActionChoice,
        reasoning: String,
        hintsShown: Boolean
    ): Pair<Boolean, String> {
        if (choice == TravelTransferActionChoice.UNDECIDED || reasoning.trim().length < 8) {
            return false to "Choose a decision and write your reasoning using conflicting evidence C01–C03 first."
        }
        return if (choice.isSafeAndEvidenced) {
            val status = if (hintsShown) "Sound decision (completed with hints)." else "Sound independent decision with evidence!"
            true to "$status You protected patient privacy (C02) while addressing missed slots (C01/C03) without assuming SMS details were the sole cause."
        } else {
            false to "Re-check C02 and C03: sending sensitive clinic details risks privacy breaches, and 18 missed slots followed wrong numbers rather than missing details."
        }
    }

    fun buildTransferComparison(
        debrief: TravelSkillDebrief,
        progress: TravelCaseUserProgress
    ): TravelTransferComparison {
        val earlierTarget = debrief.checks.firstOrNull { it.pillarId == debrief.recommendedPillarId }
        val earlierAssisted = earlierTarget != null &&
            earlierTarget.isAssessed &&
            (earlierTarget.independenceStatus == TravelIndependenceStatus.ASSISTED_WITH_EXAMPLE || earlierTarget.score == TravelRubricScore.ONE)
        val transferDone = progress.transferCompleted && !progress.transferHintsShown && progress.transferResultSafe

        return if (earlierAssisted && transferDone) {
            TravelTransferComparison(
                canCompare = true,
                summary = "Evidence shows transfer: an earlier assisted Travel Booking check was followed by an independent, safe decision in a different industry.",
                earlierAttemptLabel = "Travel Booking (${earlierTarget.checkId}): ${earlierTarget.score.label}",
                transferAttemptLabel = "Meadowbrook Clinic: Independent safe decision without hints"
            )
        } else {
            TravelTransferComparison(
                canCompare = false,
                summary = "Comparison appears only when both an earlier assisted check and a completed independent transfer attempt have recorded evidence.",
                earlierAttemptLabel = earlierTarget?.let { "Travel Booking (${it.checkId}): ${it.score.label}" } ?: "No earlier evidence recorded",
                transferAttemptLabel = if (progress.transferCompleted) {
                    if (progress.transferHintsShown) "Transfer completed with hints (not independent)" else "Transfer attempted — review C02/C03"
                } else "Transfer diagnostic not completed yet"
            )
        }
    }
}
