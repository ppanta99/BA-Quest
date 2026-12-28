package com.example.data.model

import com.squareup.moshi.JsonClass

enum class RequirementReviewStatus(val label: String) {
    DRAFT("Draft"),
    PENDING("Pending Review"),
    UNDER_REVIEW("Under Review"),
    NEEDS_CLARIFICATION("Needs Clarification"),
    CONFIRMED("Reviewed"),
    VALIDATED("Stakeholder Validated"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    DEFERRED("Deferred"),
    CHANGED("Changed");

    /** True when the learner has reviewed or triaged this item (distinct from formal stakeholder approval). */
    val isLearnerReviewed: Boolean
        get() = this == UNDER_REVIEW ||
            this == CONFIRMED ||
            this == VALIDATED ||
            this == APPROVED ||
            this == DEFERRED ||
            this == REJECTED

    /** True when the item has cleared clarification and is eligible for baseline sign-off once stakeholder discovery occurs. */
    val isClearedForBaseline: Boolean
        get() = this == CONFIRMED ||
            this == VALIDATED ||
            this == APPROVED ||
            this == DEFERRED ||
            this == REJECTED

    /** True when validated with a stakeholder or formally approved. */
    val isStakeholderValidated: Boolean
        get() = this == VALIDATED || this == APPROVED

    /** True when the item is blocked on clarification or changed scope. */
    val needsClarification: Boolean
        get() = this == NEEDS_CLARIFICATION || this == CHANGED
}

enum class MoSCoWPriority(
    val label: String,
    val shortCode: String,
    val guidance: String
) {
    MUST_HAVE(
        label = "Must Have",
        shortCode = "MUST",
        guidance = "Essential for launch — MVP fails without it."
    ),
    SHOULD_HAVE(
        label = "Should Have",
        shortCode = "SHOULD",
        guidance = "High value, important right after core launch."
    ),
    COULD_HAVE(
        label = "Could Have",
        shortCode = "COULD",
        guidance = "Helpful polish if sprint capacity allows."
    ),
    WONT_HAVE(
        label = "Won't Have (Now)",
        shortCode = "WON'T",
        guidance = "Explicitly parked for Phase 2 to stop scope creep."
    )
}

@JsonClass(generateAdapter = true)
data class RequirementHistoryEntry(
    val id: String = java.util.UUID.randomUUID().toString(),
    val requirementId: String,
    val previousStatus: String,
    val newStatus: String,
    val actor: String = "Learner BA",
    val note: String = "",
    val version: Int = 1,
    val timestampMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class ProjectAnalysisWorkspace(
    val requirementStatuses: Map<String, RequirementReviewStatus> = emptyMap(),
    val storyMoscowRatings: Map<String, MoSCoWPriority> = emptyMap(),
    val problemStatementNote: String = "",
    val riskAndAssumptionNote: String = "",
    val isRequirementsConfirmed: Boolean = false,
    val confirmedAtMillis: Long? = null,
    val completedLifecycleSteps: List<String> = emptyList(),
    val lifecycleDecisionAnswers: Map<String, Int> = emptyMap(),
    val lifecycleUserNotes: Map<String, String> = emptyMap(),
    val lifecycleLabData: Map<String, String> = emptyMap(),
    val awardedXpEventIds: List<String> = emptyList(),
    val requirementHistory: List<RequirementHistoryEntry> = emptyList()
)

data class RequirementCheckItem(
    val id: String,
    val category: String,
    val title: String,
    val detail: String,
    val recommendedPersona: StakeholderPersona,
    val clarificationQuestion: String
)

data class AnalysisProgressSnapshot(
    val totalRequirements: Int,
    val confirmedCount: Int,
    val clarificationCount: Int,
    val pendingCount: Int,
    val totalStories: Int,
    val ratedStoriesCount: Int,
    val hasProblemAnalysis: Boolean,
    val hasRiskAnalysis: Boolean,
    val isAlreadyConfirmed: Boolean,
    val isReadyToConfirmBaseline: Boolean,
    val missingSteps: List<String>,
    val reviewedCount: Int = confirmedCount,
    val stakeholderValidatedCount: Int = 0,
    val stakeholderDiscoveryCount: Int = 0,
    val hasStakeholderDiscovery: Boolean = false
) {
    val requirementProgressFraction: Float
        get() = if (totalRequirements == 0) 1f else reviewedCount.toFloat() / totalRequirements.toFloat()

    val hasAnyAnalysisWork: Boolean
        get() = (totalStories > 0 && ratedStoriesCount >= totalStories) || hasProblemAnalysis || hasRiskAnalysis
}

enum class ConfusionActionTarget {
    OPEN_ANALYSIS_WORKBENCH,
    ASK_BUSINESS_STAKEHOLDER,
    ASK_PRODUCT_OWNER,
    ASK_DEVELOPER,
    ASK_QA_TESTER,
    OPEN_ROUNDTABLE,
    OPEN_KANBAN,
    OPEN_MEETING_LOG,
    OPEN_QUIZ,
    CREATE_NEW_PROJECT
}

data class ConfusionTipOption(
    val id: String,
    val confusionPrompt: String,
    val baTipTitle: String,
    val actionableAdvice: String,
    val exampleQuestion: String?,
    val actionLabel: String,
    val actionTarget: ConfusionActionTarget,
    val priorityTag: String
)

data class BAFrameworkTip(
    val id: String,
    val name: String,
    val whenToUse: String,
    val projectExample: String
)

/**
 * Pure domain engine powering initial Requirements Confirmation, hands-on BA Analysis
 * (MoSCoW scoping, Root Cause & Risk notes), and context-aware "Confused? What can a BA do?"
 * coaching tips tailored to the active project — 100% local and offline.
 */
object BAAnalysisEngine {

    const val BASELINE_CONFIRMATION_XP = 30
    private const val MIN_ANALYSIS_NOTE_LENGTH = 12

    fun countStakeholdersDiscovered(project: BAProject): Int {
        val consulted = mutableSetOf<String>()
        project.chatsByPersona.forEach { (personaKey, messages) ->
            if (messages.any { it.sender == MessageSender.STAKEHOLDER }) {
                consulted.add(personaKey)
            }
        }
        project.roundtableMessages
            .filter { it.sender == MessageSender.STAKEHOLDER }
            .forEach { consulted.add(it.personaKey) }
        return consulted.size.coerceAtMost(StakeholderPersona.entries.size)
    }

    fun buildRequirementItems(project: BAProject): List<RequirementCheckItem> {
        val items = mutableListOf<RequirementCheckItem>()

        items.add(
            RequirementCheckItem(
                id = "goal",
                category = "Business Goal",
                title = "Core Objective & Measurable Outcome",
                detail = project.businessGoal,
                recommendedPersona = StakeholderPersona.BUSINESS_STAKEHOLDER,
                clarificationQuestion = "Elena, before I confirm our business goal (${project.businessGoal}), how will leadership measure success and what happens if we miss this target?"
            )
        )

        project.constraints.forEachIndexed { idx, constraint ->
            items.add(
                RequirementCheckItem(
                    id = "constraint_$idx",
                    category = "Constraint",
                    title = "Rule / Constraint #${idx + 1}",
                    detail = constraint,
                    recommendedPersona = StakeholderPersona.SOFTWARE_DEVELOPER,
                    clarificationQuestion = "Priya, can you clarify how we should design around this constraint: \"$constraint\"? Are there hidden technical limits I should note?"
                )
            )
        }

        project.userStories.forEach { story ->
            items.add(
                RequirementCheckItem(
                    id = "story_${story.code}",
                    category = "User Story Scope",
                    title = "${story.code}: ${story.title}",
                    detail = story.description,
                    recommendedPersona = StakeholderPersona.PRODUCT_OWNER,
                    clarificationQuestion = "Marcus, for ${story.code} (${story.title}), is this a Must-Have for release 1 or can parts of it move to Phase 2?"
                )
            )
        }

        return items
    }

    fun evaluateProgress(project: BAProject): AnalysisProgressSnapshot {
        val items = buildRequirementItems(project)
        val workspace = project.analysisWorkspace

        var reviewed = 0
        var clearedForBaseline = 0
        var stakeholderValidated = 0
        var needsInfo = 0
        var pending = 0

        items.forEach { item ->
            val status = workspace.requirementStatuses[item.id] ?: RequirementReviewStatus.PENDING
            if (status.isLearnerReviewed) reviewed++
            if (status.isClearedForBaseline) clearedForBaseline++
            if (status.isStakeholderValidated) stakeholderValidated++
            when {
                status.needsClarification -> needsInfo++
                !status.isClearedForBaseline -> pending++
            }
        }

        val discoveredStakeholders = countStakeholdersDiscovered(project)
        val hasDiscovery = discoveredStakeholders >= 1

        val storyCodes = project.userStories.map { it.code }.toSet()
        val ratedStories = storyCodes.count { it in workspace.storyMoscowRatings }
        val hasProblem = workspace.problemStatementNote.trim().length >= MIN_ANALYSIS_NOTE_LENGTH
        val hasRisk = workspace.riskAndAssumptionNote.trim().length >= MIN_ANALYSIS_NOTE_LENGTH
        val allStoriesRated = storyCodes.isNotEmpty() && ratedStories == storyCodes.size
        val hasAnalysisWork = allStoriesRated || hasProblem || hasRisk

        val missing = mutableListOf<String>()
        if (needsInfo > 0) {
            missing.add("Resolve $needsInfo flagged requirement${if (needsInfo == 1) "" else "s"} by asking stakeholders, then mark Validated")
        }
        if (pending > 0) {
            missing.add("Review and validate the remaining $pending requirement${if (pending == 1) "" else "s"}")
        }
        if (!hasDiscovery) {
            missing.add("Interview at least 1 stakeholder (Business or Product Owner) before formally approving the requirements baseline")
        }
        if (!hasAnalysisWork) {
            missing.add("Complete at least 1 BA analysis step (rate all stories with MoSCoW or write a Problem/Risk note)")
        }

        // BUG-001 fix: Baseline approval strictly requires stakeholder discovery in addition to learner review & analysis.
        val ready = items.isNotEmpty() &&
            clearedForBaseline == items.size &&
            needsInfo == 0 &&
            hasDiscovery &&
            hasAnalysisWork

        return AnalysisProgressSnapshot(
            totalRequirements = items.size,
            confirmedCount = clearedForBaseline,
            clarificationCount = needsInfo,
            pendingCount = pending,
            totalStories = storyCodes.size,
            ratedStoriesCount = ratedStories,
            hasProblemAnalysis = hasProblem,
            hasRiskAnalysis = hasRisk,
            isAlreadyConfirmed = workspace.isRequirementsConfirmed,
            isReadyToConfirmBaseline = ready,
            missingSteps = missing,
            reviewedCount = reviewed,
            stakeholderValidatedCount = stakeholderValidated,
            stakeholderDiscoveryCount = discoveredStakeholders,
            hasStakeholderDiscovery = hasDiscovery
        )
    }

    /**
     * Returns an honest, single-line summary of baseline approval readiness derived directly
     * from [evaluateProgress], never claiming readiness while requirements remain unreviewed
     * or flagged, or while discovery/analysis prerequisites are unmet.
     */
    fun baselineStatusSummary(progress: AnalysisProgressSnapshot): String = when {
        progress.isAlreadyConfirmed ->
            "Baseline approved · ${progress.reviewedCount}/${progress.totalRequirements} requirements reviewed"
        progress.isReadyToConfirmBaseline ->
            "${progress.reviewedCount}/${progress.totalRequirements} reviewed · Ready to approve baseline"
        progress.clarificationCount > 0 ->
            "Resolve ${progress.clarificationCount} flagged requirement${if (progress.clarificationCount == 1) "" else "s"} before approval (${progress.reviewedCount}/${progress.totalRequirements} reviewed)"
        !progress.hasStakeholderDiscovery ->
            "Interview a stakeholder first · ${progress.reviewedCount}/${progress.totalRequirements} reviewed"
        progress.pendingCount > 0 ->
            "Review ${progress.pendingCount} remaining requirement${if (progress.pendingCount == 1) "" else "s"} before approval (${progress.confirmedCount}/${progress.totalRequirements} cleared)"
        progress.totalRequirements == 0 ->
            "No requirements generated yet"
        else ->
            "Complete MoSCoW ratings or Problem/Risk notes before approval"
    }

    fun starterProblemAngles(project: BAProject): List<String> {
        val topMetric = project.keyMetrics.firstOrNull() ?: project.businessGoal
        return listOf(
            "Root cause: ${project.companyName} currently lacks a streamlined workflow for ${project.title}, which blocks achieving \"$topMetric\".",
            "User pain point: Staff and end users lose time to manual workarounds; solving ${project.userStories.firstOrNull()?.code ?: "US-01"} first removes the biggest bottleneck."
        )
    }

    fun starterRiskAngles(project: BAProject): List<String> {
        val topConstraint = project.constraints.firstOrNull() ?: "tight rollout schedule"
        return listOf(
            "Key constraint risk: \"$topConstraint\" could delay launch if technical edge cases are not confirmed with Engineering early.",
            "Assumption to verify: All stakeholders agree on MVP scope and testable acceptance criteria before Sprint 1 starts."
        )
    }

    /**
     * Picks the single most helpful next step based on the active project's real state.
     */
    fun buildRecommendedNextStep(project: BAProject?): ConfusionTipOption {
        if (project == null) {
            return ConfusionTipOption(
                id = "rec_create_project",
                confusionPrompt = "Not sure where to start?",
                baTipTitle = "Generate your first easy Starter project",
                actionableAdvice = "Start with a simple 2-story project so you can practice confirming requirements, interviewing stakeholders, and planning a backlog step by step.",
                exampleQuestion = null,
                actionLabel = "Create Starter Project",
                actionTarget = ConfusionActionTarget.CREATE_NEW_PROJECT,
                priorityTag = "STEP 1"
            )
        }

        val progress = evaluateProgress(project)
        val items = buildRequirementItems(project)
        val flaggedItem = items.firstOrNull {
            project.analysisWorkspace.requirementStatuses[it.id]?.needsClarification == true
        }

        if (flaggedItem != null) {
            return ConfusionTipOption(
                id = "rec_resolve_flag",
                confusionPrompt = "You flagged a requirement that needs clarification",
                baTipTitle = "Ask ${flaggedItem.recommendedPersona.personName} (${flaggedItem.recommendedPersona.shortName}) right now",
                actionableAdvice = "Great BA instinct! Never guess an unclear requirement. Ask ${flaggedItem.recommendedPersona.personName} directly about \"${flaggedItem.title}\", then return to validate it.",
                exampleQuestion = flaggedItem.clarificationQuestion,
                actionLabel = "Ask ${flaggedItem.recommendedPersona.personName}",
                actionTarget = actionTargetForPersona(flaggedItem.recommendedPersona),
                priorityTag = "CLARIFY FIRST"
            )
        }

        if (!project.analysisWorkspace.isRequirementsConfirmed && !progress.hasStakeholderDiscovery && progress.reviewedCount > 0) {
            return ConfusionTipOption(
                id = "rec_discovery_before_baseline",
                confusionPrompt = "Why can't I approve the requirements baseline yet?",
                baTipTitle = "Validate Requirements with Stakeholders First",
                actionableAdvice = "In real Business Analysis, requirements are never formally approved before stakeholder discovery. Interview Elena (Business) or Marcus (Product Owner) to verify goals and constraints first.",
                exampleQuestion = "Elena, before I baseline our requirements for ${project.title}, can you confirm the top KPI and any hidden scope boundaries?",
                actionLabel = "Interview Elena",
                actionTarget = ConfusionActionTarget.ASK_BUSINESS_STAKEHOLDER,
                priorityTag = "DISCOVERY REQUIRED"
            )
        }

        if (!project.analysisWorkspace.isRequirementsConfirmed) {
            return ConfusionTipOption(
                id = "rec_confirm_reqs",
                confusionPrompt = "Requirements are not baselined yet",
                baTipTitle = "Review Requirements, Interview Stakeholders & Complete Analysis",
                actionableAdvice = "Start every BA engagement by reviewing goals, constraints, and stories, validating assumptions with stakeholders, rating MoSCoW priorities, and logging key risks.",
                exampleQuestion = null,
                actionLabel = "Open Requirements & Analysis",
                actionTarget = ConfusionActionTarget.OPEN_ANALYSIS_WORKBENCH,
                priorityTag = "START HERE"
            )
        }

        val readiness = BAGovernanceValidator.evaluateProjectReadiness(project)
        val hasDiscovery = readiness[0].requirements.firstOrNull()?.isMet == true
        val hasDev = readiness[1].requirements.firstOrNull { it.id == "req_dev_alignment" }?.isMet == true
        val hasDecision = readiness[1].requirements.firstOrNull { it.id == "req_decision_logged" }?.isMet == true
        val hasQa = readiness[2].requirements.firstOrNull()?.isMet == true
        val allDone = project.userStories.isNotEmpty() && project.userStories.all { it.column == KanbanColumn.DONE }

        return when {
            !hasDiscovery -> ConfusionTipOption(
                id = "rec_discovery",
                confusionPrompt = "Requirements confirmed — what do I do next?",
                baTipTitle = "Hold a Discovery Interview or All-Hands Roundtable",
                actionableAdvice = "Validate your business KPIs and MVP scope with Elena (Business) and Marcus (Product Owner) so your stories unlock Definition of Ready on the Kanban board.",
                exampleQuestion = "Elena and Marcus, now that I reviewed our initial requirements for ${project.title}, which KPI and MVP story matter most for Release 1?",
                actionLabel = "Open All-Hands Table",
                actionTarget = ConfusionActionTarget.OPEN_ROUNDTABLE,
                priorityTag = "NEXT STEP"
            )
            !hasDev -> ConfusionTipOption(
                id = "rec_dev",
                confusionPrompt = "How do I prepare stories for engineering & QA?",
                baTipTitle = "Check technical feasibility with Priya (Developer)",
                actionableAdvice = "Before moving stories to QA Review, consult Priya about constraints, API limits, and edge cases so developers aren't blocked mid-sprint.",
                exampleQuestion = "Priya, looking at ${project.constraints.firstOrNull() ?: "our technical constraints"}, what implementation risks or NFRs should I add to our stories?",
                actionLabel = "Ask Priya (Dev)",
                actionTarget = ConfusionActionTarget.ASK_DEVELOPER,
                priorityTag = "NEXT STEP"
            )
            !hasDecision -> ConfusionTipOption(
                id = "rec_pin_decision",
                confusionPrompt = "Why is QA Review locked on my Kanban board?",
                baTipTitle = "Pin at least 1 Key Decision in the Meeting Log",
                actionableAdvice = "Real BAs keep a written audit trail of stakeholder trade-offs. Bookmark any important reply in Chat or review your Meeting Log to satisfy BA governance.",
                exampleQuestion = null,
                actionLabel = "Open Meeting Log",
                actionTarget = ConfusionActionTarget.OPEN_MEETING_LOG,
                priorityTag = "GOVERNANCE"
            )
            !hasQa -> ConfusionTipOption(
                id = "rec_qa",
                confusionPrompt = "How do I get stories signed off as Done?",
                baTipTitle = "Review edge cases & negative flows with Devon (QA)",
                actionableAdvice = "Talk to Devon (QA Tester) to make sure boundary conditions, error messages, and acceptance criteria are testable before closing stories.",
                exampleQuestion = "Devon, what failure states or edge cases should we add to ${project.userStories.firstOrNull()?.code ?: "US-01"} before marking it Done?",
                actionLabel = "Ask Devon (QA)",
                actionTarget = ConfusionActionTarget.ASK_QA_TESTER,
                priorityTag = "QA SIGN-OFF"
            )
            !allDone -> ConfusionTipOption(
                id = "rec_kanban",
                confusionPrompt = "All stakeholders are aligned — what's left?",
                baTipTitle = "Advance your verified stories across the Kanban board",
                actionableAdvice = "Move stories step by step from Backlog → In Progress → QA / Review → Done to complete sprint delivery and earn XP toward your next badge!",
                exampleQuestion = null,
                actionLabel = "Open Kanban Board",
                actionTarget = ConfusionActionTarget.OPEN_KANBAN,
                priorityTag = "DELIVERY"
            )
            else -> ConfusionTipOption(
                id = "rec_quiz",
                confusionPrompt = "Sprint complete! How do I level up faster?",
                baTipTitle = "Take the 5-Question BA Scenario Quiz",
                actionableAdvice = "Test your BA judgment on ${project.title} to earn up to +200 XP toward your next 10-level milestone badge and Level 100!",
                exampleQuestion = null,
                actionLabel = "Start Scenario Quiz",
                actionTarget = ConfusionActionTarget.OPEN_QUIZ,
                priorityTag = "EARN XP"
            )
        }
    }

    /**
     * Full menu of practical options a BA can take whenever they feel confused or unsure.
     */
    fun buildConfusionOptions(project: BAProject?): List<ConfusionTipOption> {
        val projectTitle = project?.title ?: "your active project"
        val firstStory = project?.userStories?.firstOrNull()
        val firstConstraint = project?.constraints?.firstOrNull() ?: "project constraints"

        return listOf(
            ConfusionTipOption(
                id = "opt_business_why",
                confusionPrompt = "Confused about WHY we're building this or what success looks like?",
                baTipTitle = "Clarify ROI & Business Goals with Elena (Business)",
                actionableAdvice = "Ask about the #1 metric that justifies budget, hard deadlines, and what pain the business feels today.",
                exampleQuestion = "Elena, what is the #1 business KPI $projectTitle must move first, and is there a hard deadline we cannot miss?",
                actionLabel = "Ask Elena",
                actionTarget = ConfusionActionTarget.ASK_BUSINESS_STAKEHOLDER,
                priorityTag = "BUSINESS WHY"
            ),
            ConfusionTipOption(
                id = "opt_scope_priority",
                confusionPrompt = "Unsure what belongs in MVP vs. Phase 2?",
                baTipTitle = "Prioritize MoSCoW Scope with Marcus (Product Owner)",
                actionableAdvice = "When scope feels too big, use MoSCoW (Must / Should / Could / Won't) with the Product Owner to slice a crisp, achievable first release.",
                exampleQuestion = "Marcus, between ${firstStory?.code ?: "our core stories"} and secondary features, what is strict Must-Have MVP vs. Phase 2?",
                actionLabel = "Ask Marcus",
                actionTarget = ConfusionActionTarget.ASK_PRODUCT_OWNER,
                priorityTag = "SCOPE & MVP"
            ),
            ConfusionTipOption(
                id = "opt_tech_limits",
                confusionPrompt = "Stuck on technical constraints, APIs, or feasibility?",
                baTipTitle = "Check Architecture & Constraints with Priya (Developer)",
                actionableAdvice = "BAs don't code the solution, but strong BAs uncover integration limits, offline needs, and data rules before committing timelines.",
                exampleQuestion = "Priya, regarding \"$firstConstraint\", what technical risks or non-functional requirements should I document right now?",
                actionLabel = "Ask Priya",
                actionTarget = ConfusionActionTarget.ASK_DEVELOPER,
                priorityTag = "FEASIBILITY"
            ),
            ConfusionTipOption(
                id = "opt_testable_ac",
                confusionPrompt = "Unsure how to write clear, testable Acceptance Criteria?",
                baTipTitle = "Tighten Edge Cases with Devon (QA Tester)",
                actionableAdvice = "Use Given / When / Then format and ask QA what happens when inputs are empty, offline, duplicated, or unauthorized.",
                exampleQuestion = "Devon, are any acceptance criteria on ${firstStory?.code ?: "our stories"} too vague to test, and what negative edge cases should we add?",
                actionLabel = "Ask Devon",
                actionTarget = ConfusionActionTarget.ASK_QA_TESTER,
                priorityTag = "ACCEPTANCE CRITERIA"
            ),
            ConfusionTipOption(
                id = "opt_conflict_table",
                confusionPrompt = "Stakeholders seem to want different things?",
                baTipTitle = "Bring Everyone Together at the All-Hands Table",
                actionableAdvice = "When Business wants speed, Dev flags risk, and QA wants stricter checks, facilitate a single roundtable so everyone aligns and you can pin the agreed decision.",
                exampleQuestion = "@all Let's align on our confirmed requirements and biggest risk for $projectTitle before sprint execution.",
                actionLabel = "Open Roundtable",
                actionTarget = ConfusionActionTarget.OPEN_ROUNDTABLE,
                priorityTag = "ALIGNMENT"
            ),
            ConfusionTipOption(
                id = "opt_analysis_workbench",
                confusionPrompt = "Need a structured place to organize your thoughts?",
                baTipTitle = "Use the Requirements & BA Analysis Workbench",
                actionableAdvice = "Review each requirement one by one, flag unclear items instead of guessing, rate stories with MoSCoW, and jot down your root-cause and risk notes.",
                exampleQuestion = null,
                actionLabel = "Open Workbench",
                actionTarget = ConfusionActionTarget.OPEN_ANALYSIS_WORKBENCH,
                priorityTag = "ANALYSIS"
            )
        )
    }

    fun buildFrameworkTips(project: BAProject?): List<BAFrameworkTip> {
        val goal = project?.businessGoal ?: "reduce turnaround time and errors"
        val story = project?.userStories?.firstOrNull()
        val constraint = project?.constraints?.firstOrNull() ?: "privacy and speed rules"
        return listOf(
            BAFrameworkTip(
                id = "fw_5whys",
                name = "5 Whys (Root Cause)",
                whenToUse = "Use when a stakeholder asks for a feature before explaining the underlying problem.",
                projectExample = "Ask: \"Why is this pain happening today?\" before jumping to solutions for: $goal"
            ),
            BAFrameworkTip(
                id = "fw_moscow",
                name = "MoSCoW Prioritization",
                whenToUse = "Use when everything sounds urgent and you need a clear Release 1 boundary.",
                projectExample = "Tag ${story?.code ?: "US-01"} as MUST if launch fails without it; park extras as COULD or WON'T."
            ),
            BAFrameworkTip(
                id = "fw_gwt",
                name = "Given / When / Then",
                whenToUse = "Use to turn vague wishes into testable acceptance criteria developers and QA love.",
                projectExample = "Given a valid input, When the user submits, Then the system saves and confirms clearly."
            ),
            BAFrameworkTip(
                id = "fw_raid",
                name = "Risk & Assumption Check",
                whenToUse = "Use early to surface hidden blockers like legacy systems, offline access, or compliance.",
                projectExample = "Document how \"$constraint\" impacts timeline, testing, and user experience."
            )
        )
    }

    private fun actionTargetForPersona(persona: StakeholderPersona): ConfusionActionTarget = when (persona) {
        StakeholderPersona.BUSINESS_STAKEHOLDER -> ConfusionActionTarget.ASK_BUSINESS_STAKEHOLDER
        StakeholderPersona.PRODUCT_OWNER -> ConfusionActionTarget.ASK_PRODUCT_OWNER
        StakeholderPersona.SOFTWARE_DEVELOPER -> ConfusionActionTarget.ASK_DEVELOPER
        StakeholderPersona.QA_TESTER -> ConfusionActionTarget.ASK_QA_TESTER
    }
}
