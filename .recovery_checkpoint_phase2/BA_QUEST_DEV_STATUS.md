# BA Quest — Development Status Checkpoint

*Permanent Product Specification*: `public/assets/aistudio/BA_Quest_Master_Development_Prompt_6152d00d.pdf`  
*Protocol*: Controlled Incremental Development (1 small task per session; stop and report after each task).  
*Note*: The **7 Software Development Phases** below are distinct from the **Learner's Adaptive BA Lifecycle** (6 core BA phases + dynamic domain/scale-specific phases inside `BALifecycleEngine`).

---

## Current Status
- **Current Software Development Phase**: Master Prompt Phase 1 — Correctness, Alignment & Discovery Funnel Redesign (**Completed**)
- **Current Task**: Phase 1 Complete — **Awaiting User Approval for Phase 2** (Offline Travel Booking Case, Modelling, Requirements, Adaptive Change, UAT, Results & AI Generation)
- **Last Updated**: 2026-12-27

---

## Seven-Phase Software Development Roadmap
1. **Phase 1 — Core Foundation**: **Completed**
2. **Phase 2 — Navigation and UI/UX**: **Completed (Tasks 2.1, 2.3–2.12 + Animated Five-Page Onboarding Redesign verified)**
3. **Phase 3 — Realistic BA Workflows**: **Pending**
4. **Phase 4 — Learning and Assessment**: **Pending**
5. **Phase 5 — Virtual Workplace Simulation**: **Pending**
6. **Phase 6 — Portfolio and Career Development**: **Pending**
7. **Phase 7 — Final Quality and Release Readiness**: **Pending**

---

## Completed Tasks
### Phase 1 — Core Foundation
- Unified project progress calculation (`ProjectProgressEngine`) across Home, Workspace, Kanban, Milestones, and Project Summary (`BUG-002`, `BUG-021`).
- Enforced stakeholder discovery before requirements baseline approval (`BUG-001`) and reordered Requirements milestones accordingly.
- Implemented idempotent per-project XP ledger (`ProjectXpLedger`) preventing duplicate XP farming (`BUG-006`).
- Added project/story validation, versioned requirement status history (`RequirementHistoryEntry`), AI reply sanitization, and shared AI project context (`ProjectStateValidator`, `GeminiRepository` — `BUG-003/004/005/008/009/013`).
- Added actionable quality-gate blocker explanations (`BAGovernanceValidator` — `BUG-007`).
- Added delete-project confirmation dialogs (`BUG-011`).
- Preserved backwards-compatible Firestore serialization (12 keys in `analysisWorkspace`, matching deployed `firestore.rules` `size() <= 12`).
- Added Phase 1 regression tests (`CoreFoundationPhase1Test`).

### Phase 2 — Navigation and UI/UX
- **Task 2.1 — Accessible Blue-and-White Material 3 Design System (Verified & Completed)**:
  - Verified and completed `Color.kt` and `Theme.kt` for both Light and Dark Material 3 themes (WCAG 2.1 AA contrast, `surfaceTint = Color.Transparent`, theme-aware `BAQuestExtendedColors` via `MaterialTheme.baQuestColors`).
  - Completed all 15 Material 3 typography slots in `Type.kt` using bundled `InterFontFamily` (`>= 12sp` floor, `BUG-014`) + `BAQuestMonoLabelStyle`, and expanded `DesignTokens.kt`.
  - Added `ThemeDesignSystemPhase2Test.kt` (4/4 passing).
- **Task 2.3 — Material 3 Navigation Drawer & Context-Preserving Navigation (Verified & Completed)**:
  - Refined `BAQuestNavigationDrawer.kt` linked to the hamburger menu (`ModalNavigationDrawer`) with 4 expandable groups (`Main Workspace`, `Learning & Practice`, `Achievements & Portfolio`, `Settings & Support`) saved via `rememberSaveable`.
  - Exposed testable `DrawerNavigationCatalog` verifying only implemented destinations exist (`Home`, `Workspace`, `Stakeholder Chat`, `Kanban & Backlog`, `Meeting Log & Decisions`, `BA Lifecycle Studio`, `AI Quiz`, `AI Project Assistant`, `BA Tips & Next-Step Guide`, `My BA Profile`, `Project History`, `Badges & Achievements`, `Settings`, `Theme Toggle`, plus `Sign Out`).
  - Wired dedicated `project_history` route (`BAQuestApp.kt`) + `focusProjectHistory` auto-scroll (`ProfileScreen.kt`) and Active Project Context indicator in drawer header.
