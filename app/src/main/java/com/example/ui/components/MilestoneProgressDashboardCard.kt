package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BAGovernanceValidator
import com.example.data.model.BAProject
import com.example.data.model.KanbanColumn
import com.example.data.model.MessageSender
import com.example.data.model.ProjectProgressEngine
import com.example.data.model.StakeholderPersona
import kotlin.math.roundToInt

enum class ProjectMilestonePhase(val label: String, val subtitle: String) {
    REQUIREMENTS("Requirements", "Elicitation & Scope"),
    DESIGN("Design", "Architecture & Delivery"),
    TESTING("Testing", "QA & Release Sign-Off")
}

enum class MilestoneActionTarget {
    ANALYSIS_WORKBENCH,
    STAKEHOLDER_CHAT,
    MEETING_LOG,
    KANBAN_BOARD
}

data class MilestoneCheckpoint(
    val id: String,
    val title: String,
    val detail: String,
    val isCompleted: Boolean,
    val actionTarget: MilestoneActionTarget,
    val actionLabel: String
)

data class ProjectMilestoneStatus(
    val phase: ProjectMilestonePhase,
    val checkpoints: List<MilestoneCheckpoint>
) {
    val completedCount: Int
        get() = checkpoints.count { it.isCompleted }

    val totalCount: Int
        get() = checkpoints.size

    val progress: Float
        get() = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()

    val percent: Int
        get() = (progress * 100f).roundToInt()

    val isCompleted: Boolean
        get() = totalCount > 0 && completedCount == totalCount

    val isStarted: Boolean
        get() = completedCount > 0

    val nextIncompleteCheckpoint: MilestoneCheckpoint?
        get() = checkpoints.firstOrNull { !it.isCompleted }
}

data class ProjectMilestoneSnapshot(
    val milestones: List<ProjectMilestoneStatus>,
    val overallProgress: Float,
    val overallPercent: Int,
    val completedMilestonesCount: Int,
    val completedCheckpointsCount: Int,
    val totalCheckpointsCount: Int,
    val achievementLabel: String,
    val activeRecommendedPhase: ProjectMilestonePhase
)

/**
 * Evaluates live Requirements, Design, and Testing milestone completion for the active BA training project.
 */
