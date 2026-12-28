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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import com.example.data.model.DeliveryApproachChoice
import com.example.data.model.GuidedTravelPhase4Engine
import com.example.data.model.GuidedTravelStage3Engine
import com.example.data.model.GuidedTravelStage4Engine
import com.example.data.model.TravelCasePackage
import com.example.data.model.TravelCaseUserProgress
import com.example.ui.theme.BadgeEmerald

/**
 * Review & Scope Approval Screen (activeStage = 5).
 * Preserves the Stage 4 review, shows separate XP totals (170 XP Stages 1–4 + Phase 4 XP),
 * and requires explicit simulated Sponsor, Finance & Operations approval before starting delivery.
 * Keeps E10 pilot results strictly hidden.
 */
@Composable
fun TravelPhase3ReviewView(
    pkg: TravelCasePackage,
    progress: TravelCaseUserProgress,
    onEditStage: (Int) -> Unit,
    onOpenEvidenceDrawer: () -> Unit,
    onToggleSponsorApproval: (Boolean) -> Unit = {},
    onToggleFinanceApproval: (Boolean) -> Unit = {},
    onToggleOpsApproval: (Boolean) -> Unit = {},
    onUpdateApprovalNote: (String) -> Unit = {},
    onApproveAndStartDelivery: () -> Unit = {}
) {
    val capacity = remember(pkg.id, progress.selectedSprintRequirementIds) {
        GuidedTravelStage4Engine.calculateCapacity(pkg, progress.selectedSprintRequirementIds)
    }
    val estimate = remember(pkg.id, progress.proposedMinutesSavedPerCheck) {
        GuidedTravelStage3Engine.calculateBenefitEstimate(pkg, progress.proposedMinutesSavedPerCheck)
    }
    val approach = remember(progress.deliveryApproach) {
        runCatching { DeliveryApproachChoice.valueOf(progress.deliveryApproach) }
            .getOrDefault(DeliveryApproachChoice.HYBRID)
    }
    val stage1To4Xp = GuidedTravelPhase4Engine.stage1To4XpEarned(progress.awardedMilestoneIds)
    val phase4Xp = GuidedTravelPhase4Engine.phase4XpEarned(progress.awardedMilestoneIds)

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.testTag("travel_phase3_review_screen")
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = BadgeEmerald.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, BadgeEmerald),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = BadgeEmerald, modifier = Modifier.size(22.dp))
                    Text(
                        text = "Review Ready · $stage1To4Xp XP (Stages 1–4)" +
                            if (phase4Xp > 0) " · +$phase4Xp XP (Phase 4)" else "",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Skills practised: Problem framing, elicitation, As-Is/To-Be process modelling, waiting vs work analysis, measurable requirements, traceability, capacity planning & adaptive governance.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "What this unlocked: Ready to inspect proposed scope, capacity, risks & approvals before starting delivery.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Process Summary (Stage 3)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("As-Is steps preserved: ${progress.asIsSteps.size} (v${progress.asIsVersion})", style = MaterialTheme.typography.bodySmall)
                Text("To-Be steps designed: ${progress.toBeSteps.size} (v${progress.toBeVersion})", style = MaterialTheme.typography.bodySmall)
                Text("Model chosen: ${progress.selectedProcessModel.replace('_', ' ')}", style = MaterialTheme.typography.bodySmall)
                Text("Booking trace (E09): Inspected — 18 min wait vs 5 min staff work (one example, not an average).", style = MaterialTheme.typography.bodySmall)
                estimate?.let {
                    Text("Estimate: ${it.displayLabel} — ${it.disclaimer}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                OutlinedButton(onClick = { onEditStage(3) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Revise Stage 3 Process")
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Proposed Scope, Capacity & Open Risks", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Traceability links: ${progress.traceabilityLinks.size}", style = MaterialTheme.typography.bodySmall)
                Text("Sprint selection: ${progress.selectedSprintRequirementIds.sorted().joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                Text("Capacity: ${capacity.statusLabel}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                Text("Delivery approach: ${approach.label}", style = MaterialTheme.typography.bodySmall)
                Text(
                    text = "Outstanding risks: Legacy supplier API cannot lock inventory in real time (E05); supplier confirms during office hours only (E08); Finance prohibits capture before both allocations (E04).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (progress.decisionHistory.isNotEmpty()) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Revision history preserved: ${progress.decisionHistory.size} recorded decision change(s)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { onEditStage(4) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Revise Stage 4")
                    }
                    OutlinedButton(onClick = onOpenEvidenceDrawer, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Evidence (${progress.notesAndEvidence.size})")
                    }
                }
            }
        }

        // Phase 4: Explicit simulated approval gate BEFORE delivery starts
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("travel_scope_approval_card")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text(
                        text = if (progress.scopeApproved) "Approved Scope v${progress.approvedScopeVersion} Preserved" else "Phase 4 · Explicit Simulated Scope Approval",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "As the BA, you record stakeholder approvals rather than approving unilaterally. Approving freezes Scope v1 separately from later drafts and starts the delivery sprint.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ApprovalCheckRow(
                    label = "Sponsor (${pkg.sponsor.name}): approves scope, sprint goal & trade-offs",
                    checked = progress.sponsorApprovalChecked,
                    onCheckedChange = onToggleSponsorApproval,
                    tag = "travel_approve_sponsor"
                )
                ApprovalCheckRow(
                    label = "Finance Manager (Maya Green): confirms E04 payment control",
                    checked = progress.financeApprovalChecked,
                    onCheckedChange = onToggleFinanceApproval,
                    tag = "travel_approve_finance"
                )
                ApprovalCheckRow(
                    label = "Travel Operations Lead (Asha Patel): confirms acceptance criteria",
                    checked = progress.opsApprovalChecked,
                    onCheckedChange = onToggleOpsApproval,
                    tag = "travel_approve_ops"
                )

                OutlinedTextField(
                    value = progress.scopeApprovalNote,
                    onValueChange = onUpdateApprovalNote,
                    label = { Text("Approval summary note (scope, capacity & open risks)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("travel_approval_note_input")
                )

                if (progress.approvedScopeHistory.isNotEmpty()) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Frozen Approved Versions", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    progress.approvedScopeHistory.forEach { snap ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "v${snap.versionNumber} · ${snap.origin} (${snap.capacityPoints} pts, ${snap.deliveryApproach})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Items: ${snap.approvedRequirementIds.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "Note: ${snap.approvalNote}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onApproveAndStartDelivery,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("travel_approve_scope_button")
                ) {
                    Text(if (progress.scopeApproved && progress.sprintStarted) "Open Delivery & CR1" else "Record Approval & Start Delivery (+20 XP)")
                }
            }
        }

        if (!progress.businessAcceptanceSigned) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Pilot Results (E10) Locked", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = "E10, pilot metrics, and final outcomes stay hidden until UAT T1–T7 (including T3 retest) pass and the Travel Operations Lead signs acceptance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ApprovalCheckRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f).padding(end = 4.dp)
        )
    }
}
