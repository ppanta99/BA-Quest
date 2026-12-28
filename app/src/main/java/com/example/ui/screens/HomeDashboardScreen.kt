package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BAProject
import com.example.data.model.CurrentMission
import com.example.data.model.CurrentMissionResolver
import com.example.data.model.JobReadyRoadmapSnapshot
import com.example.data.model.ProjectProgressEngine
import com.example.data.model.QuizAttempt
import com.example.ui.components.ErrorBanner
import com.example.ui.components.horizontalScreenPadding
import com.example.ui.components.widthClassFor
import com.example.ui.theme.BAQuestRadii
import com.example.ui.theme.BAQuestSpacing
import com.example.ui.theme.BAQuestTouchTargets
import com.example.viewmodel.BAQuestUiState

private val HOME_DOMAIN_OPTIONS = listOf("Any", "Logistics", "Fintech", "HealthTech", "E-Commerce", "SaaS", "EdTech")

/**
 * Presentation defaults and pure summary formatter for Home Dashboard Current Mission cards.
 */
object HomeMissionDefaults {
    const val MISSION_DETAILS_EXPANDED_BY_DEFAULT = false
    const val CONCISE_ACTION_MAX_CHARS = 95
}

data class HomeMissionDisplaySummary(
    val conciseAction: String,
    val hasSupportingDetails: Boolean
)

object HomeMissionPresentationFormatter {
    fun summarize(mission: CurrentMission): HomeMissionDisplaySummary {
        val trimmedAction = mission.requiredAction.trim()
        val concise = conciseSummary(trimmedAction, HomeMissionDefaults.CONCISE_ACTION_MAX_CHARS)
        val hasMoreAction = concise != trimmedAction
        val hasSupportingDetails = hasMoreAction ||
            mission.expectedDeliverable.isNotBlank() ||
            mission.businessContext.isNotBlank() ||
            mission.whyItMatters.isNotBlank()
        return HomeMissionDisplaySummary(
            conciseAction = concise,
            hasSupportingDetails = hasSupportingDetails
        )
    }

    fun conciseSummary(
        text: String,
        maxChars: Int = HomeMissionDefaults.CONCISE_ACTION_MAX_CHARS
    ): String {
        val normalized = text.trim().replace(Regex("\\s+"), " ")
        if (normalized.length <= maxChars) return normalized
        val firstSentenceEnd = normalized.indexOf(". ")
        if (firstSentenceEnd in 24 until maxChars) {
            return normalized.substring(0, firstSentenceEnd + 1)
        }
        val clipped = normalized.substring(0, (maxChars - 1).coerceAtLeast(1))
        val lastSpace = clipped.lastIndexOf(' ')
        val safeEnd = if (lastSpace > maxChars / 2) lastSpace else clipped.length
        return clipped.substring(0, safeEnd).trimEnd(',', ';', ':') + "…"
    }
}

/**
 * Refined Home Dashboard:
 * 1. Compact Greeting + full non-truncated User BA Role badge
 * 2. Active Project Card (focused on current project completion)
 * 3. Current Mission Card (concise primary action, expandable supporting info, Continue Mission CTA)
 * 4. Compact Clickable Career Preparation Summary (Job-Ready Roadmap across all projects)
 * 5. Secondary Start New Project Action
 */
