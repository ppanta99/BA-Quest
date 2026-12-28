package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BALifecycleEngine
import com.example.data.model.BALifecycleStep
import com.example.data.model.BAProject
import com.example.data.model.InteractiveLabType
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.example.data.model.FunnelLabKeys
import com.example.data.model.FunnelTimingAnswer
import com.example.data.model.FunnelValidationResult
import com.example.ui.theme.BadgeAmber
import com.example.ui.theme.BadgeEmerald
import com.example.ui.theme.BadgeIndigo
import com.example.ui.theme.BadgeSky
import kotlin.math.roundToInt

/**
 * Dispatches the interactive hands-on micro-lab embedded inside each BA lifecycle step.
 */
@Composable
fun BALifecycleInteractiveLab(
    project: BAProject,
    step: BALifecycleStep,
    labData: Map<String, String>,
    isStepCompleted: Boolean = false,
    onSaveLabEntry: (key: String, value: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("lifecycle_lab_${step.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (step.labType) {
                InteractiveLabType.FUNNEL_INSPECTOR -> FunnelInspectorLab(
                    project = project,
                    labData = labData,
                    isStepCompleted = isStepCompleted,
                    onSaveLabEntry = onSaveLabEntry
                )
                InteractiveLabType.FACT_VS_HYPOTHESIS -> FactHypothesisLab(project, labData, onSaveLabEntry)
                InteractiveLabType.POWER_INTEREST_RACI -> PowerInterestRaciLab(labData, onSaveLabEntry)
                InteractiveLabType.FR_NFR_CLASSIFIER -> FrNfrClassifierLab(project, labData, onSaveLabEntry)
                InteractiveLabType.RTM_TRACEABILITY_CHECK -> RtmTraceabilityLab(project, labData, onSaveLabEntry)
                InteractiveLabType.FORCE_FIELD_SLIDERS -> ForceFieldLab(labData, onSaveLabEntry)
                InteractiveLabType.ROI_FINANCE_LAB -> RoiFinanceLab(project)
                InteractiveLabType.BPMN_BOTTLENECK_MAP -> BpmnBottleneckLab(project)
                InteractiveLabType.UAT_DEFECT_TRIAGE -> UatDefectTriageLab(project, labData, onSaveLabEntry)
                InteractiveLabType.ADKAR_SOP_SWITCHER -> AdkarSopLab(labData, onSaveLabEntry)
                InteractiveLabType.POST_LAUNCH_KPI_DELTA -> PostLaunchKpiLab(project)
                InteractiveLabType.CHECKLIST_ARTIFACT -> ChecklistArtifactLab(step, labData, onSaveLabEntry)
            }
        }
    }
}

