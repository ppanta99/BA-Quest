package com.example.data.model

/**
 * Active step inside the single Guided Discovery Mission flow.
 * The live interview step reuses the existing [com.example.ui.screens.ChatScreen].
 */
enum class GuidedDiscoveryStage {
    BRIEF,
    NOTES
}

data class DiscoveryRubricItem(
    val id: String,
    val label: String,
    val explanation: String
)

data class DiscoveryTranscriptEntry(
    val id: String,
    val speakerLabel: String,
    val isLearner: Boolean,
    val text: String,
    val timestampMillis: Long
)

/**
 * Dynamic mission brief derived directly from a real [BAProject] and its first
 * [BALifecycleEngine] discovery step (no separate hardcoded case study).
 */
data class GuidedDiscoveryBrief(
    val projectId: String,
    val companyName: String,
    val domain: String,
    val projectTitle: String,
    val businessSituation: String,
    val businessGoal: String,
    val keyMetric: String?,
    val skillTitle: String,
    val skillDescription: String,
    val expectedDeliverable: String,
    val deliverableDescription: String,
    val assessmentRubric: List<DiscoveryRubricItem>,
    val targetPersona: StakeholderPersona,
    val estimatedMinutes: String = "5 min"
)

/**
 * Structured coaching feedback returned by the existing AI Mentor (Gemini).
 * Identifies one strength, one missing point, and one useful follow-up question
 * without rewriting or giving away the learner's answer.
 */
data class DiscoveryMentorFeedback(
    val strength: String,
    val missingPoint: String,
    val followUpQuestion: String,
    val modelUsed: String,
    val rawFallback: String? = null
)

sealed interface DiscoveryFeedbackState {
    data object Idle : DiscoveryFeedbackState
    data object Loading : DiscoveryFeedbackState
    data class Success(val feedback: DiscoveryMentorFeedback) : DiscoveryFeedbackState
    data class Unavailable(val reason: String) : DiscoveryFeedbackState
    data class Error(val message: String) : DiscoveryFeedbackState
}

/**
 * Pure Kotlin policy & mapping helpers for BA Quest's first-time guided discovery mission.
 */
object FirstTimeDiscoveryPolicy {

    const val MIN_NOTE_CHARS_FOR_FEEDBACK = 15

    val defaultRubric: List<DiscoveryRubricItem> = listOf(
        DiscoveryRubricItem(
            id = "affected_users",
            label = "Who & what hurts",
            explanation = "Names the users or business team experiencing the problem and what goes wrong."
        ),
        DiscoveryRubricItem(
            id = "business_impact",
            label = "Measurable impact",
            explanation = "Connects the pain to a KPI, delay, cost, or business goal from the scenario."
        ),
        DiscoveryRubricItem(
            id = "stakeholder_evidence",
            label = "Grounded in evidence",
            explanation = "Reflects what the stakeholder actually told you in the interview."
        ),
        DiscoveryRubricItem(
            id = "problem_not_solution",
            label = "Problem, not solution",
            explanation = "Describes the underlying business problem without jumping straight to a feature or tool."
        )
    )

    /**
     * Strictly returns true if the user already has progress showing they are a returning learner,
     * ensuring returning users are never forced through the first-time guided introduction.
     */
    fun isReturningUser(
        projects: List<BAProject>,
        totalXp: Int,
        quizAttempts: List<QuizAttempt>,
        unlockedMilestoneLevels: List<Int>
    ): Boolean {
        if (quizAttempts.isNotEmpty() || unlockedMilestoneLevels.isNotEmpty()) return true
        if (projects.size > 1) return true
        if (projects.isEmpty()) return totalXp > 0

        val onlyProject = projects.first()
        val hasChats = onlyProject.chatsByPersona.values.any { it.isNotEmpty() } ||
            onlyProject.roundtableMessages.isNotEmpty()
        val hasNotes = onlyProject.analysisWorkspace.problemStatementNote.isNotBlank() ||
            onlyProject.analysisWorkspace.riskAndAssumptionNote.isNotBlank() ||
            onlyProject.analysisWorkspace.lifecycleUserNotes.values.any { it.isNotBlank() }
        val hasLifecycleProgress = onlyProject.analysisWorkspace.completedLifecycleSteps.isNotEmpty() ||
            onlyProject.analysisWorkspace.lifecycleDecisionAnswers.isNotEmpty()
        val hasBaseline = onlyProject.analysisWorkspace.isRequirementsConfirmed

        return hasChats || hasNotes || hasLifecycleProgress || hasBaseline
    }

    /**
     * Offers the one-time "Try a 5-minute mission" / "Go straight to projects" choice
     * ONLY once initial local or cloud state has finished loading, the choice has not
     * already been handled, and the user is genuinely a first-time learner.
     */
    fun shouldOfferFirstTimeChoice(
        isInitialDataLoaded: Boolean,
        choiceAlreadyHandled: Boolean,
        projects: List<BAProject>,
        totalXp: Int,
        quizAttempts: List<QuizAttempt>,
        unlockedMilestoneLevels: List<Int>
    ): Boolean {
        if (!isInitialDataLoaded || choiceAlreadyHandled) return false
        return !isReturningUser(
            projects = projects,
            totalXp = totalXp,
            quizAttempts = quizAttempts,
            unlockedMilestoneLevels = unlockedMilestoneLevels
        )
    }

    /**
     * Selects an existing untouched beginner (Tier 1) project if one is available so the
     * guided discovery mission reuses real project state instead of creating duplicates.
     */
    fun selectBeginnerProjectToReuse(projects: List<BAProject>): BAProject? =
        projects.firstOrNull { it.difficultyTier == ProjectDifficulty.STARTER.tier }
            ?: projects.firstOrNull()

