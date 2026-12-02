package com.example.viewmodel

import com.example.data.model.BAAnalysisEngine
import com.example.data.model.BALifecycleEngine
import com.example.data.model.BAProject
import com.example.data.model.ChatMessage
import com.example.data.model.MessageSender
import com.example.data.model.MoSCoWPriority
import com.example.data.model.RequirementCheckItem
import com.example.data.model.RequirementReviewStatus
import com.example.data.model.StakeholderPersona
import com.example.data.model.StoryPriority
import com.example.data.model.UserStory
import com.example.ui.voice.HumanSpeechProsody
import com.example.ui.voice.StakeholderMood
import java.util.Locale
import kotlin.math.abs

/**
 * Distinct human behavioral archetypes assigned uniquely to project stakeholders so
 * every project features realistic, non-uniform interpersonal dynamics during
 * requirement gathering and stakeholder interviews.
 */
enum class BehavioralArchetype(
    val label: String,
    val shortBadge: String,
    val communicationStyle: String,
    val decisionDriver: String,
    val watchOutTrigger: String,
    val trustBuilderHint: String,
    val baseRapport: Int,
    val defaultMood: StakeholderMood
) {
    DECISIVE_DRIVER(
        label = "Decisive Driver",
        shortBadge = "Driver",
        communicationStyle = "Direct, fast-paced, and outcome-first; expects crisp trade-offs over long preambles.",
        decisionDriver = "Measurable ROI, clear ownership, and launch-date certainty.",
        watchOutTrigger = "Vague questions, open-ended speculation, or creeping scope without business value.",
        trustBuilderHint = "Lead with numbers, tie questions directly to KPIs, and summarize decisions cleanly.",
        baseRapport = 46,
        defaultMood = StakeholderMood.DIRECT
    ),
    VISIONARY_STRATEGIST(
        label = "Visionary Strategist",
        shortBadge = "Visionary",
        communicationStyle = "Big-picture, narrative-driven, and customer-impact focused; loves connecting stories to strategy.",
        decisionDriver = "Long-term customer growth, competitive differentiation, and measurable adoption.",
        watchOutTrigger = "Narrow feature-tweaking that loses sight of the core customer outcome.",
        trustBuilderHint = "Connect requirements back to customer journeys and Phase 2 strategic value.",
        baseRapport = 54,
        defaultMood = StakeholderMood.ENTHUSIASTIC
    ),
    EMPATHETIC_COLLABORATOR(
        label = "Empathetic Collaborator",
        shortBadge = "Collaborator",
        communicationStyle = "Warm, consensus-seeking, and attentive to real user pain and cross-team alignment.",
        decisionDriver = "Reducing user friction, shared team clarity, and sustainable delivery.",
        watchOutTrigger = "Forcing unilateral decisions without acknowledging user pain or team bandwidth.",
        trustBuilderHint = "Ask about user struggles, invite co-creation, and confirm alignment across roles.",
        baseRapport = 58,
        defaultMood = StakeholderMood.WARM
    ),
    PRAGMATIC_NEGOTIATOR(
        label = "Pragmatic Negotiator",
        shortBadge = "Pragmatist",
        communicationStyle = "Balanced, trade-off oriented, and realistic about sprint capacity and phased rollouts.",
        decisionDriver = "High-value MVP slicing (MoSCoW) that ships safely within real constraints.",
        watchOutTrigger = "Treating every backlog item as Must-Have or ignoring sprint capacity limits.",
        trustBuilderHint = "Propose clear Must-Have vs. Phase 2 splits and weigh effort against user value.",
        baseRapport = 52,
        defaultMood = StakeholderMood.THOUGHTFUL
    ),
    ANALYTICAL_SKEPTIC(
        label = "Analytical Skeptic",
        shortBadge = "Skeptic",
        communicationStyle = "Evidence-driven and probing; politely challenges unvalidated assumptions until proven.",
        decisionDriver = "Hard data, validated edge cases, and verifiable non-functional thresholds.",
        watchOutTrigger = "Hand-wavy estimates, unverified assumptions, or skipping root-cause analysis.",
        trustBuilderHint = "Bring concrete examples, reference specific stories/metrics, and ask precise 'what-if' questions.",
        baseRapport = 38,
        defaultMood = StakeholderMood.CANDID
    ),
    SYSTEMS_ARCHITECT(
        label = "Systems Architect",
        shortBadge = "Architect",
        communicationStyle = "Structured and boundary-conscious; maps every requirement to interfaces, states, and failure modes.",
        decisionDriver = "Clean API contracts, data integrity, scalability, and resilient fallback design.",
        watchOutTrigger = "Ambiguous integrations, hidden legacy dependencies, or missing NFR targets.",
        trustBuilderHint = "Clarify data flows, latency/security NFRs, and upstream/downstream dependencies early.",
        baseRapport = 45,
        defaultMood = StakeholderMood.THOUGHTFUL
    ),
    DETAIL_GUARDIAN(
        label = "Detail Guardian",
        shortBadge = "Guardian",
        communicationStyle = "Thorough, methodical, and precision-focused; spots vague language and boundary gaps immediately.",
        decisionDriver = "Unambiguous Given/When/Then criteria, boundary rules, and zero-surprise handoffs.",
        watchOutTrigger = "Subjective words like 'fast', 'easy', or 'intuitive' without measurable pass/fail rules.",
        trustBuilderHint = "Convert vague wishes into exact thresholds, negative flows, and testable acceptance criteria.",
        baseRapport = 44,
        defaultMood = StakeholderMood.DIRECT
    ),
    RISK_AVERSE_AUDITOR(
        label = "Risk-Averse Auditor",
        shortBadge = "Auditor",
        communicationStyle = "Cautious, thorough, and protective of compliance, production stability, and audit trails.",
        decisionDriver = "Regulatory safety, rollback readiness, regression protection, and documented sign-offs.",
        watchOutTrigger = "Shortcuts on compliance, skipped QA regression, or undocumented scope changes.",
        trustBuilderHint = "Acknowledge constraints upfront, document risks explicitly, and pin key decisions in the log.",
        baseRapport = 36,
        defaultMood = StakeholderMood.CONCERNED
    )
}

enum class RapportTier(val label: String, val shortHint: String) {
    GUARDED(
        label = "Guarded",
        shortHint = "Wants crisp specifics before volunteering deeper insights"
    ),
    COLLABORATIVE(
        label = "Collaborative",
        shortHint = "Openly sharing trade-offs and requirement context"
    ),
    HIGH_TRUST(
        label = "High Trust",
        shortHint = "Candid partner volunteering hidden risks & fast sign-off"
    );

    companion object {
        fun fromScore(score: Int): RapportTier = when {
            score >= 75 -> HIGH_TRUST
            score >= 45 -> COLLABORATIVE
            else -> GUARDED
        }
    }
}

enum class RequirementGatheringIntent {
    FLAGGED_CLARIFICATION,
    BASELINE_CONFIRMATION,
    FUNNEL_AND_ROOT_CAUSE,
    RACI_AND_RTM_GOVERNANCE,
    STRATEGY_AND_BUSINESS_CASE,
    PROCESS_BPMN_DESIGN,
    UAT_AND_SCRUM_EXECUTION,
    CHANGE_ADKAR_SOP_KPI,
    KPI_AND_VALUE,
    SCOPE_AND_PRIORITIZATION,
    CONSTRAINTS_AND_COMPLIANCE,
    TECH_AND_NFR,
    ACCEPTANCE_AND_EDGE_CASES,
    STORY_DEEP_DIVE,
    OPEN_DISCOVERY
}

enum class QuestionQuality {
    SHARP_SPECIFIC,
    STANDARD,
    VAGUE_BROAD,
    RISKY_SHORTCUT
}

/**
 * Project-contextual behavioral profile assigned to a single stakeholder by [StakeholderManager].
 */
data class StakeholderBehavioralProfile(
    val persona: StakeholderPersona,
    val archetype: BehavioralArchetype,
    val rapportScore: Int,
    val rapportTier: RapportTier,
    val communicationStyle: String,
    val primaryFocus: String,
    val watchOutTrigger: String,
    val trustBuilderHint: String,
    val currentStance: String
)

/**
 * Output of [StakeholderManager] for a requirement-gathering dialogue turn.
 */
data class StakeholderFeedbackResult(
    val replyText: String,
    val mood: StakeholderMood,
    val mentorTip: String?,
    val profile: StakeholderBehavioralProfile,
    val intent: RequirementGatheringIntent,
    val questionQuality: QuestionQuality
)

/**
 * Assigns unique, deterministic per-project [StakeholderBehavioralProfile]s to each project
 * stakeholder and generates human-like, contextually relevant feedback during requirement
 * gathering using predefined dialogue templates and deterministic BA logic — 100% local.
 */
class StakeholderManager {

    private val roleArchetypePools: Map<StakeholderPersona, List<BehavioralArchetype>> = mapOf(
        StakeholderPersona.BUSINESS_STAKEHOLDER to listOf(
            BehavioralArchetype.DECISIVE_DRIVER,
            BehavioralArchetype.VISIONARY_STRATEGIST,
            BehavioralArchetype.RISK_AVERSE_AUDITOR,
            BehavioralArchetype.EMPATHETIC_COLLABORATOR
        ),
        StakeholderPersona.PRODUCT_OWNER to listOf(
            BehavioralArchetype.PRAGMATIC_NEGOTIATOR,
            BehavioralArchetype.EMPATHETIC_COLLABORATOR,
            BehavioralArchetype.VISIONARY_STRATEGIST,
            BehavioralArchetype.DECISIVE_DRIVER
        ),
        StakeholderPersona.SOFTWARE_DEVELOPER to listOf(
            BehavioralArchetype.ANALYTICAL_SKEPTIC,
            BehavioralArchetype.SYSTEMS_ARCHITECT,
            BehavioralArchetype.PRAGMATIC_NEGOTIATOR,
            BehavioralArchetype.DETAIL_GUARDIAN
        ),
        StakeholderPersona.QA_TESTER to listOf(
            BehavioralArchetype.DETAIL_GUARDIAN,
            BehavioralArchetype.RISK_AVERSE_AUDITOR,
            BehavioralArchetype.ANALYTICAL_SKEPTIC,
            BehavioralArchetype.EMPATHETIC_COLLABORATOR
        )
    )

