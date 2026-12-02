package com.example

import com.example.data.model.BAAnalysisEngine
import com.example.data.model.BAGovernanceValidator
import com.example.data.model.BAProject
import com.example.data.model.ChatMessage
import com.example.data.model.KanbanColumn
import com.example.data.model.MessageSender
import com.example.data.model.MoSCoWPriority
import com.example.data.model.ProjectAnalysisWorkspace
import com.example.data.model.ProjectProgressEngine
import com.example.data.model.ProjectStateValidator
import com.example.data.model.ProjectSummaryGenerator
import com.example.data.model.ProjectXpLedger
import com.example.data.model.QuizAttempt
import com.example.data.model.RequirementReviewStatus
import com.example.data.model.StakeholderPersona
import com.example.data.model.StoryPriority
import com.example.data.model.UserStory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 1 Core Foundation regression suite validating:
 * - BUG-001: Requirements cannot be formally approved before stakeholder discovery
 * - BUG-002 & BUG-021: Unified progress calculation & Sprint Progress vs. Velocity labeling
 * - BUG-003 / BUG-004 / BUG-005 / BUG-008: Shared project context & validation
 * - BUG-006: Idempotent XP ledger preventing duplicate XP farming
 * - BUG-007: Actionable quality gate blocker explanations
 * - BUG-013: Versioned requirement status change history
 */
class CoreFoundationPhase1Test {

    private fun baseProject(
        workspace: ProjectAnalysisWorkspace = ProjectAnalysisWorkspace(),
        chats: Map<String, List<ChatMessage>> = emptyMap(),
        stories: List<UserStory> = listOf(
            UserStory(
                id = "story-1",
                code = "US-01",
                title = "Fast Checkout Retry",
                description = "As a shopper, I want automatic retry on failed cards.",
                acceptanceCriteria = listOf("Given timeout, when retry clicked, then idempotency key reused"),
                priority = StoryPriority.HIGH,
                storyPoints = 5,
                column = KanbanColumn.BACKLOG
            ),
            UserStory(
                id = "story-2",
                code = "US-02",
                title = "Payment Audit Log",
                description = "As finance ops, I want traceable payment logs.",
                acceptanceCriteria = listOf(
                    "Given payment event, when stored, then timestamp is immutable",
                    "Given PII field, when logged, then PAN is masked"
                ),
                priority = StoryPriority.MEDIUM,
                storyPoints = 3,
                column = KanbanColumn.DONE
            )
        )
    ): BAProject = BAProject(
        id = "proj-phase1-test",
        title = "Checkout Reliability Upgrade",
        companyName = "NovaCart",
        domain = "E-Commerce",
        summary = "Reduce payment drop-offs during flash sales.",
        businessGoal = "Cut checkout payment failures by 45% before Q4 peak.",
        constraints = listOf("PCI-DSS Level 1 compliance", "Sub-200ms gateway timeout budget"),
        keyMetrics = listOf("Payment failure rate < 1.2%", "Checkout conversion +8%"),
        userStories = stories,
        chatsByPersona = chats,
        analysisWorkspace = workspace
    )

    @Test
    fun bug001_requirementsBaselineBlockedUntilStakeholderDiscoveryOccurs() {
        val allIds = BAAnalysisEngine.buildRequirementItems(baseProject()).map { it.id }
        val reviewedWorkspace = ProjectAnalysisWorkspace(
            requirementStatuses = allIds.associateWith { RequirementReviewStatus.CONFIRMED },
            storyMoscowRatings = mapOf("US-01" to MoSCoWPriority.MUST_HAVE, "US-02" to MoSCoWPriority.SHOULD_HAVE),
            problemStatementNote = "Peak flash sale traffic triggers unhandled gateway timeouts.",
            riskAndAssumptionNote = "PCI compliance prohibits logging raw card details."
        )

        val noDiscoveryProject = baseProject(workspace = reviewedWorkspace)
        val blockedSnapshot = BAAnalysisEngine.evaluateProgress(noDiscoveryProject)
        assertFalse("Baseline must stay blocked before any stakeholder discovery", blockedSnapshot.isReadyToConfirmBaseline)
        assertFalse(blockedSnapshot.hasStakeholderDiscovery)
        assertTrue(blockedSnapshot.missingSteps.any { it.contains("Interview at least 1 stakeholder", ignoreCase = true) })

        // Add stakeholder discovery exchange
        val withDiscovery = noDiscoveryProject.copy(
            chatsByPersona = mapOf(
                StakeholderPersona.BUSINESS_STAKEHOLDER.name to listOf(
                    ChatMessage(
                        sender = MessageSender.STAKEHOLDER,
                        personaKey = StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                        text = "Q4 peak conversion is our top board metric."
                    )
                )
            )
        )
        val readySnapshot = BAAnalysisEngine.evaluateProgress(withDiscovery)
        assertTrue(readySnapshot.hasStakeholderDiscovery)
        assertTrue(readySnapshot.isReadyToConfirmBaseline)
    }

