package com.example

import com.example.data.model.BAAnalysisEngine
import com.example.data.model.BAProject
import com.example.data.model.ConfusionActionTarget
import com.example.data.model.KanbanColumn
import com.example.data.model.MoSCoWPriority
import com.example.data.model.ProjectAnalysisWorkspace
import com.example.data.model.RequirementReviewStatus
import com.example.data.model.StoryPriority
import com.example.data.model.UserStory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BAAnalysisEngineTest {

    private fun sampleProject(
        workspace: ProjectAnalysisWorkspace = ProjectAnalysisWorkspace()
    ): BAProject = BAProject(
        id = "proj-analysis-1",
        title = "Campus Shuttle Tracker",
        companyName = "MetroUni",
        domain = "EdTech",
        summary = "Live GPS shuttle ETAs for students.",
        businessGoal = "Cut average student bus wait time by 40%.",
        constraints = listOf("Must work on 3G networks", "FERPA privacy compliance"),
        keyMetrics = listOf("Wait time reduced 40%", "99.5% uptime"),
        userStories = listOf(
            UserStory(
                id = "s1",
                code = "US-01",
                title = "Live Stop ETA",
                description = "As a student, I want live shuttle ETAs.",
                acceptanceCriteria = listOf("ETA refreshes every 10s"),
                priority = StoryPriority.HIGH,
                storyPoints = 3,
                column = KanbanColumn.BACKLOG
            ),
            UserStory(
                id = "s2",
                code = "US-02",
                title = "Route Delay Alerts",
                description = "As a student, I want alerts for delayed routes.",
                acceptanceCriteria = listOf("Push alert fires when delay > 5m"),
                priority = StoryPriority.MEDIUM,
                storyPoints = 2,
                column = KanbanColumn.BACKLOG
            )
        ),
        analysisWorkspace = workspace
    )

    @Test
    fun buildRequirementItems_includesGoalConstraintsAndStories() {
        val project = sampleProject()
        val items = BAAnalysisEngine.buildRequirementItems(project)
        // 1 goal + 2 constraints + 2 stories = 5 requirement items
        assertEquals(5, items.size)
        assertTrue(items.any { it.category.contains("Goal", ignoreCase = true) || it.category.contains("Objective", ignoreCase = true) })
        assertTrue(items.all { it.clarificationQuestion.isNotBlank() })
    }

    @Test
    fun evaluateProgress_requiresStakeholderDiscoveryAndAnalysisBeforeBaselineLock() {
        val project = sampleProject()
        val initial = BAAnalysisEngine.evaluateProgress(project)
        assertFalse(initial.isReadyToConfirmBaseline)
        assertFalse(initial.hasStakeholderDiscovery)
        assertTrue(initial.missingSteps.isNotEmpty())

        // Mark all requirements reviewed + MoSCoW + analysis notes, but WITHOUT stakeholder discovery yet
        val allIds = BAAnalysisEngine.buildRequirementItems(project).map { it.id }
        val completedWorkspace = ProjectAnalysisWorkspace(
            requirementStatuses = allIds.associateWith { RequirementReviewStatus.CONFIRMED },
            storyMoscowRatings = mapOf(
                "US-01" to MoSCoWPriority.MUST_HAVE,
                "US-02" to MoSCoWPriority.SHOULD_HAVE
            ),
            problemStatementNote = "Students miss classes because shuttle ETAs are invisible.",
            riskAndAssumptionNote = "GPS trackers may drop indoors."
        )
        val withoutDiscovery = BAAnalysisEngine.evaluateProgress(sampleProject(completedWorkspace))
        assertEquals(5, withoutDiscovery.confirmedCount)
        assertEquals(2, withoutDiscovery.ratedStoriesCount)
        assertFalse(withoutDiscovery.isReadyToConfirmBaseline)
        assertTrue(withoutDiscovery.missingSteps.any { it.contains("stakeholder", ignoreCase = true) })

        // Now complete stakeholder discovery interview — baseline becomes ready to approve
        val withStakeholderDiscovery = sampleProject(completedWorkspace).copy(
            chatsByPersona = mapOf(
                com.example.data.model.StakeholderPersona.BUSINESS_STAKEHOLDER.name to listOf(
                    com.example.data.model.ChatMessage(
                        sender = com.example.data.model.MessageSender.USER,
                        personaKey = com.example.data.model.StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                        text = "How will leadership measure wait-time success?"
                    ),
                    com.example.data.model.ChatMessage(
                        sender = com.example.data.model.MessageSender.STAKEHOLDER,
                        personaKey = com.example.data.model.StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                        text = "We measure average bus wait time across peak morning routes."
                    )
                )
            )
        )
        val ready = BAAnalysisEngine.evaluateProgress(withStakeholderDiscovery)
        assertTrue(ready.hasStakeholderDiscovery)
        assertEquals(1, ready.stakeholderDiscoveryCount)
        assertTrue(ready.isReadyToConfirmBaseline)
        assertTrue(ready.missingSteps.isEmpty())
    }

    @Test
    fun buildRecommendedNextStep_guidesUnconfirmedProjectToAnalysisWorkbench() {
        val project = sampleProject()
        val recommended = BAAnalysisEngine.buildRecommendedNextStep(project)
        assertEquals(ConfusionActionTarget.OPEN_ANALYSIS_WORKBENCH, recommended.actionTarget)

        val options = BAAnalysisEngine.buildConfusionOptions(project)
        assertTrue(options.size >= 4)

        val frameworks = BAAnalysisEngine.buildFrameworkTips(project)
        assertEquals(4, frameworks.size)
    }
}