    /**
     * Deterministically assigns a unique [BehavioralArchetype] and live [StakeholderBehavioralProfile]
     * to every stakeholder for [project]. No two stakeholders in the same project ever share an archetype.
     */
    fun assignProfiles(
        project: BAProject,
        phase: ProjectPhase = ProjectPhase.DISCOVERY
    ): Map<StakeholderPersona, StakeholderBehavioralProfile> {
        val seed = stableHash("${project.id}|${project.domain}|${project.difficultyTier}")
        val usedArchetypes = mutableSetOf<BehavioralArchetype>()
        val result = linkedMapOf<StakeholderPersona, StakeholderBehavioralProfile>()

        StakeholderPersona.entries.forEachIndexed { roleIdx, persona ->
            val pool = roleArchetypePools[persona].orEmpty()
            val startIdx = abs(seed + roleIdx * 31 + persona.ordinal * 17) % pool.size
            val chosen = (0 until pool.size)
                .map { offset -> pool[(startIdx + offset) % pool.size] }
                .firstOrNull { it !in usedArchetypes }
                ?: BehavioralArchetype.entries.first { it !in usedArchetypes }

            usedArchetypes.add(chosen)
            val rapport = computeRapportScore(project, persona, chosen)
            val tier = RapportTier.fromScore(rapport)

            result[persona] = StakeholderBehavioralProfile(
                persona = persona,
                archetype = chosen,
                rapportScore = rapport,
                rapportTier = tier,
                communicationStyle = chosen.communicationStyle,
                primaryFocus = buildProjectPrimaryFocus(project, persona),
                watchOutTrigger = chosen.watchOutTrigger,
                trustBuilderHint = chosen.trustBuilderHint,
                currentStance = buildCurrentStance(project, persona, chosen, tier, phase)
            )
        }

        return result
    }

    fun getProfile(
        project: BAProject,
        persona: StakeholderPersona,
        phase: ProjectPhase = ProjectPhase.DISCOVERY
    ): StakeholderBehavioralProfile {
        return assignProfiles(project, phase)[persona]
            ?: error("Missing behavioral profile for $persona")
    }

    /**
     * Evaluates the user's BA question quality to modulate stakeholder rapport and reaction style.
     */
    fun evaluateQuestionQuality(userMessage: String, project: BAProject): QuestionQuality {
        val normalized = userMessage.trim().lowercase(Locale.getDefault())
        if (normalized.isBlank()) return QuestionQuality.VAGUE_BROAD

        val riskyShortcutSignals = listOf(
            "skip testing", "skip qa", "skip compliance", "ignore compliance", "cut corners",
            "ship without", "just hardcode", "skip requirements", "don't need acceptance",
            "do not need acceptance", "skip validation", "bypass security"
        )
        if (riskyShortcutSignals.any { normalized.contains(it) }) {
            return QuestionQuality.RISKY_SHORTCUT
        }

        val storyMentioned = project.userStories.any {
            normalized.contains(it.code.lowercase(Locale.getDefault()))
        }
        val specificBaSignals = listOf(
            "kpi", "metric", "roi", "constraint", "compliance", "moscow", "must-have", "must have",
            "phase 2", "acceptance criteria", "given/when/then", "edge case", "negative flow",
            "nfr", "latency", "security", "uptime", "api", "dependency", "rollback", "trade-off",
            "tradeoff", "priority", "confirm", "clarify", "risk", "assumption", "root cause",
            "bottleneck", "boundary", "regression", "uat", "definition of ready", "definition of done",
            "deadline", "budget", "owner", "threshold", "fallback", "funnel", "5 whys", "five whys",
            "raci", "rtm", "traceability", "pestel", "swot", "force field", "business case",
            "go/no-go", "bpmn", "as-is", "to-be", "idempotenc", "retry", "adkar", "sop", "hypercare",
            "benefits", "seasonality", "hypothesis", "power-interest"
        )
        val wordCount = normalized.split(Regex("\\s+")).count { it.isNotBlank() }

        if (storyMentioned || (specificBaSignals.any { normalized.contains(it) } && wordCount >= 5)) {
            return QuestionQuality.SHARP_SPECIFIC
        }

        val vaguePatterns = listOf(
            "tell me everything", "what do you want", "anything else", "give me requirements",
            "just tell me", "what do we need", "all requirements", "explain the project",
            "idk", "whatever", "something", "stuff", "thoughts?", "ideas?"
        )
        if (wordCount <= 3 || vaguePatterns.any { normalized == it || normalized.startsWith("$it ") || normalized.contains(it) }) {
            return QuestionQuality.VAGUE_BROAD
        }

        return QuestionQuality.STANDARD
    }

    /**
     * Returns true when [intent] specifically probes one of the 6 end-to-end BA lifecycle
     * methodologies (Funnel/5 Whys, RACI/RTM, Strategy/ROI, BPMN, UAT/Scrum, ADKAR/SOPs/KPIs).
     */
    fun isLifecycleTechniqueIntent(intent: RequirementGatheringIntent): Boolean = when (intent) {
        RequirementGatheringIntent.FUNNEL_AND_ROOT_CAUSE,
        RequirementGatheringIntent.RACI_AND_RTM_GOVERNANCE,
        RequirementGatheringIntent.STRATEGY_AND_BUSINESS_CASE,
        RequirementGatheringIntent.PROCESS_BPMN_DESIGN,
        RequirementGatheringIntent.UAT_AND_SCRUM_EXECUTION,
        RequirementGatheringIntent.CHANGE_ADKAR_SOP_KPI -> true
        else -> false
    }

    /**
     * Classifies the BA's requirement-gathering and lifecycle intent using the prompt and live project workspace.
     */
    fun detectRequirementIntent(
        userMessage: String,
        project: BAProject,
        referencedStory: UserStory? = null
    ): RequirementGatheringIntent {
        val normalized = userMessage.trim().lowercase(Locale.getDefault())
        if (referencedStory != null) return RequirementGatheringIntent.STORY_DEEP_DIVE

        val hasFlaggedItems = project.analysisWorkspace.requirementStatuses.values
            .any { it == RequirementReviewStatus.NEEDS_CLARIFICATION }
        if (hasFlaggedItems && listOf("clarif", "flagged", "needs info", "unclear", "open question", "confirm").any { normalized.contains(it) }) {
            return RequirementGatheringIntent.FLAGGED_CLARIFICATION
        }

        return when {
            listOf("funnel", "5 whys", "five whys", "root cause", "regression", "hypothesis", "fact vs", "drop-off", "drop off", "analytics", "overload", "logs").any { normalized.contains(it) } ->
                RequirementGatheringIntent.FUNNEL_AND_ROOT_CAUSE
            listOf("raci", "power-interest", "power interest", "rtm", "traceability", "accountable", "raid", "out-of-scope", "out of scope").any { normalized.contains(it) } ->
                RequirementGatheringIntent.RACI_AND_RTM_GOVERNANCE
            listOf("pestel", "swot", "force field", "business case", "go/no-go", "go no go", "steering committee", "roi", "payback", "margin", "do nothing").any { normalized.contains(it) } ->
                RequirementGatheringIntent.STRATEGY_AND_BUSINESS_CASE
            listOf("bpmn", "as-is", "as is", "to-be", "to be", "bottleneck", "idempotenc", "dead-letter", "dead letter", "reconcil", "process model", "async", "retry").any { normalized.contains(it) } ->
                RequirementGatheringIntent.PROCESS_BPMN_DESIGN
            listOf("uat", "defect", "scrum", "daily scrum", "4 cs", "story point", "burndown", "velocity", "sprint review", "retrospective", "rollback").any { normalized.contains(it) } ->
                RequirementGatheringIntent.UAT_AND_SCRUM_EXECUTION
            listOf("adkar", "sop", "change management", "training", "hypercare", "benefits", "post-launch", "post launch", "closure", "seasonality", "adoption").any { normalized.contains(it) } ->
                RequirementGatheringIntent.CHANGE_ADKAR_SOP_KPI
            listOf("baseline", "confirm requirement", "sign off", "sign-off", "approve", "aligned", "lock in").any { normalized.contains(it) } ->
                RequirementGatheringIntent.BASELINE_CONFIRMATION
            listOf("kpi", "metric", "revenue", "business goal", "success", "target", "measure", "customer", "pain").any { normalized.contains(it) } ->
                RequirementGatheringIntent.KPI_AND_VALUE
            listOf("mvp", "scope", "moscow", "must-have", "must have", "should have", "could have", "phase 2", "priorit", "slice", "backlog", "defer").any { normalized.contains(it) } ->
                RequirementGatheringIntent.SCOPE_AND_PRIORITIZATION
            listOf("constraint", "compliance", "regulat", "budget", "deadline", "legal", "audit", "policy", "risk", "assumption").any { normalized.contains(it) } ->
                RequirementGatheringIntent.CONSTRAINTS_AND_COMPLIANCE
            listOf("api", "architect", "legacy", "nfr", "latency", "performance", "security", "uptime", "integrat", "database", "migration", "dependency", "fallback", "technical").any { normalized.contains(it) } ->
                RequirementGatheringIntent.TECH_AND_NFR
            listOf("acceptance", "criteria", "given", "when", "then", "test", "edge", "negative", "boundary", "regression", "vague", "qa", "offline", "error").any { normalized.contains(it) } ->
                RequirementGatheringIntent.ACCEPTANCE_AND_EDGE_CASES
            else -> RequirementGatheringIntent.OPEN_DISCOVERY
        }
    }