@Composable
fun HomeDashboardScreen(
    uiState: BAQuestUiState,
    roadmapSnapshot: JobReadyRoadmapSnapshot,
    onSelectDomain: (String) -> Unit,
    onGenerateProject: () -> Unit,
    onSelectProject: (String) -> Unit,
    onDismissError: () -> Unit,
    onOpenWorkspace: () -> Unit,
    onExecuteMission: (CurrentMission) -> Unit,
    onOpenRoadmap: () -> Unit,
    onOpenGuidedDiscovery: (() -> Unit)? = null,
    travelCaseTitle: String? = null,
    travelCaseNextTaskLabel: String? = null,
    travelCaseWhyChanged: String? = null,
    onOpenGuidedTravelCase: (() -> Unit)? = null,
    onOpenAiScenarioGenerator: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var showProjectSwitcherDialog by remember { mutableStateOf(false) }

    val activeProject = uiState.activeProject
    val currentMission = remember(activeProject, uiState.quizAttempts) {
        CurrentMissionResolver.resolveMission(activeProject, uiState.quizAttempts)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val widthClass = widthClassFor(maxWidth)
        val hPadding = horizontalScreenPadding(widthClass)

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("home_dashboard_list"),
                contentPadding = PaddingValues(
                    horizontal = hPadding,
                    vertical = BAQuestSpacing.md
                ),
                verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.md)
            ) {
                if (uiState.errorMessage != null) {
                    item(key = "home_error") {
                        ErrorBanner(
                            message = uiState.errorMessage,
                            onDismiss = onDismissError
                        )
                    }
                }

                // Section 1 — Compact Welcome + Non-Truncated User BA Role
                item(key = "home_welcome") {
                    val firstName = uiState.userDisplayName.trim().substringBefore(" ")
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (firstName.isNotBlank()) {
                                "Welcome back, $firstName"
                            } else {
                                stringResource(R.string.home_welcome_title)
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(BAQuestRadii.pill),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.testTag("home_user_role_badge")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.home_user_role_label, uiState.currentRank.title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Medium,
                                    softWrap = true
                                )
                            }
                        }
                        if (activeProject == null) {
                            Text(
                                text = stringResource(R.string.home_welcome_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (activeProject == null) {
                    // Clean Empty State (Section 38)
                    item(key = "home_empty_state") {
                        HomeEmptyStateCard(
                            isGenerating = uiState.isGeneratingProject,
                            selectedDomain = uiState.selectedDomainHint,
                            onSelectDomain = onSelectDomain,
                            onGenerateProject = onGenerateProject
                        )
                    }

                    // Compact Clickable Career Preparation Summary below Empty State
                    item(key = "home_job_ready_roadmap") {
                        HomeJobReadyRoadmapCard(
                            roadmap = roadmapSnapshot,
                            isGuestMode = uiState.isGuestMode,
                            onOpenRoadmap = onOpenRoadmap
                        )
                    }

                    if (onOpenGuidedTravelCase != null) {
                        item(key = "home_guided_travel_case_empty") {
                            HomeGuidedTravelCaseCard(
                                title = travelCaseTitle ?: "Try a guided project",
                                nextTaskLabel = travelCaseNextTaskLabel ?: "Offline Travel Booking Case · Stage 1 Discovery",
                                whyChanged = travelCaseWhyChanged,
                                onOpen = onOpenGuidedTravelCase
                            )
                        }
                    }
                    if (onOpenAiScenarioGenerator != null) {
                        item(key = "home_ai_scenario_gen_empty") {
                            HomeAiScenarioGeneratorCard(onOpen = onOpenAiScenarioGenerator)
                        }
                    }
                } else {
                    // Section 2 — Active Project Card (focused solely on current project progress)
                    item(key = "home_active_project_${activeProject.id}") {
                        HomeActiveProjectCard(
                            project = activeProject,
                            quizAttempts = uiState.quizAttempts,
                            totalXp = uiState.totalXp,
                            totalProjectsCount = uiState.projects.size,
                            onOpenWorkspace = onOpenWorkspace,
                            onOpenProjectSwitcher = { showProjectSwitcherDialog = true }
                        )
                    }

                    // Section 3 — Current Mission (Concise Action + Expandable Supporting Info + Continue CTA)
                    item(key = "home_current_mission_${activeProject.id}") {
                        HomeCurrentMissionCard(
                            mission = currentMission,
                            onContinueMission = { onExecuteMission(currentMission) }
                        )
                    }

                    // Section 4 — Compact Clickable Career Preparation Summary (distinct from project progress)
                    item(key = "home_job_ready_roadmap") {
                        HomeJobReadyRoadmapCard(
                            roadmap = roadmapSnapshot,
                            isGuestMode = uiState.isGuestMode,
                            onOpenRoadmap = onOpenRoadmap
                        )
                    }

                    // Section 5 — Accessible Secondary Project Creation & Resume Guided Discovery
                    item(key = "home_project_management") {
                        HomeSecondaryProjectManagement(
                            difficultyLabel = uiState.currentRank.currentDifficulty.label,
                            isGenerating = uiState.isGeneratingProject,
                            onRequestNewProject = { showNewProjectDialog = true },
                            onOpenGuidedDiscovery = onOpenGuidedDiscovery
                        )
                    }

                    if (onOpenGuidedTravelCase != null) {
                        item(key = "home_guided_travel_case") {
                            HomeGuidedTravelCaseCard(
                                title = travelCaseTitle ?: "Try a guided project",
                                nextTaskLabel = travelCaseNextTaskLabel ?: "Offline Travel Booking Case · Stage 1 Discovery",
                                whyChanged = travelCaseWhyChanged,
                                onOpen = onOpenGuidedTravelCase
                            )
                        }
                    }
                    if (onOpenAiScenarioGenerator != null) {
                        item(key = "home_ai_scenario_gen") {
                            HomeAiScenarioGeneratorCard(onOpen = onOpenAiScenarioGenerator)
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(BAQuestSpacing.sm)) }
            }
        }
    }

    if (showNewProjectDialog) {
        StartNewProjectDialog(
            difficultyLabel = uiState.currentRank.currentDifficulty.label,
            selectedDomain = uiState.selectedDomainHint,
            isGenerating = uiState.isGeneratingProject,
            onSelectDomain = onSelectDomain,
            onDismiss = { showNewProjectDialog = false },
            onConfirmGenerate = {
                showNewProjectDialog = false
                onGenerateProject()
            }
        )
    }

    if (showProjectSwitcherDialog && uiState.projects.size > 1) {
        ProjectSwitcherDialog(
            projects = uiState.projects,
            quizAttempts = uiState.quizAttempts,
            activeProjectId = activeProject?.id,
            onSelectProject = { id ->
                showProjectSwitcherDialog = false
                onSelectProject(id)
            },
            onDismiss = { showProjectSwitcherDialog = false }
        )
    }
}

