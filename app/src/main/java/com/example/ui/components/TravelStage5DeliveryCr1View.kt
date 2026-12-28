package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChangeCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ViewKanban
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
import com.example.data.model.TravelCasePackage
import com.example.data.model.TravelCaseUserProgress
import com.example.data.model.TravelChangeRecommendation
import com.example.data.model.TravelSponsorDecision
import com.example.ui.theme.BadgeEmerald
import com.example.viewmodel.GuidedTravelCaseController

/**
 * Phase 4 — Delivery Kanban shortcut & Change Request CR1 Governance view (activeStage = 6).
 *
 * Enforces:
 * - Learner writes recommendation & reasoning BEFORE options/evidence checklist unlock.
 * - E04 & E05 inspection required; R1, R3, R4 affected; R2 untouched unless dependency noted.
 * - Unsafe instant confirmation / premature capture can NEVER be approved.
 * - Delivery approach switch advice requires an explicit decision (never auto-switches).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TravelStage5DeliveryCr1View(
    pkg: TravelCasePackage,
    progress: TravelCaseUserProgress,
    controller: GuidedTravelCaseController,
    onOpenSharedKanban: () -> Unit,
    onContinueToUat: () -> Unit
) {
    val cr = pkg.change
    val e04 = remember(pkg.id) { pkg.evidence.firstOrNull { it.id == "E04" } }
    val e05 = remember(pkg.id) { pkg.evidence.firstOrNull { it.id == "E05" } }
    val selectedRec = remember(progress.cr1InitialRecommendation) {
        runCatching { TravelChangeRecommendation.valueOf(progress.cr1InitialRecommendation) }
            .getOrDefault(TravelChangeRecommendation.UNDECIDED)
    }
    val switchAdvice = remember(progress.deliveryApproach, progress.approachSwitchDecisionMade) {
        if (!progress.approachSwitchDecisionMade) GuidedTravelPhase4Engine.buildApproachSwitchAdvice(progress) else null
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.testTag("travel_stage5_cr1_view")
    ) {
        // Shared Kanban Board link (strictly isolated from any standard project)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.ViewKanban, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text("Delivery Board · Scope v${progress.approvedScopeVersion}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "This travel case reuses the main Kanban tab in an isolated offline board (Backlog, In Progress, Testing / UAT, Done). Moving a card never counts as a passed test.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onOpenSharedKanban,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("travel_open_shared_kanban_button")
                ) {
                    Icon(Icons.Rounded.ViewKanban, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Travel Case on Kanban Tab (${progress.deliveryCards.size} cards)")
                }
            }
        }

        // Optional explicit Delivery Approach Switch Advice (NEVER auto-switches)
        switchAdvice?.let { advice ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Evidence Check: Delivery Approach (${advice.currentApproach.label} → ${advice.suggestedApproach.label}?)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(advice.explanation, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "Your methodology will NOT change automatically. Make an explicit decision:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { controller.respondToApproachSwitchAdvice(switchToHybrid = false) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("travel_keep_approach_button")
                        ) {
                            Text("Keep ${advice.currentApproach.label}")
                        }
                        Button(
                            onClick = { controller.respondToApproachSwitchAdvice(switchToHybrid = true) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("travel_switch_hybrid_button")
                        ) {
                            Text("Switch to Hybrid")
                        }
                    }
                }
            }
        }

        // Change Request CR1 — Recommendation & Reasoning FIRST before options
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.ChangeCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Text(
                        text = "Change Request ${cr?.id ?: "CR1"} · From ${cr?.from ?: "Travel Operations Lead"}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Request: \"${cr?.request ?: "Confirm immediately at payment, before the vehicle and guide are allocated."}\"",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Text(
                    text = "Step 1 — State your recommendation and reasoning BEFORE viewing acceptable paths. Remember: you are the BA, not the approving authority.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TravelChangeRecommendation.entries
                        .filter { it != TravelChangeRecommendation.UNDECIDED }
                        .forEach { rec ->
                            FilterChip(
                                selected = selectedRec == rec,
                                onClick = { controller.setCr1InitialRecommendation(rec) },
                                label = { Text(rec.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("cr1_rec_${rec.name.lowercase()}")
                            )
                        }
                }

                OutlinedTextField(
                    value = progress.cr1InitialReasoning,
                    onValueChange = controller::updateCr1InitialReasoning,
                    label = { Text("Your BA reasoning (why accept, revise, defer, decline or escalate?)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("cr1_initial_reasoning_input")
                )

                if (!progress.cr1OptionsUnlocked) {
                    Button(
                        onClick = controller::unlockCr1Options,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("cr1_unlock_options_button")
                    ) {
                        Text("Submit Initial Reasoning & Review Evidence")
                    }
                } else {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Step 2 — Inspect Evidence E04 & E05", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { controller.markCr1EvidenceInspected("E04") },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cr1_inspect_e04")
                        ) {
                            Text(if ("E04" in progress.cr1InspectedEvidenceIds) "E04 Inspected ✓" else "Inspect E04")
                        }
                        OutlinedButton(
                            onClick = { controller.markCr1EvidenceInspected("E05") },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cr1_inspect_e05")
                        ) {
                            Text(if ("E05" in progress.cr1InspectedEvidenceIds) "E05 Inspected ✓" else "Inspect E05")
                        }
                    }
                    if ("E04" in progress.cr1InspectedEvidenceIds && e04 != null) {
                        Text("E04 (${e04.source}): ${e04.text}", style = MaterialTheme.typography.bodySmall)
                    }
                    if ("E05" in progress.cr1InspectedEvidenceIds && e05 != null) {
                        Text("E05 (${e05.source}): ${e05.text}", style = MaterialTheme.typography.bodySmall)
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Step 3 — Impact & Trade-Off Analysis", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    val affectedLabel = progress.cr1AffectedReqIds.ifEmpty { listOf("R1", "R3", "R4") }.joinToString(", ")
                    Text(
                        text = "Affected requirements: $affectedLabel. R2 (Prefill requests) stays untouched unless you record a genuine dependency below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = progress.cr1R2DependencyNote,
                        onValueChange = controller::updateCr1R2DependencyNote,
                        label = { Text("Optional: genuine R2 dependency (leave blank to keep R2 untouched)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = progress.cr1TradeOffCustomers,
                        onValueChange = { controller.updateCr1TradeOffs(customers = it) },
                        label = { Text("Customer trade-off (reassurance vs misleading confirmation)") },
                        modifier = Modifier.fillMaxWidth().testTag("cr1_tradeoff_customers")
                    )
                    OutlinedTextField(
                        value = progress.cr1TradeOffPaymentRisk,
                        onValueChange = { controller.updateCr1TradeOffs(paymentRisk = it) },
                        label = { Text("Payment risk (authorisation vs premature capture)") },
                        modifier = Modifier.fillMaxWidth().testTag("cr1_tradeoff_payment")
                    )
                    OutlinedTextField(
                        value = progress.cr1TradeOffCost,
                        onValueChange = { controller.updateCr1TradeOffs(cost = it) },
                        label = { Text("Cost / refund & dispute impact") },
                        modifier = Modifier.fillMaxWidth().testTag("cr1_tradeoff_cost")
                    )
                    OutlinedTextField(
                        value = progress.cr1TradeOffCapacity,
                        onValueChange = { controller.updateCr1TradeOffs(capacity = it) },
                        label = { Text("Sprint capacity impact (8-pt limit)") },
                        modifier = Modifier.fillMaxWidth().testTag("cr1_tradeoff_capacity")
                    )
                    OutlinedTextField(
                        value = progress.cr1TradeOffTesting,
                        onValueChange = { controller.updateCr1TradeOffs(testing = it) },
                        label = { Text("Testing / retest impact") },
                        modifier = Modifier.fillMaxWidth().testTag("cr1_tradeoff_testing")
                    )

                    if (selectedRec == TravelChangeRecommendation.REVISE_WITH_SAFE_INTERIM) {
                        OutlinedTextField(
                            value = progress.cr1RevisedProposal,
                            onValueChange = controller::updateCr1RevisedProposal,
                            label = { Text("Revised proposal (e.g. Pending status + next-update time, no capture until both allocated)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("cr1_revised_proposal_input")
                        )
                    }

                    // Reference paths shown ONLY after learner provided initial reasoning
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text("Governance Note (Change Authority)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = pkg.delivery.changeAuthority,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Button(
                        onClick = controller::submitCr1Decision,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("cr1_submit_decision_button")
                    ) {
                        Text("Submit CR1 to Delivery, Finance & Sponsor (+30 XP)")
                    }
                }
            }
        }

        // Audit History (preserves original proposal, estimates, Finance review & Sponsor decision)
        if (progress.cr1DecisionHistory.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(0.75.dp, if (progress.cr1Resolved) BadgeEmerald else MaterialTheme.colorScheme.error)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CR1 Governance Log (${progress.cr1DecisionHistory.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    progress.cr1DecisionHistory.forEach { record ->
                        val dec = runCatching { TravelSponsorDecision.valueOf(record.sponsorDecision) }
                            .getOrDefault(TravelSponsorDecision.PENDING)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("${record.id} · ${dec.label}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text("Original: ${record.originalProposal}", style = MaterialTheme.typography.bodySmall)
                                Text("Your reasoning: ${record.learnerReasoning}", style = MaterialTheme.typography.bodySmall)
                                if (record.revisedProposal.isNotBlank()) {
                                    Text("Revised: ${record.revisedProposal}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Text(record.deliveryEstimate, style = MaterialTheme.typography.labelSmall)
                                Text(record.financeReview, style = MaterialTheme.typography.labelSmall)
                                Text(record.sponsorDecisionNote, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    if (progress.cr1Resolved) {
                        Button(
                            onClick = onContinueToUat,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("cr1_continue_to_uat_button")
                        ) {
                            Text("Continue to UAT T1–T7")
                        }
                    }
                }
            }
        }
    }
}
