package com.example.data.model

import kotlin.math.roundToInt

/**
 * Single Source of Truth for all project-level and learner-level progress metrics.
 *
 * Explicitly separates:
 * 1. Overall Project Completion (composite across Discovery, Requirements, Lifecycle, Sprint)
 * 2. BA Lifecycle Completion (Scenario-Adaptive BA Studio steps)
 * 3. Requirements Readiness (reviewed/validated requirements, MoSCoW, notes, baseline sign-off)
 * 4. Stakeholder Discovery Progress (distinct stakeholders interviewed + key decisions pinned)
 * 5. Sprint Completion & Sprint Story Points (distinct from multi-sprint Velocity)
 * 6. Quality Gate Readiness (Kanban BA stage-gate compliance)
 * 7. Learner Competency (quiz mastery, lifecycle decisions, documented evidence)
 * 8. Personal XP & User Level (strictly user-profile level, never conflated with project %)
 */
data class UnifiedProjectProgress(
    val overallProjectCompletionPercent: Int,
    val overallProjectCompletionFraction: Float,
    val milestoneCompletionPercent: Int,
    val lifecycleCompletionPercent: Int,
    val lifecycleCompletedSteps: Int,
    val lifecycleTotalSteps: Int,
    val requirementsReadinessPercent: Int,
    val requirementsReviewedCount: Int,
    val requirementsTotalCount: Int,
    val requirementsBaselineApproved: Boolean,
    val stakeholderDiscoveryPercent: Int,
    val stakeholdersConsultedCount: Int,
    val totalStakeholders: Int,
    val pinnedDecisionsCount: Int,
    val sprintCompletionPercent: Int,
    val sprintCompletionFraction: Float,
    val storiesDone: Int,
    val storiesInProgress: Int,
    val storiesInQa: Int,
    val storiesInBacklog: Int,
    val storiesTotal: Int,
    val sprintCompletedPoints: Int,
    val sprintPlannedPoints: Int,
    val qualityGatesPassed: Int,
    val qualityGatesTotal: Int,
    val qualityGateReadinessPercent: Int,
    val learnerCompetencyPercent: Int,
    val personalXp: Int,
    val userLevel: Int,
    val statusLabel: String
) {
    /**
     * Explicit Sprint Progress label (fixes BUG-021: never mislabel single-sprint story points as Velocity).
     */
    val sprintPointsLabel: String
        get() = "Sprint Progress: $sprintCompletedPoints / $sprintPlannedPoints SP"
}

/**
 * Canonical, deterministic progress calculator shared by ProjectsScreen, KanbanScreen,
 * ProjectProgressDashboardCard, MilestoneProgressDashboardCard, ProjectSummaryGenerator,
 * and Gemini AI context injection so every screen displays consistent, explained metrics.
 */
object ProjectProgressEngine {

    const val TOTAL_STAKEHOLDER_PERSONAS = 4

    fun hasInterviewedPersona(project: BAProject, persona: StakeholderPersona): Boolean {
        val inOneOnOne = project.chatsByPersona[persona.name].orEmpty()
            .any { it.sender == MessageSender.STAKEHOLDER }
        val inRoundtable = project.roundtableMessages
            .any { it.sender == MessageSender.STAKEHOLDER && it.personaKey == persona.name }
        return inOneOnOne || inRoundtable
    }

    fun countStakeholdersConsulted(project: BAProject): Int {
        val consulted = mutableSetOf<String>()
        project.chatsByPersona.forEach { (personaKey, messages) ->
            if (messages.any { it.sender == MessageSender.STAKEHOLDER || it.sender == MessageSender.USER }) {
                consulted.add(personaKey)
            }
        }
        project.roundtableMessages
            .filter { it.sender == MessageSender.STAKEHOLDER }
            .forEach { consulted.add(it.personaKey) }
        return consulted.size.coerceAtMost(TOTAL_STAKEHOLDER_PERSONAS)
    }

    fun countPinnedDecisions(project: BAProject): Int {
        val oneOnOne = project.chatsByPersona.values.flatten().count { it.isDecisionPinned }
        val roundtable = project.roundtableMessages.count { it.isDecisionPinned }
        return oneOnOne + roundtable
    }

