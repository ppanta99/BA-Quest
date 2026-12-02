package com.example.data.model

import kotlin.math.roundToInt

/**
 * Structured executive summary of any completed or in-progress BA project in the user's history.
 * Generated 100% locally on-device with zero external API latency or failure modes.
 */
data class ProjectExecutiveSummary(
    val projectId: String,
    val title: String,
    val companyName: String,
    val domain: String,
    val difficultyLabel: String,
    val difficultyTier: Int,
    val statusLabel: String,
    val overallCompletionPercent: Int,
    val executiveOverview: String,
    val businessGoal: String,
    val requirementsConfirmed: Boolean,
    val requirementsReviewedCount: Int,
    val requirementsTotalCount: Int,
    val problemStatementSummary: String,
    val riskAndAssumptionSummary: String,
    val moscowBreakdown: Map<MoSCoWPriority, List<String>>,
    val milestoneSnapshots: List<MilestoneSummaryRow>,
    val storiesDone: Int,
    val storiesTotal: Int,
    val storyPointsDone: Int,
    val storyPointsTotal: Int,
    val stakeholdersInterviewedCount: Int,
    val totalConversationTurns: Int,
    val pinnedDecisions: List<String>,
    val bestQuizScoreLabel: String?,
    val quizAttemptsCount: Int,
    val keyTakeaways: List<String>,
    val formattedShareReport: String,
    val unifiedOverallPercent: Int = overallCompletionPercent,
    val lifecycleCompletionPercent: Int = 0,
    val requirementsReadinessPercent: Int = 0,
    val stakeholderDiscoveryPercent: Int = 0,
    val sprintCompletionPercent: Int = 0,
    val learnerCompetencyPercent: Int = 0
)

data class MilestoneSummaryRow(
    val label: String,
    val percent: Int,
    val achieved: Boolean
)

/**
 * Local deterministic BA Executive Project Summarizer backed by [ProjectProgressEngine]
 * so every screen and summary report reflects identical, transparent progress metrics.
 */
object ProjectSummaryGenerator {

