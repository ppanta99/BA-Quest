package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.EvidenceEntryType
import com.example.data.model.EvidenceNoteEntry
import com.example.data.model.GuidedTravelDialogueEngine
import com.example.data.model.PowerInterestQuadrant
import com.example.data.model.TravelCasePackage
import com.example.data.model.TravelCaseUserProgress
import com.example.data.model.TravelCaseValidator
import com.example.data.model.TravelQuestionStyle
import com.example.data.model.TravelStageCheckResult
import com.example.data.model.TravelStakeholder
import com.example.ui.theme.BadgeAmber
import com.example.ui.theme.BadgeEmerald
import com.example.ui.theme.BadgeSky
import com.example.viewmodel.GuidedTravelCaseController

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TravelStage1DiscoveryView(
    pkg: TravelCasePackage,
    progress: TravelCaseUserProgress,
    lastCheck: TravelStageCheckResult?,
    controller: GuidedTravelCaseController,
    onSaveBaselineFact: (evidenceId: String, source: String, text: String) -> Unit
) {
    val stage1Evidence = remember(pkg.id) { TravelCaseValidator.visibleEvidence(pkg, maxStage = 1) }
    val baselineMetrics = remember(pkg.id) { TravelCaseValidator.baselineMetrics(pkg) }
    val pestleItems = remember(pkg.id) { GuidedTravelDialogueEngine.buildPestleItems(pkg) }
    var hintLevel by remember(pkg.id) { mutableIntStateOf(if (progress.stage1Assisted) 2 else 0) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Sponsor Memo
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.MailOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Sponsor Memo · ${pkg.sponsor.name}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${pkg.sponsor.role} · ${pkg.company.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "\"${pkg.sponsor.memo}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = pkg.company.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2. Stage 1 Baseline Evidence (Strictly NO E09/E10/pilot/tests!)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Stage 1 Baseline Extracts",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                stage1Evidence.forEach { ev ->
                    val saved = progress.notesAndEvidence.any { it.evidenceId == ev.id }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${ev.id} · ${ev.source}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(text = ev.text, style = MaterialTheme.typography.bodySmall)
                            TextButton(
                                onClick = { onSaveBaselineFact(ev.id, ev.source, ev.text) },
                                enabled = !saved,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = if (saved) Icons.Rounded.CheckCircle else Icons.Rounded.BookmarkAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (saved) "Saved in Evidence" else "Save as Fact")
                            }
                        }
                    }
                }
            }
        }

        // 3. Frame the Problem (Own words first — no prefilled answers!)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Frame the Problem", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = progress.problemStatement,
                    onValueChange = controller::updateProblemStatement,
                    label = { Text("Write the problem in your own words") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("travel_s1_problem_input")
                )
                OutlinedTextField(
                    value = progress.affectedUsers,
                    onValueChange = controller::updateAffectedUsers,
                    label = { Text("Who is affected?") },
                    minLines = 1,
                    modifier = Modifier.fillMaxWidth().testTag("travel_s1_affected_input")
                )

                Text(
                    text = "Choose one baseline measure to track (pilot results are hidden until later):",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                baselineMetrics.forEach { metric ->
                    val isSelected = progress.selectedMeasureId == metric.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 0.75.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .semantics { role = Role.RadioButton; selected = isSelected }
                            .clickable { controller.selectMeasure(metric.id) }
                            .testTag("travel_metric_${metric.id}")
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${metric.id} · ${metric.name}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Baseline: ${metric.baselineLabel} · ${metric.targetLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = metric.definition,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = progress.proposedCause,
                    onValueChange = controller::updateProposedCause,
                    label = { Text("Propose one possible cause (Hypothesis — NOT proven yet)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("travel_s1_cause_input")
                )
                OutlinedTextField(
                    value = progress.interviewPlan,
                    onValueChange = controller::updateInterviewPlan,
                    label = { Text("Interview plan (who will you ask & what do you need to learn?)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("travel_s1_plan_input")
                )
            }
        }

        // 4. Short 5 Whys or Fishbone Exercise
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Root-Cause Exploration (Choose One)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "Explore possible causes without assuming they are proven facts yet. Complete at least 2 entries.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = progress.rootCauseMode == "5_WHYS",
                        onClick = { controller.setRootCauseMode("5_WHYS") },
                        label = { Text("5 Whys") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = progress.rootCauseMode == "FISHBONE",
                        onClick = { controller.setRootCauseMode("FISHBONE") },
                        label = { Text("Fishbone") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                val prompts = if (progress.rootCauseMode == "FISHBONE") {
                    GuidedTravelDialogueEngine.fishboneCategories().mapIndexed { idx, cat -> "fb_$idx" to cat }
                } else {
                    GuidedTravelDialogueEngine.fiveWhyPrompts().mapIndexed { idx, prompt -> "why_$idx" to prompt }
                }
                prompts.forEach { (key, label) ->
                    OutlinedTextField(
                        value = progress.rootCauseEntries[key].orEmpty(),
                        onValueChange = { controller.updateRootCauseEntry(key, it) },
                        label = { Text(label) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("travel_rc_$key")
                    )
                }
            }
        }

        // 5. PESTLE vs Internal Process Exercise
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("PESTLE Context vs Internal Process", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "Sort each factor. Watch out for issues that are internal workflow problems rather than external PESTLE factors.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                pestleItems.forEach { item ->
                    val chosen = progress.pestleAssignments[item.id]
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(item.statement, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                GuidedTravelDialogueEngine.pestleCategories.forEach { category ->
                                    FilterChip(
                                        selected = chosen == category,
                                        onClick = { controller.assignPestleCategory(item.id, category) },
                                        label = { Text(category) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Evidence to Support or Challenge the Hypothesis
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Test Your Hypothesis", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = progress.supportingEvidenceIdea,
                    onValueChange = controller::updateSupportingEvidenceIdea,
                    label = { Text("What evidence would SUPPORT your proposed cause?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("travel_s1_support_input")
                )
                OutlinedTextField(
                    value = progress.challengingEvidenceIdea,
                    onValueChange = controller::updateChallengingEvidenceIdea,
                    label = { Text("What evidence would CHALLENGE or disprove it?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("travel_s1_challenge_input")
                )
            }
        }

        // Hint + Verify Actions
        if (hintLevel >= 1) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BadgeSky.copy(alpha = 0.12f),
                border = BorderStroke(0.5.dp, BadgeSky.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (hintLevel == 1) {
                        "Guiding Question: Which statements in Sam's memo are observed numbers (E01/E02), and which are unverified guesses? And is staff retyping emails an external market factor or an internal process issue?"
                    } else {
                        "Worked Example (Assisted): Problem = '270 of 1,000 sessions leave at payment, 180 while availability is pending.' Measure = M1. Hypothesis = 'Unclear pending status may contribute to exits' — test by comparing pending messaging vs spinner, and separate internal process friction (retyping) from external Technological/Economic factors."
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
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag("travel_s1_check_feedback")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Check these items before moving to Interviews:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    check.missingOrFixHints.forEach { hint ->
                        Text("• $hint", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    if (hintLevel < 2) {
                        hintLevel += 1
                        if (hintLevel == 2) controller.markStage1Assisted()
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("travel_s1_hint_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (hintLevel == 0) "Hint" else if (hintLevel == 1) "Show Example" else "Assisted")
            }
            Button(
                onClick = controller::verifyStage1Discovery,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("travel_s1_verify_button")
            ) {
                Text(if (progress.stage1Verified) "Re-check & Go to Interviews" else "Verify Stage 1 Discovery")
            }
        }
    }
}

@Composable
fun TravelStage2InterviewsView(
    pkg: TravelCasePackage,
    progress: TravelCaseUserProgress,
    lastCheck: TravelStageCheckResult?,
    controller: GuidedTravelCaseController
) {
    val activeStakeholder = pkg.stakeholders.firstOrNull { it.id == progress.selectedStakeholderId }
        ?: pkg.stakeholders.first()
    var questionDraft by remember(activeStakeholder.id) { mutableStateOf("") }
    var showExamplePrompt by remember(activeStakeholder.id) { mutableStateOf(false) }
    val thread = progress.chatMessagesByStakeholder[activeStakeholder.id].orEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Stakeholder Picker (4 JSON Stakeholders)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(pkg.stakeholders, key = { it.id }) { stakeholder ->
                val isSelected = stakeholder.id == activeStakeholder.id
                val askedCount = progress.chatMessagesByStakeholder[stakeholder.id]?.count { it.fromLearner } ?: 0
                val hasSummary = progress.stakeholderSummaries[stakeholder.id]?.trim().orEmpty().length >= 10
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 0.75.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { controller.selectStakeholder(stakeholder.id) }
                        .testTag("travel_stakeholder_${stakeholder.id}")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = stakeholder.name + if (hasSummary) " ✓" else "",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${stakeholder.role} · $askedCount Q",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 2. Interview Thread (Learner asks own question FIRST; suggested prompt optional)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${activeStakeholder.name} · ${activeStakeholder.role}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Goal: ${activeStakeholder.goal}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (thread.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Ask ${activeStakeholder.name} a question in your own words to uncover evidence. Avoid leading assumptions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        thread.forEach { msg ->
                            val isSavedFact = msg.evidenceId != null &&
                                progress.notesAndEvidence.any { it.evidenceId == msg.evidenceId && it.entryType == EvidenceEntryType.FACT }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (msg.fromLearner) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (msg.fromLearner) "You" else activeStakeholder.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        msg.questionStyle?.takeIf { !msg.fromLearner }?.let { style ->
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (style == TravelQuestionStyle.LEADING) {
                                                    BadgeAmber.copy(alpha = 0.2f)
                                                } else {
                                                    BadgeSky.copy(alpha = 0.16f)
                                                }
                                            ) {
                                                Text(
                                                    text = style.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(msg.text, style = MaterialTheme.typography.bodySmall)
                                    if (!msg.fromLearner && !msg.coachingNote.isNullOrBlank()) {
                                        Text(
                                            text = "Coach: ${msg.coachingNote}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (!msg.fromLearner && msg.evidenceId != null) {
                                        TextButton(
                                            onClick = {
                                                controller.addEvidenceNote(
                                                    entryType = EvidenceEntryType.FACT,
                                                    text = msg.text,
                                                    source = msg.evidenceSource ?: activeStakeholder.role,
                                                    questionAsked = msg.questionTrigger.orEmpty(),
                                                    evidenceId = msg.evidenceId
                                                )
                                            },
                                            enabled = !isSavedFact,
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isSavedFact) Icons.Rounded.CheckCircle else Icons.Rounded.BookmarkAdd,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                if (isSavedFact) "${msg.evidenceId} saved in Evidence" else "Save ${msg.evidenceId} to Evidence & Notes"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Question Input (Empty by default!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = questionDraft,
                        onValueChange = { questionDraft = it },
                        placeholder = { Text("Type your own question for ${activeStakeholder.name}...") },
                        maxLines = 3,
                        modifier = Modifier.weight(1f).testTag("travel_interview_input")
                    )
                    Button(
                        onClick = {
                            if (questionDraft.isNotBlank()) {
                                controller.askStakeholderQuestion(activeStakeholder.id, questionDraft)
                                questionDraft = ""
                            }
                        },
                        enabled = questionDraft.isNotBlank(),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("travel_interview_send")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Ask question", modifier = Modifier.size(18.dp))
                    }
                }

                // Optional Suggested Question (Collapsed by default; marks assisted only if used!)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            showExamplePrompt = !showExamplePrompt
                            if (showExamplePrompt) controller.markStage2Assisted()
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("travel_show_example_question")
                    ) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (showExamplePrompt) "Hide optional example" else "Need an example question? (optional)")
                    }
                }
                if (showExamplePrompt) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BadgeSky.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Optional topic cue (Assisted): \"${activeStakeholder.topic}\"",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "After the first reply, ask a follow-up about why, exceptions, or evidence.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                OutlinedTextField(
                    value = progress.stakeholderSummaries[activeStakeholder.id].orEmpty(),
                    onValueChange = { controller.updateStakeholderSummary(activeStakeholder.id, it) },
                    label = { Text("Summarise what you heard from ${activeStakeholder.name}") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("travel_summary_${activeStakeholder.id}")
                )
            }
        }

        // 3. Tap-to-Place Power/Interest Grid (Accessible alternative to dragging)
        TravelPowerInterestGridCard(
            stakeholders = pkg.stakeholders,
            placements = progress.powerInterestPlacements,
            onPlaceStakeholder = controller::placeStakeholderOnGrid
        )

        lastCheck?.takeIf { !it.isValid }?.let { check ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BadgeAmber.copy(alpha = 0.14f),
                border = BorderStroke(0.75.dp, BadgeAmber.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag("travel_s2_check_feedback")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Complete these before finishing Stage 2:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    check.missingOrFixHints.forEach { hint ->
                        Text("• $hint", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        Button(
            onClick = controller::verifyStage2Interviews,
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("travel_s2_verify_button")
        ) {
            Text(if (progress.stage2Verified) "Stage 2 Verified ✓" else "Verify Stage 2 Interviews")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TravelPowerInterestGridCard(
    stakeholders: List<TravelStakeholder>,
    placements: Map<String, String>,
    onPlaceStakeholder: (stakeholderId: String, quadrant: PowerInterestQuadrant) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.GridView, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Column {
                    Text("Power / Interest Grid (Tap to Place)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Accessible tap controls: choose the right quadrant for each stakeholder.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            stakeholders.forEach { stakeholder ->
                val placed = PowerInterestQuadrant.fromKey(placements[stakeholder.id])
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${stakeholder.name} (${stakeholder.role})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            PowerInterestQuadrant.entries.forEach { q ->
                                FilterChip(
                                    selected = placed == q,
                                    onClick = { onPlaceStakeholder(stakeholder.id, q) },
                                    label = { Text(q.label) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("grid_${stakeholder.id}_${q.name}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TravelEvidenceNotesDrawer(
    projectId: String,
    entries: List<EvidenceNoteEntry>,
    onAddEntry: (EvidenceEntryType, text: String, source: String) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var filter by remember { mutableStateOf<EvidenceEntryType?>(null) }
    var newType by remember { mutableStateOf(EvidenceEntryType.ASSUMPTION) }
    var newText by remember { mutableStateOf("") }
    var newSource by remember { mutableStateOf("") }

    val visibleEntries = remember(entries, filter) {
        if (filter == null) entries else entries.filter { it.entryType == filter }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Evidence & Notes · $projectId",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Facts, assumptions, open questions, and decisions stay separated locally for this project.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = filter == null,
                        onClick = { filter = null },
                        label = { Text("All (${entries.size})") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                items(EvidenceEntryType.entries) { type ->
                    val count = entries.count { it.entryType == type }
                    FilterChip(
                        selected = filter == type,
                        onClick = { filter = type },
                        label = { Text("${type.label} ($count)") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            // Quick manual entry
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(EvidenceEntryType.entries) { type ->
                            FilterChip(
                                selected = newType == type,
                                onClick = { newType = type },
                                label = { Text(type.label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newText,
                        onValueChange = { newText = it },
                        label = { Text("Add ${newType.label.lowercase()}") },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("evidence_drawer_text_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newSource,
                            onValueChange = { newSource = it },
                            label = { Text("Source (optional)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (newText.isNotBlank()) {
                                    onAddEntry(newType, newText, newSource)
                                    newText = ""
                                    newSource = ""
                                }
                            },
                            enabled = newText.isNotBlank(),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("evidence_drawer_save_button")
                        ) {
                            Text("Save")
                        }
                    }
                }
            }

            if (visibleEntries.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No entries yet. Save facts from Stage 1/2 or log assumptions, open questions, and decisions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visibleEntries, key = { it.id }) { entry ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    val badgeColor = when (entry.entryType) {
                                        EvidenceEntryType.FACT -> BadgeEmerald
                                        EvidenceEntryType.ASSUMPTION -> BadgeAmber
                                        EvidenceEntryType.OPEN_QUESTION -> BadgeSky
                                        EvidenceEntryType.DECISION -> MaterialTheme.colorScheme.primary
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = badgeColor.copy(alpha = 0.16f)) {
                                            Text(
                                                text = entry.entryType.label + (entry.evidenceId?.let { " · $it" } ?: ""),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = entry.projectId,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(entry.text, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = buildString {
                                            append("Source: ${entry.source}")
                                            if (entry.questionAsked.isNotBlank()) {
                                                append(" · Q: \"${entry.questionAsked}\"")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteEntry(entry.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove note", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
