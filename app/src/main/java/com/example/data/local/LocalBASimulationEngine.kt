package com.example.data.local

import com.example.data.model.BAGovernanceValidator
import com.example.data.model.BAProject
import com.example.data.model.ChatMessage
import com.example.data.model.KanbanColumn
import com.example.data.model.MessageSender
import com.example.data.model.QuizQuestion
import com.example.data.model.StakeholderPersona
import com.example.data.model.StoryPriority
import com.example.data.model.UserStory
import java.util.Locale
import java.util.UUID

/**
 * Fully on-device Business Analysis simulation engine.
 * Handles all multi-persona stakeholder interviews, Senior BA Mentor coaching,
 * and dynamic project-grounded quizzes locally with zero Gemini API calls or rate limits.
 */
object LocalBASimulationEngine {

    private enum class QuestionIntent {
        KPI_ROI_BUDGET,
        DEADLINE_COMPLIANCE_RISK,
        MVP_SCOPE_PRIORITY,
        CUSTOMER_PAIN_USER,
        TECHNICAL_ARCH_NFR,
        QA_AC_EDGE_CASES,
        KANBAN_STATUS_NEXT,
        DECISION_SIGNOFF,
        GREETING_OPENING,
        GENERAL_PROBE
    }

    fun generateStakeholderReply(
        project: BAProject,
        persona: StakeholderPersona,
        history: List<ChatMessage>,
        userMessage: String,
        mentorModeEnabled: Boolean
    ): Pair<String, String?> {
        val normalized = userMessage.trim().lowercase(Locale.getDefault())
        val previousReplies = history
            .filter { it.sender == MessageSender.STAKEHOLDER }
            .map { it.text }
        val turnIndex = previousReplies.size

        val referencedStory = findReferencedStory(project.userStories, normalized)
        val intent = detectIntent(normalized)

        val candidates = buildPersonaResponses(
            project = project,
            persona = persona,
            intent = intent,
            referencedStory = referencedStory,
            turnIndex = turnIndex
        )

        // Pick the first candidate not already said verbatim in this stakeholder's thread
        val reply = candidates.firstOrNull { candidate ->
            previousReplies.none { prev -> prev.equals(candidate, ignoreCase = true) }
        } ?: candidates[turnIndex % candidates.size]

        val mentorTip = if (mentorModeEnabled) {
            buildMentorCoachingTip(
                project = project,
                persona = persona,
                intent = intent,
                referencedStory = referencedStory,
                turnIndex = turnIndex
            )
        } else {
            null
        }

        return reply to mentorTip
    }

    fun generateProjectQuiz(
        project: BAProject,
        previousAttemptsForProject: Int = 0
    ): List<QuizQuestion> {
        // First run uses Gemini's bundled project quiz if available (zero extra API calls)
        if (previousAttemptsForProject == 0 && project.bundledQuiz.size >= 5) {
            return project.bundledQuiz.take(5).map { q ->
                shuffleQuestionOptions(q, seed = project.id.hashCode() + q.question.hashCode())
            }
        }

        val pool = buildDynamicQuizPool(project)
        val rotationOffset = (previousAttemptsForProject * 3) % pool.size
        val rotated = pool.drop(rotationOffset) + pool.take(rotationOffset)
        return rotated.take(5).mapIndexed { index, q ->
            shuffleQuestionOptions(q, seed = project.id.hashCode() + previousAttemptsForProject * 31 + index * 17)
        }
    }

    private fun findReferencedStory(stories: List<UserStory>, normalizedMsg: String): UserStory? {
        // Direct story code reference (e.g. "us-01", "us 02", "us03")
        stories.firstOrNull { story ->
            val code = story.code.lowercase(Locale.getDefault())
            val compactCode = code.replace("-", "")
            val spacedCode = code.replace("-", " ")
            normalizedMsg.contains(code) || normalizedMsg.contains(compactCode) || normalizedMsg.contains(spacedCode)
        }?.let { return it }

        // Keyword overlap with story title
        val msgTokens = normalizedMsg
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 4 }
            .toSet()
        if (msgTokens.isEmpty()) return null