- **Task 2.4 — Simplified 4-Tab Bottom Navigation & Route Preservation (Verified & Completed)**:
  - Formalized `BAQuestRoutes` and `BAQuestTab` in `BAQuestApp.kt`, locking bottom navigation / navigation rail strictly to 4 primary destinations (`Home`, `Workspace`, `Chat`, `Kanban` — `BUG-024`) with `Quiz` and `Profile` routed via the navigation drawer.
  - Verified `Meeting Log & Decision Register` (`meeting_log`) stays directly accessible from `WorkspaceScreen.kt` (under Stakeholders & Documentation and Project Milestones) as well as Chat, Kanban, Home Alerts, and Drawer.
  - Added fallback to `Home` if `navController.popBackStack()` is empty on secondary routes, added `maxLines = 1` / `TextOverflow.Ellipsis` on `NavigationRailItem` labels, and updated remaining stale `"Projects tab"` / `"Go to Projects"` copy in `SharedComponents.kt`, `ProfileScreen.kt`, and `StakeholderPhaseStateMachine.kt` to `"Home"`.
  - Added Task 2.4 unit tests in `NavigationAndMissionPhase2Test.kt` verifying the 4 primary tabs, drawer-only `Quiz` and `Profile` routing, `Meeting Log` route registration, and `activeProject` retention across UI state changes (8/8 passing).
- **Task 2.5 — State-Driven `CurrentMissionResolver` & Adaptive BA Lifecycle Alignment (Verified & Completed)**:
  - Updated `CurrentMissionResolver.kt` to accept `quizAttempts`, evaluate `ProjectProgressEngine.evaluate(project, quizAttempts)` and `BALifecycleEngine.evaluateLifecycleProgress(project)` once without duplicating `BAAnalysisEngine` progress logic, and query `BAGovernanceValidator.evaluateProjectReadiness(project)` for delivery blockers.
  - Replaced hardcoded phase labels and the fixed `lifecycleCompletionPercent < 60` threshold with dynamic phase formatting from `BALifecyclePhase` and `lifecycle.nextStep` resolution across pre-delivery (`phaseNumber < 5`) and post-delivery (`CHANGE_MANAGEMENT`, Domain-Adaptive `DOMAIN_DATA_COMPLIANCE`, and Tier 3+ Scale-Adaptive `ENTERPRISE_SCALE_GOVERNANCE`) BA lifecycle steps.
  - Added QA Review sign-off routing when incomplete stories remain strictly in `QA_REVIEW`, and quiz-score-aware final competency evaluation (`< 80%` recommends retake; `>= 80%` unlocks graduation).
  - Updated `HomeDashboardScreen.kt` and `BAQuestApp.kt` to pass `uiState.quizAttempts` (and `uiState.totalXp`) into `CurrentMissionResolver` and `ProjectProgressEngine.evaluate`, and added 2 targeted tests in `NavigationAndMissionPhase2Test.kt` (10/10 passing).
- **Task 2.6 — Simplified Home Dashboard & Duplicate Removal (Verified & Completed)**:
  - Simplified `HomeDashboardScreen.kt` to show a compact greeting, compact `HomeActiveProjectCard` (clickable to open Workspace, `Switch (N)` chip with 48dp touch target, single unified `Overall Project Progress` indicator), streamlined `HomeCurrentMissionCard` (phase label, title, concise next step, deliverable strip, and primary `Continue Mission` button), and accessible `Start New <Difficulty> Project` secondary CTA.
  - Removed duplicated inline `HomeWorkplaceInboxPreviewCard` from `HomeDashboardScreen.kt` (preserving `CurrentMissionResolver.buildInboxPreview` and `WorkplaceAlertsSheet` via the TopAppBar Alerts button), removed duplicate phase pill from `HomeActiveProjectCard`, and passed `quizAttempts` into `ProjectSwitcherDialog` for consistent progress calculation.
  - Updated `HomeDashboardScreen(...)` call site in `BAQuestApp.kt` and added `activeMissionSteps_exposeContinueMissionCtaAndPreserveInboxAlerts` in `NavigationAndMissionPhase2Test.kt` (11/11 passing).
- **Task 2.7 — Organised 6-Category Workspace Structure (Verified & Completed)**:
  - Reorganised `WorkspaceScreen.kt` into 6 concise categories via `WorkspaceCategory` / `WorkspaceCategoryCatalog`: **Analysis** (`BA Lifecycle Studio`, `BA Analysis, MoSCoW & Risks` tab 1), **Requirements** (`Requirements & Baseline Approval` tab 0), **Stakeholders** (`1:1 Stakeholder Interviews`, `All-Hands Stakeholder Roundtable`), **Documentation** (`Meeting Log & Decision Register`), **Governance** (`BA Quality Gates & Stage Readiness` via `BAGovernanceValidator` + expandable `Project Milestones`), and **Delivery** (`Kanban Backlog & Sprint Board` + expandable `Key Metrics & Backlog Summary`).
  - Preserved all existing functional destinations without introducing new unbuilt BA tools, and added `workspaceCategoryCatalog_organizesExistingFeaturesIntoSixCategories` in `NavigationAndMissionPhase2Test.kt` (12/12 passing).