@Composable
private fun LabSectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// 1. FUNNEL INSPECTOR LAB (Neutral discovery — learner selects & explains before answer is shown)
@Composable
private fun FunnelInspectorLab(
    project: BAProject,
    labData: Map<String, String>,
    isStepCompleted: Boolean,
    onSaveLabEntry: (String, String) -> Unit
) {
    val stages = remember(project.id, project.title) { BALifecycleEngine.funnelStagesFor(project) }
    val comparison = remember(stages) { BALifecycleEngine.analyzeFunnel(stages) }
    val maxUsers = (stages.firstOrNull()?.usersCount ?: 10_000).coerceAtLeast(1)

    val restoredStageIdx = labData[FunnelLabKeys.SELECTED_STAGE]?.toIntOrNull()
    val restoredObs = labData[FunnelLabKeys.OBSERVATION].orEmpty()
    val restoredEvidence = labData[FunnelLabKeys.EVIDENCE_REQUEST].orEmpty()
    val restoredTiming = FunnelTimingAnswer.fromKey(labData[FunnelLabKeys.TIMING_ANSWER])
    val restoredSubmitted = labData[FunnelLabKeys.SUBMITTED] == "1"
    val restoredAssisted = labData[FunnelLabKeys.ASSISTED] == "1"

    var selectedIdx by remember(project.id) { mutableIntStateOf(restoredStageIdx ?: -1) }
    var observationText by remember(project.id) { mutableStateOf(restoredObs) }
    var evidenceText by remember(project.id) { mutableStateOf(restoredEvidence) }
    var selectedTiming by remember(project.id) { mutableStateOf(restoredTiming) }
    var hintLevel by remember(project.id) { mutableIntStateOf(if (restoredAssisted) 2 else 0) }
    var wasAssisted by remember(project.id) { mutableStateOf(restoredAssisted) }
    var validationResult by remember(project.id) {
        mutableStateOf<FunnelValidationResult?>(
            if (restoredSubmitted || isStepCompleted) {
                BALifecycleEngine.validateFunnelSubmission(
                    stages = stages,
                    selectedStageIndex = restoredStageIdx,
                    observation = restoredObs,
                    evidenceRequest = restoredEvidence,
                    timingAnswer = restoredTiming
                )
            } else {
                null
            }
        )
    }

    val isRevealed = isStepCompleted || validationResult?.isValid == true
    val isHistoricalReadOnly = isStepCompleted && !restoredSubmitted

    LabSectionHeader(
        icon = Icons.Rounded.FilterAlt,
        title = stringResource(R.string.lab_funnel_title),
        subtitle = if (isRevealed) {
            "Review your submitted funnel comparison and timing limitation below."
        } else {
            "Inspect the raw stage counts below, choose one transition, and explain your finding before checking."
        }
    )

    if (wasAssisted && isRevealed) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = BadgeAmber.copy(alpha = 0.14f)
        ) {
            Text(
                text = "Completed with hint (Assisted)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }

    if (isHistoricalReadOnly) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Historical completion preserved (read-only preview). No duplicate XP will be awarded.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(10.dp)
            )
        }
    }

    // Neutral stage bars — NO red highlight, NO "LEAK" badge, NO precomputed percentages before valid check
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        stages.forEachIndexed { idx, stage ->
            val fraction by animateFloatAsState(
                targetValue = (stage.usersCount.toFloat() / maxUsers.toFloat()).coerceIn(0.08f, 1f),
                animationSpec = tween(durationMillis = 420 + idx * 50, easing = FastOutSlowInEasing),
                label = "funnel_bar_$idx"
            )
            val isSelected = idx == selectedIdx
            val transition = if (isRevealed && idx > 0) comparison.transitions.getOrNull(idx - 1) else null
            val isHighestPct = isRevealed && idx in comparison.highestPercentDropIndices
            val isHighestAbs = isRevealed && idx in comparison.highestAbsoluteDropIndices

            val barColor = when {
                isSelected -> MaterialTheme.colorScheme.primary
                isHighestPct -> MaterialTheme.colorScheme.secondary
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 0.75.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .semantics {
                        role = Role.RadioButton
                        selected = isSelected
                    }
                    .clickable(enabled = !isStepCompleted) {
                        selectedIdx = idx
                        onSaveLabEntry(FunnelLabKeys.SELECTED_STAGE, idx.toString())
                    }
                    .testTag("funnel_stage_$idx")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${idx + 1}. ${stage.stageName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (idx == 0) "%,d entered".format(stage.usersCount) else "%,d".format(stage.usersCount),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (transition != null) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isHighestPct) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                ) {
                                    Text(
                                        text = "-%,d (${transition.formattedDropPercent})".format(transition.absoluteLoss),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isHighestPct) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = barColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        strokeCap = StrokeCap.Round
                    )
                    if (isRevealed && (isHighestPct || isHighestAbs)) {
                        val tags = buildList {
                            if (isHighestPct) add(if (comparison.hasPercentTie) "Tied highest % drop" else "Highest % drop")
                            if (isHighestAbs) add(if (comparison.hasAbsoluteTie) "Tied largest count loss" else "Largest count loss")
                        }
                        Text(
                            text = tags.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (!isStepCompleted) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = observationText,
                onValueChange = {
                    observationText = it
                    onSaveLabEntry(FunnelLabKeys.OBSERVATION, it.trim())
                },
                label = { Text("What drop-off did you observe? (your own words)") },
                placeholder = { Text("State which transition stood out and compare what you see.") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("funnel_observation_input")
            )

            OutlinedTextField(
                value = evidenceText,
                onValueChange = {
                    evidenceText = it
                    onSaveLabEntry(FunnelLabKeys.EVIDENCE_REQUEST, it.trim())
                },
                label = { Text("What evidence will you request next to learn WHY?") },
                placeholder = { Text("e.g. which logs, timestamps, or stakeholder input you need") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("funnel_evidence_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Do these user counts prove which step takes the longest time?",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                FunnelTimingAnswer.entries.forEach { option ->
                    val optionSelected = selectedTiming == option
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (optionSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(
                            width = if (optionSelected) 1.5.dp else 0.75.dp,
                            color = if (optionSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .semantics {
                                role = Role.RadioButton
                                selected = optionSelected
                            }
                            .clickable {
                                selectedTiming = option
                                onSaveLabEntry(FunnelLabKeys.TIMING_ANSWER, option.name)
                            }
                            .testTag("funnel_timing_${option.name}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = if (optionSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (optionSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (hintLevel < 2) {
                            hintLevel += 1
                            if (hintLevel == 2) {
                                wasAssisted = true
                                onSaveLabEntry(FunnelLabKeys.ASSISTED, "1")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("funnel_hint_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HelpOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (hintLevel) {
                            0 -> "Hint"
                            1 -> "Show Example"
                            else -> "Example Shown"
                        }
                    )
                }

                Button(
                    onClick = {
                        val result = BALifecycleEngine.validateFunnelSubmission(
                            stages = stages,
                            selectedStageIndex = selectedIdx.takeIf { it >= 0 },
                            observation = observationText,
                            evidenceRequest = evidenceText,
                            timingAnswer = selectedTiming
                        )
                        validationResult = result
                        if (selectedIdx >= 0) onSaveLabEntry(FunnelLabKeys.SELECTED_STAGE, selectedIdx.toString())
                        onSaveLabEntry(FunnelLabKeys.OBSERVATION, observationText.trim())
                        onSaveLabEntry(FunnelLabKeys.EVIDENCE_REQUEST, evidenceText.trim())
                        selectedTiming?.let { onSaveLabEntry(FunnelLabKeys.TIMING_ANSWER, it.name) }
                        if (result.isValid) {
                            onSaveLabEntry(FunnelLabKeys.SUBMITTED, "1")
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("funnel_check_submit_button")
                ) {
                    Text(
                        text = "Check & Save Finding",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    // Progressive Hints (Hint 1 = guiding question only; Hint 2 = worked example, marks Assisted)
    if (hintLevel >= 1 && !isRevealed) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = BadgeSky.copy(alpha = 0.12f),
            border = BorderStroke(0.5.dp, BadgeSky.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (hintLevel == 1) {
                        "Hint 1 (Guiding Question): If 100 users enter Stage A and lose 30, vs 20 users entering Stage D and losing 10, which transition loses a larger SHARE of its incoming users? And can counts alone show how many minutes users waited?"
                    } else {
                        "Worked Example (Assisted): Suppose 10,800 -> 8,200 loses 2,600 users (24.1%) while 4,200 -> 2,600 loses 1,600 users (38.1%). The earlier step has the larger raw count loss, while the later step has the higher percentage drop. Neither proves step duration—you need timestamped duration logs for speed targets."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    // Inline Feedback (Guiding question on invalid; comparison + timing insight on valid)
    validationResult?.let { res ->
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (res.isValid) {
                BadgeEmerald.copy(alpha = 0.12f)
            } else {
                BadgeAmber.copy(alpha = 0.14f)
            },
            border = BorderStroke(
                width = 0.75.dp,
                color = if (res.isValid) BadgeEmerald.copy(alpha = 0.5f) else BadgeAmber.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag("funnel_validation_feedback")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (res.isValid) "Finding Verified" else "Revise & Try Again",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = res.guidingFeedback,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (res.isValid) {
                    Text(
                        text = "Remember: A high drop-off shows WHERE users left—not the proven root cause, and not how long the step takes. Confirm WHY with stakeholder interviews and timestamped duration logs.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    // Calculated comparison summary shown ONLY after valid submission or completed historical step
    if (isRevealed) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("funnel_comparison_summary")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Calculated Transition Comparison",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                comparison.transitions.forEach { t ->
                    val tags = buildList {
                        if (t.stageIndex in comparison.highestPercentDropIndices) {
                            add(if (comparison.hasPercentTie) "Tied max %" else "Max %")
                        }
                        if (t.stageIndex in comparison.highestAbsoluteDropIndices) {
                            add(if (comparison.hasAbsoluteTie) "Tied max count" else "Max count")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${t.stageIndex}→${t.stageIndex + 1}: ${t.toStageName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "-%,d (%s)%s".format(
                                t.absoluteLoss,
                                t.formattedDropPercent,
                                if (tags.isNotEmpty()) " · ${tags.joinToString("/")}" else ""
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (tags.isNotEmpty()) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (tags.isNotEmpty()) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
                Text(
                    text = "Missing timing data: This table contains user counts only—no timestamps or elapsed durations—so it cannot measure step speed.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// 2. FACT VS. HYPOTHESIS VS. ASSUMPTION SORTER
@Composable
private fun FactHypothesisLab(
    project: BAProject,
    labData: Map<String, String>,
    onSaveLabEntry: (String, String) -> Unit
) {
    val items = remember(project.id, project.title) { BALifecycleEngine.factHypothesisItemsFor(project) }
    val categories = listOf("Fact", "Hypothesis", "Assumption")

    LabSectionHeader(
        icon = Icons.Rounded.FactCheck,
        title = stringResource(R.string.lab_fact_hypothesis_title),
        subtitle = "Classify each project claim accurately so you never present assumptions as proven facts.",
        accent = BadgeIndigo
    )

    items.forEach { item ->
        val chosen = labData[item.id]
        val isCorrect = chosen == item.expectedCategory
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(
                width = 0.8.dp,
                color = when {
                    chosen == null -> MaterialTheme.colorScheme.outlineVariant
                    isCorrect -> BadgeEmerald
                    else -> BadgeAmber
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = item.statement,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = chosen == cat
                        val pillColor by animateColorAsState(
                            targetValue = when {
                                selected && cat == item.expectedCategory -> BadgeEmerald
                                selected -> BadgeAmber
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            label = "fh_pill_${item.id}_$cat"
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = pillColor,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSaveLabEntry(item.id, cat) }
                                .testTag("fh_${item.id}_${cat.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                AnimatedVisibility(visible = chosen != null) {
                    Text(
                        text = (if (isCorrect) "Correct! " else "Recheck: Expected ${item.expectedCategory}. ") + item.explanation,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCorrect) BadgeEmerald else BadgeAmber,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// 3. POWER-INTEREST & RACI LAB
@Composable
private fun PowerInterestRaciLab(
    labData: Map<String, String>,
    onSaveLabEntry: (String, String) -> Unit
) {
    val quadrants = remember {
        listOf(
            Triple("Manage Closely", "High Power · High Interest", "Project Sponsor, Product Owner, Lead Developer — frequent workshops & sign-off alignment."),
            Triple("Keep Satisfied", "High Power · Lower Interest", "Legal, Compliance, Finance & Payment Provider — consult early so they never block launch!"),
            Triple("Keep Informed", "Lower Power · High Interest", "Customer Support, Operations & QA Analysts — clear updates, SOPs, and UAT training."),
            Triple("Monitor", "Lower Power · Lower Interest", "Peripheral teams — periodic status visibility without meeting overload.")
        )
    }
    var activeQuadrant by remember { mutableIntStateOf(0) }
    val raciVerified = labData["raci_single_a"] == "1"

    LabSectionHeader(
        icon = Icons.Rounded.Groups,
        title = stringResource(R.string.lab_power_interest_title),
        subtitle = "Tap each quadrant to inspect engagement strategy and verify the Golden RACI Rule.",
        accent = BadgeSky
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in 0..1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (col in 0..1) {
                    val idx = row * 2 + col
                    val (title, tag, _) = quadrants[idx]
                    val selected = idx == activeQuadrant
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(
                            width = if (selected) 1.2.dp else 0.5.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { activeQuadrant = idx }
                            .testTag("power_quadrant_$idx")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tag,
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
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "${quadrants[activeQuadrant].first}: ${quadrants[activeQuadrant].third}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(11.dp)
        )
    }

    // Golden RACI Rule toggle check
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (raciVerified) BadgeEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.8.dp, if (raciVerified) BadgeEmerald else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onSaveLabEntry("raci_single_a", if (raciVerified) "0" else "1") }
            .testTag("raci_golden_rule_toggle")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (raciVerified) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (raciVerified) BadgeEmerald else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "RACI Governance Check: Strictly ONE 'A' per activity",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Sponsor = A (Business Acceptance) · BA = R/Support (never signs off for the business)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// 4. FR vs. NFR CLASSIFIER LAB
@Composable
private fun FrNfrClassifierLab(
    project: BAProject,
    labData: Map<String, String>,
    onSaveLabEntry: (String, String) -> Unit
) {
    val items = remember(project.id) { BALifecycleEngine.frNfrQuizItemsFor(project) }

    LabSectionHeader(
        icon = Icons.Rounded.Verified,
        title = stringResource(R.string.lab_fr_nfr_title),
        subtitle = "Tap FR (What system does) or NFR (Measurable quality target) for each specification.",
        accent = MaterialTheme.colorScheme.secondary
    )

    items.forEach { item ->
        val chosen = labData[item.id]
        val expected = if (item.isNonFunctional) "NFR" else "FR"
        val isCorrect = chosen == expected

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(
                width = 0.8.dp,
                color = when {
                    chosen == null -> MaterialTheme.colorScheme.outlineVariant
                    isCorrect -> BadgeEmerald
                    else -> BadgeAmber
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "${item.code}: ${item.requirementText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("FR" to "Functional (FR)", "NFR" to "Non-Functional (NFR)").forEach { (code, label) ->
                        val selected = chosen == code
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                selected && code == expected -> BadgeEmerald
                                selected -> BadgeAmber
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSaveLabEntry(item.id, code) }
                                .testTag("frnfr_${item.id}_${code.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                AnimatedVisibility(visible = chosen != null) {
                    Text(
                        text = (if (isCorrect) "Nice! " else "Check again: ") + item.reason,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCorrect) BadgeEmerald else BadgeAmber
                    )
                }
            }
        }
    }
}

// 5. RTM TRACEABILITY CHAIN LAB
@Composable
private fun RtmTraceabilityLab(
    project: BAProject,
    labData: Map<String, String>,
    onSaveLabEntry: (String, String) -> Unit
) {
    val stories = project.userStories.take(3)
    val rows = remember(project.id) {
        if (stories.isNotEmpty()) {
            stories.mapIndexed { idx, s ->
                Triple(
                    "BN-0${idx + 1} · ${project.businessGoal.take(44)}…",
                    "${s.code}: ${s.title}",
                    "TC-0${idx + 1} · UAT verifies ${s.acceptanceCriteria.size} AC + edge cases"
                )
            }
        } else {
            listOf(
                Triple("BN-01 · Cut drop-off", "REQ-01 · Async processing & <=200ms ack", "TC-01 · Peak-load latency & ack UAT"),
                Triple("BN-02 · Stop double charges", "REQ-02 · Idempotency key enforcement", "TC-02 · Duplicate submit retry test")
            )
        }
    }

    LabSectionHeader(
        icon = Icons.Rounded.Link,
        title = stringResource(R.string.lab_rtm_title),
        subtitle = "Tap each traceability row to verify Business Need -> Requirement -> Test Case coverage.",
        accent = MaterialTheme.colorScheme.primary
    )

    rows.forEachIndexed { idx, (need, req, tc) ->
        val key = "rtm_row_$idx"
        val verified = labData[key] == "1"
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (verified) BadgeEmerald.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(0.8.dp, if (verified) BadgeEmerald else MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onSaveLabEntry(key, if (verified) "0" else "1") }
                .testTag("rtm_trace_$idx")
        ) {
            Row(
                modifier = Modifier.padding(11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (verified) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (verified) BadgeEmerald else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = need, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    Text(text = "↳ $req", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                    Text(text = "↳ $tc", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// 6. INTERACTIVE FORCE FIELD SLIDERS WITH ANIMATED TUG-OF-WAR METER
@Composable
private fun ForceFieldLab(
    labData: Map<String, String>,
    onSaveLabEntry: (String, String) -> Unit
) {
    var d1 by remember { mutableFloatStateOf(labData["ff_d1"]?.toFloatOrNull() ?: 5f) }
    var d2 by remember { mutableFloatStateOf(labData["ff_d2"]?.toFloatOrNull() ?: 4f) }
    var d3 by remember { mutableFloatStateOf(labData["ff_d3"]?.toFloatOrNull() ?: 4f) }
    var r1 by remember { mutableFloatStateOf(labData["ff_r1"]?.toFloatOrNull() ?: 4f) }
    var r2 by remember { mutableFloatStateOf(labData["ff_r2"]?.toFloatOrNull() ?: 4f) }
    var r3 by remember { mutableFloatStateOf(labData["ff_r3"]?.toFloatOrNull() ?: 3f) }

    val drivingTotal = d1.roundToInt() + d2.roundToInt() + d3.roundToInt()
    val restrainingTotal = r1.roundToInt() + r2.roundToInt() + r3.roundToInt()
    val netScore = drivingTotal - restrainingTotal
    val targetBalance = (drivingTotal.toFloat() / (drivingTotal + restrainingTotal).coerceAtLeast(1).toFloat()).coerceIn(0.1f, 0.9f)
    val animatedBalance by animateFloatAsState(
        targetValue = targetBalance,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "force_field_tug_of_war"
    )

    LabSectionHeader(
        icon = Icons.Rounded.Balance,
        title = stringResource(R.string.lab_force_field_title),
        subtitle = "Slide each Driving vs. Restraining force (1–5) to stress-test change readiness.",
        accent = BadgeEmerald
    )

    // Animated Tug-of-War Balance Meter
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Driving: $drivingTotal",
                    style = MaterialTheme.typography.labelLarge,
                    color = BadgeEmerald,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (netScore >= 0) BadgeEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = if (netScore >= 0) "Net +$netScore (Favorable)" else "Net $netScore (Blocked)",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (netScore >= 0) BadgeEmerald else MaterialTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "Restraining: $restrainingTotal",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            }
            LinearProgressIndicator(
                progress = { animatedBalance },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = BadgeEmerald,
                trackColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                strokeCap = StrokeCap.Round
            )
            Text(
                text = "BA Tip: Force Field scores (e.g., 13 vs. 11 = +2) are illustrative discussion tools—never treat them as formal project approval without mitigating restraining forces.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    ForceSliderRow("Driving · Revenue & conversion recovery", d1, BadgeEmerald) {
        d1 = it; onSaveLabEntry("ff_d1", it.roundToInt().toString())
    }
    ForceSliderRow("Driving · Fewer complaints & trust gain", d2, BadgeEmerald) {
        d2 = it; onSaveLabEntry("ff_d2", it.roundToInt().toString())
    }
    ForceSliderRow("Driving · Peak-season scalability", d3, BadgeEmerald) {
        d3 = it; onSaveLabEntry("ff_d3", it.roundToInt().toString())
    }
    ForceSliderRow("Restraining · Delivery & integration risk", r1, MaterialTheme.colorScheme.error) {
        r1 = it; onSaveLabEntry("ff_r1", it.roundToInt().toString())
    }
    ForceSliderRow("Restraining · Legacy tech & compliance effort", r2, MaterialTheme.colorScheme.error) {
        r2 = it; onSaveLabEntry("ff_r2", it.roundToInt().toString())
    }
    ForceSliderRow("Restraining · Support SOP retraining load", r3, MaterialTheme.colorScheme.error) {
        r3 = it; onSaveLabEntry("ff_r3", it.roundToInt().toString())
    }
}

@Composable
private fun ForceSliderRow(
    label: String,
    value: Float,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${value.roundToInt()} / 5",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 1f..5f,
            steps = 3,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent
            ),
            modifier = Modifier.height(34.dp)
        )
    }
}

// 7. LIVE ROI & FINANCE CAUTION CALCULATOR
@Composable
private fun RoiFinanceLab(project: BAProject) {
    val tier = project.difficultyTier.coerceIn(1, 5)
    var dailyRevK by remember(project.id) { mutableFloatStateOf((15 + tier * 8).toFloat().coerceAtMost(50f)) }
    var marginPct by remember(project.id) { mutableFloatStateOf(15f) }
    var totalCostK by remember(project.id) { mutableFloatStateOf((45 + tier * 25).toFloat().coerceAtMost(260f)) }

    val monthlyRevK = dailyRevK * 30f
    val naiveSprintCostK = 15f
    val naiveRoiPct = (((monthlyRevK - naiveSprintCostK) / naiveSprintCostK) * 100f).roundToInt()

    val monthlyNetProfitK = monthlyRevK * (marginPct / 100f)
    val realisticRoiPct = (((monthlyNetProfitK - totalCostK) / totalCostK.coerceAtLeast(1f)) * 100f).roundToInt()
    val paybackDays = if (monthlyNetProfitK > 0.1f) ((totalCostK / (monthlyNetProfitK / 30f))).roundToInt() else 999

    LabSectionHeader(
        icon = Icons.Rounded.Calculate,
        title = stringResource(R.string.lab_roi_title),
        subtitle = "Compare naive revenue math against Finance-validated profit margin & full TCO!",
        accent = BadgeAmber
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("NAIVE REVENUE ROI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.Bold)
                Text("%,d%%".format(naiveRoiPct), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.ExtraBold)
                Text("Ignores margin & full TCO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = BadgeEmerald.copy(alpha = 0.14f),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("FINANCE NET ROI (30D)", style = MaterialTheme.typography.labelSmall, color = BadgeEmerald, fontWeight = FontWeight.Bold)
                Text("${if (realisticRoiPct >= 0) "+" else ""}$realisticRoiPct%", style = MaterialTheme.typography.titleLarge, color = BadgeEmerald, fontWeight = FontWeight.ExtraBold)
                Text("Payback: ~$paybackDays days", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    ForceSliderRow("Assumed Daily Recovered Revenue ($${dailyRevK.roundToInt()}k)", dailyRevK / 10f, MaterialTheme.colorScheme.primary) {
        dailyRevK = (it * 10f).coerceIn(10f, 50f)
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("True Profit Margin (validate with Finance)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
            Text("${marginPct.roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = BadgeEmerald, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = marginPct,
            onValueChange = { marginPct = it },
            valueRange = 5f..40f,
            modifier = Modifier.height(34.dp)
        )
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Full Delivery + Testing + Ops Cost (TCO)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
            Text("$${totalCostK.roundToInt()}k", style = MaterialTheme.typography.labelSmall, color = BadgeAmber, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = totalCostK,
            onValueChange = { totalCostK = it },
            valueRange = 30f..300f,
            modifier = Modifier.height(34.dp)
        )
    }
}

// 8. INTERACTIVE AS-IS -> TO-BE BPMN BOTTLENECK MAP
@Composable
private fun BpmnBottleneckLab(project: BAProject) {
    val nodes = remember(project.id) { BALifecycleEngine.bpmnNodesFor(project) }
    var showToBe by remember(project.id) { mutableStateOf(false) }
    var inspectedNode by remember(project.id) { mutableIntStateOf(2) }

    LabSectionHeader(
        icon = Icons.Rounded.AccountTree,
        title = stringResource(R.string.lab_bpmn_title),
        subtitle = "Toggle As-Is vs. To-Be BPMN 2.0 and tap bottleneck nodes to inspect the redesign.",
        accent = MaterialTheme.colorScheme.primary
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(false to "As-Is (Current Pain)", true to "To-Be (Async BPMN)").forEach { (isToBeTab, label) ->
            val selected = showToBe == isToBeTab
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showToBe = isToBeTab }
                    .testTag(if (isToBeTab) "bpmn_toggle_tobe" else "bpmn_toggle_asis")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    AnimatedContent(
        targetState = showToBe,
        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
        label = "bpmn_mode_transition"
    ) { isToBe ->
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            nodes.forEachIndexed { idx, node ->
                val isSelected = idx == inspectedNode
                val borderCol = when {
                    !isToBe && node.isBottleneck -> MaterialTheme.colorScheme.error
                    isToBe && node.isBottleneck -> BadgeEmerald
                    isSelected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(if (node.isBottleneck || isSelected) 1.2.dp else 0.5.dp, borderCol),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { inspectedNode = idx }
                        .testTag("bpmn_node_${node.stepNumber}")
                ) {
                    Column(
                        modifier = Modifier.padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(borderCol.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${node.stepNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = borderCol,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = if (isToBe) node.toBeUpgrade else node.asIsTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (node.isBottleneck) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (node.isBottleneck) {
                                Icon(
                                    imageVector = if (isToBe) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = if (isToBe) BadgeEmerald else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        AnimatedVisibility(visible = isSelected) {
                            Text(
                                text = if (isToBe) {
                                    "To-Be Safeguard: ${node.toBeUpgrade}"
                                } else {
                                    "As-Is Finding: ${node.bottleneckNote}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isToBe) BadgeEmerald else MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(start = 32.dp, top = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// 9. UAT PASS / DEFECT TRIAGE RUNNER
@Composable
private fun UatDefectTriageLab(
    project: BAProject,
    labData: Map<String, String>,
    onSaveLabEntry: (String, String) -> Unit
) {
    val cases = remember(project.id) { BALifecycleEngine.uatCasesFor(project) }

    LabSectionHeader(
        icon = Icons.Rounded.BugReport,
        title = stringResource(R.string.lab_uat_title),
        subtitle = "Review each UAT execution result: tap PASS or LOG DEFECT based on Acceptance Criteria.",
        accent = BadgeAmber
    )

    cases.forEach { uat ->
        val decision = labData[uat.id]
        val expected = if (uat.shouldFailAndLogDefect) "DEFECT" else "PASS"
        val isCorrect = decision == expected

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(
                width = 0.8.dp,
                color = when {
                    decision == null -> MaterialTheme.colorScheme.outlineVariant
                    isCorrect -> BadgeEmerald
                    else -> MaterialTheme.colorScheme.error
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = uat.scenario,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Expected: ${uat.expectedOutcome}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Observed: ${uat.observedOutcome}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PASS" to "Mark PASS", "DEFECT" to "Log Defect").forEach { (code, label) ->
                        val selected = decision == code
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                selected && code == expected -> BadgeEmerald
                                selected -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSaveLabEntry(uat.id, code) }
                                .testTag("uat_${uat.id}_${code.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                AnimatedVisibility(visible = decision != null) {
                    Text(
                        text = uat.defectGuidance,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCorrect) BadgeEmerald else MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// 10. ADKAR READINESS + OLD VS. NEW SOP SWITCHER
@Composable
private fun AdkarSopLab(
    labData: Map<String, String>,
    onSaveLabEntry: (String, String) -> Unit
) {
    val adkarSteps = remember {
        listOf(
            "A" to "Awareness · Explain why legacy workflow caused timeouts & support load",
            "D" to "Desire · Show fewer escalations & cleaner status lookup for frontline staff",
            "K" to "Knowledge · Train Support & Ops on Pending / Successful / Failed SOPs",
            "A2" to "Ability · Practice real ticket lookup with transaction references before go-live",
            "R" to "Reinforcement · Track complaint drop & reward SOP adherence post-launch"
        )
    }
    var showNewSop by remember { mutableStateOf(true) }
    val checkedCount = adkarSteps.count { (code, _) -> labData["adkar_$code"] == "1" }
    val progress by animateFloatAsState(
        targetValue = checkedCount.toFloat() / adkarSteps.size.toFloat(),
        animationSpec = tween(350),
        label = "adkar_progress"
    )

    LabSectionHeader(
        icon = Icons.Rounded.SwapHoriz,
        title = stringResource(R.string.lab_adkar_title),
        subtitle = "Check off all 5 ADKAR pillars ($checkedCount/5) and compare Old vs. New Support SOP.",
        accent = BadgeEmerald
    )

    LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(RoundedCornerShape(999.dp)),
        color = BadgeEmerald,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        strokeCap = StrokeCap.Round
    )

    adkarSteps.forEach { (code, text) ->
        val done = labData["adkar_$code"] == "1"
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (done) BadgeEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(0.6.dp, if (done) BadgeEmerald else MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onSaveLabEntry("adkar_$code", if (done) "0" else "1") }
                .testTag("adkar_toggle_$code")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (done) BadgeEmerald else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(18.dp)
                )
                Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }

    // Old vs. New SOP Switcher
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(false to "Old SOP (Legacy)", true to "New SOP (Async)").forEach { (isNew, label) ->
            val selected = showNewSop == isNew
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showNewSop = isNew }
                    .testTag(if (isNew) "sop_new_tab" else "sop_old_tab")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!showNewSop) {
                Text("Legacy Support Handling:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                Text("• Customer reports timeout -> Support manually hunts logs & asks customer to try paying again -> risks duplicate charge!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            } else {
                Text("New Authoritative Status SOP:", style = MaterialTheme.typography.labelMedium, color = BadgeEmerald, fontWeight = FontWeight.Bold)
                Text("• Pending: Advise wait—NEVER tell customer to repay before final status.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                Text("• Successful: Confirm payment & booking reference separately.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                Text("• Failed: Share clear approved retry/support path without duplicate charge.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

// 11. ANIMATED POST-LAUNCH KPI BEFORE/AFTER VISUALIZER
@Composable
private fun PostLaunchKpiLab(project: BAProject) {
    val kpis = remember(project.id) { BALifecycleEngine.kpiDeltasFor(project) }
    var showAfter by remember(project.id) { mutableStateOf(true) }

    LabSectionHeader(
        icon = Icons.Rounded.AutoGraph,
        title = stringResource(R.string.lab_kpi_title),
        subtitle = "Switch Before Baseline vs. Post-Launch to animate real business value gains.",
        accent = BadgeEmerald
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(false to "Before Baseline", true to "Post-Launch Target").forEach { (isAfter, label) ->
            val selected = showAfter == isAfter
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) BadgeEmerald else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showAfter = isAfter }
                    .testTag(if (isAfter) "kpi_after_tab" else "kpi_before_tab")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        kpis.forEachIndexed { idx, item ->
            val animatedVal by animateFloatAsState(
                targetValue = if (showAfter) item.afterFraction else item.beforeFraction,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
                label = "kpi_bar_$idx"
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.metricName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (showAfter) item.afterLabel else item.beforeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (showAfter) BadgeEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                            if (showAfter) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = BadgeEmerald.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = item.improvementBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BadgeEmerald,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { animatedVal.coerceIn(0.04f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = if (showAfter) BadgeEmerald else MaterialTheme.colorScheme.outline,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }
    }

    Text(
        text = "BA Benefit Realisation Caution: Always review KPIs alongside seasonality, promotions, and operational changes—and assign a named Benefits Owner!",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

// 12. INTERACTIVE CHECKLIST ARTIFACT LAB
@Composable
private fun ChecklistArtifactLab(
    step: BALifecycleStep,
    labData: Map<String, String>,
    onSaveLabEntry: (String, String) -> Unit
) {
    val items = step.labChecklistItems
    val doneCount = items.indices.count { idx -> labData["chk_${step.id}_$idx"] == "1" }
    val progress by animateFloatAsState(
        targetValue = if (items.isEmpty()) 1f else doneCount.toFloat() / items.size.toFloat(),
        animationSpec = tween(320),
        label = "checklist_progress_${step.id}"
    )

    LabSectionHeader(
        icon = Icons.Rounded.FactCheck,
        title = "Hands-On Deliverable Checklist ($doneCount/${items.size})",
        subtitle = "Tap each real-company BA checkpoint as you verify or prepare it for ${step.deliverableOutput}.",
        accent = MaterialTheme.colorScheme.primary
    )

    LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp)),
        color = BadgeEmerald,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        strokeCap = StrokeCap.Round
    )

    items.forEachIndexed { idx, itemText ->
        val key = "chk_${step.id}_$idx"
        val checked = labData[key] == "1"
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (checked) BadgeEmerald.copy(alpha = 0.11f) else MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(0.6.dp, if (checked) BadgeEmerald else MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onSaveLabEntry(key, if (checked) "0" else "1") }
                .testTag("lab_check_${step.id}_$idx")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Icon(
                    imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (checked) BadgeEmerald else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = itemText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
