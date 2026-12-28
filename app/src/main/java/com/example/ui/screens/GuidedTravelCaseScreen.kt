package com.example.ui.screens

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.EvidenceEntryType
import com.example.data.model.TravelMilestoneEvent
import com.example.ui.components.TravelEvidenceNotesDrawer
import com.example.ui.components.TravelPhase3ReviewView
import com.example.ui.components.TravelPhase5DebriefView
import com.example.ui.components.TravelPhase5TransferView
import com.example.ui.components.TravelStage1DiscoveryView
import com.example.ui.components.TravelStage2InterviewsView
import com.example.ui.components.TravelStage3ProcessView
import com.example.ui.components.TravelStage4RequirementsView
import com.example.ui.components.TravelStage5DeliveryCr1View
import com.example.ui.components.TravelStage6UatView
import com.example.ui.components.TravelStage7BenefitsFollowUpView
import com.example.ui.theme.BadgeEmerald
import com.example.viewmodel.GuidedTravelCaseController

/**
 * Offline Guided Travel Booking Case workspace (Phase 2: Discovery & Stakeholder Interviews).
 * Uses the validated local JSON asset, stores per-user drafts offline, never uses AI keys,
 * never touches Firestore or the 12-field analysisWorkspace, and hides Stage 3+ evidence/tests/pilot.
 */
