package com.example.viewmodel

import com.example.data.local.GuidedTravelCaseStorage
import com.example.data.model.EvidenceEntryType
import com.example.data.model.EvidenceNoteEntry
import com.example.data.model.GuidedTravelDialogueEngine
import com.example.data.model.PowerInterestQuadrant
import com.example.data.model.TravelCaseLoadResult
import com.example.data.model.TravelCasePackage
import com.example.data.model.TravelCaseUserProgress
import com.example.data.model.TravelInterviewMessage
import com.example.data.model.TravelMilestoneEvent
import com.example.data.model.TravelNextTask
import com.example.data.model.DeliveryApproachChoice
import com.example.data.model.GuidedTravelStage3Engine
import com.example.data.model.GuidedTravelStage4Engine
import com.example.data.model.KanoCategory
import com.example.data.model.MoscowPriority
import com.example.data.model.PaymentCaptureRule
import com.example.data.model.RequirementModelType
import com.example.data.model.SupplierLockAssumption
import com.example.data.model.TraceInterpretationChoice
import com.example.data.model.TraceSampleChoice
import com.example.data.model.TravelDecisionRevision
import com.example.data.model.TravelEditableProcessStep
import com.example.data.model.TravelStatementAttempt
import com.example.data.model.TravelTraceabilityLink
import com.example.data.model.ValueEffortQuadrant
import com.example.data.model.TravelStageCheckResult
import com.example.data.model.GuidedTravelPhase4Engine
import com.example.data.model.TravelChangeRecommendation
import com.example.data.model.TravelChangeRecord
import com.example.data.model.TravelKanbanColumn
import com.example.data.model.TravelScopeSnapshot
import com.example.data.model.TravelSponsorDecision
import com.example.data.model.TravelUatDecision
import com.example.data.model.GuidedTravelPhase5Engine
import com.example.data.model.TravelBaAcceptanceRecommendation
import com.example.data.model.TravelSelfReviewChoice
import com.example.data.model.TravelTransferActionChoice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class GuidedTravelUiState(
    val isLoaded: Boolean = false,
    val userKey: String = "guest",
    val travelCase: TravelCasePackage? = null,
    val loadErrors: List<String> = emptyList(),
    val progress: TravelCaseUserProgress = TravelCaseUserProgress(),
    val nextTask: TravelNextTask? = null,
    val lastStage1Check: TravelStageCheckResult? = null,
    val lastStage2Check: TravelStageCheckResult? = null,
    val lastStage3Check: TravelStageCheckResult? = null,
    val lastStage4Check: TravelStageCheckResult? = null,
    val milestoneEvent: TravelMilestoneEvent? = null,
    val feedbackMessage: String? = null
) {
    val hasValidCase: Boolean get() = travelCase != null && loadErrors.isEmpty()
    val stage1To4Xp: Int get() = GuidedTravelPhase4Engine.stage1To4XpEarned(progress.awardedMilestoneIds)
    val phase4Xp: Int get() = GuidedTravelPhase4Engine.phase4XpEarned(progress.awardedMilestoneIds)
}

/**
 * Self-contained controller for the offline Guided Travel Case (Phase 2: Discovery & Interviews).
 * Guarantees:
 * - Zero AI / network calls.
 * - Zero writes to Firestore or the 12-field ProjectAnalysisWorkspace.
 * - Strict user isolation via `userKey` ("guest" vs signed-in Google UID).
 * - Idempotent milestone XP awarding via `awardedMilestoneIds`.
 */
