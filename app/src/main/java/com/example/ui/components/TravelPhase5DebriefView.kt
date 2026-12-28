package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GuidedTravelPhase5Engine
import com.example.data.model.TravelCasePackage
import com.example.data.model.TravelCaseUserProgress
import com.example.data.model.TravelIndependenceStatus
import com.example.data.model.TravelRubricCheckResult
import com.example.data.model.TravelRubricScore
import com.example.data.model.TravelSelfReviewChoice
import com.example.ui.theme.BadgeEmerald
import com.example.viewmodel.GuidedTravelCaseController

/**
 * Phase 5 — Project Debrief & 8-Check Skills Assessment (internal activeStage = 9, inside visible Stage 5).
 *
 * Keeps Skills Practised, Delivery Accepted/Blocked, and Business Targets Met strictly separate.
 * Never uses XP, quizzes, or badges as proof of skill or business value.
 */
@Composable
fun TravelPhase5DebriefView(
    pkg: TravelCasePackage,
    progress: TravelCaseUserProgress,
    controller: GuidedTravelCaseController,
    onOpenFollowUp: () -> Unit,
    onOpenTransfer: (String) -> Unit
) {
    val debrief = remember(pkg.id, progress) {
        GuidedTravelPhase5Engine.evaluateDebrief(pkg, progress)
    }
    val expandedPillars = remember {
        mutableStateMapOf("P1" to true, "P2" to false, "P3" to false, "P4" to false)
    }
    val pillarGroups = remember(debrief.checks) {
        debrief.checks.groupBy { it.pillarId }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.testTag("travel_phase5_debrief_view")
    ) {
        // Header + 1 Strength / 1 Gap / 1 Recommended Practice Task
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Assessment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Project Debrief · ${pkg.company.name}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "This debrief separates your practised skills, delivery governance outcome, and business targets. XP and badges are never used as proof of competence.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(debrief.strengthHeadline, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = BadgeEmerald)
                        Text(debrief.gapHeadline, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "Recommended next practice: ${debrief.recommendedPracticeTask}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Button(
                    onClick = { onOpenTransfer(debrief.recommendedPillarId) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("debrief_open_transfer_button")
                ) {
                    Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Practice Recommended Skill in Transfer Diagnostic")
                }
            }
        }

        // Three strictly separate outcome cards
        OutcomeSummaryCard(
            title = "1. Skills Practised (${debrief.assessedCount}/${debrief.totalChecks} checks assessed)",
            subtitle = if (debrief.isCompleteAssessment) {
                "All 8 rubric checks have recorded evidence."
            } else {
                "Partial assessment — unassessed checks are shown as 'Not assessed', never as 0."
            },
            detail = if (!progress.recordHasIndependenceMetadata) {
                "Notice: This older save lacks attempt/hint history, so independence is shown as 'Independence not recorded'."
            } else {
                "Scale: 0 = missing or unsafe · 1 = partial or supported · 2 = independently demonstrated with evidence."
            },
            isPositive = debrief.isCompleteAssessment,
            testTag = "debrief_outcome_skills"
        )

        OutcomeSummaryCard(
            title = "2. ${debrief.deliveryOutcomeTitle}",
            subtitle = "Governance decision attributed to ${pkg.delivery.businessAcceptanceOwner} (Travel Operations Lead).",
            detail = debrief.deliveryOutcomeDetail,
            isPositive = progress.businessAcceptanceSigned,
            testTag = "debrief_outcome_delivery"
        )

        OutcomeSummaryCard(
            title = "3. ${debrief.businessOutcomeTitle}",
            subtitle = debrief.businessOutcomeDetail,
            detail = "${debrief.whyAbandonmentMissed}\n${debrief.causationCaution}",
            isPositive = false,
            testTag = "debrief_outcome_business"
        )

        // Same-project follow-up shortcut card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Same-Project Follow-Up", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(debrief.followUpSummary, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(
                    onClick = onOpenFollowUp,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("debrief_open_followup_button")
                ) {
                    Text(if (progress.followUpOpened) "View / Edit Follow-Up on ${pkg.id}" else "Open Follow-Up on ${pkg.id}")
                }
            }
        }

        // Expandable 4-pillar rubric accordion (2 checks per area = 8 checks total)
        Text(
            text = "Evidence-Based Rubric (4 Areas · 8 Checks)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        listOf("P1", "P2", "P3", "P4").forEach { pillarId ->
            val pillarChecks = pillarGroups[pillarId].orEmpty()
            val pillarName = pillarChecks.firstOrNull()?.pillarName ?: pillarId
            val isExpanded = expandedPillars[pillarId] == true
            val pillarAssessed = pillarChecks.count { it.isAssessed }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("debrief_pillar_${pillarId.lowercase()}")
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { expandedPillars[pillarId] = !isExpanded }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "$pillarId · $pillarName",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$pillarAssessed/${pillarChecks.size} checks assessed",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse $pillarName" else "Expand $pillarName"
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(
                            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pillarChecks.forEach { check ->
                                val selectedSelfReview = runCatching {
                                    TravelSelfReviewChoice.valueOf(
                                        progress.selfReviewChoices[check.checkId] ?: TravelSelfReviewChoice.NOT_REVIEWED.name
                                    )
                                }.getOrDefault(TravelSelfReviewChoice.NOT_REVIEWED)

                                RubricCheckCard(
                                    check = check,
                                    selectedSelfReview = selectedSelfReview,
                                    onSelectSelfReview = { choice ->
                                        controller.setSelfReviewChoice(check.checkId, choice)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Privacy-safe Portfolio Summary preview, copy & save
        TravelPhase5PortfolioView(
            pkg = pkg,
            progress = progress,
            debrief = debrief,
            onPortfolioSaved = controller::recordPortfolioSaved
        )
    }
}

@Composable
private fun OutcomeSummaryCard(
    title: String,
    subtitle: String,
    detail: String,
    isPositive: Boolean,
    testTag: String
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(
            width = 0.75.dp,
            color = if (isPositive) BadgeEmerald else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = when {
                    isPositive -> Icons.Rounded.CheckCircle
                    testTag.endsWith("business") -> Icons.Rounded.WarningAmber
                    else -> Icons.Rounded.Info
                },
                contentDescription = null,
                tint = when {
                    isPositive -> BadgeEmerald
                    testTag.endsWith("business") -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RubricCheckCard(
    check: TravelRubricCheckResult,
    selectedSelfReview: TravelSelfReviewChoice,
    onSelectSelfReview: (TravelSelfReviewChoice) -> Unit
) {
    val badgeColor = when (check.score) {
        TravelRubricScore.TWO -> BadgeEmerald
        TravelRubricScore.ONE -> MaterialTheme.colorScheme.primary
        TravelRubricScore.ZERO -> MaterialTheme.colorScheme.error
        TravelRubricScore.NOT_ASSESSED -> MaterialTheme.colorScheme.outline
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, badgeColor.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth().testTag("rubric_check_${check.checkId.lowercase()}")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "${check.checkId} · ${check.criterion}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(shape = RoundedCornerShape(6.dp), color = badgeColor.copy(alpha = 0.14f)) {
                    Text(
                        text = check.score.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (check.independenceStatus == TravelIndependenceStatus.NOT_RECORDED) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    }
                ) {
                    Text(
                        text = check.independenceStatus.label,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Text("What you did: ${check.learnerAction}", style = MaterialTheme.typography.bodySmall)
            Text("Evidence: ${check.supportingEvidence}", style = MaterialTheme.typography.bodySmall)
            Text("Why: ${check.whyResult}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Text("First attempt: ${check.firstAttemptNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Support used: ${check.assistanceUsed}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Later revision: ${check.revisionNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = "Separate self-review (not auto-scored): ${check.selfReviewPrompt}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    SelfReviewChip(
                        choice = TravelSelfReviewChoice.MET_WITH_EVIDENCE,
                        label = "Clear & evidenced",
                        selected = selectedSelfReview == TravelSelfReviewChoice.MET_WITH_EVIDENCE,
                        onClick = { onSelectSelfReview(TravelSelfReviewChoice.MET_WITH_EVIDENCE) }
                    )
                }
                item {
                    SelfReviewChip(
                        choice = TravelSelfReviewChoice.PARTIAL,
                        label = "Partly clear",
                        selected = selectedSelfReview == TravelSelfReviewChoice.PARTIAL,
                        onClick = { onSelectSelfReview(TravelSelfReviewChoice.PARTIAL) }
                    )
                }
                item {
                    SelfReviewChip(
                        choice = TravelSelfReviewChoice.NEEDS_WORK,
                        label = "Needs revision",
                        selected = selectedSelfReview == TravelSelfReviewChoice.NEEDS_WORK,
                        onClick = { onSelectSelfReview(TravelSelfReviewChoice.NEEDS_WORK) }
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "In a real BA role: ${check.realBaRoleMeaning}",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}

@Composable
private fun SelfReviewChip(
    choice: TravelSelfReviewChoice,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        modifier = Modifier.heightIn(min = 48.dp).testTag("self_review_${choice.name.lowercase()}")
    )
}
