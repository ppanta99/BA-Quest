package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.QuestionAnswer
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.BAAnalysisEngine
import com.example.data.model.BAProject
import com.example.data.model.ConfusionTipOption
import com.example.data.model.MoSCoWPriority
import com.example.data.model.RequirementCheckItem
import com.example.data.model.RequirementHistoryEntry
import com.example.data.model.RequirementReviewStatus
import com.example.data.model.StakeholderPersona
import com.example.data.model.StoryPriority
import com.example.data.model.UserStory
import com.example.ui.theme.BadgeAmber
import com.example.ui.theme.BadgeCobalt
import com.example.ui.theme.BadgeEmerald
import com.example.ui.theme.BadgeViolet
import com.example.ui.theme.baQuestColors

internal object RequirementsUiDefaults {
    const val DETAILS_EXPANDED_BY_DEFAULT = false
    const val ACTION_MIN_TOUCH_TARGET_DP = 48
    const val SUMMARY_MAX_CHARS = 120
}

internal enum class RequirementPriorityLevel(val sortOrder: Int) {
    HIGH(0),
    MEDIUM(1),
    LOW(2)
}

internal data class RequirementDisplaySummary(
    val conciseSummary: String,
    val statusLabel: String,
    val priorityLabel: String,
    val priorityLevel: RequirementPriorityLevel,
    val sourceOwnerLabel: String,
    val acceptanceCriteria: List<String>,
    val keyMetrics: List<String>,
    val storyPoints: Int?,
    val storyColumnLabel: String?,
    val historyEntries: List<RequirementHistoryEntry>,
    val hasExpandableDetails: Boolean
)

