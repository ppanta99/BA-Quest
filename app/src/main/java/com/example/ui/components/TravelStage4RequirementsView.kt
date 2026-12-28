package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DeliveryApproachChoice
import com.example.data.model.GuidedTravelStage4Engine
import com.example.data.model.KanoCategory
import com.example.data.model.MoscowPriority
import com.example.data.model.RequirementClassification
import com.example.data.model.RequirementModelType
import com.example.data.model.TravelCasePackage
import com.example.data.model.TravelCaseUserProgress
import com.example.data.model.TravelCaseValidator
import com.example.data.model.TravelStageCheckResult
import com.example.data.model.TravelStatementAttempt
import com.example.data.model.ValueEffortQuadrant
import com.example.ui.theme.BadgeAmber
import com.example.ui.theme.BadgeEmerald
import com.example.ui.theme.BadgeSky
import com.example.viewmodel.GuidedTravelCaseController

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TravelStage4RequirementsView(
    pkg: TravelCasePackage,
    progress: TravelCaseUserProgress,
    lastCheck: TravelStageCheckResult?,
    controller: GuidedTravelCaseController
) {
    val exercises = pkg.requirementExercises
    val idx = progress.currentStatementIndex.coerceIn(0, (exercises.size - 1).coerceAtLeast(0))
    val currentExercise = exercises.getOrNull(idx)
    val attempt = progress.statementAttempts[idx.toString()] ?: TravelStatementAttempt(statementIndex = idx)
    val visibleEvidenceIds = remember(pkg.id, progress.bookingTraceInspected) {
        TravelCaseValidator.visibleEvidenceForPhase3(pkg, progress.bookingTraceInspected).map { it.id }
    }
    val neutralReqs = remember(pkg.id) { GuidedTravelStage4Engine.neutralRequirementCatalog(pkg) }
    val capacity = remember(pkg.id, progress.selectedSprintRequirementIds) {
        GuidedTravelStage4Engine.calculateCapacity(pkg, progress.selectedSprintRequirementIds)
    }
    val selectedApproach = remember(progress.deliveryApproach) {
        runCatching { DeliveryApproachChoice.valueOf(progress.deliveryApproach) }
            .getOrDefault(DeliveryApproachChoice.UNDECIDED)
    }
    val adaptedGovernance = remember(selectedApproach, progress.affectedReviewFlags) {
        GuidedTravelStage4Engine.buildAdaptedGovernance(selectedApproach, progress)
    }
    val hasE04R3 = remember(progress.traceabilityLinks) {
        GuidedTravelStage4Engine.hasPaymentSafeguardTraceability(progress.traceabilityLinks)
    }

    var traceEvidence by remember { mutableStateOf("") }
    var traceReqId by remember { mutableStateOf("") }
    var traceAc by remember { mutableStateOf("") }
    var traceTest by remember { mutableStateOf("") }
    var showGuidingHint by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Affected Review Flags Banner (only items impacted by an upstream decision change)
        if (progress.affectedReviewFlags.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = BadgeAmber.copy(alpha = 0.14f)),
                border = BorderStroke(0.75.dp, BadgeAmber)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp), tint = BadgeAmber)
                        Text("Affected items flagged after revision", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    Text("Earlier versions remain saved. Review only these items:", style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        progress.affectedReviewFlags.forEach { flag ->
                            FilterChip(
                                selected = false,
                                onClick = { controller.clearReviewFlag(flag) },
                                label = { Text("Reviewed: $flag") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }
        }

        // 1. Raw Statement Classification & Rewrite (ONE AT A TIME, no worked example revealed first!)
        if (currentExercise != null) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Raw Statement ${idx + 1} of ${exercises.size}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = { controller.setCurrentStatementIndex(idx - 1) },
                                enabled = idx > 0,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Prev") }
                            TextButton(
                                onClick = { controller.setCurrentStatementIndex(idx + 1) },
                                enabled = idx < exercises.lastIndex,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Next") }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "\"${currentExercise.statement}\"",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Text("1. Classify this statement:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        RequirementClassification.entries.filter { it != RequirementClassification.UNDECIDED }.forEach { cls ->
                            FilterChip(
                                selected = attempt.classification == cls.name,
                                onClick = { controller.updateStatementAttempt(idx) { it.copy(classification = cls.name) } },
                                label = { Text(cls.label) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("travel_s4_cls_${idx}_${cls.name}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = attempt.ambiguityIdentified,
                        onValueChange = { txt -> controller.updateStatementAttempt(idx) { it.copy(ambiguityIdentified = txt) } },
                        label = { Text("2. What ambiguity, rule, or solution issue do you see?") },
                        minLines = 1,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("3. Name an owner:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pkg.stakeholders.forEach { st ->
                            FilterChip(
                                selected = attempt.ownerId == st.id,
                                onClick = { controller.updateStatementAttempt(idx) { it.copy(ownerId = st.id) } },
                                label = { Text("${st.id} · ${st.name.substringBefore(' ')}") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Text("4. Cite evidence (E10 pilot stays hidden):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        visibleEvidenceIds.forEach { evId ->
                            val picked = evId in attempt.citedEvidenceIds
                            FilterChip(
                                selected = picked,
                                onClick = {
                                    controller.updateStatementAttempt(idx) { a ->
                                        val next = if (picked) a.citedEvidenceIds - evId else a.citedEvidenceIds + evId
                                        a.copy(citedEvidenceIds = next)
                                    }
                                },
                                label = { Text(evId) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = attempt.measurableRequirement,
                        onValueChange = { txt -> controller.updateStatementAttempt(idx) { it.copy(measurableRequirement = txt) } },
                        label = { Text("5. Write a measurable requirement (your own words)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("travel_s4_req_input_$idx")
                    )
                    OutlinedTextField(
                        value = attempt.normalCase,
                        onValueChange = { txt -> controller.updateStatementAttempt(idx) { it.copy(normalCase = txt) } },
                        label = { Text("6. Normal case") },
                        minLines = 1,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = attempt.exceptionCase,
                        onValueChange = { txt -> controller.updateStatementAttempt(idx) { it.copy(exceptionCase = txt) } },
                        label = { Text("7. Exception / failure case") },
                        minLines = 1,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val hasAttempt = attempt.measurableRequirement.trim().length >= 8 || attempt.classification != RequirementClassification.UNDECIDED.name
                    if (attempt.workedExampleShown) {
                        val refReq = pkg.requirements.firstOrNull { it.id == currentExercise.exampleId }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BadgeSky.copy(alpha = 0.12f),
                            border = BorderStroke(0.6.dp, BadgeSky.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Worked Example (Assisted) · ${currentExercise.exampleId}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text("Issue: ${currentExercise.issue}", style = MaterialTheme.typography.bodySmall)
                                refReq?.let {
                                    Text("Example wording: ${it.example}", style = MaterialTheme.typography.bodySmall)
                                    it.criteria.firstOrNull()?.let { ac ->
                                        Text("Example AC: $ac", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    } else if (hasAttempt) {
                        TextButton(
                            onClick = { controller.revealStatementWorkedExample(idx) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Compare with worked example (marks Assisted)")
                        }
                    }
                }
            }
        }

        // 2. Choose & Build Requirement Model
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Requirement Model & Justification", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    RequirementModelType.entries.forEach { mt ->
                        FilterChip(
                            selected = progress.selectedRequirementModel == mt.name,
                            onClick = { controller.selectRequirementModel(mt) },
                            label = { Text(mt.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                val activeModel = RequirementModelType.entries.firstOrNull { it.name == progress.selectedRequirementModel }
                activeModel?.let {
                    Text(it.whenToUse, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedTextField(
                    value = progress.requirementModelJustification,
                    onValueChange = controller::updateRequirementModelJustification,
                    label = { Text("Why does this model fit these requirements?") },
                    minLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = progress.builtRequirementModelText,
                    onValueChange = controller::updateBuiltRequirementModelText,
                    label = { Text("Build your model here (Given/When/Then, states, table, use case, or permissions)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("travel_s4_model_build_input")
                )
            }
        }

        // 3. Traceability Matrix (Business Need / Evidence -> Requirement -> AC -> Learner Test)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Traceability Matrix", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "Link evidence/business needs to a requirement, acceptance criterion, and your own test check. Be sure payment protection is traceable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                progress.traceabilityLinks.forEach { link ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${link.businessNeedOrEvidenceId} → ${link.requirementId}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text("AC: ${link.acceptanceCriterion}", style = MaterialTheme.typography.bodySmall)
                                Text("Test: ${link.learnerTestCheck}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { controller.deleteTraceabilityLink(link.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete traceability link", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                if (hasE04R3) {
                    Text("✓ Payment capture safeguard traced (E04 → R3)", style = MaterialTheme.typography.labelSmall, color = BadgeEmerald, fontWeight = FontWeight.Bold)
                }

                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = traceEvidence,
                        onValueChange = { traceEvidence = it },
                        label = { Text("Evidence ID (e.g. E03)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("travel_s4_trace_ev")
                    )
                    OutlinedTextField(
                        value = traceReqId,
                        onValueChange = { traceReqId = it },
                        label = { Text("Req ID (e.g. R1)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("travel_s4_trace_req")
                    )
                }
                OutlinedTextField(
                    value = traceAc,
                    onValueChange = { traceAc = it },
                    label = { Text("Acceptance criterion") },
                    minLines = 1,
                    modifier = Modifier.fillMaxWidth().testTag("travel_s4_trace_ac")
                )
                OutlinedTextField(
                    value = traceTest,
                    onValueChange = { traceTest = it },
                    label = { Text("Your test check") },
                    minLines = 1,
                    modifier = Modifier.fillMaxWidth().testTag("travel_s4_trace_test")
                )
                OutlinedButton(
                    onClick = {
                        if (traceEvidence.isNotBlank() && traceReqId.isNotBlank() && traceAc.isNotBlank() && traceTest.isNotBlank()) {
                            controller.addTraceabilityLink(traceEvidence, traceReqId, traceAc, traceTest)
                            traceEvidence = ""
                            traceReqId = ""
                            traceAc = ""
                            traceTest = ""
                        }
                    },
                    enabled = traceEvidence.isNotBlank() && traceReqId.isNotBlank() && traceAc.isNotBlank() && traceTest.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("travel_s4_trace_add")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Traceability Link")
                }
            }
        }

        // 4. Prioritisation (MoSCoW, Value vs Effort, Kano) & 8-Point Capacity Calculator
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Prioritise & Fit Capacity (${capacity.capacityLimit} pts max)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "Assign MoSCoW priorities without peeking at pre-set answers. Then select the sprint backlog (never silently dropped!).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                neutralReqs.forEach { req ->
                    val inSprint = req.id in progress.selectedSprintRequirementIds
                    val moscow = progress.moscowChoices[req.id]
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { controller.toggleSprintRequirement(req.id) }
                            ) {
                                Checkbox(checked = inSprint, onCheckedChange = { controller.toggleSprintRequirement(req.id) })
                                Text(
                                    text = "${req.id} · ${req.title} (${req.points} pts)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                MoscowPriority.entries.forEach { mp ->
                                    FilterChip(
                                        selected = moscow == mp.name,
                                        onClick = { controller.setMoscowChoice(req.id, mp) },
                                        label = { Text(mp.label) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Capacity Banner
                val isUnsafe = capacity.isOverCapacity || (progress.selectedSprintRequirementIds.isNotEmpty() && capacity.missingMustSafeguards.isNotEmpty())
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isUnsafe) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f) else BadgeEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, if (isUnsafe) MaterialTheme.colorScheme.error else BadgeEmerald),
                    modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }.testTag("travel_s4_capacity_banner")
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (isUnsafe) Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                        Text(capacity.statusLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                }

                // Value vs Effort decision
                Text("Value vs Effort decision — R6 (Optional SMS updates):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ValueEffortQuadrant.entries.forEach { q ->
                        FilterChip(
                            selected = progress.valueEffortChoices["R6"] == q.name,
                            onClick = { controller.setValueEffortChoice("R6", q) },
                            label = { Text(q.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                // Kano decision
                Text("Kano classification — R4 (Prevent duplicate booking):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    KanoCategory.entries.forEach { k ->
                        FilterChip(
                            selected = progress.kanoChoices["R4"] == k.name,
                            onClick = { controller.setKanoChoice("R4", k) },
                            label = { Text(k.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = progress.capacityJustification,
                    onValueChange = controller::updateCapacityJustification,
                    label = { Text("Justify what waits outside the 8-point sprint") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("travel_s4_capacity_justification")
                )
            }
        }

        // 5. Adaptive Delivery Approach (never auto-switched!)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Delivery Approach & Governance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DeliveryApproachChoice.entries.filter { it != DeliveryApproachChoice.UNDECIDED }.forEach { ch ->
                        FilterChip(
                            selected = selectedApproach == ch,
                            onClick = { controller.setDeliveryApproach(ch) },
                            label = { Text(ch.label) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("travel_s4_approach_${ch.name}")
                        )
                    }
                }
                Text(adaptedGovernance.coexistenceNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                if (adaptedGovernance.requiredDocuments.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Adapted Docs & Approvals", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            adaptedGovernance.requiredDocuments.forEach { d -> Text("• Doc: $d", style = MaterialTheme.typography.bodySmall) }
                            adaptedGovernance.approvalSteps.forEach { a -> Text("• Gate: $a", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }

                OutlinedTextField(
                    value = progress.deliveryApproachJustification,
                    onValueChange = controller::updateDeliveryApproachJustification,
                    label = { Text("Justify how formal financial/supplier approvals coexist with iterative delivery") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("travel_s4_delivery_justification")
                )
            }
        }

        if (showGuidingHint) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BadgeSky.copy(alpha = 0.12f),
                border = BorderStroke(0.5.dp, BadgeSky.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "Guiding Question: Which requirements protect against financial capture errors and double booking? Check the sum of points for R1–R4 vs adding R5, and trace how you would test when one resource is missing.",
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
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }.testTag("travel_s4_check_feedback")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Check these items before finishing Stage 4:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    check.missingOrFixHints.forEach { hint -> Text("• $hint", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { showGuidingHint = !showGuidingHint },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (showGuidingHint) "Hide Hint" else "Hint")
            }
            Button(
                onClick = controller::verifyStage4Requirements,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("travel_s4_verify_button")
            ) {
                Text(if (progress.stage4Verified) "Open Phase 3 Review ✓" else "Verify Stage 4 & Review")
            }
        }
    }
}
