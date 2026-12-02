package com.example.data.model

/**
 * Navigation target for a resolved Current Mission or Workplace Inbox preview item.
 */
enum class MissionDestination {
    STAKEHOLDER_CHAT,
    ANALYSIS_WORKBENCH,
    LIFECYCLE_STUDIO,
    MEETING_LOG,
    KANBAN_BOARD,
    QUIZ,
    START_NEW_PROJECT
}

/**
 * Prominent Current Mission displayed on the Home Dashboard.
 * Answers: what the learner is doing, why it matters, what deliverable is expected,
 * and the single clear primary action to continue.
 */
data class CurrentMission(
    val title: String,
    val phaseLabel: String,
    val businessContext: String,
    val requiredAction: String,
    val expectedDeliverable: String,
    val estimatedEffort: String,
    val whyItMatters: String,
    val ctaLabel: String,
    val destination: MissionDestination,
    val targetPersona: StakeholderPersona? = null,
    val prefillQuestion: String? = null
)

/**
 * Compact workplace alert / inbox item previewed on Home and inside the Notifications sheet.
 */
data class WorkplaceInboxPreviewItem(
    val id: String,
    val sender: String,
    val roleTag: String,
    val previewText: String,
    val timeLabel: String,
    val isUnread: Boolean,
    val destination: MissionDestination,
    val targetPersona: StakeholderPersona? = null
)

/**
 * Deterministic, state-driven resolver for the Home Dashboard's Current Mission
 * and Workplace Inbox Preview.
 *
 * Reuses [ProjectProgressEngine], [BALifecycleEngine], and [BAGovernanceValidator] as
 * single sources of truth—eliminating duplicate progress math and hardcoded phase tracks—
 * and adapts automatically across core Phases 1–6, Domain Phase 7, and Tier 3+ Enterprise Phase 8.
 */
object CurrentMissionResolver {

    private const val QUIZ_MASTERY_THRESHOLD_PERCENT = 80