- **Task 2.8 — Stakeholder Chat Progressive Disclosure & Readability Polish (Verified & Completed)**:
  - Updated `ChatScreen.kt` and `RoundtableComponents.kt` with `ChatLayoutDefaults` so behavioural profiles (`StakeholderBehavioralProfileCard`), tablet sidebar collaboration scores (`ChatTabletSidebar`), `Suggested Questions` (`RecommendedDiscoveryProbesSection`), and the `Roundtable` 2×2 conference seat grid (`StakeholderConferenceTableCard`) start collapsed by default and expand on demand.
  - Simplified 1:1 persona carousel pills (`StakeholderPresenceCard`) and roundtable seats (`TableStakeholderSeat`) to highlight name and voice status while preserving voice previews, `Voice Studio` pitch mixer, TTS playback, speech-to-text mic input, decision pinning, and `BA Mentor` tips/toggle.
  - Improved message readability (`bodyLarge` bubble text, clearer empty-thread prompt, fixed auto-scroll target index) and enforced accessible `48.dp` minimum touch targets on the chat input bar, mic button, and send button; added `chatLayoutDefaults_collapseSecondaryPanelsByDefault_andEnforceAccessibleInputTargets` in `NavigationAndMissionPhase2Test.kt` (13/13 passing).
- **Task 2.9 — Requirements UI Polish & Expandable Details (Verified & Completed)**:
  - Updated `RequirementsAnalysisWorkbench.kt` with `RequirementsUiDefaults` and `RequirementPresentationFormatter` to render concise requirement summaries (`<= 120` chars when collapsed), clear priority badges (`Core Objective`, `Mandatory`, MoSCoW rating, or `UserStory.priority`), and theme-aware status pills (`MaterialTheme.baQuestColors`).
  - Added collapsed-by-default expandable full details (`AnimatedVisibility`) for both Tab 0 requirement cards (full specification, story points/stage, acceptance criteria, key metrics, stakeholder owner & verification check, and recent status history) and Tab 1 MoSCoW story cards, with `48.dp` minimum touch targets and zero database or requirement-creation changes.
  - Preserved all Phase 1 approval rules (`BAAnalysisEngine.evaluateProgress`, stakeholder discovery gate before baseline confirmation, `confirm_requirements_baseline_button` gating) and added `requirementPresentationFormatter_buildsConciseSummariesPriorityStatusAndExpandableDetails` in `NavigationAndMissionPhase2Test.kt` (14/14 passing).
- **Task 2.10 — Adaptive BA Lifecycle Studio UI Focus & Expandable Roadmap/Completed Tasks (Verified & Completed)**:
  - Refactored `BALifecycleStudioScreen.kt` around a compact `CompactLifecycleFocusHeader` (current project, progress %, XP, current phase, and quick `Next` jump chip) and a structured `ActiveStepWorkspaceCard` presenting **Current Phase & Task**, **Instructions**, **Evidence & Deliverable** (`LifecycleStepEvidenceFormatter` tracking Decision Challenge, Interactive Lab, and BA Reflection readiness), and the **Primary Action** CTA (`Complete Task (+XP)` / `Continue to Next Task`).
  - Moved the full multi-phase journey ribbon and step chips into `ExpandableLifecycleRoadmapCard` and moved completed steps into `ExpandableCompletedTasksCard` (both collapsed by default via `LifecycleStudioDefaults` with `48.dp` touch targets), preserving all 6 core + Phase 7 domain + Phase 8 enterprise lifecycle steps, all 12 interactive micro-labs, stakeholder/workspace redirects, and XP awards.
  - Added `lifecycleStudioDefaults_collapseRoadmapAndCompletedTasks_andSummarizeEvidence` in `NavigationAndMissionPhase2Test.kt` (15/15 passing).
- **Task 2.11 — Kanban Card UI Polish & Actionable Quality Gate Explanations (Verified & Completed)**:
  - Updated `KanbanScreen.kt` with `KanbanUiDefaults` and `KanbanCardFormatter` so every `KanbanStoryCard` clearly displays **story ID** (`story.code`), **title** (`story.title`), **status** (`story.column.label` pill + gate readiness badge), **priority** (`PriorityBadge`), and **story points** (`story.storyPoints` pts), with reactive remember keys covering `chatsByPersona`, `roundtableMessages`, and `story`.
  - Added collapsed-by-default expandable inline card details (`AnimatedVisibility`, `48.dp` minimum touch target) surfacing full story description, numbered **full acceptance criteria**, and Phase 1 `BAGovernanceValidator` **actionable quality gate explanations** (`whyBlocked`, `missingArtifact`, `howToImprove`, recommended stakeholder contact, and 1-tap `FilledTonalButton` actions wired to `handleGovernanceAction`), while preserving all delivery workflows (`Backlog -> In Progress -> QA / Review -> Done`, rework, `StoryDetailBottomSheet`, `AddUserStoryDialog`, `StageGateBlockedDialog`, and `BAGovernanceChecklistDialog`).
  - Enriched `KanbanGovernanceDialogs.kt` (`StageGateBlockedDialog` and `BAGovernanceChecklistDialog`) to surface `whyBlocked`, `missingArtifact`, and `howToImprove` with `48.dp` minimum touch targets, and added `kanbanCardFormatter_displaysMetadataAcceptanceCriteriaAndActionableGateExplanations` in `NavigationAndMissionPhase2Test.kt` (16/16 passing).