class GuidedTravelCaseController(
    private val storage: GuidedTravelCaseStorage,
    private val caseLoader: () -> TravelCaseLoadResult,
    initialUserKey: String,
    private val onAwardXp: (Int) -> Unit = {}
) {
    private val _state = MutableStateFlow(GuidedTravelUiState(userKey = normalizeUserKey(initialUserKey)))
    val state: StateFlow<GuidedTravelUiState> = _state.asStateFlow()

    init {
        load(initialUserKey)
    }

    private fun normalizeUserKey(raw: String): String {
        val cleaned = raw.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        return if (cleaned.isBlank()) "guest" else cleaned.take(64)
    }

    fun load(userKey: String) {
        val normalized = normalizeUserKey(userKey)
        when (val result = caseLoader()) {
            is TravelCaseLoadResult.Valid -> {
                val pkg = result.travelCase
                val progress = storage.load(normalized, pkg.id)
                _state.value = GuidedTravelUiState(
                    isLoaded = true,
                    userKey = normalized,
                    travelCase = pkg,
                    loadErrors = emptyList(),
                    progress = progress,
                    nextTask = GuidedTravelDialogueEngine.resolveNextTask(pkg, progress)
                )
            }
            is TravelCaseLoadResult.Invalid -> {
                _state.value = GuidedTravelUiState(
                    isLoaded = true,
                    userKey = normalized,
                    travelCase = null,
                    loadErrors = result.errors,
                    progress = TravelCaseUserProgress(userKey = normalized)
                )
            }
        }
    }

    fun switchUser(userKey: String) {
        load(userKey)
    }

    private fun mutateProgress(
        markIndependenceRecorded: Boolean = true,
        transform: (TravelCaseUserProgress) -> TravelCaseUserProgress
    ) {
        val current = _state.value
        val pkg = current.travelCase ?: return
        val updated = transform(current.progress).copy(
            userKey = current.userKey,
            caseId = pkg.id,
            recordHasIndependenceMetadata = if (markIndependenceRecorded) {
                true
            } else {
                current.progress.recordHasIndependenceMetadata
            }
        )
        storage.save(updated)
        _state.update {
            it.copy(
                progress = updated,
                nextTask = GuidedTravelDialogueEngine.resolveNextTask(pkg, updated)
            )
        }
    }

    fun setActiveStage(stage: Int) {
        val current = _state.value
        val pkg = current.travelCase ?: return
        val safeStage = stage.coerceIn(1, 10)
        if (safeStage >= 2 && !current.progress.stage1Verified) {
            _state.update {
                it.copy(feedbackMessage = "Complete and verify Stage 1 (Discovery) before starting Stage 2 interviews.")
            }
            return
        }
        if (safeStage >= 3 && !current.progress.stage2Verified) {
            _state.update {
                it.copy(feedbackMessage = "Complete and verify Stage 2 (Interviews) before starting Stage 3 process modelling.")
            }
            return
        }
        if (safeStage >= 4 && !current.progress.stage3Verified) {
            _state.update {
                it.copy(feedbackMessage = "Complete and verify Stage 3 (Process Model) before starting Stage 4 requirements.")
            }
            return
        }
        if (safeStage >= 5 && !current.progress.stage4Verified) {
            _state.update {
                it.copy(feedbackMessage = "Complete and verify Stage 4 (Requirements) to open the review screen.")
            }
            return
        }
        if (safeStage >= 6 && (!current.progress.scopeApproved || !current.progress.sprintStarted)) {
            _state.update {
                it.copy(feedbackMessage = "Complete simulated Sponsor, Finance & Operations approval on the Review screen before starting delivery.")
            }
            return
        }
        if (safeStage >= 7 && current.progress.cr1Triggered && !current.progress.cr1Resolved) {
            _state.update {
                it.copy(feedbackMessage = "Assess CR1 and record Sponsor decision before starting UAT acceptance.")
            }
            return
        }
        if (safeStage == 8 && !current.progress.businessAcceptanceSigned) {
            _state.update {
                it.copy(feedbackMessage = "Pilot report E10 stays locked until all UAT checks (including T3 retest) pass and the Travel Operations Lead signs acceptance.")
            }
            return
        }
        mutateProgress(markIndependenceRecorded = false) { p ->
            val seededAsIs = if (safeStage == 3 && p.asIsSteps.isEmpty()) {
                GuidedTravelStage3Engine.scrambledAsIsSteps(pkg)
            } else {
                p.asIsSteps
            }
            val seededUat = if (safeStage == 7 && p.uatAttempts.isEmpty()) {
                GuidedTravelPhase4Engine.initialUatAttempts(pkg)
            } else {
                p.uatAttempts
            }
            p.copy(
                activeStage = safeStage,
                asIsSteps = seededAsIs,
                uatAttempts = seededUat,
                debriefVisited = p.debriefVisited || safeStage == 9
            )
        }
    }

    /**
     * Quick jump from Stage 3 back to a stakeholder interview without losing any Stage 3 draft.
     */
    fun openInterviewForMissingEvidence(stakeholderId: String) {
        mutateProgress { it.copy(activeStage = 2, selectedStakeholderId = stakeholderId) }
    }

    // --- Stage 1 Draft Updates ---
    fun updateProblemStatement(text: String) = mutateProgress { it.copy(problemStatement = text) }
    fun updateAffectedUsers(text: String) = mutateProgress { it.copy(affectedUsers = text) }
    fun selectMeasure(measureId: String) = mutateProgress { it.copy(selectedMeasureId = measureId) }
    fun updateProposedCause(text: String) = mutateProgress { it.copy(proposedCause = text) }
    fun updateInterviewPlan(text: String) = mutateProgress { it.copy(interviewPlan = text) }
    fun setRootCauseMode(mode: String) = mutateProgress { it.copy(rootCauseMode = mode) }
    fun updateRootCauseEntry(key: String, text: String) = mutateProgress {
        it.copy(rootCauseEntries = it.rootCauseEntries + (key to text))
    }
    fun assignPestleCategory(itemId: String, category: String) = mutateProgress {
        it.copy(pestleAssignments = it.pestleAssignments + (itemId to category))
    }
    fun updateSupportingEvidenceIdea(text: String) = mutateProgress { it.copy(supportingEvidenceIdea = text) }
    fun updateChallengingEvidenceIdea(text: String) = mutateProgress { it.copy(challengingEvidenceIdea = text) }
    fun markStage1Assisted() = mutateProgress { it.copy(stage1Assisted = true) }

    fun verifyStage1Discovery() {
        val current = _state.value
        val pkg = current.travelCase ?: return
        val check = GuidedTravelDialogueEngine.validateStage1Discovery(pkg, current.progress)
        if (!check.isValid) {
            _state.update {
                it.copy(
                    lastStage1Check = check,
                    feedbackMessage = check.guidingQuestion
                )
            }
            return
        }

        val wasAlreadyVerified = current.progress.stage1Verified
        val milestoneId = GuidedTravelDialogueEngine.MILESTONE_STAGE1_DISCOVERY
        val shouldAwardXp = milestoneId !in current.progress.awardedMilestoneIds
        val xpToAward = if (shouldAwardXp) GuidedTravelDialogueEngine.STAGE1_XP else 0

        mutateProgress {
            it.copy(
                stage1Verified = true,
                activeStage = 2,
                awardedMilestoneIds = if (shouldAwardXp) it.awardedMilestoneIds + milestoneId else it.awardedMilestoneIds
            )
        }
        if (xpToAward > 0) onAwardXp(xpToAward)

        _state.update {
            it.copy(
                lastStage1Check = check,
                milestoneEvent = if (!wasAlreadyVerified) {
                    TravelMilestoneEvent(
                        eventId = UUID.randomUUID().toString(),
                        milestoneId = milestoneId,
                        title = "Discovery Framing Verified",
                        skillPractised = "Problem framing, hypothesis testing & PESTLE",
                        nextTaskLabel = "Interview all 4 stakeholders at ${pkg.company.name}",
                        xpAwarded = xpToAward,
                        wasAssisted = current.progress.stage1Assisted
                    )
                } else {
                    null
                },
                feedbackMessage = null
            )
        }
    }

    // --- Stage 2 Interviews & Power/Interest Grid ---
    fun selectStakeholder(stakeholderId: String) = mutateProgress {
        it.copy(selectedStakeholderId = stakeholderId)
    }

    fun askStakeholderQuestion(stakeholderId: String, rawQuestion: String) {
        val current = _state.value
        val pkg = current.travelCase ?: return
        val stakeholder = pkg.stakeholders.firstOrNull { it.id == stakeholderId } ?: return
        val cleanQuestion = rawQuestion.trim()
        if (cleanQuestion.isEmpty()) return

        val reply = GuidedTravelDialogueEngine.respondToQuestion(
            pkg = pkg,
            stakeholder = stakeholder,
            rawQuestion = cleanQuestion,
            alreadyUnlockedDialogueIds = current.progress.unlockedDialogueIds.toSet()
        )
        val now = System.currentTimeMillis()
        val userMsg = TravelInterviewMessage(
            id = "q_${UUID.randomUUID()}",
            stakeholderId = stakeholder.id,
            fromLearner = true,
            text = cleanQuestion,
            questionStyle = reply.questionStyle,
            timestampMillis = now
        )
        val replyMsg = TravelInterviewMessage(
            id = "a_${UUID.randomUUID()}",
            stakeholderId = stakeholder.id,
            fromLearner = false,
            text = reply.replyText,
            questionStyle = reply.questionStyle,
            coachingNote = reply.coachingNote,
            evidenceId = reply.unlockedEvidence?.id,
            evidenceSource = reply.unlockedEvidence?.source,
            questionTrigger = cleanQuestion,
            timestampMillis = now + 1L
        )

        mutateProgress { p ->
            val existing = p.chatMessagesByStakeholder[stakeholder.id].orEmpty()
            val updatedUnlockedDialogue = if (reply.unlockedDialogueId != null) {
                (p.unlockedDialogueIds + reply.unlockedDialogueId).distinct()
            } else {
                p.unlockedDialogueIds
            }
            val updatedUnlockedEvidence = if (reply.unlockedEvidence != null) {
                (p.unlockedEvidenceIds + reply.unlockedEvidence.id).distinct()
            } else {
                p.unlockedEvidenceIds
            }
            val updatedConfirmed = if (reply.isConfirmation) {
                (p.confirmedStakeholderIds + stakeholder.id).distinct()
            } else {
                p.confirmedStakeholderIds
            }
            p.copy(
                chatMessagesByStakeholder = p.chatMessagesByStakeholder + (stakeholder.id to (existing + userMsg + replyMsg)),
                unlockedDialogueIds = updatedUnlockedDialogue,
                unlockedEvidenceIds = updatedUnlockedEvidence,
                confirmedStakeholderIds = updatedConfirmed
            )
        }
    }

    fun updateStakeholderSummary(stakeholderId: String, summary: String) = mutateProgress {
        it.copy(stakeholderSummaries = it.stakeholderSummaries + (stakeholderId to summary))
    }

    fun placeStakeholderOnGrid(stakeholderId: String, quadrant: PowerInterestQuadrant) = mutateProgress {
        it.copy(powerInterestPlacements = it.powerInterestPlacements + (stakeholderId to quadrant.name))
    }

    fun markStage2Assisted() = mutateProgress { it.copy(stage2Assisted = true) }

    // --- Evidence & Notes Drawer ---
    fun addEvidenceNote(
        entryType: EvidenceEntryType,
        text: String,
        source: String,
        questionAsked: String = "",
        evidenceId: String? = null
    ) {
        val pkg = _state.value.travelCase ?: return
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return
        val cleanSource = source.trim().ifBlank { "Learner note" }
        mutateProgress { p ->
            // Avoid duplicating identical saved evidence facts
            val alreadySaved = evidenceId != null && p.notesAndEvidence.any {
                it.evidenceId == evidenceId && it.entryType == entryType
            }
            if (alreadySaved) return@mutateProgress p
            val entry = EvidenceNoteEntry(
                id = "ev_${UUID.randomUUID()}",
                projectId = pkg.id,
                entryType = entryType,
                text = cleanText,
                source = cleanSource,
                questionAsked = questionAsked.trim(),
                evidenceId = evidenceId,
                createdAtMillis = System.currentTimeMillis()
            )
            p.copy(notesAndEvidence = listOf(entry) + p.notesAndEvidence)
        }
    }

    fun deleteEvidenceNote(entryId: String) = mutateProgress { p ->
        p.copy(notesAndEvidence = p.notesAndEvidence.filterNot { it.id == entryId })
    }

    fun verifyStage2Interviews() {
        val current = _state.value
        val pkg = current.travelCase ?: return
        val check = GuidedTravelDialogueEngine.validateStage2Interviews(pkg, current.progress)
        if (!check.isValid) {
            _state.update {
                it.copy(
                    lastStage2Check = check,
                    feedbackMessage = check.guidingQuestion
                )
            }
            return
        }

        val wasAlreadyVerified = current.progress.stage2Verified
        val milestoneId = GuidedTravelDialogueEngine.MILESTONE_STAGE2_INTERVIEWS
        val shouldAwardXp = milestoneId !in current.progress.awardedMilestoneIds
        val xpToAward = if (shouldAwardXp) GuidedTravelDialogueEngine.STAGE2_XP else 0

        mutateProgress {
            it.copy(
                stage2Verified = true,
                awardedMilestoneIds = if (shouldAwardXp) it.awardedMilestoneIds + milestoneId else it.awardedMilestoneIds
            )
        }
        if (xpToAward > 0) onAwardXp(xpToAward)

        _state.update {
            it.copy(
                lastStage2Check = check,
                milestoneEvent = if (!wasAlreadyVerified) {
                    TravelMilestoneEvent(
                        eventId = UUID.randomUUID().toString(),
                        milestoneId = milestoneId,
                        title = "Stakeholder Interviews Verified",
                        skillPractised = "Elicitation, evidence tracing & Power/Interest Grid",
                        nextTaskLabel = "Model the booking process in Stage 3",
                        xpAwarded = xpToAward,
                        wasAssisted = current.progress.stage2Assisted
                    )
                } else {
                    null
                },
                feedbackMessage = null
            )
        }
    }

    // --- Helper: Record upstream decision change & flag only affected downstream work ---
    private fun recordRevision(
        progress: TravelCaseUserProgress,
        area: String,
        previousValue: String,
        newValue: String
    ): TravelCaseUserProgress {
        if (previousValue.isBlank() || previousValue == newValue) return progress
        val affected = GuidedTravelStage4Engine.affectedItemsForDecisionChange(area)
        val entry = TravelDecisionRevision(
            id = "rev_${UUID.randomUUID()}",
            area = area,
            previousValue = previousValue,
            newValue = newValue,
            affectedItems = affected,
            timestampMillis = System.currentTimeMillis()
        )
        return progress.copy(
            decisionHistory = listOf(entry) + progress.decisionHistory.take(19),
            affectedReviewFlags = (progress.affectedReviewFlags + affected).distinct()
        )
    }

    fun clearReviewFlag(flag: String) = mutateProgress { p ->
        p.copy(affectedReviewFlags = p.affectedReviewFlags.filterNot { it == flag })
    }

    // --- Stage 3: Process Modelling ---
    fun updateProcessInvestigationPlan(text: String) = mutateProgress { it.copy(processInvestigationPlan = text) }

    fun selectProcessModel(modelName: String) = mutateProgress { it.copy(selectedProcessModel = modelName) }

    fun updateProcessModelJustification(text: String) = mutateProgress { it.copy(processModelJustification = text) }

    fun ensureAsIsStepsSeeded() {
        val pkg = _state.value.travelCase ?: return
        if (_state.value.progress.asIsSteps.isEmpty()) {
            mutateProgress { it.copy(asIsSteps = GuidedTravelStage3Engine.scrambledAsIsSteps(pkg)) }
        }
    }

    fun moveAsIsStep(fromIndex: Int, toIndex: Int) = mutateProgress { p ->
        val list = p.asIsSteps.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return@mutateProgress p
        val moved = list.removeAt(fromIndex)
        list.add(toIndex, moved)
        p.copy(asIsSteps = list, asIsVersion = p.asIsVersion + 1)
    }

    fun updateAsIsStepOwner(stepId: String, owner: String) = mutateProgress { p ->
        p.copy(asIsSteps = p.asIsSteps.map { if (it.id == stepId) it.copy(owner = owner) else it })
    }

    fun toggleAsIsStepDelay(stepId: String) = mutateProgress { p ->
        p.copy(asIsSteps = p.asIsSteps.map { if (it.id == stepId) it.copy(isDelay = !it.isDelay) else it })
    }

    fun toggleAsIsStepDuplicate(stepId: String) = mutateProgress { p ->
        p.copy(asIsSteps = p.asIsSteps.map { if (it.id == stepId) it.copy(isDuplicateEntry = !it.isDuplicateEntry) else it })
    }

    fun updateAsIsStepMissingPath(stepId: String, note: String) = mutateProgress { p ->
        p.copy(asIsSteps = p.asIsSteps.map { if (it.id == stepId) it.copy(missingPathNote = note) else it })
    }

    fun inspectBookingTrace() = mutateProgress { it.copy(bookingTraceInspected = true) }

    fun selectWaitingVsWorkAnswer(choice: TraceInterpretationChoice) = mutateProgress {
        it.copy(waitingVsWorkAnswer = choice.name)
    }

    fun selectTraceSampleAnswer(choice: TraceSampleChoice) = mutateProgress {
        it.copy(traceIsAverageAnswer = choice.name)
    }

    fun copyAsIsToToBe() = mutateProgress { p ->
        if (p.asIsSteps.isEmpty()) return@mutateProgress p
        p.copy(
            toBeSteps = p.asIsSteps.map { it.copy() },
            toBeCopiedFromAsIs = true,
            toBeVersion = if (p.toBeCopiedFromAsIs) p.toBeVersion + 1 else 1
        )
    }

    fun moveToBeStep(fromIndex: Int, toIndex: Int) = mutateProgress { p ->
        val list = p.toBeSteps.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return@mutateProgress p
        val moved = list.removeAt(fromIndex)
        list.add(toIndex, moved)
        p.copy(toBeSteps = list, toBeVersion = p.toBeVersion + 1)
    }

    fun updateToBeStepLabel(stepId: String, label: String) = mutateProgress { p ->
        p.copy(
            toBeSteps = p.toBeSteps.map { if (it.id == stepId) it.copy(label = label) else it },
            toBeVersion = p.toBeVersion + 1
        )
    }

    fun addCustomToBeStep(label: String, owner: String) = mutateProgress { p ->
        val clean = label.trim()
        if (clean.isEmpty()) return@mutateProgress p
        val step = TravelEditableProcessStep(
            id = "TB_${UUID.randomUUID().toString().take(6)}",
            label = clean,
            owner = owner.ifBlank { "Booking system" },
            isCustom = true
        )
        p.copy(toBeSteps = p.toBeSteps + step, toBeVersion = p.toBeVersion + 1)
    }

    fun setHandlesSupplierDelay(handled: Boolean) = mutateProgress { it.copy(handlesSupplierDelay = handled) }
    fun setHandlesMissingAllocation(handled: Boolean) = mutateProgress { it.copy(handlesMissingAllocation = handled) }
    fun setHandlesPaymentFailure(handled: Boolean) = mutateProgress { it.copy(handlesPaymentFailure = handled) }

    fun setPaymentCaptureRule(rule: PaymentCaptureRule) = mutateProgress { p ->
        val updated = p.copy(paymentCaptureRule = rule.name, toBeVersion = p.toBeVersion + 1)
        if (p.paymentCaptureRule != PaymentCaptureRule.UNDECIDED.name) {
            recordRevision(updated, "Payment capture rule", p.paymentCaptureRule, rule.name)
        } else updated
    }

    fun setSupplierLockAssumption(assumption: SupplierLockAssumption) = mutateProgress { p ->
        val updated = p.copy(supplierLockAssumption = assumption.name, toBeVersion = p.toBeVersion + 1)
        if (p.supplierLockAssumption != SupplierLockAssumption.UNDECIDED.name) {
            recordRevision(updated, "Supplier locking assumption", p.supplierLockAssumption, assumption.name)
        } else updated
    }

    fun updateProcessRevisionNotes(text: String) = mutateProgress { it.copy(processRevisionNotes = text) }

    fun selectBusinessOption(optionId: String) = mutateProgress { it.copy(selectedBusinessOptionId = optionId) }
    fun updateProposedMinutesSaved(raw: String) = mutateProgress { it.copy(proposedMinutesSavedPerCheck = raw) }
    fun updateBusinessCaseAssumptions(text: String) = mutateProgress { it.copy(businessCaseAssumptions = text) }
    fun updateBusinessCaseCostAndRisk(text: String) = mutateProgress { it.copy(businessCaseCostAndRisk = text) }
    fun updateBusinessCaseTestPlan(text: String) = mutateProgress { it.copy(businessCaseTestPlan = text) }
    fun markStage3Assisted() = mutateProgress { it.copy(stage3Assisted = true) }

    fun verifyStage3Process() {
        val current = _state.value
        val pkg = current.travelCase ?: return
        val check = GuidedTravelStage3Engine.validateStage3Process(pkg, current.progress)
        if (!check.isValid) {
            _state.update {
                it.copy(lastStage3Check = check, feedbackMessage = check.guidingQuestion)
            }
            return
        }

        val wasAlreadyVerified = current.progress.stage3Verified
        val milestoneId = GuidedTravelStage3Engine.MILESTONE_STAGE3_PROCESS
        val shouldAwardXp = milestoneId !in current.progress.awardedMilestoneIds
        val xpToAward = if (shouldAwardXp) GuidedTravelStage3Engine.STAGE3_XP else 0

        mutateProgress {
            it.copy(
                stage3Verified = true,
                activeStage = 4,
                awardedMilestoneIds = if (shouldAwardXp) it.awardedMilestoneIds + milestoneId else it.awardedMilestoneIds
            )
        }
        if (xpToAward > 0) onAwardXp(xpToAward)

        _state.update {
            it.copy(
                lastStage3Check = check,
                milestoneEvent = if (!wasAlreadyVerified) {
                    TravelMilestoneEvent(
                        eventId = UUID.randomUUID().toString(),
                        milestoneId = milestoneId,
                        title = "Process Models Verified",
                        skillPractised = "As-Is / To-Be modelling, wait vs work analysis & E04/E05 checks",
                        nextTaskLabel = "Unlocks Stage 4: Turn evidence into measurable requirements",
                        xpAwarded = xpToAward,
                        wasAssisted = current.progress.stage3Assisted
                    )
                } else null,
                feedbackMessage = null
            )
        }
    }

    // --- Stage 4: Requirements, Traceability, Prioritisation & Delivery ---
    fun setCurrentStatementIndex(index: Int) = mutateProgress { p ->
        val maxIdx = (_state.value.travelCase?.requirementExercises?.size ?: 1).coerceAtLeast(1) - 1
        p.copy(currentStatementIndex = index.coerceIn(0, maxIdx))
    }

    fun updateStatementAttempt(index: Int, transform: (TravelStatementAttempt) -> TravelStatementAttempt) = mutateProgress { p ->
        val key = index.toString()
        val existing = p.statementAttempts[key] ?: TravelStatementAttempt(statementIndex = index)
        p.copy(statementAttempts = p.statementAttempts + (key to transform(existing)))
    }

    fun revealStatementWorkedExample(index: Int) = mutateProgress { p ->
        val key = index.toString()
        val existing = p.statementAttempts[key] ?: TravelStatementAttempt(statementIndex = index)
        p.copy(
            stage4Assisted = true,
            statementAttempts = p.statementAttempts + (key to existing.copy(workedExampleShown = true))
        )
    }

    fun selectRequirementModel(modelType: RequirementModelType) = mutateProgress {
        it.copy(selectedRequirementModel = modelType.name)
    }

    fun updateRequirementModelJustification(text: String) = mutateProgress { it.copy(requirementModelJustification = text) }

    fun updateBuiltRequirementModelText(text: String) = mutateProgress { it.copy(builtRequirementModelText = text) }

    fun addTraceabilityLink(
        businessNeedOrEvidenceId: String,
        requirementId: String,
        acceptanceCriterion: String,
        learnerTestCheck: String
    ) = mutateProgress { p ->
        val link = TravelTraceabilityLink(
            id = "tr_${UUID.randomUUID().toString().take(8)}",
            businessNeedOrEvidenceId = businessNeedOrEvidenceId.trim(),
            requirementId = requirementId.trim(),
            acceptanceCriterion = acceptanceCriterion.trim(),
            learnerTestCheck = learnerTestCheck.trim()
        )
        p.copy(traceabilityLinks = p.traceabilityLinks + link)
    }

    fun deleteTraceabilityLink(linkId: String) = mutateProgress { p ->
        p.copy(traceabilityLinks = p.traceabilityLinks.filterNot { it.id == linkId })
    }

    fun setMoscowChoice(reqId: String, priority: MoscowPriority) = mutateProgress { p ->
        p.copy(moscowChoices = p.moscowChoices + (reqId to priority.name))
    }

    fun setValueEffortChoice(reqId: String, quadrant: ValueEffortQuadrant) = mutateProgress { p ->
        p.copy(valueEffortChoices = p.valueEffortChoices + (reqId to quadrant.name))
    }

    fun setKanoChoice(reqId: String, category: KanoCategory) = mutateProgress { p ->
        p.copy(kanoChoices = p.kanoChoices + (reqId to category.name))
    }

    fun toggleSprintRequirement(reqId: String) = mutateProgress { p ->
        val updatedIds = if (reqId in p.selectedSprintRequirementIds) {
            p.selectedSprintRequirementIds - reqId
        } else {
            p.selectedSprintRequirementIds + reqId
        }
        val base = p.copy(selectedSprintRequirementIds = updatedIds)
        if (p.selectedSprintRequirementIds.isNotEmpty() && p.stage4Verified) {
            recordRevision(
                base,
                "Sprint scope",
                p.selectedSprintRequirementIds.joinToString(","),
                updatedIds.joinToString(",")
            )
        } else base
    }

    fun updateCapacityJustification(text: String) = mutateProgress { it.copy(capacityJustification = text) }

    fun setDeliveryApproach(approach: DeliveryApproachChoice) = mutateProgress { p ->
        val base = p.copy(deliveryApproach = approach.name)
        if (p.deliveryApproach != DeliveryApproachChoice.UNDECIDED.name) {
            recordRevision(base, "Delivery approach", p.deliveryApproach, approach.name)
        } else base
    }

    fun updateDeliveryApproachJustification(text: String) = mutateProgress { it.copy(deliveryApproachJustification = text) }

    fun markStage4Assisted() = mutateProgress { it.copy(stage4Assisted = true) }

    fun verifyStage4Requirements() {
        val current = _state.value
        val pkg = current.travelCase ?: return
        val check = GuidedTravelStage4Engine.validateStage4Requirements(pkg, current.progress)
        if (!check.isValid) {
            _state.update {
                it.copy(lastStage4Check = check, feedbackMessage = check.guidingQuestion)
            }
            return
        }

        val wasAlreadyVerified = current.progress.stage4Verified
        val milestoneId = GuidedTravelStage4Engine.MILESTONE_STAGE4_REQUIREMENTS
        val shouldAwardXp = milestoneId !in current.progress.awardedMilestoneIds
        val xpToAward = if (shouldAwardXp) GuidedTravelStage4Engine.STAGE4_XP else 0

        mutateProgress {
            it.copy(
                stage4Verified = true,
                activeStage = 5, // Open Phase 3 Review Screen (NO delivery started)
                awardedMilestoneIds = if (shouldAwardXp) it.awardedMilestoneIds + milestoneId else it.awardedMilestoneIds
            )
        }
        if (xpToAward > 0) onAwardXp(xpToAward)

        _state.update {
            it.copy(
                lastStage4Check = check,
                milestoneEvent = if (!wasAlreadyVerified) {
                    TravelMilestoneEvent(
                        eventId = UUID.randomUUID().toString(),
                        milestoneId = milestoneId,
                        title = "Requirements & Plan Verified",
                        skillPractised = "Requirements specification, traceability, capacity & adaptive governance",
                        nextTaskLabel = "Review your Phase 3 summary — delivery has not started",
                        xpAwarded = xpToAward,
                        wasAssisted = current.progress.stage4Assisted
                    )
                } else null,
                feedbackMessage = null
            )
        }
    }

    // --- Phase 4: Delivery Scope Approval, Kanban Reuse, CR1, UAT (T1–T7), E10 Pilot & Follow-Up ---

    fun setSponsorApprovalChecked(checked: Boolean) = mutateProgress { it.copy(sponsorApprovalChecked = checked) }
    fun setFinanceApprovalChecked(checked: Boolean) = mutateProgress { it.copy(financeApprovalChecked = checked) }
    fun setOpsApprovalChecked(checked: Boolean) = mutateProgress { it.copy(opsApprovalChecked = checked) }
    fun updateScopeApprovalNote(note: String) = mutateProgress { it.copy(scopeApprovalNote = note) }

    fun approveScopeAndStartDelivery() {
        val current = _state.value
        val pkg = current.travelCase ?: return
        val issues = GuidedTravelPhase4Engine.validateScopeApproval(pkg, current.progress)
        if (issues.isNotEmpty()) {
            _state.update { it.copy(feedbackMessage = issues.first()) }
            return
        }

        val p = current.progress
        val alreadyStarted = p.scopeApproved && p.sprintStarted
        val nextVersion = if (p.approvedScopeVersion == 0) 1 else p.approvedScopeVersion
        val capacity = GuidedTravelStage4Engine.calculateCapacity(pkg, p.selectedSprintRequirementIds)
        val snapshot = TravelScopeSnapshot(
            versionNumber = nextVersion,
            approvedRequirementIds = p.selectedSprintRequirementIds.sorted(),
            capacityPoints = capacity.selectedPoints,
            deliveryApproach = p.deliveryApproach,
            approvalNote = p.scopeApprovalNote.trim(),
            sponsorApproved = p.sponsorApprovalChecked,
            financeApproved = p.financeApprovalChecked,
            opsApproved = p.opsApprovalChecked,
            origin = "Initial Stage 4 Review Approval",
            approvedAtMillis = System.currentTimeMillis()
        )
        val cards = p.deliveryCards.ifEmpty {
            GuidedTravelPhase4Engine.buildInitialDeliveryCards(pkg, snapshot.approvedRequirementIds, nextVersion)
        }
        val uatMap = p.uatAttempts.ifEmpty {
            GuidedTravelPhase4Engine.initialUatAttempts(pkg)
        }
        // Trigger CR1 EXACTLY ONCE after scope approval & sprint start
        val triggerCr1Now = !p.cr1Triggered
        val adviceNeeded = GuidedTravelPhase4Engine.buildApproachSwitchAdvice(p) != null

        val milestoneId = GuidedTravelPhase4Engine.MILESTONE_P4_SCOPE_APPROVED
        val shouldAwardXp = milestoneId !in p.awardedMilestoneIds
        val xpToAward = if (shouldAwardXp) GuidedTravelPhase4Engine.XP_SCOPE_APPROVED else 0

        mutateProgress { existing ->
            val updatedHistory = if (existing.approvedScopeHistory.none { it.versionNumber == nextVersion }) {
                existing.approvedScopeHistory + snapshot
            } else {
                existing.approvedScopeHistory
            }
            existing.copy(
                scopeApproved = true,
                approvedScopeVersion = nextVersion,
                approvedScopeHistory = updatedHistory,
                sprintStarted = true,
                deliveryCards = cards,
                uatAttempts = uatMap,
                cr1Triggered = existing.cr1Triggered || triggerCr1Now,
                cr1AffectedReqIds = existing.cr1AffectedReqIds.ifEmpty {
                    pkg.change?.affected?.ifEmpty { listOf("R1", "R3", "R4") } ?: listOf("R1", "R3", "R4")
                },
                approachSwitchPrompted = existing.approachSwitchPrompted || adviceNeeded,
                activeStage = 6,
                lastNextTaskReason = if (triggerCr1Now) {
                    "Scope v$nextVersion approved and sprint started. Operations raised CR1 asking for immediate confirmation—review before advancing affected cards."
                } else {
                    existing.lastNextTaskReason
                },
                awardedMilestoneIds = if (shouldAwardXp) existing.awardedMilestoneIds + milestoneId else existing.awardedMilestoneIds
            )
        }
        if (xpToAward > 0) onAwardXp(xpToAward)

        _state.update {
            it.copy(
                milestoneEvent = if (!alreadyStarted) {
                    TravelMilestoneEvent(
                        eventId = UUID.randomUUID().toString(),
                        milestoneId = milestoneId,
                        title = "Scope v$nextVersion Approved · Sprint Started",
                        skillPractised = "Release governance, stakeholder sign-off & baseline versioning",
                        nextTaskLabel = "New change request CR1 arrived from Travel Operations Lead",
                        xpAwarded = xpToAward,
                        wasAssisted = false
                    )
                } else null,
                feedbackMessage = null
            )
        }
    }

    // --- Delivery Kanban (strictly separate from standard BAProject stories) ---
    fun updateDeliveryCardEvidenceNote(reqId: String, note: String) = mutateProgress { p ->
        p.copy(
            deliveryCards = p.deliveryCards.map { card ->
                if (card.requirementId == reqId) card.copy(evidenceNote = note) else card
            }
        )
    }

    fun moveDeliveryCard(reqId: String, targetColumn: TravelKanbanColumn) {
        val current = _state.value
        val card = current.progress.deliveryCards.firstOrNull { it.requirementId == reqId } ?: return
        val result = GuidedTravelPhase4Engine.validateKanbanMove(card, targetColumn, current.progress)
        if (!result.isAllowed) {
            _state.update { it.copy(feedbackMessage = result.message) }
            return
        }
        mutateProgress { p ->
            p.copy(
                deliveryCards = p.deliveryCards.map { c ->
                    if (c.requirementId == reqId) c.copy(column = targetColumn.name) else c
                }
            )
        }
        _state.update { it.copy(feedbackMessage = result.message) }
    }

    // --- CR1 Change Management ---
    fun setCr1InitialRecommendation(rec: TravelChangeRecommendation) = mutateProgress {
        it.copy(cr1InitialRecommendation = rec.name)
    }

    fun updateCr1InitialReasoning(text: String) = mutateProgress {
        it.copy(cr1InitialReasoning = text)
    }

    fun unlockCr1Options() {
        val p = _state.value.progress
        if (!GuidedTravelPhase4Engine.canUnlockCr1Options(p)) {
            _state.update {
                it.copy(feedbackMessage = "Write your initial recommendation and reasoning (at least 5 words) before viewing options.")
            }
            return
        }
        mutateProgress { it.copy(cr1OptionsUnlocked = true) }
    }

    fun markCr1EvidenceInspected(evidenceId: String) = mutateProgress { p ->
        if (evidenceId !in listOf("E04", "E05")) return@mutateProgress p
        p.copy(cr1InspectedEvidenceIds = (p.cr1InspectedEvidenceIds + evidenceId).distinct())
    }

    fun updateCr1R2DependencyNote(note: String) = mutateProgress { p ->
        val baseAffected = _state.value.travelCase?.change?.affected?.ifEmpty { listOf("R1", "R3", "R4") }
            ?: listOf("R1", "R3", "R4")
        val updatedAffected = if (note.trim().length >= 10) (baseAffected + "R2").distinct() else baseAffected
        p.copy(cr1R2DependencyNote = note, cr1AffectedReqIds = updatedAffected)
    }

    fun updateCr1TradeOffs(
        customers: String? = null,
        paymentRisk: String? = null,
        cost: String? = null,
        capacity: String? = null,
        testing: String? = null
    ) = mutateProgress { p ->
        p.copy(
            cr1TradeOffCustomers = customers ?: p.cr1TradeOffCustomers,
            cr1TradeOffPaymentRisk = paymentRisk ?: p.cr1TradeOffPaymentRisk,
            cr1TradeOffCost = cost ?: p.cr1TradeOffCost,
            cr1TradeOffCapacity = capacity ?: p.cr1TradeOffCapacity,
            cr1TradeOffTesting = testing ?: p.cr1TradeOffTesting
        )
    }

    fun updateCr1RevisedProposal(text: String) = mutateProgress { it.copy(cr1RevisedProposal = text) }

    fun submitCr1Decision() {
        val current = _state.value
        val pkg = current.travelCase ?: return
        val p = current.progress
        val issues = GuidedTravelPhase4Engine.validateCr1Submission(p)
        if (issues.isNotEmpty()) {
            _state.update { it.copy(feedbackMessage = issues.first()) }
            return
        }

        val rec = runCatching { TravelChangeRecommendation.valueOf(p.cr1InitialRecommendation) }
            .getOrDefault(TravelChangeRecommendation.UNDECIDED)
        val hasR2Dep = p.cr1R2DependencyNote.trim().length >= 10
        val outcome = GuidedTravelPhase4Engine.simulateCr1Governance(rec, hasR2Dep, pkg)

        if (outcome.sponsorDecision == TravelSponsorDecision.REJECTED_UNSAFE) {
            val blockedRecord = TravelChangeRecord(
                id = "CR1_${UUID.randomUUID().toString().take(6)}",
                originalProposal = pkg.change?.request.orEmpty(),
                learnerRecommendation = rec.name,
                learnerReasoning = p.cr1InitialReasoning.trim(),
                revisedProposal = p.cr1RevisedProposal.trim(),
                evidenceReviewed = p.cr1InspectedEvidenceIds,
                affectedRequirementIds = p.cr1AffectedReqIds.ifEmpty { listOf("R1", "R3", "R4") },
                r2DependencyNote = p.cr1R2DependencyNote.trim(),
                tradeOffCustomers = p.cr1TradeOffCustomers.trim(),
                tradeOffPaymentRisk = p.cr1TradeOffPaymentRisk.trim(),
                tradeOffCost = p.cr1TradeOffCost.trim(),
                tradeOffCapacity = p.cr1TradeOffCapacity.trim(),
                tradeOffTesting = p.cr1TradeOffTesting.trim(),
                deliveryEstimate = outcome.deliveryEstimate,
                financeReview = outcome.financeReview,
                sponsorDecision = outcome.sponsorDecision.name,
                sponsorDecisionNote = outcome.sponsorDecisionNote,
                appliedVersionNumber = null,
                timestampMillis = System.currentTimeMillis()
            )
            mutateProgress {
                it.copy(
                    cr1SponsorDecision = outcome.sponsorDecision.name,
                    cr1DecisionHistory = listOf(blockedRecord) + it.cr1DecisionHistory,
                    cr1Resolved = false,
                    lastNextTaskReason = "Sponsor refused unsafe instant confirmation/capture. Revise your CR1 recommendation to protect E04 and E05."
                )
            }
            _state.update { it.copy(feedbackMessage = outcome.sponsorDecisionNote) }
            return
        }

        val wasResolved = p.cr1Resolved
        val newVersion = if (outcome.createsNewVersion) p.approvedScopeVersion + 1 else p.approvedScopeVersion
        val record = TravelChangeRecord(
            id = "CR1_${UUID.randomUUID().toString().take(6)}",
            originalProposal = pkg.change?.request.orEmpty(),
            learnerRecommendation = rec.name,
            learnerReasoning = p.cr1InitialReasoning.trim(),
            revisedProposal = p.cr1RevisedProposal.trim(),
            evidenceReviewed = p.cr1InspectedEvidenceIds,
            affectedRequirementIds = if (outcome.createsNewVersion) outcome.reopenedRequirementIds else p.cr1AffectedReqIds.ifEmpty { listOf("R1", "R3", "R4") },
            r2DependencyNote = p.cr1R2DependencyNote.trim(),
            tradeOffCustomers = p.cr1TradeOffCustomers.trim(),
            tradeOffPaymentRisk = p.cr1TradeOffPaymentRisk.trim(),
            tradeOffCost = p.cr1TradeOffCost.trim(),
            tradeOffCapacity = p.cr1TradeOffCapacity.trim(),
            tradeOffTesting = p.cr1TradeOffTesting.trim(),
            deliveryEstimate = outcome.deliveryEstimate,
            financeReview = outcome.financeReview,
            sponsorDecision = outcome.sponsorDecision.name,
            sponsorDecisionNote = outcome.sponsorDecisionNote,
            appliedVersionNumber = if (outcome.createsNewVersion) newVersion else null,
            timestampMillis = System.currentTimeMillis()
        )

        val milestoneId = GuidedTravelPhase4Engine.MILESTONE_P4_CR1_RESOLVED
        val shouldAwardXp = milestoneId !in p.awardedMilestoneIds
        val xpToAward = if (shouldAwardXp) GuidedTravelPhase4Engine.XP_CR1_RESOLVED else 0

        mutateProgress { existing ->
            val updatedScopeHistory = if (outcome.createsNewVersion) {
                val baseSnap = existing.approvedScopeHistory.lastOrNull()
                val newSnap = TravelScopeSnapshot(
                    versionNumber = newVersion,
                    approvedRequirementIds = baseSnap?.approvedRequirementIds ?: existing.selectedSprintRequirementIds.sorted(),
                    capacityPoints = baseSnap?.capacityPoints ?: 8,
                    deliveryApproach = existing.deliveryApproach,
                    approvalNote = "CR1 safe revision: ${existing.cr1RevisedProposal.trim()}",
                    sponsorApproved = true,
                    financeApproved = true,
                    opsApproved = true,
                    origin = "CR1 Approved Revision",
                    approvedAtMillis = System.currentTimeMillis()
                )
                existing.approvedScopeHistory + newSnap
            } else {
                existing.approvedScopeHistory
            }

            // Selectively reopen ONLY affected cards & tests on APPROVED revision.
            // Rejected / deferred / escalated leaves approved scope & cards untouched.
            val updatedCards = if (outcome.createsNewVersion) {
                existing.deliveryCards.map { card ->
                    if (card.requirementId in outcome.reopenedRequirementIds) {
                        card.copy(
                            column = TravelKanbanColumn.IN_PROGRESS.name,
                            reopenedByChangeId = "CR1",
                            versionIntroduced = newVersion
                        )
                    } else {
                        card
                    }
                }
            } else {
                existing.deliveryCards
            }

            val updatedUat = if (outcome.createsNewVersion) {
                existing.uatAttempts.mapValues { (id, attempt) ->
                    if (id in outcome.reopenedTestIds) {
                        attempt.copy(
                            feedbackRevealed = false,
                            learnerDecision = TravelUatDecision.UNDECIDED.name,
                            discrepancyExplanation = "",
                            retestVerified = if (id == "T3") false else attempt.retestVerified
                        )
                    } else attempt
                }
            } else {
                existing.uatAttempts.ifEmpty { GuidedTravelPhase4Engine.initialUatAttempts(pkg) }
            }

            existing.copy(
                approvedScopeVersion = newVersion,
                approvedScopeHistory = updatedScopeHistory,
                deliveryCards = updatedCards,
                uatAttempts = updatedUat,
                cr1SponsorDecision = outcome.sponsorDecision.name,
                cr1DecisionHistory = listOf(record) + existing.cr1DecisionHistory,
                cr1Resolved = true,
                activeStage = 7,
                lastNextTaskReason = if (outcome.createsNewVersion) {
                    "CR1 safe revision approved as Scope v$newVersion. Only ${outcome.reopenedRequirementIds.joinToString(", ")} and linked tests were reopened; R2 stayed untouched."
                } else {
                    "CR1 resolved (${outcome.sponsorDecision.label}). Approved scope v${existing.approvedScopeVersion} remains unchanged; proceed to UAT T1–T7."
                },
                awardedMilestoneIds = if (shouldAwardXp) existing.awardedMilestoneIds + milestoneId else existing.awardedMilestoneIds
            )
        }
        if (xpToAward > 0) onAwardXp(xpToAward)

        _state.update {
            it.copy(
                milestoneEvent = if (!wasResolved) {
                    TravelMilestoneEvent(
                        eventId = UUID.randomUUID().toString(),
                        milestoneId = milestoneId,
                        title = "CR1 Governed · ${outcome.sponsorDecision.label}",
                        skillPractised = "Change impact analysis, trade-offs & payment-control governance",
                        nextTaskLabel = "Run User Acceptance Tests T1–T7 in Stage 6",
                        xpAwarded = xpToAward,
                        wasAssisted = false
                    )
                } else null,
                feedbackMessage = null
            )
        }
    }

    /** Explicit decision for switching or keeping delivery approach — NEVER automatic. */
    fun respondToApproachSwitchAdvice(switchToHybrid: Boolean) = mutateProgress { p ->
        val previous = p.deliveryApproach
        val next = if (switchToHybrid) DeliveryApproachChoice.HYBRID.name else previous
        val updated = p.copy(
            deliveryApproach = next,
            approachSwitchDecisionMade = true,
            lastNextTaskReason = if (switchToHybrid) {
                "Explicitly switched delivery approach to Hybrid to pair formal E04/E05 controls with iterative testing."
            } else {
                "Explicitly kept $previous delivery approach after reviewing governance advice."
            }
        )
        if (switchToHybrid && previous != next) {
            recordRevision(updated, "Delivery approach", previous, next)
        } else updated
    }

    // --- Stage 6 (activeStage = 7): UAT T1–T7, T3 Defect & Retest, Business Acceptance ---
    fun setUatDecision(testId: String, decision: TravelUatDecision) = mutateProgress { p ->
        val existing = p.uatAttempts[testId] ?: return@mutateProgress p
        p.copy(uatAttempts = p.uatAttempts + (testId to existing.copy(learnerDecision = decision.name)))
    }

    fun updateUatExplanation(testId: String, explanation: String) = mutateProgress { p ->
        val existing = p.uatAttempts[testId] ?: return@mutateProgress p
        p.copy(uatAttempts = p.uatAttempts + (testId to existing.copy(discrepancyExplanation = explanation)))
    }

    fun revealUatFeedback(testId: String) {
        val current = _state.value
        val pkg = current.travelCase ?: return
        val test = pkg.tests.firstOrNull { it.id == testId } ?: return
        val attempt = current.progress.uatAttempts[testId] ?: return
        val decision = runCatching { TravelUatDecision.valueOf(attempt.learnerDecision) }
            .getOrDefault(TravelUatDecision.UNDECIDED)
        if (decision == TravelUatDecision.UNDECIDED || attempt.discrepancyExplanation.trim().split(Regex("\\s+")).count { it.length >= 2 } < 3) {
            _state.update {
                it.copy(feedbackMessage = "Select Pass or Fail and explain the expected vs actual result before revealing feedback for $testId.")
            }
            return
        }
        val (_, note) = GuidedTravelPhase4Engine.evaluateUatFirstRun(test, decision, attempt.discrepancyExplanation)
        val isT3Fail = test.id == "T3" && test.firstRun.equals("fail", ignoreCase = true)
        mutateProgress { p ->
            val currentAttempt = p.uatAttempts[testId] ?: return@mutateProgress p
            p.copy(
                uatAttempts = p.uatAttempts + (testId to currentAttempt.copy(
                    learnerDecision = if (isT3Fail) TravelUatDecision.FAIL.name else decision.name,
                    feedbackRevealed = true,
                    feedbackNote = note,
                    originalFailurePreserved = isT3Fail || currentAttempt.originalFailurePreserved
                )),
                lastNextTaskReason = if (isT3Fail) {
                    "Blocking defect T3 confirmed: funds captured while guide was pending. Acceptance blocked pending defect report, fix & retest."
                } else p.lastNextTaskReason
            )
        }
    }

    fun updateT3DefectReport(text: String) = mutateProgress { p ->
        val existing = p.uatAttempts["T3"] ?: return@mutateProgress p
        p.copy(uatAttempts = p.uatAttempts + ("T3" to existing.copy(defectReport = text)))
    }

    fun updateT3CorrectionNote(text: String) = mutateProgress { p ->
        val existing = p.uatAttempts["T3"] ?: return@mutateProgress p
        p.copy(uatAttempts = p.uatAttempts + ("T3" to existing.copy(correctionNote = text)))
    }

    fun triggerT3Retest() {
        val pkg = _state.value.travelCase ?: return
        val test = pkg.tests.firstOrNull { it.id == "T3" } ?: return
        val attempt = _state.value.progress.uatAttempts["T3"] ?: return
        val issues = GuidedTravelPhase4Engine.canTriggerT3Retest(attempt)
        if (issues.isNotEmpty()) {
            _state.update { it.copy(feedbackMessage = issues.first()) }
            return
        }
        mutateProgress { p ->
            val existing = p.uatAttempts["T3"] ?: return@mutateProgress p
            p.copy(
                uatAttempts = p.uatAttempts + ("T3" to existing.copy(
                    retestTriggered = true,
                    retestActual = test.retest ?: "No funds captured.",
                    originalFailurePreserved = true
                ))
            )
        }
    }

    fun verifyT3RetestDecision(decision: TravelUatDecision) {
        val attempt = _state.value.progress.uatAttempts["T3"] ?: return
        if (!attempt.retestTriggered) {
            _state.update { it.copy(feedbackMessage = "Trigger the separate T3 retest first.") }
            return
        }
        if (decision != TravelUatDecision.PASS) {
            _state.update { it.copy(feedbackMessage = "Retest actual result is 'No funds captured.' Mark the retest Pass to verify the fix.") }
            return
        }
        mutateProgress { p ->
            val existing = p.uatAttempts["T3"] ?: return@mutateProgress p
            p.copy(
                uatAttempts = p.uatAttempts + ("T3" to existing.copy(
                    retestDecision = decision.name,
                    retestVerified = true,
                    originalFailurePreserved = true
                )),
                lastNextTaskReason = "T3 retest verified Pass while preserving the original failure record. Finish remaining checks and record acceptance."
            )
        }
    }

    fun updateBusinessAcceptanceNote(note: String) = mutateProgress { it.copy(businessAcceptanceNote = note) }

    fun signBusinessAcceptance() {
        val current = _state.value
        val pkg = current.travelCase ?: return
        val issues = GuidedTravelPhase4Engine.canSignBusinessAcceptance(pkg, current.progress)
        if (issues.isNotEmpty()) {
            _state.update { it.copy(feedbackMessage = issues.first()) }
            return
        }
        if (current.progress.businessAcceptanceNote.trim().split(Regex("\\s+")).count { it.length >= 2 } < 4) {
            _state.update { it.copy(feedbackMessage = "Record a brief business acceptance note from the Travel Operations Lead.") }
            return
        }

        val wasSigned = current.progress.businessAcceptanceSigned
        val milestoneId = GuidedTravelPhase4Engine.MILESTONE_P4_UAT_ACCEPTED
        val shouldAwardXp = milestoneId !in current.progress.awardedMilestoneIds
        val xpToAward = if (shouldAwardXp) GuidedTravelPhase4Engine.XP_UAT_ACCEPTED else 0

        mutateProgress { p ->
            p.copy(
                businessAcceptanceSigned = true,
                businessAcceptanceOwner = pkg.delivery.businessAcceptanceOwner,
                stage5DeliveryVerified = true,
                pilotUnlocked = true,
                activeStage = 8,
                lastNextTaskReason = "Business acceptance signed by ${pkg.delivery.businessAcceptanceOwner}. Pilot report E10 is now unlocked.",
                awardedMilestoneIds = if (shouldAwardXp) p.awardedMilestoneIds + milestoneId else p.awardedMilestoneIds
            )
        }
        if (xpToAward > 0) onAwardXp(xpToAward)

        _state.update {
            it.copy(
                milestoneEvent = if (!wasSigned) {
                    TravelMilestoneEvent(
                        eventId = UUID.randomUUID().toString(),
                        milestoneId = milestoneId,
                        title = "Delivery Accepted by Business Owner",
                        skillPractised = "UAT verification, defect governance & release acceptance",
                        nextTaskLabel = "Unlocks E10 Pilot Report — separate delivery from business value",
                        xpAwarded = xpToAward,
                        wasAssisted = false
                    )
                } else null,
                feedbackMessage = null
            )
        }
    }

    // --- Stage 7 (activeStage = 8): E10 Pilot Benefits & Same-Project Follow-Up ---
    fun updatePilotCalculation(
        m1Base: String? = null,
        m1Pilot: String? = null,
        m1Gap: String? = null,
        m2Base: String? = null,
        m2Pilot: String? = null,
        m3Pilot: String? = null,
        interpretation: String? = null
    ) = mutateProgress { p ->
        p.copy(
            learnerM1BaselinePct = m1Base ?: p.learnerM1BaselinePct,
            learnerM1PilotPct = m1Pilot ?: p.learnerM1PilotPct,
            learnerM1GapPoints = m1Gap ?: p.learnerM1GapPoints,
            learnerM2BaselineMins = m2Base ?: p.learnerM2BaselineMins,
            learnerM2PilotMins = m2Pilot ?: p.learnerM2PilotMins,
            learnerM3PilotCount = m3Pilot ?: p.learnerM3PilotCount,
            learnerPilotInterpretation = interpretation ?: p.learnerPilotInterpretation
        )
    }

    fun revealPilotComparison() {
        val current = _state.value
        if (!current.progress.businessAcceptanceSigned) {
            _state.update { it.copy(feedbackMessage = "E10 pilot results remain locked until business acceptance is signed.") }
            return
        }
        val issues = GuidedTravelPhase4Engine.validatePilotCalculationAttempt(current.progress)
        if (issues.isNotEmpty()) {
            _state.update { it.copy(feedbackMessage = issues.first()) }
            return
        }
        mutateProgress {
            it.copy(
                pilotComparisonRevealed = true,
                benefitsVerified = true,
                lastNextTaskReason = "Pilot results compared: two of three targets met. Open a follow-up on the same project to investigate remaining 19% abandonment."
            )
        }
    }

    fun updateFollowUp(
        question: String? = null,
        evidence: String? = null,
        owner: String? = null,
        reviewWhen: String? = null
    ) = mutateProgress { p ->
        p.copy(
            followUpQuestion = question ?: p.followUpQuestion,
            followUpEvidenceNeeded = evidence ?: p.followUpEvidenceNeeded,
            followUpOwner = owner ?: p.followUpOwner,
            followUpReviewWhen = reviewWhen ?: p.followUpReviewWhen
        )
    }

    fun revealFollowUpHints() {
        val p = _state.value.progress
        val hasAttempt = p.followUpQuestion.trim().length >= 8 || p.followUpEvidenceNeeded.trim().length >= 8
        if (!hasAttempt) {
            _state.update { it.copy(feedbackMessage = "Write your own follow-up question or evidence idea before revealing hints.") }
            return
        }
        mutateProgress { it.copy(followUpHintsShown = true, phase4Assisted = true) }
    }

    fun openFollowUpInvestigation() {
        val current = _state.value
        if (!current.progress.benefitsVerified) {
            _state.update { it.copy(feedbackMessage = "Complete the E10 pilot calculation and comparison before opening follow-up.") }
            return
        }
        val issues = GuidedTravelPhase4Engine.validateFollowUp(current.progress)
        if (issues.isNotEmpty()) {
            _state.update { it.copy(feedbackMessage = issues.first()) }
            return
        }

        val wasOpened = current.progress.followUpOpened
        val milestoneId = GuidedTravelPhase4Engine.MILESTONE_P4_BENEFITS_FOLLOWUP
        val shouldAwardXp = milestoneId !in current.progress.awardedMilestoneIds
        val xpToAward = if (shouldAwardXp) GuidedTravelPhase4Engine.XP_BENEFITS_FOLLOWUP else 0

        mutateProgress { p ->
            p.copy(
                followUpOpened = true,
                phase4Completed = true,
                lastNextTaskReason = "Follow-up opened on travel-booking-01 while preserving accepted release and pilot report.",
                awardedMilestoneIds = if (shouldAwardXp) p.awardedMilestoneIds + milestoneId else p.awardedMilestoneIds
            )
        }
        if (xpToAward > 0) onAwardXp(xpToAward)

        _state.update {
            it.copy(
                milestoneEvent = if (!wasOpened) {
                    TravelMilestoneEvent(
                        eventId = UUID.randomUUID().toString(),
                        milestoneId = milestoneId,
                        title = "Benefits Reviewed & Follow-Up Opened",
                        skillPractised = "Benefits realisation, causation caution & continuous discovery",
                        nextTaskLabel = "Phase 4 complete — accepted release & pilot results preserved",
                        xpAwarded = xpToAward,
                        wasAssisted = current.progress.phase4Assisted
                    )
                } else null,
                feedbackMessage = null
            )
        }
    }

    // --- Phase 5: BA Recommendation, Self-Review, Debrief, Portfolio & Transfer Diagnostic ---
    // Note: Opening debrief, exporting portfolio, or running transfer NEVER duplicates XP or badges.

    fun setBaAcceptanceRecommendation(rec: TravelBaAcceptanceRecommendation) = mutateProgress {
        it.copy(baAcceptanceRecommendation = rec.name)
    }

    fun updateBaAcceptanceReasoning(note: String) = mutateProgress {
        it.copy(baAcceptanceReasoning = note)
    }

    fun setSelfReviewChoice(checkId: String, choice: TravelSelfReviewChoice) = mutateProgress(markIndependenceRecorded = false) { p ->
        p.copy(selfReviewChoices = p.selfReviewChoices + (checkId to choice.name))
    }

    fun openProjectDebrief() {
        mutateProgress(markIndependenceRecorded = false) { p ->
            p.copy(activeStage = 9, debriefVisited = true)
        }
    }

    fun openTransferDiagnostic(targetPillarId: String = "") {
        val current = _state.value
        val pkg = current.travelCase ?: return
        val recommended = targetPillarId.ifBlank {
            GuidedTravelPhase5Engine.evaluateDebrief(pkg, current.progress).recommendedPillarId
        }
        mutateProgress(markIndependenceRecorded = false) { p ->
            p.copy(
                activeStage = 10,
                transferTargetPillarId = p.transferTargetPillarId.ifBlank { recommended }
            )
        }
    }

    fun recordPortfolioSaved() = mutateProgress(markIndependenceRecorded = false) {
        it.copy(portfolioLastSavedAtMillis = System.currentTimeMillis())
    }

    fun setTransferChoice(choice: TravelTransferActionChoice) = mutateProgress {
        it.copy(transferChoice = choice.name)
    }

    fun updateTransferReasoning(text: String) = mutateProgress {
        it.copy(transferReasoning = text)
    }

    fun revealTransferHints() {
        val p = _state.value.progress
        val attempted = p.transferChoice != TravelTransferActionChoice.UNDECIDED.name || p.transferReasoning.trim().length >= 8
        if (!attempted) {
            _state.update {
                it.copy(feedbackMessage = "Apply the recommended skill with your own decision and reasoning before revealing hints.")
            }
            return
        }
        mutateProgress { it.copy(transferHintsShown = true) }
    }

    fun submitTransferAttempt() {
        val p = _state.value.progress
        val choice = runCatching { TravelTransferActionChoice.valueOf(p.transferChoice) }
            .getOrDefault(TravelTransferActionChoice.UNDECIDED)
        val (isSafe, feedback) = GuidedTravelPhase5Engine.evaluateTransferAttempt(
            choice = choice,
            reasoning = p.transferReasoning,
            hintsShown = p.transferHintsShown
        )
        if (choice == TravelTransferActionChoice.UNDECIDED || p.transferReasoning.trim().length < 8) {
            _state.update { it.copy(feedbackMessage = feedback) }
            return
        }
        mutateProgress {
            it.copy(
                transferCompleted = true,
                transferResultSafe = isSafe,
                transferFeedbackNote = feedback
            )
        }
    }

    fun dismissMilestoneEvent() {
        _state.update { it.copy(milestoneEvent = null) }
    }

    fun dismissFeedbackMessage() {
        _state.update { it.copy(feedbackMessage = null) }
    }
}
