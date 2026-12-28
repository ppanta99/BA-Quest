package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BALifecycleEngine
import com.example.data.model.BALifecyclePhase
import com.example.data.model.BALifecycleProgressSnapshot
import com.example.data.model.BALifecycleStep
import com.example.data.model.BAProject
import com.example.data.model.InteractiveLabType
import com.example.data.model.StepActionRedirect
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.data.model.CurrentMission
import com.example.data.model.CurrentMissionResolver
import com.example.data.model.LifecycleCompletionFeedback
import com.example.data.model.MissionDestination
import com.example.ui.components.BALifecycleInteractiveLab
import com.example.ui.components.horizontalScreenPadding
import com.example.ui.components.widthClassFor
import com.example.ui.theme.BadgeAmber
import com.example.ui.theme.BadgeCoral
import com.example.ui.theme.BadgeEmerald
import com.example.ui.theme.BadgeIndigo
import com.example.ui.theme.BadgeSky
import com.example.ui.theme.BadgeTeal
import com.example.ui.theme.BadgeViolet
import com.example.ui.theme.baQuestColors
import com.example.viewmodel.BAQuestUiState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

internal object LifecycleStudioDefaults {
    const val ROADMAP_EXPANDED_BY_DEFAULT = false
    const val COMPLETED_TASKS_EXPANDED_BY_DEFAULT = false
    const val MIN_TOUCH_TARGET_DP = 48
}

internal data class LifecycleStepEvidenceSummary(
    val deliverable: String,
    val decisionStatus: String,
    val isDecisionDone: Boolean,
    val isBestDecision: Boolean,
    val labStatus: String,
    val isLabRecorded: Boolean,
    val noteStatus: String,
    val isNoteSaved: Boolean
)

internal object LifecycleStepEvidenceFormatter {
    fun summarize(
        step: BALifecycleStep,
        chosenOptionIndex: Int?,
        savedNote: String,
        labData: Map<String, String>
    ): LifecycleStepEvidenceSummary {
        val chosenOption = chosenOptionIndex?.let { step.decisionChallenge.options.getOrNull(it) }
        val isDecisionDone = chosenOption != null
        val isBestDecision = chosenOption?.isBestBaChoice == true
        val decisionStatus = when {
            isBestDecision -> "Best BA Call (+${BALifecycleEngine.BEST_DECISION_XP} XP)"
            isDecisionDone -> "Answered (review mentor tip)"
            else -> "Pending decision challenge"
        }

        val (isLabRecorded, labStatus) = when (step.labType) {
            InteractiveLabType.CHECKLIST_ARTIFACT -> {
                val total = step.labChecklistItems.size
                val checked = step.labChecklistItems.indices.count { idx ->
                    labData["chk_${step.id}_$idx"] == "1"
                }
                (checked > 0) to "$checked/$total artifact checks verified"
            }
            InteractiveLabType.POWER_INTEREST_RACI -> {
                val verified = labData["raci_single_a"] == "1"
                verified to if (verified) "Single Accountable rule verified" else "Verify Power-Interest & RACI rule"
            }
            InteractiveLabType.ADKAR_SOP_SWITCHER -> {
                val count = labData.count { (k, v) -> k.startsWith("adkar_") && v == "1" }
                (count > 0) to if (count > 0) "$count ADKAR milestones checked" else "Complete ADKAR checklist below"
            }
            InteractiveLabType.FORCE_FIELD_SLIDERS -> {
                val count = labData.keys.count { it.startsWith("ff_") }
                (count > 0) to if (count > 0) "Force field weights tuned" else "Adjust driving & restraining forces"
            }
            InteractiveLabType.FACT_VS_HYPOTHESIS,
            InteractiveLabType.FR_NFR_CLASSIFIER,
            InteractiveLabType.RTM_TRACEABILITY_CHECK,
            InteractiveLabType.UAT_DEFECT_TRIAGE -> {
                val prefix = when (step.labType) {
                    InteractiveLabType.FACT_VS_HYPOTHESIS -> "fh_"
                    InteractiveLabType.FR_NFR_CLASSIFIER -> "fr_"
                    InteractiveLabType.RTM_TRACEABILITY_CHECK -> "rtm_"
                    InteractiveLabType.UAT_DEFECT_TRIAGE -> "uat_"
                    else -> ""
                }
                val recorded = if (prefix.isNotEmpty()) {
                    labData.keys.any { it.startsWith(prefix) }
                } else {
                    labData.isNotEmpty()
                }
                recorded to if (recorded) "Lab classifications saved" else "Interactive classification lab ready"
            }
            else -> true to "Interactive workbench active"
        }

        val cleanNote = savedNote.trim()
        val isNoteSaved = cleanNote.isNotEmpty()
        val noteStatus = if (isNoteSaved) {
            "BA note saved (${cleanNote.length} chars)"
        } else {
            "Optional BA reflection note"
        }

        return LifecycleStepEvidenceSummary(
            deliverable = step.deliverableOutput,
            decisionStatus = decisionStatus,
            isDecisionDone = isDecisionDone,
            isBestDecision = isBestDecision,
            labStatus = labStatus,
            isLabRecorded = isLabRecorded,
            noteStatus = noteStatus,
            isNoteSaved = isNoteSaved
        )
    }
}