- **Task 2.12 — Phase 2 Navigation & UI/UX Review, Regression Verification & Build Check (Verified & Completed)**:
  - Audited `BAQuestApp.kt`, `BAQuestNavigationDrawer.kt`, `HomeDashboardScreen.kt`, `WorkspaceScreen.kt`, `ChatScreen.kt`, `KanbanScreen.kt`, `ProfileScreen.kt`, `QuizScreen.kt`, `BALifecycleStudioScreen.kt`, and `strings.xml` across all Phase 2 requirements:
    - **Header**: Minimal `TopAppBar` with drawer toggle (`open_drawer_button`) on primary tabs, safe back button with `HOME` fallback on secondary routes, route-accurate titles, compact `Lvl` pill only on primary tabs, and unread-badged notifications bell opening `WorkplaceAlertsSheet`.
    - **Drawer**: `ModalNavigationDrawer` with Profile Overview + active project context pill, 4 collapsible groups, and all 14 verified destinations/actions matching `DrawerNavigationCatalog` and `BAQuestRoutes`, plus Sign Out confirmation.
    - **Bottom Navigation / Rail**: Locked to 4 primary destinations (`Home`, `Workspace`, `Chat`, `Kanban`); `AI Quiz` and `Profile` remain accessible via drawer (`quiz`, `profile`, `project_history`), and `Meeting Log` (`meeting_log`) remains accessible via `Workspace`, `Chat`, `Kanban`, `Home` alerts, and drawer.
    - **Screens & Feature Access**: Verified Home, 6-category Workspace, Stakeholder Chat & Roundtable, Kanban Cards & Quality Gates, Requirements Analysis Workbench, BA Lifecycle Studio, Profile, Project History, Badges, Settings, Assistant, and Quiz routes all remain wired with no dead-end routes.
  - Caught and fixed one remaining stale copy string (`"Back to Projects"` -> `"Back to Home"`) in `BALifecycleStudioScreen.kt` empty-state navigation button.
- **Previously Implemented Phase 2 Core Items**:
  - Minimal global TopAppBar + `WorkplaceAlertsSheet` (`BAQuestApp.kt` — `BUG-016`).
  - Dedicated `BadgesAchievementsScreen.kt`, `SettingsScreen.kt`, and streamlined `KanbanStoryCard` in `KanbanScreen.kt` (`BUG-010`, `BUG-023`).

- **Animated Five-Page Onboarding Experience Redesign (Verified & Completed 2026-12-02)**:
  - Replaced the single-screen information-heavy welcome page in `AuthScreen.kt` with a 5-page horizontally swipeable `HorizontalPager` onboarding experience (`OnboardingSlideCatalog`) covering **From Zero to Hero**, **Enter Your Virtual Workplace**, **Think Like a Business Analyst**, **Build Skills. Unlock Success.**, and **Your Future Starts Today**.
  - Built bespoke lightweight Compose `Canvas` and vector illustrations in `OnboardingIllustrations.kt` featuring animated step progression, glowing summit star, virtual dashboard charts & floating project briefs, sequential stakeholder conversation bubbles flowing into structured requirements, animated XP progress & badge reveals, a compact career briefcase & emblem on Slide 5, and the 4-color Google "G" emblem (`GoogleGLogoBadge`).
  - Added reduced-motion detection (`ANIMATOR_DURATION_SCALE == 0f` static fallback) and lifecycle/visibility-aware animation pausing for off-screen slides.
  - Implemented 5 animated pagination pill indicators, `Get Started` / `Continue` primary CTAs, accessible `Back` buttons on pages 2–5, `Skip` directly to Slide 5 on pages 1–4, and `BackHandler` support.
  - Restricted **Continue with Google** (existing `CredentialManager` flow) and **Continue as Guest** (existing `BAQuestDataStore` local mode) strictly to Slide 5 without delaying button interactivity.
  - Persisted `onboarding_completed` in `BAQuestDataStore` so first-time users see Slides 1–5, returning authenticated or guest users skip straight into the app, returning signed-out users land directly on Slide 5, and signed-in/guest users can **Replay Onboarding Tour** from `SettingsScreen` without affecting XP, projects, or accounts.
- **Job-Ready Roadmap Feature & Accessibility Fix (Verified & Completed 2026-12-02)**:
  - Added pure non-persisted `JobReadyRoadmapEngine` (`JobReadyRoadmapModels.kt`, 10/10 tests passing), registered secondary route `job_ready_roadmap`, built stateless `JobReadyRoadmapScreen.kt`, added `HomeJobReadyRoadmapCard` on `HomeDashboardScreen.kt`, and added adaptive drawer entry with accessible large-font wrapping.
