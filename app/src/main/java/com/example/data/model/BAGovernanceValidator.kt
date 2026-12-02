package com.example.data.model

enum class GovernanceAction {
    INTERVIEW_BUSINESS_OR_PO,
    INTERVIEW_DEVELOPER,
    PIN_DECISION_IN_LOG,
    INTERVIEW_QA_TESTER,
    EDIT_ACCEPTANCE_CRITERIA
}

data class StageGateRequirement(
    val id: String,
    val title: String,
    val detail: String,
    val isMet: Boolean,
    val action: GovernanceAction,
    val actionLabel: String,
    val whyBlocked: String = detail,
    val missingArtifact: String = title,
    val howToImprove: String = detail,
    val recommendedStakeholder: StakeholderPersona? = null
)

data class StageGateCheckResult(
    val isAllowed: Boolean,
    val targetColumn: KanbanColumn,
    val stageRuleTitle: String,
    val summaryReason: String,
    val unmetRequirements: List<StageGateRequirement>
)

data class ProjectStageReadiness(
    val stageNumber: Int,
    val title: String,
    val transitionLabel: String,
    val requirements: List<StageGateRequirement>
) {
    val isReady: Boolean
        get() = requirements.all { it.isMet }
}

/**
 * Enforces Business Analysis (BABOK / Agile BA) step-by-step stage-gate regulations
 * on Kanban transitions so User Stories cannot skip workflow phases or advance
 * before required elicitation, technical alignment, decision logging, and QA sign-off.
 */
object BAGovernanceValidator {

    const val MIN_ACCEPTANCE_CRITERIA = 2

    private val orderedColumns = listOf(
        KanbanColumn.BACKLOG,
        KanbanColumn.IN_PROGRESS,
        KanbanColumn.QA_REVIEW,
        KanbanColumn.DONE
    )

    fun columnIndex(column: KanbanColumn): Int = orderedColumns.indexOf(column)

    private fun hasInterviewed(project: BAProject, persona: StakeholderPersona): Boolean =
        ProjectProgressEngine.hasInterviewedPersona(project, persona)

    private fun pinnedDecisionCount(project: BAProject): Int =
        ProjectProgressEngine.countPinnedDecisions(project)

