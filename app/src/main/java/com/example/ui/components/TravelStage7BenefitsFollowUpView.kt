package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GuidedTravelPhase4Engine
import com.example.data.model.TravelCasePackage
import com.example.data.model.TravelCaseUserProgress
import com.example.ui.theme.BadgeEmerald
import com.example.viewmodel.GuidedTravelCaseController

/**
 * Phase 4 — Separate Delivery from Business Value: E10 Pilot Results & Same-Project Follow-Up (activeStage = 8).
 *
 * Strictly hides E10 and pilot metrics until `businessAcceptanceSigned == true`.
 * Learner calculates & interprets M1/M2/M3 BEFORE the comparison table is revealed.
 * Displays: "Delivery accepted · Two of three business targets met."
 */
@Composable
fun TravelStage7BenefitsFollowUpView(
    pkg: TravelCasePackage,
    progress: TravelCaseUserProgress,
    controller: GuidedTravelCaseController,
    onOpenDebrief: () -> Unit = {}
) {
    if (!progress.businessAcceptanceSigned) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().testTag("e10_locked_banner")
        ) {
            Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(22.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Pilot Report (E10) Locked", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Complete UAT T1–T7, resolve T3, and record Travel Operations Lead business acceptance before viewing E10 pilot figures.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        return
    }

    val comparison = remember(pkg.id, progress.businessAcceptanceSigned) {
        GuidedTravelPhase4Engine.computePilotComparison(pkg, progress.businessAcceptanceSigned)
    }
    val e10 = remember(pkg.id) { pkg.evidence.firstOrNull { it.id == "E10" } }
    val stage1To4Xp = GuidedTravelPhase4Engine.stage1To4XpEarned(progress.awardedMilestoneIds)
    val phase4Xp = GuidedTravelPhase4Engine.phase4XpEarned(progress.awardedMilestoneIds)

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.testTag("travel_stage7_benefits_view")
    ) {
        // Unlocked E10 raw extract — learner calculates BEFORE seeing comparison
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text("Evidence E10 · Pilot Report Unlocked", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = e10?.text.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Text(
                    text = "Baseline reference: M1 = 270/1,000 reaching payment without confirmation (ceiling <= 15%). M2 = 48 checks × 5 min/day (ceiling <= 120 min). M3 = 0 duplicates (target = 0).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Calculate and interpret the pilot results in your own words BEFORE viewing the target comparison:",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = progress.learnerM1BaselinePct,
                        onValueChange = { controller.updatePilotCalculation(m1Base = it) },
                        label = { Text("M1 baseline %") },
                        enabled = !progress.pilotComparisonRevealed,
                        modifier = Modifier.weight(1f).testTag("pilot_m1_base_input")
                    )
                    OutlinedTextField(
                        value = progress.learnerM1PilotPct,
                        onValueChange = { controller.updatePilotCalculation(m1Pilot = it) },
                        label = { Text("M1 pilot %") },
                        enabled = !progress.pilotComparisonRevealed,
                        modifier = Modifier.weight(1f).testTag("pilot_m1_pilot_input")
                    )
                }
                OutlinedTextField(
                    value = progress.learnerM1GapPoints,
                    onValueChange = { controller.updatePilotCalculation(m1Gap = it) },
                    label = { Text("Percentage points M1 remains above 15% ceiling") },
                    enabled = !progress.pilotComparisonRevealed,
                    modifier = Modifier.fillMaxWidth().testTag("pilot_m1_gap_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = progress.learnerM2BaselineMins,
                        onValueChange = { controller.updatePilotCalculation(m2Base = it) },
                        label = { Text("M2 base min/day") },
                        enabled = !progress.pilotComparisonRevealed,
                        modifier = Modifier.weight(1f).testTag("pilot_m2_base_input")
                    )
                    OutlinedTextField(
                        value = progress.learnerM2PilotMins,
                        onValueChange = { controller.updatePilotCalculation(m2Pilot = it) },
                        label = { Text("M2 pilot min/day") },
                        enabled = !progress.pilotComparisonRevealed,
                        modifier = Modifier.weight(1f).testTag("pilot_m2_pilot_input")
                    )
                }
                OutlinedTextField(
                    value = progress.learnerM3PilotCount,
                    onValueChange = { controller.updatePilotCalculation(m3Pilot = it) },
                    label = { Text("M3 duplicate confirmed allocations observed") },
                    enabled = !progress.pilotComparisonRevealed,
                    modifier = Modifier.fillMaxWidth().testTag("pilot_m3_pilot_input")
                )
                OutlinedTextField(
                    value = progress.learnerPilotInterpretation,
                    onValueChange = { controller.updatePilotCalculation(interpretation = it) },
                    label = { Text("Your interpretation (what met target, what missed & causation limits)") },
                    enabled = !progress.pilotComparisonRevealed,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("pilot_interpretation_input")
                )

                if (!progress.pilotComparisonRevealed) {
                    Button(
                        onClick = controller::revealPilotComparison,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pilot_reveal_comparison_button")
                    ) {
                        Text("Submit Calculations & Reveal Target Comparison")
                    }
                }
            }
        }

        // Comparison Card — revealed ONLY after learner attempt
        if (progress.pilotComparisonRevealed && comparison != null) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.25.dp, BadgeEmerald),
                modifier = Modifier.fillMaxWidth().testTag("pilot_comparison_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.TrendingUp, contentDescription = null, tint = BadgeEmerald, modifier = Modifier.size(22.dp))
                        Text(
                            text = comparison.headline,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    comparison.rows.forEach { row ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (row.targetMet) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = if (row.targetMet) BadgeEmerald else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${row.id} · ${row.name}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text("${row.baselineDisplay} → ${row.pilotDisplay} (Target ${row.targetDisplay})", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = row.deltaDisplay,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (row.targetMet) BadgeEmerald else MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "Causation & Cash Caution: One simulated pilot does not establish causation or prove cash savings. ${comparison.causationDisclaimer}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onOpenDebrief,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("benefits_view_debrief_button")
                    ) {
                        Text("View my project debrief")
                    }
                }
            }

            // Same-Project Follow-Up Investigation
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().testTag("travel_followup_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Same-Project Follow-Up (${pkg.id})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Keep the accepted release and pilot results intact. Plan a follow-up to explain the remaining 19% payment-page abandonment.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = progress.followUpQuestion,
                        onValueChange = { controller.updateFollowUp(question = it) },
                        label = { Text("Follow-up question to investigate") },
                        enabled = !progress.followUpOpened,
                        modifier = Modifier.fillMaxWidth().testTag("followup_question_input")
                    )
                    OutlinedTextField(
                        value = progress.followUpEvidenceNeeded,
                        onValueChange = { controller.updateFollowUp(evidence = it) },
                        label = { Text("What evidence would explain the remaining abandonment?") },
                        enabled = !progress.followUpOpened,
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("followup_evidence_input")
                    )

                    if (!progress.followUpHintsShown && !progress.followUpOpened) {
                        OutlinedButton(
                            onClick = controller::revealFollowUpHints,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("followup_hint_button")
                        ) {
                            Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("  Show Hint (after your first attempt · marks assisted)")
                        }
                    } else if (progress.followUpHintsShown) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Hints: Segment exits by supplier response times and payment decline reasons; collect a larger follow-up sample.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = progress.followUpOwner,
                        onValueChange = { controller.updateFollowUp(owner = it) },
                        label = { Text("Who should investigate?") },
                        enabled = !progress.followUpOpened,
                        modifier = Modifier.fillMaxWidth().testTag("followup_owner_input")
                    )
                    OutlinedTextField(
                        value = progress.followUpReviewWhen,
                        onValueChange = { controller.updateFollowUp(reviewWhen = it) },
                        label = { Text("When should this be reviewed?") },
                        enabled = !progress.followUpOpened,
                        modifier = Modifier.fillMaxWidth().testTag("followup_review_when_input")
                    )

                    if (!progress.followUpOpened) {
                        Button(
                            onClick = controller::openFollowUpInvestigation,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("followup_open_button")
                        ) {
                            Text("Open Follow-Up on Same Project (+30 XP)")
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BadgeEmerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, BadgeEmerald),
                            modifier = Modifier.fillMaxWidth().testTag("phase4_complete_summary")
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Phase 4 Complete · Accepted Release & Pilot Preserved", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "XP Summary (reported separately): $stage1To4Xp XP from Stages 1–4 · $phase4Xp XP from Phase 4.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Follow-up logged for ${progress.followUpOwner} · Review: ${progress.followUpReviewWhen}.",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
