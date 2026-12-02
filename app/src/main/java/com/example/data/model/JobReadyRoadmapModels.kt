package com.example.data.model

import kotlin.math.roundToInt

/**
 * Five sequential learning stages toward BA job readiness.
 * Derived purely in-memory from existing BA Quest domain state (non-persisted).
 */
enum class RoadmapStageId(
    val stageNumber: Int,
    val defaultTitle: String,
    val subtitle: String,
    val competencies: List<String>
) {
    FOUNDATIONS(
        stageNumber = 1,
        defaultTitle = "BA Foundations",
        subtitle = "Start your first BA project, complete initial steps or a quiz, and reach Level 2.",
        competencies = listOf("BA Role & Context", "Early Practice", "Level 2 Milestone")
    ),
    DISCOVERY(
        stageNumber = 2,
        defaultTitle = "Discovery & Stakeholders",
        subtitle = "Consult multiple stakeholders, pin key decisions, and capture a problem statement.",
        competencies = listOf("Stakeholder Interviews", "Decision Logging", "Problem Framing")
    ),
    REQUIREMENTS_ANALYSIS(
        stageNumber = 3,
        defaultTitle = "Requirements & Analysis",
        subtitle = "Approve a baseline, prioritize with MoSCoW, log risks, and model processes.",
        competencies = listOf("Baseline Governance", "MoSCoW Prioritization", "Risk & Process Analysis")
    ),
    DELIVERY_VALIDATION(
        stageNumber = 4,
        defaultTitle = "Delivery & Validation",
        subtitle = "Deliver quality-gated Kanban stories and complete Agile delivery and change steps.",
        competencies = listOf("Agile Kanban Delivery", "Acceptance Criteria Quality", "Validation & Change")
    ),
    PORTFOLIO_READINESS(
        stageNumber = 5,
        defaultTitle = "Portfolio & Competency Mastery",
        subtitle = "Demonstrate repeatable BA execution, quality-gated delivery, and verified knowledge.",
        competencies = listOf("Multi-Project Mastery", "BA Quality & Judgement", "Knowledge Mastery")
    )
}

enum class RoadmapStageStatus {
    LOCKED,
    ACTIVE,
    COMPLETED
}

/**
 * Single measurable checkpoint within a roadmap stage.
 */
data class RoadmapCheckpoint(
    val id: String,
    val title: String,
    val detail: String,
    val progressLabel: String,
    val isCompleted: Boolean,
    val destination: MissionDestination? = null,
    val targetPersona: StakeholderPersona? = null
)

/**
 * Computed snapshot for one of the 5 Job-Ready Roadmap stages.
 * Separates [status] (sequential unlock state) from [earnedCriteriaCount]/[percent] (earned progress).
 */
data class RoadmapStageSnapshot(
    val stageNumber: Int,
    val id: RoadmapStageId,
    val title: String,
    val subtitle: String,
    val competencies: List<String>,
    val status: RoadmapStageStatus,
    val checkpoints: List<RoadmapCheckpoint>,
    val progressFraction: Float,
    val percent: Int,
    val recommendedActionLabel: String,
    val recommendedDestination: MissionDestination? = null,
    val recommendedTargetPersona: StakeholderPersona? = null,
    val earnedCriteriaCount: Int = checkpoints.count { it.isCompleted },
    val totalCriteriaCount: Int = checkpoints.size,
    val isUnlocked: Boolean = status != RoadmapStageStatus.LOCKED
)

/**
 * Practical BA competency breakdown derived from quality gates, lifecycle BA judgement,
 * documented BA deliverables, and assessment accuracy (distinct from raw activity/XP counts).
 */
data class RoadmapCompetencySummary(
    val overallCompetencyPercent: Int = 0,
    val decisionJudgmentPercent: Int = 0,
    val decisionAnsweredCount: Int = 0,
    val governanceQualityPercent: Int = 0,
    val deliverableEvidencePercent: Int = 0,
    val assessmentAccuracyPercent: Int = 0,
    val qualityGatedProjectsCount: Int = 0
)

/**
 * Complete non-persisted Career Preparation Roadmap snapshot calculated from in-memory BA Quest state.
 */
