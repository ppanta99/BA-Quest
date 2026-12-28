package com.example.viewmodel

import com.example.data.local.LocalBASimulationEngine
import com.example.data.model.BAGovernanceValidator
import com.example.data.model.BAProject
import com.example.data.model.ChatMessage
import com.example.data.model.KanbanColumn
import com.example.data.model.MessageSender
import com.example.data.model.StakeholderPersona
import com.example.data.model.StoryPriority
import com.example.data.model.UserStory
import com.example.ui.voice.HumanSpeechProsody
import com.example.ui.voice.StakeholderMood
import java.util.Locale

enum class ProjectPhase(
    val stepNumber: Int,
    val shortLabel: String,
    val displayName: String,
    val summary: String
) {
    DISCOVERY(
        stepNumber = 1,
        shortLabel = "Phase 1 · Discovery",
        displayName = "Discovery",
        summary = "Elicit core business KPIs, constraints, and high-level MVP scope."
    ),
    REFINEMENT(
        stepNumber = 2,
        shortLabel = "Phase 2 · Refinement",
        displayName = "Backlog Refinement",
        summary = "Sharpen acceptance criteria, validate architecture, and pin key decisions."
    ),
    DELIVERY(
        stepNumber = 3,
        shortLabel = "Phase 3 · Delivery",
        displayName = "Sprint Delivery",
        summary = "Unblock active stories, align engineering trade-offs, and prepare QA handoff."
    ),
    QA_VERIFICATION(
        stepNumber = 4,
        shortLabel = "Phase 4 · QA Review",
        displayName = "QA Verification",
        summary = "Confirm edge cases, regression coverage, and Definition of Done sign-off."
    ),
    RELEASE_RETROSPECTIVE(
        stepNumber = 5,
        shortLabel = "Phase 5 · Release",
        displayName = "Release & Value",
        summary = "Evaluate post-launch KPI outcomes and capture Phase 2 backlog opportunities."
    )
}

data class PhaseTurnResult(
    val phase: ProjectPhase,
    val replyText: String,
    val mentorTip: String?,
    val responseIndex: Int,
    val mood: StakeholderMood = StakeholderMood.WARM
)

data class RoundtableSpeakerReply(
    val persona: StakeholderPersona,
    val replyText: String,
    val mentorTip: String? = null,
    val mood: StakeholderMood = StakeholderMood.WARM
)

data class RoundtableTurnResult(
    val phase: ProjectPhase,
    val replies: List<RoundtableSpeakerReply>
)

private data class PredefinedResponseSlot(
    val keywords: List<String>,
    val builder: (PhaseResponseContext) -> String
)

private data class PhaseResponseContext(
    val project: BAProject,
    val primaryStory: UserStory?,
    val largestStory: UserStory?,
    val lowStory: UserStory?,
    val inProgressStory: UserStory?,
    val qaStory: UserStory?,
    val topMetric: String,
    val secondaryMetric: String,
    val topConstraint: String,
    val secondaryConstraint: String,
    val totalPoints: Int,
    val doneCount: Int,
    val totalStories: Int,
    val customInsight: String?
)

/**
 * Local finite-state machine owned by [BAQuestViewModel] that evaluates the active [BAProject]'s
 * [ProjectPhase] and manages predefined, phase-aware stakeholder response sets, discovery probes,
 * and mentor coaching without calling the Gemini API.
 */