    /**
     * Builds the guided discovery brief strictly from the given [project] and its first
     * [BALifecycleEngine] Phase 1 discovery step.
     */
    fun buildBrief(project: BAProject): GuidedDiscoveryBrief {
        val firstDiscoveryStep = BALifecycleEngine.buildStepsForProject(project)
            .firstOrNull { it.phase == BALifecyclePhase.PROBLEM_DISCOVERY }
        val targetPersona = firstDiscoveryStep?.recommendedPersona ?: StakeholderPersona.BUSINESS_STAKEHOLDER
        val primaryMetric = project.keyMetrics.firstOrNull()?.takeIf { it.isNotBlank() }

        return GuidedDiscoveryBrief(
            projectId = project.id,
            companyName = project.companyName,
            domain = project.domain,
            projectTitle = project.title,
            businessSituation = project.summary.ifBlank { project.businessGoal },
            businessGoal = project.businessGoal,
            keyMetric = primaryMetric,
            skillTitle = "Problem Discovery & Stakeholder Interviewing",
            skillDescription = firstDiscoveryStep?.whenToUse
                ?: "Ask open questions to uncover the real business pain before proposing any solution.",
            expectedDeliverable = "Short problem statement (2–3 sentences)",
            deliverableDescription = "Interview ${targetPersona.personName} (${targetPersona.displayName}) in your own words, then summarise the business problem using evidence from the conversation.",
            assessmentRubric = defaultRubric,
            targetPersona = targetPersona,
            estimatedMinutes = "5 min"
        )
    }

    /**
     * Collects chronological interview messages for reference while writing discovery notes.
     */
    fun buildTranscript(
        project: BAProject,
        persona: StakeholderPersona = StakeholderPersona.BUSINESS_STAKEHOLDER
    ): List<DiscoveryTranscriptEntry> {
        val oneOnOne = project.chatsByPersona[persona.name].orEmpty()
        val entries = oneOnOne.map { msg ->
            DiscoveryTranscriptEntry(
                id = msg.id,
                speakerLabel = if (msg.sender == MessageSender.USER) "You (BA)" else "${persona.personName} (${persona.shortName})",
                isLearner = msg.sender == MessageSender.USER,
                text = msg.text,
                timestampMillis = msg.timestampMillis
            )
        }
        return entries.sortedBy { it.timestampMillis }
    }

    fun formatTranscriptForPrompt(entries: List<DiscoveryTranscriptEntry>): String {
        if (entries.isEmpty()) return "No stakeholder interview messages recorded yet."
        return entries.takeLast(16).joinToString(separator = "\n") { entry ->
            "${entry.speakerLabel}: ${entry.text}"
        }
    }

    fun hasStakeholderReply(project: BAProject, persona: StakeholderPersona = StakeholderPersona.BUSINESS_STAKEHOLDER): Boolean =
        project.chatsByPersona[persona.name].orEmpty().any { it.sender == MessageSender.STAKEHOLDER }

    /**
     * Parses AI Mentor coaching output into Strength, Missing point, and Follow-up question.
     * Falls back gracefully to displaying the sanitized full reply if formatting varies.
     */
    fun parseMentorFeedback(rawReply: String, modelUsed: String): DiscoveryMentorFeedback {
        val cleaned = rawReply.trim()
        val strength = extractSection(
            text = cleaned,
            labels = listOf("Strength", "One strength", "What worked well"),
            stopLabels = listOf("Missing point", "One missing point", "Gap", "Missing", "Follow-up question", "Follow up question", "Next question")
        )
        val missingPoint = extractSection(
            text = cleaned,
            labels = listOf("Missing point", "One missing point", "Gap", "Missing"),
            stopLabels = listOf("Follow-up question", "Follow up question", "Useful follow-up question", "Next question")
        )
        val followUp = extractSection(
            text = cleaned,
            labels = listOf("Useful follow-up question", "Follow-up question", "Follow up question", "Next question"),
            stopLabels = emptyList()
        )

        return if (strength.isNotBlank() && missingPoint.isNotBlank() && followUp.isNotBlank()) {
            DiscoveryMentorFeedback(
                strength = strength,
                missingPoint = missingPoint,
                followUpQuestion = followUp,
                modelUsed = modelUsed
            )
        } else {
            DiscoveryMentorFeedback(
                strength = strength,
                missingPoint = missingPoint,
                followUpQuestion = followUp,
                modelUsed = modelUsed,
                rawFallback = cleaned
            )
        }
    }

    private fun extractSection(
        text: String,
        labels: List<String>,
        stopLabels: List<String>
    ): String {
        val normalizedLabels = labels.joinToString("|") { Regex.escape(it) }
        val startRegex = Regex(
            pattern = "(?im)^[\\s\\-*#•]*(?:$normalizedLabels)\\s*[:\\-]\\s*",
        )
        val startMatch = startRegex.find(text) ?: return ""
        val contentStart = startMatch.range.last + 1
        val remainder = text.substring(contentStart)

        val endIndex = if (stopLabels.isEmpty()) {
            remainder.length
        } else {
            val normalizedStops = stopLabels.joinToString("|") { Regex.escape(it) }
            val stopRegex = Regex(
                pattern = "(?im)^[\\s\\-*#•]*(?:$normalizedStops)\\s*[:\\-]"
            )
            stopRegex.find(remainder)?.range?.first ?: remainder.length
        }

        return remainder.substring(0, endIndex)
            .replace(Regex("^\\*+|\\*+$"), "")
            .trim()
            .replace(Regex("\\s+"), " ")
    }
}