fun calculateProjectMilestones(project: BAProject): ProjectMilestoneSnapshot {
    val stories = project.userStories
    val hasDiscovery = ProjectProgressEngine.hasInterviewedPersona(project, StakeholderPersona.BUSINESS_STAKEHOLDER) ||
        ProjectProgressEngine.hasInterviewedPersona(project, StakeholderPersona.PRODUCT_OWNER)
    val hasTestableAc = stories.isNotEmpty() &&
        stories.all { it.acceptanceCriteria.size >= BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA }
    val hasPinnedDecision = ProjectProgressEngine.countPinnedDecisions(project) > 0
    val hasBaselineApproved = project.analysisWorkspace.isRequirementsConfirmed && hasDiscovery

    val hasDevReview = ProjectProgressEngine.hasInterviewedPersona(project, StakeholderPersona.SOFTWARE_DEVELOPER)
    val hasActiveDelivery = stories.any { it.column != KanbanColumn.BACKLOG }
    val hasBuildHandedToQa = stories.any {
        it.column == KanbanColumn.QA_REVIEW || it.column == KanbanColumn.DONE
    }

    val hasQaReview = ProjectProgressEngine.hasInterviewedPersona(project, StakeholderPersona.QA_TESTER)
    val hasQaProgress = stories.any {
        it.column == KanbanColumn.QA_REVIEW || it.column == KanbanColumn.DONE
    }
    val allStoriesDone = stories.isNotEmpty() && stories.all { it.column == KanbanColumn.DONE }

    val requirements = ProjectMilestoneStatus(
        phase = ProjectMilestonePhase.REQUIREMENTS,
        checkpoints = listOf(
            MilestoneCheckpoint(
                id = "req_discovery",
                title = "Stakeholder Discovery",
                detail = "Interview Elena (Business) or Marcus (PO) to validate KPIs, scope, and constraints.",
                isCompleted = hasDiscovery,
                actionTarget = MilestoneActionTarget.STAKEHOLDER_CHAT,
                actionLabel = "Interview Stakeholders"
            ),
            MilestoneCheckpoint(
                id = "req_decision",
                title = "Baseline Decision Logged",
                detail = "Pin at least one stakeholder decision in the Meeting Log.",
                isCompleted = hasPinnedDecision,
                actionTarget = MilestoneActionTarget.MEETING_LOG,
                actionLabel = "Pin Key Decision"
            ),
            MilestoneCheckpoint(
                id = "req_ac",
                title = "Acceptance Criteria Ready",
                detail = "Define at least ${BAGovernanceValidator.MIN_ACCEPTANCE_CRITERIA} testable criteria on every user story.",
                isCompleted = hasTestableAc,
                actionTarget = MilestoneActionTarget.KANBAN_BOARD,
                actionLabel = "Refine Story Criteria"
            ),
            MilestoneCheckpoint(
                id = "req_baseline_confirmed",
                title = "Requirements Baseline Approved",
                detail = "Complete BA analysis after stakeholder discovery and approve the requirements baseline.",
                isCompleted = hasBaselineApproved,
                actionTarget = MilestoneActionTarget.ANALYSIS_WORKBENCH,
                actionLabel = "Approve Requirements Baseline"
            )
        )
    )

    val design = ProjectMilestoneStatus(
        phase = ProjectMilestonePhase.DESIGN,
        checkpoints = listOf(
            MilestoneCheckpoint(
                id = "des_dev_review",
                title = "Architecture & API Review",
                detail = "Align with Priya (Dev) on technical feasibility, NFRs, and edge cases.",
                isCompleted = hasDevReview,
                actionTarget = MilestoneActionTarget.STAKEHOLDER_CHAT,
                actionLabel = "Consult Developer"
            ),
            MilestoneCheckpoint(
                id = "des_sprint_start",
                title = "Implementation Started",
                detail = "Advance refined backlog stories into active sprint delivery.",
                isCompleted = hasActiveDelivery,
                actionTarget = MilestoneActionTarget.KANBAN_BOARD,
                actionLabel = "Advance Stories"
            ),
            MilestoneCheckpoint(
                id = "des_qa_handoff",
                title = "Ready for QA Handoff",
                detail = "Move built stories forward into QA / Review or Done.",
                isCompleted = hasBuildHandedToQa,
                actionTarget = MilestoneActionTarget.KANBAN_BOARD,
                actionLabel = "Track Delivery"
            )
        )
    )

    val testing = ProjectMilestoneStatus(
        phase = ProjectMilestonePhase.TESTING,
        checkpoints = listOf(
            MilestoneCheckpoint(
                id = "test_qa_align",
                title = "QA Test Strategy Sign-Off",
                detail = "Review boundary & negative flows with Devon (QA Tester).",
                isCompleted = hasQaReview,
                actionTarget = MilestoneActionTarget.STAKEHOLDER_CHAT,
                actionLabel = "Consult QA Tester"
            ),
            MilestoneCheckpoint(
                id = "test_verification",
                title = "Story Verification Active",
                detail = "Validate user stories in QA / Review against acceptance criteria.",
                isCompleted = hasQaProgress,
                actionTarget = MilestoneActionTarget.KANBAN_BOARD,
                actionLabel = "Review QA Column"
            ),
            MilestoneCheckpoint(
                id = "test_release_done",
                title = "Definition of Done Complete",
                detail = "Verify and release all ${stories.size} project stories to Done.",
                isCompleted = allStoriesDone,
                actionTarget = MilestoneActionTarget.KANBAN_BOARD,
                actionLabel = "Complete Sprint"
            )
        )
    )

    val milestones = listOf(requirements, design, testing)
    val completedCheckpoints = milestones.sumOf { it.completedCount }
    val totalCheckpoints = milestones.sumOf { it.totalCount }
    val overallProgress = if (totalCheckpoints == 0) 0f else completedCheckpoints.toFloat() / totalCheckpoints.toFloat()
    val completedMilestones = milestones.count { it.isCompleted }

    val achievementLabel = when {
        completedMilestones == 3 -> "BA Milestone Master"
        completedMilestones == 2 -> "Design & Build Aligned"
        completedMilestones == 1 -> "Requirements Certified"
        completedCheckpoints > 0 -> "Discovery Underway"
        else -> "Kickoff Ready"
    }

    val activePhase = milestones.firstOrNull { !it.isCompleted }?.phase ?: ProjectMilestonePhase.TESTING

    return ProjectMilestoneSnapshot(
        milestones = milestones,
        overallProgress = overallProgress,
        overallPercent = (overallProgress * 100f).roundToInt(),
        completedMilestonesCount = completedMilestones,
        completedCheckpointsCount = completedCheckpoints,
        totalCheckpointsCount = totalCheckpoints,
        achievementLabel = achievementLabel,
        activeRecommendedPhase = activePhase
    )
}

private fun milestoneIcon(phase: ProjectMilestonePhase): ImageVector = when (phase) {
    ProjectMilestonePhase.REQUIREMENTS -> Icons.Rounded.Description
    ProjectMilestonePhase.DESIGN -> Icons.Rounded.Architecture
    ProjectMilestonePhase.TESTING -> Icons.Rounded.Verified
}