    /**
     * Generates rich, human, contextually grounded feedback for the requirement-gathering phases
     * ([ProjectPhase.DISCOVERY] and [ProjectPhase.REFINEMENT]) using predefined dialogue templates
     * modulated by the stakeholder's unique [BehavioralArchetype], live [RapportTier], and
     * [BAProject.analysisWorkspace] state.
     */
    fun generateRequirementGatheringFeedback(
        project: BAProject,
        persona: StakeholderPersona,
        phase: ProjectPhase,
        history: List<ChatMessage>,
        userMessage: String,
        referencedStory: UserStory?,
        cursor: Int,
        mentorModeEnabled: Boolean
    ): StakeholderFeedbackResult {
        val baseProfile = getProfile(project, persona, phase)
        val quality = evaluateQuestionQuality(userMessage, project)
        val intent = detectRequirementIntent(userMessage, project, referencedStory)

        // Reflect the immediate turn's impact on rapport so the stakeholder reacts organically in real time
        val instantDelta = when (quality) {
            QuestionQuality.SHARP_SPECIFIC -> 4
            QuestionQuality.STANDARD -> 1
            QuestionQuality.VAGUE_BROAD -> -4
            QuestionQuality.RISKY_SHORTCUT -> -10
        }
        val liveScore = (baseProfile.rapportScore + instantDelta).coerceIn(15, 100)
        val liveProfile = baseProfile.copy(
            rapportScore = liveScore,
            rapportTier = RapportTier.fromScore(liveScore)
        )

        val priorTexts = history
            .filter { it.sender == MessageSender.STAKEHOLDER }
            .map { it.text }

        // Build candidate reply with deterministic non-repetition fallback across template variants
        var selectedReply = ""
        var usedOffset = 0
        for (offset in 0 until 4) {
            val candidate = composeTemplateReply(
                project = project,
                profile = liveProfile,
                phase = phase,
                intent = intent,
                quality = quality,
                referencedStory = referencedStory,
                variantIndex = cursor + offset
            )
            selectedReply = candidate
            usedOffset = offset
            if (priorTexts.none { it.equals(candidate, ignoreCase = true) }) {
                break
            }
        }

        val mood = resolveMood(liveProfile, quality, intent, selectedReply)
        val mentorTip = if (mentorModeEnabled) {
            buildProfileMentorTip(
                profile = liveProfile,
                intent = intent,
                quality = quality,
                project = project,
                phase = phase,
                referencedStory = referencedStory,
                variantIndex = cursor + usedOffset
            )
        } else {
            null
        }

        return StakeholderFeedbackResult(
            replyText = selectedReply,
            mood = mood,
            mentorTip = mentorTip,
            profile = liveProfile,
            intent = intent,
            questionQuality = quality
        )
    }

    /**
     * Builds a profile-aware Senior BA Mentor tip for any project phase, helping the user
     * adapt their communication style to the stakeholder's assigned behavioral archetype.
     */
    fun buildProfileMentorTip(
        profile: StakeholderBehavioralProfile,
        intent: RequirementGatheringIntent,
        quality: QuestionQuality,
        project: BAProject,
        phase: ProjectPhase,
        referencedStory: UserStory? = null,
        variantIndex: Int = 0
    ): String {
        val firstName = profile.persona.personName.substringBefore(" ")
        val archetypeName = profile.archetype.label
        val flaggedCount = project.analysisWorkspace.requirementStatuses.values
            .count { it == RequirementReviewStatus.NEEDS_CLARIFICATION }

        return when {
            quality == QuestionQuality.VAGUE_BROAD ->
                "$firstName is a $archetypeName (${profile.rapportTier.label} rapport). Broad prompts lose momentum with this style — narrow your next question to a specific story (like ${project.userStories.firstOrNull()?.code ?: "US-01"}), KPI, or constraint."
            quality == QuestionQuality.RISKY_SHORTCUT ->
                "Watch out: pushing shortcuts triggers $firstName's $archetypeName friction point (${profile.watchOutTrigger.lowercase(Locale.getDefault())}). Reframe around phased MoSCoW scope instead of cutting quality."
            referencedStory != null ->
                "Great precision referencing ${referencedStory.code} with $firstName ($archetypeName). ${profile.trustBuilderHint} Next, capture the exact acceptance threshold in the Backlog or pin this call in the Meeting Log."
            flaggedCount > 0 && intent == RequirementGatheringIntent.FLAGGED_CLARIFICATION ->
                "Smart BA move resolving your flagged 'Needs Info' requirement directly with $firstName ($archetypeName). Once satisfied, mark it Confirmed in the Requirements Workbench."
            profile.rapportTier == RapportTier.HIGH_TRUST ->
                "High Trust unlocked with $firstName ($archetypeName)! They are sharing candid insider risks now — pin their key trade-off in the Meeting Log while you have strong alignment."
            profile.rapportTier == RapportTier.GUARDED ->
                "$firstName ($archetypeName) is still ${profile.rapportTier.label} (${profile.rapportScore}%). To build rapport fast: ${profile.trustBuilderHint}"
            phase == ProjectPhase.DISCOVERY -> {
                val tips = listOf(
                    "Adapting to $firstName ($archetypeName): ${profile.trustBuilderHint}",
                    "In Discovery, $firstName responds best when you tie questions back to ${profile.primaryFocus}. Pin any hard constraint they confirm.",
                    "Notice how $firstName's $archetypeName lens prioritizes ${profile.archetype.decisionDriver.lowercase(Locale.getDefault())} Cross-check their view against another stakeholder before locking scope."
                )
                tips[abs(variantIndex) % tips.size]
            }
            else -> {
                val tips = listOf(
                    "Working with $firstName ($archetypeName · ${profile.rapportTier.label}): ${profile.trustBuilderHint}",
                    "Use $firstName's $archetypeName strengths during ${phase.displayName}: validate concrete pass/fail rules and log any scope trade-offs in the Meeting Log."
                )
                tips[abs(variantIndex) % tips.size]
            }
        }
    }

    /**
     * Computes a deterministic 15..100 rapport score for [persona] based on the user's
     * conversation history, pinned decisions, and [BAProject.analysisWorkspace] discipline.
     */
    fun computeRapportScore(
        project: BAProject,
        persona: StakeholderPersona,
        archetype: BehavioralArchetype
    ): Int {
        var score = archetype.baseRapport

        val personaChat = project.chatsByPersona[persona.name].orEmpty()
        val userTurnsIn1on1 = personaChat.filter { it.sender == MessageSender.USER }
        val roundtableUserTurns = project.roundtableMessages.filter { it.sender == MessageSender.USER }
        val stakeholderSpokeInRoundtable = project.roundtableMessages.any {
            it.sender == MessageSender.STAKEHOLDER && it.personaKey == persona.name
        }

        userTurnsIn1on1.forEach { msg ->
            score += when (evaluateQuestionQuality(msg.text, project)) {
                QuestionQuality.SHARP_SPECIFIC -> 7
                QuestionQuality.STANDARD -> 4
                QuestionQuality.VAGUE_BROAD -> -4
                QuestionQuality.RISKY_SHORTCUT -> -10
            }
        }

        if (stakeholderSpokeInRoundtable) {
            score += (roundtableUserTurns.size * 3).coerceAtMost(12)
        }

        // Pinning decisions shows disciplined BA follow-through
        val pinnedCount = personaChat.count { it.isDecisionPinned } +
            project.roundtableMessages.count { it.isDecisionPinned && it.personaKey == persona.name }
        if (pinnedCount > 0) {
            score += (pinnedCount * 6).coerceAtMost(14)
        }

        // Workspace diligence: confirming requirements, rating MoSCoW, documenting root cause/risks
        val ws = project.analysisWorkspace
        if (ws.isRequirementsConfirmed) {
            score += 10
        } else {
            val confirmedReqs = ws.requirementStatuses.values.count { it == RequirementReviewStatus.CONFIRMED }
            if (confirmedReqs > 0) score += 4
        }
        if (ws.storyMoscowRatings.isNotEmpty() &&
            (persona == StakeholderPersona.PRODUCT_OWNER || persona == StakeholderPersona.BUSINESS_STAKEHOLDER)
        ) {
            score += 5
        }
        if (ws.riskAndAssumptionNote.trim().length >= 12 &&
            (persona == StakeholderPersona.SOFTWARE_DEVELOPER || persona == StakeholderPersona.QA_TESTER)
        ) {
            score += 5
        }
        // Completing hands-on 6-Phase BA Lifecycle Studio steps earns sustained cross-team trust
        if (ws.completedLifecycleSteps.isNotEmpty()) {
            score += (ws.completedLifecycleSteps.size * 2).coerceAtMost(12)
        }

        return score.coerceIn(15, 100)
    }