    /**
     * Evaluates overall project-level BA compliance across the 3 forward Kanban stage gates.
     */
    fun evaluateProjectReadiness(project: BAProject): List<ProjectStageReadiness> {
        val hasDiscovery = hasInterviewed(project, StakeholderPersona.BUSINESS_STAKEHOLDER) ||
            hasInterviewed(project, StakeholderPersona.PRODUCT_OWNER)
        val hasDevAlignment = hasInterviewed(project, StakeholderPersona.SOFTWARE_DEVELOPER)
        val hasPinnedDecision = pinnedDecisionCount(project) > 0
        val hasQaSignOff = hasInterviewed(project, StakeholderPersona.QA_TESTER)

        return listOf(
            ProjectStageReadiness(
                stageNumber = 1,
                title = "Definition of Ready (Elicitation)",
                transitionLabel = "Backlog → In Progress",
                requirements = listOf(
                    StageGateRequirement(
                        id = "req_discovery",
                        title = "Stakeholder Discovery Interview",
                        detail = "Interview the Business Stakeholder or Product Owner to validate business scope before work starts.",
                        isMet = hasDiscovery,
                        action = GovernanceAction.INTERVIEW_BUSINESS_OR_PO,
                        actionLabel = "Interview Business / PO",
                        whyBlocked = "Stories cannot enter development before business objectives and MVP scope are verified with a stakeholder.",
                        missingArtifact = "At least 1 discovery exchange with Elena Vance (Business) or Marcus Chen (Product Owner).",
                        howToImprove = "Open Stakeholder Chat or Roundtable and ask Elena or Marcus about target KPIs and release boundaries.",
                        recommendedStakeholder = StakeholderPersona.BUSINESS_STAKEHOLDER
                    ),
                    StageGateRequirement(
                        id = "req_ac_ready",
                        title = "Testable Acceptance Criteria (≥ $MIN_ACCEPTANCE_CRITERIA per story)",
                        detail = "Each User Story must specify at least $MIN_ACCEPTANCE_CRITERIA testable Acceptance Criteria before entering In Progress.",
                        isMet = project.userStories.isNotEmpty() && project.userStories.all { it.acceptanceCriteria.size >= MIN_ACCEPTANCE_CRITERIA },
                        action = GovernanceAction.EDIT_ACCEPTANCE_CRITERIA,
                        actionLabel = "Refine Story AC",
                        whyBlocked = "Engineering and QA cannot verify a story without clear, unambiguous acceptance criteria.",
                        missingArtifact = "At least $MIN_ACCEPTANCE_CRITERIA Given/When/Then criteria on every User Story.",
                        howToImprove = "Open the story card and add measurable happy-path and edge-case acceptance criteria.",
                        recommendedStakeholder = StakeholderPersona.PRODUCT_OWNER
                    )
                )
            ),
            ProjectStageReadiness(
                stageNumber = 2,
                title = "Technical & Decision Sign-Off",
                transitionLabel = "In Progress → QA / Review",
                requirements = listOf(
                    StageGateRequirement(
                        id = "req_dev_alignment",
                        title = "Software Developer Technical Review",
                        detail = "Consult the Software Developer in the Meeting Room on API contracts, feasibility, and technical edge cases.",
                        isMet = hasDevAlignment,
                        action = GovernanceAction.INTERVIEW_DEVELOPER,
                        actionLabel = "Interview Developer",
                        whyBlocked = "Technical constraints and integration limits must be validated before handing a story to QA.",
                        missingArtifact = "Technical feasibility conversation with Priya Nair (Software Developer).",
                        howToImprove = "Ask Priya about API contracts, data constraints, and non-functional requirements.",
                        recommendedStakeholder = StakeholderPersona.SOFTWARE_DEVELOPER
                    ),
                    StageGateRequirement(
                        id = "req_decision_logged",
                        title = "Key Decision Pinned in Meeting Log",
                        detail = "Bookmark at least 1 stakeholder reply as a Key Decision so project trade-offs are formally documented.",
                        isMet = hasPinnedDecision,
                        action = GovernanceAction.PIN_DECISION_IN_LOG,
                        actionLabel = "Open Meeting Log",
                        whyBlocked = "BA governance requires an auditable record of agreed scope or technical trade-offs.",
                        missingArtifact = "At least 1 pinned stakeholder decision in Chat or Meeting Log.",
                        howToImprove = "Tap the pin/bookmark icon on a key stakeholder response and record the agreed decision.",
                        recommendedStakeholder = StakeholderPersona.PRODUCT_OWNER
                    )
                )
            ),
            ProjectStageReadiness(
                stageNumber = 3,
                title = "Definition of Done (QA Sign-Off)",
                transitionLabel = "QA / Review → Done",
                requirements = listOf(
                    StageGateRequirement(
                        id = "req_qa_verification",
                        title = "QA Tester Verification Sign-Off",
                        detail = "Review negative flows, boundary conditions, and test coverage with the QA Tester before marking stories Done.",
                        isMet = hasQaSignOff,
                        action = GovernanceAction.INTERVIEW_QA_TESTER,
                        actionLabel = "Interview QA Tester",
                        whyBlocked = "Stories cannot close as Done until QA verifies failure states, edge cases, and acceptance criteria.",
                        missingArtifact = "QA verification discussion with Devon Brooks (QA Tester).",
                        howToImprove = "Consult Devon in Stakeholder Chat about boundary conditions and negative test scenarios.",
                        recommendedStakeholder = StakeholderPersona.QA_TESTER
                    )
                )
            )
        )
    }

