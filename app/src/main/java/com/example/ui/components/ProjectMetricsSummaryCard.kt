package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BAProject
import com.example.data.model.KanbanColumn
import com.example.data.model.StoryPriority
import kotlin.math.ceil

private const val HOURS_PER_STORY_POINT = 4.0
private const val HOURS_PER_WORKDAY = 8

data class ProjectSummaryMetrics(
    val totalUserStories: Int,
    val remainingTasks: Int,
    val doneStories: Int,
    val activeStories: Int,
    val backlogStories: Int,
    val totalStoryPoints: Int,
    val remainingStoryPoints: Int,
    val highPriorityRemaining: Int,
    val estimatedHoursRemaining: Int,
    val formattedTimeRemaining: String,
    val estimatedTimeDetail: String,
    val doneFraction: Float,
    val activeFraction: Float
)

fun calculateProjectSummaryMetrics(project: BAProject): ProjectSummaryMetrics {
    val stories = project.userStories
    val total = stories.size
    val done = stories.count { it.column == KanbanColumn.DONE }
    val active = stories.count {
        it.column == KanbanColumn.IN_PROGRESS || it.column == KanbanColumn.QA_REVIEW
    }
    val backlog = stories.count { it.column == KanbanColumn.BACKLOG }
    val remaining = total - done

    val totalPoints = stories.sumOf { it.storyPoints }
    val remainingPoints = stories
        .filter { it.column != KanbanColumn.DONE }
        .sumOf { it.storyPoints }
    val highPriorityRemaining = stories.count {
        it.column != KanbanColumn.DONE && it.priority == StoryPriority.HIGH
    }

    val rawRemainingHours = stories.sumOf { story ->
        val stageWeight = when (story.column) {
            KanbanColumn.BACKLOG -> 1.0
            KanbanColumn.IN_PROGRESS -> 0.55
            KanbanColumn.QA_REVIEW -> 0.25
            KanbanColumn.DONE -> 0.0
        }
        story.storyPoints * HOURS_PER_STORY_POINT * stageWeight
    }
    val estimatedHours = if (remaining == 0) 0 else ceil(rawRemainingHours).toInt().coerceAtLeast(1)

    val formattedTime = when {
        estimatedHours == 0 -> "0h"
        estimatedHours < HOURS_PER_WORKDAY -> "${estimatedHours}h"
        else -> {
            val days = estimatedHours / HOURS_PER_WORKDAY
            val remHours = estimatedHours % HOURS_PER_WORKDAY
            if (remHours == 0) "${days}d" else "${days}d ${remHours}h"
        }
    }

    val timeDetail = when {
        total == 0 -> "Add stories"
        remaining == 0 -> "Delivered"
        else -> "Delivery Target"
    }

    val doneFraction = if (total > 0) done.toFloat() / total.toFloat() else 0f
    val activeFraction = if (total > 0) active.toFloat() / total.toFloat() else 0f

    return ProjectSummaryMetrics(
        totalUserStories = total,
        remainingTasks = remaining,
        doneStories = done,
        activeStories = active,
        backlogStories = backlog,
        totalStoryPoints = totalPoints,
        remainingStoryPoints = remainingPoints,
        highPriorityRemaining = highPriorityRemaining,
        estimatedHoursRemaining = estimatedHours,
        formattedTimeRemaining = formattedTime,
        estimatedTimeDetail = timeDetail,
        doneFraction = doneFraction,
        activeFraction = activeFraction
    )
}

@Composable
fun ProjectMetricsSummaryCard(
    project: BAProject,
    onOpenKanban: () -> Unit,
    modifier: Modifier = Modifier
) {
    val metrics = remember(project.userStories) {
        calculateProjectSummaryMetrics(project)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("project_metrics_summary_card")
    ) {
        val useFourColumns = maxWidth >= 560.dp

        if (useFourColumns) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CupertinoMetricTile(
                    label = "Total Scope",
                    value = metrics.totalUserStories.toString(),
                    unit = "Stories",
                    icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                    onClick = onOpenKanban,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("metric_total_user_stories")
                )
                CupertinoMetricTile(
                    label = "Remaining Tasks",
                    value = metrics.remainingTasks.toString(),
                    unit = if (metrics.remainingTasks == 0 && metrics.totalUserStories > 0) "Done" else "Pending",
                    icon = Icons.Rounded.PendingActions,
                    onClick = onOpenKanban,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("metric_remaining_tasks")
                )
                CupertinoMetricTile(
                    label = "Est. Time Left",
                    value = metrics.formattedTimeRemaining,
                    subtitle = metrics.estimatedTimeDetail,
                    icon = Icons.Rounded.Schedule,
                    onClick = onOpenKanban,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("metric_estimated_time_remaining")
                )
                CupertinoMetricTile(
                    label = "Story Weight",
                    value = metrics.totalStoryPoints.toString(),
                    unit = "pts",
                    icon = Icons.Rounded.Speed,
                    onClick = onOpenKanban,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("metric_story_weight")
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CupertinoMetricTile(
                        label = "Total Scope",
                        value = metrics.totalUserStories.toString(),
                        unit = "Stories",
                        icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        onClick = onOpenKanban,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_total_user_stories")
                    )
                    CupertinoMetricTile(
                        label = "Remaining Tasks",
                        value = metrics.remainingTasks.toString(),
                        unit = if (metrics.remainingTasks == 0 && metrics.totalUserStories > 0) "Done" else "Pending",
                        icon = Icons.Rounded.PendingActions,
                        onClick = onOpenKanban,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_remaining_tasks")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CupertinoMetricTile(
                        label = "Est. Time Left",
                        value = metrics.formattedTimeRemaining,
                        subtitle = metrics.estimatedTimeDetail,
                        icon = Icons.Rounded.Schedule,
                        onClick = onOpenKanban,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_estimated_time_remaining")
                    )
                    CupertinoMetricTile(
                        label = "Story Weight",
                        value = metrics.totalStoryPoints.toString(),
                        unit = "pts",
                        icon = Icons.Rounded.Speed,
                        onClick = onOpenKanban,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_story_weight")
                    )
                }
            }
        }
    }
}

@Composable
private fun CupertinoMetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    unit: String? = null,
    subtitle: String? = null
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .heightIn(min = 90.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    if (unit != null) {
                        Text(
                            text = unit,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