    fun evaluate(
        project: BAProject,
        quizAttempts: List<QuizAttempt> = emptyList(),
        personalXp: Int = 0
    ): UnifiedProjectProgress {
        val analysis = BAAnalysisEngine.evaluateProgress(project)
        val lifecycle = BALifecycleEngine.evaluateLifecycleProgress(project)
        val governanceStages = BAGovernanceValidator.evaluateProjectReadiness(project)

        // 1. Stakeholder Discovery Progress (80% stakeholder coverage + 20% decision logging)
        val stakeholdersConsulted = countStakeholdersConsulted(project)
        val pinnedDecisions = countPinnedDecisions(project)
        val stakeholderCoverageFraction = (stakeholdersConsulted.toFloat() / TOTAL_STAKEHOLDER_PERSONAS.toFloat())
            .coerceIn(0f, 1f)
        val decisionFactor = if (pinnedDecisions > 0) 1f else 0f
        val discoveryFraction = (stakeholderCoverageFraction * 0.80f + decisionFactor * 0.20f)
            .coerceIn(0f, 1f)
        val discoveryPercent = (discoveryFraction * 100f).roundToInt().coerceIn(0, 100)

        // 2. Requirements Readiness (40% item review + 20% MoSCoW + 20% analysis notes + 20% baseline approval)
        val reqItemFraction = if (analysis.totalRequirements > 0) {
            (analysis.reviewedCount.toFloat() / analysis.totalRequirements.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        val moscowFraction = if (analysis.totalStories > 0) {
            (analysis.ratedStoriesCount.toFloat() / analysis.totalStories.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        val notesFraction = when {
            analysis.hasProblemAnalysis && analysis.hasRiskAnalysis -> 1f
            analysis.hasProblemAnalysis || analysis.hasRiskAnalysis -> 0.5f
            else -> 0f
        }
        val baselineFraction = if (analysis.isAlreadyConfirmed) 1f else 0f
        val requirementsFraction = (
            reqItemFraction * 0.40f +
                moscowFraction * 0.20f +
                notesFraction * 0.20f +
                baselineFraction * 0.20f
            ).coerceIn(0f, 1f)
        val requirementsPercent = (requirementsFraction * 100f).roundToInt().coerceIn(0, 100)

        // 3. BA Lifecycle Completion
        val lifecycleFraction = lifecycle.overallProgressFraction.coerceIn(0f, 1f)
        val lifecyclePercent = (lifecycleFraction * 100f).roundToInt().coerceIn(0, 100)

        // 4. Sprint Delivery Completion & Sprint Points
        val stories = project.userStories
        val totalStories = stories.size
        val doneStories = stories.count { it.column == KanbanColumn.DONE }
        val qaStories = stories.count { it.column == KanbanColumn.QA_REVIEW }
        val inProgStories = stories.count { it.column == KanbanColumn.IN_PROGRESS }
        val backlogStories = stories.count { it.column == KanbanColumn.BACKLOG }
        val sprintFraction = if (totalStories > 0) {
            (doneStories.toFloat() / totalStories.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        val sprintPercent = (sprintFraction * 100f).roundToInt().coerceIn(0, 100)
        val plannedPoints = stories.sumOf { it.storyPoints.coerceAtLeast(0) }
        val completedPoints = stories
            .filter { it.column == KanbanColumn.DONE }
            .sumOf { it.storyPoints.coerceAtLeast(0) }

        // 5. Quality Gate Readiness
        val gatesTotal = governanceStages.size
        val gatesPassed = governanceStages.count { it.isReady }
        val gatePercent = if (gatesTotal > 0) {
            ((gatesPassed.toFloat() / gatesTotal.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        } else {
            0
        }

        // 6. Project Milestone Completion (Requirements, Design, Testing)
        val reqChecks = listOf(
            analysis.isAlreadyConfirmed,
            stakeholdersConsulted >= 1,
            stakeholdersConsulted >= 2,
            pinnedDecisions > 0
        )
        val reqMilestonePct = (reqChecks.count { it } * 100f / reqChecks.size).roundToInt()

        val storiesWithAc = stories.count { it.acceptanceCriteria.size >= BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA }
        val designChecks = listOf(
            totalStories > 0 && storiesWithAc == totalStories,
            analysis.ratedStoriesCount >= totalStories.coerceAtLeast(1),
            (inProgStories + qaStories + doneStories) >= 1
        )
        val designMilestonePct = (designChecks.count { it } * 100f / designChecks.size).roundToInt()

        val testingChecks = listOf(
            (qaStories + doneStories) >= 1,
            totalStories > 0 && doneStories >= 1,
            totalStories > 0 && doneStories == totalStories
        )
        val testingMilestonePct = (testingChecks.count { it } * 100f / testingChecks.size).roundToInt()
        val milestonePercent = ((reqMilestonePct + designMilestonePct + testingMilestonePct) / 3f)
            .roundToInt()
            .coerceIn(0, 100)

        // 7. Overall Project Completion (equal 25% weight across the 4 core BA project pillars)
        val overallFraction = (
            discoveryFraction * 0.25f +
                requirementsFraction * 0.25f +
                lifecycleFraction * 0.25f +
                sprintFraction * 0.25f
            ).coerceIn(0f, 1f)
        val overallPercent = (overallFraction * 100f).roundToInt().coerceIn(0, 100)

        // 8. Learner Competency (quiz accuracy + best lifecycle decisions + documented evidence)
        val projectQuizzes = quizAttempts.filter { it.projectId == project.id }
        val bestQuizFraction = projectQuizzes.maxOfOrNull {
            it.score.toFloat() / it.totalQuestions.coerceAtLeast(1).toFloat()
        }?.coerceIn(0f, 1f) ?: 0f
        val answeredDecisions = project.analysisWorkspace.lifecycleDecisionAnswers
        val steps = BALifecycleEngine.buildStepsForProject(project)
        val correctDecisions = answeredDecisions.count { (stepId, choiceIdx) ->
            steps.firstOrNull { it.id == stepId }
                ?.decisionChallenge?.options?.getOrNull(choiceIdx)?.isBestBaChoice == true
        }
        val decisionAccuracyFraction = if (answeredDecisions.isEmpty()) {
            0f
        } else {
            (correctDecisions.toFloat() / answeredDecisions.size.toFloat()).coerceIn(0f, 1f)
        }
        val evidenceFraction = listOf(
            analysis.hasProblemAnalysis,
            analysis.hasRiskAnalysis,
            pinnedDecisions > 0,
            analysis.isAlreadyConfirmed
        ).count { it } / 4f
        val competencyFraction = when {
            projectQuizzes.isNotEmpty() && answeredDecisions.isNotEmpty() ->
                bestQuizFraction * 0.45f + decisionAccuracyFraction * 0.35f + evidenceFraction * 0.20f
            projectQuizzes.isNotEmpty() ->
                bestQuizFraction * 0.65f + evidenceFraction * 0.35f
            answeredDecisions.isNotEmpty() ->
                decisionAccuracyFraction * 0.60f + evidenceFraction * 0.40f
            else -> evidenceFraction * 0.50f
        }.coerceIn(0f, 1f)
        val competencyPercent = (competencyFraction * 100f).roundToInt().coerceIn(0, 100)

        val statusLabel = when {
            totalStories > 0 && doneStories == totalStories && analysis.isAlreadyConfirmed -> "Completed"
            milestonePercent >= 65 || overallPercent >= 65 -> "Near Completion"
            milestonePercent >= 25 || overallPercent >= 25 -> "In Progress"
            else -> "Discovery / Kickoff"
        }

        val safeXp = personalXp.coerceAtLeast(0)
        val rank = BARank.fromXp(safeXp)

        return UnifiedProjectProgress(
            overallProjectCompletionPercent = overallPercent,
            overallProjectCompletionFraction = overallFraction,
            milestoneCompletionPercent = milestonePercent,
            lifecycleCompletionPercent = lifecyclePercent,
            lifecycleCompletedSteps = lifecycle.completedStepsCount,
            lifecycleTotalSteps = lifecycle.totalSteps,
            requirementsReadinessPercent = requirementsPercent,
            requirementsReviewedCount = analysis.reviewedCount,
            requirementsTotalCount = analysis.totalRequirements,
            requirementsBaselineApproved = analysis.isAlreadyConfirmed,
            stakeholderDiscoveryPercent = discoveryPercent,
            stakeholdersConsultedCount = stakeholdersConsulted,
            totalStakeholders = TOTAL_STAKEHOLDER_PERSONAS,
            pinnedDecisionsCount = pinnedDecisions,
            sprintCompletionPercent = sprintPercent,
            sprintCompletionFraction = sprintFraction,
            storiesDone = doneStories,
            storiesInProgress = inProgStories,
            storiesInQa = qaStories,
            storiesInBacklog = backlogStories,
            storiesTotal = totalStories,
            sprintCompletedPoints = completedPoints,
            sprintPlannedPoints = plannedPoints,
            qualityGatesPassed = gatesPassed,
            qualityGatesTotal = gatesTotal,
            qualityGateReadinessPercent = gatePercent,
            learnerCompetencyPercent = competencyPercent,
            personalXp = safeXp,
            userLevel = rank.level,
            statusLabel = statusLabel
        )
    }
}
