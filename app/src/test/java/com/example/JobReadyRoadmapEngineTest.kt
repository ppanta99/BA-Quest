package com.example

import com.example.data.model.BAAnalysisEngine
import com.example.data.model.BALifecycleEngine
import com.example.data.model.BALifecyclePhase
import com.example.data.model.BAProject
import com.example.data.model.ChatMessage
import com.example.data.model.JobReadyRoadmapEngine
import com.example.data.model.KanbanColumn
import com.example.data.model.MessageSender
import com.example.data.model.MilestoneProgression
import com.example.data.model.MoSCoWPriority
import com.example.data.model.ProjectAnalysisWorkspace
import com.example.data.model.ProjectProgressEngine
import com.example.data.model.QuizAttempt
import com.example.data.model.RequirementReviewStatus
import com.example.data.model.RoadmapStageId
import com.example.data.model.RoadmapStageStatus
import com.example.data.model.StakeholderPersona
import com.example.data.model.StoryPriority
import com.example.data.model.UserStory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JobReadyRoadmapEngineTest {

    private fun sampleStories(
        idPrefix: String,
        column: KanbanColumn = KanbanColumn.BACKLOG,
        acCount: Int = 2
    ): List<UserStory> {
        val criteria = (1..acCount).map { idx ->
            "Given valid state $idx, When user submits action, Then expected outcome $idx is logged"
        }
        return listOf(
            UserStory(
                id = "${idPrefix}_s1",
                code = "US-01",
                title = "Core Workflow Discovery",
                description = "As a user, I want guided workflow visibility.",
                acceptanceCriteria = criteria,
                priority = StoryPriority.HIGH,
                storyPoints = 5,
                column = column
            ),
            UserStory(
                id = "${idPrefix}_s2",
                code = "US-02",
                title = "Audit & Exception Handling",
                description = "As an operator, I want auditable exception handling.",
                acceptanceCriteria = criteria,
                priority = StoryPriority.MEDIUM,
                storyPoints = 3,
                column = column
            ),
            UserStory(
                id = "${idPrefix}_s3",
                code = "US-03",
                title = "Reporting KPI Dashboard",
                description = "As a manager, I want clear KPI tracking.",
                acceptanceCriteria = criteria,
                priority = StoryPriority.LOW,
                storyPoints = 2,
                column = column
            )
        )
    }

    private fun buildRichProject(
        id: String,
        title: String = "Checkout Modernization",
        storyColumn: KanbanColumn = KanbanColumn.DONE,
        confirmedBaseline: Boolean = true,
        problemStatementNote: String = "Mobile checkout drops 18% of users during gateway retries.",
        riskAndAssumptionNote: String = "Assumes payment provider supports idempotency keys."
    ): BAProject {
        val base = BAProject(
            id = id,
            title = title,
            companyName = "ApexRetail",
            domain = "E-Commerce",
            summary = "Improve mobile checkout reliability and conversion.",
            businessGoal = "Increase completed checkouts by 15%.",
            constraints = listOf("PCI-DSS compliance", "Sub-2s checkout response"),
            keyMetrics = listOf("Checkout conversion +15%", "Timeout rate < 1%"),
            userStories = sampleStories(idPrefix = id, column = storyColumn, acCount = 2)
        )

        val steps = BALifecycleEngine.buildStepsForProject(base)
        val completedStepIds = steps.map { it.id }
        val requirementStatuses = BAAnalysisEngine.buildRequirementItems(base)
            .associate { it.id to RequirementReviewStatus.CONFIRMED }

        val workspace = ProjectAnalysisWorkspace(
            requirementStatuses = requirementStatuses,
            storyMoscowRatings = mapOf(
                "US-01" to MoSCoWPriority.MUST_HAVE,
                "US-02" to MoSCoWPriority.SHOULD_HAVE,
                "US-03" to MoSCoWPriority.COULD_HAVE
            ),
            problemStatementNote = problemStatementNote,
            riskAndAssumptionNote = riskAndAssumptionNote,
            isRequirementsConfirmed = confirmedBaseline,
            completedLifecycleSteps = completedStepIds
        )

        val chats = mapOf(
            StakeholderPersona.BUSINESS_STAKEHOLDER.name to listOf(
                ChatMessage(
                    sender = MessageSender.STAKEHOLDER,
                    personaKey = StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                    text = "Conversion +15% before holiday peak is top priority.",
                    isDecisionPinned = true,
                    decisionNote = "Target conversion +15%"
                )
            ),
            StakeholderPersona.PRODUCT_OWNER.name to listOf(
                ChatMessage(
                    sender = MessageSender.STAKEHOLDER,
                    personaKey = StakeholderPersona.PRODUCT_OWNER.name,
                    text = "US-01 and US-02 are Sprint 1 scope.",
                    isDecisionPinned = true,
                    decisionNote = "Sprint 1 scope locked"
                )
            ),
            StakeholderPersona.SOFTWARE_DEVELOPER.name to listOf(
                ChatMessage(
                    sender = MessageSender.STAKEHOLDER,
                    personaKey = StakeholderPersona.SOFTWARE_DEVELOPER.name,
                    text = "Idempotency keys are ready in gateway service."
                )
            ),
            StakeholderPersona.QA_TESTER.name to listOf(
                ChatMessage(
                    sender = MessageSender.STAKEHOLDER,
                    personaKey = StakeholderPersona.QA_TESTER.name,
                    text = "Regression scenarios verified."
                )
            )
        )

        return base.copy(
            chatsByPersona = chats,
            analysisWorkspace = workspace
        )
    }

    @Test
    fun newUserWithNoProjects_startsWithStage1ActiveAndOthersLocked() {
        val snapshot = JobReadyRoadmapEngine.evaluate(
            projects = emptyList(),
            quizAttempts = emptyList(),
            totalXp = 0,
            unlockedMilestoneLevels = emptyList(),
            activeProjectId = null
        )

        assertEquals(5, snapshot.stages.size)
        assertEquals(0, snapshot.overallReadinessPercent)
        assertEquals(0f, snapshot.overallReadinessFraction, 0.0001f)
        assertEquals(0, snapshot.completedStageCount)
        assertEquals(RoadmapStageId.FOUNDATIONS, snapshot.currentStageId)
        assertEquals(RoadmapStageId.FOUNDATIONS, snapshot.currentActiveStage.id)
        assertEquals(RoadmapStageStatus.ACTIVE, snapshot.stages[0].status)

        snapshot.stages.drop(1).forEach { stage ->
            assertEquals(RoadmapStageStatus.LOCKED, stage.status)
            assertEquals(0, stage.percent)
        }
        snapshot.stages.forEach { stage ->
            assertTrue(stage.percent in 0..100)
            assertTrue(stage.progressFraction in 0f..1f)
        }
        assertEquals(1, snapshot.currentLevel)
        assertEquals(0, snapshot.earnedBadgeCount)
        assertEquals(0, snapshot.projectCount)
        assertEquals(0, snapshot.passedQuizCount)
    }

    @Test
    fun stage1_doesNotRequireStakeholderConsultationAndCompletesViaTwoLifecycleStepsOrOneQuizAtLevel2() {
        val level2Xp = MilestoneProgression.xpRequiredForLevel(2)

        // Path A: 1 project + 2 lifecycle steps + Level 2, with ZERO stakeholder chats
        val projectWithTwoSteps = BAProject(
            id = "p-s1-steps",
            title = "Onboarding Portal",
            companyName = "FinBridge",
            domain = "Fintech",
            summary = "Simplify customer onboarding.",
            businessGoal = "Cut KYC turnaround time by 30%.",
            constraints = listOf("KYC regulatory compliance"),
            keyMetrics = listOf("KYC turnaround -30%"),
            userStories = sampleStories("p1"),
            chatsByPersona = emptyMap(),
            roundtableMessages = emptyList(),
            analysisWorkspace = ProjectAnalysisWorkspace(
                completedLifecycleSteps = listOf("p1_problem_framing", "p1_stakeholder_scope")
            )
        )

        val snapshotStepsPath = JobReadyRoadmapEngine.evaluate(
            projects = listOf(projectWithTwoSteps),
            quizAttempts = emptyList(),
            totalXp = level2Xp,
            unlockedMilestoneLevels = emptyList(),
            activeProjectId = projectWithTwoSteps.id
        )
        assertEquals(RoadmapStageStatus.COMPLETED, snapshotStepsPath.stages[0].status)
        assertEquals(100, snapshotStepsPath.stages[0].percent)
        assertEquals(RoadmapStageStatus.ACTIVE, snapshotStepsPath.stages[1].status)
        assertEquals(RoadmapStageId.DISCOVERY, snapshotStepsPath.currentStageId)

        // Path B: 1 project + 0 lifecycle steps + 1 quiz attempt + Level 2, with ZERO stakeholder chats
        val projectWithNoSteps = projectWithTwoSteps.copy(
            id = "p-s1-quiz",
            analysisWorkspace = ProjectAnalysisWorkspace(completedLifecycleSteps = emptyList())
        )
        val oneQuizAttempt = listOf(
            QuizAttempt(
                id = "q-s1",
                projectId = projectWithNoSteps.id,
                projectTitle = projectWithNoSteps.title,
                score = 2,
                totalQuestions = 5,
                xpEarned = 60
            )
        )

        val snapshotQuizPath = JobReadyRoadmapEngine.evaluate(
            projects = listOf(projectWithNoSteps),
            quizAttempts = oneQuizAttempt,
            totalXp = level2Xp,
            unlockedMilestoneLevels = emptyList(),
            activeProjectId = projectWithNoSteps.id
        )
        assertEquals(RoadmapStageStatus.COMPLETED, snapshotQuizPath.stages[0].status)
        assertEquals(100, snapshotQuizPath.stages[0].percent)
        assertEquals(RoadmapStageStatus.ACTIVE, snapshotQuizPath.stages[1].status)
        assertEquals(RoadmapStageId.DISCOVERY, snapshotQuizPath.currentStageId)
    }

    @Test
    fun stage1_doesNotCompleteForLevel1UserEvenWhenProjectStepsAndQuizAreMet() {
        val level2Xp = MilestoneProgression.xpRequiredForLevel(2)
        val level1MaxXp = (level2Xp - 1).coerceAtLeast(0)

        val project = BAProject(
            id = "p-lvl1",
            title = "Level 1 Gate Check",
            companyName = "FinBridge",
            domain = "Fintech",
            summary = "Verify Level 2 requirement.",
            businessGoal = "Confirm Stage 1 stays active at Level 1.",
            constraints = listOf("Compliance"),
            keyMetrics = listOf("Activation rate"),
            userStories = sampleStories("lvl1"),
            analysisWorkspace = ProjectAnalysisWorkspace(
                completedLifecycleSteps = listOf("s1", "s2", "s3")
            )
        )
        val quizzes = listOf(
            QuizAttempt(
                id = "q-lvl1",
                projectId = project.id,
                projectTitle = project.title,
                score = 5,
                totalQuestions = 5,
                xpEarned = 100
            )
        )

        val snapshot = JobReadyRoadmapEngine.evaluate(
            projects = listOf(project),
            quizAttempts = quizzes,
            totalXp = level1MaxXp,
            unlockedMilestoneLevels = emptyList(),
            activeProjectId = project.id
        )

        assertEquals(1, snapshot.currentLevel)
        assertEquals(RoadmapStageStatus.ACTIVE, snapshot.stages[0].status)
        assertEquals(RoadmapStageId.FOUNDATIONS, snapshot.currentStageId)
        assertEquals(RoadmapStageStatus.LOCKED, snapshot.stages[1].status)
        assertFalse(snapshot.stages[0].checkpoints.first { it.id == "stage1_reach_level_2" }.isCompleted)
    }

    @Test
    fun stage2_completesWithProblemStatementPresentAndBlankRiskAssumptionNote() {
        val level2Xp = MilestoneProgression.xpRequiredForLevel(2)
        val project = buildRichProject(
            id = "p-s2-no-risk",
            problemStatementNote = "Checkout drop-off spikes 18% during mobile gateway timeouts.",
            riskAndAssumptionNote = "   "
        )

        val snapshot = JobReadyRoadmapEngine.evaluate(
            projects = listOf(project),
            quizAttempts = emptyList(),
            totalXp = level2Xp,
            unlockedMilestoneLevels = emptyList(),
            activeProjectId = project.id
        )

        val stage2 = snapshot.stages[1]
        val stage3 = snapshot.stages[2]

        assertEquals(RoadmapStageStatus.COMPLETED, snapshot.stages[0].status)
        assertEquals(RoadmapStageStatus.COMPLETED, stage2.status)
        assertEquals(100, stage2.percent)
        assertTrue(stage2.checkpoints.all { it.isCompleted })
        assertEquals(RoadmapStageStatus.ACTIVE, stage3.status)
        assertEquals(RoadmapStageId.REQUIREMENTS_ANALYSIS, snapshot.currentStageId)
    }

    @Test
    fun stage3_cannotCompleteUntilRiskAndAssumptionNoteIsPresent() {
        val level2Xp = MilestoneProgression.xpRequiredForLevel(2)
        val missingRiskProject = buildRichProject(
            id = "p-s3-risk-gate",
            confirmedBaseline = true,
            problemStatementNote = "Clear problem statement.",
            riskAndAssumptionNote = ""
        )

        val withoutRiskSnapshot = JobReadyRoadmapEngine.evaluate(
            projects = listOf(missingRiskProject),
            quizAttempts = emptyList(),
            totalXp = level2Xp,
            unlockedMilestoneLevels = emptyList(),
            activeProjectId = missingRiskProject.id
        )

        val stage3WithoutRisk = withoutRiskSnapshot.stages[2]
        assertEquals(RoadmapStageStatus.ACTIVE, stage3WithoutRisk.status)
        assertEquals(RoadmapStageId.REQUIREMENTS_ANALYSIS, withoutRiskSnapshot.currentStageId)
        assertEquals(RoadmapStageStatus.LOCKED, withoutRiskSnapshot.stages[3].status)
        assertFalse(
            stage3WithoutRisk.checkpoints.first { it.id == "stage3_risk_and_assumption_note" }.isCompleted
        )

        val withRiskProject = missingRiskProject.copy(
            analysisWorkspace = missingRiskProject.analysisWorkspace.copy(
                riskAndAssumptionNote = "Assumes third-party payment webhook SLA stays under 500ms."
            )
        )
        val withRiskSnapshot = JobReadyRoadmapEngine.evaluate(
            projects = listOf(withRiskProject),
            quizAttempts = emptyList(),
            totalXp = level2Xp,
            unlockedMilestoneLevels = emptyList(),
            activeProjectId = withRiskProject.id
        )

        assertEquals(RoadmapStageStatus.COMPLETED, withRiskSnapshot.stages[2].status)
        assertEquals(100, withRiskSnapshot.stages[2].percent)
        assertTrue(withRiskSnapshot.stages[2].checkpoints.all { it.isCompleted })
    }

    @Test
    fun stage4_completesWithNoQuizAttemptWhenDeliveryAcAndLifecycleRequirementsAreMet() {
        val level2Xp = MilestoneProgression.xpRequiredForLevel(2)
        val project = buildRichProject(
            id = "p-s4-no-quiz",
            storyColumn = KanbanColumn.DONE,
            confirmedBaseline = true
        )

        val snapshot = JobReadyRoadmapEngine.evaluate(
            projects = listOf(project),
            quizAttempts = emptyList(), // No quiz attempt at all
            totalXp = level2Xp,
            unlockedMilestoneLevels = emptyList(),
            activeProjectId = project.id
        )

        val stage4 = snapshot.stages[3]
        assertEquals(0, snapshot.passedQuizCount)
        assertEquals(RoadmapStageStatus.COMPLETED, snapshot.stages[0].status)
        assertEquals(RoadmapStageStatus.COMPLETED, snapshot.stages[1].status)
        assertEquals(RoadmapStageStatus.COMPLETED, snapshot.stages[2].status)
        assertEquals(RoadmapStageStatus.COMPLETED, stage4.status)
        assertEquals(100, stage4.percent)
        assertTrue(stage4.checkpoints.all { it.isCompleted })
        assertEquals(4, snapshot.completedStageCount)
        assertEquals(RoadmapStageStatus.ACTIVE, snapshot.stages[4].status)
        assertEquals(RoadmapStageId.PORTFOLIO_READINESS, snapshot.currentStageId)
    }

    @Test
    fun outOfOrderLearning_preservesRealEarnedProgressWhileKeepingLaterStagesLocked() {
        // Level 1 user (0 XP): Stage 1 remains incomplete and ACTIVE,
        // even though Stages 3 and 4 work has already been completed.
        val base = BAProject(
            id = "p-out-of-order",
            title = "Inventory Sync",
            companyName = "SwiftLogix",
            domain = "Logistics",
            summary = "Sync warehouse inventory.",
            businessGoal = "Eliminate stock mismatches.",
            constraints = listOf("Real-time warehouse sync"),
            keyMetrics = listOf("Zero stockouts"),
            userStories = sampleStories("ooo", column = KanbanColumn.DONE, acCount = 2)
        )
        val strategyProcessIds = BALifecycleEngine.buildStepsForProject(base)
            .filter {
                it.phase == BALifecyclePhase.STRATEGIC_BUSINESS_CASE ||
                    it.phase == BALifecyclePhase.PROCESS_MODELLING
            }
            .map { it.id }

        val workspace = ProjectAnalysisWorkspace(
            storyMoscowRatings = mapOf(
                "US-01" to MoSCoWPriority.MUST_HAVE,
                "US-02" to MoSCoWPriority.MUST_HAVE,
                "US-03" to MoSCoWPriority.SHOULD_HAVE
            ),
            riskAndAssumptionNote = "Assumes barcode scanners operate offline during depot dead zones.",
            isRequirementsConfirmed = true,
            completedLifecycleSteps = strategyProcessIds
        )
        val project = base.copy(analysisWorkspace = workspace)

        val snapshot = JobReadyRoadmapEngine.evaluate(
            projects = listOf(project),
            quizAttempts = emptyList(),
            totalXp = 0, // Level 1 -> Stage 1 remains incomplete
            unlockedMilestoneLevels = emptyList(),
            activeProjectId = project.id
        )

        val stage1 = snapshot.stages[0]
        val stage3 = snapshot.stages[2]
        val stage4 = snapshot.stages[3]

        assertEquals(RoadmapStageStatus.ACTIVE, stage1.status)
        assertEquals(RoadmapStageId.FOUNDATIONS, snapshot.currentStageId)

        assertEquals(RoadmapStageStatus.LOCKED, stage3.status)
        assertEquals(100, stage3.percent)
        assertTrue(stage3.checkpoints.all { it.isCompleted })

        assertEquals(RoadmapStageStatus.LOCKED, stage4.status)
        assertTrue(stage4.percent > 0)
        assertTrue(snapshot.overallReadinessPercent > 0)
    }

    @Test
    fun projectDeletion_dropsProjectProgressWhilePreservingDurableXpBadgesAndQuizzes() {
        val project = buildRichProject(id = "p-del")
        val quizzes = listOf(
            QuizAttempt(
                id = "q-del-1",
                projectId = project.id,
                projectTitle = project.title,
                score = 4,
                totalQuestions = 5,
                xpEarned = 120
            ),
            QuizAttempt(
                id = "q-del-2",
                projectId = project.id,
                projectTitle = project.title,
                score = 5,
                totalQuestions = 5,
                xpEarned = 150
            )
        )
        val level10Xp = MilestoneProgression.xpRequiredForLevel(10)

        val beforeDelete = JobReadyRoadmapEngine.evaluate(
            projects = listOf(project),
            quizAttempts = quizzes,
            totalXp = level10Xp,
            unlockedMilestoneLevels = listOf(10),
            activeProjectId = project.id
        )
        assertEquals(4, beforeDelete.completedStageCount)
        assertEquals(RoadmapStageId.PORTFOLIO_READINESS, beforeDelete.currentStageId)

        // Delete the project while keeping durable account XP, unlocked badges, and quiz attempts
        val afterDelete = JobReadyRoadmapEngine.evaluate(
            projects = emptyList(),
            quizAttempts = quizzes,
            totalXp = level10Xp,
            unlockedMilestoneLevels = listOf(10),
            activeProjectId = null
        )

        assertTrue(afterDelete.overallReadinessPercent < beforeDelete.overallReadinessPercent)
        assertEquals(0, afterDelete.completedStageCount)
        assertEquals(RoadmapStageId.FOUNDATIONS, afterDelete.currentStageId)
        assertEquals(RoadmapStageStatus.ACTIVE, afterDelete.stages[0].status)
        assertFalse(afterDelete.stages[0].checkpoints.first { it.id == "stage1_start_project" }.isCompleted)

        // Durable XP, rank/level, badges, and passed quizzes remain preserved
        assertEquals(level10Xp, afterDelete.totalXp)
        assertTrue(afterDelete.currentLevel >= 10)
        assertEquals(1, afterDelete.earnedBadgeCount)
        assertEquals(2, afterDelete.passedQuizCount)
        assertTrue(afterDelete.stages[0].checkpoints.first { it.id == "stage1_practice_activity" }.isCompleted)
        assertTrue(afterDelete.stages[0].checkpoints.first { it.id == "stage1_reach_level_2" }.isCompleted)
        assertTrue(afterDelete.stages[4].checkpoints.first { it.id == "stage5_two_quizzes_80" }.isCompleted)
        assertTrue(afterDelete.stages[4].checkpoints.first { it.id == "stage5_reach_level_10" }.isCompleted)
        assertFalse(afterDelete.stages[4].checkpoints.first { it.id == "stage5_two_projects_70" }.isCompleted)
    }

    @Test
    fun portfolioReadiness_requiresTwoProjectsAt70TwoQuizzesAt80AndLevel10() {
        val project1 = buildRichProject(id = "p-port-1", title = "Project Alpha")
        val project2 = buildRichProject(id = "p-port-2", title = "Project Beta")
        val quizzesTwoPassed = listOf(
            QuizAttempt(
                id = "q1",
                projectId = project1.id,
                projectTitle = project1.title,
                score = 4,
                totalQuestions = 5,
                xpEarned = 120
            ),
            QuizAttempt(
                id = "q2",
                projectId = project2.id,
                projectTitle = project2.title,
                score = 5,
                totalQuestions = 5,
                xpEarned = 150
            )
        )
        val level10Xp = MilestoneProgression.xpRequiredForLevel(10)
        val level9Xp = (level10Xp - 1).coerceAtLeast(0)

        assertTrue(ProjectProgressEngine.evaluate(project1, quizzesTwoPassed, level10Xp).overallProjectCompletionPercent >= 70)
        assertTrue(ProjectProgressEngine.evaluate(project2, quizzesTwoPassed, level10Xp).overallProjectCompletionPercent >= 70)

        // Case A: Missing Level 10 (Level 9)
        val missingLevel = JobReadyRoadmapEngine.evaluate(
            projects = listOf(project1, project2),
            quizAttempts = quizzesTwoPassed,
            totalXp = level9Xp,
            unlockedMilestoneLevels = emptyList(),
            activeProjectId = project1.id
        )
        assertEquals(RoadmapStageStatus.ACTIVE, missingLevel.stages[4].status)
        assertEquals(4, missingLevel.completedStageCount)
        assertFalse(missingLevel.stages[4].checkpoints.first { it.id == "stage5_reach_level_10" }.isCompleted)

        // Case B: Missing 2nd 70%+ project
        val missingSecondProject = JobReadyRoadmapEngine.evaluate(
            projects = listOf(project1),
            quizAttempts = quizzesTwoPassed,
            totalXp = level10Xp,
            unlockedMilestoneLevels = listOf(10),
            activeProjectId = project1.id
        )
        assertEquals(RoadmapStageStatus.ACTIVE, missingSecondProject.stages[4].status)
        assertFalse(missingSecondProject.stages[4].checkpoints.first { it.id == "stage5_two_projects_70" }.isCompleted)

        // Case C: Missing 2nd 80%+ quiz (2nd quiz is 75%, which is < 80%)
        val onePassedOneFailedQuiz = listOf(
            QuizAttempt(
                id = "q1",
                projectId = project1.id,
                projectTitle = project1.title,
                score = 4,
                totalQuestions = 5,
                xpEarned = 120
            ),
            QuizAttempt(
                id = "q2",
                projectId = project2.id,
                projectTitle = project2.title,
                score = 3,
                totalQuestions = 4,
                xpEarned = 60
            )
        )
        val missingSecondQuiz = JobReadyRoadmapEngine.evaluate(
            projects = listOf(project1, project2),
            quizAttempts = onePassedOneFailedQuiz,
            totalXp = level10Xp,
            unlockedMilestoneLevels = listOf(10),
            activeProjectId = project1.id
        )
        assertEquals(1, missingSecondQuiz.passedQuizCount)
        assertEquals(RoadmapStageStatus.ACTIVE, missingSecondQuiz.stages[4].status)
        assertFalse(missingSecondQuiz.stages[4].checkpoints.first { it.id == "stage5_two_quizzes_80" }.isCompleted)

        // Case D: All three Stage 5 criteria + Stages 1-4 satisfied
        val complete = JobReadyRoadmapEngine.evaluate(
            projects = listOf(project1, project2),
            quizAttempts = quizzesTwoPassed,
            totalXp = level10Xp,
            unlockedMilestoneLevels = listOf(10),
            activeProjectId = project1.id
        )
        assertEquals(5, complete.completedStageCount)
        assertEquals(100, complete.overallReadinessPercent)
        complete.stages.forEach { stage ->
            assertEquals(RoadmapStageStatus.COMPLETED, stage.status)
            assertEquals(100, stage.percent)
        }
    }

    @Test
    fun engineSafety_doesNotMutateInputsAndHandlesNegativeXpZeroQuestionQuizzesSafely() {
        val storyList = mutableListOf(
            UserStory(
                id = "s-safe-1",
                code = "US-01",
                title = "Safe Story",
                description = "Check immutability.",
                acceptanceCriteria = listOf("AC 1"),
                column = KanbanColumn.BACKLOG
            )
        )
        val project = BAProject(
            id = "p-safe",
            title = "Safe Project",
            companyName = "SafeCorp",
            domain = "SaaS",
            summary = "Safety check.",
            businessGoal = "Verify pure evaluation.",
            constraints = listOf("No mutation"),
            keyMetrics = listOf("100% pure"),
            userStories = storyList,
            analysisWorkspace = ProjectAnalysisWorkspace(
                problemStatementNote = "   ",
                riskAndAssumptionNote = "\t\n"
            )
        )
        val projectsInput = mutableListOf(project)
        val quizzesInput = mutableListOf(
            QuizAttempt(
                id = "q-zero",
                projectId = project.id,
                projectTitle = project.title,
                score = 5,
                totalQuestions = 0,
                xpEarned = 0
            ),
            QuizAttempt(
                id = "q-neg",
                projectId = project.id,
                projectTitle = project.title,
                score = -3,
                totalQuestions = 5,
                xpEarned = 0
            )
        )
        val unlockedInput = mutableListOf(10, 999)

        val snapshot = JobReadyRoadmapEngine.evaluate(
            projects = projectsInput,
            quizAttempts = quizzesInput,
            totalXp = -500,
            unlockedMilestoneLevels = unlockedInput,
            activeProjectId = "non-existent-id"
        )

        // Inputs must remain completely untouched
        assertEquals(1, projectsInput.size)
        assertEquals(1, storyList.size)
        assertEquals(2, quizzesInput.size)
        assertEquals(listOf(10, 999), unlockedInput)

        // Bounds and edge guards
        assertEquals(0, snapshot.totalXp)
        assertEquals(1, snapshot.currentLevel)
        assertEquals(0, snapshot.passedQuizCount)
        assertEquals(1, snapshot.earnedBadgeCount) // 999 ignored; only valid MilestoneProgression badge 10 counted
        assertTrue(snapshot.overallReadinessPercent in 0..100)
        assertTrue(snapshot.overallReadinessFraction in 0f..1f)
        snapshot.stages.forEach { stage ->
            assertTrue(stage.percent in 0..100)
            assertTrue(stage.progressFraction in 0f..1f)
        }
        // Blank notes must not count as completed Stage 2 problem note or Stage 3 risk note
        assertFalse(snapshot.stages[1].checkpoints.first { it.id == "stage2_problem_statement_note" }.isCompleted)
        assertFalse(snapshot.stages[2].checkpoints.first { it.id == "stage3_risk_and_assumption_note" }.isCompleted)
    }

    @Test
    fun stage5_distinguishesEarnedCriteriaFromLockStatus_whilePreservingPriorXpAndQuizzes() {
        val level10Xp = MilestoneProgression.xpRequiredForLevel(10)
        val incompleteProject = BAProject(
            id = "p-partial",
            title = "In-Progress Onboarding",
            companyName = "FinBridge",
            domain = "Fintech",
            summary = "Early stage project.",
            businessGoal = "Cut verification delays.",
            constraints = listOf("KYC compliance"),
            keyMetrics = listOf("Verification < 2m"),
            userStories = sampleStories("partial", column = KanbanColumn.BACKLOG)
        )
        val twoPassedQuizzes = listOf(
            QuizAttempt(id = "q-prev-1", projectId = "old-p1", projectTitle = "Prior 1", score = 4, totalQuestions = 5, xpEarned = 120),
            QuizAttempt(id = "q-prev-2", projectId = "old-p2", projectTitle = "Prior 2", score = 5, totalQuestions = 5, xpEarned = 150)
        )

        val snapshot = JobReadyRoadmapEngine.evaluate(
            projects = listOf(incompleteProject),
            quizAttempts = twoPassedQuizzes,
            totalXp = level10Xp,
            unlockedMilestoneLevels = listOf(10),
            activeProjectId = incompleteProject.id
        )

        val stage5 = snapshot.stages[4]
        assertEquals(RoadmapStageStatus.LOCKED, stage5.status)
        assertFalse(stage5.isUnlocked)
        assertEquals(2, stage5.earnedCriteriaCount)
        assertEquals(4, stage5.totalCriteriaCount)
        assertEquals(50, stage5.percent)
        assertTrue(stage5.checkpoints.first { it.id == "stage5_two_quizzes_80" }.isCompleted)
        assertTrue(stage5.checkpoints.first { it.id == "stage5_reach_level_10" }.isCompleted)
        assertFalse(stage5.checkpoints.first { it.id == "stage5_practical_competency" }.isCompleted)

        // Prior durable credit must remain intact while earlier Stages 2-4 stay incomplete
        assertEquals(level10Xp, snapshot.totalXp)
        assertEquals(2, snapshot.passedQuizCount)
        assertEquals(1, snapshot.earnedBadgeCount)
        assertTrue(snapshot.totalEarnedCriteriaCount > 0)
        assertEquals(1, snapshot.completedStageCount)
        assertEquals(RoadmapStageId.DISCOVERY, snapshot.currentStageId)
        assertEquals(RoadmapStageStatus.ACTIVE, snapshot.stages[1].status)
        assertEquals(RoadmapStageStatus.LOCKED, snapshot.stages[2].status)
        assertEquals(RoadmapStageStatus.LOCKED, snapshot.stages[3].status)
    }

    @Test
    fun stage5_practicalCompetencyAssessesQualityGatesAndBaDecisionJudgementBeyondCounts() {
        val level10Xp = MilestoneProgression.xpRequiredForLevel(10)
        val baseWithoutQa = buildRichProject(id = "p-gate-check", storyColumn = KanbanColumn.DONE)
            .let { rich ->
                // Remove QA sign-off and record an incorrect BA lifecycle decision
                val steps = BALifecycleEngine.buildStepsForProject(rich)
                val firstStep = steps.first()
                val wrongIndex = firstStep.decisionChallenge.options.indexOfFirst { !it.isBestBaChoice }
                val chatsNoQa = rich.chatsByPersona.filterKeys { it != StakeholderPersona.QA_TESTER.name }
                rich.copy(
                    chatsByPersona = chatsNoQa,
                    analysisWorkspace = rich.analysisWorkspace.copy(
                        lifecycleDecisionAnswers = mapOf(firstStep.id to wrongIndex)
                    )
                )
            }

        val quizzes = listOf(
            QuizAttempt(id = "q-comp-1", projectId = baseWithoutQa.id, projectTitle = baseWithoutQa.title, score = 4, totalQuestions = 5, xpEarned = 120),
            QuizAttempt(id = "q-comp-2", projectId = baseWithoutQa.id, projectTitle = baseWithoutQa.title, score = 5, totalQuestions = 5, xpEarned = 150)
        )

        val blockedCompetency = JobReadyRoadmapEngine.evaluate(
            projects = listOf(baseWithoutQa),
            quizAttempts = quizzes,
            totalXp = level10Xp,
            unlockedMilestoneLevels = listOf(10),
            activeProjectId = baseWithoutQa.id
        )
        assertFalse(
            blockedCompetency.stages[4].checkpoints.first { it.id == "stage5_practical_competency" }.isCompleted
        )
        assertEquals(0, blockedCompetency.practicalCompetency.decisionJudgmentPercent)
        assertEquals(0, blockedCompetency.practicalCompetency.qualityGatedProjectsCount)

        // Restore QA sign-off and select the best BA decision option
        val verifiedProject = buildRichProject(id = "p-gate-verified", storyColumn = KanbanColumn.DONE).let { rich ->
            val firstRichStep = BALifecycleEngine.buildStepsForProject(rich).first()
            val richBestIdx = firstRichStep.decisionChallenge.options.indexOfFirst { it.isBestBaChoice }
            rich.copy(
                analysisWorkspace = rich.analysisWorkspace.copy(
                    lifecycleDecisionAnswers = mapOf(firstRichStep.id to richBestIdx)
                )
            )
        }

        val passedCompetency = JobReadyRoadmapEngine.evaluate(
            projects = listOf(verifiedProject),
            quizAttempts = quizzes,
            totalXp = level10Xp,
            unlockedMilestoneLevels = listOf(10),
            activeProjectId = verifiedProject.id
        )
        assertTrue(
            passedCompetency.stages[4].checkpoints.first { it.id == "stage5_practical_competency" }.isCompleted
        )
        assertEquals(100, passedCompetency.practicalCompetency.decisionJudgmentPercent)
        assertEquals(100, passedCompetency.practicalCompetency.governanceQualityPercent)
        assertEquals(100, passedCompetency.practicalCompetency.deliverableEvidencePercent)
        assertEquals(1, passedCompetency.practicalCompetency.qualityGatedProjectsCount)
        assertTrue(passedCompetency.practicalCompetency.overallCompetencyPercent >= 90)
    }
}
