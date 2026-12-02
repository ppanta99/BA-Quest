package com.example

import com.example.data.model.BAGovernanceValidator
import com.example.data.model.BAProject
import com.example.data.model.ChatMessage
import com.example.data.model.KanbanColumn
import com.example.data.model.MessageSender
import com.example.data.model.StakeholderPersona
import com.example.data.model.StoryPriority
import com.example.data.model.UserStory
import com.example.viewmodel.ProjectPhase
import com.example.viewmodel.StakeholderPhaseStateMachine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StakeholderPhaseStateMachineTest {

    private fun sampleProject(
        stories: List<UserStory> = listOf(
            UserStory(
                id = "s1",
                code = "US-01",
                title = "Real-time traffic anomaly route recalculation",
                description = "As a driver, I want dynamic route updates.",
                acceptanceCriteria = listOf("Given congestion, When detected, Then reroute under 200ms", "Given offline, When drop occurs, Then use cache"),
                priority = StoryPriority.HIGH,
                storyPoints = 5,
                column = KanbanColumn.BACKLOG
            ),
            UserStory(
                id = "s2",
                code = "US-02",
                title = "End-of-day fuel savings report",
                description = "As a manager, I want fuel reports.",
                acceptanceCriteria = listOf("Given shift end, When synced, Then calculate savings", "Given missing logs, When opened, Then warn manager"),
                priority = StoryPriority.LOW,
                storyPoints = 2,
                column = KanbanColumn.BACKLOG
            )
        ),
        chatsByPersona: Map<String, List<ChatMessage>> = emptyMap()
    ): BAProject = BAProject(
        id = "proj-1",
        title = "SmartFleet Dynamic Routing",
        companyName = "LogiNext Global",
        domain = "Logistics",
        summary = "Optimize multi-temperature freight routing across Europe.",
        businessGoal = "Cut last-mile turnaround time by 18%",
        constraints = listOf("Legacy IBM DB2 mainframe integration", "Strict GDPR GPS anonymization"),
        keyMetrics = listOf("18% last-mile turnaround reduction", "99.95% routing service uptime"),
        userStories = stories,
        chatsByPersona = chatsByPersona,
        stakeholderInsights = mapOf(
            StakeholderPersona.BUSINESS_STAKEHOLDER.name to listOf("18% turnaround is mandatory for Q4 budget."),
            StakeholderPersona.PRODUCT_OWNER.name to listOf("US-01 is our #1 MVP vertical slice.")
        )
    )

    @Test
    fun resolvePhase_progressesDeterministicallyThroughAllFivePhases() {
        val stateMachine = StakeholderPhaseStateMachine()

        // Phase 1: Discovery (no interviews, all stories in Backlog)
        val discoveryProject = sampleProject()
        assertEquals(ProjectPhase.DISCOVERY, stateMachine.resolvePhase(discoveryProject))

        // Phase 2: Refinement (after interviewing Business Stakeholder)
        val refinementProject = discoveryProject.copy(
            chatsByPersona = mapOf(
                StakeholderPersona.BUSINESS_STAKEHOLDER.name to listOf(
                    ChatMessage(
                        sender = MessageSender.STAKEHOLDER,
                        personaKey = StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                        text = "18% turnaround reduction is our top KPI."
                    )
                )
            )
        )
        assertEquals(ProjectPhase.REFINEMENT, stateMachine.resolvePhase(refinementProject))

        // Phase 3: Delivery (a story moves into In Progress)
        val deliveryProject = refinementProject.copy(
            userStories = refinementProject.userStories.mapIndexed { idx, s ->
                if (idx == 0) s.copy(column = KanbanColumn.IN_PROGRESS) else s
            }
        )
        assertEquals(ProjectPhase.DELIVERY, stateMachine.resolvePhase(deliveryProject))

        // Phase 4: QA Verification (a story enters QA / Review)
        val qaProject = deliveryProject.copy(
            userStories = deliveryProject.userStories.mapIndexed { idx, s ->
                if (idx == 0) s.copy(column = KanbanColumn.QA_REVIEW) else s
            }
        )
        assertEquals(ProjectPhase.QA_VERIFICATION, stateMachine.resolvePhase(qaProject))

        // Phase 5: Release & Retrospective (all stories Done)
        val releaseProject = qaProject.copy(
            userStories = qaProject.userStories.map { it.copy(column = KanbanColumn.DONE) }
        )
        assertEquals(ProjectPhase.RELEASE_RETROSPECTIVE, stateMachine.resolvePhase(releaseProject))
    }

    @Test
    fun allPhaseAndPersonaCombinations_provideGoalThreeProbesAndPredefinedResponses() {
        val stateMachine = StakeholderPhaseStateMachine()
        val baseProject = sampleProject()

        val projectByPhase = mapOf(
            ProjectPhase.DISCOVERY to baseProject,
            ProjectPhase.REFINEMENT to baseProject.copy(
                chatsByPersona = mapOf(
                    StakeholderPersona.PRODUCT_OWNER.name to listOf(
                        ChatMessage(
                            sender = MessageSender.STAKEHOLDER,
                            personaKey = StakeholderPersona.PRODUCT_OWNER.name,
                            text = "US-01 is MVP."
                        )
                    )
                )
            ),
            ProjectPhase.DELIVERY to baseProject.copy(
                userStories = baseProject.userStories.mapIndexed { i, s ->
                    if (i == 0) s.copy(column = KanbanColumn.IN_PROGRESS) else s
                }
            ),
            ProjectPhase.QA_VERIFICATION to baseProject.copy(
                userStories = baseProject.userStories.mapIndexed { i, s ->
                    if (i == 0) s.copy(column = KanbanColumn.QA_REVIEW) else s
                }
            ),
            ProjectPhase.RELEASE_RETROSPECTIVE to baseProject.copy(
                userStories = baseProject.userStories.map { it.copy(column = KanbanColumn.DONE) }
            )
        )

        for (phase in ProjectPhase.entries) {
            val project = projectByPhase.getValue(phase)
            assertEquals(phase, stateMachine.resolvePhase(project))

            for (persona in StakeholderPersona.entries) {
                val goal = stateMachine.phaseGoalFor(phase, persona)
                assertTrue("Goal blank for $phase/$persona", goal.isNotBlank())

                val probes = stateMachine.recommendedProbesFor(phase, persona)
                assertEquals("Expected 3 probes for $phase/$persona", 3, probes.size)
                assertTrue(probes.all { it.isNotBlank() })

                val turn1 = stateMachine.nextStakeholderResponse(
                    project = project,
                    persona = persona,
                    history = emptyList(),
                    userMessage = probes[0],
                    mentorModeEnabled = true
                )
                assertEquals(phase, turn1.phase)
                assertTrue(turn1.replyText.isNotBlank())
                assertNotNull(turn1.mentorTip)

                val historyAfterTurn1 = listOf(
                    ChatMessage(
                        sender = MessageSender.STAKEHOLDER,
                        personaKey = persona.name,
                        text = turn1.replyText
                    )
                )
                val turn2 = stateMachine.nextStakeholderResponse(
                    project = project,
                    persona = persona,
                    history = historyAfterTurn1,
                    userMessage = "Can you share more details?",
                    mentorModeEnabled = false
                )
                assertEquals(phase, turn2.phase)
                assertTrue(turn2.replyText.isNotBlank())
                assertNotEquals(
                    "Sequential turns should advance predefined responses without repeating immediately",
                    turn1.replyText,
                    turn2.replyText
                )
            }
        }
    }

    @Test
    fun storyCodePrompt_returnsStoryGroundedPhaseReply_andResetClearsCursors() {
        val stateMachine = StakeholderPhaseStateMachine()
        val project = sampleProject()

        val result = stateMachine.nextStakeholderResponse(
            project = project,
            persona = StakeholderPersona.SOFTWARE_DEVELOPER,
            history = emptyList(),
            userMessage = "What are the technical considerations for US-01?",
            mentorModeEnabled = true
        )

        assertTrue(result.replyText.contains("US-01"))
        assertNotNull(result.mentorTip)

        stateMachine.resetProjectCursors(project.id)
        val afterReset = stateMachine.nextStakeholderResponse(
            project = project,
            persona = StakeholderPersona.SOFTWARE_DEVELOPER,
            history = emptyList(),
            userMessage = "Hello",
            mentorModeEnabled = false
        )
        assertTrue(afterReset.replyText.isNotBlank())
    }

    @Test
    fun roundtableOrchestration_routesMentionsRespectsSeatedParticipants_andSatisfiesGovernance() {
        val stateMachine = StakeholderPhaseStateMachine()
        val project = sampleProject()

        // Every phase exposes a non-blank roundtable goal and 3 probes
        for (phase in ProjectPhase.entries) {
            assertTrue(stateMachine.roundtableGoalFor(phase).isNotBlank())
            val probes = stateMachine.roundtableProbesFor(phase)
            assertEquals(3, probes.size)
            assertTrue(probes.all { it.isNotBlank() })
        }

        // @all triggers all 4 seated stakeholders sequentially with mentor tip on final turn
        val allResult = stateMachine.nextRoundtableResponses(
            project = project,
            history = emptyList(),
            userMessage = "@all let's align on MVP scope and technical risks.",
            activeParticipants = StakeholderPersona.entries.toSet(),
            mentorModeEnabled = true
        )
        assertEquals(4, allResult.replies.size)
        assertEquals(StakeholderPersona.entries, allResult.replies.map { it.persona })
        assertTrue(allResult.replies.all { it.replyText.isNotBlank() })
        assertNotNull(allResult.replies.last().mentorTip)

        // Direct @Priya mention routes specifically to Software Developer
        val devMention = stateMachine.nextRoundtableResponses(
            project = project,
            history = emptyList(),
            userMessage = "@Priya what API latency guardrails do we need?",
            activeParticipants = StakeholderPersona.entries.toSet(),
            mentorModeEnabled = false
        )
        assertEquals(listOf(StakeholderPersona.SOFTWARE_DEVELOPER), devMention.replies.map { it.persona })

        // Only seated participants respond when a subset is seated
        val subset = setOf(StakeholderPersona.BUSINESS_STAKEHOLDER, StakeholderPersona.QA_TESTER)
        val subsetResult = stateMachine.nextRoundtableResponses(
            project = project,
            history = emptyList(),
            userMessage = "@all please share your priorities.",
            activeParticipants = subset,
            mentorModeEnabled = false
        )
        assertEquals(
            listOf(StakeholderPersona.BUSINESS_STAKEHOLDER, StakeholderPersona.QA_TESTER),
            subsetResult.replies.map { it.persona }
        )

        // Roundtable replies + pinned decision satisfy BA Kanban governance gates
        val roundtableMessages = allResult.replies.mapIndexed { idx, r ->
            ChatMessage(
                sender = MessageSender.STAKEHOLDER,
                personaKey = r.persona.name,
                text = r.replyText,
                isDecisionPinned = idx == 0
            )
        }
        val projectWithRoundtable = project.copy(roundtableMessages = roundtableMessages)
        val readiness = BAGovernanceValidator.evaluateProjectReadiness(projectWithRoundtable)
        assertTrue("Gate 1 should unlock after roundtable discovery", readiness[0].isReady)
        assertTrue("Gate 2 should unlock after Dev roundtable reply + pinned decision", readiness[1].isReady)
        assertTrue("Gate 3 should unlock after QA roundtable reply", readiness[2].isReady)
    }
}
