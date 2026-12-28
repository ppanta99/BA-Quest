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
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import com.example.data.model.TravelBaAcceptanceRecommendation
import com.example.data.model.TravelCasePackage
import com.example.data.model.TravelCaseUserProgress
import com.example.data.model.TravelUatDecision
import com.example.ui.theme.BadgeEmerald
import com.example.viewmodel.GuidedTravelCaseController

/**
 * Phase 4 — User Acceptance Testing T1–T7, T3 Blocking Defect & Retest, and Business Acceptance (activeStage = 7).
 * Keeps E10 pilot report strictly hidden until business acceptance is signed.
 */
@Composable
fun TravelStage6UatView(
    pkg: TravelCasePackage,
    progress: TravelCaseUserProgress,
    controller: GuidedTravelCaseController,
    onOpenSharedKanban: () -> Unit,
    onOpenBenefits: () -> Unit
) {
    val acceptanceIssues = remember(pkg.id, progress.uatAttempts, progress.cr1Triggered, progress.cr1Resolved) {
        GuidedTravelPhase4Engine.canSignBusinessAcceptance(pkg, progress)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.testTag("travel_stage6_uat_view")
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.FactCheck, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text("User Acceptance Testing (T1–T7)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "Decide Pass or Fail and explain expected vs actual results before revealing feedback. Moving a card on Kanban never counts as a passed test.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onOpenSharedKanban,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Check Travel Case Cards on Kanban Tab")
                }
            }
        }

        pkg.tests.forEach { test ->
            val attempt = progress.uatAttempts[test.id]
            val selectedDecision = runCatching {
                TravelUatDecision.valueOf(attempt?.learnerDecision ?: TravelUatDecision.UNDECIDED.name)
            }.getOrDefault(TravelUatDecision.UNDECIDED)
            val isBlocking = test.severity.equals("blocking", ignoreCase = true)

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(
                    width = if (isBlocking) 1.25.dp else 0.75.dp,
                    color = when {
                        test.id == "T3" && attempt?.retestVerified == true -> BadgeEmerald
                        isBlocking -> MaterialTheme.colorScheme.error
                        attempt?.feedbackRevealed == true -> BadgeEmerald.copy(alpha = 0.7f)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier.fillMaxWidth().testTag("uat_card_${test.id.lowercase()}")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${test.id} · ${test.requirement}" + if (isBlocking) " · BLOCKING" else "",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isBlocking && attempt?.retestVerified != true) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                        if (attempt?.feedbackRevealed == true) {
                            Icon(
                                imageVector = if (test.id == "T3" && !attempt.retestVerified) Icons.Rounded.Block else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (test.id == "T3" && !attempt.retestVerified) MaterialTheme.colorScheme.error else BadgeEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Text("Scenario: ${test.scenario}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("Expected: ${test.expected}", style = MaterialTheme.typography.bodySmall)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (test.id == "T3") MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Actual (first run): ${test.actual}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(8.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedDecision == TravelUatDecision.PASS,
                            onClick = { controller.setUatDecision(test.id, TravelUatDecision.PASS) },
                            enabled = attempt?.feedbackRevealed != true,
                            label = { Text("Pass") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("uat_pass_${test.id.lowercase()}")
                        )
                        FilterChip(
                            selected = selectedDecision == TravelUatDecision.FAIL,
                            onClick = { controller.setUatDecision(test.id, TravelUatDecision.FAIL) },
                            enabled = attempt?.feedbackRevealed != true,
                            label = { Text("Fail") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("uat_fail_${test.id.lowercase()}")
                        )
                    }

                    OutlinedTextField(
                        value = attempt?.discrepancyExplanation.orEmpty(),
                        onValueChange = { controller.updateUatExplanation(test.id, it) },
                        label = { Text("Explain expected vs actual before checking") },
                        enabled = attempt?.feedbackRevealed != true,
                        modifier = Modifier.fillMaxWidth().testTag("uat_explain_${test.id.lowercase()}")
                    )

                    if (attempt?.feedbackRevealed != true) {
                        Button(
                            onClick = { controller.revealUatFeedback(test.id) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("uat_check_${test.id.lowercase()}")
                        ) {
                            Text("Record Decision & Check ${test.id}")
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = attempt.feedbackNote,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    // Blocking Defect T3: defect report -> correction -> SEPARATE retest (original failure preserved!)
                    if (test.id == "T3" && attempt?.feedbackRevealed == true) {
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "Original failure preserved: \"${test.actual}\" (Acceptance remains blocked until retest passes.)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = attempt.defectReport,
                            onValueChange = controller::updateT3DefectReport,
                            label = { Text("Defect report (cite E04 / R3 payment capture violation)") },
                            enabled = !attempt.retestTriggered,
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("uat_t3_defect_input")
                        )
                        OutlinedTextField(
                            value = attempt.correctionNote,
                            onValueChange = controller::updateT3CorrectionNote,
                            label = { Text("Recorded correction applied by delivery team") },
                            enabled = !attempt.retestTriggered,
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("uat_t3_correction_input")
                        )
                        if (!attempt.retestTriggered) {
                            Button(
                                onClick = controller::triggerT3Retest,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("uat_t3_run_retest_button")
                            ) {
                                Text("Run Separate T3 Retest")
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = BadgeEmerald.copy(alpha = 0.14f),
                                border = BorderStroke(0.75.dp, BadgeEmerald),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Separate Retest Result (run after fix)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text("Actual (retest): ${attempt.retestActual ?: "No funds captured."}", style = MaterialTheme.typography.bodySmall)
                                    if (!attempt.retestVerified) {
                                        Button(
                                            onClick = { controller.verifyT3RetestDecision(TravelUatDecision.PASS) },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("uat_t3_verify_retest_pass")
                                        ) {
                                            Text("Verify T3 Retest Passed")
                                        }
                                    } else {
                                        Text("Retest verified Pass ✓ (original failure remains in audit history).", style = MaterialTheme.typography.labelSmall, color = BadgeEmerald, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Phase 5 Role Clarity: BA Recommendation vs Simulated Business Decision
        val baRec = runCatching {
            TravelBaAcceptanceRecommendation.valueOf(progress.baAcceptanceRecommendation)
        }.getOrDefault(TravelBaAcceptanceRecommendation.UNDECIDED)

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("uat_ba_recommendation_card")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Your Role as BA · Recommendation",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "As the Business Analyst, review the UAT evidence and recommend acceptance or rejection. You advise; the Travel Operations Lead makes the business decision.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = baRec == TravelBaAcceptanceRecommendation.RECOMMEND_ACCEPT,
                        onClick = { controller.setBaAcceptanceRecommendation(TravelBaAcceptanceRecommendation.RECOMMEND_ACCEPT) },
                        label = { Text("Recommend Accept") },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("uat_ba_rec_accept")
                    )
                    FilterChip(
                        selected = baRec == TravelBaAcceptanceRecommendation.RECOMMEND_REJECT,
                        onClick = { controller.setBaAcceptanceRecommendation(TravelBaAcceptanceRecommendation.RECOMMEND_REJECT) },
                        label = { Text("Recommend Reject / Hold") },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("uat_ba_rec_reject")
                    )
                }
                OutlinedTextField(
                    value = progress.baAcceptanceReasoning,
                    onValueChange = controller::updateBaAcceptanceReasoning,
                    label = { Text("Your BA reasoning (evidence, blockers & conditions)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("uat_ba_reasoning_input")
                )
            }
        }

        // Simulated Travel Operations Lead Acceptance Sign-Off
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(1.dp, if (progress.businessAcceptanceSigned) BadgeEmerald else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("uat_business_acceptance_card")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (progress.businessAcceptanceSigned) Icons.Rounded.VerifiedUser else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (progress.businessAcceptanceSigned) BadgeEmerald else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Simulated Business Decision · ${pkg.delivery.businessAcceptanceOwner}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Decision owner: Travel Operations Lead (${pkg.delivery.businessAcceptanceOwner}) — simulated outcome separate from your BA recommendation (${baRec.label}).",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(8.dp)
                    )
                }

                if (acceptanceIssues.isNotEmpty() && !progress.businessAcceptanceSigned) {
                    Text(
                        text = "Blocked (${acceptanceIssues.size} remaining): ${acceptanceIssues.first()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                OutlinedTextField(
                    value = progress.businessAcceptanceNote,
                    onValueChange = controller::updateBusinessAcceptanceNote,
                    label = { Text("Simulated business acceptance note (confirmed checks & conditions)") },
                    enabled = !progress.businessAcceptanceSigned,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("uat_acceptance_note_input")
                )

                if (!progress.businessAcceptanceSigned) {
                    Button(
                        onClick = controller::signBusinessAcceptance,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("uat_sign_acceptance_button")
                    ) {
                        Text("Record Simulated Acceptance & Unlock E10 (+40 XP)")
                    }
                    Text(
                        text = "E10 pilot figures and final outcomes stay hidden until acceptance is signed.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Button(
                        onClick = onOpenBenefits,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("uat_open_benefits_button")
                    ) {
                        Text("Open E10 Pilot Results & Benefits")
                    }
                }
            }
        }
    }
}
