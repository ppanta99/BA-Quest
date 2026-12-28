package com.example.data.model

import com.squareup.moshi.JsonClass
import java.util.UUID

enum class KanbanColumn(val label: String, val shortLabel: String) {
    BACKLOG("Backlog", "Backlog"),
    IN_PROGRESS("In Progress", "In Prog"),
    QA_REVIEW("QA / Review", "QA"),
    DONE("Done", "Done");

    fun next(): KanbanColumn? = when (this) {
        BACKLOG -> IN_PROGRESS
        IN_PROGRESS -> QA_REVIEW
        QA_REVIEW -> DONE
        DONE -> null
    }

    fun previous(): KanbanColumn? = when (this) {
        BACKLOG -> null
        IN_PROGRESS -> BACKLOG
        QA_REVIEW -> IN_PROGRESS
        DONE -> QA_REVIEW
    }
}

enum class StoryPriority(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low")
}

enum class StakeholderPersona(
    val displayName: String,
    val personName: String,
    val title: String,
    val shortName: String,
    val focusSummary: String,
    val systemDirectives: String,
    val starterQuestions: List<String>
) {
    BUSINESS_STAKEHOLDER(
        displayName = "Business Stakeholder",
        personName = "Elena Vance",
        title = "VP of Operations",
        shortName = "Business",
        focusSummary = "ROI, launch deadlines, compliance, revenue impact",
        systemDirectives = "You are Elena Vance, VP of Operations and the Business Stakeholder. You care deeply about ROI, customer retention, regulatory compliance, budget limits, and hitting quarterly launch targets.",
        starterQuestions = listOf(
            "What is the #1 business KPI this release must move?",
            "Are there hard regulatory or deadline constraints we cannot miss?",
            "Which customer segment is feeling the biggest pain today?"
        )
    ),
    PRODUCT_OWNER(
        displayName = "Product Owner",
        personName = "Marcus Chen",
        title = "Lead Product Owner",
        shortName = "PO",
        focusSummary = "MVP scope, user value, backlog prioritization",
        systemDirectives = "You are Marcus Chen, the Lead Product Owner. You focus on maximizing user value, defining a crisp MVP, prioritizing the backlog (MoSCoW / WSJF), and balancing stakeholder requests against sprint capacity.",
        starterQuestions = listOf(
            "Which stories are true MVP must-haves vs. phase 2?",
            "How should we prioritize onboarding speed vs. advanced features?",
            "What user pain point should we validate first?"
        )
    ),
    SOFTWARE_DEVELOPER(
        displayName = "Software Developer",
        personName = "Priya Nair",
        title = "Staff Software Engineer",
        shortName = "Dev",
        focusSummary = "Architecture, APIs, edge cases, technical feasibility",
        systemDirectives = "You are Priya Nair, a pragmatic Staff Software Engineer. You care about clear functional & non-functional requirements, API contracts, data migration risks, latency/security edge cases, and avoiding ambiguous requirements.",
        starterQuestions = listOf(
            "What technical dependencies or legacy constraints should I capture?",
            "Are there performance or security NFRs we need in the stories?",
            "Which user story has the highest implementation risk?"
        )
    ),
    QA_TESTER(
        displayName = "QA Tester",
        personName = "Devon Brooks",
        title = "Senior QA Engineer",
        shortName = "QA",
        focusSummary = "Acceptance criteria, edge cases, negative flows",
        systemDirectives = "You are Devon Brooks, a sharp Senior QA Tester. You obsess over testable Given/When/Then acceptance criteria, boundary conditions, failure states, accessibility, and regression risks.",
        starterQuestions = listOf(
            "Which acceptance criteria are currently too vague to test?",
            "What failure or offline edge cases should we explicitly specify?",
            "What regression risks do you foresee for existing users?"
        )
    )
}

enum class MessageSender {
    USER,
    STAKEHOLDER
}

enum class ChatRoomMode(val label: String) {
    ONE_ON_ONE("1:1 Interview"),
    ROUNDTABLE("All-Hands Table")
}

enum class ThemePreference {
    SYSTEM,
    DARK,
    LIGHT
}