    fun resolveMission(
        project: BAProject?,
        quizAttempts: List<QuizAttempt> = emptyList()
    ): CurrentMission {
        if (project == null) {
            return CurrentMission(
                title = "Start Your First BA Workplace Simulation",
                phaseLabel = "Onboarding · Ready to Begin",
                businessContext = "Join a simulated company as a Business Analyst to investigate a real business challenge from start to finish.",
                requiredAction = "Generate your first project scenario tailored to your current BA level.",
                expectedDeliverable = "Active company brief and stakeholder team.",
                estimatedEffort = "1 min",
                whyItMatters = "Practising inside a live business scenario builds practical elicitation, analysis, and delivery skills far faster than passive reading.",
                ctaLabel = "Start First Project",
                destination = MissionDestination.START_NEW_PROJECT
            )
        }

        val unified = ProjectProgressEngine.evaluate(project = project, quizAttempts = quizAttempts)
        val lifecycle = BALifecycleEngine.evaluateLifecycleProgress(project)
        val governanceStages = BAGovernanceValidator.evaluateProjectReadiness(project)

        val hasBusinessOrPo = ProjectProgressEngine.hasInterviewedPersona(
            project,
            StakeholderPersona.BUSINESS_STAKEHOLDER
        ) || ProjectProgressEngine.hasInterviewedPersona(
            project,
            StakeholderPersona.PRODUCT_OWNER
        )

        // Stage 1 (BUG-001): Stakeholder discovery must occur BEFORE baseline approval
        if (!hasBusinessOrPo) {
            val phase = BALifecyclePhase.PROBLEM_DISCOVERY
            return CurrentMission(
                title = "Interview Business Stakeholders to Validate Scope",
                phaseLabel = formatPhaseLabel(phase),
                businessContext = "${project.companyName} needs clarity on \"${project.title}\". Their stated goal is: ${project.businessGoal}",
                requiredAction = "Speak with ${StakeholderPersona.BUSINESS_STAKEHOLDER.personName} (${StakeholderPersona.BUSINESS_STAKEHOLDER.displayName}) or ${StakeholderPersona.PRODUCT_OWNER.personName} (${StakeholderPersona.PRODUCT_OWNER.displayName}) to uncover KPIs, pain points, and scope boundaries.",
                expectedDeliverable = "Initial stakeholder interview transcript & discovery notes.",
                estimatedEffort = "5–10 min",
                whyItMatters = "A Business Analyst never approves requirements before listening to stakeholders—early discovery prevents building the wrong solution.",
                ctaLabel = "Continue Mission",
                destination = MissionDestination.STAKEHOLDER_CHAT,
                targetPersona = StakeholderPersona.BUSINESS_STAKEHOLDER,
                prefillQuestion = "${StakeholderPersona.BUSINESS_STAKEHOLDER.personName}, what is the biggest pain point behind \"${project.title}\", and how will we measure success?"
            )
        }

        // Stage 2: Log at least one baseline decision in the Meeting Log
        if (unified.pinnedDecisionsCount == 0) {
            val phase = BALifecyclePhase.REQUIREMENTS_ELICITATION
            return CurrentMission(
                title = "Document Your First Baseline Decision",
                phaseLabel = formatPhaseLabel(phase),
                businessContext = "You have begun interviewing stakeholders at ${project.companyName}, but no formal business decision is pinned yet.",
                requiredAction = "Open the Meeting Log, review your stakeholder transcript, and pin a key business decision with a brief BA note.",
                expectedDeliverable = "Pinned decision entry in the project Decision Register.",
                estimatedEffort = "3–5 min",
                whyItMatters = "Auditable decisions protect the project from scope creep and align business, engineering, and QA on what was agreed.",
                ctaLabel = "Continue Mission",
                destination = MissionDestination.MEETING_LOG
            )
        }

        // Stage 3: Review requirements & approve BA baseline (unlocked after discovery)
        if (!unified.requirementsBaselineApproved) {
            val phase = BALifecyclePhase.REQUIREMENTS_ELICITATION
            return CurrentMission(
                title = "Review Requirements & Approve BA Baseline",
                phaseLabel = formatPhaseLabel(phase),
                businessContext = "With stakeholder discovery underway at ${project.companyName}, validate your ${unified.requirementsReviewedCount}/${unified.requirementsTotalCount} reviewed requirements and set MoSCoW priorities.",
                requiredAction = "Review each requirement, classify user stories with MoSCoW, capture problem & risk notes, and approve the baseline.",
                expectedDeliverable = "Approved Requirements Baseline & MoSCoW Prioritisation.",
                estimatedEffort = "8–12 min",
                whyItMatters = "A validated baseline gives developers and testers a clear, unambiguous contract before sprint implementation starts.",
                ctaLabel = "Continue Mission",
                destination = MissionDestination.ANALYSIS_WORKBENCH
            )
        }

        // Stage 4: Adaptive Pre-Delivery BA Lifecycle steps (Phases 1–4: Discovery, Elicitation, Business Case, BPMN)
        val nextStep = lifecycle.nextStep
        if (
            nextStep != null &&
            !lifecycle.isAllPhasesComplete &&
            nextStep.phase.phaseNumber < BALifecyclePhase.AGILE_SCRUM_EXECUTION.phaseNumber
        ) {
            return missionFromLifecycleStep(
                project = project,
                step = nextStep,
                lifecycle = lifecycle
            )
        }

        // Stage 5: Delivery Governance & Kanban Execution (driven by BAGovernanceValidator + ProjectProgressEngine)
        if (unified.storiesTotal > 0 && unified.storiesDone < unified.storiesTotal) {
            val blockedStage = governanceStages.firstOrNull { !it.isReady }
            val firstBlocker = blockedStage?.requirements?.firstOrNull { !it.isMet }

            // Surface developer alignment blocker before stories move toward QA
            if (firstBlocker?.action == GovernanceAction.INTERVIEW_DEVELOPER) {
                val dev = StakeholderPersona.SOFTWARE_DEVELOPER
                return CurrentMission(
                    title = firstBlocker.title,
                    phaseLabel = formatPhaseLabel(BALifecyclePhase.AGILE_SCRUM_EXECUTION),
                    businessContext = "${firstBlocker.whyBlocked} (${project.title} · ${unified.sprintPointsLabel})",
                    requiredAction = firstBlocker.howToImprove,
                    expectedDeliverable = firstBlocker.missingArtifact,
                    estimatedEffort = "5–8 min",
                    whyItMatters = "Early technical collaboration exposes hidden dependencies and avoids costly mid-sprint rework.",
                    ctaLabel = "Continue Mission",
                    destination = MissionDestination.STAKEHOLDER_CHAT,
                    targetPersona = dev,
                    prefillQuestion = "${dev.personName}, looking at our key constraints for ${project.title}, what technical risks or dependencies should we factor into our user stories?"
                )
            }

            // If remaining stories are waiting in QA_REVIEW without QA sign-off, route directly to QA
            if (
                firstBlocker?.action == GovernanceAction.INTERVIEW_QA_TESTER &&
                unified.storiesInQa > 0 &&
                unified.storiesInBacklog == 0 &&
                unified.storiesInProgress == 0
            ) {
                val qa = StakeholderPersona.QA_TESTER
                return CurrentMission(
                    title = firstBlocker.title,
                    phaseLabel = formatPhaseLabel(BALifecyclePhase.AGILE_SCRUM_EXECUTION),
                    businessContext = "${unified.storiesInQa} user ${if (unified.storiesInQa == 1) "story awaits" else "stories await"} QA sign-off before moving to Done.",
                    requiredAction = firstBlocker.howToImprove,
                    expectedDeliverable = firstBlocker.missingArtifact,
                    estimatedEffort = "5–8 min",
                    whyItMatters = firstBlocker.whyBlocked,
                    ctaLabel = "Continue Mission",
                    destination = MissionDestination.STAKEHOLDER_CHAT,
                    targetPersona = qa,
                    prefillQuestion = "${qa.personName}, before we close our stories in QA for ${project.title}, what negative flows and edge cases should we verify?"
                )
            }

            val remaining = unified.storiesTotal - unified.storiesDone
            return CurrentMission(
                title = "Guide Sprint Stories Through Quality Gates",
                phaseLabel = formatPhaseLabel(BALifecyclePhase.AGILE_SCRUM_EXECUTION),
                businessContext = "${unified.storiesDone} of ${unified.storiesTotal} user stories are Done (${unified.sprintPointsLabel}). $remaining ${if (remaining == 1) "story remains" else "stories remain"} in delivery (${unified.qualityGatesPassed}/${unified.qualityGatesTotal} gates clear).",
                requiredAction = firstBlocker?.howToImprove
                    ?: "Refine acceptance criteria, satisfy BA quality gates with QA, and progress stories through Review to Done.",
                expectedDeliverable = "Verified user stories meeting Definition of Done.",
                estimatedEffort = "10–15 min",
                whyItMatters = "Active BA support during delivery and UAT ensures the shipped software genuinely achieves the agreed business outcome.",
                ctaLabel = "Continue Mission",
                destination = MissionDestination.KANBAN_BOARD
            )
        }

        // Stage 6: Remaining Adaptive BA Lifecycle phases (Agile Wrap-Up, Adoption, Domain Phase 7, Tier 3+ Phase 8)
        if (nextStep != null && !lifecycle.isAllPhasesComplete) {
            return missionFromLifecycleStep(
                project = project,
                step = nextStep,
                lifecycle = lifecycle
            )
        }

        // Stage 7: Competency Quiz Validation & Mastery Graduation
        val projectQuizzes = quizAttempts.filter { it.projectId == project.id }
        val bestQuizPercent = projectQuizzes.maxOfOrNull { attempt ->
            (attempt.score * 100) / attempt.totalQuestions.coerceAtLeast(1)
        }

        if (bestQuizPercent == null || bestQuizPercent < QUIZ_MASTERY_THRESHOLD_PERCENT) {
            val isRetake = bestQuizPercent != null
            return CurrentMission(
                title = if (isRetake) {
                    "Strengthen Your Score with a Project Quiz Retake"
                } else {
                    "Validate Your Mastery with a Project Quiz"
                },
                phaseLabel = "Completed · Competency Review",
                businessContext = if (isRetake) {
                    "Your best quiz score on ${project.title} is $bestQuizPercent%. Aim for $QUIZ_MASTERY_THRESHOLD_PERCENT%+ to lock in full project mastery."
                } else {
                    "You completed all ${lifecycle.totalSteps} adaptive lifecycle steps and delivery tasks for ${project.title} at ${project.companyName}."
                },
                requiredAction = "Take an AI-generated scenario quiz grounded in this project to verify your BA judgement.",
                expectedDeliverable = "Project knowledge assessment ($QUIZ_MASTERY_THRESHOLD_PERCENT%+ mastery target).",
                estimatedEffort = "5 min",
                whyItMatters = "Testing your reasoning on your finished project reinforces BA decision frameworks before stepping up to your next challenge.",
                ctaLabel = if (isRetake) "Retake Project Quiz" else "Start Project Quiz",
                destination = MissionDestination.QUIZ
            )
        }

        // Stage 8: Full Mastery Achieved — Ready for Next Adaptive Scenario
        return CurrentMission(
            title = "Start Your Next BA Simulation",
            phaseLabel = "Project Mastered · Ready for Next Challenge",
            businessContext = "You achieved ${unified.overallProjectCompletionPercent}% completion and $bestQuizPercent% quiz mastery on ${project.title} at ${project.companyName}.",
            requiredAction = "Generate a fresh scenario to apply your skills in a new industry domain or higher complexity tier.",
            expectedDeliverable = "New simulated company brief & backlog.",
            estimatedEffort = "1 min",
            whyItMatters = "Practising across varied domains (Fintech, HealthTech, Logistics, SaaS) deepens adaptable Business Analysis expertise.",
            ctaLabel = "Start New Project",
            destination = MissionDestination.START_NEW_PROJECT
        )
    }

