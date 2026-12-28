package com.example

import com.example.data.model.BAAnalysisEngine
import com.example.data.model.BALifecycleEngine
import com.example.data.model.BALifecyclePhase
import com.example.data.model.BAProject
import com.example.data.model.ChatMessage
import com.example.data.model.CurrentMissionResolver
import com.example.data.model.KanbanColumn
import com.example.data.model.MessageSender
import com.example.data.model.MissionDestination
import com.example.data.model.MoSCoWPriority
import com.example.data.model.ProjectAnalysisWorkspace
import com.example.data.model.ProjectDifficulty
import com.example.data.model.QuizAttempt
import com.example.data.model.RequirementHistoryEntry
import com.example.data.model.RequirementReviewStatus
import com.example.data.model.StakeholderPersona
import com.example.data.model.StoryPriority
import com.example.data.model.UserStory
import com.example.ui.BAQuestRoutes
import com.example.ui.BAQuestTab
import com.example.ui.components.DrawerGroupId
import com.example.ui.components.DrawerNavigationCatalog
import com.example.ui.components.RequirementPresentationFormatter
import com.example.ui.components.RequirementPriorityLevel
import com.example.ui.components.RequirementsUiDefaults
import com.example.ui.screens.ChatLayoutDefaults
import com.example.ui.screens.HomeMissionDefaults
import com.example.ui.screens.HomeMissionPresentationFormatter
import com.example.ui.screens.KanbanCardFormatter
import com.example.ui.screens.KanbanUiDefaults
import com.example.ui.screens.LifecycleStudioDefaults
import com.example.ui.screens.LifecycleStepEvidenceFormatter
import com.example.ui.screens.WorkspaceCategory
import com.example.ui.screens.WorkspaceCategoryCatalog
import com.example.viewmodel.BAQuestUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 2 Navigation & UI/UX unit tests:
 * - CurrentMissionResolver progression from Empty -> Discovery (BUG-001) -> Decision Log -> Baseline Approval -> Delivery -> Quiz
 * - Workplace Inbox Preview dynamic alert generation
 */
class NavigationAndMissionPhase2Test {

    private fun sampleProject(
        chatsByPersona: Map<String, List<ChatMessage>> = emptyMap(),
        roundtableMessages: List<ChatMessage> = emptyList(),
        workspace: ProjectAnalysisWorkspace = ProjectAnalysisWorkspace(),
        storyColumn: KanbanColumn = KanbanColumn.BACKLOG
    ): BAProject = BAProject(
        id = "phase2-proj-1",
        title = "Clinic Check-In Speedup",
        companyName = "CareFirst Health",
        domain = "HealthTech",
        summary = "Patients wait over 15 minutes during morning intake.",
        businessGoal = "Reduce check-in wait time below 3 minutes",
        constraints = listOf("HIPAA privacy compliance", "Existing tablet kiosks"),
        keyMetrics = listOf("Check-in duration < 3 mins"),
        userStories = listOf(
            UserStory(
                id = "s1",
                code = "US-01",
                title = "Self-Service QR Check-In",
                description = "As a patient, I want to scan a QR code at arrival.",
                acceptanceCriteria = listOf(
                    "Given valid appointment QR, When scanned, Then mark patient arrived",
                    "Given expired QR, When scanned, Then prompt front-desk check-in"
                ),
                priority = StoryPriority.HIGH,
                storyPoints = 5,
                column = storyColumn
            )
        ),
        chatsByPersona = chatsByPersona,
        roundtableMessages = roundtableMessages,
        analysisWorkspace = workspace
    )

    @Test
    fun emptyProject_resolvesOnboardingMissionAndEmptyInbox() {
        val mission = CurrentMissionResolver.resolveMission(null)
        val inbox = CurrentMissionResolver.buildInboxPreview(null)

        assertEquals(MissionDestination.START_NEW_PROJECT, mission.destination)
        assertTrue(inbox.isEmpty())
    }

    @Test
    fun freshProject_guidesStakeholderDiscoveryBeforeBaselineApproval() {
        val fresh = sampleProject()
        val mission = CurrentMissionResolver.resolveMission(fresh)
        val inbox = CurrentMissionResolver.buildInboxPreview(fresh)

        // Enforces BUG-001: never tells user to approve requirements before interviewing stakeholders
        assertEquals(MissionDestination.STAKEHOLDER_CHAT, mission.destination)
        assertEquals(StakeholderPersona.BUSINESS_STAKEHOLDER, mission.targetPersona)
        assertTrue(inbox.isNotEmpty())
        assertTrue(inbox.any { it.destination == MissionDestination.STAKEHOLDER_CHAT })
    }

