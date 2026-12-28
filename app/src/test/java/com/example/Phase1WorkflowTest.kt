package com.example

import com.example.data.model.BAAnalysisEngine
import com.example.data.model.BALifecycleEngine
import com.example.data.model.BAProject
import com.example.data.model.ChatMessage
import com.example.data.model.CurrentMissionResolver
import com.example.data.model.FunnelLabKeys
import com.example.data.model.FunnelStageMetric
import com.example.data.model.FunnelTimingAnswer
import com.example.data.model.KanbanColumn
import com.example.data.model.MessageSender
import com.example.data.model.MoSCoWPriority
import com.example.data.model.ProjectAnalysisWorkspace
import com.example.data.model.ProjectXpLedger
import com.example.data.model.QuizAttempt
import com.example.data.model.RequirementReviewStatus
import com.example.data.model.StakeholderPersona
import com.example.data.model.StoryPriority
import com.example.data.model.UserStory
import com.example.viewmodel.ProjectPhase
import com.example.viewmodel.StakeholderPhaseStateMachine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase1WorkflowTest {

    private fun baseProject(
        stories: List<UserStory> = listOf(
            UserStory(
                id = "s1",
                code = "US-01",
                title = "Appointment Check-In",
                description = "As a patient, I want quick check-in.",
                acceptanceCriteria = listOf("Given arrival, When scanning ID, Then check-in saves"),
                priority = StoryPriority.HIGH,
                storyPoints = 3,
                column = KanbanColumn.BACKLOG
            ),
            UserStory(
                id = "s2",
                code = "US-02",
                title = "Wait Time SMS",
                description = "As a patient, I want SMS alerts.",
                acceptanceCriteria = listOf("Given delay, When updated, Then send SMS"),
                priority = StoryPriority.MEDIUM,
                storyPoints = 2,
                column = KanbanColumn.BACKLOG
            )
        ),
        chatsByPersona: Map<String, List<ChatMessage>> = emptyMap(),
        workspace: ProjectAnalysisWorkspace = ProjectAnalysisWorkspace()
    ): BAProject = BAProject(
        id = "proj-phase1",
        title = "Patient Check-In Portal",
        companyName = "CareBridge Clinic",
        domain = "HealthTech",
        summary = "Reduce clinic lobby congestion.",
        businessGoal = "Cut lobby check-in drop-off and wait queues.",
        constraints = listOf("HIPAA privacy compliance", "No raw patient data on lobby screens"),
        keyMetrics = listOf("Check-in completion rate", "Average lobby wait time"),
        userStories = stories,
        chatsByPersona = chatsByPersona,
        analysisWorkspace = workspace
    )

    private fun interviewedChats(): Map<String, List<ChatMessage>> = mapOf(
        StakeholderPersona.BUSINESS_STAKEHOLDER.name to listOf(
            ChatMessage(
                id = "m1",
                personaKey = StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                sender = MessageSender.USER,
                text = "What is our biggest concern today?",
                timestampMillis = 1000L
            ),
            ChatMessage(
                id = "m2",
                personaKey = StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                sender = MessageSender.STAKEHOLDER,
                text = "Check-in drop-off hurts clinic throughput.",
                timestampMillis = 2000L
            )
        )
    )

    @Test
    fun baselineReadiness_interviewedWithZeroReviewed_isNotReadyToApprove() {
        val project = baseProject(chatsByPersona = interviewedChats())
        val progress = BAAnalysisEngine.evaluateProgress(project)
        val summary = BAAnalysisEngine.baselineStatusSummary(progress)

        assertTrue(progress.hasStakeholderDiscovery)
        assertFalse(progress.isReadyToConfirmBaseline)
        assertEquals(progress.totalRequirements, progress.pendingCount)
        assertTrue(progress.pendingCount > 0)
        assertFalse("Must never claim Ready to approve when 0 reviewed", summary.contains("Ready to approve", ignoreCase = true))
        assertTrue(summary.contains("Review ${progress.pendingCount} remaining requirements before approval"))
    }

    @Test
    fun baselineReadiness_flaggedRequirement_blocksApproval() {
        val base = baseProject(chatsByPersona = interviewedChats())
        val items = BAAnalysisEngine.buildRequirementItems(base)
        val statuses = items.associate { it.id to RequirementReviewStatus.CONFIRMED }.toMutableMap()
        statuses[items.first().id] = RequirementReviewStatus.NEEDS_CLARIFICATION

        val project = base.copy(
            analysisWorkspace = ProjectAnalysisWorkspace(
                requirementStatuses = statuses,
                problemStatementNote = "Patients leave during intake form validation failures."
            )
        )
        val progress = BAAnalysisEngine.evaluateProgress(project)
        val summary = BAAnalysisEngine.baselineStatusSummary(progress)

        assertFalse(progress.isReadyToConfirmBaseline)
        assertEquals(1, progress.clarificationCount)
        assertTrue(summary.contains("Resolve 1 flagged requirement"))
        assertFalse(summary.contains("Ready to approve", ignoreCase = true))
    }

    @Test
    fun baselineReadiness_allPrerequisitesMet_enablesApprovalAndPreservesExistingApproved() {
        val base = baseProject(chatsByPersona = interviewedChats())
        val items = BAAnalysisEngine.buildRequirementItems(base)
        val statuses = items.associate { it.id to RequirementReviewStatus.CONFIRMED }

        val readyProject = base.copy(
            analysisWorkspace = ProjectAnalysisWorkspace(
                requirementStatuses = statuses,
                storyMoscowRatings = mapOf("US-01" to MoSCoWPriority.MUST_HAVE, "US-02" to MoSCoWPriority.SHOULD_HAVE)
            )
        )
        val readyProgress = BAAnalysisEngine.evaluateProgress(readyProject)
        assertTrue(readyProgress.isReadyToConfirmBaseline)
        assertEquals(0, readyProgress.stakeholderValidatedCount)
        assertTrue(BAAnalysisEngine.baselineStatusSummary(readyProgress).contains("Ready to approve baseline"))

        val approvedProject = readyProject.copy(
            analysisWorkspace = readyProject.analysisWorkspace.copy(isRequirementsConfirmed = true)
        )
        val approvedProgress = BAAnalysisEngine.evaluateProgress(approvedProject)
        assertTrue(approvedProgress.isAlreadyConfirmed)
        assertTrue(BAAnalysisEngine.baselineStatusSummary(approvedProgress).startsWith("Baseline approved"))
    }

    @Test
    fun freshProjectMission_hasEmptyPrefillPrompt_andCompletedProjectAvoidsProjectMastered() {
        val fresh = baseProject()
        val freshMission = CurrentMissionResolver.resolveMission(fresh, emptyList())
        assertNull("Fresh interview must not prefill an answer/question", freshMission.prefillQuestion)

        val steps = BALifecycleEngine.buildStepsForProject(fresh)
        val doneStories = fresh.userStories.map { it.copy(column = KanbanColumn.DONE) }
        val completed = fresh.copy(
            userStories = doneStories,
            chatsByPersona = interviewedChats().toMutableMap().apply {
                put(
                    StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                    interviewedChats()[StakeholderPersona.BUSINESS_STAKEHOLDER.name]!!.mapIndexed { idx, msg ->
                        if (idx == 1) msg.copy(isDecisionPinned = true) else msg
                    }
                )
            },
            analysisWorkspace = ProjectAnalysisWorkspace(
                isRequirementsConfirmed = true,
                completedLifecycleSteps = steps.map { it.id }
            )
        )
        val quizAttempts = listOf(
            QuizAttempt(
                id = "qa-1",
                projectId = completed.id,
                projectTitle = completed.title,
                score = 5,
                totalQuestions = 5,
                xpEarned = 50,
                completedAtMillis = 5000L
            )
        )
        val endMission = CurrentMissionResolver.resolveMission(completed, quizAttempts)
        assertFalse("Should not claim Project Mastered", endMission.phaseLabel.contains("Project Mastered", ignoreCase = true))
        assertTrue(endMission.phaseLabel.contains("Simulation & Quiz Complete"))
    }

    @Test
    fun stakeholderStateMachine_neverReportsBacklogStoryAsInQaOrInProgress() {
        val sm = StakeholderPhaseStateMachine()
        val backlogStory = UserStory(
            id = "s-backlog",
            code = "US-01",
            title = "Patient Self Check-In",
            description = "As a patient, I want self check-in.",
            acceptanceCriteria = listOf("Given ID, When entered, Then verify"),
            priority = StoryPriority.HIGH,
            storyPoints = 3,
            column = KanbanColumn.BACKLOG
        )
        val qaStory = UserStory(
            id = "s-qa",
            code = "US-02",
            title = "Clinic Queue SMS",
            description = "As a patient, I want SMS alerts.",
            acceptanceCriteria = listOf("Given queue update, When sent, Then deliver"),
            priority = StoryPriority.MEDIUM,
            storyPoints = 2,
            column = KanbanColumn.QA_REVIEW
        )
        val project = baseProject(
            stories = listOf(backlogStory, qaStory),
            chatsByPersona = interviewedChats()
        )
        assertEquals(ProjectPhase.QA_VERIFICATION, sm.resolvePhase(project))

        val replyForBacklog = sm.nextStakeholderResponse(
            project = project,
            persona = StakeholderPersona.QA_TESTER,
            history = emptyList(),
            userMessage = "What is the status of US-01?",
            mentorModeEnabled = false
        ).replyText

        assertTrue("Reply should report actual Backlog column", replyForBacklog.contains("Backlog"))
        assertTrue("Reply must clarify story is not in QA yet", replyForBacklog.contains("not in QA yet", ignoreCase = true))
        assertFalse("Must never hardcode Backlog story as In QA right now", replyForBacklog.contains("In QA right now, US-01"))

        val allBacklogReply = sm.nextStakeholderResponse(
            project = baseProject(stories = listOf(backlogStory), chatsByPersona = interviewedChats()),
            persona = StakeholderPersona.BUSINESS_STAKEHOLDER,
            history = emptyList(),
            userMessage = "uat sign-off status?",
            mentorModeEnabled = false
        ).replyText
        assertFalse("Must not fall back to Backlog story US-01 when no story is in QA", allBacklogReply.contains("walked through US-01"))
    }

    @Test
    fun funnelCalculator_distinguishesAbsoluteVsPercentLoss_andSupportsTies() {
        val patientFunnel = listOf(
            FunnelStageMetric("Enter portal", 10_800, 0, false),
            FunnelStageMetric("Start intake", 8_200, 0, false),
            FunnelStageMetric("Complete form", 4_200, 0, false),
            FunnelStageMetric("Submit booking", 2_600, 0, false)
        )
        val summary = BALifecycleEngine.analyzeFunnel(patientFunnel)
        // 10,800 -> 8,200 = 2,600 (24.1%)
        val t1 = summary.transitions[0]
        assertEquals(2_600, t1.absoluteLoss)
        assertEquals("24.1%", t1.formattedDropPercent)
        // 4,200 -> 2,600 = 1,600 (38.1%)
        val t3 = summary.transitions[2]
        assertEquals(1_600, t3.absoluteLoss)
        assertEquals("38.1%", t3.formattedDropPercent)
        // 8,200 -> 4,200 = 4,000 (48.8%) is actually largest overall in this 4-step list
        assertEquals(listOf(2), summary.highestAbsoluteDropIndices)
        assertEquals(listOf(2), summary.highestPercentDropIndices)

        // Compare two isolated pairs matching the exact spec: 10,800->8,200 vs 4,200->2,600
        val twoStageComparison = listOf(
            FunnelStageMetric("Step A", 10_800, 0, false),
            FunnelStageMetric("Step B", 8_200, 0, false)
        )
        val s1 = BALifecycleEngine.analyzeFunnel(twoStageComparison).transitions.single()
        assertEquals(2_600, s1.absoluteLoss)
        assertEquals("24.1%", s1.formattedDropPercent)

        val secondPair = listOf(
            FunnelStageMetric("Step C", 4_200, 0, false),
            FunnelStageMetric("Step D", 2_600, 0, false)
        )
        val s2 = BALifecycleEngine.analyzeFunnel(secondPair).transitions.single()
        assertEquals(1_600, s2.absoluteLoss)
        assertEquals("38.1%", s2.formattedDropPercent)

        // Ties in both percentage and absolute loss
        val tiedFunnel = listOf(
            FunnelStageMetric("S1", 1000, 0, false),
            FunnelStageMetric("S2", 800, 0, false),
            FunnelStageMetric("S3", 600, 0, false),
            FunnelStageMetric("S4", 450, 0, false)
        )
        val tied = BALifecycleEngine.analyzeFunnel(tiedFunnel)
        assertEquals(listOf(1, 2), tied.highestAbsoluteDropIndices)
        assertTrue(tied.hasAbsoluteTie)
        assertEquals(listOf(2, 3), tied.highestPercentDropIndices)
        assertTrue(tied.hasPercentTie)
    }

    @Test
    fun funnelValidation_rejectsUntouchedPunctuationWrongChoice_andAcceptsValidAttempt() {
        val project = baseProject()
        val stages = BALifecycleEngine.funnelStagesFor(project)

        // 1. Untouched project fails domain completion gate
        assertFalse(BALifecycleEngine.validateFunnelCompletion(project).isValid)

        // 2. Blank / punctuation-only note fails validation
        val punctuation = BALifecycleEngine.validateFunnelSubmission(
            stages = stages,
            selectedStageIndex = stages.lastIndex,
            observation = "... !!! ???",
            evidenceRequest = "logs please",
            timingAnswer = FunnelTimingAnswer.ONLY_SHOWS_DROP_OFF_NOT_DURATION
        )
        assertFalse(punctuation.isValid)
        assertFalse(punctuation.isObservationMeaningful)

        // 3. Wrong stage gives guiding question without leaking the answer stage name
        val wrongStage = BALifecycleEngine.validateFunnelSubmission(
            stages = stages,
            selectedStageIndex = 1,
            observation = "Users seem to leave early in the flow.",
            evidenceRequest = "Review server logs and ask Elena.",
            timingAnswer = FunnelTimingAnswer.ONLY_SHOWS_DROP_OFF_NOT_DURATION
        )
        assertFalse(wrongStage.isValid)
        assertFalse(wrongStage.isStageCorrect)
        assertFalse(
            "Guiding feedback must not give away the final stage name",
            wrongStage.guidingFeedback.contains(stages.last().stageName)
        )

        // 4. Wrong timing answer fails validation
        val wrongTiming = BALifecycleEngine.validateFunnelSubmission(
            stages = stages,
            selectedStageIndex = stages.lastIndex,
            observation = "The final step loses the steepest share of incoming users.",
            evidenceRequest = "Request timestamped duration logs and error logs.",
            timingAnswer = FunnelTimingAnswer.PROVES_SLOWEST_STEP
        )
        assertFalse(wrongTiming.isValid)
        assertFalse(wrongTiming.isTimingCorrect)

        // 5. Valid submission passes completion gate via persisted lifecycleLabData
        val validProject = project.copy(
            analysisWorkspace = ProjectAnalysisWorkspace(
                lifecycleLabData = mapOf(
                    FunnelLabKeys.SELECTED_STAGE to stages.lastIndex.toString(),
                    FunnelLabKeys.OBSERVATION to "Final verification loses the highest percentage of users entering that step.",
                    FunnelLabKeys.EVIDENCE_REQUEST to "Timestamped step duration logs and interview Elena about drop-offs.",
                    FunnelLabKeys.TIMING_ANSWER to FunnelTimingAnswer.ONLY_SHOWS_DROP_OFF_NOT_DURATION.name,
                    FunnelLabKeys.SUBMITTED to "1"
                )
            )
        )
        assertTrue(BALifecycleEngine.validateFunnelCompletion(validProject).isValid)
    }

    @Test
    fun xpLedger_awardsStepXpOnlyOnce_preventingDuplicateXpOnReopen() {
        val eventId = ProjectXpLedger.lifecycleStepEvent("p1_funnel")
        val firstClaim = ProjectXpLedger.claimSingleEvent(emptyList(), eventId, xpAmount = 20)
        assertEquals(20, firstClaim.xpToAward)

        val duplicateClaim = ProjectXpLedger.claimSingleEvent(firstClaim.updatedAwardedEventIds, eventId, xpAmount = 20)
        assertEquals(0, duplicateClaim.xpToAward)
        assertEquals(firstClaim.updatedAwardedEventIds, duplicateClaim.updatedAwardedEventIds)
    }
}
