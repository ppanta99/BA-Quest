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
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GuidedTravelPhase5Engine
import com.example.data.model.TravelCasePackage
import com.example.data.model.TravelCaseUserProgress
import com.example.data.model.TravelTransferActionChoice
import com.example.ui.theme.BadgeEmerald
import com.example.viewmodel.GuidedTravelCaseController

/**
 * Separate offline Transfer Diagnostic Case: Meadowbrook Outpatient Clinic · SMS Reminder Conflict.
 * Less guidance, conflicting evidence (C01–C03), different industry, strictly separate from the
 * Harbour Trail Travel project and career roadmap. No certification or job-readiness claims.
 */
@Composable
fun TravelPhase5TransferView(
    pkg: TravelCasePackage,
    progress: TravelCaseUserProgress,
    controller: GuidedTravelCaseController,
    onReturnToDebrief: () -> Unit
) {
    val debrief = remember(pkg.id, progress) {
        GuidedTravelPhase5Engine.evaluateDebrief(pkg, progress)
    }
    val comparison = remember(debrief, progress) {
        GuidedTravelPhase5Engine.buildTransferComparison(debrief, progress)
    }
    val selectedChoice = runCatching {
        TravelTransferActionChoice.valueOf(progress.transferChoice)
    }.getOrDefault(TravelTransferActionChoice.UNDECIDED)

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.testTag("travel_phase5_transfer_view")
    ) {
        // Standalone header
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Explore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Separate Transfer Diagnostic Case",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = GuidedTravelPhase5Engine.TRANSFER_CASE_TITLE,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "A different industry with conflicting evidence and less guidance. Kept completely separate from Harbour Trail Travel and the career roadmap. This is practice only — not certification or a job-readiness claim.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (progress.transferTargetPillarId.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    ) {
                        Text(
                            text = "Focus skill from debrief (${progress.transferTargetPillarId}): Apply it first before requesting hints.",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        }

        // Conflicting evidence cards C01–C03
        GuidedTravelPhase5Engine.transferEvidence.forEach { ev ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("transfer_evidence_${ev.id.lowercase()}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${ev.id} · ${ev.source}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(ev.text, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Decision & reasoning before hints
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "What should the BA recommend using C01–C03?",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                TravelTransferActionChoice.entries
                    .filter { it != TravelTransferActionChoice.UNDECIDED }
                    .forEach { option ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selectedChoice == option) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                RadioButton(
                                    selected = selectedChoice == option,
                                    onClick = { controller.setTransferChoice(option) },
                                    modifier = Modifier.testTag("transfer_option_${option.name.lowercase()}")
                                )
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                OutlinedTextField(
                    value = progress.transferReasoning,
                    onValueChange = controller::updateTransferReasoning,
                    label = { Text("Explain your reasoning citing C01, C02 & C03") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("transfer_reasoning_input")
                )

                if (!progress.transferHintsShown) {
                    OutlinedButton(
                        onClick = controller::revealTransferHints,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("transfer_hint_button")
                    ) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("  Show Hint (after your attempt · marks assisted)")
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth().testTag("transfer_hint_box")
                    ) {
                        Text(
                            text = "Hint: Treat C02 privacy restrictions as a hard control, and check C03's wrong mobile numbers before assuming SMS detail solves the 24% no-show rate.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Button(
                    onClick = controller::submitTransferAttempt,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("transfer_submit_button")
                ) {
                    Text("Check Transfer Decision")
                }

                if (progress.transferCompleted) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (progress.transferResultSafe) {
                            BadgeEmerald.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (progress.transferResultSafe) BadgeEmerald else MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("transfer_result_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = if (progress.transferResultSafe) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = if (progress.transferResultSafe) BadgeEmerald else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(progress.transferFeedbackNote, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Assisted vs Independent comparison card — only claims transfer when both have evidence
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(
                width = if (comparison.canCompare) 1.dp else 0.75.dp,
                color = if (comparison.canCompare) BadgeEmerald else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth().testTag("transfer_comparison_card")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                        contentDescription = null,
                        tint = if (comparison.canCompare) BadgeEmerald else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text("Assisted vs Independent Comparison", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Text(comparison.summary, style = MaterialTheme.typography.bodySmall)
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Text("Earlier: ${comparison.earlierAttemptLabel}", style = MaterialTheme.typography.labelSmall)
                Text("Transfer: ${comparison.transferAttemptLabel}", style = MaterialTheme.typography.labelSmall)
            }
        }

        // Junior / Mid / Senior complexity shift (complexity, NOT story count)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().testTag("ba_complexity_guide_card")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text("How Complexity Shifts Across BA Levels", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "Seniority reflects ambiguity, risk, and governance complexity — not the number of stories written. This guide makes no certification or job-readiness claim.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                GuidedTravelPhase5Engine.baLevelComplexities.forEach { level ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(level.level, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(level.complexityFocus, style = MaterialTheme.typography.bodySmall)
                            Text("Example shift: ${level.exampleShift}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onReturnToDebrief,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("transfer_return_debrief_button")
        ) {
            Text("Back to Harbour Trail Travel Debrief")
        }
    }
}
