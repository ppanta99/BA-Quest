package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BAProject
import com.example.data.model.CurrentMission
import com.example.data.model.CurrentMissionResolver
import com.example.data.model.DiscoveryFeedbackState
import com.example.data.model.DiscoveryMentorFeedback
import com.example.data.model.DiscoveryRubricItem
import com.example.data.model.DiscoveryTranscriptEntry
import com.example.data.model.FirstTimeDiscoveryPolicy
import com.example.data.model.GuidedDiscoveryBrief
import com.example.data.model.GuidedDiscoveryStage
import com.example.data.model.QuizAttempt
import com.example.ui.components.ErrorBanner
import com.example.ui.theme.BAQuestBorders
import com.example.ui.theme.BAQuestRadii
import com.example.ui.theme.BAQuestSpacing
import com.example.ui.theme.BAQuestTouchTargets
import com.example.ui.theme.baQuestColors

/**
 * Full-focus first-time choice screen shown once right after Google Sign-In or Guest access
 * for genuinely new learners. Returning users never see this screen.
 */
@Composable
fun FirstTimeDiscoveryChoiceScreen(
    isStartingMission: Boolean,
    errorMessage: String?,
    onDismissError: () -> Unit,
    onTryMission: () -> Unit,
    onSkipToProjects: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = BAQuestSpacing.screenHorizontalWide, vertical = BAQuestSpacing.section),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.md)
            ) {
                Surface(
                    shape = RoundedCornerShape(BAQuestRadii.pill),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.first_time_choice_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = stringResource(R.string.first_time_choice_icon_desc),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.first_time_choice_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = stringResource(R.string.first_time_choice_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // Clear 3-step visual summary of what the learner will do and which skill is practised
                Surface(
                    shape = RoundedCornerShape(BAQuestRadii.card),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(BAQuestBorders.Hairline, MaterialTheme.baQuestColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(BAQuestSpacing.cardPadding),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.first_time_skill_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.first_time_skill_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        ChoiceStepRow(
                            icon = Icons.Rounded.BusinessCenter,
                            text = stringResource(R.string.first_time_step_1)
                        )
                        ChoiceStepRow(
                            icon = Icons.Rounded.Forum,
                            text = stringResource(R.string.first_time_step_2)
                        )
                        ChoiceStepRow(
                            icon = Icons.Rounded.EditNote,
                            text = stringResource(R.string.first_time_step_3)
                        )
                    }
                }

                if (errorMessage != null) {
                    ErrorBanner(
                        message = errorMessage,
                        onDismiss = onDismissError
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onTryMission,
                    enabled = !isStartingMission,
                    shape = RoundedCornerShape(BAQuestRadii.button),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("first_time_try_mission_button")
                ) {
                    if (isStartingMission) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.first_time_starting_mission),
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.first_time_try_mission_cta),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                OutlinedButton(
                    onClick = onSkipToProjects,
                    enabled = !isStartingMission,
                    shape = RoundedCornerShape(BAQuestRadii.button),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("first_time_skip_to_projects_button")
                ) {
                    Text(
                        text = stringResource(R.string.first_time_skip_to_projects_cta),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ChoiceStepRow(
    icon: ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(BAQuestRadii.chip))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Single guided discovery mission screen reusing the learner's real active beginner project,
 * existing Stakeholder Chat, and existing `analysisWorkspace.problemStatementNote`.
 */
@Composable
fun GuidedDiscoveryScreen(
    project: BAProject?,
    quizAttempts: List<QuizAttempt>,
    stage: GuidedDiscoveryStage,
    feedbackState: DiscoveryFeedbackState,
    onStartInterview: (GuidedDiscoveryBrief) -> Unit,
    onOpenNotesStage: () -> Unit,
    onOpenBriefStage: () -> Unit,
    onSaveProblemStatement: (String) -> Unit,
    onRequestMentorFeedback: (String) -> Unit,
    onDismissFeedbackError: () -> Unit,
    onContinueToNextTask: (CurrentMission) -> Unit,
    onExitToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        when (stage) {
            GuidedDiscoveryStage.NOTES -> onOpenBriefStage()
            GuidedDiscoveryStage.BRIEF -> onExitToHome()
        }
    }

    if (project == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(BAQuestSpacing.screenHorizontalWide),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.elementGap),
                modifier = Modifier.widthIn(max = 420.dp)
            ) {
                Text(
                    text = stringResource(R.string.guided_discovery_no_project_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.guided_discovery_no_project_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onExitToHome,
                    modifier = Modifier
                        .heightIn(min = BAQuestTouchTargets.CompactButtonHeight)
                        .testTag("guided_discovery_back_home_button")
                ) {
                    Text(stringResource(R.string.guided_discovery_back_home))
                }
            }
        }
        return
    }

    val brief = remember(project) { FirstTimeDiscoveryPolicy.buildBrief(project) }
    val transcript = remember(project.chatsByPersona, brief.targetPersona) {
        FirstTimeDiscoveryPolicy.buildTranscript(project, brief.targetPersona)
    }
    val hasStakeholderMessages = remember(transcript) {
        transcript.any { !it.isLearner } || transcript.isNotEmpty()
    }

    when (stage) {
        GuidedDiscoveryStage.BRIEF -> GuidedDiscoveryBriefContent(
            brief = brief,
            hasExistingConversation = hasStakeholderMessages,
            onStartInterview = { onStartInterview(brief) },
            onWriteNotesNow = onOpenNotesStage,
            onExitToProjects = onExitToHome,
            modifier = modifier
        )

        GuidedDiscoveryStage.NOTES -> {
            val nextMission = remember(project, quizAttempts) {
                CurrentMissionResolver.resolveMission(project, quizAttempts)
            }
            GuidedDiscoveryNotesContent(
                project = project,
                brief = brief,
                transcript = transcript,
                feedbackState = feedbackState,
                nextMission = nextMission,
                onAskAnotherQuestion = { onStartInterview(brief) },
                onViewBrief = onOpenBriefStage,
                onSaveNotes = onSaveProblemStatement,
                onRequestFeedback = onRequestMentorFeedback,
                onDismissFeedbackError = onDismissFeedbackError,
                onContinueToNextTask = { onContinueToNextTask(nextMission) },
                onBackToHome = onExitToHome,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun GuidedDiscoveryBriefContent(
    brief: GuidedDiscoveryBrief,
    hasExistingConversation: Boolean,
    onStartInterview: () -> Unit,
    onWriteNotesNow: () -> Unit,
    onExitToProjects: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = BAQuestTouchTargets.MaxContentWidth)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = BAQuestSpacing.screenHorizontal, vertical = BAQuestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.elementGap)
        ) {
            // Mission header pill + company context
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(BAQuestRadii.pill),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = stringResource(R.string.guided_discovery_badge, brief.estimatedMinutes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Text(
                    text = "${brief.companyName} · ${brief.domain}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }

            // 1. Business Situation
            DiscoverySectionCard(
                icon = Icons.Rounded.BusinessCenter,
                overline = stringResource(R.string.guided_discovery_section_situation),
                title = brief.projectTitle
            ) {
                Text(
                    text = brief.businessSituation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (brief.businessGoal.isNotBlank() && brief.businessGoal != brief.businessSituation) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.guided_discovery_goal_prefix, brief.businessGoal),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!brief.keyMetric.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(BAQuestRadii.chip),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = stringResource(R.string.guided_discovery_metric_prefix, brief.keyMetric),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // 2. BA Skill Being Practised
            DiscoverySectionCard(
                icon = Icons.Rounded.School,
                overline = stringResource(R.string.guided_discovery_section_skill),
                title = brief.skillTitle
            ) {
                Text(
                    text = brief.skillDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // 3. What You Must Produce
            DiscoverySectionCard(
                icon = Icons.Rounded.EditNote,
                overline = stringResource(R.string.guided_discovery_section_deliverable),
                title = brief.expectedDeliverable
            ) {
                Text(
                    text = brief.deliverableDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // 4. How Your Work Will Be Assessed
            DiscoverySectionCard(
                icon = Icons.AutoMirrored.Rounded.FactCheck,
                overline = stringResource(R.string.guided_discovery_section_rubric),
                title = stringResource(R.string.guided_discovery_rubric_title)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    brief.assessmentRubric.forEach { item ->
                        RubricChecklistRow(item = item)
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onStartInterview,
                shape = RoundedCornerShape(BAQuestRadii.button),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("guided_discovery_start_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChatBubbleOutline,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.guided_discovery_interview_cta, brief.targetPersona.personName),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (hasExistingConversation) {
                FilledTonalButton(
                    onClick = onWriteNotesNow,
                    shape = RoundedCornerShape(BAQuestRadii.button),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = BAQuestTouchTargets.CompactButtonHeight)
                        .testTag("guided_discovery_open_notes_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.guided_discovery_write_notes_cta),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            TextButton(
                onClick = onExitToProjects,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .heightIn(min = BAQuestTouchTargets.CompactButtonHeight)
                    .testTag("guided_discovery_exit_button")
            ) {
                Text(
                    text = stringResource(R.string.first_time_skip_to_projects_cta),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(BAQuestSpacing.sm))
        }
    }
}

@Composable
private fun GuidedDiscoveryNotesContent(
    project: BAProject,
    brief: GuidedDiscoveryBrief,
    transcript: List<DiscoveryTranscriptEntry>,
    feedbackState: DiscoveryFeedbackState,
    nextMission: CurrentMission,
    onAskAnotherQuestion: () -> Unit,
    onViewBrief: () -> Unit,
    onSaveNotes: (String) -> Unit,
    onRequestFeedback: (String) -> Unit,
    onDismissFeedbackError: () -> Unit,
    onContinueToNextTask: () -> Unit,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val savedNote = project.analysisWorkspace.problemStatementNote
    var draftText by rememberSaveable(project.id) { mutableStateOf(savedNote) }
    var transcriptExpanded by rememberSaveable(project.id) { mutableStateOf(transcript.isNotEmpty()) }
    var showRubricSelfCheck by rememberSaveable(project.id) { mutableStateOf(false) }

    // Keep editor synced if persisted note updates externally while editor is blank
    LaunchedEffect(savedNote) {
        if (draftText.isBlank() && savedNote.isNotBlank()) {
            draftText = savedNote
        }
    }

    val isSavedUpToDate = draftText.trim().isNotBlank() && draftText.trim() == savedNote.trim()
    val isLoadingFeedback = feedbackState is DiscoveryFeedbackState.Loading

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = BAQuestTouchTargets.MaxContentWidth)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = BAQuestSpacing.screenHorizontal, vertical = BAQuestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.elementGap)
        ) {
            // Header row with quick jump back to mission brief
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(BAQuestRadii.pill),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = stringResource(R.string.guided_discovery_notes_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                TextButton(
                    onClick = onViewBrief,
                    modifier = Modifier
                        .heightIn(min = BAQuestTouchTargets.MinTarget)
                        .testTag("guided_discovery_view_brief_button")
                ) {
                    Text(
                        text = stringResource(R.string.guided_discovery_view_brief),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            // 1. Collapsible Stakeholder Interview Transcript Reference
            Surface(
                shape = RoundedCornerShape(BAQuestRadii.card),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(BAQuestBorders.Hairline, MaterialTheme.baQuestColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = BAQuestTouchTargets.MinTarget)
                            .clickable { transcriptExpanded = !transcriptExpanded }
                            .padding(horizontal = BAQuestSpacing.cardPadding, vertical = 12.dp)
                            .testTag("guided_discovery_transcript_toggle"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.guided_discovery_transcript_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (transcript.isEmpty()) {
                                    stringResource(R.string.guided_discovery_transcript_empty_short)
                                } else {
                                    stringResource(
                                        R.string.guided_discovery_transcript_count,
                                        transcript.size,
                                        brief.targetPersona.personName
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (transcriptExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (transcriptExpanded) {
                                stringResource(R.string.guided_discovery_collapse_transcript)
                            } else {
                                stringResource(R.string.guided_discovery_expand_transcript)
                            },
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = transcriptExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = BAQuestSpacing.cardPadding,
                                    end = BAQuestSpacing.cardPadding,
                                    bottom = BAQuestSpacing.cardPadding
                                ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            if (transcript.isEmpty()) {
                                Text(
                                    text = stringResource(
                                        R.string.guided_discovery_transcript_empty_body,
                                        brief.targetPersona.personName
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                transcript.takeLast(12).forEach { entry ->
                                    TranscriptEntryRow(entry = entry)
                                }
                            }
                            TextButton(
                                onClick = onAskAnotherQuestion,
                                modifier = Modifier
                                    .heightIn(min = BAQuestTouchTargets.MinTarget)
                                    .testTag("guided_discovery_ask_more_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChatBubbleOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        R.string.guided_discovery_ask_more_cta,
                                        brief.targetPersona.personName
                                    ),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // 2. Learner's Problem Statement Editor (saved to existing problemStatementNote)
            DiscoverySectionCard(
                icon = Icons.Rounded.EditNote,
                overline = stringResource(R.string.guided_discovery_notes_overline),
                title = stringResource(R.string.guided_discovery_notes_prompt_title)
            ) {
                Text(
                    text = stringResource(R.string.guided_discovery_notes_prompt_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.guided_discovery_problem_placeholder),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    minLines = 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(BAQuestRadii.button),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guided_discovery_problem_statement_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (isSavedUpToDate) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.baQuestColors.success,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.guided_discovery_notes_saved_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.baQuestColors.success,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.guided_discovery_notes_save_location),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${draftText.trim().length} chars",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSaveNotes(draftText) },
                        enabled = draftText.isNotBlank() && !isLoadingFeedback,
                        shape = RoundedCornerShape(BAQuestRadii.button),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = BAQuestTouchTargets.CompactButtonHeight)
                            .testTag("guided_discovery_save_notes_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.guided_discovery_save_notes_cta),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    FilledTonalButton(
                        onClick = { onRequestFeedback(draftText) },
                        enabled = draftText.isNotBlank() && !isLoadingFeedback,
                        shape = RoundedCornerShape(BAQuestRadii.button),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = BAQuestTouchTargets.CompactButtonHeight)
                            .testTag("guided_discovery_mentor_feedback_button")
                    ) {
                        if (isLoadingFeedback) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.guided_discovery_feedback_loading),
                                style = MaterialTheme.typography.labelLarge
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.guided_discovery_mentor_feedback_cta),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // 3. AI Mentor Coaching Feedback Panel (no fake/mock fallback when key missing)
            when (feedbackState) {
                DiscoveryFeedbackState.Idle -> Unit
                DiscoveryFeedbackState.Loading -> {
                    Surface(
                        shape = RoundedCornerShape(BAQuestRadii.card),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(BAQuestSpacing.cardPadding),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = stringResource(R.string.guided_discovery_feedback_loading_detail),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                is DiscoveryFeedbackState.Success -> {
                    MentorFeedbackSuccessCard(feedback = feedbackState.feedback)
                }

                is DiscoveryFeedbackState.Unavailable -> {
                    MentorFeedbackUnavailableCard(
                        reason = feedbackState.reason,
                        rubric = brief.assessmentRubric
                    )
                }

                is DiscoveryFeedbackState.Error -> {
                    ErrorBanner(
                        message = feedbackState.message,
                        onDismiss = onDismissFeedbackError
                    )
                }
            }

            // Optional expandable rubric reminder for self-review before asking AI Mentor
            if (feedbackState !is DiscoveryFeedbackState.Unavailable) {
                Surface(
                    shape = RoundedCornerShape(BAQuestRadii.card),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(BAQuestBorders.Hairline, MaterialTheme.baQuestColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = BAQuestTouchTargets.MinTarget)
                                .clickable { showRubricSelfCheck = !showRubricSelfCheck }
                                .padding(horizontal = BAQuestSpacing.cardPadding, vertical = 10.dp)
                                .testTag("guided_discovery_rubric_toggle"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.FactCheck,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.guided_discovery_rubric_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (showRubricSelfCheck) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AnimatedVisibility(visible = showRubricSelfCheck) {
                            Column(
                                modifier = Modifier.padding(
                                    start = BAQuestSpacing.cardPadding,
                                    end = BAQuestSpacing.cardPadding,
                                    bottom = BAQuestSpacing.cardPadding
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                brief.assessmentRubric.forEach { item ->
                                    RubricChecklistRow(item = item)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Next Task Card resolved dynamically from CurrentMissionResolver
            DiscoverySectionCard(
                icon = Icons.Rounded.Flag,
                overline = stringResource(R.string.guided_discovery_next_task_overline),
                title = nextMission.title
            ) {
                Text(
                    text = nextMission.phaseLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = nextMission.expectedDeliverable,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onContinueToNextTask,
                    shape = RoundedCornerShape(BAQuestRadii.button),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = BAQuestTouchTargets.CompactButtonHeight)
                        .testTag("guided_discovery_next_task_button")
                ) {
                    Text(
                        text = stringResource(R.string.guided_discovery_next_task_cta),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(
                    onClick = onBackToHome,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .heightIn(min = BAQuestTouchTargets.MinTarget)
                        .testTag("guided_discovery_back_home_button")
                ) {
                    Text(
                        text = stringResource(R.string.guided_discovery_back_home),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(BAQuestSpacing.sm))
        }
    }
}

@Composable
private fun DiscoverySectionCard(
    icon: ImageVector,
    overline: String,
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(BAQuestRadii.card),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(BAQuestBorders.Hairline, MaterialTheme.baQuestColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(BAQuestSpacing.cardPadding)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = overline,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun RubricChecklistRow(item: DiscoveryRubricItem) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Rounded.TaskAlt,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = item.explanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TranscriptEntryRow(entry: DiscoveryTranscriptEntry) {
    Surface(
        shape = RoundedCornerShape(BAQuestRadii.chip),
        color = if (entry.isLearner) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = entry.speakerLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (entry.isLearner) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = entry.text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun MentorFeedbackSuccessCard(feedback: DiscoveryMentorFeedback) {
    Surface(
        shape = RoundedCornerShape(BAQuestRadii.card),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(BAQuestBorders.Hairline, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("guided_discovery_feedback_card")
    ) {
        Column(
            modifier = Modifier.padding(BAQuestSpacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.guided_discovery_feedback_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (feedback.rawFallback != null) {
                Text(
                    text = feedback.rawFallback,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                FeedbackPointBlock(
                    icon = Icons.Rounded.CheckCircle,
                    tint = MaterialTheme.baQuestColors.success,
                    label = stringResource(R.string.guided_discovery_feedback_strength),
                    body = feedback.strength
                )
                FeedbackPointBlock(
                    icon = Icons.Rounded.WarningAmber,
                    tint = MaterialTheme.baQuestColors.warning,
                    label = stringResource(R.string.guided_discovery_feedback_missing),
                    body = feedback.missingPoint
                )
                FeedbackPointBlock(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    tint = MaterialTheme.colorScheme.primary,
                    label = stringResource(R.string.guided_discovery_feedback_question),
                    body = feedback.followUpQuestion
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(R.string.guided_discovery_feedback_revise_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FeedbackPointBlock(
    icon: ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    label: String,
    body: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun MentorFeedbackUnavailableCard(
    reason: String,
    rubric: List<DiscoveryRubricItem>
) {
    Surface(
        shape = RoundedCornerShape(BAQuestRadii.card),
        color = MaterialTheme.baQuestColors.warningContainer.copy(alpha = 0.65f),
        border = BorderStroke(BAQuestBorders.Hairline, MaterialTheme.baQuestColors.warning.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("guided_discovery_feedback_unavailable_card")
    ) {
        Column(
            modifier = Modifier.padding(BAQuestSpacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.baQuestColors.onWarningContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.guided_discovery_feedback_unavailable_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.baQuestColors.onWarningContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.baQuestColors.onWarningContainer
            )
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.baQuestColors.onWarningContainer.copy(alpha = 0.2f)
            )
            Text(
                text = stringResource(R.string.guided_discovery_self_check_heading),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.baQuestColors.onWarningContainer,
                fontWeight = FontWeight.SemiBold
            )
            rubric.forEach { item ->
                RubricChecklistRow(item = item)
            }
        }
    }
}
