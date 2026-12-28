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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BAGovernanceValidator
import com.example.data.model.BAProject
import com.example.data.model.GovernanceAction
import com.example.data.model.KanbanColumn
import com.example.data.model.StageGateCheckResult
import com.example.data.model.StageGateRequirement
import com.example.data.model.StakeholderPersona
import com.example.data.model.StoryPriority
import com.example.data.model.UserStory
import com.example.ui.components.BAGovernanceChecklistDialog
import com.example.ui.components.NoActiveProjectPlaceholder
import com.example.ui.components.PriorityBadge
import com.example.ui.components.StageGateBlockedDialog
import com.example.ui.theme.baQuestColors
import com.example.viewmodel.BAQuestUiState
import kotlin.math.roundToInt

internal object KanbanUiDefaults {
    const val CARD_DETAILS_EXPANDED_BY_DEFAULT = false
    const val MIN_TOUCH_TARGET_DP = 48
}

internal data class KanbanCardPresentation(
    val storyId: String,
    val title: String,
    val statusLabel: String,
    val priority: StoryPriority,
    val storyPoints: Int,
    val acceptanceCriteria: List<String>,
    val missingMinAcceptanceCriteria: Boolean,
    val nextColumn: KanbanColumn?,
    val nextGateCheck: StageGateCheckResult?,
    val isDone: Boolean,
    val isNextStageLocked: Boolean,
    val gateBadgeLabel: String,
    val gateExplanationTitle: String,
    val gateExplanationSummary: String,
    val unmetRequirements: List<StageGateRequirement>
)

