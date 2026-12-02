package com.example.data.model

/**
 * Result of domain, input, or AI state validation.
 */
data class StateValidationResult(
    val isValid: Boolean,
    val issues: List<String> = emptyList()
)

/**
 * Idempotent XP event claim result preventing duplicate XP farming across repeated actions (BUG-006).
 */
data class XpClaimResult(
    val xpToAward: Int,
    val updatedAwardedEventIds: List<String>,
    val wasDuplicate: Boolean
)

/**
 * Deterministic XP event ledger persisted per project inside `analysisWorkspace.awardedXpEventIds`.
 * Ensures repeating the same action (e.g., toggling Kanban Done ↔ QA Review, re-confirming baseline,
 * spamming chat turns, add/delete story loops, or retaking quizzes without score improvement)
 * NEVER awards duplicate XP.
 */
object ProjectXpLedger {

    const val MAX_CUSTOM_STORY_XP_SLOTS = 5
    const val MAX_DISCOVERY_XP_TURNS_PER_STAKEHOLDER = 3
    const val MAX_ROUNDTABLE_XP_TURNS = 3
    private const val MAX_STORED_EVENT_IDS = 120

    fun baselineApprovedEvent(projectId: String): String = "baseline_approved:$projectId"
    fun storyDoneEvent(storyId: String): String = "story_done:$storyId"
    fun storyCreatedSlotEvent(slot: Int): String = "story_created_slot:$slot"
    fun lifecycleStepEvent(stepId: String): String = "lifecycle_step:$stepId"
    fun lifecycleDecisionEvent(stepId: String): String = "lifecycle_decision:$stepId"
    fun chatTurnEvent(persona: StakeholderPersona, turnNumber: Int): String =
        "chat_turn:${persona.name}:$turnNumber"
    fun roundtableTurnEvent(turnNumber: Int): String = "roundtable_turn:$turnNumber"
    fun quizCorrectTierEvent(tierIndex: Int): String = "quiz_correct_tier:$tierIndex"
    fun quizPerfectBonusEvent(): String = "quiz_perfect_bonus"

    /**
     * Claims XP for a single deterministic [eventId]. If already awarded, returns `xpToAward = 0`.
     */
    fun claimSingleEvent(
        existingEventIds: List<String>,
        eventId: String,
        xpAmount: Int
    ): XpClaimResult {
        if (xpAmount <= 0 || eventId.isBlank()) {
            return XpClaimResult(0, existingEventIds, wasDuplicate = false)
        }
        val cleanId = eventId.trim().take(80)
        if (cleanId in existingEventIds) {
            return XpClaimResult(0, existingEventIds, wasDuplicate = true)
        }
        val updated = (existingEventIds + cleanId).distinct().takeLast(MAX_STORED_EVENT_IDS)
        return XpClaimResult(xpAmount, updated, wasDuplicate = false)
    }

    /**
     * Claims the next available slot up to [maxSlots] (used for chat discovery turns, roundtable turns,
     * and custom story creation so learners earn XP for real engagement without infinite spam farming).
     */
    fun claimNextCappedSlot(
        existingEventIds: List<String>,
        maxSlots: Int,
        xpAmount: Int,
        eventIdFactory: (slot: Int) -> String
    ): XpClaimResult {
        if (xpAmount <= 0 || maxSlots <= 0) {
            return XpClaimResult(0, existingEventIds, wasDuplicate = true)
        }
        for (slot in 1..maxSlots) {
            val candidate = eventIdFactory(slot)
            if (candidate !in existingEventIds) {
                return claimSingleEvent(existingEventIds, candidate, xpAmount)
            }
        }
        return XpClaimResult(0, existingEventIds, wasDuplicate = true)
    }

    /**
     * Awards quiz XP only for newly reached correct-answer tiers and first-time perfect bonus.
     * Retaking a quiz with the same or lower score earns 0 duplicate XP; improving score earns only the delta!
     */
    fun claimQuizImprovementXp(
        existingEventIds: List<String>,
        correctCount: Int,
        totalQuestions: Int,
        xpPerCorrect: Int = 30,
        perfectBonusXp: Int = 50
    ): XpClaimResult {
        val safeTotal = totalQuestions.coerceAtLeast(1)
        val safeCorrect = correctCount.coerceIn(0, safeTotal)
        var totalDeltaXp = 0
        val nextIds = existingEventIds.toMutableList()

        for (tier in 1..safeCorrect) {
            val eventId = quizCorrectTierEvent(tier)
            if (eventId !in nextIds) {
                nextIds.add(eventId)
                totalDeltaXp += xpPerCorrect
            }
        }
        if (safeCorrect == safeTotal) {
            val perfectId = quizPerfectBonusEvent()
            if (perfectId !in nextIds) {
                nextIds.add(perfectId)
                totalDeltaXp += perfectBonusXp
            }
        }

        val trimmed = nextIds.distinct().takeLast(MAX_STORED_EVENT_IDS)
        return XpClaimResult(
            xpToAward = totalDeltaXp,
            updatedAwardedEventIds = trimmed,
            wasDuplicate = totalDeltaXp == 0 && safeCorrect > 0
        )
    }
}