@Composable
fun MilestoneProgressDashboardCard(
    project: BAProject,
    onOpenChat: () -> Unit,
    onOpenMeetingLog: () -> Unit,
    onOpenKanban: () -> Unit,
    onOpenAnalysisWorkbench: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val snapshot = remember(
        project.id,
        project.analysisWorkspace,
        project.userStories,
        project.chatsByPersona,
        project.roundtableMessages
    ) {
        calculateProjectMilestones(project)
    }

    var selectedPhase by remember(project.id, snapshot.activeRecommendedPhase) {
        mutableStateOf(snapshot.activeRecommendedPhase)
    }
    val selectedMilestone = snapshot.milestones.firstOrNull { it.phase == selectedPhase }
        ?: snapshot.milestones.first()

    val allAchieved = snapshot.completedMilestonesCount == snapshot.milestones.size

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("milestone_progress_dashboard"),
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
            // Header: Radial Completion Ring + Achievement Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AnimatedRadialProgressRing(
                    progress = snapshot.overallProgress,
                    centerValue = "${snapshot.overallPercent}%",
                    centerSubtitle = "Done",
                    size = 68.dp,
                    strokeWidth = 6.dp,
                    accentColor = if (allAchieved) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.testTag("milestone_overall_percent")
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.milestone_dashboard_overline),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.milestone_dashboard_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (allAchieved) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else if (snapshot.completedCheckpointsCount > 0) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = if (allAchieved) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else if (snapshot.completedCheckpointsCount > 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = snapshot.achievementLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (allAchieved) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else if (snapshot.completedCheckpointsCount > 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = "${snapshot.completedMilestonesCount}/3",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Connected 3-Stage Milestone Stepper (Requirements -> Design -> Testing)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                snapshot.milestones.forEach { milestone ->
                    MilestonePhaseTile(
                        milestone = milestone,
                        isSelected = milestone.phase == selectedPhase,
                        onClick = { selectedPhase = milestone.phase },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("milestone_step_${milestone.phase.name.lowercase()}")
                    )
                }
            }

            // Selected Milestone Interactive Checklist Panel
            AnimatedContent(
                targetState = selectedMilestone,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "milestone_detail_panel"
            ) { current ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${current.phase.label} · ${current.phase.subtitle}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${current.completedCount}/${current.totalCount} done",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (current.isCompleted) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            current.checkpoints.forEach { checkpoint ->
                                MilestoneCheckpointRow(checkpoint = checkpoint)
                            }
                        }

                        val nextCheckpoint = current.nextIncompleteCheckpoint
                        if (nextCheckpoint != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        when (nextCheckpoint.actionTarget) {
                                            MilestoneActionTarget.ANALYSIS_WORKBENCH -> onOpenAnalysisWorkbench()
                                            MilestoneActionTarget.STAKEHOLDER_CHAT -> onOpenChat()
                                            MilestoneActionTarget.MEETING_LOG -> onOpenMeetingLog()
                                            MilestoneActionTarget.KANBAN_BOARD -> onOpenKanban()
                                        }
                                    }
                                    .testTag("milestone_action_cta")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Next: ${nextCheckpoint.actionLabel}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "${current.phase.label} ${stringResource(R.string.milestone_achieved_badge)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        fontWeight = FontWeight.SemiBold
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
private fun MilestonePhaseTile(
    milestone: ProjectMilestoneStatus,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = milestone.progress,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "milestone_tile_${milestone.phase.name}"
    )

    val containerColor = when {
        milestone.isCompleted && isSelected -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        milestone.isCompleted -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.30f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = when {
        milestone.isCompleted && isSelected -> MaterialTheme.colorScheme.tertiary
        isSelected -> MaterialTheme.colorScheme.primary
        milestone.isCompleted -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val badgeBg = when {
        milestone.isCompleted -> MaterialTheme.colorScheme.tertiary
        milestone.isStarted -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val badgeTint = when {
        milestone.isCompleted -> MaterialTheme.colorScheme.onTertiary
        milestone.isStarted -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(width = if (isSelected) 1.25.dp else 0.5.dp, color = borderColor),
        modifier = modifier
            .heightIn(min = 92.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (milestone.isCompleted) {
                            Icons.Rounded.Check
                        } else {
                            milestoneIcon(milestone.phase)
                        },
                        contentDescription = milestone.phase.label,
                        tint = badgeTint,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Text(
                    text = if (milestone.isCompleted) "Done" else "${milestone.percent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        milestone.isCompleted -> MaterialTheme.colorScheme.tertiary
                        milestone.isStarted -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = FontWeight.Bold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = milestone.phase.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (isSelected || milestone.isCompleted) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = if (milestone.isCompleted) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun MilestoneCheckpointRow(checkpoint: MilestoneCheckpoint) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Icon(
            imageVector = if (checkpoint.isCompleted) {
                Icons.Rounded.CheckCircle
            } else {
                Icons.Rounded.RadioButtonUnchecked
            },
            contentDescription = if (checkpoint.isCompleted) "Completed" else "Pending",
            tint = if (checkpoint.isCompleted) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.outline
            },
            modifier = Modifier
                .padding(top = 1.dp)
                .size(17.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = checkpoint.title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = if (checkpoint.isCompleted) FontWeight.SemiBold else FontWeight.Medium
            )
            Text(
                text = checkpoint.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
