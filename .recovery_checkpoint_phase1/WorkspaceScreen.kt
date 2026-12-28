package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ViewKanban
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BAAnalysisEngine
import com.example.data.model.BAGovernanceValidator
import com.example.data.model.BALifecycleEngine
import com.example.data.model.BAProject
import com.example.data.model.ProjectProgressEngine
import com.example.ui.components.ErrorBanner
import com.example.ui.components.MilestoneProgressDashboardCard
import com.example.ui.components.NoActiveProjectPlaceholder
import com.example.ui.components.PriorityBadge
import com.example.ui.components.ProjectMetricsSummaryCard
import com.example.ui.components.horizontalScreenPadding
import com.example.ui.components.widthClassFor
import com.example.ui.theme.BAQuestRadii
import com.example.ui.theme.BAQuestSpacing
import com.example.ui.theme.BAQuestTouchTargets
import com.example.viewmodel.BAQuestUiState

internal enum class WorkspaceCategory(
    val id: String,
    val title: String
) {
    ANALYSIS("analysis", "Analysis"),
    REQUIREMENTS("requirements", "Requirements"),
    STAKEHOLDERS("stakeholders", "Stakeholders"),
    DOCUMENTATION("documentation", "Documentation"),
    GOVERNANCE("governance", "Governance"),
    DELIVERY("delivery", "Delivery")
}

internal enum class WorkspaceFeatureTarget {
    LIFECYCLE_STUDIO,
    ANALYSIS_WORKBENCH_ANALYSIS_TAB,
    ANALYSIS_WORKBENCH_REQUIREMENTS_TAB,
    STAKEHOLDER_CHAT,
    STAKEHOLDER_ROUNDTABLE,
    MEETING_LOG,
    KANBAN_QUALITY_GATES,
    MILESTONES_PANEL,
    KANBAN_BOARD,
    METRICS_BACKLOG_PANEL
}

internal data class WorkspaceFeatureSpec(
    val id: String,
    val category: WorkspaceCategory,
    val title: String,
    val target: WorkspaceFeatureTarget,
    val testTag: String
)

internal object WorkspaceCategoryCatalog {
    val entries: List<WorkspaceFeatureSpec> = listOf(
        WorkspaceFeatureSpec(
            id = "lifecycle_studio",
            category = WorkspaceCategory.ANALYSIS,
            title = "BA Lifecycle Studio",
            target = WorkspaceFeatureTarget.LIFECYCLE_STUDIO,
            testTag = "workspace_row_lifecycle"
        ),
        WorkspaceFeatureSpec(
            id = "analysis_notes_moscow",
            category = WorkspaceCategory.ANALYSIS,
            title = "BA Analysis, MoSCoW & Risks",
            target = WorkspaceFeatureTarget.ANALYSIS_WORKBENCH_ANALYSIS_TAB,
            testTag = "workspace_row_analysis"
        ),
        WorkspaceFeatureSpec(
            id = "requirements_baseline",
            category = WorkspaceCategory.REQUIREMENTS,
            title = "Requirements & Baseline Approval",
            target = WorkspaceFeatureTarget.ANALYSIS_WORKBENCH_REQUIREMENTS_TAB,
            testTag = "workspace_row_requirements"
        ),
        WorkspaceFeatureSpec(
            id = "stakeholder_interviews",
            category = WorkspaceCategory.STAKEHOLDERS,
            title = "1:1 Stakeholder Interviews",
            target = WorkspaceFeatureTarget.STAKEHOLDER_CHAT,
            testTag = "workspace_row_chat"
        ),
        WorkspaceFeatureSpec(
            id = "stakeholder_roundtable",
            category = WorkspaceCategory.STAKEHOLDERS,
            title = "All-Hands Stakeholder Roundtable",
            target = WorkspaceFeatureTarget.STAKEHOLDER_ROUNDTABLE,
            testTag = "workspace_row_roundtable"
        ),
        WorkspaceFeatureSpec(
            id = "meeting_log",
            category = WorkspaceCategory.DOCUMENTATION,
            title = "Meeting Log & Decision Register",
            target = WorkspaceFeatureTarget.MEETING_LOG,
            testTag = "workspace_row_meeting_log"
        ),
        WorkspaceFeatureSpec(
            id = "quality_gates",
            category = WorkspaceCategory.GOVERNANCE,
            title = "BA Quality Gates & Stage Readiness",
            target = WorkspaceFeatureTarget.KANBAN_QUALITY_GATES,
            testTag = "workspace_row_governance"
        ),
        WorkspaceFeatureSpec(
            id = "project_milestones",
            category = WorkspaceCategory.GOVERNANCE,
            title = "Project Milestones (Requirements · Design · Testing)",
            target = WorkspaceFeatureTarget.MILESTONES_PANEL,
            testTag = "workspace_expand_milestones"
        ),
        WorkspaceFeatureSpec(
            id = "kanban_board",
            category = WorkspaceCategory.DELIVERY,
            title = "Kanban Backlog & Sprint Board",
            target = WorkspaceFeatureTarget.KANBAN_BOARD,
            testTag = "workspace_row_kanban"
        ),
        WorkspaceFeatureSpec(
            id = "metrics_backlog",
            category = WorkspaceCategory.DELIVERY,
            title = "Key Metrics & Backlog Summary",
            target = WorkspaceFeatureTarget.METRICS_BACKLOG_PANEL,
            testTag = "workspace_expand_metrics"
        )
    )