class StakeholderPhaseStateMachine(
    val stakeholderManager: StakeholderManager = StakeholderManager()
) {

    // Tracks sequential progression per (projectId, persona, phase) so routine exchanges advance cleanly
    private val responseCursors = mutableMapOf<String, Int>()

    /**
     * Returns the deterministic, unique behavioral profiles assigned to all 4 stakeholders for [project].
     */
    fun profilesForProject(project: BAProject?): Map<StakeholderPersona, StakeholderBehavioralProfile> {
        if (project == null) return emptyMap()
        val phase = resolvePhase(project)
        return stakeholderManager.assignProfiles(project, phase)
    }

    /**
     * Deterministically resolves the current [ProjectPhase] from the project's Kanban progress,
     * stakeholder interviews, and pinned decisions.
     */
    fun resolvePhase(project: BAProject?): ProjectPhase {
        if (project == null) return ProjectPhase.DISCOVERY

        val stories = project.userStories
        if (stories.isNotEmpty() && stories.all { it.column == KanbanColumn.DONE }) {
            return ProjectPhase.RELEASE_RETROSPECTIVE
        }

        val hasQaOrDone = stories.any { it.column == KanbanColumn.QA_REVIEW || it.column == KanbanColumn.DONE }
        val hasInProgress = stories.any { it.column == KanbanColumn.IN_PROGRESS }
        val stages = BAGovernanceValidator.evaluateProjectReadiness(project)
        val gate1Ready = stages.getOrNull(0)?.isReady == true
        val gate2Ready = stages.getOrNull(1)?.isReady == true
        val gate3Ready = stages.getOrNull(2)?.isReady == true

        val hasDiscoveryInterview = hasStakeholderReply(project, StakeholderPersona.BUSINESS_STAKEHOLDER) ||
            hasStakeholderReply(project, StakeholderPersona.PRODUCT_OWNER)

        return when {
            hasQaOrDone || (gate2Ready && gate3Ready) -> ProjectPhase.QA_VERIFICATION
            hasInProgress || gate2Ready -> ProjectPhase.DELIVERY
            hasDiscoveryInterview || gate1Ready -> ProjectPhase.REFINEMENT
            else -> ProjectPhase.DISCOVERY
        }
    }

    /**
     * Returns the current objective banner copy for the given [phase] and [persona].
     */
    fun phaseGoalFor(phase: ProjectPhase, persona: StakeholderPersona): String {
        val firstName = persona.personName.substringBefore(" ")
        return when (phase) {
            ProjectPhase.DISCOVERY -> when (persona) {
                StakeholderPersona.BUSINESS_STAKEHOLDER ->
                    "Uncover $firstName's non-negotiable operational KPIs and compliance cutoffs before locking MVP scope."
                StakeholderPersona.PRODUCT_OWNER ->
                    "Align with $firstName on MVP Must-Have stories vs. Phase 2 backlog candidates."
                StakeholderPersona.SOFTWARE_DEVELOPER ->
                    "Identify early architecture dependencies and legacy constraints before sprint kickoff."
                StakeholderPersona.QA_TESTER ->
                    "Preview high-risk workflows and testability expectations early in discovery."
            }
            ProjectPhase.REFINEMENT -> when (persona) {
                StakeholderPersona.BUSINESS_STAKEHOLDER ->
                    "Confirm hard budget/compliance trade-offs with $firstName and pin key business decisions to the Meeting Log."
                StakeholderPersona.PRODUCT_OWNER ->
                    "Finalize story priorities and verify every Backlog story has at least 2 testable acceptance criteria."
                StakeholderPersona.SOFTWARE_DEVELOPER ->
                    "Validate API contracts, latency/security NFRs, and story estimates with $firstName before moving to In Progress."
                StakeholderPersona.QA_TESTER ->
                    "Tighten Given/When/Then criteria with $firstName to eliminate vague wording before development."
            }
            ProjectPhase.DELIVERY -> when (persona) {
                StakeholderPersona.BUSINESS_STAKEHOLDER ->
                    "Keep $firstName updated on active sprint scope and guard against mid-sprint scope creep."
                StakeholderPersona.PRODUCT_OWNER ->
                    "Resolve mid-sprint edge-case trade-offs with $firstName to protect sprint velocity."
                StakeholderPersona.SOFTWARE_DEVELOPER ->
                    "Unblock technical edge cases with $firstName and pin architectural decisions to unlock QA / Review."
                StakeholderPersona.QA_TESTER ->
                    "Prepare test data, negative test scripts, and regression checklists with $firstName before QA handoff."
            }
            ProjectPhase.QA_VERIFICATION -> when (persona) {
                StakeholderPersona.BUSINESS_STAKEHOLDER ->
                    "Confirm UAT readiness and business acceptance criteria with $firstName prior to launch."
                StakeholderPersona.PRODUCT_OWNER ->
                    "Review completed stories against MVP acceptance goals with $firstName for release sign-off."
                StakeholderPersona.SOFTWARE_DEVELOPER ->
                    "Verify defect fixes, rollback safety, and production monitoring telemetry with $firstName."
                StakeholderPersona.QA_TESTER ->
                    "Complete negative-flow, boundary, and regression sign-off with $firstName to unlock Done."
            }
            ProjectPhase.RELEASE_RETROSPECTIVE -> when (persona) {
                StakeholderPersona.BUSINESS_STAKEHOLDER ->
                    "Measure live KPI impact with $firstName and define success targets for Phase 2 funding."
                StakeholderPersona.PRODUCT_OWNER ->
                    "Capture post-release user feedback and prioritize Phase 2 backlog stories with $firstName."
                StakeholderPersona.SOFTWARE_DEVELOPER ->
                    "Review production stability, technical debt follow-ups, and scaling lessons with $firstName."
                StakeholderPersona.QA_TESTER ->
                    "Audit post-release defect escape rate and expand automated regression coverage with $firstName."
            }
        }
    }

    /**
     * Returns 3 phase-specific predefined quick probes (A, B, C) tailored to the active [phase] and [persona].
     */
    fun recommendedProbesFor(phase: ProjectPhase, persona: StakeholderPersona): List<String> = when (phase) {
        ProjectPhase.DISCOVERY -> persona.starterQuestions
        ProjectPhase.REFINEMENT -> when (persona) {
            StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
                "Can you confirm our hard compliance and budget boundaries for Phase 1 sign-off?",
                "If engineering hits a constraint, which business KPI takes top priority?",
                "Are you ready to approve our MVP direction so I can pin this decision?"
            )
            StakeholderPersona.PRODUCT_OWNER -> listOf(
                "Which backlog story should enter In Progress first for maximum user value?",
                "Can we defer lower-priority stories to Phase 2 if capacity tightens?",
                "Do our current acceptance criteria capture the full MVP user journey?"
            )
            StakeholderPersona.SOFTWARE_DEVELOPER -> listOf(
                "What API contracts or legacy dependencies must be locked before In Progress?",
                "Which specific NFR thresholds (latency, security, uptime) should I add to the stories?",
                "Which story carries the highest technical risk and needs slicing?"
            )
            StakeholderPersona.QA_TESTER -> listOf(
                "Which backlog stories still have acceptance criteria too vague to automate?",
                "What boundary values or negative flows should I add to Given/When/Then?",
                "What test environment or data prerequisites do we need before QA?"
            )
        }
        ProjectPhase.DELIVERY -> when (persona) {
            StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
                "How should we handle a new stakeholder request that arrived mid-sprint?",
                "Are we still tracking to hit our target business KPI with current sprint scope?",
                "What executive checkpoints do you need before UAT begins?"
            )
            StakeholderPersona.PRODUCT_OWNER -> listOf(
                "If an active story grows in effort, what partial slice still delivers value?",
                "Are there any UX edge cases in our active stories that need a quick scope call?",
                "Which finished story should QA verify first?"
            )
            StakeholderPersona.SOFTWARE_DEVELOPER -> listOf(
                "Are there any integration blockers or error-handling gaps on active stories?",
                "Can we confirm technical readiness so I can pin our architecture decision for QA?",
                "What fallback behavior is implemented if an upstream service times out?"
            )
            StakeholderPersona.QA_TESTER -> listOf(
                "Are our active stories ready for QA handoff once engineering finishes?",
                "Which failure or offline scenarios will you test first in QA / Review?",
                "Are there any regression areas in existing workflows we need to watch?"
            )
        }
        ProjectPhase.QA_VERIFICATION -> when (persona) {
            StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
                "Do the stories in QA satisfy your UAT and regulatory sign-off criteria?",
                "How will operations track our primary KPI immediately after release?",
                "Are there any launch-day communication or rollout constraints?"
            )
            StakeholderPersona.PRODUCT_OWNER -> listOf(
                "Do the verified stories meet our Definition of Done for MVP release?",
                "Are any minor QA findings acceptable to log as Phase 2 follow-ups?",
                "Are you ready to approve moving verified stories to Done?"
            )
            StakeholderPersona.SOFTWARE_DEVELOPER -> listOf(
                "Have all QA defects, logging, and rollback safeguards been verified?",
                "Are performance and security NFR checks passing under peak load?",
                "Is the deployment checklist green for moving stories to Done?"
            )
            StakeholderPersona.QA_TESTER -> listOf(
                "Have all Given/When/Then criteria and negative edge cases passed testing?",
                "Are regression checks clean across existing user workflows?",
                "Do we have QA sign-off to move verified stories into Done?"
            )
        }
        ProjectPhase.RELEASE_RETROSPECTIVE -> when (persona) {
            StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
                "How do early post-launch results compare against our target business KPI?",
                "What business outcomes should drive Phase 2 investment?",
                "What worked best in our requirements and decision governance?"
            )
            StakeholderPersona.PRODUCT_OWNER -> listOf(
                "Which deferred features should top our Phase 2 product roadmap?",
                "What user feedback has stood out since completing Sprint 1?",
                "How can we improve story slicing in our next release?"
            )
            StakeholderPersona.SOFTWARE_DEVELOPER -> listOf(
                "What technical debt or scalability upgrades should we plan for Phase 2?",
                "How did our NFR specifications hold up during implementation?",
                "Any architectural lessons to carry into the next BA simulation?"
            )
            StakeholderPersona.QA_TESTER -> listOf(
                "Did any edge cases surface late that we should add to future AC templates?",
                "How strong is our automated regression suite after this release?",
                "What quality improvements should we prioritize for Phase 2?"
            )
        }
    }

    /**
     * Executes a single state-machine turn for a routine stakeholder message, returning
     * a predefined phase- and persona-grounded reply plus a phase-aware Senior BA Mentor tip.
     */
    fun nextStakeholderResponse(
        project: BAProject,
        persona: StakeholderPersona,
        history: List<ChatMessage>,
        userMessage: String,
        mentorModeEnabled: Boolean
    ): PhaseTurnResult {
        val phase = resolvePhase(project)
        val cursorKey = "${project.id}|${persona.name}|${phase.name}"
        val cursor = responseCursors[cursorKey] ?: 0
        val normalized = userMessage.trim().lowercase(Locale.getDefault())

        // If the user references a specific User Story code (e.g., US-01), delegate to story-grounded reply
        val referencedStory = findReferencedStory(project.userStories, normalized)
        val context = buildContext(project, persona, cursor)
        val predefinedSlots = responseSetFor(phase, persona)
        val priorStakeholderTexts = history
            .filter { it.sender == MessageSender.STAKEHOLDER }
            .map { it.text }

        val selectedReply: String
        val usedIndex: Int
        val resolvedMood: StakeholderMood
        var behavioralMentorTip: String? = null

        val humanReaction = if (referencedStory == null) {
            HumanStakeholderReactor.matchHumanReaction(
                project = project,
                persona = persona,
                phase = phase,
                rawUserMessage = userMessage,
                cursor = cursor
            )
        } else {
            null
        }

        val isRequirementGatheringPhase =
            phase == ProjectPhase.DISCOVERY || phase == ProjectPhase.REFINEMENT
        val detectedIntent = stakeholderManager.detectRequirementIntent(
            userMessage = userMessage,
            project = project,
            referencedStory = referencedStory
        )
        val shouldUseIntelligentBehavioralEngine =
            isRequirementGatheringPhase || stakeholderManager.isLifecycleTechniqueIntent(detectedIntent)

        if (humanReaction != null && priorStakeholderTexts.none { it.equals(humanReaction.replyText, ignoreCase = true) }) {
            selectedReply = humanReaction.replyText
            usedIndex = cursor
            resolvedMood = humanReaction.mood
        } else if (shouldUseIntelligentBehavioralEngine) {
            val feedback = stakeholderManager.generateRequirementGatheringFeedback(
                project = project,
                persona = persona,
                phase = phase,
                history = history,
                userMessage = userMessage,
                referencedStory = referencedStory,
                cursor = cursor,
                mentorModeEnabled = mentorModeEnabled
            )
            selectedReply = feedback.replyText
            usedIndex = cursor
            resolvedMood = feedback.mood
            behavioralMentorTip = feedback.mentorTip
        } else if (referencedStory != null) {
            selectedReply = buildStorySpecificPhaseReply(phase, persona, referencedStory, context)
            usedIndex = cursor
            resolvedMood = HumanSpeechProsody.inferMoodFromText(selectedReply, persona)
        } else {
            // 1. Try matching a predefined slot by keyword intent within this phase's response set
            val matchedIndex = predefinedSlots.indexOfFirst { slot ->
                slot.keywords.any { kw -> normalized.contains(kw) }
            }

            if (matchedIndex >= 0) {
                val candidate = predefinedSlots[matchedIndex].builder(context)
                if (priorStakeholderTexts.none { it.equals(candidate, ignoreCase = true) }) {
                    selectedReply = candidate
                    usedIndex = matchedIndex
                } else {
                    // Already used that exact slot in this thread; advance to next unused predefined slot in phase
                    val nextUnused = findNextUnusedSlot(predefinedSlots, context, priorStakeholderTexts, cursor)
                    selectedReply = nextUnused.first
                    usedIndex = nextUnused.second
                }
            } else {
                // 2. Routine open-ended prompt -> advance cleanly through this phase's predefined response set
                val nextUnused = findNextUnusedSlot(predefinedSlots, context, priorStakeholderTexts, cursor)
                selectedReply = nextUnused.first
                usedIndex = nextUnused.second
            }
            resolvedMood = HumanSpeechProsody.inferMoodFromText(selectedReply, persona)
        }

        responseCursors[cursorKey] = cursor + 1

        val mentorTip = if (mentorModeEnabled) {
            behavioralMentorTip ?: buildPhaseMentorTip(project, phase, persona, referencedStory, normalized, cursor)
        } else {
            null
        }

        return PhaseTurnResult(
            phase = phase,
            replyText = selectedReply,
            mentorTip = mentorTip,
            responseIndex = usedIndex,
            mood = resolvedMood
        )
    }

    fun roundtableGoalFor(phase: ProjectPhase): String = when (phase) {
        ProjectPhase.DISCOVERY ->
            "Facilitate one shared kickoff table: align Elena's business KPIs, Marcus's MVP scope, Priya's architecture limits, and Devon's quality expectations."
        ProjectPhase.REFINEMENT ->
            "Run a live backlog refinement roundtable to lock acceptance criteria, NFRs, and pin cross-functional sign-offs before sprint delivery."
        ProjectPhase.DELIVERY ->
            "Hold an active sprint sync with all stakeholders to resolve trade-offs, guard against scope creep, and clear QA handoff blockers."
        ProjectPhase.QA_VERIFICATION ->
            "Lead a joint UAT & QA readiness table so Business, Product, Dev, and QA confirm Definition of Done together."
        ProjectPhase.RELEASE_RETROSPECTIVE ->
            "Host a post-release retrospective table to review live KPI outcomes, technical debt lessons, and Phase 2 priorities."
    }

    fun roundtableProbesFor(phase: ProjectPhase): List<String> = when (phase) {
        ProjectPhase.DISCOVERY -> listOf(
            "Team, let's align on our #1 business KPI, MVP Must-Haves, and key technical risks for this project.",
            "If our timeline gets tight, how should Business, Product, and Dev balance scope vs. compliance?",
            "@Priya and @Devon, what non-functional requirements and testability guardrails must we capture upfront?"
        )
        ProjectPhase.REFINEMENT -> listOf(
            "Are Business, Product, Dev, and QA aligned on our Definition of Ready so we can start Sprint Delivery?",
            "@Marcus and @Priya, which backlog story has the highest risk and how should we slice it?",
            "Can we confirm our compliance boundaries and pin a shared baseline decision for the Meeting Log?"
        )
        ProjectPhase.DELIVERY -> listOf(
            "Quick sprint sync: are our active stories tracking toward the business KPI with zero hidden blockers?",
            "A stakeholder asked for a mid-sprint extra feature—how should the table handle this scope request?",
            "@Priya and @Devon, are API contracts, fallbacks, and test cases ready for QA / Review handoff?"
        )
        ProjectPhase.QA_VERIFICATION -> listOf(
            "Let's run our Definition of Done check: do Business, PO, Dev, and QA sign off on releasing these stories?",
            "@Devon and @Priya, did all negative flows, regression checks, and NFR performance tests pass?",
            "@Elena and @Marcus, how will we measure our primary KPI right after launch?"
        )
        ProjectPhase.RELEASE_RETROSPECTIVE -> listOf(
            "Now that all stories are Done, what should top our Phase 2 roadmap across Business, Product, Dev, and QA?",
            "What worked best in our requirements governance and acceptance criteria during this release?",
            "@Priya and @Devon, what scalability or automated testing upgrades should we plan next?"
        )
    }

    /**
     * Orchestrates a multi-stakeholder Roundtable turn where active stakeholders seated at the
     * same table respond sequentially with cross-functional awareness — 100% local, zero Gemini calls.
     */
    fun nextRoundtableResponses(
        project: BAProject,
        history: List<ChatMessage>,
        userMessage: String,
        activeParticipants: Set<StakeholderPersona>,
        mentorModeEnabled: Boolean
    ): RoundtableTurnResult {
        val phase = resolvePhase(project)
        val seated = StakeholderPersona.entries.filter { it in activeParticipants }
            .ifEmpty { StakeholderPersona.entries }
        val normalized = userMessage.trim().lowercase(Locale.getDefault())

        val speakers = selectRoundtableSpeakers(normalized, seated, phase)
        val replies = mutableListOf<RoundtableSpeakerReply>()
        val runningHistory = history.toMutableList()

        speakers.forEachIndexed { idx, persona ->
            val personaHistory = runningHistory.filter { it.personaKey == persona.name }
            val turn = nextStakeholderResponse(
                project = project,
                persona = persona,
                history = personaHistory,
                userMessage = userMessage,
                mentorModeEnabled = false
            )

            val spokenText = if (idx == 0) {
                turn.replyText
            } else {
                val previousSpeaker = speakers[idx - 1]
                val handoff = HumanStakeholderReactor.humanTableHandoff(
                    current = persona,
                    previous = previousSpeaker,
                    phase = phase,
                    seed = runningHistory.size + idx
                )
                "$handoff ${turn.replyText}"
            }

            val isLastSpeaker = idx == speakers.lastIndex
            val tableMentorTip = if (mentorModeEnabled && isLastSpeaker) {
                buildRoundtableMentorTip(project, phase, speakers)
            } else {
                null
            }

            replies.add(
                RoundtableSpeakerReply(
                    persona = persona,
                    replyText = spokenText,
                    mentorTip = tableMentorTip,
                    mood = turn.mood
                )
            )
            runningHistory.add(
                ChatMessage(
                    sender = MessageSender.STAKEHOLDER,
                    personaKey = persona.name,
                    text = turn.replyText
                )
            )
        }

        return RoundtableTurnResult(phase = phase, replies = replies)
    }

    private fun selectRoundtableSpeakers(
        normalized: String,
        seated: List<StakeholderPersona>,
        phase: ProjectPhase
    ): List<StakeholderPersona> {
        // Check explicit @all / team-wide cues first
        val asksWholeTeam = listOf("@all", "everyone", "all stakeholders", "whole team", "team,", "around the table", "all of you")
            .any { normalized.contains(it) }
        if (asksWholeTeam) return seated

        // Check explicit @mentions or stakeholder names/roles
        val directlyMentioned = seated.filter { persona ->
            val firstName = persona.personName.substringBefore(" ").lowercase(Locale.getDefault())
            val mentionTokens = when (persona) {
                StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf("@elena", firstName, "vp", "business stakeholder")
                StakeholderPersona.PRODUCT_OWNER -> listOf("@marcus", firstName, "product owner", " po ")
                StakeholderPersona.SOFTWARE_DEVELOPER -> listOf("@priya", firstName, "developer", "engineer", "dev ")
                StakeholderPersona.QA_TESTER -> listOf("@devon", firstName, "qa tester", "tester", " qa")
            }
            mentionTokens.any { token -> normalized.contains(token) }
        }
        if (directlyMentioned.isNotEmpty()) {
            // If exactly 1 person was explicitly @mentioned and others are seated, optionally bring in 1 natural cross-functional partner
            if (directlyMentioned.size == 1 && seated.size > 1 && !normalized.startsWith("@")) {
                val lead = directlyMentioned.first()
                val partner = naturalPartnerFor(lead, seated)
                return listOfNotNull(lead, partner)
            }
            return directlyMentioned
        }

        // Topic-driven cross-functional routing so the right 2–3 stakeholders chime in naturally
        val topicMatches = mutableListOf<StakeholderPersona>()
        if (listOf("kpi", "roi", "budget", "compliance", "regulat", "deadline", "business", "launch", "uat", "executive").any { normalized.contains(it) }) {
            topicMatches.add(StakeholderPersona.BUSINESS_STAKEHOLDER)
        }
        if (listOf("mvp", "scope", "priorit", "backlog", "roadmap", "slice", "user", "story", "feature", "value", "phase 2").any { normalized.contains(it) }) {
            topicMatches.add(StakeholderPersona.PRODUCT_OWNER)
        }
        if (listOf("api", "architect", "legacy", "nfr", "latency", "security", "technical", "risk", "integrat", "fallback", "blocker", "performance").any { normalized.contains(it) }) {
            topicMatches.add(StakeholderPersona.SOFTWARE_DEVELOPER)
        }
        if (listOf("qa", "test", "criteria", "given", "edge", "negative", "regression", "bug", "defect", "done", "sign-off", "sign off").any { normalized.contains(it) }) {
            topicMatches.add(StakeholderPersona.QA_TESTER)
        }

        val filteredTopics = seated.filter { it in topicMatches }
        if (filteredTopics.size >= 2) {
            return filteredTopics
        }
        if (filteredTopics.size == 1) {
            val lead = filteredTopics.first()
            val partner = naturalPartnerFor(lead, seated)
            return listOfNotNull(lead, partner)
        }

        // Default general roundtable question: bring in phase-relevant panel (up to 3–4 seated stakeholders)
        val phaseOrder = when (phase) {
            ProjectPhase.DISCOVERY -> listOf(
                StakeholderPersona.BUSINESS_STAKEHOLDER,
                StakeholderPersona.PRODUCT_OWNER,
                StakeholderPersona.SOFTWARE_DEVELOPER,
                StakeholderPersona.QA_TESTER
            )
            ProjectPhase.REFINEMENT -> listOf(
                StakeholderPersona.PRODUCT_OWNER,
                StakeholderPersona.SOFTWARE_DEVELOPER,
                StakeholderPersona.QA_TESTER,
                StakeholderPersona.BUSINESS_STAKEHOLDER
            )
            ProjectPhase.DELIVERY -> listOf(
                StakeholderPersona.SOFTWARE_DEVELOPER,
                StakeholderPersona.PRODUCT_OWNER,
                StakeholderPersona.QA_TESTER,
                StakeholderPersona.BUSINESS_STAKEHOLDER
            )
            ProjectPhase.QA_VERIFICATION -> listOf(
                StakeholderPersona.QA_TESTER,
                StakeholderPersona.SOFTWARE_DEVELOPER,
                StakeholderPersona.PRODUCT_OWNER,
                StakeholderPersona.BUSINESS_STAKEHOLDER
            )
            ProjectPhase.RELEASE_RETROSPECTIVE -> listOf(
                StakeholderPersona.BUSINESS_STAKEHOLDER,
                StakeholderPersona.PRODUCT_OWNER,
                StakeholderPersona.SOFTWARE_DEVELOPER,
                StakeholderPersona.QA_TESTER
            )
        }
        return phaseOrder.filter { it in seated }.take(3).ifEmpty { seated }
    }

    private fun naturalPartnerFor(
        lead: StakeholderPersona,
        seated: List<StakeholderPersona>
    ): StakeholderPersona? {
        val preferredOrder = when (lead) {
            StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
                StakeholderPersona.PRODUCT_OWNER,
                StakeholderPersona.SOFTWARE_DEVELOPER,
                StakeholderPersona.QA_TESTER
            )
            StakeholderPersona.PRODUCT_OWNER -> listOf(
                StakeholderPersona.BUSINESS_STAKEHOLDER,
                StakeholderPersona.SOFTWARE_DEVELOPER,
                StakeholderPersona.QA_TESTER
            )
            StakeholderPersona.SOFTWARE_DEVELOPER -> listOf(
                StakeholderPersona.QA_TESTER,
                StakeholderPersona.PRODUCT_OWNER,
                StakeholderPersona.BUSINESS_STAKEHOLDER
            )
            StakeholderPersona.QA_TESTER -> listOf(
                StakeholderPersona.SOFTWARE_DEVELOPER,
                StakeholderPersona.PRODUCT_OWNER,
                StakeholderPersona.BUSINESS_STAKEHOLDER
            )
        }
        return preferredOrder.firstOrNull { it in seated }
    }


    private fun buildRoundtableMentorTip(
        project: BAProject,
        phase: ProjectPhase,
        speakers: List<StakeholderPersona>
    ): String {
        val names = speakers.joinToString(", ") { it.personName.substringBefore(" ") }
        val pinnedCount = project.chatsByPersona.values.flatten().count { it.isDecisionPinned } +
            project.roundtableMessages.count { it.isDecisionPinned }
        return when {
            pinnedCount == 0 ->
                "Strong facilitation across $names! Pin the clearest trade-off from this Roundtable to your Meeting Log to satisfy BA Decision Audit governance."
            phase == ProjectPhase.DISCOVERY || phase == ProjectPhase.REFINEMENT ->
                "Great cross-functional alignment with $names. Turn these agreed boundaries into testable Acceptance Criteria on the Kanban board."
            phase == ProjectPhase.DELIVERY ->
                "Solid Sprint Delivery sync with $names. Verify any engineering/QA handoff agreements are pinned before advancing stories to QA / Review."
            phase == ProjectPhase.QA_VERIFICATION ->
                "All-hands verification with $names is paying off—once Devon confirms QA sign-off, advance verified stories to Done."
            else ->
                "Excellent retrospective facilitation with $names on ${project.title}. Head to the Quiz tab to lock in extra BA XP!"
        }
    }

    fun resetProjectCursors(projectId: String) {
        responseCursors.keys.removeAll { it.startsWith("$projectId|") }
    }

    private fun findNextUnusedSlot(
        slots: List<PredefinedResponseSlot>,
        context: PhaseResponseContext,
        priorTexts: List<String>,
        cursor: Int
    ): Pair<String, Int> {
        for (offset in slots.indices) {
            val idx = (cursor + offset) % slots.size
            val rendered = slots[idx].builder(context)
            if (priorTexts.none { it.equals(rendered, ignoreCase = true) }) {
                return rendered to idx
            }
        }
        // If all phase slots have already been spoken in a long thread, fall back to the broader local engine
        val fallbackIdx = cursor % slots.size
        return slots[fallbackIdx].builder(context) to fallbackIdx
    }

    private fun buildContext(
        project: BAProject,
        persona: StakeholderPersona,
        cursor: Int
    ): PhaseResponseContext {
        val stories = project.userStories
        val insights = project.stakeholderInsights[persona.name].orEmpty()
        return PhaseResponseContext(
            project = project,
            primaryStory = stories.firstOrNull { it.priority == StoryPriority.HIGH } ?: stories.firstOrNull(),
            largestStory = stories.maxByOrNull { it.storyPoints } ?: stories.firstOrNull(),
            lowStory = stories.firstOrNull { it.priority == StoryPriority.LOW } ?: stories.lastOrNull(),
            inProgressStory = stories.firstOrNull { it.column == KanbanColumn.IN_PROGRESS },
            qaStory = stories.firstOrNull { it.column == KanbanColumn.QA_REVIEW },
            topMetric = project.keyMetrics.firstOrNull() ?: "measurable operational ROI",
            secondaryMetric = project.keyMetrics.getOrNull(1) ?: (project.keyMetrics.firstOrNull() ?: "customer adoption"),
            topConstraint = project.constraints.firstOrNull() ?: "fixed release timeline and compliance guardrails",
            secondaryConstraint = project.constraints.getOrNull(1) ?: (project.constraints.firstOrNull() ?: "legacy system integration limits"),
            totalPoints = stories.sumOf { it.storyPoints },
            doneCount = stories.count { it.column == KanbanColumn.DONE },
            totalStories = stories.size,
            customInsight = insights.takeIf { it.isNotEmpty() }?.let { it[cursor % it.size] }
        )
    }

    private fun buildStorySpecificPhaseReply(
        phase: ProjectPhase,
        persona: StakeholderPersona,
        story: UserStory,
        ctx: PhaseResponseContext
    ): String {
        val statusPrefix = "${story.code} is currently in ${story.column.label}"
        val phaseNote = when (phase) {
            ProjectPhase.DISCOVERY -> "$statusPrefix. Since the project is in Discovery, let's make sure ${story.code} genuinely moves ${ctx.topMetric} before we lock it in."
            ProjectPhase.REFINEMENT -> "$statusPrefix. For Refinement, ${story.code} needs at least ${BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA} clear, testable acceptance criteria — right now we're at ${story.acceptanceCriteria.size} — before we pull it into In Progress."
            ProjectPhase.DELIVERY -> "$statusPrefix. While the project is in Sprint Delivery, let's keep ${story.code} protected from scope creep around ${ctx.topConstraint} and pin any trade-offs before QA."
            ProjectPhase.QA_VERIFICATION -> when (story.column) {
                KanbanColumn.QA_REVIEW -> "$statusPrefix and needs to clear every happy path and failure check before we call it Done."
                KanbanColumn.DONE -> "$statusPrefix — verification is complete for this story."
                else -> "$statusPrefix, even though the project has other stories in QA Verification. It is not in QA yet — move it through Refinement and In Progress first."
            }
            ProjectPhase.RELEASE_RETROSPECTIVE -> when (story.column) {
                KanbanColumn.DONE -> "$statusPrefix. Now that ${story.code} is complete, let's watch how it moves ${ctx.topMetric} and see what we want to improve next."
                else -> "$statusPrefix, while the project wraps up release review. Confirm whether ${story.code} is deferred to a future release before closing."
            }
        }
        val (baseReply, _) = LocalBASimulationEngine.generateStakeholderReply(
            project = ctx.project,
            persona = persona,
            history = emptyList(),
            userMessage = "${story.code} ${story.title}",
            mentorModeEnabled = false
        )
        return "Good question on ${story.code}. $baseReply $phaseNote"
    }

    /**
     * Predefined human conversational response sets organized by (ProjectPhase, StakeholderPersona).
     */
    private fun responseSetFor(
        phase: ProjectPhase,
        persona: StakeholderPersona
    ): List<PredefinedResponseSlot> = when (phase) {
        ProjectPhase.DISCOVERY -> discoveryResponseSet(persona)
        ProjectPhase.REFINEMENT -> refinementResponseSet(persona)
        ProjectPhase.DELIVERY -> deliveryResponseSet(persona)
        ProjectPhase.QA_VERIFICATION -> qaVerificationResponseSet(persona)
        ProjectPhase.RELEASE_RETROSPECTIVE -> releaseResponseSet(persona)
    }

    private fun discoveryResponseSet(persona: StakeholderPersona): List<PredefinedResponseSlot> = when (persona) {
        StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
            PredefinedResponseSlot(listOf("kpi", "metric", "roi", "goal", "budget", "value")) { c ->
                "Look, from where I'm sitting at ${c.project.companyName}, the one number leadership is watching for ${c.project.title} is ${c.topMetric}. If Phase 1 doesn't clearly move us toward ${c.project.businessGoal}, it's going to be really tough getting Phase 2 funded."
            },
            PredefinedResponseSlot(listOf("constraint", "regulat", "deadline", "compliance", "limit", "risk")) { c ->
                "Honestly, the hard line we cannot cross is ${c.topConstraint}, right alongside ${c.secondaryConstraint}. We can flex on nice-to-have features, sure, but those two guardrails are completely non-negotiable."
            },
            PredefinedResponseSlot(listOf("customer", "pain", "segment", "user", "friction")) { c ->
                "Our ${c.project.domain} folks are feeling real friction every single day. ${c.project.summary} If we tackle ${c.primaryStory?.code ?: "our top workflow"} first, operations is going to breathe a huge sigh of relief."
            },
            PredefinedResponseSlot(listOf("hello", "hi", "overview", "kickoff", "scope")) { c ->
                c.customInsight?.let { "Glad we're kicking off ${c.project.title}! Here's the real context on our side at ${c.project.companyName}: $it" }
                    ?: "Good to get rolling on ${c.project.title} for ${c.project.companyName}. Bottom line for me is simple — ${c.project.businessGoal}. Let's pin down our top KPI and hard constraints first."
            }
        )
        StakeholderPersona.PRODUCT_OWNER -> listOf(
            PredefinedResponseSlot(listOf("mvp", "must-have", "phase 2", "priorit", "scope", "moscow")) { c ->
                "Honestly, for MVP, ${c.primaryStory?.let { "${it.code}, ${it.title}," } ?: "our high-priority work"} is an absolute Must-Have. Out of our ${c.totalPoints} story points, ${c.lowStory?.code ?: "the lower-priority items"} is the easiest piece to save for Phase 2 if capacity gets tight."
            },
            PredefinedResponseSlot(listOf("onboarding", "speed", "advanced", "feature", "balance")) { c ->
                "Think about what the user actually feels on day one — smooth onboarding and a fast core flow beat flashy extras every single time. Nail that first, and ${c.topMetric} will follow naturally."
            },
            PredefinedResponseSlot(listOf("pain", "validate", "user", "customer", "first")) { c ->
                "I'd love for us to validate ${c.primaryStory?.code ?: "US-01"} right out of the gate: ${c.primaryStory?.description ?: c.project.summary} Shipping one clean slice that users actually love beats half-building four stories."
            },
            PredefinedResponseSlot(listOf("backlog", "overview", "kickoff", "hello")) { c ->
                c.customInsight?.let { "Good timing — from the product side on ${c.project.title}, here's what I'm watching: $it" }
                    ?: "We've got ${c.totalStories} starter stories totaling ${c.totalPoints} points in Backlog for ${c.project.title}. Let's line up our MVP Must-Haves with Elena's numbers before we dive into refinement."
            }
        )
        StakeholderPersona.SOFTWARE_DEVELOPER -> listOf(
            PredefinedResponseSlot(listOf("dependenc", "legacy", "architect", "integrat", "technical")) { c ->
                "Real talk from engineering — ${c.topConstraint} is going to be our biggest architectural constraint. Before we commit to ${c.largestStory?.code ?: "the biggest story"}, let's sit down and nail the exact data contracts so there are no nasty surprises."
            },
            PredefinedResponseSlot(listOf("nfr", "performance", "security", "latency", "uptime")) { c ->
                "Good catch asking about NFRs early! Please put real numbers in the stories — latency limits, auth rules, and audit logs that respect ${c.secondaryConstraint}. Words like 'fast' or 'secure' always come back to bite us."
            },
            PredefinedResponseSlot(listOf("risk", "complex", "hardest", "estimate", "effort")) { c ->
                "Honestly, ${c.largestStory?.let { "${it.code}, ${it.title}, sitting at ${it.storyPoints} story points" } ?: "our core integration"} is the riskiest piece of ${c.project.title}. If we slice it down or run a quick spike now, the sprint will go way smoother."
            },
            PredefinedResponseSlot(listOf("hello", "hi", "overview", "kickoff")) { c ->
                c.customInsight?.let { "Early engineering heads-up on ${c.project.title}: $it" }
                    ?: "Appreciate you looping me in during Discovery! Once you and Marcus lock down the MVP order, pull me back in during Refinement so we nail the APIs and NFRs."
            }
        )
        StakeholderPersona.QA_TESTER -> listOf(
            PredefinedResponseSlot(listOf("vague", "acceptance", "criteria", "test", "ac")) { c ->
                "Fair warning from QA — if a story doesn't have at least ${BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA} clear Given, When, Then criteria with real pass or fail rules, I can't automate it cleanly. Concrete details save us both a lot of back-and-forth."
            },
            PredefinedResponseSlot(listOf("failure", "offline", "edge", "negative", "error")) { c ->
                "Oh, I'm already thinking through how users might break ${c.project.title}! Let's spell out what happens on timeouts, empty fields, duplicate taps, and permission errors around ${c.topConstraint}."
            },
            PredefinedResponseSlot(listOf("regression", "existing", "break", "impact")) { c ->
                "My biggest worry for ${c.project.companyName} is accidentally breaking something customers already rely on once ${c.primaryStory?.code ?: "the new work"} goes live. Let's make sure backward compatibility is right in the acceptance criteria."
            },
            PredefinedResponseSlot(listOf("hello", "hi", "overview", "kickoff")) { c ->
                c.customInsight?.let { "Glad we're chatting early on ${c.project.title} — here's what I'm keeping an eye on: $it" }
                    ?: "Really appreciate the early heads-up! Keep me in the loop as stories take shape so we catch vague requirements long before QA / Review."
            }
        )
    }

    private fun refinementResponseSet(persona: StakeholderPersona): List<PredefinedResponseSlot> = when (persona) {
        StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
            PredefinedResponseSlot(listOf("compliance", "budget", "boundary", "constraint", "sign-off", "sign off")) { c ->
                "Yeah, let's lock that in — ${c.topConstraint} really isn't something we can bend on for Phase 1. Protect ${c.topMetric} first, and if anything else gets squeezed, I'm totally fine pushing nice-to-haves to Phase 2."
            },
            PredefinedResponseSlot(listOf("priority", "kpi", "trade", "constraint")) { c ->
                "Honestly, if engineering ever has to pick between extra bells and whistles or hitting ${c.topMetric} on time, pick ${c.topMetric} every single time. That's what I promised the board."
            },
            PredefinedResponseSlot(listOf("approve", "decision", "pin", "mvp", "direction")) { c ->
                "You've got my green light on the Phase 1 MVP direction for ${c.project.title}! Go ahead and pin that decision in the Meeting Log so Marcus, Priya, and Devon all see we're aligned."
            },
            PredefinedResponseSlot(listOf("refine", "story", "metric")) { c ->
                c.customInsight?.let { "Quick thought from the business side at ${c.project.companyName}: $it" }
                    ?: "Just make sure every story we pull into In Progress ties cleanly back to ${c.topMetric} and ${c.secondaryMetric}."
            }
        )
        StakeholderPersona.PRODUCT_OWNER -> listOf(
            PredefinedResponseSlot(listOf("first", "in progress", "value", "order", "next")) { c ->
                "Let's pull ${c.primaryStory?.let { "${it.code}, ${it.title}," } ?: "our top-priority story"} into In Progress first — it gives users the biggest win and directly moves ${c.project.businessGoal}."
            },
            PredefinedResponseSlot(listOf("defer", "phase 2", "capacity", "cut", "low")) { c ->
                "Totally with you there. Across ${c.totalPoints} points, if Sprint 1 gets tight, we protect our High-priority stories and park ${c.lowStory?.code ?: "the lower-priority items"} cleanly in Phase 2."
            },
            PredefinedResponseSlot(listOf("acceptance", "criteria", "journey", "ready", "ac")) { c ->
                "Before we drag any story into In Progress, let's double-check it has at least ${BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA} Given, When, Then criteria covering both the smooth user path and clear error feedback."
            },
            PredefinedResponseSlot(listOf("refine", "backlog", "slice")) { c ->
                c.customInsight?.let { "From a product refinement angle: $it" }
                    ?: "If all ${c.totalStories} stories have a crisp Definition of Ready, engineering can hit the ground running without pausing to guess."
            }
        )
        StakeholderPersona.SOFTWARE_DEVELOPER -> listOf(
            PredefinedResponseSlot(listOf("api", "contract", "legacy", "dependenc", "in progress")) { c ->
                "Before we pull ${c.primaryStory?.code ?: "US-01"} into In Progress, let's lock down the API payload, idempotency keys, and how we'll safely work around ${c.topConstraint}. Five minutes now saves two days of rework."
            },
            PredefinedResponseSlot(listOf("nfr", "latency", "security", "uptime", "threshold")) { c ->
                "I'd put three concrete NFRs right on the refined stories: p95 latency under 300 milliseconds, role-based access checks, and clean audit logging that satisfies ${c.secondaryConstraint}."
            },
            PredefinedResponseSlot(listOf("risk", "slic", "largest", "complex", "point")) { c ->
                "Honestly, ${c.largestStory?.let { "${it.code} at ${it.storyPoints} points" } ?: "our biggest card"} is where things could get tricky. Confirm the fallback behavior now and engineering can build it cleanly in one pass."
            },
            PredefinedResponseSlot(listOf("decision", "align", "feasible", "ready")) { c ->
                c.customInsight?.let { "Quick engineering refinement note: $it" }
                    ?: "Yeah, ${c.project.title} is completely doable as long as ${c.topConstraint} is captured in the acceptance criteria. Pin that alignment in the Meeting Log and we're good to build."
            }
        )
        StakeholderPersona.QA_TESTER -> listOf(
            PredefinedResponseSlot(listOf("vague", "automate", "acceptance", "criteria", "ac")) { c ->
                "I'm scanning every Backlog card right now for testable language. On ${c.primaryStory?.code ?: "each story"}, let's spell out the exact validation message, state change, and numeric limits so there's zero guesswork."
            },
            PredefinedResponseSlot(listOf("boundary", "negative", "edge", "given", "when")) { c ->
                "Let's add at least one failure scenario per story — blank inputs, expired sessions, or a dropped connection — because trust me, real users hit those on day one."
            },
            PredefinedResponseSlot(listOf("environment", "data", "prereq", "test")) { c ->
                "For ${c.project.companyName}, we'll need anonymized staging data and a way to simulate failures around ${c.topConstraint} before cards land in QA / Review."
            },
            PredefinedResponseSlot(listOf("ready", "refine", "qa")) { c ->
                c.customInsight?.let { "Here's my QA refinement heads-up: $it" }
                    ?: "Seriously, tightening acceptance criteria during Refinement cuts our bug ping-pong in half once stories reach QA / Review."
            }
        )
    }

    private fun deliveryResponseSet(persona: StakeholderPersona): List<PredefinedResponseSlot> = when (persona) {
        StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
            PredefinedResponseSlot(listOf("mid-sprint", "request", "scope", "creep", "change")) { c ->
                "Whoa, hold the line on Sprint 1 scope! I know new requests sound urgent, but log it in the Backlog for Marcus to weigh later — we can't let mid-sprint extras derail ${c.topConstraint} or delay ${c.topMetric}."
            },
            PredefinedResponseSlot(listOf("kpi", "track", "target", "progress", "status")) { c ->
                "With ${c.doneCount} of ${c.totalStories} stories already Done, keeping ${c.inProgressStory?.code ?: "our active work"} dialed in on ${c.project.businessGoal} keeps our launch numbers right on schedule."
            },
            PredefinedResponseSlot(listOf("checkpoint", "uat", "executive", "review")) { c ->
                "Let's put a quick 15-minute UAT walkthrough on the calendar as soon as ${c.inProgressStory?.code ?: "the active story"} hits QA / Review — executives hate last-minute surprises."
            },
            PredefinedResponseSlot(listOf("delivery", "sprint", "update")) { c ->
                c.customInsight?.let { "Checking in from the business side: $it" }
                    ?: "Love the focus — keep the team shipping high-impact MVP stories rather than polishing low-priority extras."
            }
        )
        StakeholderPersona.PRODUCT_OWNER -> listOf(
            PredefinedResponseSlot(listOf("slice", "effort", "grows", "value", "capacity")) { c ->
                "If ${c.inProgressStory?.code ?: "an active story"} starts getting heavier than we thought, let's ship the core happy-path value first and spin any secondary polish into a clean follow-up card."
            },
            PredefinedResponseSlot(listOf("ux", "edge", "scope", "call", "decision")) { c ->
                "When a UX edge case pops up mid-sprint, always default to clear user feedback and safe recovery — and pin that call in the Meeting Log so Priya and Devon stay completely in sync."
            },
            PredefinedResponseSlot(listOf("qa", "first", "verify", "next")) { c ->
                "Let's get ${c.inProgressStory?.let { "${it.code}, ${it.title}," } ?: "our active high-priority card"} over to QA / Review first so Devon isn't stuck waiting until the end of the sprint."
            },
            PredefinedResponseSlot(listOf("delivery", "sprint", "wip")) { c ->
                c.customInsight?.let { "Quick product check-in during delivery: $it" }
                    ?: "Let's keep work in progress light — finishing what's already moving beats starting two new Backlog cards."
            }
        )
        StakeholderPersona.SOFTWARE_DEVELOPER -> listOf(
            PredefinedResponseSlot(listOf("blocker", "integrat", "error", "gap", "active")) { c ->
                "On ${c.inProgressStory?.code ?: "our active story"}, we've got the main service wired up around ${c.topConstraint}. Just confirm the exact retry error message you want users to see and we're ready for QA."
            },
            PredefinedResponseSlot(listOf("readiness", "pin", "decision", "qa", "architect")) { c ->
                "Good news — engineering is ready on ${c.inProgressStory?.code ?: "this sprint slice"}. API contracts, audit logging, and NFR checks are all wired in. Pin this technical sign-off in your Meeting Log to unlock QA."
            },
            PredefinedResponseSlot(listOf("fallback", "timeout", "upstream", "offline")) { c ->
                "If that upstream service hangs or times out, we fail gracefully, queue an idempotent retry, and alert ops without ever dropping the user's input."
            },
            PredefinedResponseSlot(listOf("delivery", "build", "progress")) { c ->
                c.customInsight?.let { "Quick dev update on ${c.project.title}: $it" }
                    ?: "Build and unit tests are looking solid — I'll sync with Devon so QA's test scripts match our exact API payloads."
            }
        )
        StakeholderPersona.QA_TESTER -> listOf(
            PredefinedResponseSlot(listOf("handoff", "ready", "qa", "finish")) { c ->
                "I'm all set to jump on ${c.inProgressStory?.code ?: "active stories"} in QA / Review the minute Priya pushes to staging and our key technical decisions are pinned."
            },
            PredefinedResponseSlot(listOf("failure", "offline", "scenario", "first", "test")) { c ->
                "First thing I'm hitting in QA / Review is every Given, When, Then criterion, a simulated network drop, and our guardrails around ${c.topConstraint}."
            },
            PredefinedResponseSlot(listOf("regression", "existing", "watch", "workflow")) { c ->
                "I already lined up a regression sweep across ${c.project.companyName}'s existing flows just to be 100 percent sure ${c.inProgressStory?.code ?: "this sprint"} doesn't break anything unexpected."
            },
            PredefinedResponseSlot(listOf("delivery", "sprint", "prep")) { c ->
                c.customInsight?.let { "Quick QA prep update: $it" }
                    ?: "My automated test scripts are drafted and waiting — bring those cards over to QA / Review whenever engineering's ready."
            }
        )
    }

    private fun qaVerificationResponseSet(persona: StakeholderPersona): List<PredefinedResponseSlot> = when (persona) {
        StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
            PredefinedResponseSlot(listOf("uat", "regulatory", "sign-off", "sign off", "satisfy")) { c ->
                "I walked through ${c.qaStory?.code ?: "the QA stories"} with operations, and honestly they look great — they respect ${c.topConstraint} and hit our UAT bar. Once Devon clears QA, you have my green light to release."
            },
            PredefinedResponseSlot(listOf("kpi", "track", "release", "launch", "measure")) { c ->
                "Right after launch, my team is watching live dashboards against ${c.topMetric} and ${c.secondaryMetric} so we can prove the ROI right away."
            },
            PredefinedResponseSlot(listOf("rollout", "communication", "launch", "constraint")) { c ->
                "Let's do a phased rollout and brief frontline support ahead of time so ${c.project.companyName} customers barely feel a ripple."
            },
            PredefinedResponseSlot(listOf("qa", "verify", "done")) { c ->
                c.customInsight?.let { "Business UAT check-in: $it" }
                    ?: "We're right at the finish line — wrap up QA sign-off and let's close these stories out cleanly."
            }
        )
        StakeholderPersona.PRODUCT_OWNER -> listOf(
            PredefinedResponseSlot(listOf("definition of done", "done", "mvp", "meet", "release")) { c ->
                "I just reviewed ${c.qaStory?.let { "${it.code}, ${it.title}," } ?: "our QA stories"} and they really nail the MVP experience we aimed for. Once Devon confirms zero P1 or P2 bugs, move them straight to Done!"
            },
            PredefinedResponseSlot(listOf("minor", "finding", "phase 2", "follow-up", "bug")) { c ->
                "Any tiny cosmetic tweaks that don't break acceptance criteria or ${c.topConstraint}? Let's just log those neatly for Phase 2 instead of holding up a great launch."
            },
            PredefinedResponseSlot(listOf("approve", "ready", "move", "sign")) { c ->
                "You've got my Product Owner sign-off on ${c.project.title}! Finish the final check with Devon and drag those verified cards into Done."
            },
            PredefinedResponseSlot(listOf("qa", "review", "sprint")) { c ->
                c.customInsight?.let { "Product QA check-in: $it" }
                    ?: "Awesome momentum — we've already got ${c.doneCount} of ${c.totalStories} stories in Done."
            }
        )
        StakeholderPersona.SOFTWARE_DEVELOPER -> listOf(
            PredefinedResponseSlot(listOf("defect", "logging", "rollback", "safeguard", "verified")) { c ->
                "All QA tweaks on ${c.qaStory?.code ?: "our QA cards"} are patched and merged, structured audit logs are flowing, and our feature-flag rollback worked cleanly in staging."
            },
            PredefinedResponseSlot(listOf("performance", "security", "nfr", "load")) { c ->
                "Load and security tests came back green under peak simulated traffic while staying comfortably inside ${c.topConstraint}."
            },
            PredefinedResponseSlot(listOf("deployment", "checklist", "green", "done")) { c ->
                "Everything on engineering's deploy checklist is green — we're standing by to release the moment QA gives the nod."
            },
            PredefinedResponseSlot(listOf("qa", "review", "verify")) { c ->
                c.customInsight?.let { "Engineering verification note: $it" }
                    ?: "Zero open tech blockers left on our side — ready for final QA sign-off!"
            }
        )
        StakeholderPersona.QA_TESTER -> listOf(
            PredefinedResponseSlot(listOf("given", "when", "then", "passed", "edge", "criteria")) { c ->
                "Good news! Every Given, When, Then criterion and negative edge case on ${c.qaStory?.code ?: "the sprint stories"} passed in staging — even the timeout recovery and ${c.topConstraint} checks."
            },
            PredefinedResponseSlot(listOf("regression", "clean", "existing", "workflow")) { c ->
                "Full regression suite is totally green — zero broken workflows for existing ${c.project.companyName} users."
            },
            PredefinedResponseSlot(listOf("sign-off", "sign off", "done", "approve", "green")) { c ->
                "You've got official QA sign-off for ${c.project.title}! Definition of Done is completely clear — go ahead and move those verified stories to Done on the Kanban board."
            },
            PredefinedResponseSlot(listOf("qa", "verify", "test")) { c ->
                c.customInsight?.let { "QA verification wrap-up: $it" }
                    ?: "All test evidence is checked and logged. You're cleared to move the verified cards into Done!"
            }
        )
    }

    private fun releaseResponseSet(persona: StakeholderPersona): List<PredefinedResponseSlot> = when (persona) {
        StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
            PredefinedResponseSlot(listOf("kpi", "result", "launch", "compare", "impact")) { c ->
                "Seriously, awesome work! All ${c.totalStories} stories for ${c.project.title} are Done, and early ${c.project.companyName} numbers are already trending right toward ${c.topMetric}."
            },
            PredefinedResponseSlot(listOf("phase 2", "investment", "next", "future")) { c ->
                "Because you kept Phase 1 cleanly inside ${c.topConstraint}, leadership is already excited to fund Phase 2 analytics and automation. Really strong BA leadership."
            },
            PredefinedResponseSlot(listOf("governance", "decision", "worked", "retro")) { c ->
                "Having every big trade-off pinned in the Meeting Log made executive sign-offs effortless. Jump over to the Quiz tab next to lock in your XP!"
            }
        )
        StakeholderPersona.PRODUCT_OWNER -> listOf(
            PredefinedResponseSlot(listOf("phase 2", "roadmap", "deferred", "next")) { c ->
                "With MVP 100 percent Done, I'm excited to focus Phase 2 on smarter personalization and scaling ${c.secondaryMetric} for our power users."
            },
            PredefinedResponseSlot(listOf("feedback", "user", "launch", "sprint")) { c ->
                "Early user reactions to ${c.primaryStory?.code ?: "the release"} have been super positive — staying disciplined on MVP slicing totally paid off."
            },
            PredefinedResponseSlot(listOf("slic", "improve", "retro", "next")) { c ->
                "Keeping stories lean with crystal-clear acceptance criteria made this one of the smoothest sprints we've ever run at ${c.project.companyName}."
            }
        )
        StakeholderPersona.SOFTWARE_DEVELOPER -> listOf(
            PredefinedResponseSlot(listOf("debt", "scale", "phase 2", "upgrade")) { c ->
                "Production is running super steady! For Phase 2, let's carve out a small hardening slice for caching and extra observability around ${c.secondaryConstraint}."
            },
            PredefinedResponseSlot(listOf("nfr", "spec", "hold", "implement")) { c ->
                "Honestly, having real NFR numbers upfront saved us days of guessing — we hit every latency and reliability target on the first try."
            },
            PredefinedResponseSlot(listOf("lesson", "retro", "architect")) { c ->
                "Really enjoyed partnering with you on ${c.project.title}. Ready whenever you spin up the next project!"
            }
        )
        StakeholderPersona.QA_TESTER -> listOf(
            PredefinedResponseSlot(listOf("edge", "template", "ac", "late")) { c ->
                "Zero P1 bugs escaped to production — huge win! Putting failure and boundary checks right inside Given, When, Then criteria made QA a breeze."
            },
            PredefinedResponseSlot(listOf("regression", "automated", "suite")) { c ->
                "Our automated regression pack now covers every core flow in ${c.project.title}, so Phase 2 has a rock-solid safety net."
            },
            PredefinedResponseSlot(listOf("quality", "phase 2", "improve", "retro")) { c ->
                "Such a fun release working with you across the whole lifecycle. Head to the Quiz tab whenever you're ready to test your mastery of ${c.project.title}!"
            }
        )
    }

    private fun buildPhaseMentorTip(
        project: BAProject,
        phase: ProjectPhase,
        persona: StakeholderPersona,
        referencedStory: UserStory?,
        normalizedMsg: String,
        cursor: Int
    ): String {
        val pinnedCount = project.chatsByPersona.values.flatten().count { it.isDecisionPinned } +
            project.roundtableMessages.count { it.isDecisionPinned }
        val thinAcStory = project.userStories.firstOrNull {
            it.acceptanceCriteria.size < BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA
        }

        return when (phase) {
            ProjectPhase.DISCOVERY -> {
                if (persona == StakeholderPersona.BUSINESS_STAKEHOLDER || persona == StakeholderPersona.PRODUCT_OWNER) {
                    "Phase 1 (Discovery) complete! Next, pin a key KPI or scope boundary in the Meeting Log, then verify each Backlog story has ≥ ${BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA} acceptance criteria to enter Refinement."
                } else {
                    "Great early context from ${persona.shortName}! Make sure you also interview Elena Vance (Business) or Marcus Chen (PO) to satisfy Kanban Gate 1 (Discovery)."
                }
            }
            ProjectPhase.REFINEMENT -> {
                when {
                    thinAcStory != null ->
                        "Phase 2 (Refinement) tip: open ${thinAcStory.code} on the Kanban board and add at least ${BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA} Given/When/Then acceptance criteria so it passes Definition of Ready."
                    !hasStakeholderReply(project, StakeholderPersona.SOFTWARE_DEVELOPER) ->
                        "Next Refinement step: interview Priya Nair (Dev) on API contracts and NFRs, then move a refined story from Backlog to In Progress to advance to Sprint Delivery."
                    pinnedCount == 0 ->
                        "High-leverage BA move: tap 'Pin Decision' on this reply so your requirements baseline is logged before moving stories into QA / Review."
                    else ->
                        "Refinement gates are looking strong! Advance a refined story to In Progress on the Kanban board to transition into Phase 3 (Sprint Delivery)."
                }
            }
            ProjectPhase.DELIVERY -> {
                when {
                    !hasStakeholderReply(project, StakeholderPersona.SOFTWARE_DEVELOPER) ->
                        "Phase 3 (Delivery) blocker: consult Priya Nair (Dev) on technical feasibility so Kanban Gate 2 (In Progress → QA / Review) unlocks."
                    pinnedCount == 0 ->
                        "Tap 'Pin Decision' on a stakeholder agreement to create your audit trail and unlock Kanban Gate 2 (QA / Review)."
                    !hasStakeholderReply(project, StakeholderPersona.QA_TESTER) ->
                        "Delivery is rolling! Switch to Devon Brooks (QA) next to align on negative edge cases and prepare for Phase 4 (QA Verification)."
                    else ->
                        "Gate 2 is unlocked! Move active stories to QA / Review on the Kanban board to enter Phase 4 (QA Verification)."
                }
            }
            ProjectPhase.QA_VERIFICATION -> {
                when {
                    !hasStakeholderReply(project, StakeholderPersona.QA_TESTER) ->
                        "Phase 4 (QA Review) gate: interview Devon Brooks (QA) to verify negative flows and regression checks before moving stories to Done."
                    referencedStory != null ->
                        "Great story-level verification on ${referencedStory.code}! Once all Given/When/Then criteria pass, advance it to Done on the Kanban board."
                    else ->
                        "QA sign-off is in place! Advance verified stories to Done on the Kanban board to complete the sprint and enter Phase 5 (Release)."
                }
            }
            ProjectPhase.RELEASE_RETROSPECTIVE -> {
                if (cursor % 2 == 0) {
                    "Phase 5 (Release) achieved! Review your pinned decisions in the Meeting Log and run the Scenario Quiz to earn bonus BA XP."
                } else {
                    "Strong end-to-end BA execution on ${project.title} (${normalizedMsg.take(28).ifEmpty { "retrospective" }}). Generate a new project scenario on the Home tab whenever you're ready for the next challenge!"
                }
            }
        }
    }

    private fun hasStakeholderReply(project: BAProject, persona: StakeholderPersona): Boolean {
        val inOneOnOne = project.chatsByPersona[persona.name].orEmpty()
            .any { it.sender == MessageSender.STAKEHOLDER }
        val inRoundtable = project.roundtableMessages
            .any { it.sender == MessageSender.STAKEHOLDER && it.personaKey == persona.name }
        return inOneOnOne || inRoundtable
    }

    private fun findReferencedStory(stories: List<UserStory>, normalizedMsg: String): UserStory? {
        return stories.firstOrNull { story ->
            val code = story.code.lowercase(Locale.getDefault())
            normalizedMsg.contains(code) ||
                normalizedMsg.contains(code.replace("-", "")) ||
                normalizedMsg.contains(code.replace("-", " "))
        }
    }
}
