package com.example

import com.example.data.model.BAProject
import com.example.data.model.ChatMessage
import com.example.data.model.FirstTimeDiscoveryPolicy
import com.example.data.model.MessageSender
import com.example.data.model.ProjectAnalysisWorkspace
import com.example.data.model.ProjectDifficulty
import com.example.data.model.QuizAttempt
import com.example.data.model.StakeholderPersona
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GuidedDiscoveryMissionTest {

    private fun beginnerProject(
        id: String = "proj_starter_1",
        title: String = "Clinic Appointment Reminders",
        companyName: String = "Northside Health",
        domain: String = "Healthcare",
        summary: String = "No-show rates on weekday appointments rose to 22% after paper reminders ended.",
        businessGoal: String = "Reduce missed appointments below 10%.",
        keyMetrics: List<String> = listOf("No-show rate < 10%"),
        difficultyTier: Int = ProjectDifficulty.STARTER.tier,
        chats: Map<String, List<ChatMessage>> = emptyMap(),
        problemStatementNote: String = "",
        riskNote: String = "",
        completedSteps: List<String> = emptyList(),
        isConfirmed: Boolean = false
    ): BAProject = BAProject(
        id = id,
        title = title,
        companyName = companyName,
        domain = domain,
        summary = summary,
        businessGoal = businessGoal,
        constraints = listOf("HIPAA privacy"),
        keyMetrics = keyMetrics,
        difficultyTier = difficultyTier,
        chatsByPersona = chats,
        analysisWorkspace = ProjectAnalysisWorkspace(
            problemStatementNote = problemStatementNote,
            riskAndAssumptionNote = riskNote,
            completedLifecycleSteps = completedSteps,
            isRequirementsConfirmed = isConfirmed
        )
    )

    @Test
    fun firstTimeChoice_shownOnlyWhenLoadedUnhandledAndNotReturning() {
        // Not loaded yet -> never flash choice screen
        assertFalse(
            FirstTimeDiscoveryPolicy.shouldOfferFirstTimeChoice(
                isInitialDataLoaded = false,
                choiceAlreadyHandled = false,
                projects = emptyList(),
                totalXp = 0,
                quizAttempts = emptyList(),
                unlockedMilestoneLevels = emptyList()
            )
        )

        // Genuinely new learner after load -> offer guided choice
        assertTrue(
            FirstTimeDiscoveryPolicy.shouldOfferFirstTimeChoice(
                isInitialDataLoaded = true,
                choiceAlreadyHandled = false,
                projects = emptyList(),
                totalXp = 0,
                quizAttempts = emptyList(),
                unlockedMilestoneLevels = emptyList()
            )
        )

        // Skip route / already handled -> never show again
        assertFalse(
            FirstTimeDiscoveryPolicy.shouldOfferFirstTimeChoice(
                isInitialDataLoaded = true,
                choiceAlreadyHandled = true,
                projects = emptyList(),
                totalXp = 0,
                quizAttempts = emptyList(),
                unlockedMilestoneLevels = emptyList()
            )
        )
    }

    @Test
    fun returningUser_detectedAcrossXpQuizzesBadgesProjectsChatsNotesAndLifecycle() {
        val freshStarter = beginnerProject()

        // Untouched single starter project with zero progress is not returning
        assertFalse(
            FirstTimeDiscoveryPolicy.isReturningUser(
                projects = listOf(freshStarter),
                totalXp = 0,
                quizAttempts = emptyList(),
                unlockedMilestoneLevels = emptyList()
            )
        )

        // XP with zero projects -> returning
        assertTrue(
            FirstTimeDiscoveryPolicy.isReturningUser(
                projects = emptyList(),
                totalXp = 25,
                quizAttempts = emptyList(),
                unlockedMilestoneLevels = emptyList()
            )
        )

        // Quiz attempt -> returning
        assertTrue(
            FirstTimeDiscoveryPolicy.isReturningUser(
                projects = listOf(freshStarter),
                totalXp = 0,
                quizAttempts = listOf(QuizAttempt(projectId = freshStarter.id, projectTitle = freshStarter.title, score = 4, totalQuestions = 5, xpEarned = 80)),
                unlockedMilestoneLevels = emptyList()
            )
        )

        // Unlocked badge -> returning
        assertTrue(
            FirstTimeDiscoveryPolicy.isReturningUser(
                projects = listOf(freshStarter),
                totalXp = 0,
                quizAttempts = emptyList(),
                unlockedMilestoneLevels = listOf(10)
            )
        )

        // Multiple projects -> returning
        assertTrue(
            FirstTimeDiscoveryPolicy.isReturningUser(
                projects = listOf(freshStarter, beginnerProject(id = "proj_2")),
                totalXp = 0,
                quizAttempts = emptyList(),
                unlockedMilestoneLevels = emptyList()
            )
        )

        // Existing chat message -> returning
        val withChat = beginnerProject(
            chats = mapOf(
                StakeholderPersona.BUSINESS_STAKEHOLDER.name to listOf(
                    ChatMessage(
                        sender = MessageSender.USER,
                        personaKey = StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                        text = "What caused the spike?"
                    )
                )
            )
        )
        assertTrue(
            FirstTimeDiscoveryPolicy.isReturningUser(
                projects = listOf(withChat),
                totalXp = 0,
                quizAttempts = emptyList(),
                unlockedMilestoneLevels = emptyList()
            )
        )

        // Saved problem statement note -> returning
        assertTrue(
            FirstTimeDiscoveryPolicy.isReturningUser(
                projects = listOf(beginnerProject(problemStatementNote = "Missed reminders increase no-shows.")),
                totalXp = 0,
                quizAttempts = emptyList(),
                unlockedMilestoneLevels = emptyList()
            )
        )

        // Completed lifecycle step -> returning
        assertTrue(
            FirstTimeDiscoveryPolicy.isReturningUser(
                projects = listOf(beginnerProject(completedSteps = listOf("step_1"))),
                totalXp = 0,
                quizAttempts = emptyList(),
                unlockedMilestoneLevels = emptyList()
            )
        )

        // Confirmed baseline -> returning
        assertTrue(
            FirstTimeDiscoveryPolicy.isReturningUser(
                projects = listOf(beginnerProject(isConfirmed = true)),
                totalXp = 0,
                quizAttempts = emptyList(),
                unlockedMilestoneLevels = emptyList()
            )
        )
    }

    @Test
    fun selectBeginnerProjectToReuse_prefersStarterTierAndFallsBackGracefully() {
        assertNull(FirstTimeDiscoveryPolicy.selectBeginnerProjectToReuse(emptyList()))

        val advanced = beginnerProject(id = "adv", difficultyTier = ProjectDifficulty.GROWING.tier)
        val starter = beginnerProject(id = "starter", difficultyTier = ProjectDifficulty.STARTER.tier)

        assertEquals("starter", FirstTimeDiscoveryPolicy.selectBeginnerProjectToReuse(listOf(advanced, starter))?.id)
        assertEquals("adv", FirstTimeDiscoveryPolicy.selectBeginnerProjectToReuse(listOf(advanced))?.id)
    }

    @Test
    fun buildBrief_derivesFieldsDirectlyFromProjectWithNoHardcodedCaseStudy() {
        val project = beginnerProject(
            title = "Freight Dock Delay Reduction",
            companyName = "HarborFlow Logistics",
            domain = "Supply Chain",
            summary = "Inbound trucks wait 90 minutes due to manual dock scheduling.",
            businessGoal = "Cut average wait time to 30 minutes.",
            keyMetrics = listOf("Dock wait time <= 30 min")
        )

        val brief = FirstTimeDiscoveryPolicy.buildBrief(project)

        assertEquals(project.id, brief.projectId)
        assertEquals("HarborFlow Logistics", brief.companyName)
        assertEquals("Supply Chain", brief.domain)
        assertEquals("Freight Dock Delay Reduction", brief.projectTitle)
        assertEquals(project.summary, brief.businessSituation)
        assertEquals(project.businessGoal, brief.businessGoal)
        assertEquals("Dock wait time <= 30 min", brief.keyMetric)
        assertEquals(4, brief.assessmentRubric.size)
        assertEquals(StakeholderPersona.BUSINESS_STAKEHOLDER, brief.targetPersona)
    }

    @Test
    fun buildTranscriptAndFormatPrompt_preserveChronologicalOrderAndSpeakers() {
        val early = ChatMessage(
            id = "m1",
            sender = MessageSender.USER,
            personaKey = StakeholderPersona.BUSINESS_STAKEHOLDER.name,
            text = "Which clinic teams see the most no-shows?",
            timestampMillis = 100L
        )
        val late = ChatMessage(
            id = "m2",
            sender = MessageSender.STAKEHOLDER,
            personaKey = StakeholderPersona.BUSINESS_STAKEHOLDER.name,
            text = "Morning outpatient teams lose about two hours per day.",
            timestampMillis = 200L
        )
        val project = beginnerProject(
            chats = mapOf(StakeholderPersona.BUSINESS_STAKEHOLDER.name to listOf(late, early))
        )

        val transcript = FirstTimeDiscoveryPolicy.buildTranscript(project, StakeholderPersona.BUSINESS_STAKEHOLDER)
        assertEquals(listOf("m1", "m2"), transcript.map { it.id })
        assertTrue(transcript[0].isLearner)
        assertFalse(transcript[1].isLearner)
        assertTrue(FirstTimeDiscoveryPolicy.hasStakeholderReply(project, StakeholderPersona.BUSINESS_STAKEHOLDER))

        val formatted = FirstTimeDiscoveryPolicy.formatTranscriptForPrompt(transcript)
        assertTrue(formatted.contains("You (BA): Which clinic teams see the most no-shows?"))
        assertTrue(formatted.contains("Morning outpatient teams lose about two hours per day."))
    }

    @Test
    fun parseMentorFeedback_extractsStructuredPointsAndHandlesUnstructuredFallback() {
        val structured = """
            Strength: You clearly named the affected outpatient team and their daily time loss.
            Missing point: You did not tie the problem back to the 10% no-show target metric.
            Follow-up question: Which patient groups miss morning appointments most often?
        """.trimIndent()

        val parsed = FirstTimeDiscoveryPolicy.parseMentorFeedback(structured, modelUsed = "gemini-2.5-flash")
        assertNull(parsed.rawFallback)
        assertTrue(parsed.strength.contains("outpatient team"))
        assertTrue(parsed.missingPoint.contains("10% no-show target"))
        assertTrue(parsed.followUpQuestion.contains("Which patient groups"))
        assertEquals("gemini-2.5-flash", parsed.modelUsed)

        val unstructured = "Consider narrowing your problem statement to a specific team and metric."
        val fallback = FirstTimeDiscoveryPolicy.parseMentorFeedback(unstructured, modelUsed = "gemini-2.5-flash")
        assertNotNull(fallback.rawFallback)
        assertEquals(unstructured, fallback.rawFallback)
    }
}