enum class AssistantMode(
    val label: String,
    val modelId: String,
    val badge: String,
    val description: String,
    val roleDirective: String
) {
    GENERAL(
        label = "General",
        modelId = "gemini-4-hydrogen",
        badge = "Hydrogen",
        description = "Balanced BA guidance, user stories & templates",
        roleDirective = "Act as a friendly, structured Senior Business Analyst Coach helping with requirements, user stories, acceptance criteria, and project documentation."
    ),
    DEEP_REASONING(
        label = "Deep Reason",
        modelId = "gemini-4-hydrogen",
        badge = "Deep",
        description = "Complex gap analysis, trade-offs & NFR risks",
        roleDirective = "Act as a Principal Enterprise Business Analyst conducting rigorous deep reasoning: analyze system trade-offs, hidden compliance/security NFRs, dependency risks, and root causes step by step."
    ),
    INTERACTIVE(
        label = "Workshop",
        modelId = "gemini-4-hydrogen",
        badge = "Workshop",
        description = "Interactive backlog slicing & stakeholder strategy",
        roleDirective = "Act as an interactive Agile Product & BA Facilitator collaborating closely with the user to slice epics, refine stakeholder negotiation strategies, and workshop edge cases."
    ),
    FAST(
        label = "Quick",
        modelId = "gemini-3.5-flash-lite",
        badge = "Flash-Lite",
        description = "Instant BA definitions, checklists & quick edits",
        roleDirective = "Act as a crisp, fast-response BA Assistant providing concise bulleted answers, quick checklists, and rapid user story or acceptance criteria edits."
    )
}

@JsonClass(generateAdapter = true)
data class AssistantMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val modeName: String = AssistantMode.GENERAL.name,
    val modelUsed: String = AssistantMode.GENERAL.modelId,
    val timestampMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class UserStory(
    val id: String = UUID.randomUUID().toString(),
    val code: String,
    val title: String,
    val description: String,
    val acceptanceCriteria: List<String>,
    val priority: StoryPriority = StoryPriority.MEDIUM,
    val storyPoints: Int = 3,
    val column: KanbanColumn = KanbanColumn.BACKLOG
)

@JsonClass(generateAdapter = true)
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: MessageSender,
    val personaKey: String,
    val text: String,
    val mentorTip: String? = null,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isDecisionPinned: Boolean = false,
    val decisionNote: String? = null,
    val moodTag: String? = null
)

@JsonClass(generateAdapter = true)
data class QuizQuestion(
    val id: String = UUID.randomUUID().toString(),
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val baTopic: String
)

@JsonClass(generateAdapter = true)
data class QuizAttempt(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val projectTitle: String,
    val score: Int,
    val totalQuestions: Int,
    val xpEarned: Int,
    val completedAtMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class BAProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val companyName: String,
    val domain: String,
    val summary: String,
    val businessGoal: String,
    val constraints: List<String>,
    val keyMetrics: List<String>,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val userStories: List<UserStory> = emptyList(),
    val chatsByPersona: Map<String, List<ChatMessage>> = emptyMap(),
    val roundtableMessages: List<ChatMessage> = emptyList(),
    val stakeholderInsights: Map<String, List<String>> = emptyMap(),
    val bundledQuiz: List<QuizQuestion> = emptyList(),
    val difficultyTier: Int = ProjectDifficulty.STARTER.tier,
    val difficultyLabel: String = ProjectDifficulty.STARTER.label,
    val analysisWorkspace: ProjectAnalysisWorkspace = ProjectAnalysisWorkspace()
)

@JsonClass(generateAdapter = true)
data class BAQuestStorageState(
    val projects: List<BAProject> = emptyList(),
    val activeProjectId: String? = null,
    val totalXp: Int = 0,
    val quizAttempts: List<QuizAttempt> = emptyList(),
    val mentorModeEnabled: Boolean = true,
    val autoSpeakEnabled: Boolean = true,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val assistantMessagesByScope: Map<String, List<AssistantMessage>> = emptyMap(),
    val personaVoicePitchOverrides: Map<String, Float> = emptyMap(),
    val unlockedMilestoneLevels: List<Int> = emptyList(),
    val hasPassedBAQuest: Boolean = false
)

data class BARank(
    val level: Int,
    val title: String,
    val minXp: Int,
    val nextLevelXp: Int
) {
    val isQuestPassed: Boolean
        get() = level >= MilestoneProgression.MAX_LEVEL

    val currentDifficulty: ProjectDifficulty
        get() = ProjectDifficulty.forLevel(level)

    val nextMilestoneLevel: Int?
        get() = MilestoneProgression.nextMilestoneLevel(level)

    fun progressFor(xp: Int): Float {
        if (isQuestPassed || nextLevelXp <= minXp) return 1f
        return ((xp - minXp).toFloat() / (nextLevelXp - minXp).toFloat()).coerceIn(0f, 1f)
    }

    companion object {
        fun xpRequiredForLevel(level: Int): Int = MilestoneProgression.xpRequiredForLevel(level)

        fun fromXp(xp: Int): BARank {
            val safeXp = xp.coerceAtLeast(0)
            val level = MilestoneProgression.levelForXp(safeXp)
            val minXp = MilestoneProgression.xpRequiredForLevel(level)
            val nextXp = if (level >= MilestoneProgression.MAX_LEVEL) {
                minXp
            } else {
                MilestoneProgression.xpRequiredForLevel(level + 1)
            }
            return BARank(
                level = level,
                title = MilestoneProgression.rankTitleForLevel(level),
                minXp = minXp,
                nextLevelXp = nextXp
            )
        }
    }
}
