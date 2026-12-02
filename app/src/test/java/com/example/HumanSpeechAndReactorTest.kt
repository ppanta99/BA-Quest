package com.example

import com.example.data.model.BAProject
import com.example.data.model.KanbanColumn
import com.example.data.model.StakeholderPersona
import com.example.data.model.StoryPriority
import com.example.data.model.UserStory
import com.example.ui.voice.HumanSpeechProsody
import com.example.ui.voice.StakeholderMood
import com.example.viewmodel.HumanStakeholderReactor
import com.example.viewmodel.ProjectPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HumanSpeechAndReactorTest {

    private val sampleProject = BAProject(
        id = "p-human",
        title = "PulsePay Checkout Redesign",
        companyName = "VeloCommerce",
        domain = "E-Commerce",
        summary = "Mobile checkout drops 22% of shoppers during address verification.",
        businessGoal = "Lift mobile checkout conversion by 14%",
        constraints = listOf("PCI-DSS card tokenization", "Legacy ERP inventory sync"),
        keyMetrics = listOf("14% checkout conversion lift", "p95 checkout under 400ms"),
        userStories = listOf(
            UserStory(
                id = "u1",
                code = "US-01",
                title = "One-tap saved address checkout",
                description = "As a shopper, I want one-tap checkout.",
                acceptanceCriteria = listOf("Given saved address, When tapped, Then load in under 200ms", "Given network timeout, When retried, Then preserve cart"),
                priority = StoryPriority.HIGH,
                storyPoints = 5,
                column = KanbanColumn.BACKLOG
            )
        )
    )

    @Test
    fun normalizeForHumanSpeech_expandsRoboticShorthandIntoNaturalSpokenEnglish() {
        val raw = "Check US-01 in QA / Review: we need ≥ 2 AC items, p95 under 300ms, and NFRs for PCI-DSS."
        val spoken = HumanSpeechProsody.normalizeForHumanSpeech(raw)

        assertTrue(spoken.contains("User Story 1"))
        assertTrue(spoken.contains("Q A review"))
        assertTrue(spoken.contains("at least 2"))
        assertTrue(spoken.contains("acceptance criteria"))
        assertTrue(spoken.contains("95th percentile"))
        assertTrue(spoken.contains("non-functional requirements"))
        assertTrue(spoken.contains("P C I D S S"))
        assertFalse(spoken.contains("US-01"))
    }

    @Test
    fun buildHumanClauses_addsNaturalBreathPausesAndQuestionInflection() {
        val text = "Hey, good to see you! Honestly — this launch really matters. Ready to dive into US-01?"
        val clauses = HumanSpeechProsody.buildHumanClauses(text, StakeholderMood.WARM)

        assertTrue("Expected multiple natural spoken clauses", clauses.size >= 3)
        assertTrue("Non-final clauses should have natural breath pauses", clauses.first().pauseAfterMs in 150L..320L)
        assertEquals("Final clause needs zero trailing pause", 0L, clauses.last().pauseAfterMs)
        assertTrue(
            "Question clause should rise slightly in pitch compared to neutral",
            clauses.last().pitchDelta > 0f
        )
    }

    @Test
    fun scoreHumanVoiceQuality_prefersHdNeuralOverRoboticVoicesAndAdaptsOffline() {
        val hdNeuralOnline = HumanSpeechProsody.scoreHumanVoiceQuality(
            voiceName = "en-us-x-tpf-network",
            localeCountry = "US",
            quality = 500,
            isNetwork = true,
            preferFemale = true,
            preferredCountries = listOf("US", "GB"),
            hasInternet = true
        )
        val roboticCompact = HumanSpeechProsody.scoreHumanVoiceQuality(
            voiceName = "en-us-compact-low",
            localeCountry = "US",
            quality = 200,
            isNetwork = false,
            preferFemale = true,
            preferredCountries = listOf("US", "GB"),
            hasInternet = true
        )
        assertTrue("HD neural voice must outscore robotic compact voice", hdNeuralOnline > roboticCompact + 80)

        // When offline, high-quality local voice must outscore network-only voice
        val localHdOffline = HumanSpeechProsody.scoreHumanVoiceQuality(
            voiceName = "en-us-x-tpf-local",
            localeCountry = "US",
            quality = 400,
            isNetwork = false,
            preferFemale = true,
            preferredCountries = listOf("US", "GB"),
            hasInternet = false
        )
        val networkOnlyOffline = HumanSpeechProsody.scoreHumanVoiceQuality(
            voiceName = "en-us-x-tpf-network",
            localeCountry = "US",
            quality = 500,
            isNetwork = true,
            preferFemale = true,
            preferredCountries = listOf("US", "GB"),
            hasInternet = false
        )
        assertTrue("Local HD voice must win when device is offline", localHdOffline > networkOnlyOffline)
    }

    @Test
    fun humanReactor_handlesSocialCuesPushbackAndConfusionNaturallyWithoutInterceptingTechQueries() {
        // Greeting -> warm human reply for all 4 personas
        StakeholderPersona.entries.forEach { persona ->
            val greet = HumanStakeholderReactor.matchHumanReaction(
                project = sampleProject,
                persona = persona,
                phase = ProjectPhase.DISCOVERY,
                rawUserMessage = "Hey, how are you doing today?",
                cursor = 0
            )
            assertNotNull("Expected human greeting from $persona", greet)
            assertTrue(greet!!.replyText.isNotBlank())
        }

        // Risky shortcut -> concerned/candid human pushback from QA
        val pushback = HumanStakeholderReactor.matchHumanReaction(
            project = sampleProject,
            persona = StakeholderPersona.QA_TESTER,
            phase = ProjectPhase.DELIVERY,
            rawUserMessage = "Can we skip testing to ship faster?",
            cursor = 0
        )
        assertNotNull(pushback)
        assertEquals(StakeholderMood.CONCERNED, pushback!!.mood)

        // Confusion -> encouraging plain-English explanation
        val confused = HumanStakeholderReactor.matchHumanReaction(
            project = sampleProject,
            persona = StakeholderPersona.BUSINESS_STAKEHOLDER,
            phase = ProjectPhase.DISCOVERY,
            rawUserMessage = "I'm a bit confused, can you explain in plain english?",
            cursor = 0
        )
        assertNotNull(confused)
        assertEquals(StakeholderMood.ENCOURAGING, confused!!.mood)

        // Pure BA KPI question should NOT be intercepted by generic greeting/thanks
        val techQuestion = HumanStakeholderReactor.matchHumanReaction(
            project = sampleProject,
            persona = StakeholderPersona.BUSINESS_STAKEHOLDER,
            phase = ProjectPhase.DISCOVERY,
            rawUserMessage = "Hey Elena, what is our #1 business KPI for this release?",
            cursor = 0
        )
        assertNull("Substantive KPI prompt should route to phase response slots", techQuestion)
    }
}
