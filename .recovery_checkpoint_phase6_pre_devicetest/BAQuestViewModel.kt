package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BAQuestDataStore
import com.example.data.local.LocalBASimulationEngine
import com.example.data.local.ProjectScenarioEngine
import com.example.data.model.AssistantMessage
import com.example.data.model.AssistantMode
import com.example.data.model.BAAnalysisEngine
import com.example.data.model.BAGovernanceValidator
import com.example.data.model.BALifecycleEngine
import com.example.data.model.BAProject
import com.example.data.model.BARank
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoomMode
import com.example.data.model.DiscoveryFeedbackState
import com.example.data.model.FirstTimeDiscoveryPolicy
import com.example.data.model.FunnelLabKeys
import com.example.data.model.FunnelTimingAnswer
import com.example.data.model.FunnelValidationResult
import com.example.data.model.GuidedDiscoveryStage
import com.example.data.model.KanbanColumn
import com.example.data.model.LifecycleCompletionFeedback
import com.example.data.model.MessageSender
import com.example.data.model.MilestoneBadge
import com.example.data.model.MilestoneProgression
import com.example.data.model.MoSCoWPriority
import com.example.data.model.ProjectDifficulty
import com.example.data.model.ProjectStateValidator
import com.example.data.model.ProjectXpLedger
import com.example.data.model.QuizAttempt
import com.example.data.model.QuizQuestion
import com.example.data.model.RequirementReviewStatus
import com.example.data.model.StakeholderPersona
import com.example.data.model.StoryPriority
import com.example.data.model.ThemePreference
import com.example.data.model.UserStory
import com.example.data.remote.AiMentorUnavailableException
import com.example.data.remote.FirestoreUserRepository
import com.example.data.remote.GeminiRepository
import com.example.ui.voice.MAX_CONTRAST_VOICE_PITCHES
import com.example.ui.voice.clampVoicePitch
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.util.UUID

private const val TAG = "BAQuestViewModel"

data class ActiveQuizSession(
    val projectId: String,
    val projectTitle: String,
    val questions: List<QuizQuestion>,
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val isAnswerRevealed: Boolean = false,
    val correctCount: Int = 0,
    val isCompleted: Boolean = false,
    val xpAwarded: Int = 0
)

data class BAQuestUiState(
    val currentUserId: String = "",
    val isGuestMode: Boolean = false,
    val userDisplayName: String = "BA Practitioner",
    val userEmail: String? = null,
    val userPhotoUrl: String? = null,
    val isCloudSynced: Boolean = false,
    val projects: List<BAProject> = emptyList(),
    val activeProjectId: String? = null,
    val totalXp: Int = 0,
    val quizAttempts: List<QuizAttempt> = emptyList(),
    val mentorModeEnabled: Boolean = true,
    val autoSpeakEnabled: Boolean = true,
    val personaVoicePitchOverrides: Map<String, Float> = emptyMap(),
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val selectedPersona: StakeholderPersona = StakeholderPersona.BUSINESS_STAKEHOLDER,
    val chatRoomMode: ChatRoomMode = ChatRoomMode.ONE_ON_ONE,
    val roundtableParticipants: Set<StakeholderPersona> = StakeholderPersona.entries.toSet(),
    val currentProjectPhase: ProjectPhase = ProjectPhase.DISCOVERY,
    val currentPhaseGoal: String = "",
    val currentPhaseProbes: List<String> = StakeholderPersona.BUSINESS_STAKEHOLDER.starterQuestions,
    val currentRoundtableGoal: String = "",
    val currentRoundtableProbes: List<String> = emptyList(),
    val stakeholderProfiles: Map<StakeholderPersona, StakeholderBehavioralProfile> = emptyMap(),
    val selectedDomainHint: String = "Any",
    val isGeneratingProject: Boolean = false,
    val isSendingMessage: Boolean = false,
    val isGeneratingQuiz: Boolean = false,
    val activeQuiz: ActiveQuizSession? = null,
    val assistantMessagesByScope: Map<String, List<AssistantMessage>> = emptyMap(),
    val selectedAssistantMode: AssistantMode = AssistantMode.GENERAL,
    val isAssistantResponding: Boolean = false,
    val unlockedMilestoneLevels: List<Int> = emptyList(),
    val hasPassedBAQuest: Boolean = false,
    val pendingCelebrations: List<MilestoneBadge> = emptyList(),
    val showAnalysisWorkbench: Boolean = false,
    val analysisWorkbenchInitialTab: Int = 0,
    val showConfusionHelper: Boolean = false,
    val pendingChatDraft: String? = null,
    val isInitialDataLoaded: Boolean = false,
    val firstMissionChoiceSeenLoaded: Boolean = false,
    val firstMissionChoiceSeen: Boolean = false,
    val isGuidedDiscoveryActive: Boolean = false,
    val guidedDiscoveryStage: GuidedDiscoveryStage = GuidedDiscoveryStage.BRIEF,
    val guidedDiscoveryFeedbackState: DiscoveryFeedbackState = DiscoveryFeedbackState.Idle,
    val lifecycleCompletionFeedback: LifecycleCompletionFeedback? = null,
    val errorMessage: String? = null,
    val toastMessage: String? = null
) {
    val activeProject: BAProject?
        get() = projects.firstOrNull { it.id == activeProjectId } ?: projects.firstOrNull()

    val activePersonaProfile: StakeholderBehavioralProfile?
        get() = stakeholderProfiles[selectedPersona]

    val currentRank: BARank
        get() = BARank.fromXp(totalXp)

    val activeCelebration: MilestoneBadge?
        get() = pendingCelebrations.firstOrNull()

    val activePersonaMessages: List<ChatMessage>
        get() = activeProject?.chatsByPersona?.get(selectedPersona.name).orEmpty()

    val activeRoundtableMessages: List<ChatMessage>
        get() = activeProject?.roundtableMessages.orEmpty()

    val activeAssistantScopeKey: String
        get() = activeProject?.id ?: "general"

    val activeAssistantMessages: List<AssistantMessage>
        get() = assistantMessagesByScope[activeAssistantScopeKey].orEmpty()
}