    @Test
    fun afterDiscoveryWithoutPinnedDecision_guidesMeetingLogDecisionPinning() {
        val afterChat = sampleProject(
            chatsByPersona = mapOf(
                StakeholderPersona.BUSINESS_STAKEHOLDER.name to listOf(
                    ChatMessage(
                        sender = MessageSender.STAKEHOLDER,
                        personaKey = StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                        text = "Morning queue spikes between 8:00 and 9:30 AM.",
                        isDecisionPinned = false
                    )
                )
            )
        )
        val mission = CurrentMissionResolver.resolveMission(afterChat)
        assertEquals(MissionDestination.MEETING_LOG, mission.destination)
    }

    @Test
    fun afterDiscoveryAndPinnedDecision_guidesRequirementsBaselineApproval() {
        val readyForBaseline = sampleProject(
            chatsByPersona = mapOf(
                StakeholderPersona.BUSINESS_STAKEHOLDER.name to listOf(
                    ChatMessage(
                        sender = MessageSender.STAKEHOLDER,
                        personaKey = StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                        text = "Target is under 3 minutes per patient.",
                        isDecisionPinned = true
                    )
                )
            )
        )
        val mission = CurrentMissionResolver.resolveMission(readyForBaseline)
        assertEquals(MissionDestination.ANALYSIS_WORKBENCH, mission.destination)
    }

    @Test
    fun afterBaselineAndLifecycleAndDevAlign_guidesKanbanAndFinallyQuiz() {
        val allSteps = BALifecycleEngine.buildStepsForProject(sampleProject()).map { it.id }
        val inDelivery = sampleProject(
            chatsByPersona = mapOf(
                StakeholderPersona.BUSINESS_STAKEHOLDER.name to listOf(
                    ChatMessage(
                        sender = MessageSender.STAKEHOLDER,
                        personaKey = StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                        text = "Approved target.",
                        isDecisionPinned = true
                    )
                ),
                StakeholderPersona.SOFTWARE_DEVELOPER.name to listOf(
                    ChatMessage(
                        sender = MessageSender.STAKEHOLDER,
                        personaKey = StakeholderPersona.SOFTWARE_DEVELOPER.name,
                        text = "Kiosk API supports QR scanning."
                    )
                )
            ),
            workspace = ProjectAnalysisWorkspace(
                isRequirementsConfirmed = true,
                completedLifecycleSteps = allSteps
            ),
            storyColumn = KanbanColumn.IN_PROGRESS
        )

        val deliveryMission = CurrentMissionResolver.resolveMission(inDelivery)
        assertEquals(MissionDestination.KANBAN_BOARD, deliveryMission.destination)

        val completed = inDelivery.copy(
            userStories = inDelivery.userStories.map { it.copy(column = KanbanColumn.DONE) }
        )
        val finalMission = CurrentMissionResolver.resolveMission(completed)
        assertEquals(MissionDestination.QUIZ, finalMission.destination)
    }