    /**
     * Validates whether a specific User Story is legally allowed to move to [targetColumn]
     * under step-by-step BA stage-gate regulations.
     */
    fun validateTransition(
        project: BAProject,
        story: UserStory,
        targetColumn: KanbanColumn
    ): StageGateCheckResult {
        if (story.column == targetColumn) {
            return StageGateCheckResult(
                isAllowed = true,
                targetColumn = targetColumn,
                stageRuleTitle = "No Change",
                summaryReason = "",
                unmetRequirements = emptyList()
            )
        }

        val currentIdx = columnIndex(story.column)
        val targetIdx = columnIndex(targetColumn)

        // Rule 1: Strict step-by-step order — cannot skip columns forward or backward
        if (targetIdx > currentIdx + 1) {
            val expectedNext = orderedColumns[currentIdx + 1]
            return StageGateCheckResult(
                isAllowed = false,
                targetColumn = targetColumn,
                stageRuleTitle = "Step-by-Step Workflow Required",
                summaryReason = "BA Regulation prohibits skipping workflow stages. Move ${story.code} to ${expectedNext.label} first and complete its stage-gate review before advancing to ${targetColumn.label}.",
                unmetRequirements = emptyList()
            )
        }

        if (targetIdx < currentIdx - 1) {
            val expectedPrev = orderedColumns[currentIdx - 1]
            return StageGateCheckResult(
                isAllowed = false,
                targetColumn = targetColumn,
                stageRuleTitle = "Sequential Rework Only",
                summaryReason = "BA Regulation requires step-by-step rework transitions. Move ${story.code} back to ${expectedPrev.label} one stage at a time.",
                unmetRequirements = emptyList()
            )
        }

        // Moving back exactly 1 stage for Agile rework is permitted
        if (targetIdx == currentIdx - 1) {
            return StageGateCheckResult(
                isAllowed = true,
                targetColumn = targetColumn,
                stageRuleTitle = "Rework Allowed",
                summaryReason = "",
                unmetRequirements = emptyList()
            )
        }

        // Rule 2: Forward step-by-step BA stage gates
        val unmet = mutableListOf<StageGateRequirement>()
        val hasDiscovery = hasInterviewed(project, StakeholderPersona.BUSINESS_STAKEHOLDER) ||
            hasInterviewed(project, StakeholderPersona.PRODUCT_OWNER)
        val hasDevAlignment = hasInterviewed(project, StakeholderPersona.SOFTWARE_DEVELOPER)
        val hasPinnedDecision = pinnedDecisionCount(project) > 0
        val hasQaSignOff = hasInterviewed(project, StakeholderPersona.QA_TESTER)
        val hasEnoughAc = story.acceptanceCriteria.size >= MIN_ACCEPTANCE_CRITERIA

        val ruleTitle = when (targetColumn) {
            KanbanColumn.IN_PROGRESS -> {
                if (!hasDiscovery) {
                    unmet.add(
                        StageGateRequirement(
                            id = "gate_discovery",
                            title = "Complete Stakeholder Discovery",
                            detail = "Interview the Business Stakeholder or Product Owner before moving ${story.code} into development.",
                            isMet = false,
                            action = GovernanceAction.INTERVIEW_BUSINESS_OR_PO,
                            actionLabel = "Interview Business / PO",
                            whyBlocked = "${story.code} lacks validated business context.",
                            missingArtifact = "Stakeholder interview with Elena (Business) or Marcus (Product Owner).",
                            howToImprove = "Ask Elena or Marcus to verify the business goal and MVP scope for ${story.code}.",
                            recommendedStakeholder = StakeholderPersona.BUSINESS_STAKEHOLDER
                        )
                    )
                }
                if (!hasEnoughAc) {
                    unmet.add(
                        StageGateRequirement(
                            id = "gate_story_ac",
                            title = "Add Acceptance Criteria (${story.acceptanceCriteria.size}/$MIN_ACCEPTANCE_CRITERIA)",
                            detail = "${story.code} needs at least $MIN_ACCEPTANCE_CRITERIA testable Given/When/Then criteria to meet Definition of Ready.",
                            isMet = false,
                            action = GovernanceAction.EDIT_ACCEPTANCE_CRITERIA,
                            actionLabel = "Add AC to ${story.code}",
                            whyBlocked = "${story.code} has only ${story.acceptanceCriteria.size} acceptance criterion (minimum $MIN_ACCEPTANCE_CRITERIA required).",
                            missingArtifact = "${MIN_ACCEPTANCE_CRITERIA - story.acceptanceCriteria.size} more testable Acceptance Criteria on ${story.code}.",
                            howToImprove = "Write measurable Given/When/Then criteria covering success and error handling.",
                            recommendedStakeholder = StakeholderPersona.PRODUCT_OWNER
                        )
                    )
                }
                "Gate 1: Definition of Ready"
            }

            KanbanColumn.QA_REVIEW -> {
                if (!hasDiscovery) {
                    unmet.add(
                        StageGateRequirement(
                            id = "gate_discovery",
                            title = "Complete Stakeholder Discovery",
                            detail = "Confirm business requirements with the Business Stakeholder or Product Owner.",
                            isMet = false,
                            action = GovernanceAction.INTERVIEW_BUSINESS_OR_PO,
                            actionLabel = "Interview Business / PO",
                            whyBlocked = "Scope sign-off from Business/PO is missing prior to QA handoff.",
                            missingArtifact = "Stakeholder interview with Elena (Business) or Marcus (Product Owner).",
                            howToImprove = "Confirm scope expectations with Elena or Marcus.",
                            recommendedStakeholder = StakeholderPersona.BUSINESS_STAKEHOLDER
                        )
                    )
                }
                if (!hasDevAlignment) {
                    unmet.add(
                        StageGateRequirement(
                            id = "gate_dev",
                            title = "Consult Software Developer",
                            detail = "Interview the Software Developer to verify technical feasibility and API edge cases before QA handoff.",
                            isMet = false,
                            action = GovernanceAction.INTERVIEW_DEVELOPER,
                            actionLabel = "Interview Developer",
                            whyBlocked = "${story.code} has not passed engineering feasibility review.",
                            missingArtifact = "Technical consultation with Priya Nair (Software Developer).",
                            howToImprove = "Ask Priya about constraints, integration risks, and technical edge cases.",
                            recommendedStakeholder = StakeholderPersona.SOFTWARE_DEVELOPER
                        )
                    )
                }
                if (!hasPinnedDecision) {
                    unmet.add(
                        StageGateRequirement(
                            id = "gate_decision",
                            title = "Log at Least 1 Key Decision",
                            detail = "Pin a stakeholder response as a Key Decision in Chat or Meeting Log to maintain an audit trail.",
                            isMet = false,
                            action = GovernanceAction.PIN_DECISION_IN_LOG,
                            actionLabel = "Open Meeting Log",
                            whyBlocked = "No stakeholder decisions are documented in the project audit log.",
                            missingArtifact = "At least 1 pinned Key Decision.",
                            howToImprove = "Pin a key stakeholder message in Chat or Meeting Log with a brief rationale.",
                            recommendedStakeholder = StakeholderPersona.PRODUCT_OWNER
                        )
                    )
                }
                if (!hasEnoughAc) {
                    unmet.add(
                        StageGateRequirement(
                            id = "gate_story_ac",
                            title = "Verify Acceptance Criteria (${story.acceptanceCriteria.size}/$MIN_ACCEPTANCE_CRITERIA)",
                            detail = "QA requires at least $MIN_ACCEPTANCE_CRITERIA testable Acceptance Criteria on ${story.code}.",
                            isMet = false,
                            action = GovernanceAction.EDIT_ACCEPTANCE_CRITERIA,
                            actionLabel = "Add AC to ${story.code}",
                            whyBlocked = "QA cannot execute acceptance testing without at least $MIN_ACCEPTANCE_CRITERIA criteria.",
                            missingArtifact = "${MIN_ACCEPTANCE_CRITERIA - story.acceptanceCriteria.size} additional Acceptance Criteria on ${story.code}.",
                            howToImprove = "Add clear, testable Given/When/Then criteria on ${story.code}.",
                            recommendedStakeholder = StakeholderPersona.QA_TESTER
                        )
                    )
                }
                "Gate 2: QA Readiness Sign-Off"
            }

            KanbanColumn.DONE -> {
                if (!hasDevAlignment) {
                    unmet.add(
                        StageGateRequirement(
                            id = "gate_dev",
                            title = "Consult Software Developer",
                            detail = "Confirm technical completion with the Software Developer before closing ${story.code}.",
                            isMet = false,
                            action = GovernanceAction.INTERVIEW_DEVELOPER,
                            actionLabel = "Interview Developer",
                            whyBlocked = "Technical verification with Engineering is still missing.",
                            missingArtifact = "Developer review with Priya Nair.",
                            howToImprove = "Confirm implementation edge cases with Priya.",
                            recommendedStakeholder = StakeholderPersona.SOFTWARE_DEVELOPER
                        )
                    )
                }
                if (!hasPinnedDecision) {
                    unmet.add(
                        StageGateRequirement(
                            id = "gate_decision",
                            title = "Document Key Decision",
                            detail = "Ensure at least 1 Key Decision is pinned in the Meeting Log for audit compliance.",
                            isMet = false,
                            action = GovernanceAction.PIN_DECISION_IN_LOG,
                            actionLabel = "Open Meeting Log",
                            whyBlocked = "Release closure requires at least 1 documented project decision.",
                            missingArtifact = "Pinned Key Decision in Meeting Log.",
                            howToImprove = "Pin an agreed stakeholder decision in Chat or Meeting Log.",
                            recommendedStakeholder = StakeholderPersona.PRODUCT_OWNER
                        )
                    )
                }
                if (!hasQaSignOff) {
                    unmet.add(
                        StageGateRequirement(
                            id = "gate_qa",
                            title = "Complete QA Tester Sign-Off",
                            detail = "Interview the QA Tester to validate edge cases and test acceptance before marking ${story.code} Done.",
                            isMet = false,
                            action = GovernanceAction.INTERVIEW_QA_TESTER,
                            actionLabel = "Interview QA Tester",
                            whyBlocked = "${story.code} has not received QA verification sign-off.",
                            missingArtifact = "QA review conversation with Devon Brooks (QA Tester).",
                            howToImprove = "Ask Devon to validate negative test flows and acceptance criteria on ${story.code}.",
                            recommendedStakeholder = StakeholderPersona.QA_TESTER
                        )
                    )
                }
                if (!hasEnoughAc) {
                    unmet.add(
                        StageGateRequirement(
                            id = "gate_story_ac",
                            title = "Complete Acceptance Criteria (${story.acceptanceCriteria.size}/$MIN_ACCEPTANCE_CRITERIA)",
                            detail = "${story.code} must have at least $MIN_ACCEPTANCE_CRITERIA documented Acceptance Criteria for Definition of Done.",
                            isMet = false,
                            action = GovernanceAction.EDIT_ACCEPTANCE_CRITERIA,
                            actionLabel = "Add AC to ${story.code}",
                            whyBlocked = "Definition of Done requires complete, testable acceptance criteria.",
                            missingArtifact = "${MIN_ACCEPTANCE_CRITERIA - story.acceptanceCriteria.size} more Acceptance Criteria on ${story.code}.",
                            howToImprove = "Add testable acceptance criteria to ${story.code} before closing.",
                            recommendedStakeholder = StakeholderPersona.QA_TESTER
                        )
                    )
                }
                "Gate 3: Definition of Done"
            }

            KanbanColumn.BACKLOG -> "Backlog Intake"
        }

        return if (unmet.isEmpty()) {
            StageGateCheckResult(
                isAllowed = true,
                targetColumn = targetColumn,
                stageRuleTitle = ruleTitle,
                summaryReason = "",
                unmetRequirements = emptyList()
            )
        } else {
            val primaryMissing = unmet.first()
            StageGateCheckResult(
                isAllowed = false,
                targetColumn = targetColumn,
                stageRuleTitle = ruleTitle,
                summaryReason = "${primaryMissing.whyBlocked} Missing: ${primaryMissing.missingArtifact}",
                unmetRequirements = unmet
            )
        }
    }
}
