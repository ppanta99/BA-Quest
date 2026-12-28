package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GuidedTravelPhase4Engine
import com.example.data.model.TravelKanbanColumn
import com.example.ui.theme.BadgeEmerald
import com.example.viewmodel.GuidedTravelCaseController

/**
 * Isolated offline Travel Case board rendered inside the existing KanbanScreen tab.
 * NEVER mixes cards with any standard BAProject's userStories.
 * Moving a card alone NEVER counts as a passed test.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TravelKanbanBoardView(
    controller: GuidedTravelCaseController,
    onOpenTravelCase: () -> Unit,
    modifier: Modifier = Modifier
) {
    val current by controller.state.collectAsState()
    val pkg = current.travelCase
    val progress = current.progress
    var selectedColumn by remember { mutableStateOf(TravelKanbanColumn.BACKLOG) }

    val cards = progress.deliveryCards.filter { it.columnEnum() == selectedColumn }

    LazyColumn(
        modifier = modifier.fillMaxSize().widthIn(max = 760.dp).testTag("travel_kanban_board"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "travel_kanban_header") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${pkg?.company?.name ?: "Travel Case"} · Scope v${progress.approvedScopeVersion} (Isolated Offline Board)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    current.nextTask?.let { nt ->
                        Text("${nt.stageLabel}: ${nt.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = "Required for ${selectedColumn.label}: ${selectedColumn.requiredEvidenceHint}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onOpenTravelCase,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("travel_kanban_open_case_button")
                    ) {
                        Text("Open CR1 / UAT / Benefits Workspace")
                    }
                }
            }
        }

        current.feedbackMessage?.let { msg ->
            item(key = "travel_kanban_feedback") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = controller::dismissFeedbackMessage, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("OK")
                        }
                    }
                }
            }
        }

        item(key = "travel_kanban_columns") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                items(TravelKanbanColumn.entries) { col ->
                    val count = progress.deliveryCards.count { it.columnEnum() == col }
                    FilterChip(
                        selected = selectedColumn == col,
                        onClick = { selectedColumn = col },
                        label = { Text("${col.label} ($count)") },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("travel_kanban_col_${col.name.lowercase()}")
                    )
                }
            }
        }

        if (cards.isEmpty()) {
            item(key = "travel_kanban_empty") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No Travel Case cards in ${selectedColumn.label}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(cards, key = { it.requirementId }) { card ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(
                        width = if (card.reopenedByChangeId != null) 1.dp else 0.75.dp,
                        color = if (card.columnEnum() == TravelKanbanColumn.DONE) BadgeEmerald else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("travel_kanban_card_${card.requirementId.lowercase()}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "${card.requirementId} · ${card.title} (${card.points} pts)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text("v${card.versionIntroduced}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        if (card.reopenedByChangeId != null) {
                            Text(
                                text = "Reopened by ${card.reopenedByChangeId} — verify updated requirements & linked tests.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Linked UAT checks: ${card.linkedTestIds.ifEmpty { listOf("None") }.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = card.evidenceNote,
                            onValueChange = { controller.updateDeliveryCardEvidenceNote(card.requirementId, it) },
                            label = { Text("Build / check evidence note (required before Testing / UAT)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            TravelKanbanColumn.entries.filter { it != card.columnEnum() }.forEach { target ->
                                val preview = GuidedTravelPhase4Engine.validateKanbanMove(card, target, progress)
                                if (target == TravelKanbanColumn.DONE) {
                                    Button(
                                        onClick = { controller.moveDeliveryCard(card.requirementId, target) },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("travel_move_${card.requirementId.lowercase()}_${target.name.lowercase()}")
                                    ) {
                                        Text(if (preview.isAllowed) "Move → ${target.label}" else "Done (check gate)")
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { controller.moveDeliveryCard(card.requirementId, target) },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("travel_move_${card.requirementId.lowercase()}_${target.name.lowercase()}")
                                    ) {
                                        Text("→ ${target.label}")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
