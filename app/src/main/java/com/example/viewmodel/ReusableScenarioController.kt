package com.example.viewmodel

import com.example.data.local.ScenarioGenerationStore
import com.example.data.model.ReusableEvidenceNote
import com.example.data.model.ReusableInterviewTurn
import com.example.data.model.ReusableScenarioEngine
import com.example.data.model.ReusableScenarioProgress
import com.example.data.model.ReusableTestAttempt
import com.example.data.model.ScenarioPackage
import com.example.data.model.ScenarioValidationResult
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class ReusableScenarioUiState(
    val scenario: ScenarioPackage? = null,
    val progress: ReusableScenarioProgress = ReusableScenarioProgress(),
    val loadError: String? = null,
    val feedbackMessage: String? = null
)

/**
 * Pure offline controller for playing ANY validated ScenarioPackage across all 5 stages.
 * Zero AI calls during gameplay, scoring, debrief, export, or offline resume.
 * Stores learner work separately per owner (`userKey`) and per `scenarioId`.
 */
class ReusableScenarioController(
    private val store: ScenarioGenerationStore,
    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
) {
    private val progressAdapter = moshi.adapter(ReusableScenarioProgress::class.java)
    private val _state = MutableStateFlow(ReusableScenarioUiState())
    val state: StateFlow<ReusableScenarioUiState> = _state.asStateFlow()

    fun openScenario(userKey: String, scenarioId: String): Boolean {
        val safeUser = userKey.trim().lowercase().ifBlank { "guest" }
        return when (val loaded = store.loadSnapshot(scenarioId)) {
            is ScenarioValidationResult.Invalid -> {
                _state.value = ReusableScenarioUiState(
                    scenario = null,
                    progress = ReusableScenarioProgress(userKey = safeUser, scenarioId = scenarioId),
                    loadError = loaded.errors.joinToString("\n")
                )
                false
            }
            is ScenarioValidationResult.Valid -> {
                val pkg = loaded.scenario
                val saved = store.loadProgressJson(safeUser, pkg.id)?.let { raw ->
                    runCatching { progressAdapter.fromJson(raw) }.getOrNull()
                }
                val initial = saved ?: ReusableScenarioProgress(
                    userKey = safeUser,
                    scenarioId = pkg.id,
                    activeStage = 1,
                    selectedStakeholderId = pkg.stakeholders.firstOrNull()?.id.orEmpty(),
                    asIsOrderIds = pkg.process.asIs.map { it.id }.reversed(),
                    testAttempts = pkg.tests.associate { it.id to ReusableTestAttempt(testId = it.id) }
                )
                _state.value = ReusableScenarioUiState(
                    scenario = pkg,
                    progress = initial.copy(userKey = safeUser, scenarioId = pkg.id),
                    loadError = null,
                    feedbackMessage = null
                )
                true
            }
        }
    }

    private fun mutate(transform: (ReusableScenarioProgress) -> ReusableScenarioProgress) {
        val current = _state.value
        val pkg = current.scenario ?: return
        val updated = transform(current.progress).copy(
            userKey = current.progress.userKey,
            scenarioId = pkg.id
        )
        store.saveProgressJson(updated.userKey, pkg.id, progressAdapter.toJson(updated))
        _state.update { it.copy(progress = updated) }
    }

    fun setActiveStage(stage: Int) {
        val s = _state.value
        val p = s.progress
        val target = stage.coerceIn(1, 6)
        if (target >= 2 && !p.stage1Verified) {
            _state.update { it.copy(feedbackMessage = "Complete Stage 1 Discovery first.") }
            return
        }
        if (target >= 3 && !p.stage2Verified) {
            _state.update { it.copy(feedbackMessage = "Complete Stage 2 Interviews first.") }
            return
        }
        if (target >= 4 && !p.stage3Verified) {
            _state.update { it.copy(feedbackMessage = "Complete Stage 3 Process Trace first.") }
            return
        }
        if (target >= 5 && !p.stage4Verified) {
            _state.update { it.copy(feedbackMessage = "Complete Stage 4 Requirements & Scope first.") }
            return
        }
        mutate { it.copy(activeStage = target, debriefVisited = it.debriefVisited || target == 6) }
    }

    // Stage 1
    fun updateProblemStatement(text: String) = mutate { it.copy(problemStatement = text) }
    fun selectMeasure(id: String) = mutate { it.copy(selectedMeasureId = id) }
    fun updateProposedCause(text: String) = mutate { it.copy(proposedCause = text) }

    fun verifyStage1() {
        val pkg = _state.value.scenario ?: return
        val issues = ReusableScenarioEngine.validateStage1(pkg, _state.value.progress)
        if (issues.isNotEmpty()) {
            _state.update { it.copy(feedbackMessage = issues.first()) }
            return
        }
        mutate { it.copy(stage1Verified = true, activeStage = 2) }
        _state.update { it.copy(feedbackMessage = "Stage 1 verified — move to Stakeholder Interviews.") }
    }

    // Stage 2
    fun selectStakeholder(id: String) = mutate { it.copy(selectedStakeholderId = id) }

    fun askQuestion(stakeholderId: String, question: String) {
        val pkg = _state.value.scenario ?: return
        val stakeholder = pkg.stakeholders.firstOrNull { it.id == stakeholderId } ?: return
        val clean = question.trim()
        if (clean.isEmpty()) return
        val (node, reply) = ReusableScenarioEngine.answerStakeholderQuestion(
            pkg = pkg,
            stakeholder = stakeholder,
            question = clean,
            unlockedDialogueIds = _state.value.progress.unlockedDialogueIds.toSet()
        )
        val isConfirm = listOf("confirm", "right that", "is it true", "correct?").any { it in clean.lowercase() }
        mutate { p ->
            val existing = p.chatByStakeholder[stakeholderId].orEmpty()
            val userTurn = ReusableInterviewTurn(stakeholderId, true, clean)
            val replyTurn = ReusableInterviewTurn(stakeholderId, false, reply, evidenceId = node?.unlocksEvidenceId)
            p.copy(
                chatByStakeholder = p.chatByStakeholder + (stakeholderId to (existing + userTurn + replyTurn)),
                unlockedDialogueIds = if (node != null) (p.unlockedDialogueIds + node.id).distinct() else p.unlockedDialogueIds,
                unlockedEvidenceIds = if (node != null) (p.unlockedEvidenceIds + node.unlocksEvidenceId).distinct() else p.unlockedEvidenceIds,
                confirmedStakeholderIds = if (isConfirm) (p.confirmedStakeholderIds + stakeholderId).distinct() else p.confirmedStakeholderIds
            )
        }
    }

    fun addNote(type: String, text: String, source: String, evidenceId: String? = null) = mutate { p ->
        val entry = ReusableEvidenceNote(
            id = "n_${UUID.randomUUID().toString().take(8)}",
            type = type,
            text = text.trim(),
            source = source.trim().ifBlank { "Learner note" },
            evidenceId = evidenceId
        )
        p.copy(notes = listOf(entry) + p.notes)
    }

    fun placeStakeholderOnGrid(stakeholderId: String, quadrant: String) = mutate { p ->
        p.copy(powerInterestByStakeholder = p.powerInterestByStakeholder + (stakeholderId to quadrant))
    }

    fun verifyStage2() {
        val pkg = _state.value.scenario ?: return
        val issues = ReusableScenarioEngine.validateStage2(pkg, _state.value.progress)
        if (issues.isNotEmpty()) {
            _state.update { it.copy(feedbackMessage = issues.first()) }
            return
        }
        mutate { it.copy(stage2Verified = true, activeStage = 3) }
        _state.update { it.copy(feedbackMessage = "Stage 2 verified — inspect the Process & Trace.") }
    }

    // Stage 3
    fun moveAsIsStep(fromIndex: Int, toIndex: Int) = mutate { p ->
        val list = p.asIsOrderIds.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return@mutate p
        val moved = list.removeAt(fromIndex)
        list.add(toIndex, moved)
        p.copy(asIsOrderIds = list)
    }

    fun toggleDelayNode(nodeId: String) = mutate { p ->
        val updated = if (nodeId in p.delayNodeIds) p.delayNodeIds - nodeId else p.delayNodeIds + nodeId
        p.copy(delayNodeIds = updated)
    }

    fun inspectTrace() = mutate { it.copy(traceInspected = true) }
    fun confirmTraceDistinction(understood: Boolean) = mutate { it.copy(traceUnderstood = understood) }

    fun verifyStage3() {
        val pkg = _state.value.scenario ?: return
        val issues = ReusableScenarioEngine.validateStage3(pkg, _state.value.progress)
        if (issues.isNotEmpty()) {
            _state.update { it.copy(feedbackMessage = issues.first()) }
            return
        }
        mutate { it.copy(stage3Verified = true, activeStage = 4) }
        _state.update { it.copy(feedbackMessage = "Stage 3 verified — link controls & select scope.") }
    }

    // Stage 4
    fun addControlLink(evidenceId: String, requirementId: String) = mutate { p ->
        val pair = "$evidenceId->$requirementId"
        p.copy(linkedControlPairs = (p.linkedControlPairs + pair).distinct())
    }

    fun toggleRequirement(reqId: String) = mutate { p ->
        val updated = if (reqId in p.selectedRequirementIds) p.selectedRequirementIds - reqId else p.selectedRequirementIds + reqId
        p.copy(selectedRequirementIds = updated)
    }

    fun updateCapacityJustification(text: String) = mutate { it.copy(capacityJustification = text) }

    fun verifyStage4() {
        val pkg = _state.value.scenario ?: return
        val issues = ReusableScenarioEngine.validateStage4(pkg, _state.value.progress)
        if (issues.isNotEmpty()) {
            _state.update { it.copy(feedbackMessage = issues.first()) }
            return
        }
        mutate { it.copy(stage4Verified = true, activeStage = 5) }
        _state.update { it.copy(feedbackMessage = "Stage 4 verified — approve scope to start Delivery & Value.") }
    }

    // Stage 5
    fun approveScope(note: String) {
        val pkg = _state.value.scenario ?: return
        if (note.trim().length < 6) {
            _state.update { it.copy(feedbackMessage = "Record an explicit approval note from ${pkg.delivery.businessAcceptanceOwner}.") }
            return
        }
        mutate { p ->
            val v = if (p.approvedScopeVersion == 0) 1 else p.approvedScopeVersion
            p.copy(
                scopeApproved = true,
                approvedScopeVersion = v,
                approvalNote = note.trim(),
                changeTriggered = true
            )
        }
    }

    fun setChangeRecommendation(rec: String) = mutate { it.copy(changeRecommendation = rec) }
    fun updateChangeReasoning(text: String) = mutate { it.copy(changeReasoning = text) }
    fun inspectChangeEvidence(evidenceId: String) = mutate { p ->
        p.copy(changeInspectedEvidenceIds = (p.changeInspectedEvidenceIds + evidenceId).distinct())
    }

    fun submitChangeDecision() {
        val pkg = _state.value.scenario ?: return
        val p = _state.value.progress
        val (ok, outcomeText) = ReusableScenarioEngine.evaluateChangeRequest(
            pkg = pkg,
            recommendation = p.changeRecommendation,
            reasoning = p.changeReasoning,
            inspectedEvidenceIds = p.changeInspectedEvidenceIds
        )
        if (!ok) {
            mutate { it.copy(changeSponsorOutcome = outcomeText, changeResolved = false) }
            _state.update { it.copy(feedbackMessage = outcomeText) }
            return
        }
        val nextVersion = if (p.changeRecommendation == "SAFE_REVISE") p.approvedScopeVersion + 1 else p.approvedScopeVersion
        mutate {
            it.copy(
                approvedScopeVersion = nextVersion,
                changeSponsorOutcome = outcomeText,
                changeResolved = true
            )
        }
        _state.update { it.copy(feedbackMessage = outcomeText) }
    }

    fun recordTestDecision(testId: String, decision: String, explanation: String) {
        val pkg = _state.value.scenario ?: return
        val test = pkg.tests.firstOrNull { it.id == testId } ?: return
        val isBlockingFail = test.severity.equals("blocking", true) && test.firstRun.equals("fail", true)
        mutate { p ->
            val existing = p.testAttempts[testId] ?: ReusableTestAttempt(testId = testId)
            val updated = existing.copy(
                decision = if (isBlockingFail) "FAIL" else decision,
                explanation = explanation.trim(),
                feedbackRevealed = true,
                originalFailurePreserved = isBlockingFail || existing.originalFailurePreserved
            )
            p.copy(testAttempts = p.testAttempts + (testId to updated))
        }
    }

    fun resolveBlockingDefectRetest(testId: String, defectReport: String, correctionNote: String) {
        if (defectReport.trim().length < 5 || correctionNote.trim().length < 5) {
            _state.update { it.copy(feedbackMessage = "Record both a defect report and correction note before retesting $testId.") }
            return
        }
        mutate { p ->
            val existing = p.testAttempts[testId] ?: ReusableTestAttempt(testId = testId)
            p.copy(
                testAttempts = p.testAttempts + (testId to existing.copy(
                    defectReport = defectReport.trim(),
                    correctionNote = correctionNote.trim(),
                    originalFailurePreserved = true,
                    retestTriggered = true,
                    retestVerified = true
                ))
            )
        }
    }

    fun setBaAcceptanceRecommendation(rec: String, reasoning: String) = mutate {
        it.copy(baAcceptanceRecommendation = rec, baAcceptanceReasoning = reasoning)
    }

    fun signBusinessAcceptance(note: String) {
        val pkg = _state.value.scenario ?: return
        val issues = ReusableScenarioEngine.canSignBusinessAcceptance(pkg, _state.value.progress)
        if (issues.isNotEmpty()) {
            _state.update { it.copy(feedbackMessage = issues.first()) }
            return
        }
        if (note.trim().length < 5) {
            _state.update { it.copy(feedbackMessage = "Record the simulated acceptance note for ${pkg.delivery.businessAcceptanceOwner}.") }
            return
        }
        mutate { it.copy(businessAcceptanceSigned = true, businessAcceptanceNote = note.trim()) }
    }

    fun submitPilotCalculation(note: String) {
        if (!_state.value.progress.businessAcceptanceSigned) {
            _state.update { it.copy(feedbackMessage = "Pilot report stays locked until business acceptance is signed.") }
            return
        }
        if (note.trim().length < 6) {
            _state.update { it.copy(feedbackMessage = "Interpret the pilot numbers in your own words first.") }
            return
        }
        mutate { it.copy(pilotCalculationNote = note.trim(), pilotComparisonRevealed = true) }
    }

    fun saveFollowUp(note: String) = mutate { it.copy(followUpNote = note.trim()) }
    fun openDebrief() = mutate { it.copy(activeStage = 6, debriefVisited = true) }
    fun recordPortfolioSaved() = mutate { it.copy(portfolioSavedAtMillis = System.currentTimeMillis()) }
    fun dismissFeedback() = _state.update { it.copy(feedbackMessage = null) }
}