    @Test
    fun navigationDrawerCatalog_organizesOnlyImplementedDestinationsIntoLogicalGroups() {
        val allSpecs = DrawerNavigationCatalog.destinations
        // Every non-null route must exist in BAQuestApp NavHost and never duplicate bottom-nav primary tabs
        val drawerRoutes = allSpecs.mapNotNull { it.route }
        assertTrue(drawerRoutes.all { it in BAQuestRoutes.allRegisteredRoutes })
        assertTrue(drawerRoutes.none { it in BAQuestRoutes.primaryTabRoutes })
        assertEquals(drawerRoutes.size, drawerRoutes.toSet().size)
        assertEquals(allSpecs.size, allSpecs.map { it.testTag }.toSet().size)

        // Organized secondary destinations & groups (no bottom-nav duplication; AI Mentor consolidated)
        assertEquals(
            setOf("meeting_log", "project_history"),
            DrawerNavigationCatalog.destinationsFor(DrawerGroupId.WORKSPACE).map { it.id }.toSet()
        )
        assertEquals(
            setOf("ba_lifecycle", "quiz", "ai_mentor"),
            DrawerNavigationCatalog.destinationsFor(DrawerGroupId.LEARNING).map { it.id }.toSet()
        )
        assertEquals(
            setOf("job_ready_roadmap", "profile", "badges"),
            DrawerNavigationCatalog.destinationsFor(DrawerGroupId.CAREER).map { it.id }.toSet()
        )
        assertEquals(
            setOf("settings", "theme_toggle"),
            DrawerNavigationCatalog.destinationsFor(DrawerGroupId.SETTINGS).map { it.id }.toSet()
        )

        assertEquals(DrawerGroupId.WORKSPACE, DrawerNavigationCatalog.groupForRoute(BAQuestRoutes.MEETING_LOG))
        assertEquals(DrawerGroupId.WORKSPACE, DrawerNavigationCatalog.groupForRoute(BAQuestRoutes.PROJECT_HISTORY))
        assertEquals(DrawerGroupId.LEARNING, DrawerNavigationCatalog.groupForRoute(BAQuestRoutes.LIFECYCLE))
        assertEquals(DrawerGroupId.LEARNING, DrawerNavigationCatalog.groupForRoute(BAQuestRoutes.QUIZ))
        assertEquals(DrawerGroupId.LEARNING, DrawerNavigationCatalog.groupForRoute(BAQuestRoutes.ASSISTANT))
        assertEquals(DrawerGroupId.CAREER, DrawerNavigationCatalog.groupForRoute(BAQuestRoutes.ROADMAP))
        assertEquals(DrawerGroupId.CAREER, DrawerNavigationCatalog.groupForRoute(BAQuestRoutes.PROFILE))
        assertEquals(DrawerGroupId.CAREER, DrawerNavigationCatalog.groupForRoute(BAQuestRoutes.BADGES))
        assertEquals(DrawerGroupId.SETTINGS, DrawerNavigationCatalog.groupForRoute(BAQuestRoutes.SETTINGS))
    }

    @Test
    fun bottomNavigation_isSimplifiedToFourTabs_andQuizProfileMeetingLogRoutesStayValid() {
        // Task 2.4: Bottom navigation strictly contains Home, Workspace, Chat, and Kanban
        assertEquals(
            listOf(
                BAQuestRoutes.HOME,
                BAQuestRoutes.WORKSPACE,
                BAQuestRoutes.CHAT,
                BAQuestRoutes.KANBAN
            ),
            BAQuestTab.entries.map { it.route }
        )
        assertEquals(4, BAQuestRoutes.primaryTabRoutes.size)

        // AI Quiz and Profile moved to drawer (not bottom tabs), while registered as routes
        assertFalse(BAQuestRoutes.QUIZ in BAQuestRoutes.primaryTabRoutes)
        assertFalse(BAQuestRoutes.PROFILE in BAQuestRoutes.primaryTabRoutes)
        assertTrue(BAQuestRoutes.QUIZ in BAQuestRoutes.secondaryRoutes)
        assertTrue(BAQuestRoutes.PROFILE in BAQuestRoutes.secondaryRoutes)
        assertTrue(BAQuestRoutes.MEETING_LOG in BAQuestRoutes.secondaryRoutes)

        // Both Quiz and Profile remain reachable via DrawerNavigationCatalog
        val drawerRoutes = DrawerNavigationCatalog.destinations.mapNotNull { it.route }.toSet()
        assertTrue(BAQuestRoutes.QUIZ in drawerRoutes)
        assertTrue(BAQuestRoutes.PROFILE in drawerRoutes)
        assertTrue(BAQuestRoutes.MEETING_LOG in drawerRoutes)
    }