data class JobReadyRoadmapSnapshot(
    val overallReadinessPercent: Int,
    val overallReadinessFraction: Float,
    val currentActiveStage: RoadmapStageSnapshot,
    val currentStageId: RoadmapStageId,
    val completedStageCount: Int,
    val stages: List<RoadmapStageSnapshot>,
    val recommendedNextTitle: String,
    val recommendedNextReason: String,
    val recommendedDestination: MissionDestination,
    val recommendedTargetPersona: StakeholderPersona? = null,
    val currentLevel: Int,
    val currentRankTitle: String,
    val currentRank: BARank,
    val totalXp: Int,
    val earnedBadgeCount: Int,
    val projectCount: Int,
    val passedQuizCount: Int,
    val totalEarnedCriteriaCount: Int = stages.sumOf { it.earnedCriteriaCount },
    val totalCriteriaCount: Int = stages.sumOf { it.totalCriteriaCount },
    val practicalCompetency: RoadmapCompetencySummary = RoadmapCompetencySummary()
)

/**
 * Pure, read-only calculation engine for the Job-Ready Roadmap.
 * Never mutates inputs, persists state, calls Firebase/DataStore, or awards XP/badges.
 */
object JobReadyRoadmapEngine {

    private const val STAGE_1_MIN_LEVEL = 2
    private const val STAGE_1_MIN_LIFECYCLE_STEPS = 2
    private const val STAGE_1_MIN_QUIZ_ATTEMPTS = 1
    private const val STAGE_2_MIN_STAKEHOLDERS = 3
    private const val STAGE_2_MIN_PINNED_DECISIONS = 2
    private const val STAGE_3_MIN_MOSCOW_STORIES = 3
    private const val STAGE_3_MIN_LIFECYCLE_STEPS = 3
    private const val STAGE_4_MIN_DONE_STORIES = 3
    private const val STAGE_4_MIN_LIFECYCLE_STEPS = 4
    private const val STAGE_5_MIN_PROJECTS_AT_70 = 2
    private const val STAGE_5_PROJECT_PERCENT_THRESHOLD = 70
    private const val STAGE_5_MIN_PASSED_QUIZZES = 2
    private const val STAGE_5_MIN_LEVEL = 10
    private const val STAGE_5_MIN_COMPETENCY_PERCENT = 65
    private const val QUIZ_PASS_THRESHOLD = 0.8f

    private val strategyAndProcessPhases = setOf(
        BALifecyclePhase.STRATEGIC_BUSINESS_CASE,
        BALifecyclePhase.PROCESS_MODELLING
    )

    private val deliveryAndChangePhases = setOf(
        BALifecyclePhase.AGILE_SCRUM_EXECUTION,
        BALifecyclePhase.CHANGE_MANAGEMENT
    )

    private data class RawStageEvaluation(
        val id: RoadmapStageId,
        val checkpoints: List<RoadmapCheckpoint>,
        val defaultActionLabel: String,
        val defaultDestination: MissionDestination,
        val defaultTargetPersona: StakeholderPersona? = null
    ) {
        val isAllComplete: Boolean
            get() = checkpoints.isNotEmpty() && checkpoints.all { it.isCompleted }

        val progressFraction: Float
            get() = if (checkpoints.isEmpty()) {
                0f
            } else {
                (checkpoints.count { it.isCompleted }.toFloat() / checkpoints.size.toFloat())
                    .coerceIn(0f, 1f)
            }

        val percent: Int
            get() = (progressFraction * 100f).roundToInt().coerceIn(0, 100)
    }