/**
 * Shared project state validator & canonical AI context builder.
 *
 * Ensures:
 * - No malformed or mathematically inconsistent project/story inputs enter state (BUG-008)
 * - Every AI assistant prompt receives synchronized, single-source project facts, stakeholder
 *   decisions, requirements statuses, and progress metrics (BUG-003, BUG-004)
 * - AI responses are validated and sanitized before display while preserving learner drafts on errors (BUG-005)
 */
object ProjectStateValidator {

    private const val MAX_TITLE_LENGTH = 200
    private const val MAX_DESCRIPTION_LENGTH = 1000
    private const val MAX_AI_REPLY_LENGTH = 12_000

    fun validateProject(project: BAProject): StateValidationResult {
        val issues = mutableListOf<String>()
        if (project.id.isBlank()) issues.add("Project ID must not be blank.")
        if (project.title.isBlank()) issues.add("Project title must not be blank.")
        if (project.companyName.isBlank()) issues.add("Company name must not be blank.")
        if (project.businessGoal.isBlank()) issues.add("Business goal must not be blank.")
        if (project.difficultyTier !in 1..5) issues.add("Difficulty tier must be between 1 and 5.")
        val duplicateStoryCodes = project.userStories
            .groupBy { it.code }
            .filterValues { it.size > 1 }
            .keys
        if (duplicateStoryCodes.isNotEmpty()) {
            issues.add("Duplicate user story codes detected: ${duplicateStoryCodes.joinToString(", ")}")
        }
        project.userStories.forEach { story ->
            if (story.title.isBlank()) issues.add("Story ${story.code} has a blank title.")
            if (story.storyPoints <= 0) issues.add("Story ${story.code} must have positive story points.")
        }
        return StateValidationResult(isValid = issues.isEmpty(), issues = issues)
    }

    fun validateUserStoryInput(
        title: String,
        description: String,
        storyPoints: Int
    ): StateValidationResult {
        val issues = mutableListOf<String>()
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        if (cleanTitle.length < 3) {
            issues.add("Story title must be at least 3 characters.")
        }
        if (cleanTitle.length > MAX_TITLE_LENGTH) {
            issues.add("Story title must be $MAX_TITLE_LENGTH characters or fewer.")
        }
        if (cleanDesc.length > MAX_DESCRIPTION_LENGTH) {
            issues.add("Story description must be $MAX_DESCRIPTION_LENGTH characters or fewer.")
        }
        if (storyPoints !in 1..21) {
            issues.add("Story points must be between 1 and 21.")
        }
        return StateValidationResult(isValid = issues.isEmpty(), issues = issues)
    }

    /**
     * Validates and sanitizes an AI assistant response. Returns null if the reply is empty or unusable.
     */
    fun sanitizeAiReply(rawReply: String?): String? {
        if (rawReply.isNullOrBlank()) return null
        val cleaned = rawReply
            .replace("\u0000", "")
            .trim()
            .take(MAX_AI_REPLY_LENGTH)
        return cleaned.takeIf { it.length >= 2 }
    }

    /**
     * Appends an immutable requirement history record whenever a requirement status transitions
     * or the baseline is formally approved (BUG-013).
     */
    fun appendRequirementHistory(
        existingHistory: List<RequirementHistoryEntry>,
        requirementId: String,
        previousStatus: RequirementReviewStatus,
        newStatus: RequirementReviewStatus,
        actor: String = "Learner BA",
        note: String = "",
        timestampMillis: Long = System.currentTimeMillis()
    ): List<RequirementHistoryEntry> {
        if (previousStatus == newStatus && note.isBlank()) return existingHistory
        val nextVersion = existingHistory.count { it.requirementId == requirementId } + 1
        val entry = RequirementHistoryEntry(
            requirementId = requirementId,
            previousStatus = previousStatus.name,
            newStatus = newStatus.name,
            actor = actor.trim().ifEmpty { "Learner BA" }.take(60),
            note = note.trim().take(240),
            version = nextVersion,
            timestampMillis = timestampMillis
        )
        return (existingHistory + entry).takeLast(60)
    }

