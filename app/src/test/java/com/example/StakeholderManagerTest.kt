package com.example

import com.example.data.model.BAProject
import com.example.data.model.ChatMessage
import com.example.data.model.KanbanColumn
import com.example.data.model.MessageSender
import com.example.data.model.MoSCoWPriority
import com.example.data.model.ProjectAnalysisWorkspace
import com.example.data.model.RequirementReviewStatus
import com.example.data.model.StakeholderPersona
import com.example.data.model.StoryPriority
import com.example.data.model.UserStory
import com.example.viewmodel.ProjectPhase
import com.example.viewmodel.QuestionQuality
import com.example.viewmodel.RapportTier
import com.example.viewmodel.RequirementGatheringIntent
import com.example.viewmodel.StakeholderManager
import com.example.viewmodel.StakeholderPhaseStateMachine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StakeholderManagerTest {

    private fun sampleProject(
        id: String = "proj-fintech-101",
        domain: String = "FinTech",
        difficultyTier: Int = 2,
        workspace: ProjectAnalysisWorkspace = ProjectAnalysisWorkspace(),
        chats: Map<String, List<ChatMessage>> = emptyMap()
    ): BAProject = BAProject(
        id = id,
        title = "Instant Merchant Settlement Portal",
        companyName = "PayBridge Financial",
        domain = domain,
        summary = "Modernize merchant payout reconciliation with real-time dispute tracking.",
        businessGoal = "Cut payout reconciliation cycle from 48 hours to under 2 hours.",
        constraints = listOf(
            "PCI-DSS Level 1 audit logging on every payout adjustment",
            "Zero downtime migration from legacy COBOL ledger"
        ),
        keyMetrics = listOf(
            "95% payouts settled within 2 hours",
            "Reduce support tickets by 40%"
        ),
        userStories = listOf(
            UserStory(
                id = "s1",
                code = "US-01",
                title = "Real-time payout ledger view",
                description = "As a merchant, I want live payout statuses so I can reconcile funds quickly.",
                acceptanceCriteria = listOf(
                    "Given a settled batch, when the merchant opens the ledger, then status updates within 5 seconds.",
                    "Given a failed transfer, when viewing details, then an explicit error reason and retry timestamp appear."
                ),
                priority = StoryPriority.HIGH,
                storyPoints = 5,
                column = KanbanColumn.BACKLOG
            ),
            UserStory(
                id = "s2",
                code = "US-02",
                title = "Dispute evidence upload",
                description = "As a finance ops agent, I want to attach PDF invoices to disputes.",
                acceptanceCriteria = listOf(
                    "Given a valid PDF under 10MB, when uploaded, then it links to the dispute ID."
                ),
                priority = StoryPriority.MEDIUM,
                storyPoints = 3,
                column = KanbanColumn.BACKLOG
            )
        ),
        chatsByPersona = chats,
        difficultyTier = difficultyTier,
        analysisWorkspace = workspace
    )

    @Test
    fun assignProfiles_givesEveryStakeholderAUniqueArchetypePerProject() {
        val manager = StakeholderManager()
        val project = sampleProject()

        val profiles = manager.assignProfiles(project, ProjectPhase.DISCOVERY)

        assertEquals(StakeholderPersona.entries.size, profiles.size)
        val distinctArchetypes = profiles.values.map { it.archetype }.toSet()
        assertEquals(
            "All 4 stakeholders in the same project must receive distinct behavioral archetypes",
            4,
            distinctArchetypes.size
        )
    }

    @Test
    fun assignProfiles_isDeterministicForSameProjectAndVariesAcrossProjects() {
        val manager = StakeholderManager()
        val projA1 = sampleProject(id = "proj-alpha-01", domain = "Healthcare", difficultyTier = 1)
        val projA2 = sampleProject(id = "proj-alpha-01", domain = "Healthcare", difficultyTier = 1)

        val firstRun = manager.assignProfiles(projA1).mapValues { it.value.archetype }
        val secondRun = manager.assignProfiles(projA2).mapValues { it.value.archetype }
        assertEquals("Same project must always resolve to identical behavioral profiles", firstRun, secondRun)

        // Across a small set of distinct projects, assignments should vary
        val uniqueAssignments = listOf(
            sampleProject(id = "proj-1", domain = "FinTech", difficultyTier = 1),
            sampleProject(id = "proj-2", domain = "HealthTech", difficultyTier = 2),
            sampleProject(id = "proj-3", domain = "Logistics", difficultyTier = 3),
            sampleProject(id = "proj-4", domain = "Retail", difficultyTier = 4),
            sampleProject(id = "proj-5", domain = "EdTech", difficultyTier = 5)
        ).map { p -> manager.assignProfiles(p).mapValues { it.value.archetype } }.toSet()

        assertTrue(
            "Different projects should produce varied stakeholder behavioral profiles",
            uniqueAssignments.size > 1
        )
    }

    @Test
    fun requirementGatheringFeedback_referencesFlaggedNeedsClarificationItemsFromWorkspace() {
        val manager = StakeholderManager()
        val workspace = ProjectAnalysisWorkspace(
            requirementStatuses = mapOf(
                "constraint_0" to RequirementReviewStatus.NEEDS_CLARIFICATION
            )
        )
        val project = sampleProject(workspace = workspace)

        val result = manager.generateRequirementGatheringFeedback(
            project = project,
            persona = StakeholderPersona.SOFTWARE_DEVELOPER,
            phase = ProjectPhase.DISCOVERY,
            history = emptyList(),
            userMessage = "Can you clarify the flagged constraint requirement before I confirm it?",
            referencedStory = null,
            cursor = 0,
            mentorModeEnabled = true
        )

        assertEquals(RequirementGatheringIntent.FLAGGED_CLARIFICATION, result.intent)
        assertTrue(
            "Reply should directly reference the flagged PCI-DSS constraint",
            result.replyText.contains("PCI-DSS", ignoreCase = true)
        )
        val mentorTip = requireNotNull(result.mentorTip)
        assertTrue(
            "Mentor tip should guide user to confirm flagged requirement",
            mentorTip.contains("Workbench", ignoreCase = true) ||
                mentorTip.contains("Confirmed", ignoreCase = true)
        )
    }

    @Test
    fun vaguePrompt_triggersArchetypeSpecificCoachingPushbackAndLowersRapport() {
        val manager = StakeholderManager()
        val project = sampleProject()
        val baseProfile = manager.getProfile(project, StakeholderPersona.BUSINESS_STAKEHOLDER)

        val result = manager.generateRequirementGatheringFeedback(
            project = project,
            persona = StakeholderPersona.BUSINESS_STAKEHOLDER,
            phase = ProjectPhase.DISCOVERY,
            history = emptyList(),
            userMessage = "tell me everything",
            referencedStory = null,
            cursor = 0,
            mentorModeEnabled = true
        )

        assertEquals(QuestionQuality.VAGUE_BROAD, result.questionQuality)
        assertTrue(
            "Vague prompt should reduce live rapport compared to baseline",
            result.profile.rapportScore < baseProfile.rapportScore
        )
        assertTrue(
            "Mentor tip should mention stakeholder's assigned behavioral archetype",
            result.mentorTip!!.contains(result.profile.archetype.label)
        )
    }

    @Test
    fun sharpQuestionsPinnedDecisionsAndConfirmedBaseline_elevateRapportToHighTrust() {
        val manager = StakeholderManager()
        val persona = StakeholderPersona.PRODUCT_OWNER
        val sharpHistory = listOf(
            ChatMessage(sender = MessageSender.USER, personaKey = persona.name, text = "For US-01, is this a Must-Have KPI driver or Phase 2 scope?"),
            ChatMessage(sender = MessageSender.STAKEHOLDER, personaKey = persona.name, text = "US-01 is Must-Have.", isDecisionPinned = true),
            ChatMessage(sender = MessageSender.USER, personaKey = persona.name, text = "How should we prioritize US-02 acceptance criteria under our compliance constraint?"),
            ChatMessage(sender = MessageSender.STAKEHOLDER, personaKey = persona.name, text = "Pin US-02 after US-01.", isDecisionPinned = true),
            ChatMessage(sender = MessageSender.USER, personaKey = persona.name, text = "What trade-off should we document for our MoSCoW baseline?")
        )
        val workspace = ProjectAnalysisWorkspace(
            storyMoscowRatings = mapOf("US-01" to MoSCoWPriority.MUST_HAVE),
            isRequirementsConfirmed = true
        )
        val project = sampleProject(
            workspace = workspace,
            chats = mapOf(persona.name to sharpHistory)
        )

        val profile = manager.getProfile(project, persona, ProjectPhase.REFINEMENT)
        assertEquals(RapportTier.HIGH_TRUST, profile.rapportTier)
        assertTrue("High-trust rapport score should be >= 75", profile.rapportScore >= 75)
    }

    @Test
    fun stateMachineIntegration_producesNonRepeatingContextualRequirementFeedback() {
        val stateMachine = StakeholderPhaseStateMachine()
        val project = sampleProject()

        val turn1 = stateMachine.nextStakeholderResponse(
            project = project,
            persona = StakeholderPersona.QA_TESTER,
            history = emptyList(),
            userMessage = "What acceptance criteria or negative edge cases should we specify for US-01?",
            mentorModeEnabled = true
        )
        val historyAfterTurn1 = listOf(
            ChatMessage(sender = MessageSender.USER, personaKey = StakeholderPersona.QA_TESTER.name, text = "What acceptance criteria or negative edge cases should we specify for US-01?"),
            ChatMessage(sender = MessageSender.STAKEHOLDER, personaKey = StakeholderPersona.QA_TESTER.name, text = turn1.replyText)
        )
        val turn2 = stateMachine.nextStakeholderResponse(
            project = project,
            persona = StakeholderPersona.QA_TESTER,
            history = historyAfterTurn1,
            userMessage = "What acceptance criteria or negative edge cases should we specify for US-01?",
            mentorModeEnabled = true
        )

        assertTrue("Story deep-dive reply must stay grounded in US-01", turn1.replyText.contains("US-01"))
        assertTrue("Second turn must also stay grounded in US-01", turn2.replyText.contains("US-01"))
        assertNotEquals("Consecutive turns should not repeat identical feedback", turn1.replyText, turn2.replyText)
        assertNotNull("Mentor tip should be populated when mentor mode is enabled", turn1.mentorTip)
    }

    @Test
    fun lifecycleCoachingIntents_deliverIntelligentSixPhaseGuidanceAndBoostRapport() {
        val manager = StakeholderManager()
        val stateMachine = StakeholderPhaseStateMachine(manager)
        val baseProject = sampleProject()
        val baseRapport = manager.getProfile(baseProject, StakeholderPersona.BUSINESS_STAKEHOLDER).rapportScore

        val progressedProject = baseProject.copy(
            analysisWorkspace = ProjectAnalysisWorkspace(
                completedLifecycleSteps = listOf("p1_funnel", "p1_five_whys", "p2_stakeholders_raci", "p3_roi_case")
            )
        )
        val boostedRapport = manager.getProfile(progressedProject, StakeholderPersona.BUSINESS_STAKEHOLDER).rapportScore
        assertTrue(
            "Completing BA lifecycle steps must increase stakeholder rapport",
            boostedRapport > baseRapport
        )

        val funnelResult = manager.generateRequirementGatheringFeedback(
            project = progressedProject,
            persona = StakeholderPersona.BUSINESS_STAKEHOLDER,
            phase = ProjectPhase.DISCOVERY,
            history = emptyList(),
            userMessage = "Can we check the funnel drop-off and separate facts from hypotheses using 5 Whys?",
            referencedStory = null,
            cursor = 0,
            mentorModeEnabled = true
        )
        assertEquals(RequirementGatheringIntent.FUNNEL_AND_ROOT_CAUSE, funnelResult.intent)

        val bpmnTurn = stateMachine.nextStakeholderResponse(
            project = progressedProject.copy(
                userStories = progressedProject.userStories.map { it.copy(column = KanbanColumn.IN_PROGRESS) }
            ),
            persona = StakeholderPersona.SOFTWARE_DEVELOPER,
            history = emptyList(),
            userMessage = "Let's review our To-Be BPMN async queue, idempotency key, and retry exception rules.",
            mentorModeEnabled = true
        )
        assertTrue(
            "Developer should provide concrete BPMN/idempotency coaching even during Delivery phase",
            bpmnTurn.replyText.contains("idempotency", ignoreCase = true) ||
                bpmnTurn.replyText.contains("async", ignoreCase = true)
        )

        val adkarTurn = stateMachine.nextStakeholderResponse(
            project = progressedProject,
            persona = StakeholderPersona.BUSINESS_STAKEHOLDER,
            history = emptyList(),
            userMessage = "How should we structure ADKAR adoption, support SOPs, and post-launch KPI benefits ownership?",
            mentorModeEnabled = true
        )
        assertTrue(
            "Business stakeholder should coach on ADKAR, SOPs, or Benefits Owner",
            adkarTurn.replyText.contains("ADKAR", ignoreCase = true) ||
                adkarTurn.replyText.contains("Benefits Owner", ignoreCase = true) ||
                adkarTurn.replyText.contains("SOP", ignoreCase = true)
        )
    }
}