    fun summarize(
        project: BAProject,
        quizAttempts: List<QuizAttempt> = emptyList()
    ): ProjectExecutiveSummary {
        val analysisProgress = BAAnalysisEngine.evaluateProgress(project)
        val unified = ProjectProgressEngine.evaluate(project, quizAttempts)
        val totalStories = unified.storiesTotal
        val doneStories = unified.storiesDone
        val qaStories = unified.storiesInQa
        val inProgStories = unified.storiesInProgress
        val totalPoints = unified.sprintPlannedPoints
        val donePoints = unified.sprintCompletedPoints
        val stakeholdersCount = unified.stakeholdersConsultedCount
        val totalTurns = project.chatsByPersona.values.sumOf { it.size } + project.roundtableMessages.size

        val pinnedDecisions = buildList {
            project.chatsByPersona.values.flatten()
                .filter { it.isDecisionPinned }
                .forEach { msg ->
                    val note = msg.decisionNote?.takeIf { it.isNotBlank() } ?: msg.text.take(140)
                    add(note)
                }
            project.roundtableMessages
                .filter { it.isDecisionPinned }
                .forEach { msg ->
                    val note = msg.decisionNote?.takeIf { it.isNotBlank() } ?: msg.text.take(140)
                    add(note)
                }
        }.distinct().take(6)

        // Compute Project Progress Milestones (Requirements, Design, Testing) — aligned with ProjectProgressEngine
        val reqChecks = listOf(
            analysisProgress.isAlreadyConfirmed,
            stakeholdersCount >= 1,
            stakeholdersCount >= 2,
            pinnedDecisions.isNotEmpty()
        )
        val reqPercent = (reqChecks.count { it } * 100f / reqChecks.size).roundToInt()

        val storiesWithAc = project.userStories.count { it.acceptanceCriteria.size >= BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA }
        val designChecks = listOf(
            totalStories > 0 && storiesWithAc == totalStories,
            analysisProgress.ratedStoriesCount >= (totalStories.coerceAtLeast(1)),
            (inProgStories + qaStories + doneStories) >= 1
        )
        val designPercent = (designChecks.count { it } * 100f / designChecks.size).roundToInt()

        val projectQuizzes = quizAttempts.filter { it.projectId == project.id }
        val testingChecks = listOf(
            (qaStories + doneStories) >= 1,
            totalStories > 0 && doneStories >= 1,
            totalStories > 0 && doneStories == totalStories
        )
        val testingPercent = (testingChecks.count { it } * 100f / testingChecks.size).roundToInt()

        val milestones = listOf(
            MilestoneSummaryRow("Requirements", reqPercent, reqPercent == 100),
            MilestoneSummaryRow("Design", designPercent, designPercent == 100),
            MilestoneSummaryRow("Testing", testingPercent, testingPercent == 100)
        )
        val overallMilestonePercent = unified.milestoneCompletionPercent
        val statusLabel = unified.statusLabel

        // MoSCoW breakdown
        val moscowMap = MoSCoWPriority.entries.associateWith { priority ->
            project.userStories
                .filter { story -> project.analysisWorkspace.storyMoscowRatings[story.code] == priority }
                .map { "${it.code}: ${it.title}" }
        }

        val bestQuiz = projectQuizzes.maxByOrNull { it.score.toFloat() / it.totalQuestions.coerceAtLeast(1) }
        val bestQuizLabel = bestQuiz?.let {
            val pct = (it.score * 100f / it.totalQuestions.coerceAtLeast(1)).roundToInt()
            "${it.score}/${it.totalQuestions} ($pct% · +${it.xpEarned} XP)"
        }

        val problemSummary = project.analysisWorkspace.problemStatementNote
            .trim()
            .ifBlank {
                "Not yet documented — recommended focus: align on root causes behind \"${project.businessGoal}\"."
            }
        val riskSummary = project.analysisWorkspace.riskAndAssumptionNote
            .trim()
            .ifBlank {
                val primaryConstraint = project.constraints.firstOrNull()
                    ?: "delivery timeline and cross-team dependencies"
                "No custom risk log recorded yet — key project constraint to watch: $primaryConstraint."
            }

        val executiveOverview = buildString {
            append("${project.title} (${project.companyName} · ${project.domain}) is a ")
            append("${project.difficultyLabel}-tier initiative currently at ${unified.overallProjectCompletionPercent}% overall completion ")
            append("($overallMilestonePercent% delivery milestones · $statusLabel). ")
            append("Sprint progress stands at $doneStories of $totalStories user stories completed ($donePoints/$totalPoints story points), ")
            append("with $stakeholdersCount/4 stakeholders consulted")
            if (pinnedDecisions.isNotEmpty()) {
                append(" and ${pinnedDecisions.size} key decision${if (pinnedDecisions.size == 1) "" else "s"} archived")
            }
            append(".")
        }

        val takeaways = buildList {
            if (analysisProgress.isAlreadyConfirmed) {
                add("Requirements baseline formally approved (${analysisProgress.confirmedCount}/${analysisProgress.totalRequirements} items signed off after stakeholder discovery).")
            } else {
                add("Requirements baseline is still open (${analysisProgress.reviewedCount}/${analysisProgress.totalRequirements} reviewed; ${unified.requirementsReadinessPercent}% ready) — validate with stakeholders and lock baseline in the Analysis Workbench.")
            }
            if (stakeholdersCount == 4) {
                add("Full 360° stakeholder coverage achieved across Business, PO, Dev, and QA.")
            } else {
                add("$stakeholdersCount of 4 stakeholder perspectives captured (${unified.stakeholderDiscoveryPercent}% discovery); interviewing remaining roles reduces late rework.")
            }
            if (doneStories == totalStories && totalStories > 0) {
                add("100% of sprint backlog stories reached Done through BA stage gates.")
            } else if (totalStories > 0) {
                val remaining = totalStories - doneStories
                add("$remaining user stor${if (remaining == 1) "y remains" else "ies remain"} active on Kanban ($inProgStories In Progress, $qaStories QA Review).")
            }
            if (bestQuizLabel != null) {
                add("Scenario quiz validated project mastery with best score $bestQuizLabel.")
            } else {
                add("No scenario quiz taken yet for this project — taking the 5-question quiz boosts User Profile XP.")
            }
        }

        val reportText = buildString {
            appendLine("=== BA PROJECT EXECUTIVE SUMMARY ===")
            appendLine("Project: ${project.title}")
            appendLine("Company & Domain: ${project.companyName} · ${project.domain} (${project.difficultyLabel})")
            appendLine("Status: $statusLabel (Overall ${unified.overallProjectCompletionPercent}% · Milestones $overallMilestonePercent%)")
            appendLine()
            appendLine("Synchronized Progress Breakdown:")
            appendLine("- Stakeholder Discovery: ${unified.stakeholderDiscoveryPercent}% ($stakeholdersCount/4 consulted)")
            appendLine("- Requirements Readiness: ${unified.requirementsReadinessPercent}% (Baseline Approved: ${if (analysisProgress.isAlreadyConfirmed) "Yes" else "Pending"})")
            appendLine("- BA Lifecycle Studio: ${unified.lifecycleCompletionPercent}% (${unified.lifecycleCompletedSteps}/${unified.lifecycleTotalSteps} steps)")
            appendLine("- ${unified.sprintPointsLabel} ($doneStories/$totalStories stories Done)")
            appendLine("- Learner Competency: ${unified.learnerCompetencyPercent}%")
            appendLine()
            appendLine("Executive Overview:")
            appendLine(executiveOverview)
            appendLine()
            appendLine("Business Objective:")
            appendLine(project.businessGoal)
            appendLine()
            appendLine("Requirements & Analysis:")
            appendLine("- Baseline Approved: ${if (analysisProgress.isAlreadyConfirmed) "Yes" else "Pending"} (${analysisProgress.reviewedCount}/${analysisProgress.totalRequirements})")
            appendLine("- Root Cause / Problem: $problemSummary")
            appendLine("- Risks & Assumptions: $riskSummary")
            appendLine()
            appendLine("Project Progress Milestones:")
            milestones.forEach { m ->
                appendLine("- ${m.label}: ${m.percent}%${if (m.achieved) " (Achieved)" else ""}")
            }
            appendLine()
            appendLine("Delivery & Stakeholder Activity:")
            appendLine("- Stories Done: $doneStories/$totalStories ($donePoints/$totalPoints pts)")
            appendLine("- Stakeholders Interviewed: $stakeholdersCount/4 ($totalTurns messages)")
            if (bestQuizLabel != null) {
                appendLine("- Best Scenario Quiz: $bestQuizLabel")
            }
            if (pinnedDecisions.isNotEmpty()) {
                appendLine()
                appendLine("Pinned Decisions:")
                pinnedDecisions.forEach { d -> appendLine("- $d") }
            }
            appendLine()
            appendLine("Key BA Takeaways:")
            takeaways.forEach { t -> appendLine("• $t") }
        }.trim()

        return ProjectExecutiveSummary(
            projectId = project.id,
            title = project.title,
            companyName = project.companyName,
            domain = project.domain,
            difficultyLabel = project.difficultyLabel,
            difficultyTier = project.difficultyTier,
            statusLabel = statusLabel,
            overallCompletionPercent = overallMilestonePercent,
            executiveOverview = executiveOverview,
            businessGoal = project.businessGoal,
            requirementsConfirmed = analysisProgress.isAlreadyConfirmed,
            requirementsReviewedCount = analysisProgress.reviewedCount,
            requirementsTotalCount = analysisProgress.totalRequirements,
            problemStatementSummary = problemSummary,
            riskAndAssumptionSummary = riskSummary,
            moscowBreakdown = moscowMap,
            milestoneSnapshots = milestones,
            storiesDone = doneStories,
            storiesTotal = totalStories,
            storyPointsDone = donePoints,
            storyPointsTotal = totalPoints,
            stakeholdersInterviewedCount = stakeholdersCount,
            totalConversationTurns = totalTurns,
            pinnedDecisions = pinnedDecisions,
            bestQuizScoreLabel = bestQuizLabel,
            quizAttemptsCount = projectQuizzes.size,
            keyTakeaways = takeaways,
            formattedShareReport = reportText,
            unifiedOverallPercent = unified.overallProjectCompletionPercent,
            lifecycleCompletionPercent = unified.lifecycleCompletionPercent,
            requirementsReadinessPercent = unified.requirementsReadinessPercent,
            stakeholderDiscoveryPercent = unified.stakeholderDiscoveryPercent,
            sprintCompletionPercent = unified.sprintCompletionPercent,
            learnerCompetencyPercent = unified.learnerCompetencyPercent
        )
    }
}