internal object RequirementPresentationFormatter {
    fun conciseSummary(
        rawText: String,
        maxChars: Int = RequirementsUiDefaults.SUMMARY_MAX_CHARS
    ): String {
        val normalized = rawText
            .replace("\r\n", " ")
            .replace('\n', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
        if (normalized.length <= maxChars) return normalized
        val candidate = normalized.take((maxChars - 1).coerceAtLeast(1))
        val lastSpace = candidate.lastIndexOf(' ')
        val clipped = if (lastSpace >= maxChars / 2) candidate.substring(0, lastSpace) else candidate
        return "${clipped.trimEnd('.', ',', ';', ':')}…"
    }

    fun summarize(
        item: RequirementCheckItem,
        project: BAProject,
        status: RequirementReviewStatus
    ): RequirementDisplaySummary {
        val matchedStory: UserStory? = if (item.id.startsWith("story_")) {
            val code = item.id.removePrefix("story_")
            project.userStories.firstOrNull { it.code == code }
        } else {
            null
        }

        val moscow = matchedStory?.let { project.analysisWorkspace.storyMoscowRatings[it.code] }
        val (priorityLabel, priorityLevel) = when {
            item.id == "goal" -> "Core Objective" to RequirementPriorityLevel.HIGH
            item.id.startsWith("constraint_") -> "Mandatory" to RequirementPriorityLevel.HIGH
            moscow != null -> {
                val level = when (moscow) {
                    MoSCoWPriority.MUST_HAVE -> RequirementPriorityLevel.HIGH
                    MoSCoWPriority.SHOULD_HAVE -> RequirementPriorityLevel.MEDIUM
                    MoSCoWPriority.COULD_HAVE, MoSCoWPriority.WONT_HAVE -> RequirementPriorityLevel.LOW
                }
                moscow.label to level
            }
            matchedStory != null -> {
                val level = when (matchedStory.priority) {
                    StoryPriority.HIGH -> RequirementPriorityLevel.HIGH
                    StoryPriority.MEDIUM -> RequirementPriorityLevel.MEDIUM
                    StoryPriority.LOW -> RequirementPriorityLevel.LOW
                }
                "${matchedStory.priority.label} Priority" to level
            }
            else -> "Standard" to RequirementPriorityLevel.MEDIUM
        }

        val summary = conciseSummary(item.detail)
        val history = project.analysisWorkspace.requirementHistory
            .filter { it.requirementId == item.id }
            .sortedByDescending { it.timestampMillis }
        val metrics = if (item.id == "goal") project.keyMetrics else emptyList()
        val criteria = matchedStory?.acceptanceCriteria.orEmpty()

        return RequirementDisplaySummary(
            conciseSummary = summary,
            statusLabel = status.label,
            priorityLabel = priorityLabel,
            priorityLevel = priorityLevel,
            sourceOwnerLabel = "${item.recommendedPersona.personName} (${item.recommendedPersona.shortName})",
            acceptanceCriteria = criteria,
            keyMetrics = metrics,
            storyPoints = matchedStory?.storyPoints,
            storyColumnLabel = matchedStory?.column?.label,
            historyEntries = history,
            hasExpandableDetails = true
        )
    }
}

/**
 * Step-1 Kickoff Card displayed on ProjectsScreen for the active project so the user BA
 * immediately reviews & confirms initial requirements, works on BA analysis, and has a
 * 1-tap path to BA options/tips whenever confused.
 */
@Composable
fun RequirementsKickoffCard(
    project: BAProject,
    onOpenWorkbench: (initialTab: Int) -> Unit,
    onOpenConfusionHelper: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember(
        project.id,
        project.analysisWorkspace,
        project.userStories,
        project.constraints,
        project.chatsByPersona,
        project.roundtableMessages
    ) {
        BAAnalysisEngine.evaluateProgress(project)
    }
    val animatedReqProgress by animateFloatAsState(
        targetValue = progress.requirementProgressFraction,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "req_confirm_progress"
    )
    val isConfirmed = progress.isAlreadyConfirmed

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("requirements_kickoff_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(
            width = if (isConfirmed) 1.dp else 1.25.dp,
            color = if (isConfirmed) BadgeEmerald.copy(alpha = 0.55f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (isConfirmed) BadgeEmerald.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isConfirmed) Icons.Rounded.AssignmentTurnedIn else Icons.Rounded.FactCheck,
                            contentDescription = null,
                            tint = if (isConfirmed) BadgeEmerald else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isConfirmed) {
                                stringResource(R.string.req_kickoff_confirmed_overline)
                            } else {
                                stringResource(R.string.req_kickoff_step1_overline)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isConfirmed) BadgeEmerald else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isConfirmed) {
                                stringResource(R.string.req_kickoff_confirmed_title)
                            } else {
                                stringResource(R.string.req_kickoff_pending_title)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isConfirmed) BadgeEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = "${progress.confirmedCount}/${progress.totalRequirements}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isConfirmed) BadgeEmerald else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = if (isConfirmed) {
                    "Baseline approved after stakeholder discovery · ${progress.ratedStoriesCount}/${progress.totalStories} stories prioritized with MoSCoW. Reopen anytime to refine your BA notes."
                } else if (!progress.hasStakeholderDiscovery) {
                    "Review each requirement, flag unclear items, and interview at least 1 stakeholder before approving the requirements baseline (+${BAAnalysisEngine.BASELINE_CONFIRMATION_XP} XP)."
                } else {
                    "Stakeholder discovery active (${progress.stakeholderDiscoveryCount}/4 consulted). Validate requirements and complete your BA analysis to approve the baseline (+${BAAnalysisEngine.BASELINE_CONFIRMATION_XP} XP)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LinearProgressIndicator(
                progress = { animatedReqProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (isConfirmed) BadgeEmerald else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                strokeCap = StrokeCap.Round
            )

            // Compact Status Chips (Requirements | MoSCoW | Analysis Notes)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KickoffStatusPill(
                    label = if (progress.clarificationCount > 0) {
                        "${progress.clarificationCount} Flagged"
                    } else {
                        "${progress.confirmedCount}/${progress.totalRequirements} Reqs"
                    },
                    isDone = progress.confirmedCount == progress.totalRequirements && progress.totalRequirements > 0,
                    isWarning = progress.clarificationCount > 0,
                    modifier = Modifier.weight(1f)
                )
                KickoffStatusPill(
                    label = "${progress.ratedStoriesCount}/${progress.totalStories} MoSCoW",
                    isDone = progress.totalStories > 0 && progress.ratedStoriesCount >= progress.totalStories,
                    isWarning = false,
                    modifier = Modifier.weight(1f)
                )
                KickoffStatusPill(
                    label = if (progress.hasProblemAnalysis || progress.hasRiskAnalysis) "Notes Saved" else "Add Notes",
                    isDone = progress.hasProblemAnalysis || progress.hasRiskAnalysis,
                    isWarning = false,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onOpenWorkbench(0) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isConfirmed) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.primary,
                        contentColor = if (isConfirmed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_requirements_workbench_button")
                ) {
                    Icon(
                        imageVector = if (isConfirmed) Icons.Rounded.Analytics else Icons.Rounded.FactCheck,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isConfirmed) {
                            stringResource(R.string.action_review_analysis)
                        } else {
                            stringResource(R.string.action_confirm_and_analyze)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onOpenConfusionHelper,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("kickoff_confused_tips_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = stringResource(R.string.action_open_ba_tips),
                        tint = BadgeAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_confused_tips_short),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun KickoffStatusPill(
    label: String,
    isDone: Boolean,
    isWarning: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = when {
        isWarning -> BadgeAmber.copy(alpha = 0.14f)
        isDone -> BadgeEmerald.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val fg = when {
        isWarning -> BadgeAmber
        isDone -> BadgeEmerald
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

/**
 * Full-height tabbed BA Requirements Confirmation & Analysis Workbench dialog.
 * Tab 0: Confirm Requirements (Confirm / Flag Question + Ask Stakeholder)
 * Tab 1: BA Analysis Work (MoSCoW story prioritization + Root Cause & Risk notes with starter tips)
 * Tab 2: Confused? BA Options & Frameworks
 */
@Composable
fun RequirementsAnalysisWorkbenchDialog(
    project: BAProject,
    initialTab: Int,
    onDismiss: () -> Unit,
    onSetRequirementStatus: (requirementId: String, status: RequirementReviewStatus) -> Unit,
    onConfirmAllPending: () -> Unit,
    onSetStoryMoSCoW: (storyCode: String, priority: MoSCoWPriority) -> Unit,
    onSaveAnalysisNotes: (problemStatement: String, riskAndAssumption: String) -> Unit,
    onConfirmBaseline: () -> Unit,
    onAskStakeholder: (persona: StakeholderPersona, question: String) -> Unit,
    onExecuteConfusionTip: (ConfusionTipOption) -> Unit
) {
    var selectedTab by remember(project.id, initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val items = remember(project.id, project.businessGoal, project.constraints, project.userStories) {
        BAAnalysisEngine.buildRequirementItems(project)
    }
    val progress = remember(
        project.id,
        project.analysisWorkspace,
        project.userStories,
        project.constraints,
        project.chatsByPersona,
        project.roundtableMessages
    ) {
        BAAnalysisEngine.evaluateProgress(project)
    }

    var problemDraft by remember(project.id) { mutableStateOf(project.analysisWorkspace.problemStatementNote) }
    var riskDraft by remember(project.id) { mutableStateOf(project.analysisWorkspace.riskAndAssumptionNote) }

    LaunchedEffect(project.analysisWorkspace.problemStatementNote, project.analysisWorkspace.riskAndAssumptionNote) {
        if (problemDraft.isBlank() && project.analysisWorkspace.problemStatementNote.isNotBlank()) {
            problemDraft = project.analysisWorkspace.problemStatementNote
        }
        if (riskDraft.isBlank() && project.analysisWorkspace.riskAndAssumptionNote.isNotBlank()) {
            riskDraft = project.analysisWorkspace.riskAndAssumptionNote
        }
    }

    val starterProblemAngles = remember(project.id) { BAAnalysisEngine.starterProblemAngles(project) }
    val starterRiskAngles = remember(project.id) { BAAnalysisEngine.starterRiskAngles(project) }
    val recommendedTip = remember(project) { BAAnalysisEngine.buildRecommendedNextStep(project) }
    val confusionOptions = remember(project) { BAAnalysisEngine.buildConfusionOptions(project) }
    val frameworkTips = remember(project) { BAAnalysisEngine.buildFrameworkTips(project) }

    Dialog(
        onDismissRequest = {
            onSaveAnalysisNotes(problemDraft, riskDraft)
            onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f))
                .padding(horizontal = 12.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .fillMaxHeight(0.94f)
                    .testTag("requirements_analysis_workbench_dialog")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${project.difficultyLabel.uppercase()} · ${project.domain.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = project.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                onSaveAnalysisNotes(problemDraft, riskDraft)
                                onDismiss()
                            },
                            modifier = Modifier.testTag("close_analysis_workbench_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close_workbench)
                            )
                        }
                    }

                    // 3-Tab Segmented Switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val tabs = listOf(
                            Triple(0, "1. Confirm (${progress.confirmedCount}/${progress.totalRequirements})", "workbench_tab_confirm"),
                            Triple(1, "2. Analysis", "workbench_tab_analysis"),
                            Triple(2, "Confused? Tips", "workbench_tab_tips")
                        )
                        tabs.forEach { (idx, label, tag) ->
                            val active = selectedTab == idx
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = RequirementsUiDefaults.ACTION_MIN_TOUCH_TARGET_DP.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onSaveAnalysisNotes(problemDraft, riskDraft)
                                        selectedTab = idx
                                    }
                                    .testTag(tag)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )

                    // Scrollable Tab Content
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (selectedTab) {
                            0 -> {
                                item(key = "confirm_intro") {
                                    val colors = MaterialTheme.baQuestColors
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.HelpOutline,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Review requirements & validate with stakeholders",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = "Scan concise summaries, expand any item for full criteria, or flag questions to ask a stakeholder.",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                KickoffStatusPill(
                                                    label = "${progress.confirmedCount}/${progress.totalRequirements} Cleared",
                                                    isDone = progress.confirmedCount == progress.totalRequirements && progress.totalRequirements > 0,
                                                    isWarning = false,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                KickoffStatusPill(
                                                    label = "${progress.clarificationCount} Flagged",
                                                    isDone = false,
                                                    isWarning = progress.clarificationCount > 0,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                KickoffStatusPill(
                                                    label = if (progress.hasStakeholderDiscovery) {
                                                        "Discovery ${progress.stakeholderDiscoveryCount}/4"
                                                    } else {
                                                        "Discovery Needed"
                                                    },
                                                    isDone = progress.hasStakeholderDiscovery,
                                                    isWarning = !progress.hasStakeholderDiscovery,
                                                    modifier = Modifier.weight(1.2f)
                                                )
                                            }
                                            if (!progress.hasStakeholderDiscovery && !progress.isAlreadyConfirmed) {
                                                Text(
                                                    text = "Baseline gate: interview at least 1 stakeholder before formal approval.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.warning
                                                )
                                            }
                                        }
                                    }
                                }

                                if (progress.pendingCount > 0) {
                                    item(key = "confirm_all_row") {
                                        val colors = MaterialTheme.baQuestColors
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "PROJECT REQUIREMENTS (${items.size})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = colors.successContainer,
                                                modifier = Modifier
                                                    .heightIn(min = RequirementsUiDefaults.ACTION_MIN_TOUCH_TARGET_DP.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable(onClick = onConfirmAllPending)
                                                    .testTag("confirm_all_pending_button")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DoneAll,
                                                        contentDescription = null,
                                                        tint = colors.onSuccessContainer,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = if (progress.hasStakeholderDiscovery) "Validate All Clear" else "Mark All Reviewed",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = colors.onSuccessContainer,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                items(items, key = { it.id }) { item ->
                                    val status = project.analysisWorkspace.requirementStatuses[item.id]
                                        ?: RequirementReviewStatus.PENDING
                                    val displaySummary = remember(
                                        item.id,
                                        status,
                                        project.analysisWorkspace.storyMoscowRatings,
                                        project.analysisWorkspace.requirementHistory,
                                        project.userStories,
                                        project.keyMetrics
                                    ) {
                                        RequirementPresentationFormatter.summarize(
                                            item = item,
                                            project = project,
                                            status = status
                                        )
                                    }
                                    RequirementCheckRowCard(
                                        item = item,
                                        status = status,
                                        display = displaySummary,
                                        onConfirm = {
                                            onSetRequirementStatus(item.id, RequirementReviewStatus.CONFIRMED)
                                        },
                                        onFlagClarification = {
                                            onSetRequirementStatus(item.id, RequirementReviewStatus.NEEDS_CLARIFICATION)
                                        },
                                        onAskStakeholder = {
                                            onSaveAnalysisNotes(problemDraft, riskDraft)
                                            onAskStakeholder(item.recommendedPersona, item.clarificationQuestion)
                                        }
                                    )
                                }

                                item(key = "next_to_analysis_btn") {
                                    OutlinedButton(
                                        onClick = { selectedTab = 1 },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("go_to_analysis_tab_button")
                                    ) {
                                        Text("Next: Work on BA Analysis (MoSCoW & Notes)")
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            1 -> {
                                item(key = "moscow_header") {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "A. MOSCOW SCOPE PRIORITIZATION",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Decide which user stories are Must-Have for launch vs. Should / Could / Won't Have now.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                items(project.userStories, key = { "moscow_${it.id}" }) { story ->
                                    val currentRating = project.analysisWorkspace.storyMoscowRatings[story.code]
                                    var storyDetailsExpanded by rememberSaveable("moscow_expand_${story.id}") {
                                        mutableStateOf(RequirementsUiDefaults.DETAILS_EXPANDED_BY_DEFAULT)
                                    }
                                    val storySummary = remember(story.id, story.description) {
                                        RequirementPresentationFormatter.conciseSummary(story.description)
                                    }
                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${story.code} · ${story.title}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = MaterialTheme.colorScheme.secondaryContainer
                                                ) {
                                                    Text(
                                                        text = "${story.priority.label} · ${story.storyPoints} pts",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            if (!storyDetailsExpanded) {
                                                Text(
                                                    text = storySummary,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = RequirementsUiDefaults.ACTION_MIN_TOUCH_TARGET_DP.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { storyDetailsExpanded = !storyDetailsExpanded }
                                                    .padding(horizontal = 4.dp)
                                                    .testTag("moscow_expand_${story.code}"),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (storyDetailsExpanded) {
                                                        "Hide story details"
                                                    } else {
                                                        "Full details & acceptance criteria (${story.acceptanceCriteria.size})"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Icon(
                                                    imageVector = if (storyDetailsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                    contentDescription = if (storyDetailsExpanded) "Hide story details" else "Show story details",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            AnimatedVisibility(visible = storyDetailsExpanded) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                                ) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = story.description,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Text(
                                                            text = "Stage: ${story.column.label}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        if (story.acceptanceCriteria.isNotEmpty()) {
                                                            Text(
                                                                text = "Acceptance Criteria",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.primary,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            story.acceptanceCriteria.forEachIndexed { idx, criterion ->
                                                                Text(
                                                                    text = "${idx + 1}. $criterion",
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                MoSCoWPriority.entries.forEach { priority ->
                                                    val selected = currentRating == priority
                                                    val chipAccent = when (priority) {
                                                        MoSCoWPriority.MUST_HAVE -> BadgeEmerald
                                                        MoSCoWPriority.SHOULD_HAVE -> BadgeCobalt
                                                        MoSCoWPriority.COULD_HAVE -> BadgeViolet
                                                        MoSCoWPriority.WONT_HAVE -> BadgeAmber
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = if (selected) chipAccent else MaterialTheme.colorScheme.surfaceContainerLowest,
                                                        border = BorderStroke(
                                                            width = if (selected) 0.dp else 0.5.dp,
                                                            color = MaterialTheme.colorScheme.outlineVariant
                                                        ),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = RequirementsUiDefaults.ACTION_MIN_TOUCH_TARGET_DP.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable { onSetStoryMoSCoW(story.code, priority) }
                                                            .testTag("moscow_${story.code}_${priority.shortCode.lowercase()}")
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text(
                                                                text = priority.shortCode,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            if (currentRating != null) {
                                                Text(
                                                    text = "${currentRating.label}: ${currentRating.guidance}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }

                                item(key = "problem_analysis_box") {
                                    AnalysisNoteEditorSection(
                                        sectionTitle = "B. ROOT CAUSE & PROBLEM ANALYSIS",
                                        helperPrompt = "In your own words, what is the real business problem we are solving and why does it matter?",
                                        placeholder = "Example: Customers wait in long lines because orders happen manually at the counter...",
                                        value = problemDraft,
                                        starterAngles = starterProblemAngles,
                                        testTag = "problem_analysis_input",
                                        onValueChange = {
                                            problemDraft = it
                                            onSaveAnalysisNotes(problemDraft, riskDraft)
                                        }
                                    )
                                }

                                item(key = "risk_analysis_box") {
                                    AnalysisNoteEditorSection(
                                        sectionTitle = "C. RISKS, ASSUMPTIONS & DEPENDENCIES",
                                        helperPrompt = "Capture any assumption, technical constraint risk, or open question stakeholders must verify.",
                                        placeholder = "Example: Risk — offline connectivity could lose updates if not cached...",
                                        value = riskDraft,
                                        starterAngles = starterRiskAngles,
                                        testTag = "risk_analysis_input",
                                        onValueChange = {
                                            riskDraft = it
                                            onSaveAnalysisNotes(problemDraft, riskDraft)
                                        }
                                    )
                                }
                            }

                            2 -> {
                                item(key = "workbench_tips_section") {
                                    ConfusionHelperContent(
                                        recommendedTip = recommendedTip,
                                        options = confusionOptions,
                                        frameworks = frameworkTips,
                                        onExecuteTip = { tip ->
                                            onSaveAnalysisNotes(problemDraft, riskDraft)
                                            onExecuteConfusionTip(tip)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    // Sticky Footer: Live Confirmation Readiness + Sign-Off Button
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!progress.isAlreadyConfirmed && progress.missingSteps.isNotEmpty()) {
                            Text(
                                text = "To confirm baseline: ${progress.missingSteps.first()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                onSaveAnalysisNotes(problemDraft, riskDraft)
                                onConfirmBaseline()
                            },
                            enabled = progress.isReadyToConfirmBaseline && !progress.isAlreadyConfirmed,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.baQuestColors.success,
                                contentColor = MaterialTheme.baQuestColors.onSuccess
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("confirm_requirements_baseline_button")
                        ) {
                            Icon(
                                imageVector = if (progress.isAlreadyConfirmed) Icons.Rounded.CheckCircle else Icons.Rounded.AssignmentTurnedIn,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (progress.isAlreadyConfirmed) {
                                    stringResource(R.string.action_baseline_already_confirmed)
                                } else {
                                    "Confirm Requirements Baseline (+${BAAnalysisEngine.BASELINE_CONFIRMATION_XP} XP)"
                                },
                                style = MaterialTheme.typography.labelLarge,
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
private fun RequirementCheckRowCard(
    item: RequirementCheckItem,
    status: RequirementReviewStatus,
    display: RequirementDisplaySummary,
    onConfirm: () -> Unit,
    onFlagClarification: () -> Unit,
    onAskStakeholder: () -> Unit
) {
    var expanded by rememberSaveable(item.id) {
        mutableStateOf(RequirementsUiDefaults.DETAILS_EXPANDED_BY_DEFAULT)
    }
    val colors = MaterialTheme.baQuestColors
    val isPositiveCleared = status.isClearedForBaseline
    val isFlagged = status.needsClarification
    val borderColor = when {
        status.isStakeholderValidated -> colors.success.copy(alpha = 0.65f)
        isPositiveCleared -> colors.info.copy(alpha = 0.55f)
        isFlagged -> colors.warning.copy(alpha = 0.75f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    val (statusContainerColor, statusContentColor) = when {
        status.isStakeholderValidated -> colors.successContainer to colors.onSuccessContainer
        isPositiveCleared -> colors.infoContainer to colors.onInfoContainer
        isFlagged -> colors.warningContainer to colors.onWarningContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val (priorityContainerColor, priorityContentColor) = when (display.priorityLevel) {
        RequirementPriorityLevel.HIGH -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        RequirementPriorityLevel.MEDIUM -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        RequirementPriorityLevel.LOW -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(if (!isPositiveCleared && !isFlagged) 0.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Metadata Strip: Category + Priority on the left, Clear Status Pill on the right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = item.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = priorityContainerColor,
                        modifier = Modifier.testTag("req_priority_${item.id}")
                    ) {
                        Text(
                            text = display.priorityLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = priorityContentColor,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusContainerColor,
                    modifier = Modifier.testTag("req_status_${item.id}")
                ) {
                    Text(
                        text = display.statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusContentColor,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Concise Summary shown while collapsed; full detail reveals smoothly inside expandable card
            if (!expanded) {
                Text(
                    text = display.conciseSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("req_summary_${item.id}")
                )
            }

            // Expandable Full Details Toggle (accessible 48dp touch target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = RequirementsUiDefaults.ACTION_MIN_TOUCH_TARGET_DP.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 4.dp)
                    .testTag("req_expand_${item.id}"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val detailHint = buildString {
                    append(if (expanded) "Hide full details" else "View full details")
                    when {
                        display.acceptanceCriteria.isNotEmpty() -> append(" · ${display.acceptanceCriteria.size} AC")
                        display.keyMetrics.isNotEmpty() -> append(" · ${display.keyMetrics.size} KPIs")
                    }
                    if (display.historyEntries.isNotEmpty()) {
                        append(" · ${display.historyEntries.size} updates")
                    }
                }
                Text(
                    text = detailHint,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse requirement details" else "Expand requirement details",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("req_details_panel_${item.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "FULL SPECIFICATION",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = item.detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (display.storyPoints != null || display.storyColumnLabel != null) {
                            Text(
                                text = listOfNotNull(
                                    display.storyPoints?.let { "Estimate: $it pts" },
                                    display.storyColumnLabel?.let { "Stage: $it" }
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (display.acceptanceCriteria.isNotEmpty()) {
                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "ACCEPTANCE CRITERIA",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            display.acceptanceCriteria.forEachIndexed { idx, criterion ->
                                Text(
                                    text = "${idx + 1}. $criterion",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (display.keyMetrics.isNotEmpty()) {
                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "SUCCESS METRICS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            display.keyMetrics.forEach { metric ->
                                Text(
                                    text = "• $metric",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Stakeholder Owner: ${display.sourceOwnerLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Discovery Check: \"${item.clarificationQuestion}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (display.historyEntries.isNotEmpty()) {
                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "RECENT STATUS HISTORY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            display.historyEntries.take(3).forEach { entry ->
                                Text(
                                    text = "v${entry.version}: ${entry.previousStatus} → ${entry.newStatus} (${entry.actor})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isPositiveCleared) {
                        if (status.isStakeholderValidated) colors.success else colors.info
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = BorderStroke(
                        width = if (isPositiveCleared) 0.dp else 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = RequirementsUiDefaults.ACTION_MIN_TOUCH_TARGET_DP.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onConfirm)
                        .testTag("req_confirm_${item.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (isPositiveCleared) {
                                if (status.isStakeholderValidated) colors.onSuccess else colors.onInfo
                            } else {
                                colors.success
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when (status) {
                                RequirementReviewStatus.APPROVED -> "Approved"
                                RequirementReviewStatus.VALIDATED -> "Validated"
                                RequirementReviewStatus.CONFIRMED -> "Reviewed"
                                else -> "Mark Reviewed"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isPositiveCleared) {
                                if (status.isStakeholderValidated) colors.onSuccess else colors.onInfo
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isFlagged) {
                        colors.warning
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = BorderStroke(
                        width = if (isFlagged) 0.dp else 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = RequirementsUiDefaults.ACTION_MIN_TOUCH_TARGET_DP.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onFlagClarification)
                        .testTag("req_flag_${item.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = null,
                            tint = if (isFlagged) colors.onWarning else colors.warning,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Confused / Ask",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isFlagged) colors.onWarning else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            AnimatedVisibility(visible = isFlagged) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.warningContainer,
                    border = BorderStroke(0.5.dp, colors.warning.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = RequirementsUiDefaults.ACTION_MIN_TOUCH_TARGET_DP.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onAskStakeholder)
                        .testTag("req_ask_stakeholder_${item.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QuestionAnswer,
                            contentDescription = null,
                            tint = colors.onWarningContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ask ${item.recommendedPersona.personName} (${item.recommendedPersona.shortName})",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onWarningContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Opens chat with a ready-to-send BA clarification question",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onWarningContainer.copy(alpha = 0.85f)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = colors.onWarningContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalysisNoteEditorSection(
    sectionTitle: String,
    helperPrompt: String,
    placeholder: String,
    value: String,
    starterAngles: List<String>,
    testTag: String,
    onValueChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = sectionTitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = helperPrompt,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodySmall
                )
            },
            minLines = 3,
            maxLines = 5,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
        // Quick starter suggestion pills if the user BA feels stuck writing from scratch
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = "Not sure how to start? Tap a BA starter note to prefill & edit:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            starterAngles.forEachIndexed { idx, angle ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onValueChange(angle) }
                        .testTag("${testTag}_starter_$idx")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = BadgeAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = angle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