- **Navigation Drawer Reorganization & AI Mentor Consolidation (Verified & Completed 2026-12-02)**:
  - Reorganised `BAQuestNavigationDrawer.kt` (`DrawerNavigationCatalog`) into **Main Workspace** (`meeting_log`, `project_history`), **Learning & Practice** (`ba_lifecycle`, `quiz`, `ai_mentor`), **My Career** (`job_ready_roadmap`, `profile`, `badges`), and **Settings & Support** (`settings`, `theme_toggle`), eliminating duplication with the 4 primary bottom-navigation tabs (`home`, `workspace`, `chat`, `kanban`) and tightening vertical spacing while enforcing `48.dp` minimum touch targets on every header and row (`DrawerNavRow`).
  - Consolidated **AI Project Assistant** and **BA Tips & Next-Step Guide** into one **AI Mentor** drawer destination (`route = "assistant"`) while exposing an accessible **Tips & Guide** button directly inside `AssistantScreen.kt` (phone header and tablet sidebar) wired to `viewModel::openConfusionHelper` so `BAConfusionHelperDialog` remains 1-tap accessible.
  - Updated `NavigationAndMissionPhase2Test.kt` drawer catalog assertions (19/19 tests passing) while preserving all existing routes, user data, and light/dark themes.
- **First-Time Guided Discovery Mission (Verified & Completed 2026-12-27)**:
  - Added pure Kotlin `GuidedDiscoveryModels.kt` (`FirstTimeDiscoveryPolicy`) with zero hardcoded case study and zero Firestore schema or rules changes: derives the mission brief directly from an existing or newly generated beginner (`STARTER`) `BAProject` and its first `BALifecycleEngine` Phase 1 discovery step, tracks returning-user signals across XP, quizzes, badges, multiple projects, chats, saved notes, lifecycle progress, and baseline confirmation, and parses structured AI Mentor coaching output (`Strength`, `Missing point`, `Follow-up question`).
  - Persisted local-only `first_mission_choice_seen` in `BAQuestDataStore` and added initial-load gating inside `BAQuestViewModel` so returning cloud or guest users are never shown the first-time choice screen.
  - Added `FirstTimeDiscoveryChoiceScreen` (`"Try a 5-minute mission"` / `"Go straight to projects"`) inside `BAQuestApp.kt` after Google Sign-In or Guest access while leaving `MainActivity.kt` and `AuthScreen.kt` untouched.
  - Built `GuidedDiscoveryScreen.kt` (registered as secondary route `guided_discovery`, keeping 4 primary tabs and the drawer unchanged) with business situation, BA skill practised, deliverable, 4-item assessment rubric, collapsible stakeholder interview transcript reference, freeform problem statement editor persisted into the existing `analysisWorkspace.problemStatementNote`, AI Mentor coaching feedback via `GeminiRepository.reviewDiscoveryProblemStatement(...)` (with honest `Unavailable` rubric self-check when `GEMINI_API_KEY` is missing), revision support, and dynamic next-task handoff via `CurrentMissionResolver`.
  - Added an optional `"Write discovery notes"` banner in `ChatScreen.kt` during active guided discovery interviews while keeping `Suggested Questions` collapsed and optional; added deferred navigation (`LaunchedEffect`) in `BAQuestApp.kt` so switching from the first-time choice screen to `guided_discovery` never navigates before `NavHost` attaches its graph.
  - Added `GuidedDiscoveryMissionTest.kt` (6/6 passed) and updated `NavigationAndMissionPhase2Test.kt` (`secondaryRoutes.size == 10`, 20/20 passed).
- **AI Mentor Security Migration — Firebase AI Logic & App Check (Code Complete 2026-12-27; Cloud Provisioning Pending Approval)**:
  - Saved recovery checkpoint at `.recovery_checkpoint_mentor_security/` (10 original files, zero `.env` or secret values).
  - Removed the Secrets Gradle Plugin (`alias(libs.plugins.secrets)` and `secrets { ... }`), removed `GEMINI_API_KEY` from `.env.example`, deleted `GeminiApiService.kt` and `GeminiApiModels.kt`, and commented out unused `retrofit`, `converter-moshi`, `okhttp`, and `logging-interceptor` dependencies in `app/build.gradle.kts` while keeping `signingConfigs`, `googleServices`, Firestore, Auth, and all local engines untouched.
  - Enabled `libs.firebase.ai` with strict build-variant isolation: `debugImplementation(libs.firebase.appcheck.debug)` + `src/debug/.../AppCheckConfigurator.kt` (synchronous `.commit()` of `FIREBASE_APPCHECK_DEBUG_TOKEN` from `intent`) and `releaseImplementation(libs.firebase.appcheck.recaptcha)` + `src/release/.../AppCheckConfigurator.kt` (zero debug provider/token references; safe lookup of `recaptcha_site_key` leaving App Check unconfigured cleanly if missing/placeholder). Wired `configureAppCheck(this, intent)` as the first statement after `super.onCreate()` in `MainActivity.onCreate()`.
  - Migrated both `GeminiRepository.reviewDiscoveryProblemStatement` and `GeminiRepository.sendAssistantMessage` to `Firebase.ai.generativeModel(...)` streaming (`generateContentStream()` / `startChat().sendMessageStream()`), replacing deprecated `gemini-2.5-*`/`gemini-2.0-*` models with supported **`gemini-4-hydrogen`** (`ThinkingLevel.LOW`, 25s timeout) and transient failover to **`gemini-3.5-flash-lite`** (`ThinkingLevel.MINIMAL`, 35s timeout). Updated `AssistantMode` model IDs accordingly.
  - Added `AiMentorUnavailableException` and setup-error classification (`401`/`403`, App Check, reCAPTCHA, disabled API, permission denied) so `BAQuestViewModel` preserves the 4-item self-check rubric in `DiscoveryFeedbackState.Unavailable` whenever Firebase AI Logic/App Check is incomplete — never falling back to a raw API key or mock AI response.
  - Added `AiMentorSecurityTest.kt` (4/4 passed) and verified both `debug` and `release` `BuildConfig.java` exclude `GEMINI_API_KEY` even with an externally injected Gradle property (`-PGEMINI_API_KEY=...`).
