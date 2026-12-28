package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.EvidenceEntryType
import com.example.data.model.GuidedTravelStage3Engine
import com.example.data.model.PaymentCaptureRule
import com.example.data.model.SupplierLockAssumption
import com.example.data.model.TraceInterpretationChoice
import com.example.data.model.TraceSampleChoice
import com.example.data.model.TravelCasePackage
import com.example.data.model.TravelCaseUserProgress
import com.example.data.model.TravelProcessModelChoice
import com.example.data.model.TravelStageCheckResult
import com.example.ui.theme.BadgeAmber
import com.example.ui.theme.BadgeEmerald
import com.example.ui.theme.BadgeSky
import com.example.viewmodel.GuidedTravelCaseController

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TravelStage3ProcessView(
    pkg: TravelCasePackage,
    progress: TravelCaseUserProgress,
    lastCheck: TravelStageCheckResult?,
    controller: GuidedTravelCaseController
) {
    LaunchedEffect(pkg.id, progress.asIsSteps.isEmpty()) {
        if (progress.asIsSteps.isEmpty()) {
            controller.ensureAsIsStepsSeeded()
        }
    }

    var hintLevel by remember(pkg.id) { mutableIntStateOf(if (progress.stage3Assisted) 2 else 0) }
    var showModelGuide by remember { mutableStateOf(false) }
    var customStepLabel by remember { mutableStateOf("") }
    var customStepOwner by remember { mutableStateOf("Booking system") }

    val investigationReady = progress.processInvestigationPlan.trim().split(Regex("\\s+")).count { it.length >= 2 } >= 4
    val e09 = GuidedTravelStage3Engine.traceEvidenceIfInspected(pkg, progress.bookingTraceInspected)
    val e09Saved = e09 != null && progress.notesAndEvidence.any { it.evidenceId == "E09" && it.entryType == EvidenceEntryType.FACT }
    val challenges = remember(progress.paymentCaptureRule, progress.supplierLockAssumption) {
        GuidedTravelStage3Engine.evaluateDesignChallenges(progress)
    }
    val missingInterviews = remember(progress.unlockedEvidenceIds) {
        GuidedTravelStage3Engine.missingEvidenceInterviewSuggestions(progress)
    }
    val benefitEstimate = remember(pkg.id, progress.proposedMinutesSavedPerCheck) {
        GuidedTravelStage3Engine.calculateBenefitEstimate(pkg, progress.proposedMinutesSavedPerCheck)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Practical Question FIRST — Model choices hidden until learner plans investigation
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Stage 3 · Investigate Delays & Handoffs",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "\"Where does a booking get delayed, and who owns each handoff?\"",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = progress.processInvestigationPlan,
                    onValueChange = controller::updateProcessInvestigationPlan,
                    label = { Text("First, explain how you would investigate this (before picking a model)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("travel_s3_investigation_input")
                )

                AnimatedVisibility(visible = investigationReady || progress.selectedProcessModel.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Choose & justify a process model (alternatives accepted):",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { showModelGuide = !showModelGuide },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(if (showModelGuide) "Hide guide" else "When to use?")
                            }
                        }
                        if (showModelGuide) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BadgeSky.copy(alpha = 0.1f),
                                border = BorderStroke(0.5.dp, BadgeSky.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Model Selection Reference", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    pkg.process?.modelTasks.orEmpty().forEach { mt ->
                                        Text(
                                            text = "• ${mt.fits.joinToString(" / ")}: ${mt.goal} (${mt.reason})",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            TravelProcessModelChoice.entries.forEach { choice ->
                                FilterChip(
                                    selected = progress.selectedProcessModel == choice.name,
                                    onClick = { controller.selectProcessModel(choice.name) },
                                    label = { Text(choice.label) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("travel_s3_model_${choice.name}")
                                )
                            }
                        }
                        OutlinedTextField(
                            value = progress.processModelJustification,
                            onValueChange = controller::updateProcessModelJustification,
                            label = { Text("Why does this model fit delays, handoffs, waiting, or rules?") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("travel_s3_model_justification")
                        )
                    }
                }
            }
        }

        // Return to interview if evidence is missing (preserves all Stage 3 drafts)
        if (missingInterviews.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = BadgeAmber.copy(alpha = 0.10f)),
                border = BorderStroke(0.75.dp, BadgeAmber.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(18.dp), tint = BadgeAmber)
                        Text("Missing interview evidence? Return anytime (drafts stay saved)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    missingInterviews.forEach { (sid, msg) ->
                        OutlinedButton(
                            onClick = { controller.openInterviewForMissingEvidence(sid) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text(msg, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // 2. Build Current (As-Is) Process from Scrambled Steps (Drag + Accessible Tap Up/Down)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Current (As-Is) Process · v${progress.asIsVersion}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Order the scrambled steps (drag handle or tap Up/Down), assign an owner, and tag delays, duplicate manual entry, and missing paths.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                progress.asIsSteps.forEachIndexed { idx, step ->
                    var dragAccum by remember(step.id, idx) { mutableFloatStateOf(0f) }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().testTag("travel_s3_asis_${step.id}")
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.DragIndicator,
                                    contentDescription = "Drag step ${idx + 1} to reorder",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .pointerInput(idx, progress.asIsSteps.size) {
                                            detectVerticalDragGestures(
                                                onDragEnd = { dragAccum = 0f },
                                                onVerticalDrag = { _, dragAmount ->
                                                    dragAccum += dragAmount
                                                    if (dragAccum > 70f && idx < progress.asIsSteps.lastIndex) {
                                                        controller.moveAsIsStep(idx, idx + 1)
                                                        dragAccum = 0f
                                                    } else if (dragAccum < -70f && idx > 0) {
                                                        controller.moveAsIsStep(idx, idx - 1)
                                                        dragAccum = 0f
                                                    }
                                                }
                                            )
                                        }
                                )
                                Text(
                                    text = "${idx + 1}. ${step.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { controller.moveAsIsStep(idx, idx - 1) },
                                    enabled = idx > 0,
                                    modifier = Modifier.testTag("travel_s3_asis_up_${step.id}")
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move step ${idx + 1} up", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { controller.moveAsIsStep(idx, idx + 1) },
                                    enabled = idx < progress.asIsSteps.lastIndex,
                                    modifier = Modifier.testTag("travel_s3_asis_down_${step.id}")
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move step ${idx + 1} down", modifier = Modifier.size(18.dp))
                                }
                            }
                            Text("Owner:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                GuidedTravelStage3Engine.knownOwners.forEach { owner ->
                                    FilterChip(
                                        selected = step.owner == owner,
                                        onClick = { controller.updateAsIsStepOwner(step.id, owner) },
                                        label = { Text(owner) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = step.isDelay,
                                    onClick = { controller.toggleAsIsStepDelay(step.id) },
                                    label = { Text("Delay / Queue") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                FilterChip(
                                    selected = step.isDuplicateEntry,
                                    onClick = { controller.toggleAsIsStepDuplicate(step.id) },
                                    label = { Text("Duplicate Entry") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                            OutlinedTextField(
                                value = step.missingPathNote,
                                onValueChange = { controller.updateAsIsStepMissingPath(step.id, it) },
                                label = { Text("Missing or unclear path (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // 3. Inspect Booking Trace -> Reveals E09 ONLY on explicit inspection!
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Timeline, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text("Observed Booking Trace (Stage 3 Evidence)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                if (!progress.bookingTraceInspected || e09 == null) {
                    Text(
                        text = "One booking trace is available to inspect when you're ready to separate elapsed waiting time from staff handling time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = controller::inspectBookingTrace,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("travel_s3_inspect_trace_button")
                    ) {
                        Text("Inspect Booking Trace")
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BadgeSky.copy(alpha = 0.12f),
                        border = BorderStroke(0.75.dp, BadgeSky.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${e09.id} · ${e09.source}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text(e09.text, style = MaterialTheme.typography.bodySmall)
                            TextButton(
                                onClick = {
                                    controller.addEvidenceNote(
                                        entryType = EvidenceEntryType.FACT,
                                        text = e09.text,
                                        source = e09.source,
                                        questionAsked = "Stage 3 booking trace inspection",
                                        evidenceId = e09.id
                                    )
                                },
                                enabled = !e09Saved,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(if (e09Saved) Icons.Rounded.CheckCircle else Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (e09Saved) "E09 saved in Evidence" else "Save E09 to Evidence & Notes")
                            }
                        }
                    }

                    Text("What does this trace tell us?", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    TraceInterpretationChoice.entries.filter { it != TraceInterpretationChoice.UNDECIDED }.forEach { choice ->
                        val selectedChoice = progress.waitingVsWorkAnswer == choice.name
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selectedChoice) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(if (selectedChoice) 1.5.dp else 0.5.dp, if (selectedChoice) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .semantics { role = Role.RadioButton; selected = selectedChoice }
                                .clickable { controller.selectWaitingVsWorkAnswer(choice) }
                        ) {
                            Text(choice.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                        }
                    }

                    Text("Can we treat 18 minutes as the average?", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    TraceSampleChoice.entries.filter { it != TraceSampleChoice.UNDECIDED }.forEach { choice ->
                        val selectedChoice = progress.traceIsAverageAnswer == choice.name
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selectedChoice) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(if (selectedChoice) 1.5.dp else 0.5.dp, if (selectedChoice) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .semantics { role = Role.RadioButton; selected = selectedChoice }
                                .clickable { controller.selectTraceSampleAnswer(choice) }
                        ) {
                            Text(choice.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
            }
        }

        // 4. Improved (To-Be) Process — Copied from As-Is, Preserving BOTH Versions
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Improved (To-Be) Process · v${progress.toBeVersion}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Copy your current process to redesign it. Your As-Is version (v${progress.asIsVersion}) is preserved.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = controller::copyAsIsToToBe,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("travel_s3_copy_tobe_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (progress.toBeCopiedFromAsIs) "Re-copy from As-Is (creates new revision)" else "Copy Current Process to Improved Draft")
                }

                if (progress.toBeCopiedFromAsIs) {
                    progress.toBeSteps.forEachIndexed { idx, step ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = step.label,
                                    onValueChange = { controller.updateToBeStepLabel(step.id, it) },
                                    label = { Text("Step ${idx + 1} · ${step.owner.ifBlank { "Unassigned" }}") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { controller.moveToBeStep(idx, idx - 1) },
                                    enabled = idx > 0
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move To-Be step up", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { controller.moveToBeStep(idx, idx + 1) },
                                    enabled = idx < progress.toBeSteps.lastIndex
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move To-Be step down", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // Add a custom step to the To-Be design
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = customStepLabel,
                            onValueChange = { customStepLabel = it },
                            label = { Text("Add improved step (optional)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (customStepLabel.isNotBlank()) {
                                    controller.addCustomToBeStep(customStepLabel, customStepOwner)
                                    customStepLabel = ""
                                }
                            },
                            enabled = customStepLabel.isNotBlank(),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add To-Be step", modifier = Modifier.size(18.dp))
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    // Required exception handling
                    Text("Exception & Safeguard Checks", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { controller.setHandlesSupplierDelay(!progress.handlesSupplierDelay) }) {
                        Checkbox(checked = progress.handlesSupplierDelay, onCheckedChange = controller::setHandlesSupplierDelay)
                        Text("Handles supplier delays / after-hours (clear Pending + update time)", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { controller.setHandlesMissingAllocation(!progress.handlesMissingAllocation) }) {
                        Checkbox(checked = progress.handlesMissingAllocation, onCheckedChange = controller::setHandlesMissingAllocation)
                        Text("Handles missing/unavailable allocation without confirming", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { controller.setHandlesPaymentFailure(!progress.handlesPaymentFailure) }) {
                        Checkbox(checked = progress.handlesPaymentFailure, onCheckedChange = controller::setHandlesPaymentFailure)
                        Text("Handles payment failure (release both allocations, no confirmation)", style = MaterialTheme.typography.bodySmall)
                    }

                    Text("When may payment be captured? (Checked against E04)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    PaymentCaptureRule.entries.filter { it != PaymentCaptureRule.UNDECIDED }.forEach { rule ->
                        val isSel = progress.paymentCaptureRule == rule.name
                        FilterChip(
                            selected = isSel,
                            onClick = { controller.setPaymentCaptureRule(rule) },
                            label = { Text(rule.label) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("travel_s3_capture_${rule.name}")
                        )
                    }

                    Text("How do we prevent duplicate allocation? (Checked against E05)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    SupplierLockAssumption.entries.filter { it != SupplierLockAssumption.UNDECIDED }.forEach { lock ->
                        val isSel = progress.supplierLockAssumption == lock.name
                        FilterChip(
                            selected = isSel,
                            onClick = { controller.setSupplierLockAssumption(lock) },
                            label = { Text(lock.label) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("travel_s3_lock_${lock.name}")
                        )
                    }

                    // Live E04 / E05 Challenges (preserve drafts; ask learner to revise only affected step)
                    challenges.forEach { challenge ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }.testTag("travel_s3_challenge_${challenge.evidenceId}")
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(challenge.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text(challenge.message, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = progress.processRevisionNotes,
                        onValueChange = controller::updateProcessRevisionNotes,
                        label = { Text("Revision notes (what changed from As-Is and why?)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 5. Options Comparison & Estimated Staff Time Calculator
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Compare Options & Assumptions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                pkg.businessCase?.options.orEmpty().forEach { opt ->
                    val isSel = progress.selectedBusinessOptionId == opt.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(if (isSel) 1.5.dp else 0.6.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .semantics { role = Role.RadioButton; selected = isSel }
                            .clickable { controller.selectBusinessOption(opt.id) }
                            .testTag("travel_s3_option_${opt.id}")
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${opt.id} · ${opt.title}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("Cost / Risk: ${opt.risk}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                OutlinedTextField(
                    value = progress.proposedMinutesSavedPerCheck,
                    onValueChange = controller::updateProposedMinutesSaved,
                    label = { Text("Proposed staff minutes saved per check (baseline: 48 checks/day)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("travel_s3_minutes_saved_input")
                )

                benefitEstimate?.let { est ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BadgeAmber.copy(alpha = 0.14f),
                        border = BorderStroke(0.75.dp, BadgeAmber.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().testTag("travel_s3_estimate_card")
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("ESTIMATE: ${est.displayLabel}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(est.disclaimer, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                OutlinedTextField(
                    value = progress.businessCaseAssumptions,
                    onValueChange = controller::updateBusinessCaseAssumptions,
                    label = { Text("Key assumptions") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = progress.businessCaseCostAndRisk,
                    onValueChange = controller::updateBusinessCaseCostAndRisk,
                    label = { Text("Costs, training & trade-offs") },
                    minLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = progress.businessCaseTestPlan,
                    onValueChange = controller::updateBusinessCaseTestPlan,
                    label = { Text("How would you test the change before full rollout?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Progressive hints + validation feedback + Verify Stage 3 CTA
        if (hintLevel >= 1) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BadgeSky.copy(alpha = 0.12f),
                border = BorderStroke(0.5.dp, BadgeSky.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (hintLevel == 1) {
                        "Guiding Question: Which team owns each handoff from Customer to Booking system to Support to Suppliers? Where is work duplicated, and what did E09 show about waiting vs handling?"
                    } else {
                        "Worked Example (Assisted): Use Swimlane or BPMN with lanes to show ownership; order A1 → A2 → A3 → A4 → A5 → A6 → A7/A8. Tag A3/A5 duplicate entry and A4 supplier wait. Copy to To-Be, authorise now and capture ONLY after both allocations (E04), allocate via serialised desk register (E05), and label 3 min × 48 = 144 staff min/day strictly as an estimate."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        lastCheck?.takeIf { !it.isValid }?.let { check ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BadgeAmber.copy(alpha = 0.14f),
                border = BorderStroke(0.75.dp, BadgeAmber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }.testTag("travel_s3_check_feedback")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Revise these items (your draft stays saved):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    check.missingOrFixHints.forEach { hint -> Text("• $hint", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    if (hintLevel < 2) {
                        hintLevel += 1
                        if (hintLevel == 2) controller.markStage3Assisted()
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (hintLevel == 0) "Hint" else if (hintLevel == 1) "Show Example" else "Assisted")
            }
            Button(
                onClick = controller::verifyStage3Process,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("travel_s3_verify_button")
            ) {
                Text(if (progress.stage3Verified) "Stage 3 Verified ✓" else "Verify Stage 3 Process")
            }
        }
    }
}