    fun buildInboxPreview(
        project: BAProject?,
        quizAttempts: List<QuizAttempt> = emptyList()
    ): List<WorkplaceInboxPreviewItem> {
        if (project == null) return emptyList()

        val items = mutableListOf<WorkplaceInboxPreviewItem>()
        val unified = ProjectProgressEngine.evaluate(project = project, quizAttempts = quizAttempts)
        val lifecycle = BALifecycleEngine.evaluateLifecycleProgress(project)
        val governanceStages = BAGovernanceValidator.evaluateProjectReadiness(project)

        // 1. Latest stakeholder message (if any) OR incoming kickoff invite
        val latestStakeholderMsg = (
            project.chatsByPersona.values.flatten() + project.roundtableMessages
            )
            .filter { it.sender == MessageSender.STAKEHOLDER }
            .maxByOrNull { it.timestampMillis }

        if (latestStakeholderMsg != null) {
            val persona = StakeholderPersona.entries.firstOrNull { it.name == latestStakeholderMsg.personaKey }
                ?: StakeholderPersona.BUSINESS_STAKEHOLDER
            items += WorkplaceInboxPreviewItem(
                id = "inbox_msg_${latestStakeholderMsg.id}",
                sender = persona.personName,
                roleTag = persona.displayName,
                previewText = latestStakeholderMsg.text,
                timeLabel = "Recent",
                isUnread = !latestStakeholderMsg.isDecisionPinned,
                destination = MissionDestination.STAKEHOLDER_CHAT,
                targetPersona = persona
            )
        } else {
            items += WorkplaceInboxPreviewItem(
                id = "inbox_kickoff_${project.id}",
                sender = StakeholderPersona.BUSINESS_STAKEHOLDER.personName,
                roleTag = "Discovery Invite",
                previewText = "Welcome to ${project.companyName}. Let's align on \"${project.title}\" goals and KPIs when you're ready.",
                timeLabel = "Action needed",
                isUnread = true,
                destination = MissionDestination.STAKEHOLDER_CHAT,
                targetPersona = StakeholderPersona.BUSINESS_STAKEHOLDER
            )
        }

        // 2. Requirements baseline or pinned decision update (driven from UnifiedProjectProgress)
        if (!unified.requirementsBaselineApproved) {
            val msg = if (unified.stakeholdersConsultedCount == 0) {
                "Requirements baseline is awaiting stakeholder discovery (${unified.requirementsReviewedCount}/${unified.requirementsTotalCount} reviewed)."
            } else {
                "Discovery started—${unified.requirementsReviewedCount}/${unified.requirementsTotalCount} requirements reviewed. Ready to complete baseline analysis."
            }
            items += WorkplaceInboxPreviewItem(
                id = "inbox_req_${project.id}",
                sender = "Requirements Register",
                roleTag = "BA Baseline",
                previewText = msg,
                timeLabel = "Pending",
                isUnread = true,
                destination = MissionDestination.ANALYSIS_WORKBENCH
            )
        } else if (unified.pinnedDecisionsCount == 0) {
            items += WorkplaceInboxPreviewItem(
                id = "inbox_decisions_${project.id}",
                sender = "Meeting Log",
                roleTag = "Governance",
                previewText = "No stakeholder decisions pinned yet. Pin key agreements so dev and QA stay aligned.",
                timeLabel = "Reminder",
                isUnread = true,
                destination = MissionDestination.MEETING_LOG
            )
        } else if (!lifecycle.isAllPhasesComplete && lifecycle.nextStep != null) {
            val nextStep = lifecycle.nextStep
            items += WorkplaceInboxPreviewItem(
                id = "inbox_lifecycle_${nextStep.id}",
                sender = "BA Lifecycle Studio",
                roleTag = nextStep.phase.shortTitle,
                previewText = "Next adaptive step (${nextStep.stepCode}): ${nextStep.title} — ${nextStep.deliverableOutput}.",
                timeLabel = "${unified.lifecycleCompletedSteps}/${unified.lifecycleTotalSteps} steps",
                isUnread = true,
                destination = MissionDestination.LIFECYCLE_STUDIO
            )
        }

        // 3. Quality gate / sprint status notification
        val blockedStage = governanceStages.firstOrNull { !it.isReady }
        if (blockedStage != null && unified.storiesTotal > 0 && unified.storiesDone < unified.storiesTotal) {
            val firstBlocker = blockedStage.requirements.firstOrNull { !it.isMet }
            items += WorkplaceInboxPreviewItem(
                id = "inbox_gate_${blockedStage.stageNumber}",
                sender = blockedStage.title,
                roleTag = blockedStage.transitionLabel,
                previewText = firstBlocker?.whyBlocked ?: "Complete required BA checks to unlock ${blockedStage.transitionLabel}.",
                timeLabel = "${unified.qualityGatesPassed}/${unified.qualityGatesTotal} gates",
                isUnread = true,
                destination = MissionDestination.KANBAN_BOARD
            )
        }

        return items.take(3)
    }

    private fun missionFromLifecycleStep(
        project: BAProject,
        step: BALifecycleStep,
        lifecycle: BALifecycleProgressSnapshot
    ): CurrentMission {
        val phaseNumber = step.phase.phaseNumber
        val totalPhases = lifecycle.activePhases.size
        val stepProgressLabel = "${lifecycle.completedStepsCount}/${lifecycle.totalSteps} steps"
        return CurrentMission(
            title = step.title,
            phaseLabel = "${formatPhaseLabel(step.phase)} ($phaseNumber/$totalPhases · $stepProgressLabel)",
            businessContext = step.companyMission,
            requiredAction = "Complete step ${step.stepCode} (${step.skillTag}) and its interactive lab for ${project.companyName}.",
            expectedDeliverable = step.deliverableOutput,
            estimatedEffort = if (step.isAddedEnhancement) "6–10 min" else "5–8 min",
            whyItMatters = step.whenToUse,
            ctaLabel = "Continue Mission",
            destination = MissionDestination.LIFECYCLE_STUDIO,
            targetPersona = step.recommendedPersona
        )
    }

    private fun formatPhaseLabel(phase: BALifecyclePhase): String =
        "Phase ${phase.phaseNumber} · ${phase.title}"
}
