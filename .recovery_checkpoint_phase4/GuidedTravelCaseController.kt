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

    private fun mutateProgress(transform: (TravelCaseUserProgress) -> TravelCaseUserProgress) {
        val current = _state.value
        val pkg = current.travelCase ?: return
        val updated = transform(current.progress).copy(userKey = current.userKey, caseId = pkg.id)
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
        val safeStage = stage.coerceIn(1, 5)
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
        if (safeStage == 5 && !current.progress.stage4Verified) {
            _state.update {
                it.copy(feedbackMessage = "Complete and verify Stage 4 (Requirements) to open the Phase 3 review screen.")
            }
            return
        }
        mutateProgress { p ->
            val seededAsIs = if (safeStage == 3 && p.asIsSteps.isEmpty()) {
                GuidedTravelStage3Engine.scrambledAsIsSteps(pkg)
            } else {
                p.asIsSteps
            }
            p.copy(activeStage = safeStage, asIsSteps = seededAsIs)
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

    fun dismissMilestoneEvent() {
        _state.update { it.copy(milestoneEvent = null) }
    }

    fun dismissFeedbackMessage() {
        _state.update { it.copy(feedbackMessage = null) }
    }
}
