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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.model.GuidedTravelStage3Engine
import com.example.data.model.GuidedTravelStage4Engine
import com.example.data.model.TravelCasePackage
import com.example.data.model.TravelCaseUserProgress
import com.example.ui.theme.BadgeEmerald

/**
 * Clear Phase 3 Review Screen shown after Stage 4 is verified.
 * Explicitly does NOT start delivery, UAT, CR1, or reveal E10 / pilot results.
 */
@Composable
fun TravelPhase3ReviewView(
    pkg: TravelCasePackage,
    progress: TravelCaseUserProgress,
    onEditStage: (Int) -> Unit,
    onOpenEvidenceDrawer: () -> Unit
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
    val totalXpFromCase = buildList {
        if ("travel_s1_discovery" in progress.awardedMilestoneIds) add(30)
        if ("travel_s2_interviews" in progress.awardedMilestoneIds) add(40)
        if ("travel_s3_process" in progress.awardedMilestoneIds) add(45)
        if ("travel_s4_requirements" in progress.awardedMilestoneIds) add(55)
    }.sum()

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
                        text = "Phase 3 Review Ready · $totalXpFromCase XP earned",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Skills practised: Problem framing, elicitation, As-Is/To-Be process modelling, waiting vs work analysis, measurable requirements, traceability, prioritisation, capacity planning & adaptive governance.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "What this unlocked: A verified, evidence-backed requirements and governance baseline ready for stakeholder sign-off.",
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
                Text("Requirements & Scope Summary (Stage 4)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Traceability links: ${progress.traceabilityLinks.size}", style = MaterialTheme.typography.bodySmall)
                Text("Sprint selection: ${progress.selectedSprintRequirementIds.sorted().joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                Text("Capacity: ${capacity.statusLabel}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                Text("Delivery approach: ${approach.label}", style = MaterialTheme.typography.bodySmall)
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

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Delivery Has Not Started", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Change request CR1, UAT testing, pilot results (E10), and final outcomes remain locked until Phase 4 is approved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
