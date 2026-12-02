package com.example

import com.example.data.model.BAProject
import com.example.data.model.ChatMessage
import com.example.data.model.KanbanColumn
import com.example.data.model.MessageSender
import com.example.data.model.ProjectAnalysisWorkspace
import com.example.data.model.StakeholderPersona
import com.example.data.model.StoryPriority
import com.example.data.model.UserStory
import com.example.ui.components.ProjectMilestonePhase
import com.example.ui.components.calculateProjectMilestones
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MilestoneProgressCalculatorTest {

    private fun baseProject(
        stories: List<UserStory> = listOf(
            UserStory(
                id = "u1",
                code = "US-01",
                title = "Core Checkout Flow",
                description = "As a shopper, I want fast checkout.",
                acceptanceCriteria = listOf("Given cart, When pay tapped, Then charge card"),
                priority = StoryPriority.HIGH,
                storyPoints = 5,
                column = KanbanColumn.BACKLOG
            )
        ),
        chatsByPersona: Map<String, List<ChatMessage>> = emptyMap(),
        roundtableMessages: List<ChatMessage> = emptyList(),
        analysisWorkspace: ProjectAnalysisWorkspace = ProjectAnalysisWorkspace()
    ): BAProject = BAProject(
        id = "proj-ms-1",
        title = "PayPulse Checkout",
        companyName = "PayPulse",
        domain = "Fintech",
        summary = "Modernize checkout conversion.",
        businessGoal = "Reduce abandonment by 20%",
        constraints = listOf("PCI-DSS Level 1"),
        keyMetrics = listOf("20% lower abandonment"),
        userStories = stories,
        chatsByPersona = chatsByPersona,
        roundtableMessages = roundtableMessages,
        analysisWorkspace = analysisWorkspace
    )

    @Test
    fun freshProject_startsAtZeroAndRecommendsRequirements() {
        val snapshot = calculateProjectMilestones(baseProject())

        assertEquals(0, snapshot.overallPercent)
        assertEquals(0, snapshot.completedMilestonesCount)
        assertEquals("Kickoff Ready", snapshot.achievementLabel)
        assertEquals(ProjectMilestonePhase.REQUIREMENTS, snapshot.activeRecommendedPhase)
        assertEquals(3, snapshot.milestones.size)
        assertTrue(snapshot.milestones.all { !it.isCompleted })
        assertEquals("req_discovery", snapshot.milestones[0].nextIncompleteCheckpoint?.id)
    }

    @Test
    fun completingRequirementsDesignAndTesting_progressesThroughAllThreeMilestonesToMastery() {
        // 1. Complete Requirements: Discovery interview + pinned decision + >=2 AC + Baseline approved
        val reqBeforeBaseline = baseProject(
            stories = listOf(
                UserStory(
                    id = "u1",
                    code = "US-01",
                    title = "Core Checkout Flow",
                    description = "As a shopper, I want fast checkout.",
                    acceptanceCriteria = listOf(
                        "Given valid card, When pay tapped, Then order confirms",
                        "Given declined card, When pay tapped, Then show retry prompt"
                    ),
                    priority = StoryPriority.HIGH,
                    storyPoints = 5,
                    column = KanbanColumn.BACKLOG
                )
            ),
            roundtableMessages = listOf(
                ChatMessage(
                    sender = MessageSender.STAKEHOLDER,
                    personaKey = StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                    text = "20% lower checkout abandonment is our target.",
                    isDecisionPinned = true
                )
            )
        )
        assertFalse(calculateProjectMilestones(reqBeforeBaseline).milestones[0].isCompleted)

        val reqCompleteProject = reqBeforeBaseline.copy(
            analysisWorkspace = ProjectAnalysisWorkspace(isRequirementsConfirmed = true)
        )
        val afterReq = calculateProjectMilestones(reqCompleteProject)
        assertTrue(afterReq.milestones[0].isCompleted)
        assertFalse(afterReq.milestones[1].isCompleted)
        assertEquals(1, afterReq.completedMilestonesCount)
        assertEquals("Requirements Certified", afterReq.achievementLabel)
        assertEquals(ProjectMilestonePhase.DESIGN, afterReq.activeRecommendedPhase)

        // 2. Complete Design: Dev consultation + story moved to QA Review
        val designCompleteProject = reqCompleteProject.copy(
            userStories = reqCompleteProject.userStories.map { it.copy(column = KanbanColumn.QA_REVIEW) },
            chatsByPersona = mapOf(
                StakeholderPersona.SOFTWARE_DEVELOPER.name to listOf(
                    ChatMessage(
                        sender = MessageSender.STAKEHOLDER,
                        personaKey = StakeholderPersona.SOFTWARE_DEVELOPER.name,
                        text = "Tokenized Stripe webhook flow is verified."
                    )
                )
            )
        )
        val afterDesign = calculateProjectMilestones(designCompleteProject)
        assertTrue(afterDesign.milestones[1].isCompleted)
        assertFalse(afterDesign.milestones[2].isCompleted)
        assertEquals(2, afterDesign.completedMilestonesCount)
        assertEquals("Design & Build Aligned", afterDesign.achievementLabel)
        assertEquals(ProjectMilestonePhase.TESTING, afterDesign.activeRecommendedPhase)

        // 3. Complete Testing: QA consultation + all stories Done
        val allCompleteProject = designCompleteProject.copy(
            userStories = designCompleteProject.userStories.map { it.copy(column = KanbanColumn.DONE) },
            roundtableMessages = designCompleteProject.roundtableMessages + ChatMessage(
                sender = MessageSender.STAKEHOLDER,
                personaKey = StakeholderPersona.QA_TESTER.name,
                text = "All negative card scenarios passed regression."
            )
        )
        val afterTesting = calculateProjectMilestones(allCompleteProject)
        assertEquals(100, afterTesting.overallPercent)
        assertEquals(3, afterTesting.completedMilestonesCount)
        assertEquals("BA Milestone Master", afterTesting.achievementLabel)
        assertTrue(afterTesting.milestones.all { it.isCompleted })
    }
}