    @Test
    fun roadmapRoute_isRegisteredAsSecondaryRouteOnly_andPreservesFourPrimaryTabs() {
        assertEquals(4, BAQuestRoutes.primaryTabRoutes.size)
        assertEquals(
            listOf("home", "workspace", "chat", "kanban"),
            BAQuestRoutes.primaryTabRoutes
        )
        assertEquals("job_ready_roadmap", BAQuestRoutes.ROADMAP)
        assertFalse(BAQuestRoutes.ROADMAP in BAQuestRoutes.primaryTabRoutes)
        assertTrue(BAQuestRoutes.ROADMAP in BAQuestRoutes.secondaryRoutes)
        assertTrue(BAQuestRoutes.ROADMAP in BAQuestRoutes.allRegisteredRoutes)

        assertEquals("guided_discovery", BAQuestRoutes.GUIDED_DISCOVERY)
        assertFalse(BAQuestRoutes.GUIDED_DISCOVERY in BAQuestRoutes.primaryTabRoutes)
        assertTrue(BAQuestRoutes.GUIDED_DISCOVERY in BAQuestRoutes.secondaryRoutes)
        assertTrue(BAQuestRoutes.GUIDED_DISCOVERY in BAQuestRoutes.allRegisteredRoutes)

        assertEquals("guided_travel_case", BAQuestRoutes.GUIDED_TRAVEL_CASE)
        assertFalse(BAQuestRoutes.GUIDED_TRAVEL_CASE in BAQuestRoutes.primaryTabRoutes)
        assertTrue(BAQuestRoutes.GUIDED_TRAVEL_CASE in BAQuestRoutes.secondaryRoutes)
        assertTrue(BAQuestRoutes.GUIDED_TRAVEL_CASE in BAQuestRoutes.allRegisteredRoutes)

        // Secondary routes have no duplicates and do not overlap primary tabs
        assertEquals(BAQuestRoutes.secondaryRoutes.size, BAQuestRoutes.secondaryRoutes.distinct().size)
        assertTrue(BAQuestRoutes.AI_SCENARIO_GENERATOR in BAQuestRoutes.secondaryRoutes)
        assertFalse(BAQuestRoutes.AI_SCENARIO_GENERATOR in BAQuestRoutes.primaryTabRoutes)
        assertTrue(BAQuestRoutes.REUSABLE_SCENARIO in BAQuestRoutes.secondaryRoutes)
        assertFalse(BAQuestRoutes.REUSABLE_SCENARIO in BAQuestRoutes.primaryTabRoutes)
        assertEquals(13, BAQuestRoutes.secondaryRoutes.size)
        assertEquals(
            BAQuestRoutes.primaryTabRoutes.size + BAQuestRoutes.secondaryRoutes.size,
            BAQuestRoutes.allRegisteredRoutes.size
        )
    }

    @Test
    fun drawerCatalog_includesSingleRoadmapItemInCareerGroup_andConsolidatedAiMentorInLearningGroup() {
        val roadmapEntries = DrawerNavigationCatalog.destinations.filter {
            it.route == BAQuestRoutes.ROADMAP
        }
        assertEquals(1, roadmapEntries.size)
        val roadmapEntry = roadmapEntries.first()
        assertEquals(DrawerGroupId.CAREER, roadmapEntry.group)
        assertEquals("job_ready_roadmap", roadmapEntry.id)
        assertEquals("drawer_item_roadmap", roadmapEntry.testTag)

        // Drawer group order: Main Workspace -> Learning & Practice -> My Career -> Settings & Support
        assertEquals(
            listOf(
                DrawerGroupId.WORKSPACE,
                DrawerGroupId.LEARNING,
                DrawerGroupId.CAREER,
                DrawerGroupId.SETTINGS
            ),
            DrawerGroupId.entries
        )
        assertEquals(
            listOf("ba_lifecycle", "quiz", "ai_mentor"),
            DrawerNavigationCatalog.destinationsFor(DrawerGroupId.LEARNING).map { it.id }
        )
        assertEquals(
            BAQuestRoutes.ASSISTANT,
            DrawerNavigationCatalog.destinationsFor(DrawerGroupId.LEARNING)
                .first { it.id == "ai_mentor" }.route
        )
        assertEquals(
            listOf("job_ready_roadmap", "profile", "badges"),
            DrawerNavigationCatalog.destinationsFor(DrawerGroupId.CAREER).map { it.id }
        )

        // Primary tabs unchanged and no duplicate drawer or route entries
        assertEquals(listOf("home", "workspace", "chat", "kanban"), BAQuestRoutes.primaryTabRoutes)
        assertFalse(BAQuestRoutes.ROADMAP in BAQuestRoutes.primaryTabRoutes)
        assertTrue(BAQuestRoutes.ROADMAP in BAQuestRoutes.secondaryRoutes)
        assertTrue(BAQuestRoutes.primaryTabRoutes.toSet().intersect(BAQuestRoutes.secondaryRoutes).isEmpty())

        val drawerRoutes = DrawerNavigationCatalog.destinations.mapNotNull { it.route }
        assertTrue(drawerRoutes.none { it in BAQuestRoutes.primaryTabRoutes })
        assertEquals(drawerRoutes.size, drawerRoutes.toSet().size)
    }

