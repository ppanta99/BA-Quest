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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ViewKanban
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.model.BAProject
import com.example.data.model.BARank
import com.example.data.model.KanbanColumn
import com.example.data.model.ProjectDifficulty
import com.example.data.model.ProjectProgressEngine
import com.example.data.model.UserStory
import com.example.ui.components.ErrorBanner
import com.example.ui.components.MilestoneProgressDashboardCard
import com.example.ui.components.PriorityBadge
import com.example.ui.components.ProjectMetricsSummaryCard
import com.example.ui.components.ProjectProgressDashboardCard
import com.example.ui.components.RequirementsKickoffCard
import com.example.ui.components.difficultyAccentColor
import com.example.ui.components.horizontalScreenPadding
import com.example.ui.components.widthClassFor
import com.example.ui.theme.BadgeEmerald
import com.example.viewmodel.BAQuestUiState
import kotlin.math.roundToInt

private val DOMAIN_OPTIONS = listOf("Any", "Logistics", "Fintech", "HealthTech", "E-Commerce", "SaaS", "EdTech")

@Composable
fun ProjectsScreen(
    uiState: BAQuestUiState,
    onSelectDomain: (String) -> Unit,
    onGenerateProject: () -> Unit,
    onSelectProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onDismissError: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenRoundtable: () -> Unit,
    onOpenKanban: () -> Unit,
    onOpenMeetingLog: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenAnalysisWorkbench: (initialTab: Int) -> Unit = {},
    onOpenConfusionHelper: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenLifecycleStudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var pendingDeleteProject by remember { mutableStateOf<BAProject?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val widthClass = widthClassFor(maxWidth)
        val hPadding = horizontalScreenPadding(widthClass)
        val activeProject = uiState.activeProject

        if (widthClass.isTabletOrExpanded && activeProject != null) {
            // Canonical Tablet Two-Pane Overview
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = hPadding),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (uiState.errorMessage != null) {
                        item(key = "error_banner") {
                            ErrorBanner(
                                message = uiState.errorMessage,
                                onDismiss = onDismissError
                            )
                        }
                    }

                    item(key = "hero_generator") {
                        ApprenticeTierHeroSection(
                            rank = uiState.currentRank,
                            totalXp = uiState.totalXp,
                            earnedBadgesCount = uiState.unlockedMilestoneLevels.size,
                            projectHistoryCount = uiState.projects.size,
                            selectedDomain = uiState.selectedDomainHint,
                            isGenerating = uiState.isGeneratingProject,
                            onSelectDomain = onSelectDomain,
                            onGenerateProject = onGenerateProject,
                            onOpenProfile = onOpenProfile
                        )
                    }

                    if (uiState.projects.size > 1) {
                        item(key = "project_switcher") {
                            ProjectSwitcherRow(
                                projects = uiState.projects,
                                activeProjectId = activeProject.id,
                                onSelectProject = onSelectProject,
                                onRequestDeleteProject = { proj -> pendingDeleteProject = proj }
                            )
                        }
                    }

                    item(key = "req_kickoff_${activeProject.id}") {
                        RequirementsKickoffCard(
                            project = activeProject,
                            onOpenWorkbench = onOpenAnalysisWorkbench,
                            onOpenConfusionHelper = onOpenConfusionHelper
                        )
                    }

                    item(key = "ba_lifecycle_card_${activeProject.id}") {
                        BALifecycleJourneyCard(
                            project = activeProject,
                            onOpenLifecycleStudio = onOpenLifecycleStudio
                        )
                    }

                    item(key = "metrics_summary_${activeProject.id}") {
                        ProjectMetricsSummaryCard(
                            project = activeProject,
                            onOpenKanban = onOpenKanban
                        )
                    }

                    // Project Progress Milestones ONLY (Requirements, Design, Testing) — Level Badges live in User Profile
                    item(key = "milestone_dashboard_${activeProject.id}") {
                        MilestoneProgressDashboardCard(
                            project = activeProject,
                            onOpenChat = onOpenChat,
                            onOpenMeetingLog = onOpenMeetingLog,
                            onOpenKanban = onOpenKanban,
                            onOpenAnalysisWorkbench = { onOpenAnalysisWorkbench(0) }
                        )
                    }

                    item(key = "progress_dashboard_${activeProject.id}") {
                        ProjectProgressDashboardCard(
                            project = activeProject,
                            onOpenKanban = onOpenKanban
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "active_brief") {
                        ActiveProjectBriefCard(
                            project = activeProject,
                            onOpenChat = onOpenChat,
                            onOpenRoundtable = onOpenRoundtable,
                            onOpenKanban = onOpenKanban,
                            onOpenMeetingLog = onOpenMeetingLog,
                            onDeleteProject = { pendingDeleteProject = activeProject }
                        )
                    }

                    item(key = "stories_header") {
                        ProjectBacklogSectionHeader(
                            storyCount = activeProject.userStories.size,
                            onOpenKanban = onOpenKanban
                        )
                    }

                    itemsIndexed(
                        items = activeProject.userStories,
                        key = { _, it -> it.id }
                    ) { index, story ->
                        StoryBriefPreviewCard(
                            index = index,
                            story = story,
                            onOpenKanban = onOpenKanban
                        )
                    }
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
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(horizontal = hPadding, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (uiState.errorMessage != null) {
                        item(key = "error_banner") {
                            ErrorBanner(
                                message = uiState.errorMessage,
                                onDismiss = onDismissError
                            )
                        }
                    }

                    item(key = "hero_generator") {
                        ApprenticeTierHeroSection(
                            rank = uiState.currentRank,
                            totalXp = uiState.totalXp,
                            earnedBadgesCount = uiState.unlockedMilestoneLevels.size,
                            projectHistoryCount = uiState.projects.size,
                            selectedDomain = uiState.selectedDomainHint,
                            isGenerating = uiState.isGeneratingProject,
                            onSelectDomain = onSelectDomain,
                            onGenerateProject = onGenerateProject,
                            onOpenProfile = onOpenProfile
                        )
                    }

                    if (uiState.projects.size > 1) {
                        item(key = "project_switcher") {
                            ProjectSwitcherRow(
                                projects = uiState.projects,
                                activeProjectId = activeProject?.id,
                                onSelectProject = onSelectProject,
                                onRequestDeleteProject = { proj -> pendingDeleteProject = proj }
                            )
                        }
                    }

                    if (activeProject == null) {
                        item(key = "empty_projects") {
                            EmptyProjectsOnboardingCard(
                                isGenerating = uiState.isGeneratingProject,
                                onGenerateProject = onGenerateProject
                            )
                        }
                    } else {
                        item(key = "req_kickoff_${activeProject.id}") {
                            RequirementsKickoffCard(
                                project = activeProject,
                                onOpenWorkbench = onOpenAnalysisWorkbench,
                                onOpenConfusionHelper = onOpenConfusionHelper
                            )
                        }

                        item(key = "ba_lifecycle_card_${activeProject.id}") {
                            BALifecycleJourneyCard(
                                project = activeProject,
                                onOpenLifecycleStudio = onOpenLifecycleStudio
                            )
                        }

                        item(key = "metrics_summary_${activeProject.id}") {
                            ProjectMetricsSummaryCard(
                                project = activeProject,
                                onOpenKanban = onOpenKanban
                            )
                        }

                        // Project Progress Milestones ONLY (Requirements, Design, Testing) — Level Badges live in User Profile
                        item(key = "milestone_dashboard_${activeProject.id}") {
                            MilestoneProgressDashboardCard(
                                project = activeProject,
                                onOpenChat = onOpenChat,
                                onOpenMeetingLog = onOpenMeetingLog,
                                onOpenKanban = onOpenKanban,
                                onOpenAnalysisWorkbench = { onOpenAnalysisWorkbench(0) }
                            )
                        }

                        item(key = "progress_dashboard_${activeProject.id}") {
                            ProjectProgressDashboardCard(
                                project = activeProject,
                                onOpenKanban = onOpenKanban
                            )
                        }

                        item(key = "active_brief") {
                            ActiveProjectBriefCard(
                                project = activeProject,
                                onOpenChat = onOpenChat,
                                onOpenRoundtable = onOpenRoundtable,
                                onOpenKanban = onOpenKanban,
                                onOpenMeetingLog = onOpenMeetingLog,
                                onDeleteProject = { pendingDeleteProject = activeProject }
                            )
                        }

                        item(key = "stories_header") {
                            ProjectBacklogSectionHeader(
                                storyCount = activeProject.userStories.size,
                                onOpenKanban = onOpenKanban
                            )
                        }

                        itemsIndexed(
                            items = activeProject.userStories,
                            key = { _, it -> it.id }
                        ) { index, story ->
                            StoryBriefPreviewCard(
                                index = index,
                                story = story,
                                onOpenKanban = onOpenKanban
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(14.dp)) }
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
private fun ApprenticeTierHeroSection(
    rank: BARank,
    totalXp: Int,
    earnedBadgesCount: Int,
    projectHistoryCount: Int,
    selectedDomain: String,
    isGenerating: Boolean,
    onSelectDomain: (String) -> Unit,
    onGenerateProject: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = rank.progressFor(totalXp),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "tier_xp_progress"
    )

    val currentDifficulty = rank.currentDifficulty
    val tierAccent = difficultyAccentColor(currentDifficulty.tier)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Tier Status Overline Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(tierAccent)
                )
                Text(
                    text = currentDifficulty.shortBadge.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = tierAccent,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = if (rank.isQuestPassed) {
                    "Level 100 / 100 · $totalXp XP"
                } else {
                    "Level ${rank.level} / 100 · $totalXp / ${rank.nextLevelXp} XP"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = rank.title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (rank.isQuestPassed) {
                    "Passed the BA Quest! Projects now generate at full flagship Capstone scale."
                } else {
                    "${currentDifficulty.summaryDescription} As your User Profile levels up, new projects scale up automatically."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Solid Cupertino XP Progress Track (no gradients)
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = if (rank.isQuestPassed) tierAccent else MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            strokeCap = StrokeCap.Round
        )

        // Compact link pill to User Profile (Level Badges 10-100 & Project History Summarizer)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenProfile)
                .testTag("hero_open_profile_link")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "My Profile · $earnedBadgesCount/10 Level Badges · $projectHistoryCount Projects",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "View your Level Badges (10–100) & summarize previous projects",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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

        Spacer(modifier = Modifier.height(2.dp))

        // Full-width Primary Action Button
        Button(
            onClick = onGenerateProject,
            enabled = !isGenerating,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("new_project_button")
        ) {
            if (isGenerating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Generating ${currentDifficulty.label} Project...",
                    style = MaterialTheme.typography.titleMedium
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "New ${currentDifficulty.label} Project (${currentDifficulty.targetStoryCount} Stories)",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Target Domain Filter Pills
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(DOMAIN_OPTIONS) { domain ->
                val selected = domain == selectedDomain
                val displayLabel = if (domain == "Any") "All" else domain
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
                        .testTag("domain_chip_${domain.lowercase()}")
                ) {
                    Text(
                        text = displayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectSwitcherRow(
    projects: List<BAProject>,
    activeProjectId: String?,
    onSelectProject: (String) -> Unit,
    onRequestDeleteProject: (BAProject) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "SAVED SIMULATIONS (${projects.size})",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(projects, key = { it.id }) { project ->
                val isActive = project.id == activeProjectId
                val unified = remember(project) { ProjectProgressEngine.evaluate(project) }
                val pct = unified.overallProjectCompletionPercent

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(
                        width = if (isActive) 1.5.dp else 0.5.dp,
                        color = if (isActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .width(214.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectProject(project.id) }
                        .testTag("project_switch_${project.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${project.difficultyLabel} · ${project.domain} · $pct% Overall",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = project.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!isActive) {
                                IconButton(
                                    onClick = { onRequestDeleteProject(project) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete project",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        LinearProgressIndicator(
                            progress = { unified.overallProjectCompletionFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 6.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = MaterialTheme.colorScheme.primary,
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
private fun EmptyProjectsOnboardingCard(
    isGenerating: Boolean,
    onGenerateProject: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.empty_projects_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.empty_projects_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OnboardingStepLine("01", "Generate realistic projects that adapt and grow bigger as your BA Level rises")
                OnboardingStepLine("02", "Interview 4 human-like stakeholders with distinct voices, profiles & live coaching")
                OnboardingStepLine("03", "Master all 6 core BA phases + adaptive domain & enterprise phases on every project")
                OnboardingStepLine("04", "Earn animated badges every 10 levels and Pass the BA Quest at Level 100")
            }
            Button(
                onClick = onGenerateProject,
                enabled = !isGenerating,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_state_new_project_button")
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Generate First Project")
            }
        }
    }
}

@Composable
private fun BALifecycleJourneyCard(
    project: BAProject,
    onOpenLifecycleStudio: () -> Unit
) {
    val snapshot = remember(
        project.id,
        project.difficultyTier,
        project.domain,
        project.analysisWorkspace.completedLifecycleSteps,
        project.analysisWorkspace.lifecycleDecisionAnswers
    ) {
        BALifecycleEngine.evaluateLifecycleProgress(project)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = snapshot.overallProgressFraction,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "lifecycle_card_progress"
    )

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.testTag("ba_lifecycle_journey_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Route,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${snapshot.activePhases.size}-PHASE ADAPTIVE BA STUDIO · ${project.domain.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${snapshot.completedStepsCount}/${snapshot.totalSteps} Steps",
                    style = MaterialTheme.typography.labelSmall,
                    color = BadgeEmerald,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.lifecycle_studio_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                val nextStep = snapshot.nextStep
                Text(
                    text = if (snapshot.isAllPhasesComplete) {
                        "All ${snapshot.activePhases.size} BA Phases mastered on ${project.title}! Generate a higher-tier project to unlock new challenges."
                    } else if (nextStep != null) {
                        "Next (${nextStep.stepCode}): ${nextStep.title} — tailored to ${project.companyName} with interactive labs & stakeholder tips."
                    } else {
                        "Practice all BA phases interactively on ${project.title} with real-time stakeholder coaching."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Adaptive Phase Mini Progress Strip (7 phases on Starter/Growing, 8 phases on Tier 3+)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                snapshot.activePhases.forEach { phase ->
                    val (done, total) = snapshot.phaseCompletionMap[phase] ?: (0 to 0)
                    val complete = total > 0 && done >= total
                    val active = phase == snapshot.activeRecommendedPhase && !snapshot.isAllPhasesComplete
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = when {
                            complete -> BadgeEmerald.copy(alpha = 0.16f)
                            active -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "P${phase.phaseNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    complete -> BadgeEmerald
                                    active -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (complete) "✓" else "$done/$total",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (snapshot.isAllPhasesComplete) BadgeEmerald else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                strokeCap = StrokeCap.Round
            )

            Button(
                onClick = onOpenLifecycleStudio,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_lifecycle_studio_card_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Route,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_open_studio_cta),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OnboardingStepLine(number: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ActiveProjectBriefCard(
    project: BAProject,
    onOpenChat: () -> Unit,
    onOpenRoundtable: () -> Unit,
    onOpenKanban: () -> Unit,
    onOpenMeetingLog: () -> Unit,
    onDeleteProject: () -> Unit
) {
    val interviewedAny = project.chatsByPersona.values.any { it.isNotEmpty() } ||
        project.roundtableMessages.isNotEmpty()
    val constraintIcons = listOf(Icons.Rounded.Storage, Icons.Rounded.VerifiedUser, Icons.Rounded.Shield)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Domain Pill + Company Name + Live Sprint Dot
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
                    val diffColor = difficultyAccentColor(project.difficultyTier)
                    val diffLabel = ProjectDifficulty.fromTier(project.difficultyTier).label.uppercase()
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = diffColor.copy(alpha = 0.14f),
                        modifier = Modifier.testTag("project_difficulty_badge")
                    ) {
                        Text(
                            text = diffLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = diffColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = project.domain.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = project.companyName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiary)
                        )
                        Text(
                            text = "Live Sprint",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    IconButton(
                        onClick = onDeleteProject,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("delete_active_project_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete active project",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // Title & Summary
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = project.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Inset Business Objective Box
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TrackChanges,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "BUSINESS OBJECTIVE",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = project.businessGoal,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Architecture Constraints
            AnimatedVisibility(visible = project.constraints.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ARCHITECTURE CONSTRAINTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    project.constraints.forEachIndexed { idx, constraint ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Icon(
                                imageVector = constraintIcons[idx % constraintIcons.size],
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(17.dp)
                            )
                            Text(
                                text = constraint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Success Acceptance Criteria / KPIs
            AnimatedVisibility(visible = project.keyMetrics.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        text = "SUCCESS ACCEPTANCE CRITERIA",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    project.keyMetrics.forEachIndexed { idx, metric ->
                        val isChecked = idx == 0 && interviewedAny
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isChecked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isChecked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = metric,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Primary All-Hands Stakeholder Roundtable Launch CTA for this running project
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenRoundtable)
                    .testTag("brief_roundtable_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Open All-Hands Stakeholder Table (4 Seated)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 3-Column Quick Action Row (Interview | Kanban | Decisions)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenChat)
                        .testTag("brief_interview_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Interview",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenKanban)
                        .testTag("brief_kanban_cta")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ViewKanban,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Kanban",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenMeetingLog)
                        .testTag("brief_meeting_log_cta")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HistoryEdu,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Decisions",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectBacklogSectionHeader(
    storyCount: Int,
    onOpenKanban: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Sprint Backlog Preview",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = "$storyCount items",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Text(
            text = "View All",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenKanban)
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("brief_open_kanban_button")
        )
    }
}

@Composable
private fun StoryBriefPreviewCard(
    index: Int,
    story: UserStory,
    onOpenKanban: () -> Unit
) {
    var expanded by remember(story.id) { mutableStateOf(false) }
    val numLabel = (index + 1).toString().padStart(2, '0')

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { expanded = !expanded }
            .testTag("brief_story_card_${story.code}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = numLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = story.code,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        PriorityBadge(priority = story.priority)
                        Text(
                            text = "${story.storyPoints} pts",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = story.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = if (expanded) 3 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = story.description,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (expanded) 6 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (expanded) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Open on Kanban →",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onOpenKanban)
                                .padding(vertical = 2.dp)
                        )
                    }
                }
            }

            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier
                    .padding(top = 6.dp, start = 4.dp)
                    .size(20.dp)
            )
        }
    }
}