    private fun composeTemplateReply(
        project: BAProject,
        profile: StakeholderBehavioralProfile,
        phase: ProjectPhase,
        intent: RequirementGatheringIntent,
        quality: QuestionQuality,
        referencedStory: UserStory?,
        variantIndex: Int
    ): String {
        val story = referencedStory
            ?: project.userStories.firstOrNull { it.priority == StoryPriority.HIGH }
            ?: project.userStories.firstOrNull()
        val secondaryStory = project.userStories.firstOrNull { it.code != story?.code }
            ?: story
        val topMetric = project.keyMetrics.firstOrNull() ?: project.businessGoal
        val secondaryMetric = project.keyMetrics.getOrNull(1) ?: topMetric
        val topConstraint = project.constraints.firstOrNull() ?: "our launch compliance and budget guardrails"
        val secondaryConstraint = project.constraints.getOrNull(1) ?: topConstraint
        val customInsight = project.stakeholderInsights[profile.persona.name]
            ?.takeIf { it.isNotEmpty() }
            ?.let { list -> list[abs(variantIndex) % list.size] }

        // Handle vague/broad prompts with an authentic archetype-specific human coaching nudge
        if (quality == QuestionQuality.VAGUE_BROAD) {
            return buildVaguePromptReaction(
                project = project,
                profile = profile,
                story = story,
                topMetric = topMetric,
                topConstraint = topConstraint,
                variantIndex = variantIndex
            )
        }

        val opening = archetypeOpening(profile.archetype, profile.rapportTier, variantIndex)
        val coreBody = when (intent) {
            RequirementGatheringIntent.FLAGGED_CLARIFICATION -> buildFlaggedClarificationBody(
                project = project,
                profile = profile,
                topMetric = topMetric,
                topConstraint = topConstraint,
                story = story,
                variantIndex = variantIndex
            )
            RequirementGatheringIntent.STORY_DEEP_DIVE -> buildStoryDeepDiveBody(
                project = project,
                profile = profile,
                story = story,
                topMetric = topMetric,
                topConstraint = topConstraint,
                phase = phase,
                variantIndex = variantIndex
            )
            RequirementGatheringIntent.BASELINE_CONFIRMATION -> buildBaselineConfirmationBody(
                project = project,
                profile = profile,
                topMetric = topMetric,
                topConstraint = topConstraint,
                story = story,
                variantIndex = variantIndex
            )
            RequirementGatheringIntent.KPI_AND_VALUE -> buildKpiValueBody(
                project = project,
                profile = profile,
                topMetric = topMetric,
                secondaryMetric = secondaryMetric,
                story = story,
                customInsight = customInsight,
                variantIndex = variantIndex
            )
            RequirementGatheringIntent.SCOPE_AND_PRIORITIZATION -> buildScopePrioritizationBody(
                project = project,
                profile = profile,
                story = story,
                secondaryStory = secondaryStory,
                topMetric = topMetric,
                variantIndex = variantIndex
            )
            RequirementGatheringIntent.FUNNEL_AND_ROOT_CAUSE -> buildFunnelRootCauseBody(
                project = project,
                profile = profile,
                topMetric = topMetric,
                topConstraint = topConstraint,
                story = story,
                variantIndex = variantIndex
            )
            RequirementGatheringIntent.RACI_AND_RTM_GOVERNANCE -> buildRaciRtmBody(
                project = project,
                profile = profile,
                story = story,
                topConstraint = topConstraint,
                variantIndex = variantIndex
            )
            RequirementGatheringIntent.STRATEGY_AND_BUSINESS_CASE -> buildStrategyBusinessCaseBody(
                project = project,
                profile = profile,
                topMetric = topMetric,
                topConstraint = topConstraint,
                variantIndex = variantIndex
            )
            RequirementGatheringIntent.PROCESS_BPMN_DESIGN -> buildProcessBpmnBody(
                project = project,
                profile = profile,
                story = story,
                topConstraint = topConstraint,
                variantIndex = variantIndex
            )
            RequirementGatheringIntent.UAT_AND_SCRUM_EXECUTION -> buildUatScrumBody(
                project = project,
                profile = profile,
                story = story,
                topConstraint = topConstraint,
                variantIndex = variantIndex
            )
            RequirementGatheringIntent.CHANGE_ADKAR_SOP_KPI -> buildChangeAdkarKpiBody(
                project = project,
                profile = profile,
                topMetric = topMetric,
                variantIndex = variantIndex
            )
            RequirementGatheringIntent.CONSTRAINTS_AND_COMPLIANCE -> buildConstraintsRiskBody(
                project = project,
                profile = profile,
                topConstraint = topConstraint,
                secondaryConstraint = secondaryConstraint,
                story = story,
                variantIndex = variantIndex
            )
            RequirementGatheringIntent.TECH_AND_NFR -> buildTechNfrBody(
                project = project,
                profile = profile,
                topConstraint = topConstraint,
                story = story,
                customInsight = customInsight,
                variantIndex = variantIndex
            )
            RequirementGatheringIntent.ACCEPTANCE_AND_EDGE_CASES -> buildAcceptanceEdgeCaseBody(
                project = project,
                profile = profile,
                story = story,
                topConstraint = topConstraint,
                variantIndex = variantIndex
            )
            RequirementGatheringIntent.OPEN_DISCOVERY -> buildOpenDiscoveryBody(
                project = project,
                profile = profile,
                phase = phase,
                topMetric = topMetric,
                topConstraint = topConstraint,
                story = story,
                customInsight = customInsight,
                variantIndex = variantIndex
            )
        }

        val closing = archetypeClosing(
            profile = profile,
            project = project,
            phase = phase,
            story = story,
            topConstraint = topConstraint,
            variantIndex = variantIndex
        )

        return "$opening $coreBody $closing".replace(Regex("\\s+"), " ").trim()
    }

    private fun buildVaguePromptReaction(
        project: BAProject,
        profile: StakeholderBehavioralProfile,
        story: UserStory?,
        topMetric: String,
        topConstraint: String,
        variantIndex: Int
    ): String {
        val storyRef = story?.let { "${it.code} (${it.title})" } ?: "our top user story"
        val templates = when (profile.archetype) {
            BehavioralArchetype.DECISIVE_DRIVER -> listOf(
                "I've got a packed calendar today, so let's sharpen the focus—are we locking down \"$topMetric\" or negotiating around \"$topConstraint\" on ${project.title}?",
                "Give me a sharper target to react to. Pick either our primary KPI (\"$topMetric\") or $storyRef, and I'll give you a straight call."
            )
            BehavioralArchetype.VISIONARY_STRATEGIST -> listOf(
                "That's a wide canvas! Let's anchor on the customer impact first—do you want to unpack why \"$topMetric\" matters to ${project.companyName}, or walk through $storyRef?",
                "Let's zoom in so we don't talk in circles. Tell me which customer moment in ${project.title} you're probing, and I'll share the bigger picture."
            )
            BehavioralArchetype.EMPATHETIC_COLLABORATOR -> listOf(
                "I want to give you genuinely useful detail rather than a generic summary—should we start with the user pain behind $storyRef or review what feels unclear in the brief?",
                "Let's take it one step at a time together. Point me to the specific requirement or user journey on ${project.title} that's giving you pause."
            )
            BehavioralArchetype.PRAGMATIC_NEGOTIATOR -> listOf(
                "Hard to make a scope trade-off from a broad prompt. Give me two options to compare—like Must-Have scope on $storyRef vs. deferring extras to Phase 2—and we'll narrow it down.",
                "Let's keep this actionable: ask me about a specific story priority or sprint capacity boundary on ${project.title}, and I'll help you slice it."
            )
            BehavioralArchetype.ANALYTICAL_SKEPTIC -> listOf(
                "That's pretty broad, and broad requirements usually hide nasty surprises later. Point me to a specific story like $storyRef or a constraint like \"$topConstraint\" so we can examine real facts.",
                "I'd rather not hand-wave an answer. Give me a concrete hypothesis or edge case on ${project.title} and I'll tell you honestly where the gaps are."
            )
            BehavioralArchetype.SYSTEMS_ARCHITECT -> listOf(
                "To give you real technical clarity, let's narrow the boundary. Are you asking about data contracts on $storyRef, or how we engineer around \"$topConstraint\"?",
                "Let's isolate one layer at a time—pick an integration, NFR threshold, or user story on ${project.title} and I'll map the technical constraints for you."
            )
            BehavioralArchetype.DETAIL_GUARDIAN -> listOf(
                "Broad questions leave too much room for ambiguity. Pick one story—like $storyRef—and let's walk through exact inputs, edge cases, and pass/fail expectations.",
                "If we stay high-level we'll miss the testable details. Ask me about a specific acceptance criterion or failure state in ${project.title} and I'll dissect it with you."
            )
            BehavioralArchetype.RISK_AVERSE_AUDITOR -> listOf(
                "Before we skim the surface, let's nail down what could actually derail launch. Ask specifically about \"$topConstraint\" or compliance sign-off on $storyRef so nothing slips through.",
                "Generalities make me nervous on a ${project.domain} release. Let's focus on one concrete risk, constraint, or verification gate at a time."
            )
        }
        return templates[abs(variantIndex) % templates.size]
    }

