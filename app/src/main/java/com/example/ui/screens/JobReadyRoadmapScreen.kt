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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.JobReadyRoadmapSnapshot
import com.example.data.model.MissionDestination
import com.example.data.model.RoadmapCheckpoint
import com.example.data.model.RoadmapStageId
import com.example.data.model.RoadmapStageSnapshot
import com.example.data.model.RoadmapStageStatus
import com.example.data.model.StakeholderPersona
import com.example.ui.components.ErrorBanner
import com.example.ui.components.horizontalScreenPadding
import com.example.ui.components.widthClassFor
import com.example.ui.theme.BAQuestBorders
import com.example.ui.theme.BAQuestElevation
import com.example.ui.theme.BAQuestRadii
import com.example.ui.theme.BAQuestSpacing
import com.example.ui.theme.BAQuestTouchTargets
import com.example.ui.theme.baQuestColors

/**
 * Stateless Material 3 Job-Ready Roadmap screen rendering a precomputed, non-persisted
 * [JobReadyRoadmapSnapshot] derived from existing BA Quest state.
 */
@Composable
fun JobReadyRoadmapScreen(
    roadmap: JobReadyRoadmapSnapshot,
    isGuestMode: Boolean,
    isCloudSynced: Boolean,
    errorMessage: String?,
    onDismissError: () -> Unit,
    onNavigateHome: () -> Unit,
    onExecuteDestination: (MissionDestination, StakeholderPersona?) -> Unit,
    modifier: Modifier = Modifier
) {
    val isInitialCloudSync = !isGuestMode && !isCloudSynced && roadmap.projectCount == 0
    val isEmptyConfirmed = roadmap.projectCount == 0 && !isInitialCloudSync

    // Local UI-only expansion overrides; defaults Active to expanded and Completed/Locked to collapsed.
    val expansionOverrides = remember(roadmap.currentStageId) {
        mutableStateMapOf<RoadmapStageId, Boolean>()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .testTag("job_ready_roadmap_screen")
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
                    .testTag("roadmap_content_list"),
                contentPadding = PaddingValues(
                    horizontal = hPadding,
                    vertical = BAQuestSpacing.md
                ),
                verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.md)
            ) {
                if (errorMessage != null) {
                    item(key = "roadmap_error_banner") {
                        ErrorBanner(
                            message = errorMessage,
                            onDismiss = onDismissError,
                            modifier = Modifier.testTag("roadmap_error_banner")
                        )
                    }
                }

                if (isGuestMode) {
                    item(key = "roadmap_guest_notice") {
                        RoadmapGuestNoticeBanner()
                    }
                }

                if (isInitialCloudSync) {
                    item(key = "roadmap_cloud_sync_notice") {
                        RoadmapCloudSyncBanner()
                    }
                }

                item(key = "roadmap_summary_card") {
                    RoadmapReadinessSummaryCard(roadmap = roadmap)
                }

                if (isEmptyConfirmed) {
                    item(key = "roadmap_empty_state_card") {
                        RoadmapEmptyStateCard(onNavigateHome = onNavigateHome)
                    }
                }

                item(key = "roadmap_recommendation_card") {
                    RoadmapRecommendedActionCard(
                        roadmap = roadmap,
                        onExecuteDestination = onExecuteDestination
                    )
                }

                item(key = "roadmap_stages_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = BAQuestSpacing.xs),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.roadmap_stages_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = stringResource(
                                R.string.roadmap_stages_completed_summary,
                                roadmap.completedStageCount,
                                roadmap.stages.size
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                itemsIndexed(
                    items = roadmap.stages,
                    key = { _, stage -> stage.id.name }
                ) { index, stage ->
                    val previousStageTitle = if (index > 0) roadmap.stages[index - 1].title else ""
                    val isExpanded = expansionOverrides[stage.id]
                        ?: (stage.status == RoadmapStageStatus.ACTIVE)

                    RoadmapStageCard(
                        stage = stage,
                        previousStageTitle = previousStageTitle,
                        hasProjects = roadmap.projectCount > 0,
                        isExpanded = isExpanded,
                        onToggleExpand = {
                            expansionOverrides[stage.id] = !isExpanded
                        },
                        onExecuteDestination = onExecuteDestination
                    )
                }

                item { Spacer(modifier = Modifier.height(BAQuestSpacing.sm)) }
            }
        }
    }
}