    @Test
    fun selectedProjectContext_isRetainedAcrossSecondaryUiUpdates() {
        val projectOne = sampleProject().copy(id = "proj-1", title = "Project One")
        val projectTwo = sampleProject().copy(id = "proj-2", title = "Project Two")

        val state = BAQuestUiState(
            projects = listOf(projectOne, projectTwo),
            activeProjectId = "proj-2"
        )
        assertEquals("proj-2", state.activeProject?.id)
        assertEquals("proj-2", state.activeAssistantScopeKey)

        // Simulates secondary screen / drawer actions (quiz, confusion helper, theme/toast)
        val afterSecondaryChanges = state.copy(
            showConfusionHelper = true,
            toastMessage = "Opened Quiz",
            selectedPersona = StakeholderPersona.QA_TESTER
        )
        assertEquals("proj-2", afterSecondaryChanges.activeProject?.id)
        assertEquals("proj-2", afterSecondaryChanges.activeAssistantScopeKey)
    }

    @Test
    fun resolveMission_resolvesAdaptiveLifecyclePreDeliveryAndDomainScalePostDeliverySteps() {
        val enterpriseProject = sampleProject(
            chatsByPersona = mapOf(
                StakeholderPersona.BUSINESS_STAKEHOLDER.name to listOf(
                    ChatMessage(
                        sender = MessageSender.STAKEHOLDER,
                        personaKey = StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                        text = "Goal confirmed.",
                        isDecisionPinned = true
                    )
                )
            ),
            workspace = ProjectAnalysisWorkspace(isRequirementsConfirmed = true)
        ).copy(
            domain = "Fintech",
            difficultyTier = ProjectDifficulty.ENTERPRISE.tier,
            difficultyLabel = ProjectDifficulty.ENTERPRISE.label
        )

        val steps = BALifecycleEngine.buildStepsForProject(enterpriseProject)
        // Fresh baseline approval -> guides first incomplete pre-delivery BA lifecycle step (1.1)
        val firstLifecycleMission = CurrentMissionResolver.resolveMission(enterpriseProject)
        assertEquals(MissionDestination.LIFECYCLE_STUDIO, firstLifecycleMission.destination)
        assertEquals(steps.first().title, firstLifecycleMission.title)
        assertTrue(firstLifecycleMission.phaseLabel.contains("1/${BALifecycleEngine.activePhasesForProject(enterpriseProject).size}"))

        // Complete all pre-delivery phases (1–4); Phase 5+ still pending & story in IN_PROGRESS -> engineering / Kanban delivery
        val preDeliveryDoneIds = steps
            .filter { it.phase.phaseNumber < BALifecyclePhase.AGILE_SCRUM_EXECUTION.phaseNumber }
            .map { it.id }
        val deliveryProject = enterpriseProject.copy(
            analysisWorkspace = enterpriseProject.analysisWorkspace.copy(
                completedLifecycleSteps = preDeliveryDoneIds
            ),
            userStories = enterpriseProject.userStories.map { it.copy(column = KanbanColumn.IN_PROGRESS) }
        )
        val devAlignMission = CurrentMissionResolver.resolveMission(deliveryProject)
        assertEquals(MissionDestination.STAKEHOLDER_CHAT, devAlignMission.destination)
        assertEquals(StakeholderPersona.SOFTWARE_DEVELOPER, devAlignMission.targetPersona)

        // Once stories are Done, post-delivery adaptive phases (including Phase 7 Domain & Phase 8 Enterprise Scale) surface dynamically
        val postDeliveryPendingPhase8 = steps
            .filter { it.phase != BALifecyclePhase.ENTERPRISE_SCALE_GOVERNANCE }
            .map { it.id }
        val phase8Step = steps.first { it.phase == BALifecyclePhase.ENTERPRISE_SCALE_GOVERNANCE }
        val readyForPhase8 = deliveryProject.copy(
            userStories = deliveryProject.userStories.map { it.copy(column = KanbanColumn.DONE) },
            analysisWorkspace = deliveryProject.analysisWorkspace.copy(
                completedLifecycleSteps = postDeliveryPendingPhase8
            )
        )
        val phase8Mission = CurrentMissionResolver.resolveMission(readyForPhase8)
        assertEquals(MissionDestination.LIFECYCLE_STUDIO, phase8Mission.destination)
        assertEquals(phase8Step.title, phase8Mission.title)
        assertTrue(phase8Mission.phaseLabel.contains("Phase 8"))
    }