    private fun archetypeOpening(
        archetype: BehavioralArchetype,
        tier: RapportTier,
        variantIndex: Int
    ): String {
        val list = when (archetype) {
            BehavioralArchetype.DECISIVE_DRIVER -> when (tier) {
                RapportTier.HIGH_TRUST -> listOf(
                    "You're asking the right questions, so I'll give you the straight scoop:",
                    "Love the focus—here's the exact call from my seat:"
                )
                RapportTier.COLLABORATIVE -> listOf(
                    "Let's cut straight to the numbers on this.",
                    "Good, glad you brought this up directly."
                )
                RapportTier.GUARDED -> listOf(
                    "I'll keep this brief because leadership wants crisp answers:",
                    "Let's stay tight on what moves the needle here."
                )
            }
            BehavioralArchetype.VISIONARY_STRATEGIST -> when (tier) {
                RapportTier.HIGH_TRUST -> listOf(
                    "Yes—this is exactly where the real transformation happens.",
                    "I'm glad we're aligned on the bigger picture here."
                )
                RapportTier.COLLABORATIVE -> listOf(
                    "Step back with me for a second and look at the customer outcome:",
                    "Here's how I see this connecting to our broader strategy:"
                )
                RapportTier.GUARDED -> listOf(
                    "Before we dive into tickets, let's make sure we don't lose the vision:",
                    "I want to be sure we're solving the strategic problem, not just symptoms."
                )
            }
            BehavioralArchetype.EMPATHETIC_COLLABORATOR -> when (tier) {
                RapportTier.HIGH_TRUST -> listOf(
                    "Really appreciate how thoughtfully you're bringing everyone together on this.",
                    "Thanks for checking in with this level of care—here's what I'm hearing from users:"
                )
                RapportTier.COLLABORATIVE -> listOf(
                    "That's a really helpful angle to explore together.",
                    "I'm glad you asked—putting ourselves in the user's shoes makes this clearer."
                )
                RapportTier.GUARDED -> listOf(
                    "Thanks for asking; I just want to be sure the frontline pain doesn't get glossed over.",
                    "Let's walk through this carefully so nobody on the team feels blindsided."
                )
            }
            BehavioralArchetype.PRAGMATIC_NEGOTIATOR -> when (tier) {
                RapportTier.HIGH_TRUST -> listOf(
                    "You've been super fair on trade-offs so far, so let's strike a smart deal here:",
                    "Great—since we're both looking at realistic delivery, here's how I'd slice it:"
                )
                RapportTier.COLLABORATIVE -> listOf(
                    "Let's weigh value against effort honestly.",
                    "Here's the practical middle ground I'd recommend:"
                )
                RapportTier.GUARDED -> listOf(
                    "We can't fit everything into Release 1, so let's be realistic:",
                    "Before committing, let's look closely at what we'd have to trade off."
                )
            }
            BehavioralArchetype.ANALYTICAL_SKEPTIC -> when (tier) {
                RapportTier.HIGH_TRUST -> listOf(
                    "Solid, evidence-backed question—you've clearly done your homework.",
                    "That's the exact probing I like to see from a BA."
                )
                RapportTier.COLLABORATIVE -> listOf(
                    "Let's pressure-test that assumption with real facts.",
                    "Fair question—let's look at what the evidence actually supports."
                )
                RapportTier.GUARDED -> listOf(
                    "Hold on—before we assume that works cleanly, let's check the hard realities:",
                    "I'm a bit skeptical until we verify the details here."
                )
            }
            BehavioralArchetype.SYSTEMS_ARCHITECT -> when (tier) {
                RapportTier.HIGH_TRUST -> listOf(
                    "Clean framing—let me map the exact system boundaries for you.",
                    "Appreciate you surfacing this before sprint kickoff; here's the structural picture:"
                )
                RapportTier.COLLABORATIVE -> listOf(
                    "Looking at this end to end across our system components:",
                    "From an architecture standpoint, here are the boundaries that matter:"
                )
                RapportTier.GUARDED -> listOf(
                    "We need to lock the interfaces before anyone assumes this is simple:",
                    "On paper it sounds straightforward, but structurally there's a catch:"
                )
            }
            BehavioralArchetype.DETAIL_GUARDIAN -> when (tier) {
                RapportTier.HIGH_TRUST -> listOf(
                    "Thank you for digging into the specifics—this saves us huge rework later.",
                    "Now we're speaking the same language! Let's pin down the exact behavior:"
                )
                RapportTier.COLLABORATIVE -> listOf(
                    "Let's get super concrete so there's zero ambiguity in the spec.",
                    "Good catch—let's spell out the exact rules rather than leaving room to guess."
                )
                RapportTier.GUARDED -> listOf(
                    "Right now there's still a bit too much wiggle room in how this reads:",
                    "I'm going to be picky here because vague wording always turns into late bugs."
                )
            }
            BehavioralArchetype.RISK_AVERSE_AUDITOR -> when (tier) {
                RapportTier.HIGH_TRUST -> listOf(
                    "I really appreciate how disciplined you've been on governance—here's what to lock next:",
                    "Since you're tracking risks carefully, let me flag the subtle safeguard we need:"
                )
                RapportTier.COLLABORATIVE -> listOf(
                    "Let's walk through the risk exposure carefully before we sign anything off.",
                    "From a compliance and stability perspective, here's my honest read:"
                )
                RapportTier.GUARDED -> listOf(
                    "I have to be candid—I won't sign off until our guardrails are airtight:",
                    "Let's pause and check the failure and compliance exposure first."
                )
            }
        }
        return list[abs(variantIndex) % list.size]
    }

    private fun buildFlaggedClarificationBody(
        project: BAProject,
        profile: StakeholderBehavioralProfile,
        topMetric: String,
        topConstraint: String,
        story: UserStory?,
        variantIndex: Int
    ): String {
        val allItems = BAAnalysisEngine.buildRequirementItems(project)
        val flaggedItems = allItems.filter {
            project.analysisWorkspace.requirementStatuses[it.id] == RequirementReviewStatus.NEEDS_CLARIFICATION
        }
        val bestMatch: RequirementCheckItem? = flaggedItems.firstOrNull { it.recommendedPersona == profile.persona }
            ?: flaggedItems.firstOrNull()

        if (bestMatch != null) {
            val clarifyingAnswer = when (profile.persona) {
                StakeholderPersona.BUSINESS_STAKEHOLDER ->
                    "For the requirement you flagged (${bestMatch.title}), leadership's firm expectation is \"${bestMatch.detail}\". As long as we protect \"$topMetric\" and respect \"$topConstraint\", you can confirm that baseline."
                StakeholderPersona.PRODUCT_OWNER ->
                    "Good call flagging ${bestMatch.title} for clarification. For Release 1, keep the core path focused on \"${bestMatch.detail}\" and park nice-to-have polish in Phase 2 so our MVP stays tight."
                StakeholderPersona.SOFTWARE_DEVELOPER ->
                    "Glad you flagged ${bestMatch.title} before Sprint 1. Technically, \"${bestMatch.detail}\" is feasible if we lock explicit validation rules, error codes, and observe \"$topConstraint\"."
                StakeholderPersona.QA_TESTER ->
                    "Thanks for flagging ${bestMatch.title}. To make \"${bestMatch.detail}\" testable, add clear pass/fail thresholds plus one negative-flow scenario so QA can verify it cleanly."
            }
            return clarifyingAnswer
        }

        val storyCode = story?.code ?: "US-01"
        val fallback = listOf(
            "On ${project.title}, the clearest place to remove ambiguity first is $storyCode and how it balances \"$topMetric\" against \"$topConstraint\".",
            "Looking at our open requirements for ${project.companyName}, confirming the exact boundaries around \"$topConstraint\" will unblock the rest of the team."
        )
        return fallback[abs(variantIndex) % fallback.size]
    }