    @Test
    fun bug002And021_unifiedProgressEngineIsBoundedConsistentAndSeparatesSprintProgressFromVelocity() {
        val chats = mapOf(
            StakeholderPersona.BUSINESS_STAKEHOLDER.name to listOf(
                ChatMessage(
                    sender = MessageSender.STAKEHOLDER,
                    personaKey = StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                    text = "Cut failures below 1.2%.",
                    isDecisionPinned = true,
                    decisionNote = "Target failure rate < 1.2% agreed"
                )
            )
        )
        val project = baseProject(chats = chats)
        val quizAttempts = listOf(
            QuizAttempt(
                projectId = project.id,
                projectTitle = project.title,
                score = 4,
                totalQuestions = 5,
                xpEarned = 120
            )
        )

        val progress = ProjectProgressEngine.evaluate(project, quizAttempts, personalXp = 960)
        val summary = ProjectSummaryGenerator.summarize(project, quizAttempts)

        // Bounded 0..100 checks
        assertTrue(progress.overallProjectCompletionPercent in 0..100)
        assertTrue(progress.lifecycleCompletionPercent in 0..100)
        assertTrue(progress.requirementsReadinessPercent in 0..100)
        assertTrue(progress.stakeholderDiscoveryPercent in 0..100)
        assertTrue(progress.sprintCompletionPercent in 0..100)
        assertTrue(progress.learnerCompetencyPercent in 0..100)

        // Exact consistency with ProjectSummaryGenerator
        assertEquals(progress.overallProjectCompletionPercent, summary.unifiedOverallPercent)
        assertEquals(progress.sprintCompletionPercent, summary.sprintCompletionPercent)
        assertEquals(progress.stakeholderDiscoveryPercent, summary.stakeholderDiscoveryPercent)
        assertEquals(progress.requirementsReadinessPercent, summary.requirementsReadinessPercent)
        assertEquals(progress.lifecycleCompletionPercent, summary.lifecycleCompletionPercent)

        // BUG-021: Sprint Progress label replaces mislabeled Velocity
        assertEquals("Sprint Progress: 3 / 8 SP", progress.sprintPointsLabel)
        assertFalse(progress.sprintPointsLabel.contains("Velocity", ignoreCase = true))

        // Personal XP & User Level cleanly separated from project metrics
        assertEquals(960, progress.personalXp)
        assertTrue(progress.userLevel >= 1)
    }

    @Test
    fun bug006_xpLedgerPreventsDuplicateStoryDoneBaselineChatAndQuizFarming() {
        var ledger = emptyList<String>()

        // 1. Story Done XP awarded strictly once even if story toggled Done <-> QA Review
        val firstDone = ProjectXpLedger.claimSingleEvent(ledger, ProjectXpLedger.storyDoneEvent("story-1"), 40)
        assertEquals(40, firstDone.xpToAward)
        assertFalse(firstDone.wasDuplicate)
        ledger = firstDone.updatedAwardedEventIds

        val secondDone = ProjectXpLedger.claimSingleEvent(ledger, ProjectXpLedger.storyDoneEvent("story-1"), 40)
        assertEquals(0, secondDone.xpToAward)
        assertTrue(secondDone.wasDuplicate)

        // 2. Chat discovery turns capped at MAX_DISCOVERY_XP_TURNS_PER_STAKEHOLDER
        var chatXpTotal = 0
        repeat(6) {
            val claim = ProjectXpLedger.claimNextCappedSlot(
                existingEventIds = ledger,
                maxSlots = ProjectXpLedger.MAX_DISCOVERY_XP_TURNS_PER_STAKEHOLDER,
                xpAmount = 5,
                eventIdFactory = { slot -> ProjectXpLedger.chatTurnEvent(StakeholderPersona.BUSINESS_STAKEHOLDER, slot) }
            )
            chatXpTotal += claim.xpToAward
            ledger = claim.updatedAwardedEventIds
        }
        assertEquals(15, chatXpTotal)

        // 3. Quiz retakes award delta improvement only — never duplicate XP
        val firstQuiz = ProjectXpLedger.claimQuizImprovementXp(ledger, correctCount = 3, totalQuestions = 5)
        assertEquals(90, firstQuiz.xpToAward)
        ledger = firstQuiz.updatedAwardedEventIds

        val sameScoreRetake = ProjectXpLedger.claimQuizImprovementXp(ledger, correctCount = 3, totalQuestions = 5)
        assertEquals(0, sameScoreRetake.xpToAward)
        assertTrue(sameScoreRetake.wasDuplicate)

        val improvedRetake = ProjectXpLedger.claimQuizImprovementXp(ledger, correctCount = 5, totalQuestions = 5)
        // 2 additional correct answers (60 XP) + first-time perfect bonus (50 XP) = 110 XP
        assertEquals(110, improvedRetake.xpToAward)
        ledger = improvedRetake.updatedAwardedEventIds

        val repeatPerfect = ProjectXpLedger.claimQuizImprovementXp(ledger, correctCount = 5, totalQuestions = 5)
        assertEquals(0, repeatPerfect.xpToAward)
    }