/**
 * Interactive Scenario-Adaptive BA Career Studio.
 * Adapts Core Phases 1–6 plus Domain-Adaptive Phase 7 and Scale-Adaptive Phase 8
 * directly to every generated project scenario, with decision challenges, 12 interactive labs,
 * BA reflection notes, and direct stakeholder coaching redirects.
 */
@Composable
fun BALifecycleStudioScreen(
    uiState: BAQuestUiState,
    onGenerateProject: () -> Unit,
    onSubmitDecision: (stepId: String, optionIndex: Int) -> Unit,
    onSaveUserNote: (stepId: String, note: String) -> Unit,
    onSaveLabEntry: (key: String, value: String) -> Unit,
    onCompleteStep: (stepId: String) -> Unit,
    onExecuteRedirect: (StepActionRedirect) -> Unit,
    onNavigateToProjects: () -> Unit,
    onExecuteMission: (CurrentMission) -> Unit = {},
    onDismissCompletionFeedback: () -> Unit = {},
    travelCaseTitle: String? = null,
    travelCaseNextTaskLabel: String? = null,
    travelCaseWhyChanged: String? = null,
    onOpenGuidedTravelCase: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val activeProject = uiState.activeProject

    if (activeProject == null) {
        EmptyLifecycleOnboarding(
            isGenerating = uiState.isGeneratingProject,
            onGenerateProject = onGenerateProject,
            onNavigateToProjects = onNavigateToProjects,
            travelCaseTitle = travelCaseTitle,
            travelCaseNextTaskLabel = travelCaseNextTaskLabel,
            travelCaseWhyChanged = travelCaseWhyChanged,
            onOpenGuidedTravelCase = onOpenGuidedTravelCase,
            modifier = modifier
        )
        return
    }

    val allSteps = remember(activeProject.id, activeProject.title, activeProject.userStories.size) {
        BALifecycleEngine.buildStepsForProject(activeProject)
    }
    val snapshot = remember(
        activeProject.id,
        activeProject.analysisWorkspace.completedLifecycleSteps,
        activeProject.analysisWorkspace.lifecycleDecisionAnswers
    ) {
        BALifecycleEngine.evaluateLifecycleProgress(activeProject)
    }

    val completedStepIds = remember(activeProject.analysisWorkspace.completedLifecycleSteps) {
        activeProject.analysisWorkspace.completedLifecycleSteps.toSet()
    }
    val completedSteps = remember(allSteps, completedStepIds) {
        allSteps.filter { it.id in completedStepIds }
    }

    var selectedPhase by remember(activeProject.id) {
        mutableStateOf(snapshot.activeRecommendedPhase)
    }
    val phaseSteps = remember(allSteps, selectedPhase) {
        allSteps.filter { it.phase == selectedPhase }
    }
    var selectedStepId by remember(activeProject.id, selectedPhase) {
        mutableStateOf(
            phaseSteps.firstOrNull { it.id !in completedStepIds }?.id
                ?: phaseSteps.firstOrNull()?.id.orEmpty()
        )
    }
    val activeStep = remember(phaseSteps, selectedStepId) {
        phaseSteps.firstOrNull { it.id == selectedStepId } ?: phaseSteps.first()
    }

    var roadmapExpanded by rememberSaveable(activeProject.id) {
        mutableStateOf(LifecycleStudioDefaults.ROADMAP_EXPANDED_BY_DEFAULT)
    }
    var completedExpanded by rememberSaveable(activeProject.id) {
        mutableStateOf(LifecycleStudioDefaults.COMPLETED_TASKS_EXPANDED_BY_DEFAULT)
    }

    val context = LocalContext.current
    val animationsReduced = remember(context) {
        try {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        } catch (_: Exception) {
            false
        }
    }
    val homeMission = remember(activeProject, uiState.quizAttempts) {
        CurrentMissionResolver.resolveMission(activeProject, uiState.quizAttempts)
    }
    val activeCompletionEvent = uiState.lifecycleCompletionFeedback
        ?.takeIf { it.projectId == activeProject.id }

    var floatingXpBanner by remember(activeProject.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(activeProject.id, floatingXpBanner) {
        if (floatingXpBanner != null) {
            delay(1800L)
            floatingXpBanner = null
        }
    }

    fun selectStepDirect(step: BALifecycleStep) {
        selectedPhase = step.phase
        selectedStepId = step.id
    }

    fun advanceToNextStep() {
        val currentIdx = allSteps.indexOfFirst { it.id == activeStep.id }
        val next = allSteps.getOrNull(currentIdx + 1)
        if (next != null) {
            selectStepDirect(next)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val widthClass = widthClassFor(maxWidth)
        val hPadding = horizontalScreenPadding(widthClass)

        if (widthClass.isTabletOrExpanded) {
            // Canonical Tablet Two-Pane Studio: Left = Current Focus + Expandable Roadmap & Completed Tasks, Right = Active Workspace
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = hPadding),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "current_focus_header") {
                        CompactLifecycleFocusHeader(
                            project = activeProject,
                            currentStep = activeStep,
                            snapshot = snapshot,
                            totalXp = uiState.totalXp,
                            onJumpToNextRecommended = { snapshot.nextStep?.let(::selectStepDirect) }
                        )
                    }
                    item(key = "mission_alignment_${activeProject.id}") {
                        StudioHomeMissionAlignmentCard(
                            mission = homeMission,
                            onExecuteMission = onExecuteMission
                        )
                    }
                    if (travelCaseTitle != null && travelCaseNextTaskLabel != null && onOpenGuidedTravelCase != null) {
                        item(key = "guided_travel_alignment_tablet") {
                            StudioGuidedTravelAlignmentCard(
                                title = travelCaseTitle,
                                nextTaskLabel = travelCaseNextTaskLabel,
                                whyChanged = travelCaseWhyChanged,
                                onOpen = onOpenGuidedTravelCase
                            )
                        }
                    }
                    item(key = "expandable_roadmap") {
                        ExpandableLifecycleRoadmapCard(
                            expanded = roadmapExpanded,
                            onToggle = { roadmapExpanded = !roadmapExpanded },
                            selectedPhase = selectedPhase,
                            phaseSteps = phaseSteps,
                            selectedStepId = activeStep.id,
                            completedStepIds = completedStepIds,
                            snapshot = snapshot,
                            onSelectPhase = { selectedPhase = it },
                            onSelectStep = { selectedStepId = it }
                        )
                    }
                    item(key = "expandable_completed") {
                        ExpandableCompletedTasksCard(
                            expanded = completedExpanded,
                            onToggle = { completedExpanded = !completedExpanded },
                            completedSteps = completedSteps,
                            totalSteps = allSteps.size,
                            activeStepId = activeStep.id,
                            decisionAnswers = activeProject.analysisWorkspace.lifecycleDecisionAnswers,
                            savedNotes = activeProject.analysisWorkspace.lifecycleUserNotes,
                            onSelectCompletedStep = ::selectStepDirect
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "step_workspace_${activeStep.id}") {
                        ActiveStepWorkspaceCard(
                            project = activeProject,
                            step = activeStep,
                            totalPhases = snapshot.activePhases.size,
                            isCompleted = activeStep.id in completedStepIds,
                            chosenOptionIndex = activeProject.analysisWorkspace.lifecycleDecisionAnswers[activeStep.id],
                            savedNote = activeProject.analysisWorkspace.lifecycleUserNotes[activeStep.id].orEmpty(),
                            labData = activeProject.analysisWorkspace.lifecycleLabData,
                            hasNextStep = allSteps.indexOfFirst { it.id == activeStep.id } < allSteps.lastIndex,
                            onSubmitDecision = { optIdx ->
                                val alreadyAnswered = activeProject.analysisWorkspace.lifecycleDecisionAnswers.containsKey(activeStep.id)
                                val isBest = activeStep.decisionChallenge.options.getOrNull(optIdx)?.isBestBaChoice == true
                                onSubmitDecision(activeStep.id, optIdx)
                                if (!alreadyAnswered && isBest) {
                                    floatingXpBanner = "+${BALifecycleEngine.BEST_DECISION_XP} XP · Sharp BA Decision!"
                                }
                            },
                            onSaveNote = { note -> onSaveUserNote(activeStep.id, note) },
                            onSaveLabEntry = onSaveLabEntry,
                            onCompleteStep = {
                                onCompleteStep(activeStep.id)
                            },
                            onNextStep = { advanceToNextStep() },
                            onExecuteRedirect = onExecuteRedirect
                        )
                    }
                }
            }
        } else {
            // Compact Phone Single-Column Studio: Current Focus + Expandable Roadmap/Completed + Active Workspace
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(horizontal = hPadding, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "current_focus_header") {
                        CompactLifecycleFocusHeader(
                            project = activeProject,
                            currentStep = activeStep,
                            snapshot = snapshot,
                            totalXp = uiState.totalXp,
                            onJumpToNextRecommended = { snapshot.nextStep?.let(::selectStepDirect) }
                        )
                    }
                    item(key = "mission_alignment_${activeProject.id}") {
                        StudioHomeMissionAlignmentCard(
                            mission = homeMission,
                            onExecuteMission = onExecuteMission
                        )
                    }
                    if (travelCaseTitle != null && travelCaseNextTaskLabel != null && onOpenGuidedTravelCase != null) {
                        item(key = "guided_travel_alignment_phone") {
                            StudioGuidedTravelAlignmentCard(
                                title = travelCaseTitle,
                                nextTaskLabel = travelCaseNextTaskLabel,
                                whyChanged = travelCaseWhyChanged,
                                onOpen = onOpenGuidedTravelCase
                            )
                        }
                    }
                    item(key = "expandable_roadmap") {
                        ExpandableLifecycleRoadmapCard(
                            expanded = roadmapExpanded,
                            onToggle = { roadmapExpanded = !roadmapExpanded },
                            selectedPhase = selectedPhase,
                            phaseSteps = phaseSteps,
                            selectedStepId = activeStep.id,
                            completedStepIds = completedStepIds,
                            snapshot = snapshot,
                            onSelectPhase = { selectedPhase = it },
                            onSelectStep = { selectedStepId = it }
                        )
                    }
                    item(key = "expandable_completed") {
                        ExpandableCompletedTasksCard(
                            expanded = completedExpanded,
                            onToggle = { completedExpanded = !completedExpanded },
                            completedSteps = completedSteps,
                            totalSteps = allSteps.size,
                            activeStepId = activeStep.id,
                            decisionAnswers = activeProject.analysisWorkspace.lifecycleDecisionAnswers,
                            savedNotes = activeProject.analysisWorkspace.lifecycleUserNotes,
                            onSelectCompletedStep = ::selectStepDirect
                        )
                    }
                    item(key = "step_workspace_${activeStep.id}") {
                        ActiveStepWorkspaceCard(
                            project = activeProject,
                            step = activeStep,
                            totalPhases = snapshot.activePhases.size,
                            isCompleted = activeStep.id in completedStepIds,
                            chosenOptionIndex = activeProject.analysisWorkspace.lifecycleDecisionAnswers[activeStep.id],
                            savedNote = activeProject.analysisWorkspace.lifecycleUserNotes[activeStep.id].orEmpty(),
                            labData = activeProject.analysisWorkspace.lifecycleLabData,
                            hasNextStep = allSteps.indexOfFirst { it.id == activeStep.id } < allSteps.lastIndex,
                            onSubmitDecision = { optIdx ->
                                val alreadyAnswered = activeProject.analysisWorkspace.lifecycleDecisionAnswers.containsKey(activeStep.id)
                                val isBest = activeStep.decisionChallenge.options.getOrNull(optIdx)?.isBestBaChoice == true
                                onSubmitDecision(activeStep.id, optIdx)
                                if (!alreadyAnswered && isBest) {
                                    floatingXpBanner = "+${BALifecycleEngine.BEST_DECISION_XP} XP · Sharp BA Decision!"
                                }
                            },
                            onSaveNote = { note -> onSaveUserNote(activeStep.id, note) },
                            onSaveLabEntry = onSaveLabEntry,
                            onCompleteStep = {
                                onCompleteStep(activeStep.id)
                            },
                            onNextStep = { advanceToNextStep() },
                            onExecuteRedirect = onExecuteRedirect
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }

        // One-shot Completion Success Card (emitted ONLY on genuine incomplete -> complete transition)
        AnimatedVisibility(
            visible = activeCompletionEvent != null,
            enter = if (animationsReduced) fadeIn(tween(0)) else fadeIn(tween(220)) + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy), initialScale = 0.94f),
            exit = if (animationsReduced) fadeOut(tween(0)) else fadeOut(tween(180)) + scaleOut(targetScale = 0.96f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 520.dp)
        ) {
            activeCompletionEvent?.let { event ->
                StudioCompletionFeedbackCard(
                    event = event,
                    onContinue = {
                        onDismissCompletionFeedback()
                        advanceToNextStep()
                    },
                    onDismiss = onDismissCompletionFeedback
                )
            }
        }

        // Animated Floating +XP Banner (for sharp decision answers only; reset on project switch)
        AnimatedVisibility(
            visible = activeCompletionEvent == null && floatingXpBanner != null,
            enter = if (animationsReduced) fadeIn(tween(0)) else fadeIn(tween(220)) + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
            exit = if (animationsReduced) fadeOut(tween(0)) else fadeOut(tween(220)) + scaleOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = BadgeEmerald,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = floatingXpBanner.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioHomeMissionAlignmentCard(
    mission: CurrentMission,
    onExecuteMission: (CurrentMission) -> Unit
) {
    val isInStudio = mission.destination == MissionDestination.LIFECYCLE_STUDIO
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("studio_home_mission_alignment")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Explore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isInStudio) "Same as Home Mission · Next Studio Step" else "Next Mission on Home · ${mission.phaseLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = mission.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!isInStudio) {
                OutlinedButton(
                    onClick = { onExecuteMission(mission) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("studio_go_to_home_mission_button")
                ) {
                    Text("Open", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun StudioGuidedTravelAlignmentCard(
    title: String,
    nextTaskLabel: String,
    whyChanged: String? = null,
    onOpen: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("studio_guided_travel_alignment")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Guided Project · $title",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = nextTaskLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!whyChanged.isNullOrBlank()) {
                    Text(
                        text = "Why it changed: $whyChanged",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            OutlinedButton(
                onClick = onOpen,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("studio_open_guided_travel_button")
            ) {
                Text("Open", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun StudioCompletionFeedbackCard(
    event: LifecycleCompletionFeedback,
    onContinue: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.25.dp, BadgeEmerald),
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag("studio_completion_feedback_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Task completed",
                    tint = BadgeEmerald,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = buildString {
                            append("Completed ${event.stepCode}")
                            if (event.xpAwarded > 0) append(" · +${event.xpAwarded} XP")
                            if (event.wasAssisted) append(" · Assisted")
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Skill practised: ${event.skillTag}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Text(
                text = event.unlockedSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Stay here")
                }
                Button(
                    onClick = onContinue,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("studio_completion_next_button")
                ) {
                    Text("Continue to Next Task")
                }
            }
        }
    }
}

@Composable
private fun CompactLifecycleFocusHeader(
    project: BAProject,
    currentStep: BALifecycleStep,
    snapshot: BALifecycleProgressSnapshot,
    totalXp: Int,
    onJumpToNextRecommended: () -> Unit
) {
    val colors = MaterialTheme.baQuestColors
    val accent = phaseAccentColor(currentStep.phase)
    val animatedProgress by animateFloatAsState(
        targetValue = snapshot.overallProgressFraction,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "lifecycle_focus_progress"
    )
    val nextRecommended = snapshot.nextStep
    val showJumpToNext = nextRecommended != null && nextRecommended.id != currentStep.id

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.testTag("lifecycle_current_focus_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${project.companyName} · ${project.domain} (${project.difficultyLabel})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (snapshot.baStreak > 0) colors.warningContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = if (snapshot.baStreak > 0) colors.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${(animatedProgress * 100f).roundToInt()}% · $totalXp XP",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (snapshot.baStreak > 0) colors.onWarningContainer else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (snapshot.isAllPhasesComplete) colors.success else accent,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                strokeCap = StrokeCap.Round
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Phase ${currentStep.phase.phaseNumber}/${snapshot.activePhases.size}: ${currentStep.phase.title}",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${currentStep.phase.officeTimeTag} · ${snapshot.completedStepsCount}/${snapshot.totalSteps} tasks done",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (showJumpToNext && nextRecommended != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .heightIn(min = LifecycleStudioDefaults.MIN_TOUCH_TARGET_DP.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onJumpToNextRecommended)
                            .testTag("lifecycle_jump_next_recommended")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Text(
                                text = "Next: ${nextRecommended.stepCode}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandableLifecycleRoadmapCard(
    expanded: Boolean,
    onToggle: () -> Unit,
    selectedPhase: BALifecyclePhase,
    phaseSteps: List<BALifecycleStep>,
    selectedStepId: String,
    completedStepIds: Set<String>,
    snapshot: BALifecycleProgressSnapshot,
    onSelectPhase: (BALifecyclePhase) -> Unit,
    onSelectStep: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = LifecycleStudioDefaults.MIN_TOUCH_TARGET_DP.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("lifecycle_expand_roadmap"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Adaptive BA Roadmap",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Phase ${selectedPhase.phaseNumber}/${snapshot.activePhases.size} · ${snapshot.completedStepsCount}/${snapshot.totalSteps} steps",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse BA roadmap" else "Expand BA roadmap",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                        .testTag("lifecycle_roadmap_panel"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    PhaseJourneyRibbon(
                        selectedPhase = selectedPhase,
                        snapshot = snapshot,
                        onSelectPhase = onSelectPhase
                    )
                    PhaseStepsSelectorCard(
                        phase = selectedPhase,
                        steps = phaseSteps,
                        selectedStepId = selectedStepId,
                        completedStepIds = completedStepIds,
                        onSelectStep = onSelectStep
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandableCompletedTasksCard(
    expanded: Boolean,
    onToggle: () -> Unit,
    completedSteps: List<BALifecycleStep>,
    totalSteps: Int,
    activeStepId: String,
    decisionAnswers: Map<String, Int>,
    savedNotes: Map<String, String>,
    onSelectCompletedStep: (BALifecycleStep) -> Unit
) {
    val colors = MaterialTheme.baQuestColors
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = LifecycleStudioDefaults.MIN_TOUCH_TARGET_DP.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("lifecycle_expand_completed"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TaskAlt,
                        contentDescription = null,
                        tint = colors.success,
                        modifier = Modifier.size(19.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Completed Tasks",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${completedSteps.size} of $totalSteps lifecycle tasks completed",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (completedSteps.isNotEmpty()) colors.successContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = "${completedSteps.size}/$totalSteps",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (completedSteps.isNotEmpty()) colors.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse completed tasks" else "Expand completed tasks",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                        .testTag("lifecycle_completed_panel"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    if (completedSteps.isEmpty()) {
                        Text(
                            text = "No completed tasks yet. Finish the active task below to record evidence and earn XP.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        completedSteps.forEach { step ->
                            val isViewing = step.id == activeStepId
                            val hasNote = !savedNotes[step.id].isNullOrBlank()
                            val chosenIdx = decisionAnswers[step.id]
                            val isBest = chosenIdx != null && step.decisionChallenge.options.getOrNull(chosenIdx)?.isBestBaChoice == true
                            val metaLabel = buildString {
                                append(step.phase.shortTitle)
                                append(" · +${step.xpReward} XP")
                                if (isBest) append(" · Sharp Decision")
                                if (hasNote) append(" · Note Saved")
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isViewing) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                },
                                border = BorderStroke(
                                    width = if (isViewing) 1.dp else 0.5.dp,
                                    color = if (isViewing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = LifecycleStudioDefaults.MIN_TOUCH_TARGET_DP.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectCompletedStep(step) }
                                    .testTag("completed_step_row_${step.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.success,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${step.stepCode} · ${step.title}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = metaLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Review task ${step.stepCode}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhaseJourneyRibbon(
    selectedPhase: BALifecyclePhase,
    snapshot: BALifecycleProgressSnapshot,
    onSelectPhase: (BALifecyclePhase) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.lifecycle_phases_overline),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(snapshot.activePhases, key = { it.name }) { phase ->
                val (done, total) = snapshot.phaseCompletionMap[phase] ?: (0 to 0)
                val isComplete = total > 0 && done >= total
                val isSelected = phase == selectedPhase
                val accent = phaseAccentColor(phase)
                val frac by animateFloatAsState(
                    targetValue = if (total == 0) 0f else done.toFloat() / total.toFloat(),
                    animationSpec = tween(380),
                    label = "phase_bar_${phase.phaseNumber}"
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) accent.copy(alpha = 0.13f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 0.5.dp,
                        color = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .width(146.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectPhase(phase) }
                        .testTag("phase_pill_${phase.phaseNumber}")
                ) {
                    Column(
                        modifier = Modifier.padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "PHASE ${phase.phaseNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                            if (isComplete) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = BadgeEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Text(
                                    text = "$done/$total",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Text(
                            text = phase.shortTitle.substringAfter(". "),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = if (isComplete) BadgeEmerald else accent,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhaseStepsSelectorCard(
    phase: BALifecyclePhase,
    steps: List<BALifecycleStep>,
    selectedStepId: String,
    completedStepIds: Set<String>,
    onSelectStep: (String) -> Unit
) {
    val accent = phaseAccentColor(phase)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "PHASE ${phase.phaseNumber} STEPS · ${phase.title.uppercase()}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(steps, key = { it.id }) { step ->
                val isSelected = step.id == selectedStepId
                val isDone = step.id in completedStepIds
                val chipBg by animateColorAsState(
                    targetValue = when {
                        isSelected -> accent
                        isDone -> BadgeEmerald.copy(alpha = 0.14f)
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    label = "step_chip_bg_${step.id}"
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = chipBg,
                    modifier = Modifier
                        .heightIn(min = LifecycleStudioDefaults.MIN_TOUCH_TARGET_DP.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectStep(step.id) }
                        .testTag("step_chip_${step.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = when {
                                isSelected -> Color.White
                                isDone -> BadgeEmerald
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${step.stepCode} ${step.skillTag}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        if (step.isAddedEnhancement) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected) Color.White.copy(alpha = 0.22f) else BadgeViolet.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "ADDED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) Color.White else BadgeViolet,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveStepWorkspaceCard(
    project: BAProject,
    step: BALifecycleStep,
    totalPhases: Int,
    isCompleted: Boolean,
    chosenOptionIndex: Int?,
    savedNote: String,
    labData: Map<String, String>,
    hasNextStep: Boolean,
    onSubmitDecision: (Int) -> Unit,
    onSaveNote: (String) -> Unit,
    onSaveLabEntry: (String, String) -> Unit,
    onCompleteStep: () -> Unit,
    onNextStep: () -> Unit,
    onExecuteRedirect: (StepActionRedirect) -> Unit
) {
    val colors = MaterialTheme.baQuestColors
    val accent = phaseAccentColor(step.phase)
    var noteDraft by remember(step.id, savedNote) { mutableStateOf(savedNote) }
    val evidenceSummary = remember(step.id, chosenOptionIndex, savedNote, labData) {
        LifecycleStepEvidenceFormatter.summarize(
            step = step,
            chosenOptionIndex = chosenOptionIndex,
            savedNote = savedNote,
            labData = labData
        )
    }

    AnimatedContent(
        targetState = step,
        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(160)) },
        label = "active_step_transition"
    ) { currentStep ->
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. CURRENT PHASE & TASK HEADER
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "PHASE ${currentStep.phase.phaseNumber}/$totalPhases · TASK ${currentStep.stepCode}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (currentStep.isAddedEnhancement) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = BadgeViolet.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "BA ESSENTIAL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BadgeViolet,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isCompleted) colors.successContainer else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = if (isCompleted) "Completed ✓" else "+${currentStep.xpReward} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCompleted) colors.onSuccessContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = currentStep.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${currentStep.phase.title} · ${currentStep.skillTag}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 2. INSTRUCTIONS
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lifecycle_instructions_section_${currentStep.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "INSTRUCTIONS",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = currentStep.companyMission,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "When to use: ${currentStep.whenToUse}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 3. EVIDENCE & DELIVERABLE SUMMARY
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lifecycle_evidence_section_${currentStep.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FactCheck,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "EVIDENCE & DELIVERABLE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = evidenceSummary.deliverable,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        LifecycleEvidenceStatusRow(
                            label = "Decision Challenge",
                            statusText = evidenceSummary.decisionStatus,
                            isHighlighted = evidenceSummary.isDecisionDone
                        )
                        LifecycleEvidenceStatusRow(
                            label = "Interactive Lab",
                            statusText = evidenceSummary.labStatus,
                            isHighlighted = evidenceSummary.isLabRecorded
                        )
                        LifecycleEvidenceStatusRow(
                            label = "BA Reflection",
                            statusText = evidenceSummary.noteStatus,
                            isHighlighted = evidenceSummary.isNoteSaved
                        )
                    }
                }

                // 1. "WHAT DO YOU THINK, BA?" DECISION CHALLENGE
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.lifecycle_decision_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = currentStep.decisionChallenge.prompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )

                        currentStep.decisionChallenge.options.forEachIndexed { idx, option ->
                            val isChosen = chosenOptionIndex == idx
                            val borderColor = when {
                                isChosen && option.isBestBaChoice -> BadgeEmerald
                                isChosen -> BadgeAmber
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                            val bgColor = when {
                                isChosen && option.isBestBaChoice -> BadgeEmerald.copy(alpha = 0.14f)
                                isChosen -> BadgeAmber.copy(alpha = 0.14f)
                                else -> MaterialTheme.colorScheme.surfaceContainerLowest
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = bgColor,
                                border = BorderStroke(if (isChosen) 1.4.dp else 0.6.dp, borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSubmitDecision(idx) }
                                    .testTag("decision_option_${currentStep.id}_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isChosen) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (isChosen) borderColor else MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (isChosen) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Senior BA Eva Coach Feedback + Redirect Tip
                        val chosenOption = chosenOptionIndex?.let { currentStep.decisionChallenge.options.getOrNull(it) }
                        AnimatedVisibility(
                            visible = chosenOption != null,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            if (chosenOption != null) {
                                val tipAccent = if (chosenOption.isBestBaChoice) BadgeEmerald else BadgeAmber
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = tipAccent.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, tipAccent),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.TipsAndUpdates,
                                                contentDescription = null,
                                                tint = tipAccent,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Text(
                                                text = if (chosenOption.isBestBaChoice) {
                                                    "Senior BA Eva · Great Call!"
                                                } else {
                                                    "Senior BA Eva · Course Correction Tip"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = tipAccent,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = chosenOption.mentorFeedback,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Next Redirect: ${chosenOption.redirectHint}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. INTERACTIVE HANDS-ON MICRO-LAB
                BALifecycleInteractiveLab(
                    project = project,
                    step = currentStep,
                    labData = labData,
                    isStepCompleted = isCompleted,
                    onSaveLabEntry = onSaveLabEntry
                )

                // 3. YOUR BA THINKING (REFLECTION EDITOR)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = stringResource(R.string.lifecycle_reflection_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (currentStep.id != "p1_funnel") {
                            TextButton(
                                onClick = { noteDraft = currentStep.reflectionStarter },
                                modifier = Modifier.testTag("fill_reflection_starter_${currentStep.id}")
                            ) {
                                Text(
                                    text = "Use BA Starter",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    Text(
                        text = currentStep.reflectionPrompt,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it },
                        placeholder = {
                            Text(
                                text = if (currentStep.id == "p1_funnel") {
                                    "Summarize your own funnel finding and the next evidence you need."
                                } else {
                                    currentStep.reflectionStarter
                                },
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reflection_input_${currentStep.id}")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = { onSaveNote(noteDraft) },
                            enabled = noteDraft.trim() != savedNote.trim(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("save_reflection_button_${currentStep.id}")
                        ) {
                            Text("Save BA Note")
                        }
                    }
                }

                // 4. SMART STAKEHOLDER & WORKSPACE REDIRECTS
                if (currentStep.redirectActions.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.lifecycle_redirects_overline),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        currentStep.redirectActions.forEachIndexed { idx, action ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onExecuteRedirect(action) }
                                    .testTag("lifecycle_redirect_${currentStep.id}_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Forum,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = action.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. COMPLETE STEP & ADVANCE PRIMARY CTA
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val canCompleteFunnel = currentStep.id != "p1_funnel" ||
                        BALifecycleEngine.validateFunnelSubmission(
                            stages = BALifecycleEngine.funnelStagesFor(project),
                            selectedStageIndex = labData[com.example.data.model.FunnelLabKeys.SELECTED_STAGE]?.toIntOrNull(),
                            observation = labData[com.example.data.model.FunnelLabKeys.OBSERVATION].orEmpty(),
                            evidenceRequest = labData[com.example.data.model.FunnelLabKeys.EVIDENCE_REQUEST].orEmpty(),
                            timingAnswer = com.example.data.model.FunnelTimingAnswer.fromKey(
                                labData[com.example.data.model.FunnelLabKeys.TIMING_ANSWER]
                            )
                        ).isValid
                    Button(
                        onClick = {
                            if (noteDraft.isNotBlank() && noteDraft.trim() != savedNote.trim()) {
                                onSaveNote(noteDraft)
                            }
                            if (!isCompleted) {
                                onCompleteStep()
                            } else if (hasNextStep) {
                                onNextStep()
                            }
                        },
                        enabled = isCompleted || canCompleteFunnel,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCompleted) colors.success else MaterialTheme.colorScheme.primary,
                            contentColor = if (isCompleted) colors.onSuccess else MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("complete_lifecycle_step_${currentStep.id}")
                    ) {
                        Icon(
                            imageVector = if (isCompleted) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                !isCompleted && !canCompleteFunnel -> "Verify Funnel Finding First"
                                !isCompleted -> "Complete Task ${currentStep.stepCode} (+${currentStep.xpReward} XP)"
                                hasNextStep -> "Completed ✓ · Continue to Next Task"
                                else -> "All BA Phases Complete ✓"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LifecycleEvidenceStatusRow(
    label: String,
    statusText: String,
    isHighlighted: Boolean
) {
    val colors = MaterialTheme.baQuestColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isHighlighted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isHighlighted) colors.success else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall,
            color = if (isHighlighted) colors.success else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmptyLifecycleOnboarding(
    isGenerating: Boolean,
    onGenerateProject: () -> Unit,
    onNavigateToProjects: () -> Unit,
    travelCaseTitle: String? = null,
    travelCaseNextTaskLabel: String? = null,
    travelCaseWhyChanged: String? = null,
    onOpenGuidedTravelCase: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Explore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.lifecycle_studio_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                if (travelCaseTitle != null && travelCaseNextTaskLabel != null && onOpenGuidedTravelCase != null) {
                    StudioGuidedTravelAlignmentCard(
                        title = travelCaseTitle,
                        nextTaskLabel = travelCaseNextTaskLabel,
                        whyChanged = travelCaseWhyChanged,
                        onOpen = onOpenGuidedTravelCase
                    )
                }
                Text(
                    text = "Generate any project scenario to practice all 6 core BA phases plus adaptive domain compliance and enterprise scaling phases interactively.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onGenerateProject,
                    enabled = !isGenerating,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("empty_studio_generate_project")
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Generate Project Scenario")
                }
                OutlinedButton(
                    onClick = onNavigateToProjects,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Back to Home")
                }
            }
        }
    }
}

@Composable
private fun phaseAccentColor(phase: BALifecyclePhase): Color = when (phase) {
    BALifecyclePhase.PROBLEM_DISCOVERY -> MaterialTheme.colorScheme.primary
    BALifecyclePhase.REQUIREMENTS_ELICITATION -> BadgeIndigo
    BALifecyclePhase.STRATEGIC_BUSINESS_CASE -> BadgeAmber
    BALifecyclePhase.PROCESS_MODELLING -> BadgeSky
    BALifecyclePhase.AGILE_SCRUM_EXECUTION -> BadgeViolet
    BALifecyclePhase.CHANGE_MANAGEMENT -> BadgeEmerald
    BALifecyclePhase.DOMAIN_DATA_COMPLIANCE -> BadgeTeal
    BALifecyclePhase.ENTERPRISE_SCALE_GOVERNANCE -> BadgeCoral
}