@Composable
fun GuidedTravelCaseScreen(
    controller: GuidedTravelCaseController,
    onExitHome: () -> Unit,
    onOpenSharedKanban: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by controller.state.collectAsState()
    var showEvidenceDrawer by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val animationsReduced = remember(context) {
        try {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        } catch (_: Exception) {
            false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val pkg = state.travelCase
        if (!state.hasValidCase || pkg == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = "Case validation error",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "Guided Travel Case Unavailable",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                state.loadErrors.forEach { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(onClick = onExitHome, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Back to Home")
                }
            }
            return@Box
        }

        val progress = state.progress
        val nextTask = state.nextTask

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header card: Project title, offline badge, single Next Task, Evidence & Notes Drawer button
                item(key = "travel_header") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${pkg.company.name} · ${pkg.difficulty}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = BadgeEmerald.copy(alpha = 0.14f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Icon(Icons.Rounded.CloudOff, contentDescription = null, modifier = Modifier.size(12.dp))
                                        Text("Offline · No AI needed", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            Text(
                                text = pkg.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "XP: ${state.stage1To4Xp} (Stages 1–4)" +
                                    if (state.phase4Xp > 0) " · +${state.phase4Xp} (Phase 4)" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            nextTask?.let { task ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Next task (${task.stageLabel}): ${task.title}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (task.whyChanged.isNotBlank()) {
                                            Text(
                                                text = "Why: ${task.whyChanged}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            // Strictly 5 visible project stages (internal IDs 5..10 stay inside Stage 5)
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth().testTag("travel_visible_5_stages_row")
                            ) {
                                item {
                                    FilterChip(
                                        selected = progress.activeStage == 1,
                                        onClick = { controller.setActiveStage(1) },
                                        label = { Text("1. Discovery" + if (progress.stage1Verified) " ✓" else "") },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("travel_tab_stage1")
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = progress.activeStage == 2,
                                        onClick = { controller.setActiveStage(2) },
                                        label = { Text("2. Interviews" + if (progress.stage2Verified) " ✓" else "") },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("travel_tab_stage2")
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = progress.activeStage == 3,
                                        onClick = { controller.setActiveStage(3) },
                                        label = { Text("3. Process" + if (progress.stage3Verified) " ✓" else "") },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("travel_tab_stage3")
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = progress.activeStage == 4,
                                        onClick = { controller.setActiveStage(4) },
                                        label = { Text("4. Requirements" + if (progress.stage4Verified) " ✓" else "") },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("travel_tab_stage4")
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = progress.activeStage >= 5,
                                        onClick = {
                                            val target = when {
                                                progress.activeStage >= 5 -> progress.activeStage
                                                progress.benefitsVerified -> 9
                                                progress.businessAcceptanceSigned -> 8
                                                progress.cr1Resolved -> 7
                                                progress.scopeApproved && progress.sprintStarted -> 6
                                                else -> 5
                                            }
                                            controller.setActiveStage(target)
                                        },
                                        label = { Text("5. Delivery & Value" + if (progress.followUpOpened) " ✓" else "") },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("travel_tab_stage5_group")
                                    )
                                }
                            }
                            if (progress.activeStage >= 5) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("travel_stage5_subtasks_row")
                                ) {
                                    if (progress.stage4Verified) {
                                        item {
                                            FilterChip(
                                                selected = progress.activeStage == 5,
                                                onClick = { controller.setActiveStage(5) },
                                                label = { Text("Review" + if (progress.scopeApproved) " ✓" else "") },
                                                modifier = Modifier.heightIn(min = 48.dp).testTag("travel_tab_stage5")
                                            )
                                        }
                                    }
                                    if (progress.scopeApproved && progress.sprintStarted) {
                                        item {
                                            FilterChip(
                                                selected = progress.activeStage == 6,
                                                onClick = { controller.setActiveStage(6) },
                                                label = { Text("CR1 & Board" + if (progress.cr1Resolved) " ✓" else "") },
                                                modifier = Modifier.heightIn(min = 48.dp).testTag("travel_tab_stage6")
                                            )
                                        }
                                        item {
                                            FilterChip(
                                                selected = progress.activeStage == 7,
                                                onClick = { controller.setActiveStage(7) },
                                                label = { Text("UAT" + if (progress.businessAcceptanceSigned) " ✓" else "") },
                                                modifier = Modifier.heightIn(min = 48.dp).testTag("travel_tab_stage7")
                                            )
                                        }
                                    }
                                    if (progress.businessAcceptanceSigned) {
                                        item {
                                            FilterChip(
                                                selected = progress.activeStage == 8,
                                                onClick = { controller.setActiveStage(8) },
                                                label = { Text("Benefits" + if (progress.followUpOpened) " ✓" else "") },
                                                modifier = Modifier.heightIn(min = 48.dp).testTag("travel_tab_stage8")
                                            )
                                        }
                                    }
                                    item {
                                        FilterChip(
                                            selected = progress.activeStage == 9,
                                            onClick = controller::openProjectDebrief,
                                            label = { Text("Debrief & Portfolio" + if (progress.debriefVisited) " ✓" else "") },
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("travel_tab_stage9_debrief")
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = progress.activeStage == 10,
                                            onClick = { controller.openTransferDiagnostic() },
                                            label = { Text("Transfer Check" + if (progress.transferCompleted) " ✓" else "") },
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("travel_tab_stage10_transfer")
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showEvidenceDrawer = true },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("travel_open_evidence_drawer")
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Evidence (${progress.notesAndEvidence.size})")
                                }
                                TextButton(
                                    onClick = { controller.openTransferDiagnostic() },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("travel_open_diagnostic_shortcut")
                                ) {
                                    Text("Diagnostic")
                                }
                            }
                        }
                    }
                }

                // Inline feedback strip (e.g. trying to jump to Stage 2 before Stage 1)
                state.feedbackMessage?.let { msg ->
                    item(key = "travel_feedback") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = controller::dismissFeedbackMessage, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text("OK")
                                }
                            }
                        }
                    }
                }

                item(key = "travel_stage_${progress.activeStage}") {
                    when (progress.activeStage) {
                        1 -> TravelStage1DiscoveryView(
                            pkg = pkg,
                            progress = progress,
                            lastCheck = state.lastStage1Check,
                            controller = controller,
                            onSaveBaselineFact = { evId, source, text ->
                                controller.addEvidenceNote(
                                    entryType = EvidenceEntryType.FACT,
                                    text = text,
                                    source = source,
                                    questionAsked = "Stage 1 baseline extract",
                                    evidenceId = evId
                                )
                            }
                        )
                        2 -> TravelStage2InterviewsView(
                            pkg = pkg,
                            progress = progress,
                            lastCheck = state.lastStage2Check,
                            controller = controller
                        )
                        3 -> TravelStage3ProcessView(
                            pkg = pkg,
                            progress = progress,
                            lastCheck = state.lastStage3Check,
                            controller = controller
                        )
                        4 -> TravelStage4RequirementsView(
                            pkg = pkg,
                            progress = progress,
                            lastCheck = state.lastStage4Check,
                            controller = controller
                        )
                        5 -> TravelPhase3ReviewView(
                            pkg = pkg,
                            progress = progress,
                            onEditStage = controller::setActiveStage,
                            onOpenEvidenceDrawer = { showEvidenceDrawer = true },
                            onToggleSponsorApproval = controller::setSponsorApprovalChecked,
                            onToggleFinanceApproval = controller::setFinanceApprovalChecked,
                            onToggleOpsApproval = controller::setOpsApprovalChecked,
                            onUpdateApprovalNote = controller::updateScopeApprovalNote,
                            onApproveAndStartDelivery = controller::approveScopeAndStartDelivery
                        )
                        6 -> TravelStage5DeliveryCr1View(
                            pkg = pkg,
                            progress = progress,
                            controller = controller,
                            onOpenSharedKanban = onOpenSharedKanban,
                            onContinueToUat = { controller.setActiveStage(7) }
                        )
                        7 -> TravelStage6UatView(
                            pkg = pkg,
                            progress = progress,
                            controller = controller,
                            onOpenSharedKanban = onOpenSharedKanban,
                            onOpenBenefits = { controller.setActiveStage(8) }
                        )
                        8 -> TravelStage7BenefitsFollowUpView(
                            pkg = pkg,
                            progress = progress,
                            controller = controller,
                            onOpenDebrief = controller::openProjectDebrief
                        )
                        9 -> TravelPhase5DebriefView(
                            pkg = pkg,
                            progress = progress,
                            controller = controller,
                            onOpenFollowUp = { controller.setActiveStage(8) },
                            onOpenTransfer = { pillarId -> controller.openTransferDiagnostic(pillarId) }
                        )
                        else -> TravelPhase5TransferView(
                            pkg = pkg,
                            progress = progress,
                            controller = controller,
                            onReturnToDebrief = controller::openProjectDebrief
                        )
                    }
                }
            }
        }

        // One-shot milestone celebration card respecting reduced motion
        AnimatedVisibility(
            visible = state.milestoneEvent != null,
            enter = if (animationsReduced) fadeIn(tween(0)) else fadeIn(tween(220)) + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy), initialScale = 0.94f),
            exit = if (animationsReduced) fadeOut(tween(0)) else fadeOut(tween(180)) + scaleOut(targetScale = 0.96f),
            modifier = Modifier.align(Alignment.TopCenter).padding(16.dp).widthIn(max = 520.dp)
        ) {
            state.milestoneEvent?.let { event ->
                TravelMilestoneCelebrationCard(
                    event = event,
                    onContinue = controller::dismissMilestoneEvent
                )
            }
        }
    }

    if (showEvidenceDrawer && state.travelCase != null) {
        TravelEvidenceNotesDrawer(
            projectId = state.travelCase!!.id,
            entries = state.progress.notesAndEvidence,
            onAddEntry = { type, text, source ->
                controller.addEvidenceNote(entryType = type, text = text, source = source)
            },
            onDeleteEntry = controller::deleteEvidenceNote,
            onDismiss = { showEvidenceDrawer = false }
        )
    }
}

@Composable
private fun TravelMilestoneCelebrationCard(
    event: TravelMilestoneEvent,
    onContinue: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.25.dp, BadgeEmerald),
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag("travel_milestone_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Milestone verified", tint = BadgeEmerald, modifier = Modifier.size(22.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = buildString {
                            append(event.title)
                            if (event.xpAwarded > 0) append(" · +${event.xpAwarded} XP")
                            if (event.wasAssisted) append(" · Assisted")
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Skill practised: ${event.skillPractised}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Text(text = "Next: ${event.nextTaskLabel}", style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("travel_milestone_continue_button")
            ) {
                Text("Continue")
            }
        }
    }
}