@Composable
private fun HomeActiveProjectCard(
    project: BAProject,
    quizAttempts: List<QuizAttempt>,
    totalXp: Int,
    totalProjectsCount: Int,
    onOpenWorkspace: () -> Unit,
    onOpenProjectSwitcher: () -> Unit
) {
    val unified = remember(project, quizAttempts, totalXp) {
        ProjectProgressEngine.evaluate(
            project = project,
            quizAttempts = quizAttempts,
            personalXp = totalXp
        )
    }
    val animatedProgress by animateFloatAsState(
        targetValue = unified.overallProjectCompletionFraction,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "home_active_project_progress"
    )

    Card(
        shape = RoundedCornerShape(BAQuestRadii.card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BAQuestRadii.card))
            .clickable(onClick = onOpenWorkspace)
            .testTag("home_active_project_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BAQuestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                        imageVector = Icons.Rounded.Business,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "ACTIVE PROJECT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (totalProjectsCount > 1) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpenProjectSwitcher)
                            .testTag("home_switch_project_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = "Switch project",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Switch ($totalProjectsCount)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BAQuestSpacing.sm)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${project.companyName} · ${project.domain}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open project workspace",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Single Active Project Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.home_active_project_progress_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${unified.overallProjectCompletionPercent}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun HomeCurrentMissionCard(
    mission: CurrentMission,
    onContinueMission: () -> Unit
) {
    val summary = remember(mission) {
        HomeMissionPresentationFormatter.summarize(mission)
    }
    var detailsExpanded by rememberSaveable(mission.title, mission.phaseLabel) {
        mutableStateOf(HomeMissionDefaults.MISSION_DETAILS_EXPANDED_BY_DEFAULT)
    }

    Card(
        shape = RoundedCornerShape(BAQuestRadii.card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_current_mission_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BAQuestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "CURRENT MISSION",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = mission.estimatedEffort,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = mission.phaseLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = mission.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = summary.conciseAction,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (summary.hasSupportingDetails) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = BAQuestTouchTargets.MinTarget)
                        .clip(RoundedCornerShape(BAQuestRadii.button))
                        .clickable { detailsExpanded = !detailsExpanded }
                        .padding(horizontal = 4.dp)
                        .testTag("home_mission_details_toggle")
                ) {
                    Text(
                        text = stringResource(
                            if (detailsExpanded) {
                                R.string.home_mission_hide_details
                            } else {
                                R.string.home_mission_show_details
                            }
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = if (detailsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                AnimatedVisibility(visible = detailsExpanded) {
                    Surface(
                        shape = RoundedCornerShape(BAQuestRadii.button),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_mission_supporting_details")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (summary.conciseAction != mission.requiredAction.trim()) {
                                MissionSupportingDetailRow(
                                    label = stringResource(R.string.home_mission_full_step_label),
                                    value = mission.requiredAction
                                )
                            }
                            if (mission.expectedDeliverable.isNotBlank()) {
                                MissionSupportingDetailRow(
                                    label = stringResource(R.string.home_mission_deliverable_label),
                                    value = mission.expectedDeliverable
                                )
                            }
                            if (mission.businessContext.isNotBlank()) {
                                MissionSupportingDetailRow(
                                    label = stringResource(R.string.home_mission_context_label),
                                    value = mission.businessContext
                                )
                            }
                            if (mission.whyItMatters.isNotBlank()) {
                                MissionSupportingDetailRow(
                                    label = stringResource(R.string.home_mission_why_label),
                                    value = mission.whyItMatters
                                )
                            }
                        }
                    }
                }
            }

            // Dominant Primary Action Button (preserves Continue Mission routing)
            Button(
                onClick = onContinueMission,
                shape = RoundedCornerShape(BAQuestRadii.button),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BAQuestTouchTargets.MinTarget)
                    .testTag("home_continue_mission_button")
            ) {
                Text(
                    text = mission.ctaLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(BAQuestSpacing.sm))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun MissionSupportingDetailRow(
    label: String,
    value: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Compact clickable Career Preparation summary card, visually and conceptually distinct
 * from the active project's completion progress.
 */
@Composable
fun HomeJobReadyRoadmapCard(
    roadmap: JobReadyRoadmapSnapshot,
    isGuestMode: Boolean,
    onOpenRoadmap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = roadmap.overallReadinessFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "home_roadmap_progress"
    )
    val readinessA11y = stringResource(
        R.string.home_roadmap_readiness_a11y,
        roadmap.overallReadinessPercent
    )
    val stageSummaryText = if (roadmap.completedStageCount >= roadmap.stages.size) {
        stringResource(R.string.home_roadmap_all_stages_complete, roadmap.stages.size)
    } else {
        stringResource(
            R.string.roadmap_stage_of_total,
            roadmap.currentActiveStage.stageNumber,
            roadmap.stages.size
        ) + " · " + roadmap.currentActiveStage.title
    }
    val openRoadmapLabel = stringResource(R.string.home_roadmap_action_view)

    Card(
        shape = RoundedCornerShape(BAQuestRadii.card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = BAQuestTouchTargets.MinTarget)
            .clip(RoundedCornerShape(BAQuestRadii.card))
            .clickable(
                role = Role.Button,
                onClickLabel = openRoadmapLabel,
                onClick = onOpenRoadmap
            )
            .semantics(mergeDescendants = true) {
                contentDescription = "$openRoadmapLabel, $readinessA11y, $stageSummaryText"
            }
            .testTag("home_roadmap_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = BAQuestSpacing.md, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Route,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = stringResource(R.string.home_roadmap_career_overline),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.roadmap_screen_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.width(BAQuestSpacing.sm))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(BAQuestRadii.pill),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = "${roadmap.overallReadinessPercent}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(BAQuestRadii.pill)),
                color = MaterialTheme.colorScheme.tertiary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                strokeCap = StrokeCap.Round
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        R.string.home_roadmap_compact_summary,
                        stageSummaryText,
                        roadmap.totalXp,
                        roadmap.earnedBadgeCount
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )

                if (isGuestMode) {
                    Spacer(modifier = Modifier.width(BAQuestSpacing.sm))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = stringResource(R.string.home_roadmap_guest_saved_locally),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (roadmap.projectCount == 0) {
                Text(
                    text = stringResource(R.string.home_roadmap_empty_encouragement),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HomeSecondaryProjectManagement(
    difficultyLabel: String,
    isGenerating: Boolean,
    onRequestNewProject: () -> Unit,
    onOpenGuidedDiscovery: (() -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.sm)) {
        if (onOpenGuidedDiscovery != null) {
            OutlinedButton(
                onClick = onOpenGuidedDiscovery,
                shape = RoundedCornerShape(BAQuestRadii.button),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BAQuestTouchTargets.MinTarget)
                    .testTag("home_resume_guided_discovery_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(BAQuestSpacing.sm))
                Text("Resume Guided Discovery")
            }
        }
        OutlinedButton(
            onClick = onRequestNewProject,
            enabled = !isGenerating,
            shape = RoundedCornerShape(BAQuestRadii.button),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = BAQuestTouchTargets.MinTarget)
                .testTag("home_start_new_project_button")
        ) {
            if (isGenerating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(BAQuestSpacing.sm))
                Text("Preparing your simulated company and project scenario...")
            } else {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(BAQuestSpacing.sm))
                Text("Start New $difficultyLabel Project")
            }
        }
    }
}

@Composable
private fun HomeEmptyStateCard(
    isGenerating: Boolean,
    selectedDomain: String,
    onSelectDomain: (String) -> Unit,
    onGenerateProject: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(BAQuestRadii.card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_empty_onboarding_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.md)
        ) {
            Text(
                text = stringResource(R.string.empty_projects_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Choose an industry (or let BA Quest pick one) to join your first simulated company, interview stakeholders, analyse requirements, and guide delivery.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(BAQuestSpacing.sm)) {
                items(HOME_DOMAIN_OPTIONS) { domain ->
                    val selected = domain == selectedDomain
                    val displayLabel = if (domain == "Any") "Any Industry" else domain
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onSelectDomain(domain) }
                            .testTag("home_domain_chip_${domain.lowercase()}")
                    ) {
                        Text(
                            text = displayLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Button(
                onClick = onGenerateProject,
                enabled = !isGenerating,
                shape = RoundedCornerShape(BAQuestRadii.button),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BAQuestTouchTargets.MinTarget)
                    .testTag("empty_state_new_project_button")
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(BAQuestSpacing.sm))
                    Text("Preparing your simulated company...")
                } else {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(BAQuestSpacing.sm))
                    Text("Start Your First Project")
                }
            }
        }
    }
}

@Composable
private fun StartNewProjectDialog(
    difficultyLabel: String,
    selectedDomain: String,
    isGenerating: Boolean,
    onSelectDomain: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirmGenerate: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start New $difficultyLabel Project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Your current project stays saved and you can switch back at any time. Pick an industry focus or leave it on Any:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(BAQuestSpacing.sm)) {
                    items(HOME_DOMAIN_OPTIONS) { domain ->
                        val selected = domain == selectedDomain
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSelectDomain(domain) }
                        ) {
                            Text(
                                text = if (domain == "Any") "Any" else domain,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmGenerate,
                enabled = !isGenerating,
                modifier = Modifier.testTag("dialog_confirm_new_project_button")
            ) {
                Text("Generate Project")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ProjectSwitcherDialog(
    projects: List<BAProject>,
    quizAttempts: List<QuizAttempt>,
    activeProjectId: String?,
    onSelectProject: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Switch Active Project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.sm)) {
                projects.forEach { project ->
                    val isActive = project.id == activeProjectId
                    val unified = remember(project, quizAttempts) {
                        ProjectProgressEngine.evaluate(project = project, quizAttempts = quizAttempts)
                    }
                    Surface(
                        shape = RoundedCornerShape(BAQuestRadii.button),
                        color = if (isActive) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (isActive) 1.dp else 0.5.dp,
                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(BAQuestRadii.button))
                            .clickable { onSelectProject(project.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = project.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${project.companyName} · ${project.domain} · ${unified.overallProjectCompletionPercent}% Overall",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isActive) {
                                Icon(
                                    imageVector = Icons.Rounded.TaskAlt,
                                    contentDescription = "Active",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun HomeGuidedTravelCaseCard(
    title: String,
    nextTaskLabel: String,
    whyChanged: String? = null,
    onOpen: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(BAQuestRadii.card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_guided_travel_case_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BAQuestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Route,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Try a guided project · Offline",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Text(
                text = nextTaskLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!whyChanged.isNullOrBlank()) {
                Text(
                    text = "Why it changed: $whyChanged",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = onOpen,
                shape = RoundedCornerShape(BAQuestRadii.button),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BAQuestTouchTargets.MinTarget)
                    .testTag("home_try_guided_project_button")
            ) {
                Text("Try a guided project")
            }
        }
    }
}

@Composable
private fun HomeAiScenarioGeneratorCard(
    onOpen: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(BAQuestRadii.card),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_ai_scenario_generator_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BAQuestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Generate a new project with AI",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Internet for creation · Plays offline afterwards",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = "Create a fictional BA scenario in another industry using one AI request (live requests stay off until approved).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onOpen,
                shape = RoundedCornerShape(BAQuestRadii.button),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BAQuestTouchTargets.MinTarget)
                    .testTag("home_generate_ai_project_button")
            ) {
                Text("Generate a new project with AI")
            }
        }
    }
}