internal object KanbanCardFormatter {
    fun format(project: BAProject, story: UserStory): KanbanCardPresentation {
        val nextColumn = story.column.next()
        val nextGateCheck = nextColumn?.let { target ->
            BAGovernanceValidator.validateTransition(project, story, target)
        }
        val isDone = story.column == KanbanColumn.DONE
        val isNextStageLocked = nextGateCheck != null && !nextGateCheck.isAllowed
        val missingMinAc = story.acceptanceCriteria.size < BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA
        val unmet = nextGateCheck?.unmetRequirements.orEmpty()

        val gateBadgeLabel = when {
            isDone -> "Verified"
            isNextStageLocked && unmet.isNotEmpty() -> "Gate Closed (${unmet.size})"
            isNextStageLocked -> "Gate Closed"
            missingMinAc -> "Needs ${BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA}+ AC"
            else -> "Gate Ready"
        }

        val gateExplanationTitle = when {
            isDone -> "Definition of Done Verified"
            nextGateCheck != null -> nextGateCheck.stageRuleTitle
            else -> "Workflow Status"
        }

        val gateExplanationSummary = when {
            isDone -> "All BA stage gates, acceptance criteria, and QA verification checks are satisfied."
            nextGateCheck == null -> "Story is at the final workflow stage."
            nextGateCheck.isAllowed -> "All Phase 1 quality gate checks passed for moving from ${story.column.label} to ${nextColumn?.label}."
            nextGateCheck.summaryReason.isNotBlank() -> nextGateCheck.summaryReason
            else -> "Complete the required BA steps below to advance from ${story.column.label} to ${nextColumn?.label}."
        }

        return KanbanCardPresentation(
            storyId = story.code,
            title = story.title,
            statusLabel = story.column.label,
            priority = story.priority,
            storyPoints = story.storyPoints,
            acceptanceCriteria = story.acceptanceCriteria,
            missingMinAcceptanceCriteria = missingMinAc,
            nextColumn = nextColumn,
            nextGateCheck = nextGateCheck,
            isDone = isDone,
            isNextStageLocked = isNextStageLocked,
            gateBadgeLabel = gateBadgeLabel,
            gateExplanationTitle = gateExplanationTitle,
            gateExplanationSummary = gateExplanationSummary,
            unmetRequirements = unmet
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KanbanScreen(
    uiState: BAQuestUiState,
    onAddStory: (
        title: String,
        description: String,
        acceptanceCriteria: List<String>,
        priority: StoryPriority,
        storyPoints: Int,
        column: KanbanColumn
    ) -> Unit,
    onAddAcceptanceCriterion: (storyId: String, criterion: String) -> Unit,
    onMoveStory: (storyId: String, targetColumn: KanbanColumn) -> Unit,
    onDeleteStory: (storyId: String) -> Unit,
    onOpenStakeholderChat: (StakeholderPersona) -> Unit,
    onOpenMeetingLog: () -> Unit,
    onNavigateToProjects: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeProject = uiState.activeProject
    if (activeProject == null) {
        NoActiveProjectPlaceholder(
            featureTitle = "Agile Kanban Board",
            featureHint = "Generate an AI project first to organize your User Stories across Backlog, In Progress, QA/Review, and Done.",
            onNavigateToProjects = onNavigateToProjects,
            modifier = modifier
        )
        return
    }

    var showAddStoryDialog by remember { mutableStateOf(false) }
    var showGovernanceChecklist by remember { mutableStateOf(false) }
    var selectedStoryId by remember { mutableStateOf<String?>(null) }
    var selectedColumn by rememberSaveable { mutableStateOf(KanbanColumn.BACKLOG) }
    var blockedAttempt by remember { mutableStateOf<Pair<UserStory, StageGateCheckResult>?>(null) }
    val selectedStory = activeProject.userStories.firstOrNull { it.id == selectedStoryId }

    val storiesByColumn = remember(activeProject.userStories) {
        KanbanColumn.entries.associateWith { col ->
            activeProject.userStories.filter { it.column == col }
        }
    }

    val stageReadiness = remember(
        activeProject.userStories,
        activeProject.chatsByPersona,
        activeProject.roundtableMessages
    ) {
        BAGovernanceValidator.evaluateProjectReadiness(activeProject)
    }
    val unlockedStagesCount = stageReadiness.count { it.isReady }
    val gateFraction = if (stageReadiness.isNotEmpty()) {
        unlockedStagesCount.toFloat() / stageReadiness.size.toFloat()
    } else 0f
    val animatedGateProgress by animateFloatAsState(
        targetValue = gateFraction,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "kanban_gate_progress"
    )

    val totalStories = activeProject.userStories.size
    val doneStories = storiesByColumn[KanbanColumn.DONE].orEmpty().size
    val inProgressCount = storiesByColumn[KanbanColumn.IN_PROGRESS].orEmpty().size
    val totalPoints = activeProject.userStories.sumOf { it.storyPoints }
    val donePoints = storiesByColumn[KanbanColumn.DONE].orEmpty().sumOf { it.storyPoints }
    val percentComplete = if (totalStories > 0) ((doneStories.toFloat() / totalStories) * 100f).roundToInt() else 0

    fun attemptStoryTransition(story: UserStory, targetColumn: KanbanColumn) {
        val result = BAGovernanceValidator.validateTransition(activeProject, story, targetColumn)
        if (result.isAllowed) {
            onMoveStory(story.id, targetColumn)
        } else {
            blockedAttempt = story to result
        }
    }

    fun handleGovernanceAction(action: GovernanceAction, storyIdForAc: String?) {
        blockedAttempt = null
        showGovernanceChecklist = false
        when (action) {
            GovernanceAction.INTERVIEW_BUSINESS_OR_PO -> onOpenStakeholderChat(StakeholderPersona.BUSINESS_STAKEHOLDER)
            GovernanceAction.INTERVIEW_DEVELOPER -> onOpenStakeholderChat(StakeholderPersona.SOFTWARE_DEVELOPER)
            GovernanceAction.PIN_DECISION_IN_LOG -> onOpenMeetingLog()
            GovernanceAction.INTERVIEW_QA_TESTER -> onOpenStakeholderChat(StakeholderPersona.QA_TESTER)
            GovernanceAction.EDIT_ACCEPTANCE_CRITERIA -> {
                if (storyIdForAc != null) {
                    selectedStoryId = storyIdForAc
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val showAllFourColumns = maxWidth >= 960.dp
        val hPadding = if (maxWidth >= 600.dp) 24.dp else 16.dp

        if (showAllFourColumns) {
            // Large Tablet 4-Column Side-by-Side Board
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SprintQualityGateCard(
                    project = activeProject,
                    unlockedStages = unlockedStagesCount,
                    totalStages = stageReadiness.size,
                    animatedGateProgress = animatedGateProgress,
                    donePoints = donePoints,
                    totalPoints = totalPoints,
                    doneStories = doneStories,
                    totalStories = totalStories,
                    percentComplete = percentComplete,
                    onOpenGovernanceChecklist = { showGovernanceChecklist = true }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KanbanColumn.entries.forEach { column ->
                        val columnStories = storiesByColumn[column].orEmpty()
                        KanbanColumnLane(
                            project = activeProject,
                            column = column,
                            stories = columnStories,
                            onStoryClick = { selectedStoryId = it.id },
                            onMoveLeft = { story ->
                                story.column.previous()?.let { prev -> attemptStoryTransition(story, prev) }
                            },
                            onMoveRight = { story ->
                                story.column.next()?.let { next -> attemptStoryTransition(story, next) }
                            },
                            onTakeGateAction = { story, action ->
                                handleGovernanceAction(action, story.id)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }

                SprintHealthFooterBar(
                    inProgressCount = inProgressCount,
                    unlockedStages = unlockedStagesCount,
                    totalStages = stageReadiness.size,
                    onClick = { showGovernanceChecklist = true }
                )
            }
        } else {
            // Phone / Foldable Cupertino Segmented Board Layout
            val activeColumnStories = storiesByColumn[selectedColumn].orEmpty()
            val activeColumnPoints = activeColumnStories.sumOf { it.storyPoints }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(horizontal = hPadding, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "kanban_sprint_card") {
                        SprintQualityGateCard(
                            project = activeProject,
                            unlockedStages = unlockedStagesCount,
                            totalStages = stageReadiness.size,
                            animatedGateProgress = animatedGateProgress,
                            donePoints = donePoints,
                            totalPoints = totalPoints,
                            doneStories = doneStories,
                            totalStories = totalStories,
                            percentComplete = percentComplete,
                            onOpenGovernanceChecklist = { showGovernanceChecklist = true }
                        )
                    }

                    item(key = "kanban_segmented_control") {
                        AppleKanbanSegmentedControl(
                            selectedColumn = selectedColumn,
                            storiesByColumn = storiesByColumn,
                            onSelectColumn = { selectedColumn = it }
                        )
                    }

                    item(key = "kanban_section_header") {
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
                                    text = if (selectedColumn == KanbanColumn.BACKLOG) "Sprint Backlog" else selectedColumn.label,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (selectedColumn == KanbanColumn.DONE) {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    }
                                ) {
                                    Text(
                                        text = when (selectedColumn) {
                                            KanbanColumn.BACKLOG -> "PRIORITIZED"
                                            KanbanColumn.IN_PROGRESS -> "ACTIVE"
                                            KanbanColumn.QA_REVIEW -> "VERIFICATION"
                                            KanbanColumn.DONE -> "SHIPPED"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selectedColumn == KanbanColumn.DONE) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.secondary
                                        },
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = "$activeColumnPoints pts • ${activeColumnStories.size} ${if (activeColumnStories.size == 1) "Item" else "Items"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (activeColumnStories.isEmpty()) {
                        item(key = "kanban_empty_col") {
                            EmptyKanbanColumnCard(column = selectedColumn)
                        }
                    } else {
                        items(activeColumnStories, key = { it.id }) { story ->
                            val presentation = remember(
                                activeProject.chatsByPersona,
                                activeProject.roundtableMessages,
                                story
                            ) {
                                KanbanCardFormatter.format(activeProject, story)
                            }
                            KanbanStoryCard(
                                story = story,
                                presentation = presentation,
                                onClick = { selectedStoryId = story.id },
                                onMoveLeft = {
                                    story.column.previous()?.let { prev -> attemptStoryTransition(story, prev) }
                                },
                                onMoveRight = {
                                    story.column.next()?.let { next -> attemptStoryTransition(story, next) }
                                },
                                onTakeGateAction = { action ->
                                    handleGovernanceAction(action, story.id)
                                }
                            )
                        }
                    }

                    item(key = "kanban_sprint_health") {
                        SprintHealthFooterBar(
                            inProgressCount = inProgressCount,
                            unlockedStages = unlockedStagesCount,
                            totalStages = stageReadiness.size,
                            onClick = { showGovernanceChecklist = true }
                        )
                    }

                    item(key = "kanban_fab_spacer") {
                        Spacer(modifier = Modifier.height(74.dp))
                    }
                }
            }
        }

        // Pill-shaped Cupertino + Add Story FAB
        ExtendedFloatingActionButton(
            onClick = { showAddStoryDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(999.dp),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.action_add_story)
                )
            },
            text = {
                Text(
                    text = "Add Story",
                    style = MaterialTheme.typography.labelLarge
                )
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_story_button")
        )
    }

    if (showAddStoryDialog) {
        AddUserStoryDialog(
            onDismiss = { showAddStoryDialog = false },
            onSave = { title, desc, criteria, priority, points ->
                onAddStory(title, desc, criteria, priority, points, KanbanColumn.BACKLOG)
                selectedColumn = KanbanColumn.BACKLOG
                showAddStoryDialog = false
            }
        )
    }

    if (showGovernanceChecklist) {
        BAGovernanceChecklistDialog(
            stages = stageReadiness,
            onDismiss = { showGovernanceChecklist = false },
            onTakeAction = { action -> handleGovernanceAction(action, null) }
        )
    }

    val blockedPair = blockedAttempt
    if (blockedPair != null) {
        StageGateBlockedDialog(
            story = blockedPair.first,
            result = blockedPair.second,
            onDismiss = { blockedAttempt = null },
            onTakeAction = { action -> handleGovernanceAction(action, blockedPair.first.id) }
        )
    }

    if (selectedStory != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedStoryId = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            StoryDetailBottomSheet(
                project = activeProject,
                story = selectedStory,
                onAttemptMoveToColumn = { target ->
                    attemptStoryTransition(selectedStory, target)
                },
                onAddAcceptanceCriterion = { criterion ->
                    onAddAcceptanceCriterion(selectedStory.id, criterion)
                },
                onDelete = {
                    onDeleteStory(selectedStory.id)
                    selectedStoryId = null
                },
                onClose = { selectedStoryId = null }
            )
        }
    }
}

@Composable
private fun SprintQualityGateCard(
    project: BAProject,
    unlockedStages: Int,
    totalStages: Int,
    animatedGateProgress: Float,
    donePoints: Int,
    totalPoints: Int,
    doneStories: Int,
    totalStories: Int,
    percentComplete: Int,
    onOpenGovernanceChecklist: () -> Unit
) {
    val gatePct = if (totalStages > 0) ((unlockedStages.toFloat() / totalStages) * 100f).roundToInt() else 0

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "SPRINT DELIVERY • ${project.domain.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiary)
                    )
                    Text(
                        text = "Active Sync",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = "$doneStories/$totalStories Done",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = project.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Tappable Quality Gate Row
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenGovernanceChecklist)
                    .padding(vertical = 2.dp)
                    .testTag("kanban_ba_gates_button"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (unlockedStages == totalStages) Icons.Rounded.VerifiedUser else Icons.Rounded.Lock,
                            contentDescription = stringResource(R.string.kanban_ba_gates_label),
                            tint = if (unlockedStages == totalStages) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Quality Gate",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = "$unlockedStages / $totalStages Passed ($gatePct% Ready)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                LinearProgressIndicator(
                    progress = { animatedGateProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = MaterialTheme.colorScheme.tertiary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    strokeCap = StrokeCap.Round
                )
            }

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
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Sprint Progress: $donePoints / $totalPoints SP",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenGovernanceChecklist)
                ) {
                    Text(
                        text = "$percentComplete% Sprint Done",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleKanbanSegmentedControl(
    selectedColumn: KanbanColumn,
    storiesByColumn: Map<KanbanColumn, List<UserStory>>,
    onSelectColumn: (KanbanColumn) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            KanbanColumn.entries.forEach { column ->
                val selected = column == selectedColumn
                val count = storiesByColumn[column].orEmpty().size
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = if (selected) {
                        BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    } else null,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onSelectColumn(column) }
                        .testTag("kanban_jump_${column.name.lowercase()}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = "${column.shortLabel} ($count)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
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
private fun KanbanColumnLane(
    project: BAProject,
    column: KanbanColumn,
    stories: List<UserStory>,
    onStoryClick: (UserStory) -> Unit,
    onMoveLeft: (UserStory) -> Unit,
    onMoveRight: (UserStory) -> Unit,
    onTakeGateAction: (UserStory, GovernanceAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDoneCol = column == KanbanColumn.DONE
    val columnPoints = stories.sumOf { it.storyPoints }

    Surface(
        modifier = modifier
            .testTag("kanban_column_${column.name.lowercase()}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = column.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isDoneCol) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$columnPoints pts",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isDoneCol) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ) {
                        Text(
                            text = "${stories.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDoneCol) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

            if (stories.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Inbox,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "No stories in ${column.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(stories, key = { it.id }) { story ->
                        val presentation = remember(
                            project.chatsByPersona,
                            project.roundtableMessages,
                            story
                        ) {
                            KanbanCardFormatter.format(project, story)
                        }
                        KanbanStoryCard(
                            story = story,
                            presentation = presentation,
                            onClick = { onStoryClick(story) },
                            onMoveLeft = { onMoveLeft(story) },
                            onMoveRight = { onMoveRight(story) },
                            onTakeGateAction = { action -> onTakeGateAction(story, action) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(64.dp)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KanbanStoryCard(
    story: UserStory,
    presentation: KanbanCardPresentation,
    onClick: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onTakeGateAction: (GovernanceAction) -> Unit
) {
    val isDone = presentation.isDone
    val isNextStageLocked = presentation.isNextStageLocked
    val missingMinAc = presentation.missingMinAcceptanceCriteria
    var detailsExpanded by rememberSaveable(story.id) {
        mutableStateOf(KanbanUiDefaults.CARD_DETAILS_EXPANDED_BY_DEFAULT)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("kanban_story_card_${story.code}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Pills Row: Story ID | Priority | Story Points
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = presentation.storyId,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                        )
                    }
                    PriorityBadge(priority = presentation.priority)
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${presentation.storyPoints} pts",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Text(
                text = presentation.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Status & Gate Readiness Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isDone) {
                        MaterialTheme.baQuestColors.successContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                ) {
                    Text(
                        text = presentation.statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDone) {
                            MaterialTheme.baQuestColors.onSuccessContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                    )
                }

                when {
                    isDone -> {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.baQuestColors.success
                        ) {
                            Text(
                                text = presentation.gateBadgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.baQuestColors.onSuccess,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    isNextStageLocked -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = stringResource(R.string.kanban_stage_locked_desc),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = presentation.gateBadgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    missingMinAc -> {
                        Text(
                            text = presentation.gateBadgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    else -> {
                        Text(
                            text = presentation.gateBadgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.baQuestColors.success,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Expandable Full Acceptance Criteria & Quality Gate Explanation Toggle
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = KanbanUiDefaults.MIN_TOUCH_TARGET_DP.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { detailsExpanded = !detailsExpanded }
                    .testTag("kanban_expand_${story.code}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (detailsExpanded) {
                                "Hide AC & Quality Gate Details"
                            } else {
                                "Acceptance Criteria (${presentation.acceptanceCriteria.size}) & Quality Gate"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isNextStageLocked) {
                                "${presentation.gateExplanationTitle} · Tap to view blockers & fixes"
                            } else {
                                "${presentation.gateExplanationTitle} · Tap to view full criteria"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isNextStageLocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = if (detailsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (detailsExpanded) "Collapse card details" else "Expand card details",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = detailsExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kanban_details_${story.code}"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (story.description.isNotBlank()) {
                        Text(
                            text = story.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Full Acceptance Criteria Section
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ACCEPTANCE CRITERIA (${presentation.acceptanceCriteria.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                            if (missingMinAc) {
                                Text(
                                    text = "Min ${BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA} required",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (presentation.acceptanceCriteria.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Text(
                                    text = "No acceptance criteria added yet. Add at least ${BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA} testable Given/When/Then criteria.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        } else {
                            presentation.acceptanceCriteria.forEachIndexed { index, criterion ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${index + 1}.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = criterion,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Actionable Quality Gate Explanation (Phase 1 BAGovernanceValidator data)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isNextStageLocked) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.baQuestColors.successContainer.copy(alpha = 0.65f)
                        },
                        border = BorderStroke(
                            0.5.dp,
                            if (isNextStageLocked) {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                            } else {
                                MaterialTheme.baQuestColors.success.copy(alpha = 0.35f)
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isNextStageLocked) Icons.Rounded.Lock else Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = if (isNextStageLocked) MaterialTheme.colorScheme.error else MaterialTheme.baQuestColors.success,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = presentation.gateExplanationTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = presentation.gateExplanationSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            presentation.unmetRequirements.forEach { req ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = req.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Why blocked: ${req.whyBlocked}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            text = "Missing: ${req.missingArtifact}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "How to unlock: ${req.howToImprove}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (req.recommendedStakeholder != null) {
                                            Text(
                                                text = "Recommended contact: ${req.recommendedStakeholder.displayName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        FilledTonalButton(
                                            onClick = { onTakeGateAction(req.action) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = KanbanUiDefaults.MIN_TOUCH_TARGET_DP.dp)
                                                .testTag("kanban_card_gate_action_${story.code}_${req.id}")
                                        ) {
                                            Text(req.actionLabel)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onClick,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = KanbanUiDefaults.MIN_TOUCH_TARGET_DP.dp)
                    ) {
                        Text("Edit Acceptance Criteria & Workflow Sheet")
                    }
                }
            }

            // Card Footer Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (story.column.previous() != null) {
                        FilledTonalIconButton(
                            onClick = onMoveLeft,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .size(KanbanUiDefaults.MIN_TOUCH_TARGET_DP.dp)
                                .testTag("move_left_${story.code}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Move story to previous column",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.FactCheck,
                        contentDescription = null,
                        tint = if (missingMinAc) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${presentation.acceptanceCriteria.size} AC",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (missingMinAc) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }

                when {
                    isDone -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.baQuestColors.successContainer
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.baQuestColors.success,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Done",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.baQuestColors.onSuccessContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    isNextStageLocked -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .heightIn(min = KanbanUiDefaults.MIN_TOUCH_TARGET_DP.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onMoveRight)
                                .testTag("move_right_${story.code}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = stringResource(R.string.kanban_stage_locked_desc),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Review",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    else -> {
                        Button(
                            onClick = onMoveRight,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = KanbanUiDefaults.MIN_TOUCH_TARGET_DP.dp)
                                .testTag("move_right_${story.code}")
                        ) {
                            Text(
                                text = "Advance",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Move story to next column",
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SprintHealthFooterBar(
    inProgressCount: Int,
    unlockedStages: Int,
    totalStages: Int,
    onClick: () -> Unit
) {
    val allUnlocked = unlockedStages == totalStages
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (allUnlocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                        )
                )
                Text(
                    text = if (allUnlocked) {
                        "Sprint Health: All BA Stage Gates Ready"
                    } else {
                        "Sprint Health: $unlockedStages/$totalStages BA Gates Unlocked"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "WIP: $inProgressCount/3",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun EmptyKanbanColumnCard(column: KanbanColumn) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Inbox,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = "No stories in ${column.label}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = when (column) {
                    KanbanColumn.BACKLOG -> "Tap + Add Story to capture a new user story."
                    KanbanColumn.IN_PROGRESS -> "Advance refined Backlog stories once Stage 1 BA gates pass."
                    KanbanColumn.QA_REVIEW -> "Advance stories from In Progress after engineering alignment."
                    KanbanColumn.DONE -> "Complete QA verification to move stories to Done."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StoryDetailBottomSheet(
    project: BAProject,
    story: UserStory,
    onAttemptMoveToColumn: (KanbanColumn) -> Unit,
    onAddAcceptanceCriterion: (String) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    var newCriterionDraft by remember(story.id) { mutableStateOf("") }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = story.code,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    PriorityBadge(priority = story.priority)
                    Text(
                        text = "${story.storyPoints} Story Points",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(imageVector = Icons.Rounded.Close, contentDescription = "Close story details")
                }
            }

            Text(
                text = story.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = story.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "STEP-BY-STEP WORKFLOW STAGE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Stories advance sequentially (Backlog → In Progress → QA / Review → Done) once BA gates are met.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(KanbanColumn.entries) { column ->
                    val isCurrent = story.column == column
                    val check = BAGovernanceValidator.validateTransition(project, story, column)
                    val isLocked = !isCurrent && !check.isAllowed

                    FilterChip(
                        selected = isCurrent,
                        onClick = { onAttemptMoveToColumn(column) },
                        leadingIcon = if (isLocked) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = stringResource(R.string.kanban_stage_locked_desc),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        } else null,
                        label = { Text(column.label) },
                        modifier = Modifier.testTag("sheet_move_${column.name.lowercase()}")
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ACCEPTANCE CRITERIA (${story.acceptanceCriteria.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (story.acceptanceCriteria.size < BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA) {
                    Text(
                        text = "Min ${BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA} required for In Progress",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (story.acceptanceCriteria.isEmpty()) {
                Text(
                    text = "No acceptance criteria defined yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                story.acceptanceCriteria.forEach { criteria ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircleOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = criteria,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newCriterionDraft,
                    onValueChange = { newCriterionDraft = it },
                    placeholder = { Text("Add Given/When/Then criterion...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_add_ac_input")
                )
                FilledTonalIconButton(
                    onClick = {
                        if (newCriterionDraft.isNotBlank()) {
                            onAddAcceptanceCriterion(newCriterionDraft)
                            newCriterionDraft = ""
                        }
                    },
                    enabled = newCriterionDraft.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("sheet_add_ac_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.action_add_acceptance_criterion)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedButton(
                onClick = onDelete,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("delete_story_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Delete User Story", color = MaterialTheme.colorScheme.error)
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun AddUserStoryDialog(
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        acceptanceCriteria: List<String>,
        priority: StoryPriority,
        storyPoints: Int
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(StoryPriority.MEDIUM) }
    var storyPoints by remember { mutableIntStateOf(3) }
    var acDraft by remember { mutableStateOf("") }
    val criteriaList = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = "New User Story",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.kanban_backlog_intake_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Story Title *") },
                    placeholder = { Text("e.g., One-click Apple Pay checkout") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_title_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("User Story Format") },
                    placeholder = { Text("As a [role], I want [goal], so that [benefit].") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_description_input")
                )

                Text(
                    text = "PRIORITY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StoryPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label) }
                        )
                    }
                }

                Text(
                    text = "STORY POINTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(1, 2, 3, 5, 8)) { pts ->
                        FilterChip(
                            selected = storyPoints == pts,
                            onClick = { storyPoints = pts },
                            label = { Text("$pts") }
                        )
                    }
                }

                Text(
                    text = "ACCEPTANCE CRITERIA (MIN ${BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA} FOR IN PROGRESS)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = acDraft,
                        onValueChange = { acDraft = it },
                        placeholder = { Text("Given..., When..., Then...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("story_ac_input")
                    )
                    FilledTonalIconButton(
                        onClick = {
                            if (acDraft.isNotBlank()) {
                                criteriaList.add(acDraft.trim())
                                acDraft = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("add_ac_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add acceptance criterion")
                    }
                }

                criteriaList.forEachIndexed { idx, criterion ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "• $criterion",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { criteriaList.removeAt(idx) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove criterion",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalCriteria = criteriaList.toMutableList().apply {
                        if (acDraft.isNotBlank()) add(acDraft.trim())
                    }
                    onSave(title, description, finalCriteria, priority, storyPoints)
                },
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("save_story_button")
            ) {
                Text("Add to Backlog")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