    /**
     * Builds the canonical shared project context string injected into the AI Project Assistant
     * so every response aligns 100% with the active project's verified facts, stakeholder decisions,
     * requirements statuses, MoSCoW scope, notes, lifecycle phase, and Kanban stories (BUG-003 / BUG-004).
     */
    fun buildSharedProjectContext(
        project: BAProject,
        quizAttempts: List<QuizAttempt> = emptyList()
    ): String {
        val progress = ProjectProgressEngine.evaluate(project, quizAttempts)
        val analysis = BAAnalysisEngine.evaluateProgress(project)
        val lifecycle = BALifecycleEngine.evaluateLifecycleProgress(project)
        val items = BAAnalysisEngine.buildRequirementItems(project)

        val storiesBlock = if (project.userStories.isEmpty()) {
            "None yet."
        } else {
            project.userStories.joinToString("\n") { story ->
                val moscow = project.analysisWorkspace.storyMoscowRatings[story.code]?.shortCode ?: "Unrated"
                val acSummary = if (story.acceptanceCriteria.isEmpty()) {
                    "No AC yet"
                } else {
                    story.acceptanceCriteria.joinToString(" | ")
                }
                "- ${story.code} [${story.column.label}, Priority: ${story.priority.label}, MoSCoW: $moscow, ${story.storyPoints} SP]: ${story.title} — ${story.description} (AC: $acSummary)"
            }
        }

        val reqBlock = items.joinToString("\n") { item ->
            val st = project.analysisWorkspace.requirementStatuses[item.id] ?: RequirementReviewStatus.PENDING
            "- [${st.label}] ${item.category}: ${item.title}"
        }

        val pinnedDecisions = buildList {
            project.chatsByPersona.values.flatten()
                .filter { it.isDecisionPinned }
                .forEach { msg ->
                    add(msg.decisionNote?.takeIf { it.isNotBlank() } ?: msg.text.take(160))
                }
            project.roundtableMessages
                .filter { it.isDecisionPinned }
                .forEach { msg ->
                    add(msg.decisionNote?.takeIf { it.isNotBlank() } ?: msg.text.take(160))
                }
        }.distinct().take(8)

        val decisionsBlock = if (pinnedDecisions.isEmpty()) {
            "None pinned yet."
        } else {
            pinnedDecisions.joinToString("\n") { "- $it" }
        }

        val consultedStakeholders = StakeholderPersona.entries
            .filter { ProjectProgressEngine.hasInterviewedPersona(project, it) }
            .joinToString(", ") { "${it.personName} (${it.shortName})" }
            .ifEmpty { "None interviewed yet" }

        val problemNote = project.analysisWorkspace.problemStatementNote.trim().ifEmpty { "Not documented yet." }
        val riskNote = project.analysisWorkspace.riskAndAssumptionNote.trim().ifEmpty { "Not documented yet." }
        val activePhaseLabel = lifecycle.activeRecommendedPhase.let { "Phase ${it.phaseNumber}: ${it.shortTitle}" }

        return """
            ACTIVE SHARED PROJECT STATE (SINGLE SOURCE OF TRUTH):
            - Project: ${project.title} (${project.companyName} — ${project.domain}, Tier: ${project.difficultyLabel})
            - Summary: ${project.summary}
            - Business Goal: ${project.businessGoal}
            - Constraints: ${project.constraints.joinToString("; ")}
            - Success KPIs: ${project.keyMetrics.joinToString("; ")}
            - Synchronized Progress Metrics:
              * Overall Project Completion: ${progress.overallProjectCompletionPercent}%
              * Stakeholder Discovery: ${progress.stakeholderDiscoveryPercent}% (${progress.stakeholdersConsultedCount}/${progress.totalStakeholders} consulted: $consultedStakeholders)
              * Requirements Readiness: ${progress.requirementsReadinessPercent}% (Baseline Approved: ${if (analysis.isAlreadyConfirmed) "Yes" else "No — requires stakeholder discovery & review"})
              * BA Lifecycle Studio: ${progress.lifecycleCompletionPercent}% (${progress.lifecycleCompletedSteps}/${progress.lifecycleTotalSteps} steps; Current Focus: $activePhaseLabel)
              * ${progress.sprintPointsLabel} (${progress.storiesDone}/${progress.storiesTotal} stories Done)
            - Learner Problem Statement Note: $problemNote
            - Learner Risks & Assumptions Note: $riskNote
            - Pinned Stakeholder Decisions (MUST NOT contradict these):
            $decisionsBlock
            - Requirements Register Status:
            $reqBlock
            - Current Kanban User Stories:
            $storiesBlock
        """.trimIndent()
    }
}