- **Master Prompt Phase 1 — Correctness, Alignment & Discovery Funnel Redesign (Verified & Completed 2026-12-27)**:
  - Saved non-destructive pre-edit checkpoint at `.recovery_checkpoint_phase1/` (13 original files; no credentials or build outputs). Confirmed active source is `com.aistudio.baquest.ytsdkq` v6.0 (`versionCode = 6`, not a git repository) and `StudyWorkflow.kt` was not present.
  - **Honest Baseline Readiness & Requirement Statuses**: Added `BAAnalysisEngine.baselineStatusSummary(progress)` in `BAAnalysisModels.kt` and replaced misleading `"Ready to approve baseline"` / vague copy in `WorkspaceScreen.kt`, `RequirementsAnalysisWorkbench.kt`, and `CurrentMissionResolver.kt` inbox previews. Updated `BAQuestViewModel.setRequirementReviewStatus` and `confirmAllPendingRequirements` to keep learner review (`CONFIRMED`) distinct from explicit stakeholder validation (`VALIDATED`) and preserve existing approved records.
  - **Accurate Story Status Reporting**: Removed `?: stories.firstOrNull()` fallbacks for `inProgressStory` and `qaStory` in `StakeholderPhaseStateMachine.kt` and updated `buildStorySpecificPhaseReply` to always state `story.column.label` and distinguish project phase from story status (never reporting a `BACKLOG` story as in QA or In Progress).
  - **Project-Switch Isolation & Clean Fresh Start**: Updated `BAQuestViewModel.selectProject` to clear ephemeral drafts, feedback, celebrations, dialogs, and quiz state when switching projects. Defaulted `generateNewProject(openWorkbenchAfterCreate = false)` so new projects open on the sponsor problem without popping up requirements approval. Set `prefillQuestion = null` for fresh discovery in `CurrentMissionResolver.kt` and renamed `"Project Mastered · Ready for Next Challenge"` to `"Simulation & Quiz Complete · Ready for Next Scenario"`.
  - **Neutral Interactive Funnel Discovery Lab (`p1_funnel`)**: Added pure `FunnelAnalysisCalculator` (`analyzeFunnel`), `FunnelTimingAnswer`, `FunnelValidationResult`, `FunnelLabKeys`, and domain-layer validation (`validateFunnelSubmission` / `validateFunnelCompletion`) in `BALifecycleModels.kt` and `BALifecycleEngine.kt`, reusing existing `analysisWorkspace.lifecycleLabData` (preserving the 12-key `firestore.rules` cap). Redesigned `FunnelInspectorLab` in `BALifecycleLabs.kt` to show neutral data first (no preselected stage, no red `"LEAK"` badge, no precomputed `%`), require stage selection + observation + next evidence request + timing-data answer before showing comparisons (both `%` and absolute count loss, including ties), offer progressive hints (guiding question first; worked example marks `Assisted`), and preserve historical completions as read-only with zero duplicate XP.
  - **Home ↔ Studio Alignment, Resume Guided Discovery & Accessible Completion Feedback**: Added a `StudioHomeMissionAlignmentCard` in `BALifecycleStudioScreen.kt`, hid `"Use BA Starter"` / prefill placeholder on `p1_funnel`, gated `Complete Task` on valid funnel submission, and added one-shot `LifecycleCompletionFeedback` (`StudioCompletionFeedbackCard`, reduced-motion aware with `LiveRegionMode.Polite`) emitted only on genuine incomplete → complete transitions. Added a non-destructive `"Resume Guided Discovery"` secondary button on `HomeDashboardScreen.kt` wired in `BAQuestApp.kt`, and labeled Workspace's Studio row explicitly as `"Studio Progress"`.
  - Added `Phase1WorkflowTest.kt` (8 targeted unit tests covering readiness, flags, Backlog reporting, funnel math/ties/validation, empty initial prompt, and duplicate XP prevention).

---

## Pending Tasks
- **Phase 2 Closure (Optional)**:
  - Legacy cleanup: Remove unused legacy `ProjectsScreen.kt` after verifying no references remain and preview is approved.