@Composable
private fun RoadmapGuestNoticeBanner() {
    Surface(
        shape = RoundedCornerShape(BAQuestRadii.button),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(BAQuestBorders.Hairline, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("roadmap_guest_notice")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PhoneAndroid,
                contentDescription = stringResource(R.string.roadmap_guest_icon_desc),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.roadmap_guest_sync_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RoadmapCloudSyncBanner() {
    Surface(
        shape = RoundedCornerShape(BAQuestRadii.button),
        color = MaterialTheme.baQuestColors.infoContainer.copy(alpha = 0.65f),
        border = BorderStroke(BAQuestBorders.Hairline, MaterialTheme.baQuestColors.info.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("roadmap_cloud_sync_notice")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.baQuestColors.info
            )
            Text(
                text = stringResource(R.string.roadmap_cloud_syncing_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.baQuestColors.onInfoContainer,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoadmapReadinessSummaryCard(roadmap: JobReadyRoadmapSnapshot) {
    val animatedReadiness by animateFloatAsState(
        targetValue = roadmap.overallReadinessFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "roadmap_overall_readiness"
    )
    var showRules by rememberSaveable { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(BAQuestRadii.card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(BAQuestBorders.Hairline, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = BAQuestElevation.Card),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("roadmap_summary_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BAQuestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.elementGap)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.roadmap_summary_overline),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.roadmap_overall_readiness_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(
                            R.string.roadmap_stage_of_total,
                            roadmap.currentActiveStage.stageNumber,
                            roadmap.stages.size
                        ) + " · " + roadmap.currentActiveStage.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(
                            R.string.roadmap_stages_and_criteria_summary,
                            roadmap.completedStageCount,
                            roadmap.stages.size,
                            roadmap.totalEarnedCriteriaCount,
                            roadmap.totalCriteriaCount
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(BAQuestSpacing.sm))

                Surface(
                    shape = RoundedCornerShape(BAQuestRadii.pill),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${roadmap.overallReadinessPercent}%",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedReadiness },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(BAQuestRadii.pill)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                strokeCap = StrokeCap.Round
            )

            Surface(
                shape = RoundedCornerShape(BAQuestRadii.button),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(
                        R.string.roadmap_level_rank_label,
                        roadmap.currentLevel,
                        roadmap.currentRankTitle
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BAQuestSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.sm),
                maxItemsInEachRow = 2
            ) {
                RoadmapMetricPill(
                    label = stringResource(R.string.roadmap_metric_xp),
                    value = "${roadmap.totalXp} XP",
                    modifier = Modifier.weight(1f)
                )
                RoadmapMetricPill(
                    label = stringResource(R.string.roadmap_metric_badges),
                    value = "${roadmap.earnedBadgeCount}",
                    modifier = Modifier.weight(1f)
                )
                RoadmapMetricPill(
                    label = stringResource(R.string.roadmap_metric_projects),
                    value = "${roadmap.projectCount}",
                    modifier = Modifier.weight(1f)
                )
                RoadmapMetricPill(
                    label = stringResource(R.string.roadmap_metric_quizzes),
                    value = "${roadmap.passedQuizCount}",
                    modifier = Modifier.weight(1f)
                )
            }

            // Practical BA Competency Breakdown (quality & judgement, not raw counts alone)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.roadmap_competency_section_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${roadmap.practicalCompetency.overallCompetencyPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(BAQuestSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.sm),
                    maxItemsInEachRow = 2
                ) {
                    RoadmapMetricPill(
                        label = stringResource(R.string.roadmap_competency_decisions),
                        value = if (roadmap.practicalCompetency.decisionAnsweredCount > 0) {
                            "${roadmap.practicalCompetency.decisionJudgmentPercent}%"
                        } else {
                            "—"
                        },
                        modifier = Modifier.weight(1f)
                    )
                    RoadmapMetricPill(
                        label = stringResource(R.string.roadmap_competency_gates),
                        value = "${roadmap.practicalCompetency.governanceQualityPercent}%",
                        modifier = Modifier.weight(1f)
                    )
                    RoadmapMetricPill(
                        label = stringResource(R.string.roadmap_competency_deliverables),
                        value = "${roadmap.practicalCompetency.deliverableEvidencePercent}%",
                        modifier = Modifier.weight(1f)
                    )
                    RoadmapMetricPill(
                        label = stringResource(R.string.roadmap_competency_quizzes),
                        value = "${roadmap.practicalCompetency.assessmentAccuracyPercent}%",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Transparent expandable progress & stage-unlock calculation rules
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BAQuestTouchTargets.MinTarget)
                    .clip(RoundedCornerShape(BAQuestRadii.button))
                    .clickable { showRules = !showRules }
                    .padding(horizontal = 4.dp)
                    .testTag("roadmap_calculation_rules_toggle")
            ) {
                Text(
                    text = stringResource(
                        if (showRules) R.string.roadmap_rules_toggle_hide else R.string.roadmap_rules_toggle_show
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    imageVector = if (showRules) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = showRules) {
                Surface(
                    shape = RoundedCornerShape(BAQuestRadii.button),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(BAQuestBorders.Hairline, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("roadmap_calculation_rules_panel")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoadmapRuleBlock(
                            title = stringResource(R.string.roadmap_rules_formula_title),
                            body = stringResource(R.string.roadmap_rules_formula_body)
                        )
                        RoadmapRuleBlock(
                            title = stringResource(R.string.roadmap_rules_unlock_title),
                            body = stringResource(R.string.roadmap_rules_unlock_body)
                        )
                        RoadmapRuleBlock(
                            title = stringResource(R.string.roadmap_rules_competency_title),
                            body = stringResource(R.string.roadmap_rules_competency_body)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoadmapRuleBlock(
    title: String,
    body: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RoadmapMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(BAQuestRadii.button),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(BAQuestBorders.Hairline, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun RoadmapEmptyStateCard(onNavigateHome: () -> Unit) {
    Card(
        shape = RoundedCornerShape(BAQuestRadii.card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(BAQuestBorders.Hairline, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = BAQuestElevation.Card),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("roadmap_empty_state_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BAQuestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.sm)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.RocketLaunch,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.roadmap_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = stringResource(R.string.roadmap_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = onNavigateHome,
                shape = RoundedCornerShape(BAQuestRadii.button),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("roadmap_empty_home_cta")
            ) {
                Text(text = stringResource(R.string.roadmap_empty_cta))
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
private fun RoadmapRecommendedActionCard(
    roadmap: JobReadyRoadmapSnapshot,
    onExecuteDestination: (MissionDestination, StakeholderPersona?) -> Unit
) {
    val destination = roadmap.recommendedDestination
    val hasSafeCta = isDestinationActionable(
        destination = destination,
        hasProjects = roadmap.projectCount > 0
    )

    Card(
        shape = RoundedCornerShape(BAQuestRadii.card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(BAQuestBorders.Hairline, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(defaultElevation = BAQuestElevation.Card),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("roadmap_recommendation_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BAQuestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.elementGap)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.roadmap_recommendation_overline),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = roadmap.recommendedNextTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = roadmap.recommendedNextReason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (hasSafeCta) {
                Button(
                    onClick = {
                        onExecuteDestination(destination, roadmap.recommendedTargetPersona)
                    },
                    shape = RoundedCornerShape(BAQuestRadii.button),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("roadmap_recommendation_cta")
                ) {
                    Text(text = ctaLabelForDestination(destination))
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
}

@Composable
private fun RoadmapStageCard(
    stage: RoadmapStageSnapshot,
    previousStageTitle: String,
    hasProjects: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onExecuteDestination: (MissionDestination, StakeholderPersona?) -> Unit
) {
    val (statusLabel, statusIcon, statusBgColor, statusContentColor, cardBorderColor) = when (stage.status) {
        RoadmapStageStatus.COMPLETED -> StageStyleSpec(
            label = stringResource(R.string.roadmap_status_completed),
            icon = Icons.Rounded.CheckCircle,
            badgeContainer = MaterialTheme.baQuestColors.successContainer,
            badgeContent = MaterialTheme.baQuestColors.onSuccessContainer,
            borderColor = MaterialTheme.baQuestColors.success.copy(alpha = 0.45f)
        )
        RoadmapStageStatus.ACTIVE -> StageStyleSpec(
            label = stringResource(R.string.roadmap_status_active),
            icon = Icons.Rounded.PlayArrow,
            badgeContainer = MaterialTheme.colorScheme.primaryContainer,
            badgeContent = MaterialTheme.colorScheme.onPrimaryContainer,
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        )
        RoadmapStageStatus.LOCKED -> StageStyleSpec(
            label = stringResource(R.string.roadmap_status_locked),
            icon = Icons.Rounded.Lock,
            badgeContainer = MaterialTheme.colorScheme.surfaceContainerHigh,
            badgeContent = MaterialTheme.colorScheme.onSurfaceVariant,
            borderColor = MaterialTheme.colorScheme.outlineVariant
        )
    }

    val actionableStageDestination = stage.recommendedDestination?.takeIf { destination ->
        stage.status == RoadmapStageStatus.ACTIVE &&
            isDestinationActionable(destination, hasProjects)
    }

    Card(
        shape = RoundedCornerShape(BAQuestRadii.card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(
            width = if (stage.status == RoadmapStageStatus.ACTIVE) BAQuestBorders.Focused else BAQuestBorders.Hairline,
            color = cardBorderColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = BAQuestElevation.Card),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("roadmap_stage_card_${stage.stageNumber}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Tappable header >= 48dp for expand/collapse (supports large text without clipping)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BAQuestTouchTargets.MinTarget)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (isExpanded) {
                            stringResource(R.string.roadmap_collapse_stage, stage.title)
                        } else {
                            stringResource(R.string.roadmap_expand_stage, stage.title)
                        },
                        onClick = onToggleExpand
                    )
                    .padding(BAQuestSpacing.md)
                    .testTag("roadmap_stage_toggle_${stage.stageNumber}"),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(BAQuestSpacing.elementGap)
            ) {
                Surface(
                    shape = CircleShape,
                    color = statusBgColor,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (stage.status == RoadmapStageStatus.ACTIVE) {
                            Text(
                                text = "${stage.stageNumber}",
                                style = MaterialTheme.typography.titleSmall,
                                color = statusContentColor,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = statusLabel,
                                tint = statusContentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.roadmap_stage_number_prefix, stage.stageNumber),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )

                        Surface(
                            shape = RoundedCornerShape(BAQuestRadii.pill),
                            color = statusBgColor
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = null,
                                    tint = statusContentColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusContentColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Text(
                        text = stage.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = stringResource(
                            R.string.roadmap_competencies_label,
                            stage.competencies.joinToString(" · ")
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { stage.progressFraction.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(BAQuestRadii.pill)),
                            color = when (stage.status) {
                                RoadmapStageStatus.COMPLETED -> MaterialTheme.baQuestColors.success
                                RoadmapStageStatus.ACTIVE -> MaterialTheme.colorScheme.primary
                                RoadmapStageStatus.LOCKED -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            },
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = "${stringResource(R.string.roadmap_stage_earned_criteria_summary, stage.earnedCriteriaCount, stage.totalCriteriaCount)} · ${stage.percent}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (!stage.isUnlocked && stage.stageNumber > 1) {
                        Text(
                            text = if (stage.earnedCriteriaCount > 0) {
                                stringResource(
                                    R.string.roadmap_stage_locked_earned_caption,
                                    stage.stageNumber - 1,
                                    stage.earnedCriteriaCount,
                                    stage.totalCriteriaCount
                                )
                            } else {
                                stringResource(
                                    R.string.roadmap_stage_locked_zero_caption,
                                    stage.stageNumber - 1
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (isExpanded) {
                        stringResource(R.string.roadmap_collapse_stage, stage.title)
                    } else {
                        stringResource(R.string.roadmap_expand_stage, stage.title)
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = BAQuestSpacing.md,
                            end = BAQuestSpacing.md,
                            bottom = BAQuestSpacing.md
                        ),
                    verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.elementGap)
                ) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    if (!stage.isUnlocked && stage.stageNumber > 1) {
                        Surface(
                            shape = RoundedCornerShape(BAQuestRadii.button),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(BAQuestBorders.Hairline, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = stringResource(R.string.roadmap_status_locked),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(16.dp)
                                )
                                Text(
                                    text = stringResource(
                                        R.string.roadmap_locked_unlock_hint,
                                        stage.stageNumber - 1,
                                        previousStageTitle,
                                        stage.earnedCriteriaCount,
                                        stage.totalCriteriaCount
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        stage.checkpoints.forEach { checkpoint ->
                            RoadmapCheckpointRow(checkpoint = checkpoint)
                        }
                    }

                    if (actionableStageDestination != null) {
                        OutlinedButton(
                            onClick = {
                                onExecuteDestination(
                                    actionableStageDestination,
                                    stage.recommendedTargetPersona
                                )
                            },
                            shape = RoundedCornerShape(BAQuestRadii.button),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("roadmap_stage_cta_${stage.stageNumber}")
                        ) {
                            Text(text = ctaLabelForDestination(actionableStageDestination))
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
        }
    }
}

@Composable
private fun RoadmapCheckpointRow(checkpoint: RoadmapCheckpoint) {
    val icon = if (checkpoint.isCompleted) {
        Icons.Rounded.CheckCircle
    } else {
        Icons.Outlined.RadioButtonUnchecked
    }
    val iconTint = if (checkpoint.isCompleted) {
        MaterialTheme.baQuestColors.success
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val iconDesc = if (checkpoint.isCompleted) {
        stringResource(R.string.roadmap_checkpoint_done)
    } else {
        stringResource(R.string.roadmap_checkpoint_pending)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = iconDesc,
            tint = iconTint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = checkpoint.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = if (checkpoint.isCompleted) FontWeight.SemiBold else FontWeight.Medium
            )
            Text(
                text = checkpoint.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = checkpoint.progressLabel,
            style = MaterialTheme.typography.labelSmall,
            color = if (checkpoint.isCompleted) {
                MaterialTheme.baQuestColors.success
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

private data class StageStyleSpec(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val badgeContainer: Color,
    val badgeContent: Color,
    val borderColor: Color
)

private fun isDestinationActionable(
    destination: MissionDestination,
    hasProjects: Boolean
): Boolean = hasProjects || destination == MissionDestination.START_NEW_PROJECT

@Composable
private fun ctaLabelForDestination(destination: MissionDestination): String = when (destination) {
    MissionDestination.STAKEHOLDER_CHAT -> stringResource(R.string.roadmap_cta_chat)
    MissionDestination.ANALYSIS_WORKBENCH -> stringResource(R.string.roadmap_cta_workbench)
    MissionDestination.LIFECYCLE_STUDIO -> stringResource(R.string.roadmap_cta_lifecycle)
    MissionDestination.MEETING_LOG -> stringResource(R.string.roadmap_cta_meeting_log)
    MissionDestination.KANBAN_BOARD -> stringResource(R.string.roadmap_cta_kanban)
    MissionDestination.QUIZ -> stringResource(R.string.roadmap_cta_quiz)
    MissionDestination.START_NEW_PROJECT -> stringResource(R.string.roadmap_cta_new_project)
}