    fun evaluate(
        projects: List<BAProject>,
        quizAttempts: List<QuizAttempt> = emptyList(),
        totalXp: Int = 0,
        unlockedMilestoneLevels: List<Int> = emptyList(),
        activeProjectId: String? = null
    ): JobReadyRoadmapSnapshot {
        val safeProjects = projects.toList()
        val safeQuizAttempts = quizAttempts.toList()
        val safeTotalXp = totalXp.coerceAtLeast(0)
        val safeUnlockedLevels = unlockedMilestoneLevels.toSet()

        val activeProject = activeProjectId?.let { id ->
            safeProjects.firstOrNull { it.id == id }
        } ?: safeProjects.firstOrNull()

        val currentRank = BARank.fromXp(safeTotalXp)
        val currentLevel = MilestoneProgression.levelForXp(safeTotalXp)
        val earnedBadgeCount = MilestoneProgression.allBadges.count { badge ->
            badge.level in safeUnlockedLevels || currentLevel >= badge.level
        }

        // Reuse existing domain engines read-only across all current projects
        val projectEvaluations = safeProjects.map { project ->
            project to ProjectProgressEngine.evaluate(
                project = project,
                quizAttempts = safeQuizAttempts,
                personalXp = safeTotalXp
            )
        }

        val totalStakeholdersConsulted = safeProjects.sumOf {
            ProjectProgressEngine.countStakeholdersConsulted(it)
        }
        val totalPinnedDecisions = safeProjects.sumOf {
            ProjectProgressEngine.countPinnedDecisions(it)
        }
        val passedQuizCount = safeQuizAttempts.count { attempt ->
            attempt.totalQuestions > 0 &&
                (attempt.score.coerceAtLeast(0).toFloat() / attempt.totalQuestions.toFloat()) >= QUIZ_PASS_THRESHOLD
        }

        val nextPersonaForActive = activeProject?.let { project ->
            StakeholderPersona.entries.firstOrNull { persona ->
                !ProjectProgressEngine.hasInterviewedPersona(project, persona)
            } ?: StakeholderPersona.BUSINESS_STAKEHOLDER
        } ?: StakeholderPersona.BUSINESS_STAKEHOLDER

        val totalCompletedLifecycleSteps = safeProjects.sumOf { project ->
            project.analysisWorkspace.completedLifecycleSteps.distinct().size
        }
        val validQuizAttemptCount = safeQuizAttempts.count { it.totalQuestions > 0 }
        val level2XpThreshold = MilestoneProgression.xpRequiredForLevel(STAGE_1_MIN_LEVEL)

        // Stage 1: BA Foundations
        val stage1PracticeComplete = totalCompletedLifecycleSteps >= STAGE_1_MIN_LIFECYCLE_STEPS ||
            validQuizAttemptCount >= STAGE_1_MIN_QUIZ_ATTEMPTS
        val stage1PracticeLabel = when {
            totalCompletedLifecycleSteps >= STAGE_1_MIN_LIFECYCLE_STEPS ->
                "${STAGE_1_MIN_LIFECYCLE_STEPS}/$STAGE_1_MIN_LIFECYCLE_STEPS lifecycle steps"
            validQuizAttemptCount >= STAGE_1_MIN_QUIZ_ATTEMPTS ->
                "1/1 quiz attempt"
            else ->
                "${totalCompletedLifecycleSteps.coerceAtMost(STAGE_1_MIN_LIFECYCLE_STEPS)}/$STAGE_1_MIN_LIFECYCLE_STEPS steps or 0/1 quiz"
        }

        val stage1Checkpoints = listOf(
            RoadmapCheckpoint(
                id = "stage1_start_project",
                title = "Start your first BA project",
                detail = "Create or open a realistic simulated Business Analysis project.",
                progressLabel = "${safeProjects.size.coerceAtMost(1)}/1 project",
                isCompleted = safeProjects.isNotEmpty(),
                destination = MissionDestination.START_NEW_PROJECT
            ),
            RoadmapCheckpoint(
                id = "stage1_practice_activity",
                title = "Complete 2 lifecycle steps or 1 quiz attempt",
                detail = "Build initial hands-on momentum in the BA Lifecycle Studio or complete a BA Quiz.",
                progressLabel = stage1PracticeLabel,
                isCompleted = stage1PracticeComplete,
                destination = if (safeProjects.isEmpty()) {
                    MissionDestination.START_NEW_PROJECT
                } else {
                    MissionDestination.LIFECYCLE_STUDIO
                }
            ),
            RoadmapCheckpoint(
                id = "stage1_reach_level_2",
                title = "Reach BA Level $STAGE_1_MIN_LEVEL",
                detail = "Earn at least $level2XpThreshold XP through BA activities to unlock Level $STAGE_1_MIN_LEVEL.",
                progressLabel = "Level ${currentLevel.coerceAtMost(STAGE_1_MIN_LEVEL)}/$STAGE_1_MIN_LEVEL",
                isCompleted = currentLevel >= STAGE_1_MIN_LEVEL,
                destination = if (safeProjects.isEmpty()) {
                    MissionDestination.START_NEW_PROJECT
                } else {
                    MissionDestination.LIFECYCLE_STUDIO
                }
            )
        )

        // Stage 2: Discovery & Stakeholders
        val hasProblemNote = safeProjects.any { it.analysisWorkspace.problemStatementNote.isNotBlank() }

        val stage2Checkpoints = listOf(
            RoadmapCheckpoint(
                id = "stage2_consult_three_stakeholders",
                title = "Consult 3 stakeholders across projects",
                detail = "Gather balanced perspectives across Business, PO, Dev, and QA.",
                progressLabel = "${totalStakeholdersConsulted.coerceAtMost(STAGE_2_MIN_STAKEHOLDERS)}/$STAGE_2_MIN_STAKEHOLDERS consulted",
                isCompleted = totalStakeholdersConsulted >= STAGE_2_MIN_STAKEHOLDERS,
                destination = MissionDestination.STAKEHOLDER_CHAT,
                targetPersona = nextPersonaForActive
            ),
            RoadmapCheckpoint(
                id = "stage2_pin_two_decisions",
                title = "Pin 2 stakeholder decisions",
                detail = "Capture agreed scope and constraints in your Meeting Log.",
                progressLabel = "${totalPinnedDecisions.coerceAtMost(STAGE_2_MIN_PINNED_DECISIONS)}/$STAGE_2_MIN_PINNED_DECISIONS pinned",
                isCompleted = totalPinnedDecisions >= STAGE_2_MIN_PINNED_DECISIONS,
                destination = MissionDestination.MEETING_LOG
            ),
            RoadmapCheckpoint(
                id = "stage2_problem_statement_note",
                title = "Document a problem statement note",
                detail = "Record a clear problem statement note in the Analysis Workbench.",
                progressLabel = "${if (hasProblemNote) 1 else 0}/1 note",
                isCompleted = hasProblemNote,
                destination = MissionDestination.ANALYSIS_WORKBENCH
            )
        )

        // Stage 3: Requirements & Analysis
        val totalMoscowRated = safeProjects.sumOf { it.analysisWorkspace.storyMoscowRatings.size }
        val confirmedBaselinesCount = safeProjects.count { it.analysisWorkspace.isRequirementsConfirmed }
        val hasRiskNote = safeProjects.any { it.analysisWorkspace.riskAndAssumptionNote.isNotBlank() }
        val completedStrategyProcessSteps = safeProjects.sumOf { project ->
            val completedIds = project.analysisWorkspace.completedLifecycleSteps.toSet()
            BALifecycleEngine.buildStepsForProject(project).count { step ->
                step.phase in strategyAndProcessPhases && step.id in completedIds
            }
        }

        val stage3Checkpoints = listOf(
            RoadmapCheckpoint(
                id = "stage3_approve_baseline",
                title = "Approve a requirements baseline",
                detail = "Validate discovery, notes, and reviews to confirm a baseline.",
                progressLabel = "${confirmedBaselinesCount.coerceAtMost(1)}/1 baseline",
                isCompleted = confirmedBaselinesCount >= 1,
                destination = MissionDestination.ANALYSIS_WORKBENCH
            ),
            RoadmapCheckpoint(
                id = "stage3_moscow_prioritization",
                title = "Prioritize 3 stories with MoSCoW",
                detail = "Assign Must, Should, Could, or Won't priorities to user stories.",
                progressLabel = "${totalMoscowRated.coerceAtMost(STAGE_3_MIN_MOSCOW_STORIES)}/$STAGE_3_MIN_MOSCOW_STORIES prioritized",
                isCompleted = totalMoscowRated >= STAGE_3_MIN_MOSCOW_STORIES,
                destination = MissionDestination.ANALYSIS_WORKBENCH
            ),
            RoadmapCheckpoint(
                id = "stage3_risk_and_assumption_note",
                title = "Document risks and assumptions",
                detail = "Record at least one risk and assumption note in the Analysis Workbench.",
                progressLabel = "${if (hasRiskNote) 1 else 0}/1 note",
                isCompleted = hasRiskNote,
                destination = MissionDestination.ANALYSIS_WORKBENCH
            ),
            RoadmapCheckpoint(
                id = "stage3_strategy_process_steps",
                title = "Complete 3 strategy or process steps",
                detail = "Finish Strategic Business Case or Process Modelling steps in the Lifecycle Studio.",
                progressLabel = "${completedStrategyProcessSteps.coerceAtMost(STAGE_3_MIN_LIFECYCLE_STEPS)}/$STAGE_3_MIN_LIFECYCLE_STEPS steps",
                isCompleted = completedStrategyProcessSteps >= STAGE_3_MIN_LIFECYCLE_STEPS,
                destination = MissionDestination.LIFECYCLE_STUDIO
            )
        )

        // Stage 4: Delivery, Validation & Change
        val totalDoneStories = safeProjects.sumOf { project ->
            project.userStories.count { it.column == KanbanColumn.DONE }
        }
        val activeBacklogComplete = activeProject != null &&
            activeProject.userStories.isNotEmpty() &&
            activeProject.userStories.all { it.column == KanbanColumn.DONE }
        val storiesDeliveredComplete = totalDoneStories >= STAGE_4_MIN_DONE_STORIES || activeBacklogComplete
        val storiesProgressLabel = if (activeBacklogComplete && totalDoneStories < STAGE_4_MIN_DONE_STORIES) {
            val activeSize = activeProject.userStories.size
            "Active backlog done ($activeSize/$activeSize)"
        } else {
            "${totalDoneStories.coerceAtMost(STAGE_4_MIN_DONE_STORIES)}/$STAGE_4_MIN_DONE_STORIES stories done"
        }

        val doneStoriesWithVerifiedAc = safeProjects.sumOf { project ->
            project.userStories.count { story ->
                story.column == KanbanColumn.DONE &&
                    story.acceptanceCriteria.size >= BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA
            }
        }
        val activeStoriesAllHaveVerifiedAc = activeProject != null &&
            activeProject.userStories.isNotEmpty() &&
            activeProject.userStories.all { story ->
                story.acceptanceCriteria.size >= BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA
            }
        val acTargetCount = if (activeBacklogComplete) {
            activeProject.userStories.size
        } else {
            STAGE_4_MIN_DONE_STORIES
        }
        val acVerifiedCount = if (activeBacklogComplete) {
            activeProject.userStories.count {
                it.acceptanceCriteria.size >= BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA
            }
        } else {
            doneStoriesWithVerifiedAc
        }
        val acQualityComplete = if (activeBacklogComplete) {
            activeStoriesAllHaveVerifiedAc
        } else {
            doneStoriesWithVerifiedAc >= STAGE_4_MIN_DONE_STORIES
        }

        val completedDeliveryChangeSteps = safeProjects.sumOf { project ->
            val completedIds = project.analysisWorkspace.completedLifecycleSteps.toSet()
            BALifecycleEngine.buildStepsForProject(project).count { step ->
                step.phase in deliveryAndChangePhases && step.id in completedIds
            }
        }

        val stage4Checkpoints = listOf(
            RoadmapCheckpoint(
                id = "stage4_deliver_stories",
                title = "Deliver Kanban stories to Done",
                detail = "Move at least 3 stories across projects—or your full active backlog—to Done.",
                progressLabel = storiesProgressLabel,
                isCompleted = storiesDeliveredComplete,
                destination = MissionDestination.KANBAN_BOARD
            ),
            RoadmapCheckpoint(
                id = "stage4_verify_acceptance_criteria",
                title = "Verify Acceptance Criteria quality",
                detail = "Ensure delivered stories carry at least ${BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA} clear Acceptance Criteria.",
                progressLabel = "${acVerifiedCount.coerceAtMost(acTargetCount)}/$acTargetCount AC-verified",
                isCompleted = acQualityComplete,
                destination = MissionDestination.KANBAN_BOARD
            ),
            RoadmapCheckpoint(
                id = "stage4_delivery_change_steps",
                title = "Complete 4 delivery & change steps",
                detail = "Finish Agile Delivery, Validation, or Change Management lifecycle steps.",
                progressLabel = "${completedDeliveryChangeSteps.coerceAtMost(STAGE_4_MIN_LIFECYCLE_STEPS)}/$STAGE_4_MIN_LIFECYCLE_STEPS steps",
                isCompleted = completedDeliveryChangeSteps >= STAGE_4_MIN_LIFECYCLE_STEPS,
                destination = MissionDestination.LIFECYCLE_STUDIO
            )
        )

        // Practical BA Competency Aggregation across projects, decisions, quality gates & quizzes
        var totalDecisionAnswers = 0
        var totalBestDecisions = 0
        var totalGatesCount = 0
        var totalGatesPassed = 0
        var qualityGatedProjectsCount = 0
        var totalEvidenceChecks = 0
        var totalEvidencePassed = 0

        safeProjects.forEach { project ->
            val steps = BALifecycleEngine.buildStepsForProject(project)
            val answered = project.analysisWorkspace.lifecycleDecisionAnswers
            totalDecisionAnswers += answered.size
            totalBestDecisions += answered.count { (stepId, choiceIdx) ->
                steps.firstOrNull { it.id == stepId }
                    ?.decisionChallenge?.options?.getOrNull(choiceIdx)?.isBestBaChoice == true
            }

            val gates = BAGovernanceValidator.evaluateProjectReadiness(project)
            totalGatesCount += gates.size
            val passedForProject = gates.count { it.isReady }
            totalGatesPassed += passedForProject
            if (gates.isNotEmpty() && passedForProject == gates.size) {
                qualityGatedProjectsCount += 1
            }

            val stories = project.userStories
            val allStoriesHaveAc = stories.isNotEmpty() && stories.all {
                it.acceptanceCriteria.size >= BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA
            }
            val evidenceChecks = listOf(
                project.analysisWorkspace.problemStatementNote.isNotBlank(),
                project.analysisWorkspace.riskAndAssumptionNote.isNotBlank(),
                ProjectProgressEngine.countPinnedDecisions(project) > 0,
                project.analysisWorkspace.isRequirementsConfirmed,
                allStoriesHaveAc
            )
            totalEvidenceChecks += evidenceChecks.size
            totalEvidencePassed += evidenceChecks.count { it }
        }

        val validQuizzes = safeQuizAttempts.filter { it.totalQuestions > 0 }
        val assessmentAccuracyPercent = if (validQuizzes.isEmpty()) {
            0
        } else {
            val avgAcc = validQuizzes.map { attempt ->
                (attempt.score.coerceAtLeast(0).toFloat() / attempt.totalQuestions.toFloat()).coerceIn(0f, 1f)
            }.average()
            (avgAcc * 100.0).roundToInt().coerceIn(0, 100)
        }
        val decisionJudgmentPercent = if (totalDecisionAnswers > 0) {
            ((totalBestDecisions.toFloat() / totalDecisionAnswers.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        } else {
            0
        }
        val governanceQualityPercent = if (totalGatesCount > 0) {
            ((totalGatesPassed.toFloat() / totalGatesCount.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        } else {
            0
        }
        val deliverableEvidencePercent = if (totalEvidenceChecks > 0) {
            ((totalEvidencePassed.toFloat() / totalEvidenceChecks.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        } else {
            0
        }

        val activeDimensions = buildList {
            if (safeProjects.isNotEmpty()) {
                add(governanceQualityPercent)
                add(deliverableEvidencePercent)
            }
            if (totalDecisionAnswers > 0) {
                add(decisionJudgmentPercent)
            }
            if (validQuizzes.isNotEmpty()) {
                add(assessmentAccuracyPercent)
            }
        }
        val overallCompetencyPercent = if (activeDimensions.isEmpty()) {
            0
        } else {
            activeDimensions.average().roundToInt().coerceIn(0, 100)
        }
        val practicalCompetency = RoadmapCompetencySummary(
            overallCompetencyPercent = overallCompetencyPercent,
            decisionJudgmentPercent = decisionJudgmentPercent,
            decisionAnsweredCount = totalDecisionAnswers,
            governanceQualityPercent = governanceQualityPercent,
            deliverableEvidencePercent = deliverableEvidencePercent,
            assessmentAccuracyPercent = assessmentAccuracyPercent,
            qualityGatedProjectsCount = qualityGatedProjectsCount
        )

        val maxProjectCompetency = projectEvaluations.maxOfOrNull { (_, progress) ->
            progress.learnerCompetencyPercent
        } ?: 0
        val hasPracticalCompetencyVerified = qualityGatedProjectsCount >= 1 &&
            maxProjectCompetency >= STAGE_5_MIN_COMPETENCY_PERCENT

        // Stage 5: Portfolio & Competency Mastery
        val projectsAt70Count = projectEvaluations.count { (_, progress) ->
            progress.overallProjectCompletionPercent >= STAGE_5_PROJECT_PERCENT_THRESHOLD
        }

        val stage5Checkpoints = listOf(
            RoadmapCheckpoint(
                id = "stage5_two_projects_70",
                title = "Complete 2 projects to 70%+",
                detail = "Bring at least two separate BA projects to 70% or higher overall completion.",
                progressLabel = "${projectsAt70Count.coerceAtMost(STAGE_5_MIN_PROJECTS_AT_70)}/$STAGE_5_MIN_PROJECTS_AT_70 projects at 70%+",
                isCompleted = projectsAt70Count >= STAGE_5_MIN_PROJECTS_AT_70,
                destination = if (safeProjects.size >= STAGE_5_MIN_PROJECTS_AT_70) {
                    MissionDestination.LIFECYCLE_STUDIO
                } else {
                    MissionDestination.START_NEW_PROJECT
                }
            ),
            RoadmapCheckpoint(
                id = "stage5_practical_competency",
                title = "Pass BA quality gates & $STAGE_5_MIN_COMPETENCY_PERCENT%+ competency",
                detail = "Clear all 3 Kanban BA quality gates and reach $STAGE_5_MIN_COMPETENCY_PERCENT%+ practical competency (BA judgement, deliverables & quizzes) on a project.",
                progressLabel = "$maxProjectCompetency% · ${qualityGatedProjectsCount.coerceAtMost(1)}/1 gated",
                isCompleted = hasPracticalCompetencyVerified,
                destination = if (safeProjects.isEmpty()) {
                    MissionDestination.START_NEW_PROJECT
                } else {
                    MissionDestination.KANBAN_BOARD
                }
            ),
            RoadmapCheckpoint(
                id = "stage5_two_quizzes_80",
                title = "Pass 2 BA Quizzes at 80%+",
                detail = "Verify repeatable BA judgment across at least two high-scoring quiz attempts.",
                progressLabel = "${passedQuizCount.coerceAtMost(STAGE_5_MIN_PASSED_QUIZZES)}/$STAGE_5_MIN_PASSED_QUIZZES quizzes at 80%+",
                isCompleted = passedQuizCount >= STAGE_5_MIN_PASSED_QUIZZES,
                destination = MissionDestination.QUIZ
            ),
            RoadmapCheckpoint(
                id = "stage5_reach_level_10",
                title = "Reach BA Level 10",
                detail = "Advance your cumulative BA Quest progression to Level $STAGE_5_MIN_LEVEL or higher.",
                progressLabel = "Level ${currentLevel.coerceAtMost(STAGE_5_MIN_LEVEL)}/$STAGE_5_MIN_LEVEL",
                isCompleted = currentLevel >= STAGE_5_MIN_LEVEL,
                destination = MissionDestination.LIFECYCLE_STUDIO
            )
        )

        val rawStages = listOf(
            RawStageEvaluation(
                id = RoadmapStageId.FOUNDATIONS,
                checkpoints = stage1Checkpoints,
                defaultActionLabel = if (safeProjects.isEmpty()) "Start First Project" else "Continue Foundations",
                defaultDestination = if (safeProjects.isEmpty()) MissionDestination.START_NEW_PROJECT else MissionDestination.LIFECYCLE_STUDIO
            ),
            RawStageEvaluation(
                id = RoadmapStageId.DISCOVERY,
                checkpoints = stage2Checkpoints,
                defaultActionLabel = "Continue Discovery",
                defaultDestination = MissionDestination.STAKEHOLDER_CHAT,
                defaultTargetPersona = nextPersonaForActive
            ),
            RawStageEvaluation(
                id = RoadmapStageId.REQUIREMENTS_ANALYSIS,
                checkpoints = stage3Checkpoints,
                defaultActionLabel = "Open Analysis Workbench",
                defaultDestination = MissionDestination.ANALYSIS_WORKBENCH
            ),
            RawStageEvaluation(
                id = RoadmapStageId.DELIVERY_VALIDATION,
                checkpoints = stage4Checkpoints,
                defaultActionLabel = "Open Delivery Board",
                defaultDestination = MissionDestination.KANBAN_BOARD
            ),
            RawStageEvaluation(
                id = RoadmapStageId.PORTFOLIO_READINESS,
                checkpoints = stage5Checkpoints,
                defaultActionLabel = "Build Portfolio Mastery",
                defaultDestination = MissionDestination.QUIZ
            )
        )

        val firstIncompleteIndex = rawStages.indexOfFirst { !it.isAllComplete }

        val stages = rawStages.mapIndexed { index, raw ->
            val status = when {
                firstIncompleteIndex == -1 -> RoadmapStageStatus.COMPLETED
                index < firstIncompleteIndex -> RoadmapStageStatus.COMPLETED
                index == firstIncompleteIndex -> RoadmapStageStatus.ACTIVE
                else -> RoadmapStageStatus.LOCKED
            }
            val nextCheckpoint = raw.checkpoints.firstOrNull { !it.isCompleted }
            val earnedCount = raw.checkpoints.count { it.isCompleted }
            RoadmapStageSnapshot(
                stageNumber = raw.id.stageNumber,
                id = raw.id,
                title = raw.id.defaultTitle,
                subtitle = raw.id.subtitle,
                competencies = raw.id.competencies,
                status = status,
                checkpoints = raw.checkpoints,
                progressFraction = raw.progressFraction,
                percent = raw.percent,
                recommendedActionLabel = nextCheckpoint?.title ?: "Stage Complete",
                recommendedDestination = nextCheckpoint?.destination ?: raw.defaultDestination,
                recommendedTargetPersona = nextCheckpoint?.targetPersona ?: raw.defaultTargetPersona,
                earnedCriteriaCount = earnedCount,
                totalCriteriaCount = raw.checkpoints.size,
                isUnlocked = status != RoadmapStageStatus.LOCKED
            )
        }

        val completedStageCount = stages.count { it.status == RoadmapStageStatus.COMPLETED }
        val activeStage = stages.firstOrNull { it.status == RoadmapStageStatus.ACTIVE } ?: stages.last()
        val nextActionCheckpoint = activeStage.checkpoints.firstOrNull { !it.isCompleted }

        val overallReadinessFraction = (
            rawStages.sumOf { it.progressFraction.toDouble() } / rawStages.size.toDouble()
            ).toFloat().coerceIn(0f, 1f)
        val overallReadinessPercent = (overallReadinessFraction * 100f).roundToInt().coerceIn(0, 100)

        val recommendedNextTitle: String
        val recommendedNextReason: String
        val recommendedDestination: MissionDestination
        val recommendedTargetPersona: StakeholderPersona?

        if (firstIncompleteIndex == -1) {
            recommendedNextTitle = "Career Preparation Path Complete"
            recommendedNextReason = "All 5 career preparation stages are complete. Keep tackling advanced scenarios toward Level ${MilestoneProgression.MAX_LEVEL}."
            recommendedDestination = MissionDestination.START_NEW_PROJECT
            recommendedTargetPersona = null
        } else {
            recommendedNextTitle = nextActionCheckpoint?.title ?: activeStage.recommendedActionLabel
            recommendedNextReason = nextActionCheckpoint?.detail ?: activeStage.subtitle
            recommendedDestination = nextActionCheckpoint?.destination
                ?: activeStage.recommendedDestination
                ?: MissionDestination.LIFECYCLE_STUDIO
            recommendedTargetPersona = nextActionCheckpoint?.targetPersona
                ?: activeStage.recommendedTargetPersona
        }

        return JobReadyRoadmapSnapshot(
            overallReadinessPercent = overallReadinessPercent,
            overallReadinessFraction = overallReadinessFraction,
            currentActiveStage = activeStage,
            currentStageId = activeStage.id,
            completedStageCount = completedStageCount,
            stages = stages,
            recommendedNextTitle = recommendedNextTitle,
            recommendedNextReason = recommendedNextReason,
            recommendedDestination = recommendedDestination,
            recommendedTargetPersona = recommendedTargetPersona,
            currentLevel = currentLevel,
            currentRankTitle = currentRank.title,
            currentRank = currentRank,
            totalXp = safeTotalXp,
            earnedBadgeCount = earnedBadgeCount,
            projectCount = safeProjects.size,
            passedQuizCount = passedQuizCount,
            totalEarnedCriteriaCount = stages.sumOf { it.earnedCriteriaCount },
            totalCriteriaCount = stages.sumOf { it.totalCriteriaCount },
            practicalCompetency = practicalCompetency
        )
    }
}
