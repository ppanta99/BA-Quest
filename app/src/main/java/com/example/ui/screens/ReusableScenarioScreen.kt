package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.SaveAlt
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ReusableScenarioEngine
import com.example.ui.theme.BadgeEmerald
import com.example.viewmodel.ReusableScenarioController
import java.io.OutputStreamWriter

/**
 * Reusable 5-stage offline player for ANY validated [ScenarioPackage].
 * Contains ZERO travel/booking/payment/guide/CR1/T3/E10 strings or rules.
 * Runs 100% offline with zero AI calls during gameplay, debrief, export, and resume.
 */
@Composable
fun ReusableScenarioScreen(
    controller: ReusableScenarioController,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by controller.state.collectAsState()
    val pkg = state.scenario
    val p = state.progress

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.TopCenter
    ) {
        if (pkg == null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(36.dp))
                Text("Scenario Unavailable Offline", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                state.loadError?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                OutlinedButton(onClick = onExit, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Back")
                }
            }
            return@Box
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("reusable_scenario_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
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
                                text = "${pkg.company.name} · ${pkg.industry} · ${pkg.difficulty}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(shape = RoundedCornerShape(999.dp), color = BadgeEmerald.copy(alpha = 0.14f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Icon(Icons.Rounded.CloudOff, contentDescription = null, modifier = Modifier.size(12.dp))
                                    Text("Offline snapshot", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        Text(pkg.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                1 to "1. Discovery",
                                2 to "2. Interviews",
                                3 to "3. Process",
                                4 to "4. Requirements",
                                5 to "5. Delivery & Value"
                            ).forEach { (stageNum, label) ->
                                val selected = if (stageNum == 5) p.activeStage >= 5 else p.activeStage == stageNum
                                item {
                                    FilterChip(
                                        selected = selected,
                                        onClick = { controller.setActiveStage(stageNum) },
                                        label = { Text(label) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            state.feedbackMessage?.let { msg ->
                item(key = "feedback") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = controller::dismissFeedback, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("OK")
                            }
                        }
                    }
                }
            }

            item(key = "stage_body_${p.activeStage}") {
                when (p.activeStage) {
                    1 -> {
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Sponsor Memo · ${pkg.sponsor.name} (${pkg.sponsor.role})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(pkg.sponsor.memo, style = MaterialTheme.typography.bodySmall)
                                OutlinedTextField(
                                    value = p.problemStatement,
                                    onValueChange = controller::updateProblemStatement,
                                    label = { Text("Problem statement in your own words") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text("Choose baseline metric:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pkg.metrics.forEach { m ->
                                        item {
                                            FilterChip(
                                                selected = p.selectedMeasureId == m.id,
                                                onClick = { controller.selectMeasure(m.id) },
                                                label = { Text("${m.id}: ${m.name} (${m.baseline.format(m.unit)})") },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = p.proposedCause,
                                    onValueChange = controller::updateProposedCause,
                                    label = { Text("Testable possible cause") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(onClick = controller::verifyStage1, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                    Text("Verify Stage 1 Discovery")
                                }
                            }
                        }
                    }
                    2 -> {
                        val active = pkg.stakeholders.firstOrNull { it.id == p.selectedStakeholderId } ?: pkg.stakeholders.first()
                        var questionDraft by remember(active.id) { mutableStateOf("") }
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Stakeholder Interviews", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pkg.stakeholders.forEach { s ->
                                        item {
                                            FilterChip(
                                                selected = active.id == s.id,
                                                onClick = { controller.selectStakeholder(s.id) },
                                                label = { Text("${s.id} · ${s.name}") },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                }
                                Text("${active.role} · Topic: ${active.topic}", style = MaterialTheme.typography.labelSmall)
                                OutlinedTextField(
                                    value = questionDraft,
                                    onValueChange = { questionDraft = it },
                                    label = { Text("Ask ${active.name} your own question") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        controller.askQuestion(active.id, questionDraft)
                                        questionDraft = ""
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text("Ask Question")
                                }
                                p.chatByStakeholder[active.id].orEmpty().forEach { turn ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (turn.fromLearner) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = (if (turn.fromLearner) "You: " else "${active.name}: ") + turn.text + (turn.evidenceId?.let { " [Unlocked $it]" } ?: ""),
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                Text("Power / Interest Placement (${p.powerInterestByStakeholder.size}/${pkg.stakeholders.size}):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                pkg.stakeholders.forEach { s ->
                                    val chosen = p.powerInterestByStakeholder[s.id].orEmpty()
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(s.id, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf("Manage Closely", "Keep Satisfied", "Keep Informed", "Monitor").forEach { quad ->
                                                item {
                                                    FilterChip(
                                                        selected = chosen == quad,
                                                        onClick = { controller.placeStakeholderOnGrid(s.id, quad) },
                                                        label = { Text(quad, style = MaterialTheme.typography.labelSmall) },
                                                        modifier = Modifier.heightIn(min = 48.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Button(onClick = controller::verifyStage2, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                    Text("Verify Stage 2 Interviews")
                                }
                            }
                        }
                    }
                    3 -> {
                        val nodeById = pkg.process.asIs.associateBy { it.id }
                        val order = p.asIsOrderIds.ifEmpty { pkg.process.asIs.map { it.id } }
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Current Process (As-Is) · Reorder & Tag Bottlenecks", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                order.forEachIndexed { idx, id ->
                                    val node = nodeById[id] ?: return@forEachIndexed
                                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                                        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${idx + 1}. ${node.label}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                                Text("Lane: ${node.lane}", style = MaterialTheme.typography.labelSmall)
                                            }
                                            IconButton(onClick = { controller.moveAsIsStep(idx, idx - 1) }, enabled = idx > 0) {
                                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move step up")
                                            }
                                            IconButton(onClick = { controller.moveAsIsStep(idx, idx + 1) }, enabled = idx < order.lastIndex) {
                                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move step down")
                                            }
                                            FilterChip(
                                                selected = id in p.delayNodeIds,
                                                onClick = { controller.toggleDelayNode(id) },
                                                label = { Text("Delay") },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                }
                                if (!p.traceInspected) {
                                    OutlinedButton(onClick = controller::inspectTrace, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                        Text("Inspect Trace Evidence (${pkg.process.traceHighlight.evidenceId})")
                                    }
                                } else {
                                    val trace = pkg.process.traceHighlight
                                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f), modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("${trace.evidenceId} · ${trace.title}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                            Text("${trace.waitingMinutes} min waiting vs ${trace.workMinutes} min active work. ${trace.sampleCaveat}", style = MaterialTheme.typography.bodySmall)
                                            FilterChip(
                                                selected = p.traceUnderstood,
                                                onClick = { controller.confirmTraceDistinction(!p.traceUnderstood) },
                                                label = { Text("Confirmed: wait time is separate from active work (single sample)") },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                }
                                Button(onClick = controller::verifyStage3, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                    Text("Verify Stage 3 Process")
                                }
                            }
                        }
                    }
                    4 -> {
                        val (pts, overCap, missingMandatory) = ReusableScenarioEngine.capacityStatus(pkg, p.selectedRequirementIds)
                        val keyControls = pkg.evidence.filter { it.isKeyControl }
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Requirements & Scope ($pts / ${pkg.delivery.capacityPoints} pts)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (overCap) Text("Over capacity — defer non-mandatory items.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                if (missingMandatory.isNotEmpty()) Text("Keep mandatory safeguards: ${missingMandatory.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                pkg.requirements.forEach { r ->
                                    FilterChip(
                                        selected = r.id in p.selectedRequirementIds,
                                        onClick = { controller.toggleRequirement(r.id) },
                                        label = { Text("${r.id} (${r.points} pts${if (r.isMandatorySafeguard) " · Mandatory" else ""}): ${r.title}") },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    )
                                }
                                Text("Link key control evidence to mandatory requirement:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                keyControls.forEach { ev ->
                                    pkg.requirements.filter { it.isMandatorySafeguard }.forEach { req ->
                                        val linked = "${ev.id}->${req.id}" in p.linkedControlPairs
                                        OutlinedButton(
                                            onClick = { controller.addControlLink(ev.id, req.id) },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        ) {
                                            Text(if (linked) "Linked: ${ev.id} → ${req.id} ✓" else "Link Control ${ev.id} → ${req.id}")
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = p.capacityJustification,
                                    onValueChange = controller::updateCapacityJustification,
                                    label = { Text("Justify your capacity trade-offs") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(onClick = controller::verifyStage4, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                    Text("Verify Stage 4 Scope")
                                }
                            }
                        }
                    }
                    5 -> {
                        var approvalDraft by remember { mutableStateOf(p.approvalNote) }
                        var acceptDraft by remember { mutableStateOf(p.businessAcceptanceNote) }
                        var pilotDraft by remember { mutableStateOf(p.pilotCalculationNote) }
                        var defectDraft by remember { mutableStateOf("") }
                        var fixDraft by remember { mutableStateOf("") }
                        val cr = pkg.changeRequest

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Scope approval
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("1. Approval · ${pkg.delivery.businessAcceptanceOwner}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(value = approvalDraft, onValueChange = { approvalDraft = it }, label = { Text("Simulated approval note") }, enabled = !p.scopeApproved, modifier = Modifier.fillMaxWidth())
                                    if (!p.scopeApproved) {
                                        Button(onClick = { controller.approveScope(approvalDraft) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                            Text("Approve Scope v1 & Start Delivery")
                                        }
                                    } else {
                                        Text("Scope v${p.approvedScopeVersion} approved ✓", color = BadgeEmerald, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }

                            // Change Request
                            if (p.changeTriggered) {
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("2. Change Request ${cr.id} · ${cr.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${cr.fromRole}: ${cr.requestText}", style = MaterialTheme.typography.bodySmall)
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            cr.controlEvidenceIds.forEach { evId ->
                                                item {
                                                    FilterChip(
                                                        selected = evId in p.changeInspectedEvidenceIds,
                                                        onClick = { controller.inspectChangeEvidence(evId) },
                                                        label = { Text("Inspect $evId") },
                                                        modifier = Modifier.heightIn(min = 48.dp)
                                                    )
                                                }
                                            }
                                        }
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf("ACCEPT_AS_IS", "SAFE_REVISE", "DECLINE", "DEFER").forEach { rec ->
                                                item {
                                                    FilterChip(
                                                        selected = p.changeRecommendation == rec,
                                                        onClick = { controller.setChangeRecommendation(rec) },
                                                        label = { Text(rec.replace('_', ' ')) },
                                                        modifier = Modifier.heightIn(min = 48.dp)
                                                    )
                                                }
                                            }
                                        }
                                        OutlinedTextField(value = p.changeReasoning, onValueChange = controller::updateChangeReasoning, label = { Text("Reasoning citing control evidence") }, modifier = Modifier.fillMaxWidth())
                                        if (!p.changeResolved) {
                                            Button(onClick = controller::submitChangeDecision, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                                Text("Submit ${cr.id} to ${pkg.delivery.changeAuthority}")
                                            }
                                        } else {
                                            Text(p.changeSponsorOutcome, color = BadgeEmerald, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }

                            // UAT & Acceptance
                            if (p.changeResolved) {
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("3. UAT Scenarios", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        pkg.tests.forEach { t ->
                                            val attempt = p.testAttempts[t.id]
                                            val isBlockingFail = t.severity.equals("blocking", true) && t.firstRun.equals("fail", true)
                                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text("${t.id} (${t.requirementId})${if (isBlockingFail) " · BLOCKING" else ""}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                                    Text("Expected: ${t.expected}\nActual: ${t.actual}", style = MaterialTheme.typography.bodySmall)
                                                    if (attempt?.feedbackRevealed != true) {
                                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                            OutlinedButton(onClick = { controller.recordTestDecision(t.id, "PASS", "Checked expected vs actual.") }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Pass") }
                                                            OutlinedButton(onClick = { controller.recordTestDecision(t.id, "FAIL", "Failure identified against rule.") }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Fail") }
                                                        }
                                                    } else if (isBlockingFail && !attempt.retestVerified) {
                                                        OutlinedTextField(value = defectDraft, onValueChange = { defectDraft = it }, label = { Text("Defect report for ${t.id}") }, modifier = Modifier.fillMaxWidth())
                                                        OutlinedTextField(value = fixDraft, onValueChange = { fixDraft = it }, label = { Text("Correction note before retest") }, modifier = Modifier.fillMaxWidth())
                                                        Button(onClick = { controller.resolveBlockingDefectRetest(t.id, defectDraft, fixDraft) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                                            Text("Run Separate ${t.id} Retest")
                                                        }
                                                    } else {
                                                        Text("Recorded ✓${if (isBlockingFail) " (original failure preserved; retest: ${t.retestActual})" else ""}", color = BadgeEmerald, style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            }
                                        }
                                        OutlinedTextField(value = acceptDraft, onValueChange = { acceptDraft = it }, label = { Text("Simulated acceptance note (${pkg.delivery.businessAcceptanceOwner})") }, enabled = !p.businessAcceptanceSigned, modifier = Modifier.fillMaxWidth())
                                        if (!p.businessAcceptanceSigned) {
                                            Button(onClick = { controller.signBusinessAcceptance(acceptDraft) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                                Text("Record Simulated Acceptance & Unlock Pilot Report")
                                            }
                                        } else {
                                            Text("Accepted ✓ — pilot report unlocked.", color = BadgeEmerald, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }

                            // Pilot Report & Debrief CTA
                            if (p.businessAcceptanceSigned) {
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), border = BorderStroke(1.dp, BadgeEmerald)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("4. Pilot Results", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        OutlinedTextField(value = pilotDraft, onValueChange = { pilotDraft = it }, label = { Text("Interpret pilot results before comparison") }, enabled = !p.pilotComparisonRevealed, modifier = Modifier.fillMaxWidth())
                                        if (!p.pilotComparisonRevealed) {
                                            Button(onClick = { controller.submitPilotCalculation(pilotDraft) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                                Text("Reveal Target Comparison")
                                            }
                                        } else {
                                            ReusableScenarioEngine.computeMetricComparisons(pkg).forEach { c ->
                                                Text("${c.metricId} ${c.name}: ${c.baselineText} → ${c.pilotText} (${c.targetText}) · ${if (c.targetMet) "MET" else "MISSED"}", style = MaterialTheme.typography.bodySmall)
                                            }
                                            Text(pkg.outcome.causationNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Button(onClick = controller::openDebrief, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                                Text("View my project debrief")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        val context = LocalContext.current
                        var includePrivate by remember { mutableStateOf(false) }
                        var exportMsg by remember { mutableStateOf<String?>(null) }
                        val summary = remember(pkg, p, includePrivate) {
                            ReusableScenarioEngine.buildPortfolioSummary(pkg, p, includePrivate)
                        }
                        val createDoc = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
                            if (uri == null) return@rememberLauncherForActivityResult
                            val ok = runCatching {
                                context.contentResolver.openOutputStream(uri)?.use { out ->
                                    OutputStreamWriter(out, Charsets.UTF_8).use { it.write(summary) }
                                } != null
                            }.getOrDefault(false)
                            if (ok) {
                                controller.recordPortfolioSaved()
                                exportMsg = "Saved plain-text summary locally."
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Debrief · ${pkg.title}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    ReusableScenarioEngine.evaluateRubric(pkg, p).forEach { r ->
                                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                Text("${r.checkId} · ${r.pillarName}: ${r.scoreLabel}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                                Text(r.criterion, style = MaterialTheme.typography.bodySmall)
                                                Text(r.evidenceNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(ReusableScenarioEngine.PORTFOLIO_LABEL, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Checkbox(checked = includePrivate, onCheckedChange = { includePrivate = it })
                                        Text("Include private notes (off by default)", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                                        Text(summary, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), modifier = Modifier.padding(10.dp).horizontalScroll(rememberScrollState()))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cb?.setPrimaryClip(ClipData.newPlainText("BA Quest Summary", summary))
                                                exportMsg = "Copied summary text."
                                            },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Copy")
                                        }
                                        Button(
                                            onClick = { createDoc.launch("ba_quest_${pkg.id}_summary.txt") },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Save as text")
                                        }
                                    }
                                    exportMsg?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = BadgeEmerald) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