        return stories
            .map { story ->
                val titleTokens = story.title.lowercase(Locale.getDefault())
                    .split(Regex("[^a-z0-9]+"))
                    .filter { it.length >= 4 }
                    .toSet()
                story to titleTokens.intersect(msgTokens).size
            }
            .filter { it.second >= 2 }
            .maxByOrNull { it.second }
            ?.first
    }

    private fun detectIntent(msg: String): QuestionIntent = when {
        containsAny(msg, "sign off", "sign-off", "approve", "approval", "confirm", "decision", "agree", "commit") ->
            QuestionIntent.DECISION_SIGNOFF
        containsAny(msg, "kpi", "metric", "roi", "revenue", "budget", "cost", "profit", "measure", "goal", "target", "value", "justification") ->
            QuestionIntent.KPI_ROI_BUDGET
        containsAny(msg, "deadline", "timeline", "date", "launch", "compliance", "regulat", "legal", "audit", "gdpr", "pci", "hipaa", "constraint", "limit", "risk") ->
            QuestionIntent.DEADLINE_COMPLIANCE_RISK
        containsAny(msg, "mvp", "scope", "priorit", "moscow", "phase 2", "must-have", "must have", "slice", "backlog", "roadmap", "cut", "defer", "first", "order") ->
            QuestionIntent.MVP_SCOPE_PRIORITY
        containsAny(msg, "acceptance", "criteria", "given", "when", "then", "test", "qa", "edge case", "edge-case", "failure", "offline", "negative", "regression", "vague", "bug", "verify") ->
            QuestionIntent.QA_AC_EDGE_CASES
        containsAny(msg, "api", "architect", "legacy", "database", "integrat", "latency", "performance", "scale", "security", "nfr", "dependenc", "technical", "backend", "uptime", "sync", "feasib", "effort", "estimate") ->
            QuestionIntent.TECHNICAL_ARCH_NFR
        containsAny(msg, "customer", "user", "pain", "segment", "onboarding", "friction", "adoption", "churn", "workflow", "experience", "journey") ->
            QuestionIntent.CUSTOMER_PAIN_USER
        containsAny(msg, "kanban", "status", "progress", "sprint", "board", "column", "stage", "gate", "ready", "done") ->
            QuestionIntent.KANBAN_STATUS_NEXT
        containsAny(msg, "hello", "hi ", "hey", "good morning", "good afternoon", "kickoff", "overview", "introduce") || msg == "hi" || msg == "hey" ->
            QuestionIntent.GREETING_OPENING
        else -> QuestionIntent.GENERAL_PROBE
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean =
        keywords.any { text.contains(it) }

    private fun buildPersonaResponses(
        project: BAProject,
        persona: StakeholderPersona,
        intent: QuestionIntent,
        referencedStory: UserStory?,
        turnIndex: Int
    ): List<String> {
        val insights = project.stakeholderInsights[persona.name].orEmpty()
        val topMetric = project.keyMetrics.firstOrNull() ?: "measurable operational ROI"
        val secondaryMetric = project.keyMetrics.getOrNull(1) ?: topMetric
        val topConstraint = project.constraints.firstOrNull() ?: "fixed release timeline and budget"
        val secondaryConstraint = project.constraints.getOrNull(1) ?: topConstraint
        val highStories = project.userStories.filter { it.priority == StoryPriority.HIGH }
        val primaryStory = referencedStory ?: highStories.firstOrNull() ?: project.userStories.firstOrNull()
        val largestStory = project.userStories.maxByOrNull { it.storyPoints } ?: primaryStory
        val lowPriorityStory = project.userStories.firstOrNull { it.priority == StoryPriority.LOW }
            ?: project.userStories.lastOrNull()
        val thinAcStory = project.userStories.firstOrNull {
            it.acceptanceCriteria.size < BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA
        } ?: primaryStory
        val totalPoints = project.userStories.sumOf { it.storyPoints }

        // If the user explicitly asked about a specific User Story, lead with story-grounded feedback
        val storyFocusedReply = referencedStory?.let { story ->
            when (persona) {
                StakeholderPersona.BUSINESS_STAKEHOLDER ->
                    "For ${story.code} (${story.title}), my executive sponsorship depends on seeing it directly move \"$topMetric\". Right now it's marked ${story.priority.label} priority in ${story.column.label}—make sure we don't let scope drift violate \"$topConstraint\"."
                StakeholderPersona.PRODUCT_OWNER ->
                    "${story.code} (${story.title}) is sized at ${story.storyPoints} story points in ${story.column.label}. Since it targets \"${story.description}\", let's keep its ${story.priority.label}-priority slice tightly scoped and verify every acceptance criterion delivers direct user value."
                StakeholderPersona.SOFTWARE_DEVELOPER ->
                    "Looking at ${story.code} (${story.title}, ${story.storyPoints} pts), the main engineering watch-out is respecting \"$topConstraint\". Before we pull it forward, let's lock down the exact data contract, error handling, and latency target across its ${story.acceptanceCriteria.size} acceptance criteria."
                StakeholderPersona.QA_TESTER ->
                    "I just reviewed ${story.code} (${story.title}). It currently has ${story.acceptanceCriteria.size} acceptance criteria—${
                        if (story.acceptanceCriteria.size < BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA) {
                            "that's below our minimum of ${BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA} testable Given/When/Then scenarios, so QA can't sign off yet."
                        } else {
                            "the happy path looks solid, but I still need explicit negative and boundary test cases for timeouts, invalid inputs, and rollback behavior."
                        }
                    }"
            }
        }

        val personaReplies = when (persona) {
            StakeholderPersona.BUSINESS_STAKEHOLDER -> buildElenaReplies(
                project, intent, topMetric, secondaryMetric, topConstraint, secondaryConstraint, primaryStory, insights, turnIndex
            )
            StakeholderPersona.PRODUCT_OWNER -> buildMarcusReplies(
                project, intent, topMetric, topConstraint, highStories, primaryStory, lowPriorityStory, totalPoints, insights, turnIndex
            )
            StakeholderPersona.SOFTWARE_DEVELOPER -> buildPriyaReplies(
                project, intent, topConstraint, secondaryConstraint, largestStory, primaryStory, insights, turnIndex
            )
            StakeholderPersona.QA_TESTER -> buildDevonReplies(
                project, intent, topConstraint, thinAcStory, primaryStory, insights, turnIndex
            )
        }

        return listOfNotNull(storyFocusedReply) + personaReplies
    }

    private fun buildElenaReplies(
        project: BAProject,
        intent: QuestionIntent,
        topMetric: String,
        secondaryMetric: String,
        topConstraint: String,
        secondaryConstraint: String,
        primaryStory: UserStory?,
        insights: List<String>,
        turnIndex: Int
    ): List<String> {
        val customInsight = insights.getOrNull(turnIndex % insights.size.coerceAtLeast(1))
        val byIntent = when (intent) {
            QuestionIntent.KPI_ROI_BUDGET -> listOf(
                "At ${project.companyName}, our #1 go/no-go KPI for ${project.title} is \"$topMetric\". If this first release cannot move that needle alongside \"$secondaryMetric\", the board won't fund phase 2.",
                "Our core business objective is clear: ${project.businessGoal} I need every high-priority story mapped back to \"$topMetric\" so we can defend the budget in executive review."
            )
            QuestionIntent.DEADLINE_COMPLIANCE_RISK -> listOf(
                "Our non-negotiable guardrail is \"$topConstraint\". We also cannot compromise on \"$secondaryConstraint\"—missing either creates immediate compliance and executive escalation risk for ${project.companyName}.",
                "Timeline discipline matters more than bells and whistles. If any feature threatens \"$topConstraint\", I want it explicitly flagged and moved to Phase 2 rather than slipping launch."
            )
            QuestionIntent.CUSTOMER_PAIN_USER -> listOf(
                "Our ${project.domain} customers and internal ops teams are losing hours every week to manual workarounds. ${project.summary} Fixing ${primaryStory?.code ?: "our top workflow"} first gives the fastest relief.",
                "The biggest friction point is inconsistent handoffs that directly hurt \"$topMetric\". Ask Marcus how we slice that into a day-one MVP win without bloating scope."
            )
            QuestionIntent.MVP_SCOPE_PRIORITY -> listOf(
                "From the business side, anything tied directly to \"${project.businessGoal}\" is MVP must-have. Nice-to-have reporting or secondary customization can wait until after we prove \"$topMetric\".",
                "Let's protect the launch date by locking MVP around ${primaryStory?.let { "${it.code} (${it.title})" } ?: "core revenue-critical flows"} and documenting any deferred requests in our Meeting Log."
            )
            QuestionIntent.DECISION_SIGNOFF -> listOf(
                "You have my business sign-off on the MVP direction as long as \"$topMetric\" is tracked from day one and \"$topConstraint\" stays intact. Please pin this agreement in the Meeting Log so engineering and QA have a clear baseline.",
                "Confirmed from Operations: prioritize ${primaryStory?.code ?: "high-impact items"} to achieve \"${project.businessGoal}\". Log this decision so there's zero ambiguity later in the sprint."
            )
            QuestionIntent.GREETING_OPENING -> listOf(
                "Glad to have you leading Business Analysis on ${project.title} for ${project.companyName}. My top priority is achieving: ${project.businessGoal} Where would you like to start—KPIs, compliance guardrails, or customer pain points?"
            )
            else -> listOfNotNull(
                customInsight?.let { "Here's an important business nuance for ${project.companyName}: $it Keep that front and center when finalizing requirements." },
                "For ${project.title}, leadership is judging success on \"$topMetric\" while strictly enforcing \"$topConstraint\". Make sure your requirements quantify both before engineering commits.",
                "Remember the bigger picture at ${project.companyName}: ${project.businessGoal} If you want a concrete business decision to lock in, ask me about ROI trade-offs or hard launch cutoffs."
            )
        }
        return byIntent + insights.map { "From an operations standpoint at ${project.companyName}: $it" }
    }

    private fun buildMarcusReplies(
        project: BAProject,
        intent: QuestionIntent,
        topMetric: String,
        topConstraint: String,
        highStories: List<UserStory>,
        primaryStory: UserStory?,
        lowPriorityStory: UserStory?,
        totalPoints: Int,
        insights: List<String>,
        turnIndex: Int
    ): List<String> {
        val highList = highStories.joinToString(", ") { "${it.code} (${it.title})" }.ifEmpty {
            primaryStory?.let { "${it.code} (${it.title})" } ?: "our top stories"
        }
        val customInsight = insights.getOrNull(turnIndex % insights.size.coerceAtLeast(1))
        val byIntent = when (intent) {
            QuestionIntent.MVP_SCOPE_PRIORITY -> listOf(
                "Using MoSCoW for ${project.title}, our Must-Haves for MVP are $highList. We're carrying $totalPoints story points across the board—if capacity gets tight, ${lowPriorityStory?.code ?: "lower-priority items"} (${lowPriorityStory?.title ?: "reporting enhancements"}) is our cleanest Phase 2 candidate.",
                "Let's slice vertically rather than shipping half-finished layers. Deliver ${primaryStory?.code ?: "US-01"} end-to-end first so users experience real value toward \"$topMetric\" within Sprint 1."
            )
            QuestionIntent.CUSTOMER_PAIN_USER -> listOf(
                "Users abandon the workflow when onboarding or core actions take too many steps. ${primaryStory?.let { "${it.code} directly addresses that: ${it.description}" } ?: project.summary}",
                "I'd rather validate one high-friction user journey early than ship four half-baked features. Let's align with Elena on \"$topMetric\" and confirm our acceptance criteria with Devon."
            )
            QuestionIntent.KPI_ROI_BUDGET -> listOf(
                "Every story in our ${project.domain} backlog should trace back to \"$topMetric\". If a requirement doesn't move that metric or unblock \"$topConstraint\", I'll push it to Could-Have.",
                "I'm balancing Elena's ROI target (${project.businessGoal}) against a realistic $totalPoints-point sprint load. Tight story slicing is how we protect both value and delivery speed."
            )
            QuestionIntent.DECISION_SIGNOFF -> listOf(
                "Agreed—I approve locking $highList as our Sprint 1 Must-Have scope and deferring non-critical polish if \"$topConstraint\" tightens. Pin this scope decision in the Meeting Log so the team stays aligned.",
                "Backlog priority sign-off confirmed for ${project.title}. Once Priya confirms feasibility and each story has at least ${BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA} sharp acceptance criteria, we're clear for development."
            )
            QuestionIntent.GREETING_OPENING -> listOf(
                "Hey! Good to kick off backlog refinement for ${project.title}. We currently have ${project.userStories.size} stories totaling $totalPoints points—let's nail down MVP Must-Haves vs. Phase 2 scope."
            )
            else -> listOfNotNull(
                customInsight?.let { "As Product Owner for ${project.title}, here's what I'm weighing: $it" },
                "Looking across our ${project.userStories.size} backlog stories ($totalPoints pts total), $highList carry the highest user value. Have you checked with Priya on technical dependencies before we lock sprint commitment?",
                "My goal is a lean, shippable MVP for ${project.companyName}. Let's verify which stories truly unlock \"${project.businessGoal}\" and trim any gold-plating."
            )
        }
        return byIntent + insights.map { "From a product backlog angle: $it" }
    }

    private fun buildPriyaReplies(
        project: BAProject,
        intent: QuestionIntent,
        topConstraint: String,
        secondaryConstraint: String,
        largestStory: UserStory?,
        primaryStory: UserStory?,
        insights: List<String>,
        turnIndex: Int
    ): List<String> {
        val customInsight = insights.getOrNull(turnIndex % insights.size.coerceAtLeast(1))
        val byIntent = when (intent) {
            QuestionIntent.TECHNICAL_ARCH_NFR -> listOf(
                "Engineering-wise, our biggest technical risk on ${project.title} is \"$topConstraint\". For ${largestStory?.code ?: "our largest story"} (${largestStory?.storyPoints ?: 5} pts), I need explicit NFRs for latency, retry/fallback behavior, and auth boundaries before we write code.",
                "We also need to watch \"$secondaryConstraint\". Please avoid vague terms like 'fast' or 'seamless' in the specs—give engineering measurable thresholds (e.g., p95 < 300ms, idempotent API retries, audit logging)."
            )
            QuestionIntent.DEADLINE_COMPLIANCE_RISK -> listOf(
                "If \"$topConstraint\" is a hard constraint, we shouldn't bolt compliance or security on at the end. Bake audit trails, encryption, and failure recovery directly into ${primaryStory?.code ?: "US-01"}'s acceptance criteria now.",
                "${largestStory?.let { "${it.code} (${it.title}) at ${it.storyPoints} points" } ?: "Our core integration"} carries the highest implementation risk because of legacy integration assumptions and \"$secondaryConstraint\"."
            )
            QuestionIntent.MVP_SCOPE_PRIORITY -> listOf(
                "From an engineering dependency order, we should build foundational data/API contracts in ${primaryStory?.code ?: "US-01"} before layering dependent UI workflows. Splitting ${largestStory?.code ?: "large stories"} into smaller slices will also cut integration risk.",
                "If we keep the API contract clean and respect \"$topConstraint\", the team can deliver the core stories cleanly without accumulating technical debt."
            )
            QuestionIntent.QA_AC_EDGE_CASES -> listOf(
                "Give me explicit failure-mode requirements—what happens when an upstream service times out, returns partial data, or a user retries twice? Clear edge-case rules in ${primaryStory?.code ?: "each story"} prevent costly rework in QA.",
                "Engineering loves crisp Given/When/Then criteria with exact error codes and state transitions. Sync with Devon so dev and QA test against the exact same contract."
            )
            QuestionIntent.DECISION_SIGNOFF -> listOf(
                "Technical feasibility confirmed for ${project.title} provided we honor \"$topConstraint\" and keep acceptance criteria unambiguous. Pin this architectural alignment in the Meeting Log so we can safely advance stories to QA once built.",
                "From engineering: we're aligned on implementing ${primaryStory?.code ?: "the sprint stories"} with full error handling and NFR telemetry. Ready to move into implementation."
            )
            QuestionIntent.GREETING_OPENING -> listOf(
                "Hi! I've reviewed the ${project.companyName} brief for ${project.title}. Before we estimate or move stories into development, let's clarify technical dependencies, NFRs, and how we handle \"$topConstraint\"."
            )
            else -> listOfNotNull(
                customInsight?.let { "From an engineering feasibility perspective: $it" },
                "The trickiest technical piece in ${project.title} is ${largestStory?.let { "${it.code} (${it.title}, ${it.storyPoints} pts)" } ?: "the core integration"} under \"$topConstraint\". Specify exact API inputs, error states, and performance budgets so dev isn't guessing.",
                "I want to avoid hidden rework mid-sprint. Ask me about NFRs, legacy dependencies, or which story carries the highest technical risk."
            )
        }
        return byIntent + insights.map { "Architecturally speaking: $it" }
    }

    private fun buildDevonReplies(
        project: BAProject,
        intent: QuestionIntent,
        topConstraint: String,
        thinAcStory: UserStory?,
        primaryStory: UserStory?,
        insights: List<String>,
        turnIndex: Int
    ): List<String> {
        val customInsight = insights.getOrNull(turnIndex % insights.size.coerceAtLeast(1))
        val acTarget = thinAcStory ?: primaryStory
        val byIntent = when (intent) {
            QuestionIntent.QA_AC_EDGE_CASES -> listOf(
                "For ${acTarget?.code ?: "our backlog stories"} (${acTarget?.title ?: project.title}), we need testable Given/When/Then criteria covering both happy paths and negative flows—network drops, invalid inputs, duplicate submissions, and permission denials.",
                "Watch out for subjective phrasing like 'user-friendly' or 'quickly'. In QA, I can only automate checks when you specify exact pass/fail thresholds—like response times, error messages, and data persistence rules under \"$topConstraint\"."
            )
            QuestionIntent.DEADLINE_COMPLIANCE_RISK -> listOf(
                "Compliance regressions are release blockers. Because of \"$topConstraint\", I'll need an explicit verification test case proving unauthorized users or malformed payloads are rejected and logged cleanly.",
                "My biggest regression concern for ${project.companyName} is existing workflows breaking when we introduce ${primaryStory?.code ?: "new changes"}. Let's include backward-compatibility checks in our Definition of Done."
            )
            QuestionIntent.TECHNICAL_ARCH_NFR -> listOf(
                "On the NFR side, QA needs concrete load, accessibility, and offline recovery benchmarks so we can build automated regression suites alongside Priya's API endpoints.",
                "If an integration fails midway through ${primaryStory?.code ?: "a transaction"}, should the UI retry automatically, queue offline, or show a recovery prompt? Clarifying that now avoids P1 defects later."
            )
            QuestionIntent.DECISION_SIGNOFF -> listOf(
                "QA verification criteria are aligned for ${project.title}! Once every story's Given/When/Then criteria and negative edge cases pass validation, I'm ready to sign off for moving stories to Done.",
                "Thanks for closing the testability gaps on ${acTarget?.code ?: "the sprint stories"}. With edge cases and \"$topConstraint\" verified, you have QA's green light for Done sign-off."
            )
            QuestionIntent.GREETING_OPENING -> listOf(
                "Hey! Ready to stress-test the requirements for ${project.title}. Let's check which acceptance criteria are still vague, what negative edge cases we must cover, and any regression risks for ${project.companyName}."
            )
            else -> listOfNotNull(
                customInsight?.let { "From a QA & testability lens: $it" },
                "Before any story moves to Done on ${project.title}, I look for at least ${BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA} measurable Given/When/Then criteria plus negative/boundary test coverage—especially around \"$topConstraint\".",
                "Let's tighten up ${acTarget?.code ?: "your user stories"} (${acTarget?.acceptanceCriteria?.size ?: 0} AC currently). Ask me about edge cases, negative flows, or regression risks to make them bullet-proof."
            )
        }
        return byIntent + insights.map { "QA watch-out on ${project.title}: $it" }
    }

    private fun buildMentorCoachingTip(
        project: BAProject,
        persona: StakeholderPersona,
        intent: QuestionIntent,
        referencedStory: UserStory?,
        turnIndex: Int
    ): String {
        val stages = BAGovernanceValidator.evaluateProjectReadiness(project)
        val stage1Ready = stages.getOrNull(0)?.isReady == true
        val stage2Ready = stages.getOrNull(1)?.isReady == true
        val stage3Ready = stages.getOrNull(2)?.isReady == true
        val pinnedCount = project.chatsByPersona.values.flatten().count { it.isDecisionPinned }
        val storyNeedsAc = project.userStories.firstOrNull {
            it.acceptanceCriteria.size < BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA
        }

        if (storyNeedsAc != null && persona == StakeholderPersona.QA_TESTER) {
            return "Great elicitation! Next, open ${storyNeedsAc.code} on the Kanban board and add at least ${BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA} testable Given/When/Then criteria so it passes Definition of Ready."
        }

        if (intent == QuestionIntent.DECISION_SIGNOFF || (pinnedCount == 0 && turnIndex >= 1)) {
            return "High-leverage BA habit: tap 'Pin' on this reply to record the stakeholder agreement in your Meeting Log—pinned decisions are required to unlock the QA / Review Kanban stage gate."
        }

        if (!stage1Ready && persona != StakeholderPersona.BUSINESS_STAKEHOLDER && persona != StakeholderPersona.PRODUCT_OWNER) {
            return "To unlock Kanban Stage 1 (Backlog → In Progress), make sure you also elicit business goals from Elena Vance or Marcus Chen."
        }

        if (stage1Ready && !stage2Ready && persona != StakeholderPersona.SOFTWARE_DEVELOPER) {
            return "Follow-up move: switch to Priya Nair (Dev) next to confirm technical feasibility and NFRs, and pin a key decision in the Meeting Log to unlock QA / Review."
        }

        if (stage2Ready && !stage3Ready && persona != StakeholderPersona.QA_TESTER) {
            return "You're close to full Kanban readiness! Interview Devon Brooks (QA) next about negative edge cases and regression tests to unlock the Done stage gate."
        }

        return when (persona) {
            StakeholderPersona.BUSINESS_STAKEHOLDER -> when (intent) {
                QuestionIntent.KPI_ROI_BUDGET ->
                    "Strong opening! Next, probe for hard guardrails by asking: \"What regulatory, budget, or launch-date constraints could block Phase 1?\""
                QuestionIntent.DEADLINE_COMPLIANCE_RISK ->
                    "Nice constraint discovery! Pin this reply if it sets a hard scope boundary, then ask Marcus Chen (PO) which stories are true MVP Must-Haves."
                else ->
                    "Quantify business value whenever possible—ask Elena what exact baseline metric ${project.companyName} measures today before committing story scope."
            }
            StakeholderPersona.PRODUCT_OWNER -> when (intent) {
                QuestionIntent.MVP_SCOPE_PRIORITY ->
                    "Smart prioritization check! Ask Marcus how we can slice ${referencedStory?.code ?: project.userStories.firstOrNull()?.code ?: "US-01"} into the smallest testable release increment."
                else ->
                    "Challenge scope assumptions constructively: ask Marcus which lower-priority story can move to Phase 2 if technical complexity grows."
            }
            StakeholderPersona.SOFTWARE_DEVELOPER -> when (intent) {
                QuestionIntent.TECHNICAL_ARCH_NFR ->
                    "Great NFR probing! Ask Priya: \"Which specific user story has the highest implementation risk or hidden legacy dependency?\""
                else ->
                    "Translate Priya's technical concerns into explicit Non-Functional Requirements and acceptance criteria on your Kanban cards before development starts."
            }
            StakeholderPersona.QA_TESTER -> when (intent) {
                QuestionIntent.QA_AC_EDGE_CASES ->
                    "Excellent QA collaboration! Ask Devon: \"What regression risks or offline failure states could impact existing ${project.companyName} users?\""
                else ->
                    "Always convert subjective adjectives ('fast', 'easy') into measurable Given/When/Then criteria that Devon can verify objectively."
            }
        }
    }

    private fun buildDynamicQuizPool(project: BAProject): List<QuizQuestion> {
        val topMetric = project.keyMetrics.firstOrNull() ?: "primary operational KPI"
        val topConstraint = project.constraints.firstOrNull() ?: "regulatory compliance and timeline limits"
        val secondaryConstraint = project.constraints.getOrNull(1) ?: "legacy system integration limits"
        val highStory = project.userStories.firstOrNull { it.priority == StoryPriority.HIGH }
            ?: project.userStories.firstOrNull()
        val lowStory = project.userStories.firstOrNull { it.priority == StoryPriority.LOW }
            ?: project.userStories.lastOrNull()
        val biggestStory = project.userStories.maxByOrNull { it.storyPoints } ?: highStory

        val highLabel = highStory?.let { "${it.code} (${it.title})" } ?: "the top MVP user story"
        val lowLabel = lowStory?.let { "${it.code} (${it.title})" } ?: "a low-priority enhancement"
        val biggestLabel = biggestStory?.let { "${it.code} (${it.title}, ${it.storyPoints} pts)" } ?: highLabel

        return listOf(
            QuizQuestion(
                id = UUID.randomUUID().toString(),
                question = "During kickoff for ${project.title} at ${project.companyName}, Elena Vance emphasizes \"$topMetric\", while a department manager asks for an unrelated dashboard widget. As Lead BA, what is your best first step?",
                options = listOf(
                    "Map the request against the core business objective (\"${project.businessGoal}\") and facilitate a MoSCoW prioritization review with the Product Owner before changing scope.",
                    "Immediately add the dashboard widget to Sprint 1 In Progress so the manager stays happy.",
                    "Reject the request outright without documenting it in the backlog or Meeting Log.",
                    "Ask the Software Developer to build the widget quietly without telling QA or the Product Owner."
                ),
                correctIndex = 0,
                explanation = "BABOK best practice requires tracing every requirement to business value and prioritizing transparently with the Product Owner rather than allowing undocumented scope creep.",
                baTopic = "Scope & Prioritization"
            ),
            QuizQuestion(
                id = UUID.randomUUID().toString(),
                question = "Priya Nair (Staff Engineer) warns that implementing $highLabel could violate \"$topConstraint\". How should you address this non-functional constraint as a BA?",
                options = listOf(
                    "Collaborate with engineering and business stakeholders to quantify measurable NFR thresholds and evaluate architectural trade-offs without compromising the constraint.",
                    "Delete $highLabel from the project entirely without consulting the Product Owner or Business Stakeholder.",
                    "Tell engineering to ignore the constraint for MVP and patch it after production launch.",
                    "Move the story directly to Done so the sprint velocity chart looks unaffected."
                ),
                correctIndex = 0,
                explanation = "Non-functional constraints like compliance, legacy limits, and reliability require collaborative trade-off analysis and measurable acceptance criteria rather than blind descoping or ignoring risk.",
                baTopic = "Risk & NFRs"
            ),
            QuizQuestion(
                id = UUID.randomUUID().toString(),
                question = "Devon Brooks (QA) flags that $highLabel says the workflow should be \"fast and intuitive\" and refuses to approve test readiness. What should you do?",
                options = listOf(
                    "Rewrite the requirement into objective, testable Given/When/Then acceptance criteria with quantifiable thresholds and explicit error/edge-case behavior.",
                    "Ask QA to rely on personal judgment during exploratory testing instead of written criteria.",
                    "Skip the QA / Review column and rely on developer unit tests alone.",
                    "Replace the acceptance criteria with a single high-level sentence repeating the story title."
                ),
                correctIndex = 0,
                explanation = "Testability is a core attribute of high-quality requirements: subjective terms must be converted into measurable Given/When/Then criteria covering both happy and negative paths.",
                baTopic = "Acceptance Criteria"
            ),
            QuizQuestion(
                id = UUID.randomUUID().toString(),
                question = "Sprint capacity for ${project.title} is tighter than expected. You must choose between fully delivering $highLabel or spreading developers thinly across all stories including $lowLabel. What Agile BA principle guides your recommendation?",
                options = listOf(
                    "Focus team capacity on slicing and finishing the highest-value MVP story ($highLabel) completely to maximize early ROI toward \"$topMetric\".",
                    "Start every backlog story simultaneously so all stakeholders see their item In Progress.",
                    "Prioritize $lowLabel first solely because it has fewer edge cases, regardless of business value.",
                    "Remove acceptance criteria from every story so the team can finish everything faster."
                ),
                correctIndex = 0,
                explanation = "Limiting Work-In-Progress (WIP) and finishing highest-value vertical slices first delivers faster measurable business outcomes and reduces delivery risk.",
                baTopic = "Backlog Prioritization"
            ),
            QuizQuestion(
                id = UUID.randomUUID().toString(),
                question = "In ${project.title}, $biggestLabel looks large and carries technical uncertainty around \"$secondaryConstraint\". Applying the INVEST framework, what is the strongest BA action?",
                options = listOf(
                    "Partner with Marcus Chen and Priya Nair to vertically slice $biggestLabel into smaller, independently deliverable stories and define a time-boxed discovery spike if needed.",
                    "Split the story horizontally into one backend-only story and one UI-only story that deliver zero user value alone.",
                    "Leave the story unrefined in In Progress and clarify requirements during QA testing.",
                    "Double the story points without clarifying any acceptance criteria or dependencies."
                ),
                correctIndex = 0,
                explanation = "INVEST stories should be Small, Independent, and Valuable. Vertical slicing keeps each increment shippable while isolating technical uncertainty early.",
                baTopic = "User Story Slicing"
            ),
            QuizQuestion(
                id = UUID.randomUUID().toString(),
                question = "During stakeholder interviews for ${project.companyName}, Elena Vance agrees to a key operational cutoff affecting ${project.title}. Why is pinning this agreement in the Meeting Log essential?",
                options = listOf(
                    "It creates an auditable requirements baseline and traceability record so Product, Engineering, and QA align on the exact approved decision.",
                    "It eliminates the need to write acceptance criteria on any User Story.",
                    "It prevents stakeholders from ever raising valid regulatory changes later.",
                    "It is only useful for calculating developer lines of code."
                ),
                correctIndex = 0,
                explanation = "Traceability and documented decision governance prevent costly misunderstandings between business sponsors and delivery teams during sprint execution.",
                baTopic = "Stakeholder Alignment"
            ),
            QuizQuestion(
                id = UUID.randomUUID().toString(),
                question = "Before advancing a story in ${project.title} from Backlog to In Progress under BA stage-gate governance, what Definition of Ready criteria must be verified?",
                options = listOf(
                    "Business/Product alignment is completed and the story has clear, testable acceptance criteria (at least 2 Given/When/Then scenarios).",
                    "Only a short title is needed; acceptance criteria can be written after QA finds bugs.",
                    "The story must already be deployed to production before entering In Progress.",
                    "All 4 stakeholders must write the production code themselves."
                ),
                correctIndex = 0,
                explanation = "A strong Definition of Ready ensures stories entering development are aligned with business goals, refined, sized, and backed by testable acceptance criteria.",
                baTopic = "Requirements Governance"
            ),
            QuizQuestion(
                id = UUID.randomUUID().toString(),
                question = "After launch of ${project.title} at ${project.companyName}, how should a Business Analyst evaluate whether the solution actually succeeded?",
                options = listOf(
                    "Measure post-release operational data against the agreed target KPIs—starting with \"$topMetric\"—and identify gaps for the next iteration.",
                    "Close the project as soon as all Kanban cards reach Done without checking live metrics.",
                    "Count only the total number of meetings held during discovery.",
                    "Survey only the development team on whether they liked the architecture."
                ),
                correctIndex = 0,
                explanation = "BABOK Solution Evaluation focuses on validating real-world business outcomes against baseline KPIs, not just shipping outputs.",
                baTopic = "Solution Evaluation"
            )
        )
    }

    private fun shuffleQuestionOptions(question: QuizQuestion, seed: Int): QuizQuestion {
        if (question.options.size < 2) return question
        val indexed = question.options.mapIndexed { idx, text -> idx to text }
        val rng = java.util.Random(seed.toLong())
        val shuffled = indexed.shuffled(rng)
        val newCorrectIndex = shuffled.indexOfFirst { it.first == question.correctIndex }.coerceAtLeast(0)
        return question.copy(
            id = UUID.randomUUID().toString(),
            options = shuffled.map { it.second },
            correctIndex = newCorrectIndex
        )
    }
}
