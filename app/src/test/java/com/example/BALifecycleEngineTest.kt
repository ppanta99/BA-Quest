package com.example

import com.example.data.model.BALifecycleEngine
import com.example.data.model.BALifecyclePhase
import com.example.data.model.BAProject
import com.example.data.model.KanbanColumn
import com.example.data.model.ProjectAnalysisWorkspace
import com.example.data.model.ProjectDifficulty
import com.example.data.model.StoryPriority
import com.example.data.model.UserStory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BALifecycleEngineTest {

    private fun sampleGeneratedProject(
        domain: String = "Fintech",
        difficultyTier: Int = ProjectDifficulty.GROWING.tier,
        difficultyLabel: String = "Growing",
        workspace: ProjectAnalysisWorkspace = ProjectAnalysisWorkspace()
    ): BAProject = BAProject(
        id = "gen-proj-$domain-$difficultyTier",
        title = "Freelancer Smart Invoicing",
        companyName = "PayNova Cloud",
        domain = domain,
        summary = "Automate invoicing, tax reminders, and instant payout tracking for solo businesses.",
        businessGoal = "Cut overdue invoices by 35% and lift on-time payouts to 85%.",
        constraints = listOf(
            "PCI-DSS & KYC audit trail for all payment adjustments",
            "Acknowledge invoice dispatch within 200 ms (p95)"
        ),
        keyMetrics = listOf(
            "Lift on-time invoice settlement from 63% to 85%",
            "Reduce billing support tickets by 60%"
        ),
        userStories = listOf(
            UserStory(
                id = "s1",
                code = "US-01",
                title = "Instant invoice dispatch & payment status",
                description = "As a freelancer, I want live payment status on every sent invoice.",
                acceptanceCriteria = listOf("Given a valid invoice, when sent, then status updates cleanly."),
                priority = StoryPriority.HIGH,
                storyPoints = 3,
                column = KanbanColumn.BACKLOG
            )
        ),
        difficultyTier = difficultyTier,
        difficultyLabel = difficultyLabel,
        analysisWorkspace = workspace
    )

    @Test
    fun starterAndGrowingProjects_adaptToSevenPhasesWithDomainCompliance() {
        val fintechGrowing = sampleGeneratedProject(domain = "Fintech", difficultyTier = ProjectDifficulty.GROWING.tier)
        val phases = BALifecycleEngine.activePhasesForProject(fintechGrowing)
        val steps = BALifecycleEngine.buildStepsForProject(fintechGrowing)

        assertEquals("Starter/Growing scenarios should run 7 adaptive phases (Core 1-6 + Domain Phase 7)", 7, phases.size)
        assertTrue(BALifecyclePhase.DOMAIN_DATA_COMPLIANCE in phases)
        assertFalse(BALifecyclePhase.ENTERPRISE_SCALE_GOVERNANCE in phases)
        assertEquals("Expected 26 interactive steps for Tier 1-2 projects", 26, steps.size)

        val domainStep = steps.first { it.id == "p7_domain_compliance" }
        assertTrue(
            "Phase 7 step should adapt specifically to Fintech compliance",
            domainStep.title.contains("Financial", ignoreCase = true) ||
                domainStep.skillTag.contains("Fintech", ignoreCase = true)
        )
    }

    @Test
    fun professionalAndEnterpriseProjects_unlockPhase8EnterpriseScaleGovernance() {
        val healthEnterprise = sampleGeneratedProject(
            domain = "HealthTech",
            difficultyTier = ProjectDifficulty.ENTERPRISE.tier,
            difficultyLabel = "Enterprise"
        )
        val phases = BALifecycleEngine.activePhasesForProject(healthEnterprise)
        val steps = BALifecycleEngine.buildStepsForProject(healthEnterprise)

        assertEquals("Tier 3+ scenarios should unlock all 8 adaptive phases", 8, phases.size)
        assertTrue(BALifecyclePhase.ENTERPRISE_SCALE_GOVERNANCE in phases)
        assertEquals("Expected 28 interactive steps for Tier 3+ projects", 28, steps.size)

        val healthStep = steps.first { it.id == "p7_domain_compliance" }
        assertTrue(
            "Phase 7 step should adapt specifically to HealthTech privacy & clinical safety",
            healthStep.title.contains("Patient", ignoreCase = true) ||
                healthStep.skillTag.contains("HealthTech", ignoreCase = true)
        )

        // Every step across all 8 phases must have exactly 1 best BA option & valid redirects
        steps.forEach { step ->
            val bestChoices = step.decisionChallenge.options.count { it.isBestBaChoice }
            assertEquals("Step ${step.stepCode} must have exactly 1 best BA option", 1, bestChoices)
            assertTrue("Step ${step.stepCode} must have at least 1 redirect action", step.redirectActions.isNotEmpty())
            assertTrue("Step ${step.stepCode} must have a reflection starter", step.reflectionStarter.isNotBlank())
        }
    }

    @Test
    fun interactiveLabs_adaptDynamicallyToProjectDomain() {
        val logistics = sampleGeneratedProject(domain = "Logistics", difficultyTier = ProjectDifficulty.PROFESSIONAL.tier)
        val funnel = BALifecycleEngine.funnelStagesFor(logistics)
        val bpmn = BALifecycleEngine.bpmnNodesFor(logistics)
        val kpis = BALifecycleEngine.kpiDeltasFor(logistics)

        assertEquals(5, funnel.size)
        assertTrue(funnel.last().isPrimaryBottleneck)
        assertTrue(funnel.any { it.stageName.contains("shipment", ignoreCase = true) || it.stageName.contains("carrier", ignoreCase = true) })
        assertTrue(bpmn.any { it.asIsTitle.contains("dispatch", ignoreCase = true) || it.asIsTitle.contains("carrier", ignoreCase = true) })
        assertTrue(kpis.any { it.metricName.contains("Deliveries", ignoreCase = true) })
    }

    @Test
    fun evaluateLifecycleProgress_tracksAdaptiveCompletionStreakAndNextStep() {
        val baseProject = sampleGeneratedProject(domain = "SaaS", difficultyTier = ProjectDifficulty.GROWING.tier)
        val steps = BALifecycleEngine.buildStepsForProject(baseProject)
        val firstBestIdx = steps[0].decisionChallenge.options.indexOfFirst { it.isBestBaChoice }
        val secondBestIdx = steps[1].decisionChallenge.options.indexOfFirst { it.isBestBaChoice }

        val updatedProject = baseProject.copy(
            analysisWorkspace = ProjectAnalysisWorkspace(
                completedLifecycleSteps = listOf(steps[0].id, steps[1].id),
                lifecycleDecisionAnswers = mapOf(
                    steps[0].id to firstBestIdx,
                    steps[1].id to secondBestIdx
                )
            )
        )

        val snapshot = BALifecycleEngine.evaluateLifecycleProgress(updatedProject)

        assertEquals(7, snapshot.activePhases.size)
        assertEquals(26, snapshot.totalSteps)
        assertEquals(2, snapshot.completedStepsCount)
        assertEquals(2, snapshot.bestDecisionsCount)
        assertEquals(2, snapshot.baStreak)
        assertFalse(snapshot.isAllPhasesComplete)
        assertEquals(BALifecyclePhase.PROBLEM_DISCOVERY, snapshot.activeRecommendedPhase)
        assertNotNull(snapshot.nextStep)
        assertEquals(steps[2].id, snapshot.nextStep?.id)
    }
}