    @Test
    fun resolveMission_routesQaReviewStoryToQaSignOff_andGraduatesAfterHighQuizScore() {
        val allSteps = BALifecycleEngine.buildStepsForProject(sampleProject()).map { it.id }
        val awaitingQa = sampleProject(
            chatsByPersona = mapOf(
                StakeholderPersona.BUSINESS_STAKEHOLDER.name to listOf(
                    ChatMessage(
                        sender = MessageSender.STAKEHOLDER,
                        personaKey = StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                        text = "Scope approved.",
                        isDecisionPinned = true
                    )
                ),
                StakeholderPersona.SOFTWARE_DEVELOPER.name to listOf(
                    ChatMessage(
                        sender = MessageSender.STAKEHOLDER,
                        personaKey = StakeholderPersona.SOFTWARE_DEVELOPER.name,
                        text = "API contract verified."
                    )
                )
            ),
            workspace = ProjectAnalysisWorkspace(
                isRequirementsConfirmed = true,
                completedLifecycleSteps = allSteps
            ),
            storyColumn = KanbanColumn.QA_REVIEW
        )

        val qaMission = CurrentMissionResolver.resolveMission(awaitingQa)
        assertEquals(MissionDestination.STAKEHOLDER_CHAT, qaMission.destination)
        assertEquals(StakeholderPersona.QA_TESTER, qaMission.targetPersona)

        // Story Done + all lifecycle complete: low quiz score (<80%) asks for retake; >=80% graduates to next simulation
        val finishedProject = awaitingQa.copy(
            userStories = awaitingQa.userStories.map { it.copy(column = KanbanColumn.DONE) }
        )
        val lowScoreAttempt = listOf(
            QuizAttempt(
                id = "q1",
                projectId = finishedProject.id,
                projectTitle = finishedProject.title,
                score = 2,
                totalQuestions = 5,
                xpEarned = 20
            )
        )
        val retakeMission = CurrentMissionResolver.resolveMission(finishedProject, lowScoreAttempt)
        assertEquals(MissionDestination.QUIZ, retakeMission.destination)

        val highScoreAttempt = listOf(
            QuizAttempt(
                id = "q2",
                projectId = finishedProject.id,
                projectTitle = finishedProject.title,
                score = 5,
                totalQuestions = 5,
                xpEarned = 80
            )
        )
        val graduatedMission = CurrentMissionResolver.resolveMission(finishedProject, highScoreAttempt)
        assertEquals(MissionDestination.START_NEW_PROJECT, graduatedMission.destination)
    }

    @Test
    fun activeMissionSteps_exposeContinueMissionCtaAndPreserveInboxAlerts() {
        val active = sampleProject()
        val mission = CurrentMissionResolver.resolveMission(active)
        val alerts = CurrentMissionResolver.buildInboxPreview(active)

        assertEquals("Continue Mission", mission.ctaLabel)
        assertTrue(mission.expectedDeliverable.isNotBlank())
        assertTrue(alerts.isNotEmpty())
    }

    @Test
    fun workspaceCategoryCatalog_organizesExistingFeaturesIntoSixCategories() {
        val categories = WorkspaceCategory.entries
        assertEquals(
            listOf("Analysis", "Requirements", "Stakeholders", "Documentation", "Governance", "Delivery"),
            categories.map { it.title }
        )
        categories.forEach { category ->
            assertTrue(
                "Category ${category.title} should have at least one existing destination",
                WorkspaceCategoryCatalog.featuresFor(category).isNotEmpty()
            )
        }
        val entries = WorkspaceCategoryCatalog.entries
        assertEquals(entries.size, entries.map { it.id }.toSet().size)
        assertEquals(entries.size, entries.map { it.testTag }.toSet().size)
    }

    @Test
    fun chatLayoutDefaults_collapseSecondaryPanelsByDefault_andEnforceAccessibleInputTargets() {
        assertFalse(ChatLayoutDefaults.BEHAVIORAL_PROFILE_EXPANDED_BY_DEFAULT)
        assertFalse(ChatLayoutDefaults.COLLABORATION_SCORES_EXPANDED_BY_DEFAULT)
        assertFalse(ChatLayoutDefaults.SUGGESTED_QUESTIONS_EXPANDED_BY_DEFAULT)
        assertFalse(ChatLayoutDefaults.ROUNDTABLE_TABLE_EXPANDED_BY_DEFAULT)
        assertTrue(ChatLayoutDefaults.INPUT_ACTION_MIN_TOUCH_TARGET_DP >= 48)
    }