    private fun buildStoryDeepDiveBody(
        project: BAProject,
        profile: StakeholderBehavioralProfile,
        story: UserStory?,
        topMetric: String,
        topConstraint: String,
        phase: ProjectPhase,
        variantIndex: Int
    ): String {
        if (story == null) {
            return "Once we add our first user story on ${project.title}, we can tie it directly to \"$topMetric\" and \"$topConstraint\"."
        }
        val moscow = project.analysisWorkspace.storyMoscowRatings[story.code]
        val moscowClause = if (moscow != null) {
            " I see you tagged it as ${moscow.label} in your BA analysis, which helps frame the call."
        } else {
            ""
        }
        val firstAc = story.acceptanceCriteria.firstOrNull()
            ?: "a measurable Given/When/Then outcome"

        return when (profile.persona) {
            StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
                "Looking at ${story.code} (${story.title}), my main test is whether it visibly moves \"$topMetric\" without violating \"$topConstraint\".$moscowClause",
                "${story.code} (${story.title}) carries real visibility for ${project.companyName}.$moscowClause Make sure leadership sees how \"$firstAc\" translates into measurable business value."
            )[abs(variantIndex) % 2]

            StakeholderPersona.PRODUCT_OWNER -> listOf(
                "For ${story.code} (${story.title}) at ${story.storyPoints} pts, it earns a Release 1 slot if it solves the core user bottleneck cleanly.$moscowClause Let's verify \"$firstAc\" covers the real happy path without bloated extras.",
                "On ${story.code} (${story.title}), I'd protect the core workflow ($firstAc) and slice any secondary enhancements into a follow-up story if sprint capacity tightens.$moscowClause"
            )[abs(variantIndex) % 2]

            StakeholderPersona.SOFTWARE_DEVELOPER -> listOf(
                "For ${story.code} (${story.title}, ${story.storyPoints} pts), the tricky part isn't the happy path—it's enforcing \"$topConstraint\" and handling upstream timeouts cleanly around \"$firstAc\".$moscowClause",
                "Before we pull ${story.code} (${story.title}) into ${if (phase == ProjectPhase.DISCOVERY) "refinement" else "sprint delivery"}, we should confirm payload schemas, retry behavior, and authorization boundaries for \"$firstAc\"."
            )[abs(variantIndex) % 2]

            StakeholderPersona.QA_TESTER -> listOf(
                "Checking ${story.code} (${story.title}), we have ${story.acceptanceCriteria.size} acceptance criteria starting with \"$firstAc\". To make ${story.code} truly testable, let's add explicit boundary values and an invalid-input or offline failure scenario.",
                "For ${story.code} (${story.title}), \"$firstAc\" is a solid start, but QA still needs deterministic error messages and regression boundaries around \"$topConstraint\"."
            )[abs(variantIndex) % 2]
        }
    }

    private fun buildBaselineConfirmationBody(
        project: BAProject,
        profile: StakeholderBehavioralProfile,
        topMetric: String,
        topConstraint: String,
        story: UserStory?,
        variantIndex: Int
    ): String {
        val progress = BAAnalysisEngine.evaluateProgress(project)
        val confirmedSummary = if (progress.isAlreadyConfirmed) {
            "I saw you already locked the Requirements Baseline (${progress.confirmedCount}/${progress.totalRequirements} confirmed)."
        } else {
            "We currently have ${progress.confirmedCount} of ${progress.totalRequirements} requirements confirmed${if (progress.clarificationCount > 0) " and ${progress.clarificationCount} still flagged for info" else ""}."
        }
        val storyRef = story?.code ?: "US-01"

        return when (profile.persona) {
            StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
                "$confirmedSummary Before I give final business sign-off on ${project.title}, confirm in writing that \"$topMetric\" is our launch yardstick and \"$topConstraint\" is non-negotiable.",
                "$confirmedSummary If our baseline protects \"$topMetric\" and keeps $storyRef aligned with ${project.companyName}'s quarterly target, you have my backing."
            )[abs(variantIndex) % 2]

            StakeholderPersona.PRODUCT_OWNER -> listOf(
                "$confirmedSummary Once every story has a clear MoSCoW rating (${progress.ratedStoriesCount}/${progress.totalStories} rated so far) and $storyRef sits at the top of our MVP, I'm happy to lock the backlog baseline.",
                "$confirmedSummary Let's confirm what's explicitly out of scope for Release 1 so stakeholders don't sneak extras in after kickoff."
            )[abs(variantIndex) % 2]

            StakeholderPersona.SOFTWARE_DEVELOPER -> listOf(
                "$confirmedSummary From Engineering's side, locking the baseline means \"$topConstraint\" and the API assumptions behind $storyRef won't shift mid-sprint.",
                "$confirmedSummary Make sure your risk & assumption notes capture our legacy integration constraints before we freeze scope."
            )[abs(variantIndex) % 2]

            StakeholderPersona.QA_TESTER -> listOf(
                "$confirmedSummary For QA to sign off on the baseline, every Must-Have story like $storyRef needs at least two objective Given/When/Then criteria—no subjective adjectives.",
                "$confirmedSummary Once open clarification flags are resolved and error-state expectations are written down, QA can start drafting test cases immediately."
            )[abs(variantIndex) % 2]
        }
    }

    private fun buildKpiValueBody(
        project: BAProject,
        profile: StakeholderBehavioralProfile,
        topMetric: String,
        secondaryMetric: String,
        story: UserStory?,
        customInsight: String?,
        variantIndex: Int
    ): String {
        val storyRef = story?.let { "${it.code} (${it.title})" } ?: "our core workflow"
        val insightLead = if (!customInsight.isNullOrBlank() && variantIndex % 2 == 1) "$customInsight " else ""

        return when (profile.persona) {
            StakeholderPersona.BUSINESS_STAKEHOLDER ->
                "${insightLead}For ${project.companyName}, success on ${project.title} comes down to \"$topMetric\" first, backed by \"$secondaryMetric\". Everything in $storyRef should visibly move that needle."
            StakeholderPersona.PRODUCT_OWNER ->
                "${insightLead}We translate \"$topMetric\" into user behavior—specifically removing the daily friction inside $storyRef so adoption sticks after launch."
            StakeholderPersona.SOFTWARE_DEVELOPER ->
                "${insightLead}If \"$topMetric\" is the target, we need telemetry hooks built into $storyRef from day one so leadership measures real data instead of guessing."
            StakeholderPersona.QA_TESTER ->
                "${insightLead}To protect \"$topMetric\" in production, we should verify both the happy path and degraded-network behavior on $storyRef before launch."
        }
    }

    private fun buildScopePrioritizationBody(
        project: BAProject,
        profile: StakeholderBehavioralProfile,
        story: UserStory?,
        secondaryStory: UserStory?,
        topMetric: String,
        variantIndex: Int
    ): String {
        val wsRatings = project.analysisWorkspace.storyMoscowRatings
        val mustCount = wsRatings.values.count { it == MoSCoWPriority.MUST_HAVE }
        val wontCount = wsRatings.values.count { it == MoSCoWPriority.WONT_HAVE }
        val moscowNote = if (wsRatings.isNotEmpty()) {
            " Your MoSCoW draft currently has $mustCount Must-Have${if (mustCount == 1) "" else "s"} and $wontCount parked for Phase 2."
        } else {
            " Running a quick MoSCoW pass in the Requirements Workbench will make this trade-off crystal clear."
        }
        val firstRef = story?.let { "${it.code} (${it.title})" } ?: "US-01"
        val secondRef = secondaryStory?.let { "${it.code} (${it.title})" } ?: "lower-priority items"

        return when (profile.persona) {
            StakeholderPersona.BUSINESS_STAKEHOLDER ->
                "Keep MVP laser-focused on whatever drives \"$topMetric\" fastest—$firstRef is essential, while extras can wait for Phase 2 if they threaten launch.$moscowNote"
            StakeholderPersona.PRODUCT_OWNER -> listOf(
                "For MVP slicing on ${project.title}, $firstRef is a clear Must-Have, whereas parts of $secondRef can move to Phase 2 if sprint capacity tightens.$moscowNote",
                "If we try to ship everything at once, quality drops. Let's lock $firstRef as our Release 1 anchor and validate user feedback before expanding.$moscowNote"
            )[abs(variantIndex) % 2]
            StakeholderPersona.SOFTWARE_DEVELOPER ->
                "From an effort standpoint, slicing $firstRef thinly and parking non-critical polish in Phase 2 prevents architectural shortcuts.$moscowNote"
            StakeholderPersona.QA_TESTER ->
                "A tighter MVP around $firstRef gives QA room to test boundary conditions and regressions thoroughly rather than rushing half-baked features.$moscowNote"
        }
    }

    private fun buildConstraintsRiskBody(
        project: BAProject,
        profile: StakeholderBehavioralProfile,
        topConstraint: String,
        secondaryConstraint: String,
        story: UserStory?,
        variantIndex: Int
    ): String {
        val riskNoteExists = project.analysisWorkspace.riskAndAssumptionNote.trim().length >= 12
        val riskAck = if (riskNoteExists) {
            " I saw you already started documenting risks in your analysis workspace—let's refine it further."
        } else {
            ""
        }
        val storyRef = story?.code ?: "US-01"

        return when (profile.persona) {
            StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
                "Our hard guardrail on ${project.title} is \"$topConstraint\", closely followed by \"$secondaryConstraint\".$riskAck We can flex cosmetic features, never compliance or auditability.",
                "If \"$topConstraint\" slips, ${project.companyName} takes real operational risk—so treat it as a hard acceptance gate on $storyRef.$riskAck"
            )[abs(variantIndex) % 2]
            StakeholderPersona.PRODUCT_OWNER ->
                "We have to treat \"$topConstraint\" as a non-negotiable frame around the backlog.$riskAck Anything that clashes with \"$secondaryConstraint\" moves out of MVP immediately."
            StakeholderPersona.SOFTWARE_DEVELOPER -> listOf(
                "The biggest technical risk hiding inside \"$topConstraint\" is how $storyRef handles partial failures and legacy data formats.$riskAck Let's write down the fallback behavior now.",
                "Watch out for \"$secondaryConstraint\"—if we don't capture it as an explicit NFR before coding $storyRef, we'll hit a costly rewrite later.$riskAck"
            )[abs(variantIndex) % 2]
            StakeholderPersona.QA_TESTER ->
                "Every constraint like \"$topConstraint\" needs a corresponding negative test case on $storyRef so we prove compliance rather than assuming it.$riskAck"
        }
    }

    private fun buildTechNfrBody(
        project: BAProject,
        profile: StakeholderBehavioralProfile,
        topConstraint: String,
        story: UserStory?,
        customInsight: String?,
        variantIndex: Int
    ): String {
        val storyRef = story?.let { "${it.code} (${it.title})" } ?: "our primary story"
        val insightLead = if (!customInsight.isNullOrBlank() && variantIndex % 2 == 1) "$customInsight " else ""

        return when (profile.persona) {
            StakeholderPersona.SOFTWARE_DEVELOPER -> listOf(
                "${insightLead}For $storyRef, we need explicit NFR targets—response-time budget, role-based access control, idempotent retries, and how we enforce \"$topConstraint\" at the API boundary.",
                "${insightLead}Before Sprint 1 kicks off on ${project.title}, let's confirm upstream API contracts, error payloads, and migration rules so $storyRef doesn't stall mid-build."
            )[abs(variantIndex) % 2]
            StakeholderPersona.QA_TESTER ->
                "${insightLead}Translate NFRs on $storyRef into testable numbers—exact latency limits, offline retry behavior, and permission denials tied to \"$topConstraint\"."
            StakeholderPersona.PRODUCT_OWNER ->
                "${insightLead}I'll back Engineering on NFRs for $storyRef as long as we keep them tied to user-visible reliability and \"$topConstraint\"."
            StakeholderPersona.BUSINESS_STAKEHOLDER ->
                "${insightLead}I don't need code-level jargon, just assurance that reliability, security, and \"$topConstraint\" protect ${project.companyName}'s customers at peak load."
        }
    }

    private fun buildAcceptanceEdgeCaseBody(
        project: BAProject,
        profile: StakeholderBehavioralProfile,
        story: UserStory?,
        topConstraint: String,
        variantIndex: Int
    ): String {
        val storyRef = story?.let { "${it.code} (${it.title})" } ?: "US-01"
        val acCount = story?.acceptanceCriteria?.size ?: 0

        return when (profile.persona) {
            StakeholderPersona.QA_TESTER -> listOf(
                "On $storyRef (currently $acCount acceptance criteria), we need crisp Given/When/Then rules covering empty inputs, expired sessions, concurrent updates, and \"$topConstraint\".",
                "Don't stop at happy-path criteria for $storyRef—spell out the exact validation message, state rollback, and regression check QA should verify."
            )[abs(variantIndex) % 2]
            StakeholderPersona.SOFTWARE_DEVELOPER ->
                "Clear edge-case criteria on $storyRef save us guesswork in code—especially what happens when an upstream call times out or violates \"$topConstraint\"."
            StakeholderPersona.PRODUCT_OWNER ->
                "Let's keep acceptance criteria on $storyRef laser-focused on user outcomes plus the top two failure states so the story stays clean and deliverable."
            StakeholderPersona.BUSINESS_STAKEHOLDER ->
                "From a business UAT standpoint, acceptance criteria on $storyRef must prove that \"$topConstraint\" holds even when users make mistakes."
        }
    }

    private fun buildOpenDiscoveryBody(
        project: BAProject,
        profile: StakeholderBehavioralProfile,
        phase: ProjectPhase,
        topMetric: String,
        topConstraint: String,
        story: UserStory?,
        customInsight: String?,
        variantIndex: Int
    ): String {
        val storyRef = story?.let { "${it.code} (${it.title})" } ?: "our top backlog item"
        val problemNoted = project.analysisWorkspace.problemStatementNote.trim().length >= 12
        val problemBridge = if (problemNoted) " Building on the root-cause note you captured," else ""

        val variants = when (profile.persona) {
            StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
                "$problemBridge ${project.companyName} is sponsoring ${project.title} specifically to hit \"$topMetric\". If we lose sight of that metric or \"$topConstraint\", the release won't pass executive review.",
                customInsight ?: "Our biggest operational pain today sits right behind $storyRef—solving it cleanly while respecting \"$topConstraint\" is how we win stakeholder confidence.",
                "In ${phase.displayName}, what matters most to me is seeing clear alignment between ${project.businessGoal} and what actually makes the Release 1 cut."
            )
            StakeholderPersona.PRODUCT_OWNER -> listOf(
                "$problemBridge users on ${project.title} feel the sharpest friction in $storyRef. Let's make sure Release 1 solves that end-to-end before adding secondary features.",
                customInsight ?: "My priority right now is separating true MVP Must-Haves from Phase 2 wishes so our team protects velocity while delivering \"$topMetric\".",
                "During ${phase.displayName}, let's check every story's acceptance criteria together so engineering and QA share one unambiguous picture of user value."
            )
            StakeholderPersona.SOFTWARE_DEVELOPER -> listOf(
                "$problemBridge implementing ${project.title} cleanly hinges on locking down \"$topConstraint\" and the integration boundaries behind $storyRef before Sprint 1.",
                customInsight ?: "Most mid-sprint surprises come from hidden edge cases in $storyRef—nailing API contracts, validation rules, and performance NFRs now will save days.",
                "In ${phase.displayName}, I'd love to walk through our highest-point story and verify there are no unstated legacy dependencies."
            )
            StakeholderPersona.QA_TESTER -> listOf(
                "$problemBridge before $storyRef hits development, let's tighten any vague acceptance criteria into objective Given/When/Then scenarios tied to \"$topConstraint\".",
                customInsight ?: "On a ${project.domain} project like ${project.title}, negative flows, permission boundaries, and regression checks deserve attention right now in ${phase.displayName}.",
                "If we define test data prerequisites and failure states early on $storyRef, QA verification will be smooth instead of a last-minute scramble."
            )
        }
        return variants[abs(variantIndex) % variants.size].trim()
    }

    private fun archetypeClosing(
        profile: StakeholderBehavioralProfile,
        project: BAProject,
        phase: ProjectPhase,
        story: UserStory?,
        topConstraint: String,
        variantIndex: Int
    ): String {
        val storyCode = story?.code ?: "US-01"
        return when (profile.rapportTier) {
            RapportTier.HIGH_TRUST -> when (profile.archetype) {
                BehavioralArchetype.DECISIVE_DRIVER ->
                    "Between us, if you pin this call in the Meeting Log today, I'll clear the executive sign-off fast."
                BehavioralArchetype.VISIONARY_STRATEGIST ->
                    "Honestly, if we nail this foundation on $storyCode, leadership will green-light Phase 2 right away."
                BehavioralArchetype.EMPATHETIC_COLLABORATOR ->
                    "You've built real trust with the team—feel free to loop everyone into the Roundtable whenever you want joint alignment."
                BehavioralArchetype.PRAGMATIC_NEGOTIATOR ->
                    "Since we're on the same wavelength, send me your MoSCoW draft and I'll back your Phase 2 deferrals."
                BehavioralArchetype.ANALYTICAL_SKEPTIC ->
                    "Candidly, the one hidden trap to watch on ${project.title} is silent edge-case failures around \"$topConstraint\"—glad you're catching it early."
                BehavioralArchetype.SYSTEMS_ARCHITECT ->
                    "Off the record, getting \"$topConstraint\" locked into $storyCode's spec right now probably just saved us a full sprint of rework."
                BehavioralArchetype.DETAIL_GUARDIAN ->
                    "You're asking the exact right details—once we capture this in $storyCode's acceptance criteria, QA sign-off will be a breeze."
                BehavioralArchetype.RISK_AVERSE_AUDITOR ->
                    "Because you're documenting these guardrails upfront, I feel much more confident backing our ${phase.displayName} baseline."
            }
            RapportTier.GUARDED -> when (profile.archetype) {
                BehavioralArchetype.DECISIVE_DRIVER ->
                    "Bring me concrete numbers on your next pass so we can decide quickly."
                BehavioralArchetype.ANALYTICAL_SKEPTIC ->
                    "Show me the specific edge cases and metrics in the spec before I commit."
                BehavioralArchetype.RISK_AVERSE_AUDITOR ->
                    "Document that risk explicitly in your analysis notes before asking for my sign-off."
                BehavioralArchetype.DETAIL_GUARDIAN ->
                    "Write that down as a testable Given/When/Then rule so nothing stays open to interpretation."
                else ->
                    "Let's confirm the specifics on $storyCode before we lock this in."
            }
            RapportTier.COLLABORATIVE -> {
                val prompts = listOf(
                    "Want to drill into $storyCode next, or confirm how this affects our baseline?",
                    "Should we pin this requirement decision in the Meeting Log so the whole team stays aligned?",
                    "How does that line up with what you're hearing from the rest of the project team?"
                )
                prompts[abs(variantIndex) % prompts.size]
            }
        }
    }

    private fun resolveMood(
        profile: StakeholderBehavioralProfile,
        quality: QuestionQuality,
        intent: RequirementGatheringIntent,
        replyText: String
    ): StakeholderMood = when {
        quality == QuestionQuality.RISKY_SHORTCUT -> StakeholderMood.CONCERNED
        quality == QuestionQuality.VAGUE_BROAD -> when (profile.archetype) {
            BehavioralArchetype.DECISIVE_DRIVER,
            BehavioralArchetype.ANALYTICAL_SKEPTIC,
            BehavioralArchetype.DETAIL_GUARDIAN -> StakeholderMood.DIRECT
            BehavioralArchetype.RISK_AVERSE_AUDITOR -> StakeholderMood.CONCERNED
            else -> StakeholderMood.CANDID
        }
        profile.rapportTier == RapportTier.HIGH_TRUST -> when (profile.archetype) {
            BehavioralArchetype.VISIONARY_STRATEGIST -> StakeholderMood.ENTHUSIASTIC
            BehavioralArchetype.EMPATHETIC_COLLABORATOR -> StakeholderMood.WARM
            BehavioralArchetype.ANALYTICAL_SKEPTIC,
            BehavioralArchetype.RISK_AVERSE_AUDITOR -> StakeholderMood.CANDID
            else -> StakeholderMood.WARM
        }
        intent == RequirementGatheringIntent.CONSTRAINTS_AND_COMPLIANCE -> StakeholderMood.CONCERNED
        else -> HumanSpeechProsody.inferMoodFromText(replyText, profile.persona)
    }

    private fun buildProjectPrimaryFocus(project: BAProject, persona: StakeholderPersona): String {
        val topMetric = project.keyMetrics.firstOrNull() ?: project.businessGoal
        val topConstraint = project.constraints.firstOrNull() ?: "launch guardrails"
        val topStory = project.userStories.firstOrNull()?.code ?: "US-01"
        return when (persona) {
            StakeholderPersona.BUSINESS_STAKEHOLDER -> "Delivering \"$topMetric\""
            StakeholderPersona.PRODUCT_OWNER -> "Slicing MVP value starting with $topStory"
            StakeholderPersona.SOFTWARE_DEVELOPER -> "Engineering safely around \"$topConstraint\""
            StakeholderPersona.QA_TESTER -> "Testable criteria & edge cases on $topStory"
        }
    }

    private fun buildFunnelRootCauseBody(
        project: BAProject,
        profile: StakeholderBehavioralProfile,
        topMetric: String,
        topConstraint: String,
        story: UserStory?,
        variantIndex: Int
    ): String {
        val storyRef = story?.code ?: "US-01"
        return when (profile.persona) {
            StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
                "I'll unlock analytics, operational logs, support tickets, and Finance data for ${project.title} at ${project.companyName}. Keep verified funnel facts clearly separated from root-cause hypotheses and financial assumptions so leadership can trust your recommendation.",
                "Glad you're investigating the ${project.domain} funnel before pitching a vendor switch. Once you confirm where users drop off and validate impact against \"$topMetric\", bring me the evidence."
            )[abs(variantIndex) % 2]
            StakeholderPersona.PRODUCT_OWNER ->
                "Segment that funnel drop-off by device, peak hours, and error category before touching the backlog. Knowing exactly where users stall around $storyRef tells us whether we're fixing a UX leak or a backend bottleneck."
            StakeholderPersona.SOFTWARE_DEVELOPER -> listOf(
                "Smart check—5 Whys gives us a hypothesis, not proof. Let's inspect gateway/API logs by traffic load: a code bug fails steadily at any hour, whereas a synchronous timeout overload spikes sharply during peak periods.",
                "Watch out for regression or error counts that lump timeouts, card declines, and network drops together—each needs a different fix around \"$topConstraint\"."
            )[abs(variantIndex) % 2]
            StakeholderPersona.QA_TESTER ->
                "When you inspect analytics and support tickets for $storyRef, verify event tracking consistency first and separate customer input errors from upstream gateway timeouts so we don't chase false signals."
        }
    }

    private fun buildRaciRtmBody(
        project: BAProject,
        profile: StakeholderBehavioralProfile,
        story: UserStory?,
        topConstraint: String,
        variantIndex: Int
    ): String {
        val storyRef = story?.code ?: "US-01"
        return when (profile.persona) {
            StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
                "In our RACI for ${project.title}, keep strictly ONE Accountable owner per activity: I'm Accountable for business problem & final business acceptance, while you as BA are Responsible for analysis and supporting acceptance—never signing off for the business.",
                "Put Legal/Compliance and Finance in 'Keep Satisfied' (High Power) on your Power-Interest Grid so \"$topConstraint\" never blindsides us before launch."
            )[abs(variantIndex) % 2]
            StakeholderPersona.PRODUCT_OWNER ->
                "I'm Accountable/Responsible for ordering the Product Backlog, and I love a clean bidirectional RTM: every Must-Have like $storyRef must trace back to a real Business Need AND forward to a concrete Test Case—no orphan features!"
            StakeholderPersona.SOFTWARE_DEVELOPER ->
                "On RACI, Engineering is Accountable for technical design while you facilitate and capture business rules. Also lock explicit Out-of-Scope boundaries and dependencies in your RAID log so nobody slips unvetted extras into Sprint 1."
            StakeholderPersona.QA_TESTER ->
                "An RTM is QA's best friend on ${project.title}: linking each FR and measurable NFR (like \"$topConstraint\") directly to test cases guarantees zero untested requirements before UAT."
        }
    }

    private fun buildStrategyBusinessCaseBody(
        project: BAProject,
        profile: StakeholderBehavioralProfile,
        topMetric: String,
        topConstraint: String,
        variantIndex: Int
    ): String {
        return when (profile.persona) {
            StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
                "For our Steering Committee Business Case on ${project.title}, always compare 'Option 0: Do Nothing' against staged modernisation. And watch the ROI math: recovered revenue is NOT net profit—validate margin, full ongoing costs, and ramp-up with Finance!",
                "Include PESTEL (especially Legal/privacy under \"$topConstraint\"), SWOT, and Force Field assumptions so the Board sees why acting now protects \"$topMetric\"."
            )[abs(variantIndex) % 2]
            StakeholderPersona.PRODUCT_OWNER ->
                "In Force Field Analysis, a positive net score is directional, not automatic approval—let's use it to shrink restraining forces like delivery scope and user disruption via a staged MVP rollout."
            StakeholderPersona.SOFTWARE_DEVELOPER ->
                "Make sure the Business Case doesn't treat a 2-week sprint cost as total project cost! Factor in observability, QA automation, security review around \"$topConstraint\", and ongoing run costs so our ROI stays credible."
            StakeholderPersona.QA_TESTER ->
                "Add operational & quality risks plus a clear rollback plan into the Steering Committee pack—executives back Go/No-Go faster when they see how defects and downtime are controlled."
        }
    }

    private fun buildProcessBpmnBody(
        project: BAProject,
        profile: StakeholderBehavioralProfile,
        story: UserStory?,
        topConstraint: String,
        variantIndex: Int
    ): String {
        val storyRef = story?.code ?: "US-01"
        return when (profile.persona) {
            StakeholderPersona.SOFTWARE_DEVELOPER -> listOf(
                "Let's map As-Is first so everyone sees the synchronous wait bottleneck, then design To-Be with fast receipt acknowledgement, unique transaction references, durable async processing, idempotency keys, and dead-letter reconciliation.",
                "Crucial To-Be safeguard for $storyRef: never blindly retry every failure! Define retryable transient errors, max attempts, backoff, stopping rules, and how delayed callbacks update status under \"$topConstraint\"."
            )[abs(variantIndex) % 2]
            StakeholderPersona.BUSINESS_STAKEHOLDER ->
                "I appreciate a BPMN model I can actually read—not just a tech diagram! Show me how Business, Support, and customers experience Pending, Successful, and Failed states before we sign off."
            StakeholderPersona.PRODUCT_OWNER ->
                "Walking both Engineering AND Business through the As-Is and To-Be BPMN keeps $storyRef aligned—especially separating payment status from booking status so customers are never told to pay twice."
            StakeholderPersona.QA_TESTER ->
                "Map every gateway and exception path in the To-Be BPMN—timeouts, invalid inputs, duplicate clicks, and delayed provider callbacks—so QA can turn every branch into a deterministic test case."
        }
    }

    private fun buildUatScrumBody(
        project: BAProject,
        profile: StakeholderBehavioralProfile,
        story: UserStory?,
        topConstraint: String,
        variantIndex: Int
    ): String {
        val storyRef = story?.code ?: "US-01"
        return when (profile.persona) {
            StakeholderPersona.QA_TESTER -> listOf(
                "Remember the golden line: QA verifies software quality, while UAT supports business acceptance. If a UAT scenario on $storyRef shows a generic error instead of the agreed message, log a defect tied straight to the Given/When/Then AC and retest before sign-off!",
                "Check all 3 Given/When/Then paths on $storyRef: valid request, invalid input, and still-processing state—plus duplicate prevention under \"$topConstraint\"."
            )[abs(variantIndex) % 2]
            StakeholderPersona.PRODUCT_OWNER ->
                "Keep stories crisp with the 4 Cs (Card, Conversation, Confirmation, Context) and relative Story Points (effort/complexity/uncertainty, not hours). In Sprint Review we inspect working increments; in Retro we improve how we work!"
            StakeholderPersona.SOFTWARE_DEVELOPER ->
                "Keep Daily Scrum tight (under 15 minutes, never a status interrogation!). When blockers like a down test sandbox or retry-cap rule pop up on $storyRef, clarify the business rule with me offline and pair with the Scrum Master to clear impediments."
            StakeholderPersona.BUSINESS_STAKEHOLDER ->
                "For UAT and Release Readiness on ${project.title}, confirm every business scenario passes, monitoring alerts are live, and we have a clear rollback trigger before I sign off Go-Live."
        }
    }

    private fun buildChangeAdkarKpiBody(
        project: BAProject,
        profile: StakeholderBehavioralProfile,
        topMetric: String,
        variantIndex: Int
    ): String {
        return when (profile.persona) {
            StakeholderPersona.BUSINESS_STAKEHOLDER -> listOf(
                "Shipping code isn't enough—a deployed system is not automatically a successful change! Walk Customer Support, Finance, and Ops through ADKAR (Awareness, Desire, Knowledge, Ability, Reinforcement) and replace old SOPs before Go-Live.",
                "For Post-Launch KPIs on \"$topMetric\", use consistent definitions across comparable periods, check seasonality/campaigns, assign a formal Benefits Owner, and track beyond Week 1 before declaring permanent victory."
            )[abs(variantIndex) % 2]
            StakeholderPersona.PRODUCT_OWNER ->
                "Let's run a structured 14-day Hypercare window after launch: triage urgent usability bugs immediately, and capture real user feedback plus deferred Should/Could ideas for our Phase 2 backlog!"
            StakeholderPersona.SOFTWARE_DEVELOPER ->
                "From IT Ops & Dev's side, Change Management means updating runbooks, queue/API alert dashboards, and reconciliation escalation procedures so Support knows exactly how to trace Pending, Successful, and Failed IDs."
            StakeholderPersona.QA_TESTER ->
                "Use our staging environment during the ADKAR 'Ability' phase so Support staff practice the new Pending/Successful/Failed SOP hands-on—and include UAT outcomes plus known limitations in the Closure Report."
        }
    }

    private fun buildCurrentStance(
        project: BAProject,
        persona: StakeholderPersona,
        archetype: BehavioralArchetype,
        tier: RapportTier,
        phase: ProjectPhase
    ): String {
        val flaggedForPersona = BAAnalysisEngine.buildRequirementItems(project).count { item ->
            item.recommendedPersona == persona &&
                project.analysisWorkspace.requirementStatuses[item.id] == RequirementReviewStatus.NEEDS_CLARIFICATION
        }
        if (flaggedForPersona > 0) {
            return "Ready to clarify $flaggedForPersona flagged requirement${if (flaggedForPersona == 1) "" else "s"}"
        }
        val lifecycleSnapshot = BALifecycleEngine.evaluateLifecycleProgress(project)
        val nextStep = lifecycleSnapshot.nextStep
        if (nextStep != null && nextStep.recommendedPersona == persona && !lifecycleSnapshot.isAllPhasesComplete) {
            return "Coaching you on Step ${nextStep.stepCode}: ${nextStep.title}"
        }
        return when (phase) {
            ProjectPhase.DISCOVERY -> when (tier) {
                RapportTier.HIGH_TRUST -> "Sharing candid requirements & insider risks"
                RapportTier.COLLABORATIVE -> "Open to exploring ${archetype.decisionDriver.lowercase(Locale.getDefault()).substringBefore(",")}"
                RapportTier.GUARDED -> "Testing your BA rigor before sharing full details"
            }
            ProjectPhase.REFINEMENT -> "Tightening acceptance criteria & locking baseline"
            ProjectPhase.DELIVERY -> "Guarding sprint focus & unblocking active work"
            ProjectPhase.QA_VERIFICATION -> "Verifying Definition of Done & regression safety"
            ProjectPhase.RELEASE_RETROSPECTIVE -> "Reviewing launch outcomes & Phase 2 priorities"
        }
    }

    private fun stableHash(input: String): Int {
        var h = 2166136261L.toInt()
        for (ch in input) {
            h = (h xor ch.code) * 16777619
        }
        return h
    }
}