- **Phase 3 — Realistic BA Workflows**: Learner-authored custom requirements (`BUG-022`), full requirement detail/edit/version-history UI, AI Mentor vs. Stakeholder separation (`BUG-019`), interactive meeting minutes, project registers, traceability, and change management.
- **Phase 4 — Learning and Assessment**: 3 learning modes (Guided / Simulation / Assessment), analytical complexity scaling (`BUG-020`), competency rubric profile, Learning Hub, BA Toolkit, BA Glossary, data analysis, and process modelling.
- **Phase 5 — Virtual Workplace Simulation**: Simulated company inbox/emails, meeting invitations, simulated working day, dynamic unexpected project events, evidence-based consequences.
- **Phase 6 — Portfolio and Career Development**: Exportable BA portfolio (PDF/CSV/text), enhanced project history, interview practice, personalised learning recommendations.
- **Phase 7 — Final Quality and Release Readiness**: Security/privacy review, performance/accessibility audit, full regression testing, release sign-off.

---

## Key Files Modified / Added So Far
- **Phase 1**: `ProjectProgressEngine.kt`, `ProjectStateValidator.kt`, `BAAnalysisModels.kt`, `BAGovernanceValidator.kt`, `FirestoreUserRepository.kt`, `GeminiRepository.kt`, `ProjectSummaryGenerator.kt`, `BAQuestViewModel.kt`, `RequirementsAnalysisWorkbench.kt`, `MilestoneProgressDashboardCard.kt`, `SharedComponents.kt`, `KanbanScreen.kt`, `ProfileScreen.kt`, `CoreFoundationPhase1Test.kt`, `BAAnalysisEngineTest.kt`, `MilestoneProgressCalculatorTest.kt`.
- **Phase 2 (Task 2.1)**: `Color.kt`, `Type.kt`, `DesignTokens.kt`, `Theme.kt`, `ThemeDesignSystemPhase2Test.kt`.
- **Phase 2 (Task 2.3)**: `BAQuestNavigationDrawer.kt`, `BAQuestApp.kt`, `ProfileScreen.kt`, `strings.xml`, `NavigationAndMissionPhase2Test.kt`.
- **Phase 2 (Task 2.4)**: `BAQuestApp.kt`, `SharedComponents.kt`, `ProfileScreen.kt`, `StakeholderPhaseStateMachine.kt`, `NavigationAndMissionPhase2Test.kt`.
- **Phase 2 (Task 2.5)**: `CurrentMissionResolver.kt`, `HomeDashboardScreen.kt`, `BAQuestApp.kt`, `NavigationAndMissionPhase2Test.kt`.
- **Phase 2 (Task 2.6)**: `HomeDashboardScreen.kt`, `BAQuestApp.kt`, `NavigationAndMissionPhase2Test.kt`.
- **Phase 2 (Task 2.7)**: `WorkspaceScreen.kt`, `NavigationAndMissionPhase2Test.kt`.
- **Phase 2 (Task 2.8)**: `ChatScreen.kt`, `RoundtableComponents.kt`, `NavigationAndMissionPhase2Test.kt`.
- **Phase 2 (Task 2.9)**: `RequirementsAnalysisWorkbench.kt`, `NavigationAndMissionPhase2Test.kt`.
- **Phase 2 (Task 2.10)**: `BALifecycleStudioScreen.kt`, `NavigationAndMissionPhase2Test.kt`.
- **Phase 2 (Task 2.11)**: `KanbanScreen.kt`, `KanbanGovernanceDialogs.kt`, `NavigationAndMissionPhase2Test.kt`.
- **Phase 2 (Task 2.12)**: `BALifecycleStudioScreen.kt`, `BA_QUEST_DEV_STATUS.md`.
- **Phase 2 (Earlier Core)**: `BadgesAchievementsScreen.kt`, `SettingsScreen.kt`, `KanbanScreen.kt`.
- **Onboarding Redesign (2026-12-02)**: `OnboardingIllustrations.kt` (new), `AuthScreen.kt`, `BAQuestDataStore.kt`, `MainActivity.kt`, `SettingsScreen.kt`, `BAQuestApp.kt`, `strings.xml`, `OnboardingRedesignTest.kt` (new).
- **Job-Ready Roadmap (2026-12-02)**: `JobReadyRoadmapModels.kt` (new), `JobReadyRoadmapScreen.kt` (new), `HomeDashboardScreen.kt`, `BAQuestNavigationDrawer.kt`, `BAQuestApp.kt`, `strings.xml`, `JobReadyRoadmapEngineTest.kt` (new), `NavigationAndMissionPhase2Test.kt`.
- **Navigation Drawer Reorganization & AI Mentor Consolidation (2026-12-02)**: `BAQuestNavigationDrawer.kt`, `AssistantScreen.kt`, `BAQuestApp.kt`, `strings.xml`, `NavigationAndMissionPhase2Test.kt`.
- **First-Time Guided Discovery Mission (2026-12-27)**: `GuidedDiscoveryModels.kt` (new), `GuidedDiscoveryScreen.kt` (new), `BAQuestDataStore.kt`, `GeminiRepository.kt`, `BAQuestViewModel.kt`, `ChatScreen.kt`, `BAQuestApp.kt`, `strings.xml`, `GuidedDiscoveryMissionTest.kt` (new), `NavigationAndMissionPhase2Test.kt`.
- **AI Mentor Security Migration (2026-12-27)**: `app/build.gradle.kts`, `.env.example`, `MainActivity.kt`, `src/debug/java/com/example/ui/util/AppCheckConfigurator.kt` (new), `src/release/java/com/example/ui/util/AppCheckConfigurator.kt` (new), `GeminiRepository.kt`, `BAQuestModels.kt`, `BAQuestViewModel.kt`, `strings.xml`, `AiMentorSecurityTest.kt` (new); deleted `GeminiApiService.kt` and `GeminiApiModels.kt`; recovery checkpoint saved at `.recovery_checkpoint_mentor_security/`.
- **Master Prompt Phase 1 (2026-12-27)**: `BAAnalysisModels.kt`, `WorkspaceScreen.kt`, `RequirementsAnalysisWorkbench.kt`, `CurrentMissionResolver.kt`, `StakeholderPhaseStateMachine.kt`, `BALifecycleModels.kt`, `BALifecycleEngine.kt`, `BALifecycleLabs.kt`, `BALifecycleStudioScreen.kt`, `HomeDashboardScreen.kt`, `BAQuestViewModel.kt`, `BAQuestApp.kt`, `Phase1WorkflowTest.kt` (new); recovery checkpoint saved at `.recovery_checkpoint_phase1/`.
- **Checkpoint**: `BA_QUEST_DEV_STATUS.md`.