    @Test
    fun requirementPresentationFormatter_buildsConciseSummariesPriorityStatusAndExpandableDetails() {
        assertFalse(RequirementsUiDefaults.DETAILS_EXPANDED_BY_DEFAULT)
        assertTrue(RequirementsUiDefaults.ACTION_MIN_TOUCH_TARGET_DP >= 48)

        val longText = "Patients currently wait over 15 minutes during morning intake because receptionists " +
            "manually re-enter insurance and triage details across three disconnected legacy forms before check-in."
        val summary = RequirementPresentationFormatter.conciseSummary(longText, maxChars = 80)
        assertTrue(summary.length <= 80)
        assertTrue(summary.endsWith("…"))

        val project = sampleProject(
            workspace = ProjectAnalysisWorkspace(
                requirementStatuses = mapOf(
                    "goal" to RequirementReviewStatus.VALIDATED,
                    "story_US-01" to RequirementReviewStatus.NEEDS_CLARIFICATION
                ),
                storyMoscowRatings = mapOf("US-01" to MoSCoWPriority.MUST_HAVE),
                requirementHistory = listOf(
                    RequirementHistoryEntry(
                        requirementId = "story_US-01",
                        previousStatus = "PENDING",
                        newStatus = "NEEDS_CLARIFICATION",
                        version = 1,
                        timestampMillis = 1000L
                    )
                )
            )
        )
        val items = BAAnalysisEngine.buildRequirementItems(project)
        val goalItem = items.first { it.id == "goal" }
        val constraintItem = items.first { it.id == "constraint_0" }
        val storyItem = items.first { it.id == "story_US-01" }

        val goalDisplay = RequirementPresentationFormatter.summarize(
            goalItem,
            project,
            RequirementReviewStatus.VALIDATED
        )
        assertEquals("Stakeholder Validated", goalDisplay.statusLabel)
        assertEquals("Core Objective", goalDisplay.priorityLabel)
        assertEquals(RequirementPriorityLevel.HIGH, goalDisplay.priorityLevel)
        assertEquals(project.keyMetrics, goalDisplay.keyMetrics)
        assertTrue(goalDisplay.hasExpandableDetails)

        val constraintDisplay = RequirementPresentationFormatter.summarize(
            constraintItem,
            project,
            RequirementReviewStatus.PENDING
        )
        assertEquals("Pending Review", constraintDisplay.statusLabel)
        assertEquals("Mandatory", constraintDisplay.priorityLabel)

        val storyDisplay = RequirementPresentationFormatter.summarize(
            storyItem,
            project,
            RequirementReviewStatus.NEEDS_CLARIFICATION
        )
        assertEquals("Needs Clarification", storyDisplay.statusLabel)
        assertEquals("Must Have", storyDisplay.priorityLabel)
        assertEquals(RequirementPriorityLevel.HIGH, storyDisplay.priorityLevel)
        assertEquals(2, storyDisplay.acceptanceCriteria.size)
        assertEquals(5, storyDisplay.storyPoints)
        assertEquals("Backlog", storyDisplay.storyColumnLabel)
        assertEquals(1, storyDisplay.historyEntries.size)
    }

    @Test
    fun lifecycleStudioDefaults_collapseRoadmapAndCompletedTasks_andSummarizeEvidence() {
        assertFalse(LifecycleStudioDefaults.ROADMAP_EXPANDED_BY_DEFAULT)
        assertFalse(LifecycleStudioDefaults.COMPLETED_TASKS_EXPANDED_BY_DEFAULT)
        assertTrue(LifecycleStudioDefaults.MIN_TOUCH_TARGET_DP >= 48)

        val project = sampleProject()
        val steps = BALifecycleEngine.buildStepsForProject(project)
        val firstStep = steps.first()
        val bestOptionIdx = firstStep.decisionChallenge.options.indexOfFirst { it.isBestBaChoice }

        val pendingEvidence = LifecycleStepEvidenceFormatter.summarize(
            step = firstStep,
            chosenOptionIndex = null,
            savedNote = "",
            labData = emptyMap()
        )
        assertEquals(firstStep.deliverableOutput, pendingEvidence.deliverable)
        assertFalse(pendingEvidence.isDecisionDone)
        assertFalse(pendingEvidence.isNoteSaved)

        val completedEvidence = LifecycleStepEvidenceFormatter.summarize(
            step = firstStep,
            chosenOptionIndex = bestOptionIdx,
            savedNote = "Stakeholder bottlenecks verified on 8 AM intake.",
            labData = mapOf("chk_${firstStep.id}_0" to "1")
        )
        assertTrue(completedEvidence.isDecisionDone)
        assertTrue(completedEvidence.isBestDecision)
        assertTrue(completedEvidence.isNoteSaved)
        assertTrue(completedEvidence.decisionStatus.contains("XP"))
    }