    @Test
    fun bug007_blockedQualityGateReturnsDetailedActionableExplanations() {
        val project = baseProject()
        val storyMissingAc = project.userStories.first { it.code == "US-01" }

        val result = BAGovernanceValidator.validateTransition(project, storyMissingAc, KanbanColumn.IN_PROGRESS)
        assertFalse(result.isAllowed)
        assertEquals(2, result.unmetRequirements.size)

        result.unmetRequirements.forEach { req ->
            assertTrue(req.whyBlocked.isNotBlank())
            assertTrue(req.missingArtifact.isNotBlank())
            assertTrue(req.howToImprove.isNotBlank())
            assertNotNull(req.recommendedStakeholder)
        }
    }

    @Test
    fun bug003_005_008_013_validatorChecksInputsBuildsSharedAiContextAndTracksRequirementHistory() {
        val project = baseProject(
            chats = mapOf(
                StakeholderPersona.SOFTWARE_DEVELOPER.name to listOf(
                    ChatMessage(
                        sender = MessageSender.STAKEHOLDER,
                        personaKey = StakeholderPersona.SOFTWARE_DEVELOPER.name,
                        text = "Idempotency keys are mandatory for retries.",
                        isDecisionPinned = true,
                        decisionNote = "Use UUID idempotency keys on all payment retries"
                    )
                )
            )
        )

        // Project & story validation
        assertTrue(ProjectStateValidator.validateProject(project).isValid)
        assertFalse(ProjectStateValidator.validateUserStoryInput("  ", "", 5).isValid)
        assertFalse(ProjectStateValidator.validateUserStoryInput("Valid Title", "", 0).isValid)
        assertTrue(ProjectStateValidator.validateUserStoryInput("Retry Payment Flow", "As a user...", 3).isValid)

        // AI reply sanitization
        assertNull(ProjectStateValidator.sanitizeAiReply("   "))
        assertEquals("Helpful BA tip", ProjectStateValidator.sanitizeAiReply("  Helpful BA tip\u0000 "))

        // Shared AI context includes pinned stakeholder decisions, KPIs, and synchronized progress
        val aiContext = ProjectStateValidator.buildSharedProjectContext(project)
        assertTrue(aiContext.contains("NovaCart"))
        assertTrue(aiContext.contains("Use UUID idempotency keys on all payment retries"))
        assertTrue(aiContext.contains("Sprint Progress: 3 / 8 SP"))
        assertTrue(aiContext.contains("Payment failure rate < 1.2%"))

        // BUG-013: Requirement version history increments cleanly
        val h1 = ProjectStateValidator.appendRequirementHistory(
            existingHistory = emptyList(),
            requirementId = "goal",
            previousStatus = RequirementReviewStatus.PENDING,
            newStatus = RequirementReviewStatus.NEEDS_CLARIFICATION,
            note = "Need board KPI confirmation"
        )
        val h2 = ProjectStateValidator.appendRequirementHistory(
            existingHistory = h1,
            requirementId = "goal",
            previousStatus = RequirementReviewStatus.NEEDS_CLARIFICATION,
            newStatus = RequirementReviewStatus.VALIDATED,
            actor = "Learner BA + Stakeholder",
            note = "Confirmed with Elena"
        )
        assertEquals(2, h2.size)
        assertEquals(1, h2[0].version)
        assertEquals(2, h2[1].version)
        assertEquals("VALIDATED", h2[1].newStatus)
    }
}