    fun featuresFor(category: WorkspaceCategory): List<WorkspaceFeatureSpec> =
        entries.filter { it.category == category }
}

/**
 * Organized Professional BA Workspace Hub (Phase 2, Task 2.7).
 * Organises existing functional destinations into 6 concise categories:
 * 1. Analysis (BA Lifecycle Studio, BA Analysis/MoSCoW & Risks)
 * 2. Requirements (Requirements Confirmation & Baseline Approval)
 * 3. Stakeholders (1:1 Stakeholder Interviews, All-Hands Roundtable)
 * 4. Documentation (Meeting Log & Decision Register)
 * 5. Governance (BA Quality Gates & Stage Readiness, expandable Project Milestones)
 * 6. Delivery (Kanban Backlog & Sprint Board, expandable Key Metrics & Backlog Summary)
 */
@Composable
fun WorkspaceScreen(
    uiState: BAQuestUiState,
    onSelectProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onGenerateProject: () -> Unit,
    onDismissError: () -> Unit,
    onOpenLifecycleStudio: () -> Unit,
    onOpenAnalysisWorkbench: (initialTab: Int) -> Unit,
    onOpenChat: () -> Unit,
    onOpenRoundtable: () -> Unit,
    onOpenMeetingLog: () -> Unit,
    onOpenKanban: () -> Unit,
    onNavigateHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeProject = uiState.activeProject
    if (activeProject == null) {
        NoActiveProjectPlaceholder(
            featureTitle = "Project Workspace",
            featureHint = "Start a simulated BA project from Home to unlock Lifecycle Studio, Requirements Workbench, Stakeholder Interviews, Meeting Logs, and Kanban.",
            onNavigateToProjects = onNavigateHome,
            modifier = modifier
        )
        return
    }

    var pendingDeleteProject by remember { mutableStateOf<BAProject?>(null) }
    var overviewDetailsExpanded by rememberSaveable(activeProject.id) { mutableStateOf(false) }
    var milestonesExpanded by rememberSaveable(activeProject.id) { mutableStateOf(false) }
    var metricsAndStoriesExpanded by rememberSaveable(activeProject.id) { mutableStateOf(false) }

    val unified = remember(activeProject, uiState.quizAttempts, uiState.totalXp) {
        ProjectProgressEngine.evaluate(
            project = activeProject,
            quizAttempts = uiState.quizAttempts,
            personalXp = uiState.totalXp
        )
    }
    val analysis = remember(activeProject) { BAAnalysisEngine.evaluateProgress(activeProject) }
    val lifecycle = remember(activeProject) { BALifecycleEngine.evaluateLifecycleProgress(activeProject) }
    val governanceStages = remember(activeProject) { BAGovernanceValidator.evaluateProjectReadiness(activeProject) }
    val nextBlockedGate = governanceStages.firstOrNull { !it.isReady }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val widthClass = widthClassFor(maxWidth)
        val hPadding = horizontalScreenPadding(widthClass)

        val overviewContent: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.md)) {
                if (uiState.projects.size > 1) {
                    WorkspaceProjectSwitcherStrip(
                        projects = uiState.projects,
                        activeProjectId = activeProject.id,
                        onSelectProject = onSelectProject
                    )
                }

                WorkspaceProjectOverviewCard(
                    project = activeProject,
                    unified = unified,
                    expanded = overviewDetailsExpanded,
                    onToggleExpanded = { overviewDetailsExpanded = !overviewDetailsExpanded },
                    onRequestDelete = { pendingDeleteProject = activeProject }
                )
            }
        }

        val toolsContent: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.md)) {
                // Category 1: Analysis
                WorkspaceSectionGroup(title = WorkspaceCategory.ANALYSIS.title) {
                    WorkspaceNavRow(
                        icon = Icons.Rounded.Route,
                        title = "BA Lifecycle Studio",
                        subtitle = "Phase ${lifecycle.activeRecommendedPhase.phaseNumber}: ${lifecycle.activeRecommendedPhase.shortTitle} · ${unified.lifecycleCompletedSteps}/${unified.lifecycleTotalSteps} steps",
                        statusChip = "${unified.lifecycleCompletionPercent}%",
                        onClick = onOpenLifecycleStudio,
                        testTag = "workspace_row_lifecycle"
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    WorkspaceNavRow(
                        icon = Icons.Rounded.Analytics,
                        title = "BA Analysis, MoSCoW & Risks",
                        subtitle = "${analysis.ratedStoriesCount}/${analysis.totalStories} MoSCoW rated · " +
                            if (analysis.hasProblemAnalysis || analysis.hasRiskAnalysis) "Analysis notes saved" else "Add root cause & risk notes",
                        statusChip = "${analysis.ratedStoriesCount}/${analysis.totalStories}",
                        onClick = { onOpenAnalysisWorkbench(1) },
                        testTag = "workspace_row_analysis"
                    )
                }

                // Category 2: Requirements
                WorkspaceSectionGroup(title = WorkspaceCategory.REQUIREMENTS.title) {
                    WorkspaceNavRow(
                        icon = Icons.Rounded.FactCheck,
                        title = "Requirements & Baseline Approval",
                        subtitle = if (analysis.isAlreadyConfirmed) {
                            "Baseline approved · ${analysis.reviewedCount}/${analysis.totalRequirements} requirements reviewed"
                        } else if (!analysis.hasStakeholderDiscovery) {
                            "Interview a stakeholder first · ${analysis.reviewedCount}/${analysis.totalRequirements} reviewed"
                        } else {
                            "${analysis.reviewedCount}/${analysis.totalRequirements} reviewed · Ready to approve baseline"
                        },
                        statusChip = if (analysis.isAlreadyConfirmed) "Approved" else "${unified.requirementsReadinessPercent}%",
                        onClick = { onOpenAnalysisWorkbench(0) },
                        testTag = "workspace_row_requirements"
                    )
                }

                // Category 3: Stakeholders
                WorkspaceSectionGroup(title = WorkspaceCategory.STAKEHOLDERS.title) {
                    WorkspaceNavRow(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        title = "1:1 Stakeholder Interviews",
                        subtitle = "${unified.stakeholdersConsultedCount} of ${unified.totalStakeholders} stakeholders consulted",
                        statusChip = "${unified.stakeholderDiscoveryPercent}%",
                        onClick = onOpenChat,
                        testTag = "workspace_row_chat"
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    WorkspaceNavRow(
                        icon = Icons.Rounded.Groups,
                        title = "All-Hands Stakeholder Roundtable",
                        subtitle = "Facilitate group alignment & resolve competing priorities",
                        statusChip = "${activeProject.roundtableMessages.size} msgs",
                        onClick = onOpenRoundtable,
                        testTag = "workspace_row_roundtable"
                    )
                }

                // Category 4: Documentation
                WorkspaceSectionGroup(title = WorkspaceCategory.DOCUMENTATION.title) {
                    WorkspaceNavRow(
                        icon = Icons.Rounded.AutoStories,
                        title = "Meeting Log & Decision Register",
                        subtitle = "Search saved transcripts & pin baseline decisions",
                        statusChip = "${unified.pinnedDecisionsCount} pinned",
                        onClick = onOpenMeetingLog,
                        testTag = "workspace_row_meeting_log"
                    )
                }

                // Category 5: Governance
                WorkspaceSectionGroup(title = WorkspaceCategory.GOVERNANCE.title) {
                    WorkspaceNavRow(
                        icon = Icons.Rounded.VerifiedUser,
                        title = "BA Quality Gates & Stage Readiness",
                        subtitle = nextBlockedGate?.let { gate ->
                            "Next gate: ${gate.title} (${gate.transitionLabel})"
                        } ?: "All ${unified.qualityGatesTotal} BA stage gates ready",
                        statusChip = "${unified.qualityGatesPassed}/${unified.qualityGatesTotal}",
                        onClick = onOpenKanban,
                        testTag = "workspace_row_governance"
                    )
                }
                WorkspaceExpandablePanel(
                    title = "Project Milestones (Requirements · Design · Testing)",
                    summary = "${unified.milestoneCompletionPercent}% milestone readiness",
                    expanded = milestonesExpanded,
                    onToggle = { milestonesExpanded = !milestonesExpanded },
                    testTag = "workspace_expand_milestones"
                ) {
                    MilestoneProgressDashboardCard(
                        project = activeProject,
                        onOpenChat = onOpenChat,
                        onOpenMeetingLog = onOpenMeetingLog,
                        onOpenKanban = onOpenKanban,
                        onOpenAnalysisWorkbench = { onOpenAnalysisWorkbench(0) }
                    )
                }

                // Category 6: Delivery
                WorkspaceSectionGroup(title = WorkspaceCategory.DELIVERY.title) {
                    WorkspaceNavRow(
                        icon = Icons.Rounded.ViewKanban,
                        title = "Kanban Backlog & Sprint Board",
                        subtitle = "${unified.storiesDone}/${unified.storiesTotal} stories Done · ${unified.sprintPointsLabel}",
                        statusChip = "${unified.sprintCompletionPercent}%",
                        onClick = onOpenKanban,
                        testTag = "workspace_row_kanban"
                    )
                }
                WorkspaceExpandablePanel(
                    title = "Key Metrics & Backlog Summary (${activeProject.userStories.size} Stories)",
                    summary = "${unified.storiesDone}/${unified.storiesTotal} stories completed · ${unified.sprintPointsLabel}",
                    expanded = metricsAndStoriesExpanded,
                    onToggle = { metricsAndStoriesExpanded = !metricsAndStoriesExpanded },
                    testTag = "workspace_expand_metrics"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ProjectMetricsSummaryCard(
                            project = activeProject,
                            onOpenKanban = onOpenKanban
                        )
                        activeProject.userStories.forEach { story ->
                            Surface(
                                shape = RoundedCornerShape(BAQuestRadii.button),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(BAQuestRadii.button))
                                    .clickable(onClick = onOpenKanban)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = story.code,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            PriorityBadge(priority = story.priority)
                                            Text(
                                                text = "${story.storyPoints} SP",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = story.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${story.column.label} · ${story.acceptanceCriteria.size} acceptance criteria",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Open in Kanban",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onGenerateProject,
                    enabled = !uiState.isGeneratingProject,
                    shape = RoundedCornerShape(BAQuestRadii.button),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = BAQuestTouchTargets.MinTarget)
                        .testTag("workspace_new_project_button")
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(BAQuestSpacing.sm))
                    Text("Start Another ${uiState.currentRank.currentDifficulty.label} Project")
                }
            }
        }

        if (widthClass.isTabletOrExpanded) {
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
                    contentPadding = PaddingValues(vertical = BAQuestSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.md)
                ) {
                    if (uiState.errorMessage != null) {
                        item { ErrorBanner(message = uiState.errorMessage, onDismiss = onDismissError) }
                    }
                    item { overviewContent() }
                }
                LazyColumn(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(vertical = BAQuestSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.md)
                ) {
                    item { toolsContent() }
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .testTag("workspace_list"),
                    contentPadding = PaddingValues(horizontal = hPadding, vertical = BAQuestSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.section)
                ) {
                    if (uiState.errorMessage != null) {
                        item { ErrorBanner(message = uiState.errorMessage, onDismiss = onDismissError) }
                    }
                    item { overviewContent() }
                    item { toolsContent() }
                    item { Spacer(modifier = Modifier.height(BAQuestSpacing.sm)) }
                }
            }
        }
    }

    pendingDeleteProject?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProject = null },
            title = { Text("Delete Project?") },
            text = {
                Text(
                    "Remove \"${target.title}\" and its conversations, stories, and notes? Your personal XP and unlocked Level Badges will be kept safely."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteProject = null
                        onDeleteProject(target.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_project_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteProject = null },
                    modifier = Modifier.testTag("cancel_delete_project_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun WorkspaceProjectSwitcherStrip(
    projects: List<BAProject>,
    activeProjectId: String,
    onSelectProject: (String) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(BAQuestSpacing.sm)) {
        items(projects, key = { it.id }) { project ->
            val selected = project.id == activeProjectId
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                },
                border = BorderStroke(
                    width = 0.5.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onSelectProject(project.id) }
                    .testTag("workspace_switch_${project.id}")
            ) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .widthIn(max = 220.dp)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun WorkspaceProjectOverviewCard(
    project: BAProject,
    unified: com.example.data.model.UnifiedProjectProgress,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onRequestDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(BAQuestRadii.card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BAQuestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "${project.companyName} · ${project.domain} · ${project.difficultyLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier.testTag("workspace_delete_project_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete project",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Unified 4-pillar summary progress
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Overall Project Progress · ${unified.statusLabel}",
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
                    progress = { unified.overallProjectCompletionFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    strokeCap = StrokeCap.Round
                )
            }

            // Expandable Project Brief (Problem, Business Goal, KPIs, Constraints)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(BAQuestRadii.chip))
                    .clickable(onClick = onToggleExpanded)
                    .padding(vertical = 4.dp)
                    .testTag("workspace_toggle_brief"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (expanded) "Hide Business Brief & Constraints" else "View Business Brief & Constraints",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(BAQuestRadii.button))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BriefDetailBlock("Business Problem", project.summary)
                    BriefDetailBlock("Business Objective", project.businessGoal)
                    if (project.keyMetrics.isNotEmpty()) {
                        BriefDetailBlock("Target KPIs", project.keyMetrics.joinToString("\n• ", prefix = "• "))
                    }
                    if (project.constraints.isNotEmpty()) {
                        BriefDetailBlock("Constraints", project.constraints.joinToString("\n• ", prefix = "• "))
                    }
                }
            }
        }
    }
}

@Composable
private fun BriefDetailBlock(label: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun WorkspaceSectionGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.sm)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        Card(
            shape = RoundedCornerShape(BAQuestRadii.card),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun WorkspaceNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    statusChip: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = BAQuestSpacing.md, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Text(
                text = statusChip,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun WorkspaceExpandablePanel(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.sm)) {
        Surface(
            shape = RoundedCornerShape(BAQuestRadii.card),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(BAQuestRadii.card))
                .clickable(onClick = onToggle)
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = BAQuestSpacing.md, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            content()
        }
    }
}