    @Test
    fun kanbanCardFormatter_displaysMetadataAcceptanceCriteriaAndActionableGateExplanations() {
        assertFalse(KanbanUiDefaults.CARD_DETAILS_EXPANDED_BY_DEFAULT)
        assertTrue(KanbanUiDefaults.MIN_TOUCH_TARGET_DP >= 48)

        val blockedProject = sampleProject()
        val blockedStory = blockedProject.userStories.first()
        val blockedCard = KanbanCardFormatter.format(blockedProject, blockedStory)

        assertEquals("US-01", blockedCard.storyId)
        assertEquals("Self-Service QR Check-In", blockedCard.title)
        assertEquals("Backlog", blockedCard.statusLabel)
        assertEquals(StoryPriority.HIGH, blockedCard.priority)
        assertEquals(5, blockedCard.storyPoints)
        assertEquals(2, blockedCard.acceptanceCriteria.size)
        assertTrue(blockedCard.isNextStageLocked)
        assertTrue(blockedCard.unmetRequirements.isNotEmpty())
        assertTrue(blockedCard.unmetRequirements.first().whyBlocked.isNotBlank())
        assertTrue(blockedCard.unmetRequirements.first().missingArtifact.isNotBlank())
        assertTrue(blockedCard.unmetRequirements.first().howToImprove.isNotBlank())

        val unlockedProject = sampleProject(
            chatsByPersona = mapOf(
                StakeholderPersona.BUSINESS_STAKEHOLDER.name to listOf(
                    ChatMessage(
                        sender = MessageSender.STAKEHOLDER,
                        personaKey = StakeholderPersona.BUSINESS_STAKEHOLDER.name,
                        text = "Target is under 3 minutes."
                    )
                )
            )
        )
        val readyCard = KanbanCardFormatter.format(unlockedProject, unlockedProject.userStories.first())
        assertFalse(readyCard.isNextStageLocked)
        assertTrue(readyCard.unmetRequirements.isEmpty())
        assertEquals("Gate Ready", readyCard.gateBadgeLabel)

        val doneProject = unlockedProject.copy(
            userStories = unlockedProject.userStories.map { it.copy(column = KanbanColumn.DONE) }
        )
        val doneCard = KanbanCardFormatter.format(doneProject, doneProject.userStories.first())
        assertTrue(doneCard.isDone)
        assertEquals("Verified", doneCard.gateBadgeLabel)
        assertEquals("Definition of Done Verified", doneCard.gateExplanationTitle)
    }

    @Test
    fun guestModeUiState_preservesLocalSessionDefaultsAndRequiresNoGoogleUid() {
        val defaultState = BAQuestUiState()
        assertFalse(defaultState.isGuestMode)
        assertEquals("", defaultState.currentUserId)

        val guestProject = sampleProject()
        val guestState = BAQuestUiState(
            currentUserId = "",
            isGuestMode = true,
            userDisplayName = "Guest BA",
            userEmail = null,
            userPhotoUrl = null,
            isCloudSynced = false,
            projects = listOf(guestProject),
            activeProjectId = guestProject.id,
            totalXp = 120
        )

        assertTrue(guestState.isGuestMode)
        assertFalse(guestState.isCloudSynced)
        assertEquals("Guest BA", guestState.userDisplayName)
        assertEquals(guestProject.id, guestState.activeProject?.id)
        assertEquals(120, guestState.totalXp)
    }

    @Test
    fun homeMissionPresentationFormatter_simplifiesActionAndSurfacesExpandableSupportingInfo() {
        assertFalse(HomeMissionDefaults.MISSION_DETAILS_EXPANDED_BY_DEFAULT)

        val fresh = sampleProject()
        val mission = CurrentMissionResolver.resolveMission(fresh)
        val summary = HomeMissionPresentationFormatter.summarize(mission)

        assertTrue(summary.conciseAction.length <= HomeMissionDefaults.CONCISE_ACTION_MAX_CHARS)
        assertTrue(summary.conciseAction.isNotBlank())
        assertTrue(summary.hasSupportingDetails)
        assertEquals("Continue Mission", mission.ctaLabel)
        assertEquals(MissionDestination.STAKEHOLDER_CHAT, mission.destination)
    }
}