class BAQuestViewModel(
    private val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String?,
    initialPhotoUrl: String?,
    private val firestoreRepository: FirestoreUserRepository,
    private val dataStore: BAQuestDataStore,
    private val geminiRepository: GeminiRepository,
    private val projectScenarioEngine: ProjectScenarioEngine,
    private val stakeholderStateMachine: StakeholderPhaseStateMachine = StakeholderPhaseStateMachine(),
    private val isGuestMode: Boolean = false
) : ViewModel() {

    private val travelUserKey: String = if (isGuestMode || currentUserId.isBlank()) "guest" else currentUserId

    val travelCaseController: GuidedTravelCaseController = GuidedTravelCaseController(
        storage = com.example.data.local.GuidedTravelCaseStorage(dataStore.guidedCasesDir),
        caseLoader = dataStore::loadTravelCaseAsset,
        initialUserKey = travelUserKey,
        onAwardXp = { deltaXp -> awardUserProfileXp(deltaXp) }
    )

    val scenarioGenerationStore: com.example.data.local.ScenarioGenerationStore =
        com.example.data.local.ScenarioGenerationStore(dataStore.generatedScenariosDir)

    // Live AI scenario generation remains disabled by default until approved for a live device test.
    val oneShotScenarioProvider: com.example.data.remote.FirebaseAiOneShotScenarioProvider =
        com.example.data.remote.FirebaseAiOneShotScenarioProvider(liveGenerationEnabled = false)

    val oneShotScenarioGenerator: com.example.data.remote.OneShotScenarioGenerator =
        com.example.data.remote.OneShotScenarioGenerator(
            store = scenarioGenerationStore,
            provider = oneShotScenarioProvider
        )

    val reusableScenarioController: ReusableScenarioController =
        ReusableScenarioController(store = scenarioGenerationStore)

    val scenarioOwnerUserKey: String get() = travelUserKey

    private val _uiState = MutableStateFlow(
        BAQuestUiState(
            currentUserId = currentUserId,
            isGuestMode = isGuestMode,
            userDisplayName = initialDisplayName.ifBlank {
                if (isGuestMode) "Guest BA" else "BA Practitioner"
            },
            userEmail = initialEmail,
            userPhotoUrl = initialPhotoUrl,
            currentProjectPhase = ProjectPhase.DISCOVERY,
            currentPhaseGoal = stakeholderStateMachine.phaseGoalFor(
                ProjectPhase.DISCOVERY,
                StakeholderPersona.BUSINESS_STAKEHOLDER
            ),
            currentPhaseProbes = stakeholderStateMachine.recommendedProbesFor(
                ProjectPhase.DISCOVERY,
                StakeholderPersona.BUSINESS_STAKEHOLDER
            ),
            currentRoundtableGoal = stakeholderStateMachine.roundtableGoalFor(ProjectPhase.DISCOVERY),
            currentRoundtableProbes = stakeholderStateMachine.roundtableProbesFor(ProjectPhase.DISCOVERY)
        )
    )
    val uiState: StateFlow<BAQuestUiState> = _uiState.asStateFlow()

    private val listenerJobs = mutableListOf<Job>()
    private var profileReady = false
    private var initialProfileLoaded = false
    private var initialProjectsLoaded = false
    private var initialQuizzesLoaded = false

    init {
        // Observe local optional Assistant chat messages
        viewModelScope.launch {
            dataStore.stateFlow.collect { localState ->
                _uiState.update { current ->
                    current.copy(assistantMessagesByScope = localState.assistantMessagesByScope)
                }
            }
        }

        // Observe local-only first-time mission choice preference (no Firestore schema change)
        viewModelScope.launch {
            dataStore.firstMissionChoiceSeenFlow.collect { seen ->
                _uiState.update { current ->
                    current.copy(
                        firstMissionChoiceSeen = seen,
                        firstMissionChoiceSeenLoaded = true
                    )
                }
            }
        }

        // In Guest Mode, load and persist all BA Quest progress strictly on-device via BAQuestDataStore.
        // Otherwise, bootstrap personal cloud profile and attach authenticated Firestore snapshot listeners.
        if (isGuestMode) {
            loadGuestStateFromDataStore()
        } else if (currentUserId.isNotBlank()) {
            bootstrapAndObserveUserCloud(initialDisplayName, initialEmail, initialPhotoUrl)
        } else {
            _uiState.update { it.copy(isInitialDataLoaded = true) }
        }
    }

    private fun loadGuestStateFromDataStore() {
        viewModelScope.launch {
            val local = try {
                dataStore.stateFlow.first()
            } catch (e: Exception) {
                Log.w(TAG, "Unable to read local guest state", e)
                null
            } ?: return@launch

            val localProjects = local.projects
            val xp = local.totalXp.coerceAtLeast(0)
            val unlocked = local.unlockedMilestoneLevels.distinct().sorted()
            val passed = local.hasPassedBAQuest || BARank.fromXp(xp).isQuestPassed

            _uiState.update { current ->
                val resolvedActiveId = local.activeProjectId
                    ?.takeIf { id -> id.isNotBlank() && localProjects.any { it.id == id } }
                    ?: localProjects.firstOrNull()?.id
                val resolvedProject = localProjects.firstOrNull { it.id == resolvedActiveId }
                    ?: localProjects.firstOrNull()
                val phase = stakeholderStateMachine.resolvePhase(resolvedProject)
                val persona = current.selectedPersona
                current.copy(
                    isGuestMode = true,
                    isCloudSynced = false,
                    projects = localProjects,
                    activeProjectId = resolvedActiveId,
                    totalXp = xp,
                    quizAttempts = local.quizAttempts,
                    mentorModeEnabled = local.mentorModeEnabled,
                    autoSpeakEnabled = local.autoSpeakEnabled,
                    themePreference = local.themePreference,
                    personaVoicePitchOverrides = local.personaVoicePitchOverrides,
                    unlockedMilestoneLevels = unlocked,
                    hasPassedBAQuest = passed,
                    assistantMessagesByScope = local.assistantMessagesByScope,
                    currentProjectPhase = phase,
                    currentPhaseGoal = stakeholderStateMachine.phaseGoalFor(phase, persona),
                    currentPhaseProbes = stakeholderStateMachine.recommendedProbesFor(phase, persona),
                    currentRoundtableGoal = stakeholderStateMachine.roundtableGoalFor(phase),
                    currentRoundtableProbes = stakeholderStateMachine.roundtableProbesFor(phase),
                    stakeholderProfiles = stakeholderStateMachine.profilesForProject(resolvedProject),
                    isInitialDataLoaded = true
                )
            }
        }
    }

    private fun bootstrapAndObserveUserCloud(
        displayName: String,
        email: String?,
        photoUrl: String?
    ) {
        viewModelScope.launch {
            val localSeed = try {
                dataStore.stateFlow.first()
            } catch (_: Exception) {
                null
            }
            val seedResult = firestoreRepository.ensureUserProfile(
                displayName = displayName,
                email = email,
                photoUrl = photoUrl,
                localSeedState = localSeed?.takeIf { it.projects.isNotEmpty() || it.totalXp > 0 }
            )
            profileReady = true
            seedResult.onFailure { error ->
                _uiState.update {
                    it.copy(
                        errorMessage = error.localizedMessage
                            ?: "Unable to sync your personal BA profile right now."
                    )
                }
            }
            attachFirestoreObservers()
        }
    }

    private fun attachFirestoreObservers() {
        stopFirestoreObservers()

        listenerJobs += viewModelScope.launch {
            firestoreRepository.observeUserProfile(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing user profile", rootError)
                    _uiState.update {
                        it.copy(
                            isInitialDataLoaded = true,
                            errorMessage = rootError.localizedMessage ?: "Failed to sync profile."
                        )
                    }
                }
                .collect { profile ->
                    initialProfileLoaded = true
                    val allInitialLoaded = initialProfileLoaded && initialProjectsLoaded && initialQuizzesLoaded
                    if (profile != null) {
                        val xp = profile.totalXp.toInt().coerceAtLeast(0)
                        val unlocked = profile.toUnlockedLevelInts()
                        val passed = profile.questPassed || BARank.fromXp(xp).isQuestPassed
                        _uiState.update { current ->
                            val resolvedActiveId = profile.activeProjectId
                                ?.takeIf { id -> id.isNotBlank() && current.projects.any { it.id == id } }
                                ?: current.activeProjectId
                                ?: current.projects.firstOrNull()?.id
                            current.copy(
                                isCloudSynced = true,
                                isInitialDataLoaded = current.isInitialDataLoaded || allInitialLoaded,
                                userDisplayName = profile.displayName.ifBlank { current.userDisplayName },
                                userEmail = profile.email ?: current.userEmail,
                                userPhotoUrl = profile.photoUrl ?: current.userPhotoUrl,
                                totalXp = xp,
                                unlockedMilestoneLevels = unlocked,
                                hasPassedBAQuest = passed,
                                activeProjectId = resolvedActiveId,
                                mentorModeEnabled = profile.mentorModeEnabled,
                                autoSpeakEnabled = profile.autoSpeakEnabled,
                                themePreference = profile.toThemePreference(),
                                personaVoicePitchOverrides = profile.toPitchOverrideFloats()
                            )
                        }
                    } else if (allInitialLoaded) {
                        _uiState.update { it.copy(isInitialDataLoaded = true) }
                    }
                }
        }

        listenerJobs += viewModelScope.launch {
            firestoreRepository.observeUserProjects(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing user projects", rootError)
                    _uiState.update {
                        it.copy(
                            isInitialDataLoaded = true,
                            errorMessage = rootError.localizedMessage ?: "Failed to sync project history."
                        )
                    }
                }
                .collect { cloudProjects ->
                    initialProjectsLoaded = true
                    val allInitialLoaded = initialProfileLoaded && initialProjectsLoaded && initialQuizzesLoaded
                    _uiState.update { current ->
                        val resolvedActiveId = current.activeProjectId
                            ?.takeIf { id -> cloudProjects.any { it.id == id } }
                            ?: cloudProjects.firstOrNull()?.id
                        val resolvedProject = cloudProjects.firstOrNull { it.id == resolvedActiveId }
                            ?: cloudProjects.firstOrNull()
                        val phase = stakeholderStateMachine.resolvePhase(resolvedProject)
                        val persona = current.selectedPersona
                        current.copy(
                            isCloudSynced = true,
                            isInitialDataLoaded = current.isInitialDataLoaded || allInitialLoaded,
                            projects = cloudProjects,
                            activeProjectId = resolvedActiveId,
                            currentProjectPhase = phase,
                            currentPhaseGoal = stakeholderStateMachine.phaseGoalFor(phase, persona),
                            currentPhaseProbes = stakeholderStateMachine.recommendedProbesFor(phase, persona),
                            currentRoundtableGoal = stakeholderStateMachine.roundtableGoalFor(phase),
                            currentRoundtableProbes = stakeholderStateMachine.roundtableProbesFor(phase),
                            stakeholderProfiles = stakeholderStateMachine.profilesForProject(resolvedProject)
                        )
                    }
                }
        }

        listenerJobs += viewModelScope.launch {
            firestoreRepository.observeQuizAttempts(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing quiz attempts", rootError)
                    initialQuizzesLoaded = true
                    if (initialProfileLoaded && initialProjectsLoaded) {
                        _uiState.update { it.copy(isInitialDataLoaded = true) }
                    }
                }
                .collect { attempts ->
                    initialQuizzesLoaded = true
                    val allInitialLoaded = initialProfileLoaded && initialProjectsLoaded && initialQuizzesLoaded
                    _uiState.update {
                        it.copy(
                            quizAttempts = attempts,
                            isInitialDataLoaded = it.isInitialDataLoaded || allInitialLoaded
                        )
                    }
                }
        }
    }

    private fun stopFirestoreObservers() {
        listenerJobs.forEach { it.cancel() }
        listenerJobs.clear()
    }

    /**
     * Cancels active Firestore snapshot listeners BEFORE Firebase.auth.signOut()
     * so sign-out teardown never triggers spurious PERMISSION_DENIED errors.
     */
    fun prepareForSignOut() {
        stopFirestoreObservers()
    }

    override fun onCleared() {
        super.onCleared()
        stopFirestoreObservers()
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun dismissToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun openAnalysisWorkbench(initialTab: Int = 0) {
        if (_uiState.value.activeProject == null) return
        _uiState.update {
            it.copy(
                showConfusionHelper = false,
                showAnalysisWorkbench = true,
                analysisWorkbenchInitialTab = initialTab.coerceIn(0, 2)
            )
        }
    }

    fun closeAnalysisWorkbench() {
        _uiState.update { it.copy(showAnalysisWorkbench = false) }
    }

    fun openConfusionHelper() {
        _uiState.update {
            it.copy(
                showAnalysisWorkbench = false,
                showConfusionHelper = true
            )
        }
    }

    fun closeConfusionHelper() {
        _uiState.update { it.copy(showConfusionHelper = false) }
    }

    fun consumeChatDraft() {
        _uiState.update { it.copy(pendingChatDraft = null) }
    }

    fun prepareStakeholderQuestion(
        persona: StakeholderPersona,
        question: String?,
        useRoundtable: Boolean = false
    ) {
        _uiState.update { current ->
            val phase = stakeholderStateMachine.resolvePhase(current.activeProject)
            current.copy(
                showAnalysisWorkbench = false,
                showConfusionHelper = false,
                selectedPersona = persona,
                chatRoomMode = if (useRoundtable) ChatRoomMode.ROUNDTABLE else ChatRoomMode.ONE_ON_ONE,
                roundtableParticipants = if (useRoundtable) StakeholderPersona.entries.toSet() else current.roundtableParticipants,
                pendingChatDraft = question?.takeIf { it.isNotBlank() },
                currentProjectPhase = phase,
                currentPhaseGoal = stakeholderStateMachine.phaseGoalFor(phase, persona),
                currentPhaseProbes = stakeholderStateMachine.recommendedProbesFor(phase, persona),
                currentRoundtableGoal = stakeholderStateMachine.roundtableGoalFor(phase),
                currentRoundtableProbes = stakeholderStateMachine.roundtableProbesFor(phase)
            )
        }
    }

    // --- Helper: Optimistically mutate a project in state and persist to Firestore ---

    private fun updateActiveProjectInCloud(
        projectId: String,
        transform: (BAProject) -> BAProject
    ): BAProject? {
        var updatedProject: BAProject? = null
        _uiState.update { current ->
            val nextProjects = current.projects.map { p ->
                if (p.id == projectId) {
                    val next = transform(p)
                    updatedProject = next
                    next
                } else {
                    p
                }
            }
            val activeResolved = nextProjects.firstOrNull { it.id == current.activeProjectId }
                ?: nextProjects.firstOrNull()
            val phase = stakeholderStateMachine.resolvePhase(activeResolved)
            current.copy(
                projects = nextProjects,
                currentProjectPhase = phase,
                currentPhaseGoal = stakeholderStateMachine.phaseGoalFor(phase, current.selectedPersona),
                currentPhaseProbes = stakeholderStateMachine.recommendedProbesFor(phase, current.selectedPersona),
                currentRoundtableGoal = stakeholderStateMachine.roundtableGoalFor(phase),
                currentRoundtableProbes = stakeholderStateMachine.roundtableProbesFor(phase),
                stakeholderProfiles = stakeholderStateMachine.profilesForProject(activeResolved)
            )
        }
        val target = updatedProject ?: return null
        viewModelScope.launch {
            if (isGuestMode) {
                dataStore.updateState { stored ->
                    val updatedList = if (stored.projects.any { it.id == target.id }) {
                        stored.projects.map { if (it.id == target.id) target else it }
                    } else {
                        listOf(target) + stored.projects
                    }
                    stored.copy(projects = updatedList)
                }
            } else {
                firestoreRepository.updateProjectWorkspace(target).onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = err.localizedMessage ?: "Failed to save project update.")
                    }
                }
            }
        }
        return target
    }

    /**
     * Awards XP strictly on the User Profile, unlocks any new 10-level badges (10..100),
     * sets questPassed at Level 100, persists to `/users/{uid}`, and enqueues celebration dialogs.
     */
    private fun awardUserProfileXp(
        deltaXp: Int,
        activeProjectIdOverride: String? = null
    ) {
        if (deltaXp <= 0) return
        val current = _uiState.value
        val updatedXp = (current.totalXp + deltaXp).coerceAtMost(10_000_000)
        val newRank = BARank.fromXp(updatedXp)
        val alreadyUnlocked = current.unlockedMilestoneLevels.toSet()
        val newlyUnlocked = MilestoneProgression.newlyUnlockedBadges(
            newLevel = newRank.level,
            alreadyUnlockedLevels = alreadyUnlocked
        )
        val mergedUnlocked = (alreadyUnlocked + newlyUnlocked.map { it.level }).sorted()
        val passedQuest = current.hasPassedBAQuest || newRank.isQuestPassed

        _uiState.update { state ->
            state.copy(
                totalXp = updatedXp,
                unlockedMilestoneLevels = mergedUnlocked,
                hasPassedBAQuest = passedQuest,
                activeProjectId = activeProjectIdOverride ?: state.activeProjectId
            )
        }
        enqueueCelebrations(newlyUnlocked)

        viewModelScope.launch {
            if (isGuestMode) {
                dataStore.updateState { stored ->
                    stored.copy(
                        totalXp = updatedXp,
                        unlockedMilestoneLevels = mergedUnlocked,
                        hasPassedBAQuest = passedQuest,
                        activeProjectId = activeProjectIdOverride ?: stored.activeProjectId
                    )
                }
            } else {
                firestoreRepository.updateUserProgression(
                    totalXp = updatedXp,
                    unlockedMilestoneLevels = mergedUnlocked,
                    questPassed = passedQuest,
                    activeProjectId = activeProjectIdOverride
                ).onFailure { err ->
                    Log.w(TAG, "Failed to sync user XP progression", err)
                }
            }
        }
    }

    fun setRequirementReviewStatus(requirementId: String, status: RequirementReviewStatus) {
        val project = _uiState.value.activeProject ?: return
        // Phase 1 honesty rule: Learner review (CONFIRMED) stays distinct from explicit stakeholder VALIDATED.
        updateActiveProjectInCloud(project.id) { p ->
            val ws = p.analysisWorkspace
            val previous = ws.requirementStatuses[requirementId] ?: RequirementReviewStatus.PENDING
            val nextHistory = ProjectStateValidator.appendRequirementHistory(
                existingHistory = ws.requirementHistory,
                requirementId = requirementId,
                previousStatus = previous,
                newStatus = status,
                actor = if (status.isStakeholderValidated) "Learner BA + Stakeholder" else "Learner BA",
                note = when (status) {
                    RequirementReviewStatus.NEEDS_CLARIFICATION -> "Flagged for stakeholder clarification"
                    RequirementReviewStatus.VALIDATED -> "Explicitly marked Validated after stakeholder confirmation"
                    RequirementReviewStatus.CONFIRMED -> "Reviewed by learner (awaiting stakeholder validation)"
                    else -> ""
                }
            )
            p.copy(
                analysisWorkspace = ws.copy(
                    requirementStatuses = ws.requirementStatuses + (requirementId to status),
                    requirementHistory = nextHistory
                )
            )
        }
    }

    fun confirmAllPendingRequirements() {
        val project = _uiState.value.activeProject ?: return
        val items = BAAnalysisEngine.buildRequirementItems(project)
        val hasDiscovery = BAAnalysisEngine.countStakeholdersDiscovered(project) > 0
        // Bulk review only marks pending items as learner-reviewed (CONFIRMED); it never auto-validates or approves them.
        val targetStatus = RequirementReviewStatus.CONFIRMED
        updateActiveProjectInCloud(project.id) { p ->
            val ws = p.analysisWorkspace
            val updatedStatuses = ws.requirementStatuses.toMutableMap()
            var nextHistory = ws.requirementHistory
            items.forEach { item ->
                val current = updatedStatuses[item.id] ?: RequirementReviewStatus.PENDING
                if (!current.needsClarification && !current.isClearedForBaseline) {
                    updatedStatuses[item.id] = targetStatus
                    nextHistory = ProjectStateValidator.appendRequirementHistory(
                        existingHistory = nextHistory,
                        requirementId = item.id,
                        previousStatus = current,
                        newStatus = targetStatus,
                        actor = "Learner BA",
                        note = if (hasDiscovery) {
                            "Bulk marked Reviewed by learner — verify flagged items and analysis notes before approval"
                        } else {
                            "Reviewed by learner — stakeholder discovery still required before approval"
                        }
                    )
                }
            }
            p.copy(
                analysisWorkspace = ws.copy(
                    requirementStatuses = updatedStatuses,
                    requirementHistory = nextHistory
                )
            )
        }
        _uiState.update {
            it.copy(
                toastMessage = if (!hasDiscovery) {
                    "Pending requirements marked Reviewed. Interview at least 1 stakeholder before approving the baseline."
                } else {
                    "Pending requirements marked Reviewed (not yet approved). Review any flagged items and analysis notes to approve."
                }
            )
        }
    }

    fun setStoryMoSCoW(storyCode: String, priority: MoSCoWPriority) {
        val project = _uiState.value.activeProject ?: return
        updateActiveProjectInCloud(project.id) { p ->
            val ws = p.analysisWorkspace
            p.copy(
                analysisWorkspace = ws.copy(
                    storyMoscowRatings = ws.storyMoscowRatings + (storyCode to priority)
                )
            )
        }
    }

    fun saveAnalysisNotes(problemStatement: String, riskAndAssumption: String) {
        val project = _uiState.value.activeProject ?: return
        val cleanProblem = problemStatement.trim()
        val cleanRisk = riskAndAssumption.trim()
        if (project.analysisWorkspace.problemStatementNote == cleanProblem &&
            project.analysisWorkspace.riskAndAssumptionNote == cleanRisk
        ) {
            return
        }
        updateActiveProjectInCloud(project.id) { p ->
            p.copy(
                analysisWorkspace = p.analysisWorkspace.copy(
                    problemStatementNote = cleanProblem,
                    riskAndAssumptionNote = cleanRisk
                )
            )
        }
    }

    fun confirmRequirementsBaseline() {
        val project = _uiState.value.activeProject ?: return
        val progress = BAAnalysisEngine.evaluateProgress(project)
        if (progress.isAlreadyConfirmed) {
            _uiState.update { it.copy(showAnalysisWorkbench = false) }
            return
        }
        if (!progress.isReadyToConfirmBaseline) {
            val firstMissing = progress.missingSteps.firstOrNull()
                ?: "Complete stakeholder discovery and requirements review first."
            _uiState.update { it.copy(toastMessage = firstMissing) }
            return
        }

        val items = BAAnalysisEngine.buildRequirementItems(project)
        var xpToAward = 0
        updateActiveProjectInCloud(project.id) { p ->
            val ws = p.analysisWorkspace
            val claim = ProjectXpLedger.claimSingleEvent(
                existingEventIds = ws.awardedXpEventIds,
                eventId = ProjectXpLedger.baselineApprovedEvent(p.id),
                xpAmount = BAAnalysisEngine.BASELINE_CONFIRMATION_XP
            )
            xpToAward = claim.xpToAward
            val approvedStatuses = ws.requirementStatuses.toMutableMap()
            items.forEach { item ->
                val cur = approvedStatuses[item.id] ?: RequirementReviewStatus.PENDING
                if (cur != RequirementReviewStatus.DEFERRED && cur != RequirementReviewStatus.REJECTED) {
                    approvedStatuses[item.id] = RequirementReviewStatus.APPROVED
                }
            }
            val nextHistory = ProjectStateValidator.appendRequirementHistory(
                existingHistory = ws.requirementHistory,
                requirementId = "baseline",
                previousStatus = RequirementReviewStatus.VALIDATED,
                newStatus = RequirementReviewStatus.APPROVED,
                actor = "Learner BA + Stakeholders",
                note = "Formal requirements baseline approved after stakeholder discovery"
            )
            p.copy(
                analysisWorkspace = ws.copy(
                    requirementStatuses = approvedStatuses,
                    isRequirementsConfirmed = true,
                    confirmedAtMillis = System.currentTimeMillis(),
                    awardedXpEventIds = claim.updatedAwardedEventIds,
                    requirementHistory = nextHistory
                )
            )
        }
        if (xpToAward > 0) {
            awardUserProfileXp(xpToAward)
        }
        _uiState.update {
            it.copy(
                showAnalysisWorkbench = false,
                toastMessage = if (xpToAward > 0) {
                    "Requirements baseline approved! +$xpToAward XP"
                } else {
                    "Requirements baseline approved!"
                }
            )
        }
    }

    // --- Scenario-Adaptive BA Career Lifecycle Actions ---

    fun submitLifecycleDecision(stepId: String, optionIndex: Int) {
        val project = _uiState.value.activeProject ?: return
        val step = BALifecycleEngine.buildStepsForProject(project).firstOrNull { it.id == stepId } ?: return
        val isBestChoice = step.decisionChallenge.options.getOrNull(optionIndex)?.isBestBaChoice == true

        var xpToAward = 0
        updateActiveProjectInCloud(project.id) { p ->
            val ws = p.analysisWorkspace
            val claim = if (isBestChoice) {
                ProjectXpLedger.claimSingleEvent(
                    existingEventIds = ws.awardedXpEventIds,
                    eventId = ProjectXpLedger.lifecycleDecisionEvent(stepId),
                    xpAmount = BALifecycleEngine.BEST_DECISION_XP
                )
            } else {
                null
            }
            xpToAward = claim?.xpToAward ?: 0
            p.copy(
                analysisWorkspace = ws.copy(
                    lifecycleDecisionAnswers = ws.lifecycleDecisionAnswers + (stepId to optionIndex),
                    awardedXpEventIds = claim?.updatedAwardedEventIds ?: ws.awardedXpEventIds
                )
            )
        }
        if (xpToAward > 0) {
            awardUserProfileXp(xpToAward)
        }
    }

    fun saveLifecycleUserNote(stepId: String, note: String) {
        val project = _uiState.value.activeProject ?: return
        val cleaned = note.trim()
        if (project.analysisWorkspace.lifecycleUserNotes[stepId] == cleaned) return
        updateActiveProjectInCloud(project.id) { p ->
            val ws = p.analysisWorkspace
            p.copy(
                analysisWorkspace = ws.copy(
                    lifecycleUserNotes = ws.lifecycleUserNotes + (stepId to cleaned)
                )
            )
        }
        _uiState.update { it.copy(toastMessage = "BA reflection saved to your project workspace") }
    }

    fun saveLifecycleLabEntry(key: String, value: String) {
        val project = _uiState.value.activeProject ?: return
        if (project.analysisWorkspace.lifecycleLabData[key] == value) return
        updateActiveProjectInCloud(project.id) { p ->
            val ws = p.analysisWorkspace
            p.copy(
                analysisWorkspace = ws.copy(
                    lifecycleLabData = ws.lifecycleLabData + (key to value)
                )
            )
        }
    }

    fun dismissLifecycleCompletionFeedback() {
        _uiState.update { it.copy(lifecycleCompletionFeedback = null) }
    }

    fun saveFunnelFinding(
        selectedStageIndex: Int?,
        observation: String,
        evidenceRequest: String,
        timingAnswer: FunnelTimingAnswer?,
        assisted: Boolean
    ): FunnelValidationResult? {
        val project = _uiState.value.activeProject ?: return null
        val stages = BALifecycleEngine.funnelStagesFor(project)
        val validation = BALifecycleEngine.validateFunnelSubmission(
            stages = stages,
            selectedStageIndex = selectedStageIndex,
            observation = observation,
            evidenceRequest = evidenceRequest,
            timingAnswer = timingAnswer
        )
        updateActiveProjectInCloud(project.id) { p ->
            val ws = p.analysisWorkspace
            val updatedLab = ws.lifecycleLabData.toMutableMap().apply {
                if (selectedStageIndex != null) put(FunnelLabKeys.SELECTED_STAGE, selectedStageIndex.toString())
                put(FunnelLabKeys.OBSERVATION, observation.trim())
                put(FunnelLabKeys.EVIDENCE_REQUEST, evidenceRequest.trim())
                if (timingAnswer != null) put(FunnelLabKeys.TIMING_ANSWER, timingAnswer.name)
                if (validation.isValid) put(FunnelLabKeys.SUBMITTED, "1")
                if (assisted) put(FunnelLabKeys.ASSISTED, "1")
            }
            p.copy(analysisWorkspace = ws.copy(lifecycleLabData = updatedLab))
        }
        return validation
    }

    fun completeLifecycleStep(stepId: String) {
        val project = _uiState.value.activeProject ?: return
        val allSteps = BALifecycleEngine.buildStepsForProject(project)
        val stepIndex = allSteps.indexOfFirst { it.id == stepId }
        if (stepIndex < 0) return
        val step = allSteps[stepIndex]
        val alreadyCompleted = stepId in project.analysisWorkspace.completedLifecycleSteps
        if (alreadyCompleted) return

        // Domain-layer gate for the first funnel discovery task
        if (stepId == "p1_funnel") {
            val validation = BALifecycleEngine.validateFunnelCompletion(project)
            if (!validation.isValid) {
                _uiState.update { it.copy(toastMessage = validation.guidingFeedback) }
                return
            }
        }

        val wasAssisted = project.analysisWorkspace.lifecycleLabData[FunnelLabKeys.ASSISTED] == "1" &&
            stepId == "p1_funnel"
        var xpToAward = 0
        updateActiveProjectInCloud(project.id) { p ->
            val ws = p.analysisWorkspace
            val claim = ProjectXpLedger.claimSingleEvent(
                existingEventIds = ws.awardedXpEventIds,
                eventId = ProjectXpLedger.lifecycleStepEvent(stepId),
                xpAmount = step.xpReward
            )
            xpToAward = claim.xpToAward
            p.copy(
                analysisWorkspace = ws.copy(
                    completedLifecycleSteps = (ws.completedLifecycleSteps + stepId).distinct(),
                    awardedXpEventIds = claim.updatedAwardedEventIds
                )
            )
        }
        if (xpToAward > 0) {
            awardUserProfileXp(xpToAward)
        }
        val nextStep = allSteps.getOrNull(stepIndex + 1)
        val unlockedSummary = if (nextStep != null) {
            "Unlocked ${nextStep.stepCode}: ${nextStep.title}"
        } else {
            "All ${allSteps.size} Studio lifecycle tasks complete"
        }
        _uiState.update {
            it.copy(
                lifecycleCompletionFeedback = LifecycleCompletionFeedback(
                    eventId = UUID.randomUUID().toString(),
                    projectId = project.id,
                    stepId = step.id,
                    stepCode = step.stepCode,
                    stepTitle = step.title,
                    skillTag = step.skillTag,
                    unlockedSummary = unlockedSummary,
                    xpAwarded = xpToAward,
                    wasAssisted = wasAssisted
                ),
                toastMessage = if (xpToAward > 0) {
                    "Step ${step.stepCode} completed! +$xpToAward XP"
                } else {
                    "Step ${step.stepCode} completed!"
                }
            )
        }
    }

    fun dismissCurrentCelebration() {
        _uiState.update { current ->
            current.copy(pendingCelebrations = current.pendingCelebrations.drop(1))
        }
    }

    fun replayMilestoneBadge(level: Int) {
        val state = _uiState.value
        val isEarned = level in state.unlockedMilestoneLevels || state.currentRank.level >= level
        if (!isEarned) return
        val badge = MilestoneProgression.badgeForLevel(level) ?: return
        _uiState.update { current ->
            if (current.pendingCelebrations.any { it.level == level }) {
                current
            } else {
                current.copy(pendingCelebrations = listOf(badge) + current.pendingCelebrations)
            }
        }
    }

    private fun enqueueCelebrations(badges: List<MilestoneBadge>) {
        if (badges.isEmpty()) return
        _uiState.update { current ->
            val existingLevels = current.pendingCelebrations.map { it.level }.toSet()
            val fresh = badges.filterNot { it.level in existingLevels }
            if (fresh.isEmpty()) current else current.copy(pendingCelebrations = current.pendingCelebrations + fresh)
        }
    }

    fun selectDomainHint(domain: String) {
        _uiState.update { it.copy(selectedDomainHint = domain) }
    }

    fun setThemeDark(isDark: Boolean) {
        val pref = if (isDark) ThemePreference.DARK else ThemePreference.LIGHT
        _uiState.update { it.copy(themePreference = pref) }
        viewModelScope.launch {
            if (isGuestMode) {
                dataStore.updateState { it.copy(themePreference = pref) }
            } else {
                firestoreRepository.updateUserPreferences(themePreference = pref)
            }
        }
    }

    fun selectProject(projectId: String) {
        _uiState.update { current ->
            val switchedProject = current.activeProjectId != projectId
            val targetProject = current.projects.firstOrNull { it.id == projectId }
            val phase = stakeholderStateMachine.resolvePhase(targetProject)
            current.copy(
                activeQuiz = null,
                activeProjectId = projectId,
                pendingChatDraft = if (switchedProject) null else current.pendingChatDraft,
                guidedDiscoveryFeedbackState = if (switchedProject) DiscoveryFeedbackState.Idle else current.guidedDiscoveryFeedbackState,
                guidedDiscoveryStage = if (switchedProject) GuidedDiscoveryStage.BRIEF else current.guidedDiscoveryStage,
                isGuidedDiscoveryActive = if (switchedProject) false else current.isGuidedDiscoveryActive,
                showAnalysisWorkbench = if (switchedProject) false else current.showAnalysisWorkbench,
                showConfusionHelper = if (switchedProject) false else current.showConfusionHelper,
                pendingCelebrations = if (switchedProject) emptyList() else current.pendingCelebrations,
                lifecycleCompletionFeedback = if (switchedProject) null else current.lifecycleCompletionFeedback,
                errorMessage = if (switchedProject) null else current.errorMessage,
                toastMessage = if (switchedProject) null else current.toastMessage,
                currentProjectPhase = phase,
                currentPhaseGoal = stakeholderStateMachine.phaseGoalFor(phase, current.selectedPersona),
                currentPhaseProbes = stakeholderStateMachine.recommendedProbesFor(phase, current.selectedPersona),
                currentRoundtableGoal = stakeholderStateMachine.roundtableGoalFor(phase),
                currentRoundtableProbes = stakeholderStateMachine.roundtableProbesFor(phase),
                stakeholderProfiles = stakeholderStateMachine.profilesForProject(targetProject)
            )
        }
        viewModelScope.launch {
            if (isGuestMode) {
                dataStore.updateState { it.copy(activeProjectId = projectId) }
            } else {
                firestoreRepository.updateUserPreferences(activeProjectId = projectId)
            }
        }
    }

    fun deleteProject(projectId: String) {
        stakeholderStateMachine.resetProjectCursors(projectId)
        val remaining = _uiState.value.projects.filterNot { it.id == projectId }
        val nextActive = if (_uiState.value.activeProjectId == projectId) {
            remaining.firstOrNull()?.id
        } else {
            _uiState.value.activeProjectId
        }
        _uiState.update { current ->
            val nextProject = remaining.firstOrNull { it.id == nextActive } ?: remaining.firstOrNull()
            current.copy(
                projects = remaining,
                activeProjectId = nextActive,
                activeQuiz = if (current.activeQuiz?.projectId == projectId) null else current.activeQuiz,
                stakeholderProfiles = stakeholderStateMachine.profilesForProject(nextProject)
            )
        }
        viewModelScope.launch {
            if (isGuestMode) {
                dataStore.updateState { stored ->
                    stored.copy(
                        projects = stored.projects.filterNot { it.id == projectId },
                        activeProjectId = nextActive
                    )
                }
            } else {
                firestoreRepository.deleteProject(projectId).onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = err.localizedMessage ?: "Failed to delete project.")
                    }
                }
                if (nextActive != null) {
                    firestoreRepository.updateUserPreferences(activeProjectId = nextActive)
                }
            }
        }
    }

    /**
     * Generates a rich BA project simulation locally on-device scaled strictly to the
     * signed-in User Profile's current BA Level (`currentRank.level`), then saves it to
     * the user's personal Firestore project history.
     */
    fun generateNewProject(
        openWorkbenchAfterCreate: Boolean = false,
        forceBeginnerDifficulty: Boolean = false,
        onCreated: ((BAProject) -> Unit)? = null
    ) {
        if (_uiState.value.isGeneratingProject) return
        val domainHint = _uiState.value.selectedDomainHint
        val existingTitles = _uiState.value.projects.map { it.title }.toSet()
        val userLevel = if (forceBeginnerDifficulty) {
            ProjectDifficulty.STARTER.minLevel
        } else {
            _uiState.value.currentRank.level
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingProject = true, errorMessage = null) }
            try {
                // Ensure parent user document exists before creating subcollection project
                if (!isGuestMode && !profileReady) {
                    val state = _uiState.value
                    firestoreRepository.ensureUserProfile(
                        displayName = state.userDisplayName,
                        email = state.userEmail,
                        photoUrl = state.userPhotoUrl
                    )
                    profileReady = true
                }

                delay(240L)
                val newProject = withContext(Dispatchers.IO) {
                    projectScenarioEngine.generateProject(
                        domainHint = domainHint,
                        existingTitles = existingTitles,
                        userLevel = userLevel
                    )
                }

                if (isGuestMode) {
                    dataStore.updateState { stored ->
                        val updatedProjects = listOf(newProject) + stored.projects.filterNot { it.id == newProject.id }
                        stored.copy(
                            projects = updatedProjects,
                            activeProjectId = newProject.id
                        )
                    }
                } else {
                    val createResult = firestoreRepository.createProject(newProject)
                    if (createResult.isFailure) {
                        throw createResult.exceptionOrNull()
                            ?: IllegalStateException("Could not save new project to cloud history.")
                    }
                }

                val xpReward = MilestoneProgression.projectCreationXp(newProject.difficultyTier)
                _uiState.update { current ->
                    val updatedProjects = listOf(newProject) + current.projects.filterNot { it.id == newProject.id }
                    val phase = stakeholderStateMachine.resolvePhase(newProject)
                    current.copy(
                        projects = updatedProjects,
                        activeProjectId = newProject.id,
                        isGeneratingProject = false,
                        activeQuiz = null,
                        showAnalysisWorkbench = openWorkbenchAfterCreate,
                        analysisWorkbenchInitialTab = 0,
                        currentProjectPhase = phase,
                        currentPhaseGoal = stakeholderStateMachine.phaseGoalFor(phase, current.selectedPersona),
                        currentPhaseProbes = stakeholderStateMachine.recommendedProbesFor(phase, current.selectedPersona),
                        currentRoundtableGoal = stakeholderStateMachine.roundtableGoalFor(phase),
                        currentRoundtableProbes = stakeholderStateMachine.roundtableProbesFor(phase),
                        stakeholderProfiles = stakeholderStateMachine.profilesForProject(newProject),
                        toastMessage = if (openWorkbenchAfterCreate) {
                            "${newProject.difficultyLabel} project created! Review requirements to begin (+$xpReward XP)"
                        } else {
                            "${newProject.difficultyLabel} project ready — start with the sponsor problem and stakeholder discovery (+$xpReward XP)"
                        }
                    )
                }
                awardUserProfileXp(xpReward, activeProjectIdOverride = newProject.id)
                onCreated?.invoke(newProject)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Project generation failed", e)
                _uiState.update {
                    it.copy(
                        isGeneratingProject = false,
                        errorMessage = e.localizedMessage
                            ?: "Could not create a new project simulation. Please try again."
                    )
                }
            }
        }
    }

    // --- Guided First-Time Discovery Mission (reuses existing projects, chat & analysisWorkspace notes) ---

    fun dismissFirstTimeMissionChoice() {
        _uiState.update { it.copy(firstMissionChoiceSeen = true) }
        viewModelScope.launch {
            dataStore.setFirstMissionChoiceSeen(true)
        }
    }

    fun startGuidedDiscoveryMission(onReady: () -> Unit) {
        _uiState.update {
            it.copy(
                firstMissionChoiceSeen = true,
                guidedDiscoveryStage = GuidedDiscoveryStage.BRIEF,
                guidedDiscoveryFeedbackState = DiscoveryFeedbackState.Idle,
                isGuidedDiscoveryActive = true
            )
        }
        viewModelScope.launch {
            dataStore.setFirstMissionChoiceSeen(true)
        }

        val existingProject = FirstTimeDiscoveryPolicy.selectBeginnerProjectToReuse(_uiState.value.projects)
        if (existingProject != null) {
            selectProject(existingProject.id)
            onReady()
        } else {
            generateNewProject(
                openWorkbenchAfterCreate = false,
                forceBeginnerDifficulty = true,
                onCreated = { onReady() }
            )
        }
    }

    fun openGuidedDiscoveryBrief() {
        _uiState.update {
            it.copy(
                isGuidedDiscoveryActive = true,
                guidedDiscoveryStage = GuidedDiscoveryStage.BRIEF
            )
        }
    }

    fun openGuidedDiscoveryNotes() {
        _uiState.update {
            it.copy(
                isGuidedDiscoveryActive = true,
                guidedDiscoveryStage = GuidedDiscoveryStage.NOTES
            )
        }
    }

    fun exitGuidedDiscovery() {
        _uiState.update {
            it.copy(
                isGuidedDiscoveryActive = false,
                guidedDiscoveryFeedbackState = DiscoveryFeedbackState.Idle
            )
        }
    }

    fun saveDiscoveryProblemStatement(problemStatement: String) {
        val project = _uiState.value.activeProject ?: return
        val cleaned = problemStatement.trim()
        saveAnalysisNotes(
            problemStatement = cleaned,
            riskAndAssumption = project.analysisWorkspace.riskAndAssumptionNote
        )
        _uiState.update { it.copy(toastMessage = "Discovery notes saved to your project") }
    }

    fun clearDiscoveryFeedbackState() {
        _uiState.update { it.copy(guidedDiscoveryFeedbackState = DiscoveryFeedbackState.Idle) }
    }

    fun requestDiscoveryMentorFeedback(rawProblemStatement: String) {
        val project = _uiState.value.activeProject ?: return
        val cleaned = rawProblemStatement.trim()
        if (cleaned.length < FirstTimeDiscoveryPolicy.MIN_NOTE_CHARS_FOR_FEEDBACK) {
            _uiState.update {
                it.copy(
                    guidedDiscoveryFeedbackState = DiscoveryFeedbackState.Error(
                        "Write at least a short sentence in your own words before asking the AI Mentor for feedback."
                    )
                )
            }
            return
        }

        // Persist the learner's latest draft into existing problemStatementNote first
        saveAnalysisNotes(
            problemStatement = cleaned,
            riskAndAssumption = project.analysisWorkspace.riskAndAssumptionNote
        )

        val targetPersona = FirstTimeDiscoveryPolicy.buildBrief(project).targetPersona
        val transcriptSummary = FirstTimeDiscoveryPolicy.formatTranscriptForPrompt(
            FirstTimeDiscoveryPolicy.buildTranscript(project, targetPersona)
        )

        viewModelScope.launch {
            _uiState.update { it.copy(guidedDiscoveryFeedbackState = DiscoveryFeedbackState.Loading) }
            try {
                val feedback = withTimeout(60_000L) {
                    geminiRepository.reviewDiscoveryProblemStatement(
                        project = project,
                        transcriptSummary = transcriptSummary,
                        learnerProblemStatement = cleaned
                    )
                }
                _uiState.update {
                    it.copy(guidedDiscoveryFeedbackState = DiscoveryFeedbackState.Success(feedback))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: AiMentorUnavailableException) {
                Log.w(TAG, "AI Mentor feedback unavailable: Firebase AI Logic / App Check not enabled")
                _uiState.update {
                    it.copy(
                        guidedDiscoveryFeedbackState = DiscoveryFeedbackState.Unavailable(
                            e.message ?: "Live AI Mentor is not enabled yet. Your discovery notes are saved — use the rubric below to self-check your draft or continue to the next task."
                        )
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Discovery AI Mentor feedback failed", e)
                _uiState.update {
                    it.copy(
                        guidedDiscoveryFeedbackState = DiscoveryFeedbackState.Error(formatFriendlyError(e))
                    )
                }
            }
        }
    }

    fun selectPersona(persona: StakeholderPersona) {
        _uiState.update { current ->
            val phase = stakeholderStateMachine.resolvePhase(current.activeProject)
            current.copy(
                selectedPersona = persona,
                chatRoomMode = ChatRoomMode.ONE_ON_ONE,
                currentProjectPhase = phase,
                currentPhaseGoal = stakeholderStateMachine.phaseGoalFor(phase, persona),
                currentPhaseProbes = stakeholderStateMachine.recommendedProbesFor(phase, persona),
                currentRoundtableGoal = stakeholderStateMachine.roundtableGoalFor(phase),
                currentRoundtableProbes = stakeholderStateMachine.roundtableProbesFor(phase)
            )
        }
    }

    fun selectChatRoomMode(mode: ChatRoomMode) {
        _uiState.update { current ->
            val phase = stakeholderStateMachine.resolvePhase(current.activeProject)
            current.copy(
                chatRoomMode = mode,
                currentProjectPhase = phase,
                currentRoundtableGoal = stakeholderStateMachine.roundtableGoalFor(phase),
                currentRoundtableProbes = stakeholderStateMachine.roundtableProbesFor(phase)
            )
        }
    }

    fun openRoundtableForProject(projectId: String? = null) {
        val targetId = projectId ?: _uiState.value.activeProject?.id
        _uiState.update { current ->
            val targetProject = current.projects.firstOrNull { it.id == targetId } ?: current.activeProject
            val phase = stakeholderStateMachine.resolvePhase(targetProject)
            current.copy(
                chatRoomMode = ChatRoomMode.ROUNDTABLE,
                roundtableParticipants = StakeholderPersona.entries.toSet(),
                currentProjectPhase = phase,
                currentRoundtableGoal = stakeholderStateMachine.roundtableGoalFor(phase),
                currentRoundtableProbes = stakeholderStateMachine.roundtableProbesFor(phase)
            )
        }
        if (targetId != null && _uiState.value.activeProjectId != targetId) {
            selectProject(targetId)
        }
    }

    fun toggleRoundtableParticipant(persona: StakeholderPersona) {
        _uiState.update { current ->
            val existing = current.roundtableParticipants
            val updated = if (persona in existing) {
                if (existing.size <= 1) {
                    return@update current.copy(toastMessage = "Keep at least 1 stakeholder seated at the table")
                }
                existing - persona
            } else {
                existing + persona
            }
            current.copy(roundtableParticipants = updated)
        }
    }

    fun toggleMentorMode(enabled: Boolean) {
        _uiState.update { it.copy(mentorModeEnabled = enabled) }
        viewModelScope.launch {
            if (isGuestMode) {
                dataStore.updateState { it.copy(mentorModeEnabled = enabled) }
            } else {
                firestoreRepository.updateUserPreferences(mentorModeEnabled = enabled)
            }
        }
    }

    fun toggleAutoSpeak(enabled: Boolean) {
        _uiState.update { it.copy(autoSpeakEnabled = enabled) }
        viewModelScope.launch {
            if (isGuestMode) {
                dataStore.updateState { it.copy(autoSpeakEnabled = enabled) }
            } else {
                firestoreRepository.updateUserPreferences(autoSpeakEnabled = enabled)
            }
        }
    }

    fun updatePersonaVoicePitch(persona: StakeholderPersona, pitch: Float) {
        val sanitized = clampVoicePitch(pitch)
        val updated = _uiState.value.personaVoicePitchOverrides + (persona.name to sanitized)
        _uiState.update { it.copy(personaVoicePitchOverrides = updated) }
        viewModelScope.launch {
            if (isGuestMode) {
                dataStore.updateState { it.copy(personaVoicePitchOverrides = updated) }
            } else {
                firestoreRepository.updateUserPreferences(personaVoicePitchOverrides = updated)
            }
        }
    }

    fun applyDistinctPitchPreset() {
        _uiState.update {
            it.copy(
                personaVoicePitchOverrides = MAX_CONTRAST_VOICE_PITCHES,
                toastMessage = "Max Contrast voice pitches applied across all 4 stakeholders"
            )
        }
        viewModelScope.launch {
            if (isGuestMode) {
                dataStore.updateState { it.copy(personaVoicePitchOverrides = MAX_CONTRAST_VOICE_PITCHES) }
            } else {
                firestoreRepository.updateUserPreferences(personaVoicePitchOverrides = MAX_CONTRAST_VOICE_PITCHES)
            }
        }
    }

    fun resetAllVoicePitches() {
        _uiState.update {
            it.copy(
                personaVoicePitchOverrides = emptyMap(),
                toastMessage = "Natural human voice pitches restored"
            )
        }
        viewModelScope.launch {
            if (isGuestMode) {
                dataStore.updateState { it.copy(personaVoicePitchOverrides = emptyMap()) }
            } else {
                firestoreRepository.updateUserPreferences(personaVoicePitchOverrides = emptyMap())
            }
        }
    }

    fun openStakeholderChat(projectId: String, persona: StakeholderPersona) {
        _uiState.update { current ->
            val targetProject = current.projects.firstOrNull { it.id == projectId } ?: current.activeProject
            val phase = stakeholderStateMachine.resolvePhase(targetProject)
            current.copy(
                selectedPersona = persona,
                chatRoomMode = ChatRoomMode.ONE_ON_ONE,
                currentProjectPhase = phase,
                currentPhaseGoal = stakeholderStateMachine.phaseGoalFor(phase, persona),
                currentPhaseProbes = stakeholderStateMachine.recommendedProbesFor(phase, persona),
                currentRoundtableGoal = stakeholderStateMachine.roundtableGoalFor(phase),
                currentRoundtableProbes = stakeholderStateMachine.roundtableProbesFor(phase)
            )
        }
        if (_uiState.value.activeProjectId != projectId) {
            selectProject(projectId)
        }
    }

    fun toggleDecisionPin(projectId: String, personaKey: String, messageId: String) {
        var nowPinned = false
        updateActiveProjectInCloud(projectId) { project ->
            val inRoundtable = project.roundtableMessages.any { it.id == messageId }
            if (inRoundtable) {
                val updatedRt = project.roundtableMessages.map { msg ->
                    if (msg.id == messageId) {
                        nowPinned = !msg.isDecisionPinned
                        msg.copy(isDecisionPinned = nowPinned)
                    } else msg
                }
                project.copy(roundtableMessages = updatedRt)
            } else {
                val existing = project.chatsByPersona[personaKey].orEmpty()
                val updated = existing.map { msg ->
                    if (msg.id == messageId) {
                        nowPinned = !msg.isDecisionPinned
                        msg.copy(isDecisionPinned = nowPinned)
                    } else msg
                }
                project.copy(chatsByPersona = project.chatsByPersona + (personaKey to updated))
            }
        }
        _uiState.update {
            it.copy(
                toastMessage = if (nowPinned) {
                    "Saved to Meeting Log decisions"
                } else {
                    "Removed from pinned decisions"
                }
            )
        }
    }

    fun saveDecisionNote(projectId: String, personaKey: String, messageId: String, rawNote: String) {
        val cleaned = rawNote.trim().ifEmpty { null }
        updateActiveProjectInCloud(projectId) { project ->
            val inRoundtable = project.roundtableMessages.any { it.id == messageId }
            if (inRoundtable) {
                val updatedRt = project.roundtableMessages.map { msg ->
                    if (msg.id == messageId) {
                        msg.copy(isDecisionPinned = true, decisionNote = cleaned)
                    } else msg
                }
                project.copy(roundtableMessages = updatedRt)
            } else {
                val existing = project.chatsByPersona[personaKey].orEmpty()
                val updated = existing.map { msg ->
                    if (msg.id == messageId) {
                        msg.copy(isDecisionPinned = true, decisionNote = cleaned)
                    } else msg
                }
                project.copy(chatsByPersona = project.chatsByPersona + (personaKey to updated))
            }
        }
        _uiState.update { it.copy(toastMessage = "Decision note saved") }
    }

    fun sendChatMessage(rawText: String) {
        val text = rawText.trim()
        val state = _uiState.value
        val project = state.activeProject ?: return
        if (text.isEmpty() || state.isSendingMessage) return

        val persona = state.selectedPersona
        val mentorEnabled = state.mentorModeEnabled
        val existingHistory = project.chatsByPersona[persona.name].orEmpty()
        val previousPhase = stakeholderStateMachine.resolvePhase(project)

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            sender = MessageSender.USER,
            personaKey = persona.name,
            text = text
        )

        viewModelScope.launch {
            _uiState.update { current ->
                val updatedProjects = current.projects.map { p ->
                    if (p.id == project.id) {
                        val updatedList = p.chatsByPersona[persona.name].orEmpty() + userMsg
                        p.copy(chatsByPersona = p.chatsByPersona + (persona.name to updatedList))
                    } else p
                }
                current.copy(projects = updatedProjects, isSendingMessage = true, errorMessage = null)
            }

            delay(280L)

            val turnResult = stakeholderStateMachine.nextStakeholderResponse(
                project = project,
                persona = persona,
                history = existingHistory,
                userMessage = text,
                mentorModeEnabled = mentorEnabled
            )

            val stakeholderMsg = ChatMessage(
                id = UUID.randomUUID().toString(),
                sender = MessageSender.STAKEHOLDER,
                personaKey = persona.name,
                text = turnResult.replyText,
                mentorTip = turnResult.mentorTip,
                moodTag = turnResult.mood.label
            )

            var chatXpToAward = 0
            val updatedProjectSnapshot = updateActiveProjectInCloud(project.id) { p ->
                val existingList = p.chatsByPersona[persona.name].orEmpty()
                val withUserIfMissing = if (existingList.any { it.id == userMsg.id }) {
                    existingList
                } else {
                    existingList + userMsg
                }
                val claim = ProjectXpLedger.claimNextCappedSlot(
                    existingEventIds = p.analysisWorkspace.awardedXpEventIds,
                    maxSlots = ProjectXpLedger.MAX_DISCOVERY_XP_TURNS_PER_STAKEHOLDER,
                    xpAmount = 5,
                    eventIdFactory = { slot -> ProjectXpLedger.chatTurnEvent(persona, slot) }
                )
                chatXpToAward = claim.xpToAward
                p.copy(
                    chatsByPersona = p.chatsByPersona + (persona.name to (withUserIfMissing + stakeholderMsg)),
                    analysisWorkspace = p.analysisWorkspace.copy(
                        awardedXpEventIds = claim.updatedAwardedEventIds
                    )
                )
            }
            if (chatXpToAward > 0) {
                awardUserProfileXp(chatXpToAward)
            }

            val nextPhase = stakeholderStateMachine.resolvePhase(updatedProjectSnapshot ?: project)
            val phaseAdvancedToast = if (nextPhase.stepNumber > previousPhase.stepNumber) {
                "Advanced to ${nextPhase.shortLabel}!"
            } else {
                null
            }

            _uiState.update { current ->
                current.copy(
                    isSendingMessage = false,
                    currentProjectPhase = nextPhase,
                    currentPhaseGoal = stakeholderStateMachine.phaseGoalFor(nextPhase, current.selectedPersona),
                    currentPhaseProbes = stakeholderStateMachine.recommendedProbesFor(nextPhase, current.selectedPersona),
                    currentRoundtableGoal = stakeholderStateMachine.roundtableGoalFor(nextPhase),
                    currentRoundtableProbes = stakeholderStateMachine.roundtableProbesFor(nextPhase),
                    stakeholderProfiles = stakeholderStateMachine.profilesForProject(updatedProjectSnapshot ?: project),
                    toastMessage = phaseAdvancedToast ?: current.toastMessage
                )
            }
        }
    }

    fun sendRoundtableMessage(rawText: String) {
        val text = rawText.trim()
        val state = _uiState.value
        val project = state.activeProject ?: return
        if (text.isEmpty() || state.isSendingMessage) return

        val participants = state.roundtableParticipants.ifEmpty { StakeholderPersona.entries.toSet() }
        val mentorEnabled = state.mentorModeEnabled
        val existingHistory = project.roundtableMessages
        val previousPhase = stakeholderStateMachine.resolvePhase(project)
        val baseTime = System.currentTimeMillis()

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            sender = MessageSender.USER,
            personaKey = "ROUNDTABLE",
            text = text,
            timestampMillis = baseTime
        )

        viewModelScope.launch {
            _uiState.update { current ->
                val updatedProjects = current.projects.map { p ->
                    if (p.id == project.id) {
                        p.copy(roundtableMessages = p.roundtableMessages + userMsg)
                    } else p
                }
                current.copy(projects = updatedProjects, isSendingMessage = true, errorMessage = null)
            }

            delay(320L)

            val turnResult = stakeholderStateMachine.nextRoundtableResponses(
                project = project,
                history = existingHistory,
                userMessage = text,
                activeParticipants = participants,
                mentorModeEnabled = mentorEnabled
            )

            val stakeholderMessages = turnResult.replies.mapIndexed { index, reply ->
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    sender = MessageSender.STAKEHOLDER,
                    personaKey = reply.persona.name,
                    text = reply.replyText,
                    mentorTip = reply.mentorTip,
                    timestampMillis = baseTime + 100L + (index * 50L),
                    moodTag = reply.mood.label
                )
            }

            var roundtableXpToAward = 0
            val updatedProjectSnapshot = updateActiveProjectInCloud(project.id) { p ->
                val withUserIfMissing = if (p.roundtableMessages.any { it.id == userMsg.id }) {
                    p.roundtableMessages
                } else {
                    p.roundtableMessages + userMsg
                }
                val claim = ProjectXpLedger.claimNextCappedSlot(
                    existingEventIds = p.analysisWorkspace.awardedXpEventIds,
                    maxSlots = ProjectXpLedger.MAX_ROUNDTABLE_XP_TURNS,
                    xpAmount = 10,
                    eventIdFactory = { slot -> ProjectXpLedger.roundtableTurnEvent(slot) }
                )
                roundtableXpToAward = claim.xpToAward
                p.copy(
                    roundtableMessages = withUserIfMissing + stakeholderMessages,
                    analysisWorkspace = p.analysisWorkspace.copy(
                        awardedXpEventIds = claim.updatedAwardedEventIds
                    )
                )
            }
            if (roundtableXpToAward > 0) {
                awardUserProfileXp(roundtableXpToAward)
            }

            val nextPhase = stakeholderStateMachine.resolvePhase(updatedProjectSnapshot ?: project)
            val phaseAdvancedToast = if (nextPhase.stepNumber > previousPhase.stepNumber) {
                "Advanced to ${nextPhase.shortLabel}!"
            } else {
                null
            }

            _uiState.update { current ->
                current.copy(
                    isSendingMessage = false,
                    currentProjectPhase = nextPhase,
                    currentPhaseGoal = stakeholderStateMachine.phaseGoalFor(nextPhase, current.selectedPersona),
                    currentPhaseProbes = stakeholderStateMachine.recommendedProbesFor(nextPhase, current.selectedPersona),
                    currentRoundtableGoal = stakeholderStateMachine.roundtableGoalFor(nextPhase),
                    currentRoundtableProbes = stakeholderStateMachine.roundtableProbesFor(nextPhase),
                    stakeholderProfiles = stakeholderStateMachine.profilesForProject(updatedProjectSnapshot ?: project),
                    toastMessage = phaseAdvancedToast ?: current.toastMessage
                )
            }
        }
    }

    fun addUserStory(
        title: String,
        description: String,
        acceptanceCriteria: List<String>,
        priority: StoryPriority,
        storyPoints: Int,
        @Suppress("UNUSED_PARAMETER") column: KanbanColumn = KanbanColumn.BACKLOG
    ) {
        val project = _uiState.value.activeProject ?: return
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        val validation = ProjectStateValidator.validateUserStoryInput(cleanTitle, cleanDesc, storyPoints)
        if (!validation.isValid) {
            _uiState.update { it.copy(toastMessage = validation.issues.first()) }
            return
        }

        val maxExistingCodeNum = project.userStories
            .mapNotNull { it.code.removePrefix("US-").toIntOrNull() }
            .maxOrNull() ?: project.userStories.size
        val nextNumber = maxExistingCodeNum + 1
        val newStory = UserStory(
            id = UUID.randomUUID().toString(),
            code = "US-%02d".format(nextNumber),
            title = cleanTitle,
            description = cleanDesc.ifEmpty { "As a user, I want $cleanTitle so that the workflow is improved." },
            acceptanceCriteria = acceptanceCriteria.map { it.trim() }.filter { it.isNotEmpty() },
            priority = priority,
            storyPoints = storyPoints,
            column = KanbanColumn.BACKLOG
        )

        var xpToAward = 0
        updateActiveProjectInCloud(project.id) { p ->
            val claim = ProjectXpLedger.claimNextCappedSlot(
                existingEventIds = p.analysisWorkspace.awardedXpEventIds,
                maxSlots = ProjectXpLedger.MAX_CUSTOM_STORY_XP_SLOTS,
                xpAmount = 10,
                eventIdFactory = { slot -> ProjectXpLedger.storyCreatedSlotEvent(slot) }
            )
            xpToAward = claim.xpToAward
            p.copy(
                userStories = p.userStories + newStory,
                analysisWorkspace = p.analysisWorkspace.copy(
                    awardedXpEventIds = claim.updatedAwardedEventIds
                )
            )
        }
        if (xpToAward > 0) {
            awardUserProfileXp(xpToAward)
        }
        _uiState.update {
            it.copy(
                toastMessage = if (xpToAward > 0) {
                    "Story ${newStory.code} added to Backlog (+$xpToAward XP)"
                } else {
                    "Story ${newStory.code} added to Backlog"
                }
            )
        }
    }

    fun addAcceptanceCriterion(storyId: String, rawCriterion: String) {
        val project = _uiState.value.activeProject ?: return
        val cleanCriterion = rawCriterion.trim()
        if (cleanCriterion.isEmpty()) return

        updateActiveProjectInCloud(project.id) { p ->
            p.copy(
                userStories = p.userStories.map { s ->
                    if (s.id == storyId) {
                        s.copy(acceptanceCriteria = s.acceptanceCriteria + cleanCriterion)
                    } else s
                }
            )
        }
        _uiState.update { it.copy(toastMessage = "Acceptance criterion added") }
    }

    fun moveStoryToColumn(storyId: String, targetColumn: KanbanColumn) {
        val project = _uiState.value.activeProject ?: return
        val existingStory = project.userStories.firstOrNull { it.id == storyId } ?: return
        if (existingStory.column == targetColumn) return

        val gateCheck = BAGovernanceValidator.validateTransition(project, existingStory, targetColumn)
        if (!gateCheck.isAllowed) {
            _uiState.update {
                it.copy(toastMessage = "${gateCheck.stageRuleTitle}: ${gateCheck.summaryReason}")
            }
            return
        }

        val previousPhase = stakeholderStateMachine.resolvePhase(project)
        val movedIntoDone = existingStory.column != KanbanColumn.DONE && targetColumn == KanbanColumn.DONE
        val candidateDoneXp = if (movedIntoDone) MilestoneProgression.storyDoneXp(project.difficultyTier) else 0
        var awardedDoneXp = 0
        var wasDuplicateDone = false

        val updatedProjectSnapshot = updateActiveProjectInCloud(project.id) { p ->
            val claim = if (movedIntoDone) {
                ProjectXpLedger.claimSingleEvent(
                    existingEventIds = p.analysisWorkspace.awardedXpEventIds,
                    eventId = ProjectXpLedger.storyDoneEvent(storyId),
                    xpAmount = candidateDoneXp
                )
            } else {
                null
            }
            awardedDoneXp = claim?.xpToAward ?: 0
            wasDuplicateDone = claim?.wasDuplicate == true
            p.copy(
                userStories = p.userStories.map { s ->
                    if (s.id == storyId) s.copy(column = targetColumn) else s
                },
                analysisWorkspace = p.analysisWorkspace.copy(
                    awardedXpEventIds = claim?.updatedAwardedEventIds ?: p.analysisWorkspace.awardedXpEventIds
                )
            )
        }
        if (awardedDoneXp > 0) {
            awardUserProfileXp(awardedDoneXp)
        }

        val nextPhase = stakeholderStateMachine.resolvePhase(updatedProjectSnapshot ?: project)
        val toast = when {
            awardedDoneXp > 0 && nextPhase.stepNumber > previousPhase.stepNumber ->
                "${existingStory.code} Done! +$awardedDoneXp XP · ${nextPhase.shortLabel}"
            awardedDoneXp > 0 ->
                "${existingStory.code} marked Done! +$awardedDoneXp XP"
            movedIntoDone && wasDuplicateDone ->
                "${existingStory.code} returned to Done (completion XP already awarded)"
            nextPhase.stepNumber > previousPhase.stepNumber ->
                "Project advanced to ${nextPhase.shortLabel}!"
            else -> null
        }
        if (toast != null) {
            _uiState.update { it.copy(toastMessage = toast) }
        }
    }

    fun deleteUserStory(storyId: String) {
        val project = _uiState.value.activeProject ?: return
        updateActiveProjectInCloud(project.id) { p ->
            p.copy(userStories = p.userStories.filterNot { it.id == storyId })
        }
    }

    fun generateQuizForActiveProject() {
        val state = _uiState.value
        val project = state.activeProject ?: return
        if (state.isGeneratingQuiz) return

        val priorAttemptsForProject = state.quizAttempts.count { it.projectId == project.id }
        val questions = LocalBASimulationEngine.generateProjectQuiz(
            project = project,
            previousAttemptsForProject = priorAttemptsForProject
        )

        _uiState.update {
            it.copy(
                isGeneratingQuiz = false,
                errorMessage = null,
                activeQuiz = ActiveQuizSession(
                    projectId = project.id,
                    projectTitle = project.title,
                    questions = questions
                )
            )
        }
    }

    fun selectQuizOption(optionIndex: Int) {
        val session = _uiState.value.activeQuiz ?: return
        if (session.isAnswerRevealed || session.isCompleted) return
        val currentQuestion = session.questions.getOrNull(session.currentIndex) ?: return
        val isCorrect = optionIndex == currentQuestion.correctIndex

        _uiState.update {
            it.copy(
                activeQuiz = session.copy(
                    selectedOptionIndex = optionIndex,
                    isAnswerRevealed = true,
                    correctCount = if (isCorrect) session.correctCount + 1 else session.correctCount
                )
            )
        }
    }

    fun advanceQuiz() {
        val session = _uiState.value.activeQuiz ?: return
        if (!session.isAnswerRevealed) return

        val nextIndex = session.currentIndex + 1
        if (nextIndex < session.questions.size) {
            _uiState.update {
                it.copy(
                    activeQuiz = session.copy(
                        currentIndex = nextIndex,
                        selectedOptionIndex = null,
                        isAnswerRevealed = false
                    )
                )
            }
        } else {
            var totalEarned = 0
            val targetProject = _uiState.value.projects.firstOrNull { it.id == session.projectId }
            if (targetProject != null) {
                updateActiveProjectInCloud(targetProject.id) { p ->
                    val claim = ProjectXpLedger.claimQuizImprovementXp(
                        existingEventIds = p.analysisWorkspace.awardedXpEventIds,
                        correctCount = session.correctCount,
                        totalQuestions = session.questions.size
                    )
                    totalEarned = claim.xpToAward
                    p.copy(
                        analysisWorkspace = p.analysisWorkspace.copy(
                            awardedXpEventIds = claim.updatedAwardedEventIds
                        )
                    )
                }
            } else {
                val baseXp = session.correctCount * 30
                val perfectBonus = if (session.correctCount == session.questions.size) 50 else 0
                totalEarned = baseXp + perfectBonus
            }

            val attempt = QuizAttempt(
                projectId = session.projectId,
                projectTitle = session.projectTitle,
                score = session.correctCount,
                totalQuestions = session.questions.size,
                xpEarned = totalEarned
            )

            _uiState.update { current ->
                current.copy(
                    activeQuiz = session.copy(
                        isCompleted = true,
                        xpAwarded = totalEarned
                    ),
                    quizAttempts = (listOf(attempt) + current.quizAttempts).take(50)
                )
            }
            if (totalEarned > 0) {
                awardUserProfileXp(totalEarned)
            }

            viewModelScope.launch {
                if (isGuestMode) {
                    dataStore.updateState { stored ->
                        stored.copy(quizAttempts = (listOf(attempt) + stored.quizAttempts).take(50))
                    }
                } else {
                    firestoreRepository.recordQuizAttempt(attempt).onFailure { err ->
                        Log.w(TAG, "Failed to record quiz attempt to Firestore", err)
                    }
                }
            }
        }
    }

    fun exitQuiz() {
        _uiState.update { it.copy(activeQuiz = null) }
    }

    fun selectAssistantMode(mode: AssistantMode) {
        _uiState.update { it.copy(selectedAssistantMode = mode) }
    }

    fun sendAssistantMessage(rawText: String) {
        val text = rawText.trim()
        val state = _uiState.value
        if (text.isEmpty() || state.isAssistantResponding) return

        val project = state.activeProject
        val scopeKey = state.activeAssistantScopeKey
        val mode = state.selectedAssistantMode
        val existingHistory = state.assistantMessagesByScope[scopeKey].orEmpty()

        val userMsg = AssistantMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = text,
            modeName = mode.name,
            modelUsed = mode.modelId
        )

        viewModelScope.launch {
            dataStore.updateState { stored ->
                val updatedThread = stored.assistantMessagesByScope[scopeKey].orEmpty() + userMsg
                stored.copy(
                    assistantMessagesByScope = stored.assistantMessagesByScope + (scopeKey to updatedThread)
                )
            }

            _uiState.update { it.copy(isAssistantResponding = true, errorMessage = null) }

            try {
                val (replyText, modelUsed) = withTimeout(60_000L) {
                    geminiRepository.sendAssistantMessage(
                        project = project,
                        mode = mode,
                        history = existingHistory,
                        userMessage = text
                    )
                }

                val botMsg = AssistantMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = replyText,
                    modeName = mode.name,
                    modelUsed = modelUsed
                )

                dataStore.updateState { stored ->
                    val updatedThread = stored.assistantMessagesByScope[scopeKey].orEmpty() + botMsg
                    stored.copy(
                        assistantMessagesByScope = stored.assistantMessagesByScope + (scopeKey to updatedThread)
                    )
                }
                _uiState.update { it.copy(isAssistantResponding = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Project Assistant chat failed", e)
                _uiState.update {
                    it.copy(
                        isAssistantResponding = false,
                        errorMessage = formatFriendlyError(e)
                    )
                }
            }
        }
    }

    fun clearAssistantHistory() {
        val scopeKey = _uiState.value.activeAssistantScopeKey
        viewModelScope.launch {
            dataStore.updateState { stored ->
                stored.copy(
                    assistantMessagesByScope = stored.assistantMessagesByScope - scopeKey
                )
            }
            _uiState.update { it.copy(toastMessage = "Assistant chat cleared") }
        }
    }

    private fun formatFriendlyError(e: Exception): String = when (e) {
        is AiMentorUnavailableException -> e.message
            ?: "Live AI Mentor is currently unavailable until Firebase AI Logic and App Check setup is completed."
        is TimeoutCancellationException -> "AI Mentor took too long to respond. Your project workspace was safely preserved — please try again."
        is QuotaExceededException -> "AI Mentor rate limit reached. Your progress is safe — please wait a moment and retry."
        is ServerException -> "AI Mentor service error. Your progress is safe — please try again."
        is IOException -> "Network connection error. Your project workspace is saved — check internet access and try again."
        else -> e.localizedMessage ?: "An unexpected error occurred. Your project workspace was preserved."
    }

    class Factory(
        private val currentUserId: String,
        private val isGuestMode: Boolean = false,
        private val displayName: String,
        private val email: String?,
        private val photoUrl: String?,
        private val firestoreRepository: FirestoreUserRepository,
        private val dataStore: BAQuestDataStore,
        private val geminiRepository: GeminiRepository,
        private val projectScenarioEngine: ProjectScenarioEngine
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(BAQuestViewModel::class.java)) {
                return BAQuestViewModel(
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialEmail = email,
                    initialPhotoUrl = photoUrl,
                    firestoreRepository = firestoreRepository,
                    dataStore = dataStore,
                    geminiRepository = geminiRepository,
                    projectScenarioEngine = projectScenarioEngine,
                    isGuestMode = isGuestMode
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
