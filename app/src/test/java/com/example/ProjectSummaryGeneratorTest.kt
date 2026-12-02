package com.example

import com.example.data.model.BAProject
import com.example.data.model.ChatMessage
import com.example.data.model.KanbanColumn
import com.example.data.model.MessageSender
import com.example.data.model.MoSCoWPriority
import com.example.data.model.ProjectAnalysisWorkspace
import com.example.data.model.ProjectSummaryGenerator
import com.example.data.model.QuizAttempt
import com.example.data.model.RequirementReviewStatus
import com.example.data.model.StakeholderPersona
import com.example.data.model.StoryPriority
import com.example.data.model.UserStory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectSummaryGeneratorTest {

    @Test
    fun summarize_completedProjectComputesExecutiveOverviewMilestonesAndDecisions() {
        val project = BAProject(
            id = "proj-hist-1",
            title = "Instant Invoice Reconciliation",
            companyName = "FinPulse",
            domain = "Fintech",
            summary = "Automate vendor invoice matching.",
            businessGoal = "Cut finance close cycle from 8 days to 2 days.",
            constraints = listOf("SOX audit trail required"),
            keyMetrics = listOf("Close cycle under 2 days"),
            difficultyTier = 3,
            difficultyLabel = "Professional",
            userStories = listOf(
                UserStory(
                    id = "s1",
                    code = "US-01",
                    title = "Auto-Match PO Lines",
                    description = "As an accountant, I want auto PO matching.",
                    acceptanceCriteria = listOf("Matches 99% exact totals", "Flags variance > 2%"),
                    priority = StoryPriority.HIGH,
                    storyPoints = 5,
                    column = KanbanColumn.DONE
                ),
                UserStory(
                    id = "s2",
                    code = "US-02",
                    title = "Exception Approval Queue",
                    description = "As a controller, I want an exception queue.",
                    acceptanceCriteria = listOf("Shows variance reason", "Logs approver ID"),
                    priority = StoryPriority.MEDIUM,
                    storyPoints = 3,
                    column = KanbanColumn.DONE
                )
            ),
            chatsByPersona = mapOf(
                StakeholderPersona.BUSINESS_STAKEHOLDER.name to listOf(
                    ChatMessage(
                        sender = MessageSender.USER,
                        personaKey = StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                        text = "What is the compliance requirement?"
                    ),
                    ChatMessage(
                        sender = MessageSender.STAKEHOLDER,
                        personaKey = StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                        text = "Every approval needs an immutable SOX audit entry.",
                        isDecisionPinned = true,
                        decisionNote = "Immutable SOX approval log required for all exceptions"
                    )
                ),
                StakeholderPersona.PRODUCT_OWNER.name to listOf(
                    ChatMessage(
                        sender = MessageSender.USER,
                        personaKey = StakeholderPersona.PRODUCT_OWNER.name,
                        text = "Is PO matching MVP?"
                    )
                )
            ),
            analysisWorkspace = ProjectAnalysisWorkspace(
                requirementStatuses = mapOf(
                    "goal" to RequirementReviewStatus.CONFIRMED,
                    "constraint_0" to RequirementReviewStatus.CONFIRMED,
                    "story_US-01" to RequirementReviewStatus.CONFIRMED,
                    "story_US-02" to RequirementReviewStatus.CONFIRMED
                ),
                storyMoscowRatings = mapOf(
                    "US-01" to MoSCoWPriority.MUST_HAVE,
                    "US-02" to MoSCoWPriority.SHOULD_HAVE
                ),
                problemStatementNote = "Manual spreadsheet matching creates 6-day close delays.",
                riskAndAssumptionNote = "ERP vendor IDs must be normalized before launch.",
                isRequirementsConfirmed = true,
                confirmedAtMillis = 1_700_000_000_000L
            )
        )

        val quizzes = listOf(
            QuizAttempt(
                projectId = "proj-hist-1",
                projectTitle = project.title,
                score = 5,
                totalQuestions = 5,
                xpEarned = 200
            )
        )

        val summary = ProjectSummaryGenerator.summarize(project, quizzes)

        assertEquals("Completed", summary.statusLabel)
        assertEquals(100, summary.overallCompletionPercent)
        assertEquals(2, summary.storiesDone)
        assertEquals(2, summary.storiesTotal)
        assertEquals(8, summary.storyPointsDone)
        assertEquals(2, summary.stakeholdersInterviewedCount)
        assertTrue(summary.requirementsConfirmed)
        assertTrue(summary.pinnedDecisions.any { it.contains("SOX") })
        assertTrue(summary.bestQuizScoreLabel!!.contains("5/5"))
        assertEquals(1, summary.moscowBreakdown[MoSCoWPriority.MUST_HAVE]?.size)
        assertTrue(summary.formattedShareReport.contains("BA PROJECT EXECUTIVE SUMMARY"))
        assertTrue(summary.formattedShareReport.contains("Instant Invoice Reconciliation"))
    }
}