---

## Verification Record
- **Last Successful Build (Master Prompt Phase 1)**:
  - `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:compileReleaseKotlin` — **debug & release compilation and debug APK packaging PASSED** (`assembleDebug`, `compileDebugKotlin`, `compileReleaseKotlin` succeeded; 2026-12-27).
  - `./gradlew :app:testDebugUnitTest` — **100 / 100 PASSED across 20 test classes** (`BUILD SUCCESSFUL`, 0 failures, 0 errors, 0 skipped; includes new `Phase1WorkflowTest` 8/8 passing).
- **Previous Security Check (2026-12-27)**:
  - Verified both `debug` and `release` `BuildConfig.java` exclude `GEMINI_API_KEY` even with external property injection, `releaseRuntimeClasspath` includes `firebase-ai:18.1.0` + `firebase-appcheck-recaptcha:20.0.0` (zero debug provider, zero retrofit), and debug keystore SHA-1 matches `app/google-services.json`.
- **Not Executed / Environment-Blocked Checks**:
  - Release APK signing/packaging (`assembleRelease` requires release keystore env vars) and live-device checks (Firebase AI Logic + App Check attestation for both Google and Guest users, live Gemini responses, reCAPTCHA Enterprise on release builds, and Compose UI visual checks) cannot run in this container without cloud provisioning approval and a device/emulator.

---

## Known Limitations & Technical Risks
- **Firebase AI Logic Provisioned — Manual Console & Device Checks Remaining (2026-12-27)**: After UI confirmation, additive `ProvisionFirebase` (`requested_products: ["ai_logic"]`) succeeded on existing project `gen-lang-client-0383180100` for `com.aistudio.baquest.ytsdkq`. Verified post-provision: all 4 Android app registrations preserved, debug keystore SHA-1 registered on `com.aistudio.baquest.ytsdkq`, `firestore.rules` unchanged (`sha256` prefix `d4463d3e9e1b4a69`), `firebase_applet_config.xml` still contains only `firestore_database_id` (no `recaptcha_site_key` yet for production release builds), and `compile_applet` succeeded. Verify manually in Firebase Console → App Check that enforcement applies to **Firebase AI Logic only** (leaving Firestore/Auth unchanged), and run live phone/emulator tests for both Guest and Google Sign-In across **AI Mentor chat** and **Guided Discovery feedback**.
- **Firestore Schema Cap**: `firestore.rules` currently enforces `data.analysisWorkspace.size() <= 12`, and `FirestoreUserRepository` writes exactly 12 keys. Any Phase 3+ feature adding new fields to `analysisWorkspace` will require explicit approval to update and redeploy `firestore.rules` (plus rules tests).
- **Legacy Unused File**: `app/src/main/java/com/example/ui/screens/ProjectsScreen.kt` remains on disk unused after migrating to `HomeDashboardScreen.kt` and `WorkspaceScreen.kt`.
- **No Live Emulator / Device Verification**: Swipe physics, interactive Credential Manager Google Sign-In flow, light/dark theme contrast on physical screens, reduced-motion behavior, and live AI Mentor attestation/responses must be verified on the streaming emulator or a physical Android device.

---

## Recommended Next Task
- **Await User Approval for Master Prompt Phase 2**: Offline travel booking case study (`BA-Quest-Travel-Booking_db759df9.json`), modelling, requirements, adaptive change management, UAT, project results, and one-shot AI generation remain planned and unstarted pending explicit user approval.
