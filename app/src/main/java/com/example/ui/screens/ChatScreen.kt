package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.BAProject
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoomMode
import com.example.data.model.MessageSender
import com.example.data.model.StakeholderPersona
import com.example.ui.components.ErrorBanner
import com.example.ui.components.NoActiveProjectPlaceholder
import com.example.ui.components.StakeholderAvatar
import com.example.ui.components.widthClassFor
import com.example.ui.voice.MeetingVoiceController
import com.example.ui.voice.SpokenTurn
import com.example.ui.voice.StakeholderMood
import com.example.ui.voice.voiceProfileFor
import com.example.viewmodel.BAQuestUiState
import com.example.viewmodel.ProjectPhase
import com.example.viewmodel.RapportTier
import com.example.viewmodel.StakeholderBehavioralProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal object ChatLayoutDefaults {
    const val BEHAVIORAL_PROFILE_EXPANDED_BY_DEFAULT = false
    const val COLLABORATION_SCORES_EXPANDED_BY_DEFAULT = false
    const val SUGGESTED_QUESTIONS_EXPANDED_BY_DEFAULT = false
    const val ROUNDTABLE_TABLE_EXPANDED_BY_DEFAULT = false
    const val INPUT_ACTION_MIN_TOUCH_TARGET_DP = 48
}

@Composable
fun ChatScreen(
    uiState: BAQuestUiState,
    onSelectPersona: (StakeholderPersona) -> Unit,
    onSelectChatRoomMode: (ChatRoomMode) -> Unit,
    onToggleRoundtableParticipant: (StakeholderPersona) -> Unit,
    onToggleMentorMode: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onUpdatePersonaPitch: (StakeholderPersona, Float) -> Unit,
    onApplyMaxContrastPitches: () -> Unit,
    onResetVoicePitches: () -> Unit,
    onSendMessage: (String) -> Unit,
    onSendRoundtableMessage: (String) -> Unit,
    onToggleDecisionPin: (projectId: String, personaKey: String, messageId: String) -> Unit,
    onOpenMeetingLog: () -> Unit,
    onDismissError: () -> Unit,
    onNavigateToProjects: () -> Unit,
    onConsumeChatDraft: () -> Unit = {},
    isGuidedDiscoveryActive: Boolean = false,
    onWriteDiscoveryNotes: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val activeProject = uiState.activeProject
    if (activeProject == null) {
        NoActiveProjectPlaceholder(
            featureTitle = "Stakeholder Meeting Room",
            featureHint = "Generate a project first to interview your Business Stakeholder, Product Owner, Software Developer, and QA Tester.",
            onNavigateToProjects = onNavigateToProjects,
            modifier = modifier
        )
        return
    }

    val context = LocalContext.current
    val voiceController = remember(context) { MeetingVoiceController(context) }
    val voiceState by voiceController.state.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.personaVoicePitchOverrides) {
        voiceController.updateCustomPitchOverrides(uiState.personaVoicePitchOverrides)
    }

    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    var inputText by rememberSaveable { mutableStateOf("") }
    var lastAutoSpokenOneOnOneId by rememberSaveable { mutableStateOf<String?>(null) }
    var lastAutoSpokenRoundtableId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.pendingChatDraft) {
        val draft = uiState.pendingChatDraft
        if (!draft.isNullOrBlank()) {
            inputText = draft
            onConsumeChatDraft()
        }
    }

    val isRoundtable = uiState.chatRoomMode == ChatRoomMode.ROUNDTABLE
    val messages = if (isRoundtable) uiState.activeRoundtableMessages else uiState.activePersonaMessages
    val selectedPersona = uiState.selectedPersona
    val listState = rememberLazyListState()

    LaunchedEffect(selectedPersona, uiState.chatRoomMode, activeProject.id) {
        voiceController.stopSpeaking()
        if (isRoundtable) {
            lastAutoSpokenRoundtableId = uiState.activeRoundtableMessages.lastOrNull()?.id
        } else {
            lastAutoSpokenOneOnOneId = uiState.activePersonaMessages.lastOrNull()?.id
        }
    }

    // Auto-speak latest 1:1 reply in that persona's distinct voice
    val latestOneOnOne = uiState.activePersonaMessages.lastOrNull()
    LaunchedEffect(latestOneOnOne?.id, uiState.autoSpeakEnabled, isRoundtable) {
        if (
            !isRoundtable &&
            uiState.autoSpeakEnabled &&
            latestOneOnOne != null &&
            latestOneOnOne.sender == MessageSender.STAKEHOLDER &&
            latestOneOnOne.id != lastAutoSpokenOneOnOneId
        ) {
            lastAutoSpokenOneOnOneId = latestOneOnOne.id
            voiceController.speakStakeholderReply(
                messageId = latestOneOnOne.id,
                text = latestOneOnOne.text,
                persona = selectedPersona,
                mood = StakeholderMood.entries.firstOrNull { it.label.equals(latestOneOnOne.moodTag, ignoreCase = true) }
            )
        }
    }

    // Auto-speak latest Roundtable multi-stakeholder batch sequentially with distinct voices per speaker
    val latestRoundtable = uiState.activeRoundtableMessages.lastOrNull()
    LaunchedEffect(latestRoundtable?.id, uiState.autoSpeakEnabled, isRoundtable) {
        if (
            isRoundtable &&
            uiState.autoSpeakEnabled &&
            latestRoundtable != null &&
            latestRoundtable.sender == MessageSender.STAKEHOLDER &&
            latestRoundtable.id != lastAutoSpokenRoundtableId
        ) {
            val allRt = uiState.activeRoundtableMessages
            val lastUserIndex = allRt.indexOfLast { it.sender == MessageSender.USER }
            val recentBatch = if (lastUserIndex >= 0) {
                allRt.subList(lastUserIndex + 1, allRt.size)
            } else {
                listOf(latestRoundtable)
            }.filter { it.sender == MessageSender.STAKEHOLDER }

            lastAutoSpokenRoundtableId = latestRoundtable.id
            val turns = recentBatch.mapNotNull { msg ->
                val speaker = StakeholderPersona.entries.firstOrNull { it.name == msg.personaKey }
                    ?: return@mapNotNull null
                val mood = StakeholderMood.entries.firstOrNull { it.label.equals(msg.moodTag, ignoreCase = true) }
                SpokenTurn(messageId = msg.id, persona = speaker, text = msg.text, mood = mood)
            }
            if (turns.isNotEmpty()) {
                voiceController.speakRoundtableSequence(turns = turns, announceSpeakerPrefix = true)
            }
        }
    }

    val fallbackSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
            }
        }
    }

    fun beginVoiceCapture() {
        val started = voiceController.startListening(
            onPartial = { partial -> inputText = partial },
            onFinal = { finalText -> inputText = finalText }
        )
        if (!started) {
            try {
                fallbackSpeechLauncher.launch(voiceController.createFallbackRecognizerIntent())
            } catch (_: Exception) {
                voiceController.reportError("Voice recognition service is unavailable on this device.")
            }
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            beginVoiceCapture()
        } else {
            voiceController.reportError("Microphone permission denied. Enable it in Settings to use voice input.")
        }
    }

    fun handleMicTap() {
        if (voiceState.isListening) {
            voiceController.stopListening()
            return
        }
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            beginVoiceCapture()
        } else {
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(messages.size, selectedPersona, uiState.chatRoomMode, uiState.isSendingMessage) {
        if (messages.isNotEmpty() || uiState.isSendingMessage) {
            val totalCount = listState.layoutInfo.totalItemsCount
            if (totalCount > 0) {
                listState.animateScrollToItem(totalCount - 1)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .imePadding()
    ) {
        val widthClass = widthClassFor(maxWidth)
        val isTwoPane = widthClass.isTabletOrExpanded
        val bubbleMaxWidth = if (isTwoPane) 540.dp else (maxWidth * 0.85f).coerceAtMost(460.dp)
        val combinedError = uiState.errorMessage ?: voiceState.voiceStatusError

        val chatThreadPane: @Composable (Modifier) -> Unit = { paneModifier ->
            Column(modifier = paneModifier) {
                if (isTwoPane) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (isRoundtable) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${uiState.roundtableParticipants.size}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.roundtable_title),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${activeProject.title} · All stakeholders on the same table",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                StakeholderAvatar(
                                    persona = selectedPersona,
                                    size = 40.dp,
                                    isActive = true
                                )
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = selectedPersona.personName,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                                        ) {
                                            Text(
                                                text = selectedPersona.shortName.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable { voiceController.previewPersonaVoice(selectedPersona) }
                                                .testTag("tablet_preview_voice_button")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                    contentDescription = stringResource(R.string.action_preview_voice),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = voiceProfileFor(selectedPersona).voiceTag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${selectedPersona.title} · ${selectedPersona.focusSummary}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenMeetingLog)
                                .testTag("chat_open_meeting_log_button")
                        ) {
                            Text(
                                text = "View Log",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }

                if (combinedError != null) {
                    ErrorBanner(
                        message = combinedError,
                        onDismiss = {
                            onDismissError()
                            voiceController.clearError()
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        horizontal = if (isTwoPane) 24.dp else 16.dp,
                        vertical = 12.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (isRoundtable) {
                        item(key = "roundtable_conference_table_${activeProject.id}") {
                            StakeholderConferenceTableCard(
                                projectTitle = activeProject.title,
                                activeParticipants = uiState.roundtableParticipants,
                                speakingPersona = voiceState.speakingPersona,
                                speakingMessageId = voiceState.speakingMessageId,
                                personaPitchOverrides = uiState.personaVoicePitchOverrides,
                                hasDistinctDeviceVoices = voiceState.hasDistinctDeviceVoices,
                                assignedVoiceLabels = voiceState.assignedVoiceLabels,
                                totalAvailableVoices = voiceState.totalAvailableVoices,
                                stakeholderProfiles = uiState.stakeholderProfiles,
                                onToggleParticipant = onToggleRoundtableParticipant,
                                onPreviewVoice = { persona -> voiceController.previewPersonaVoice(persona) },
                                onCyclePersonaVoice = { persona -> voiceController.cyclePersonaVoice(persona) },
                                onInstallHdVoices = {
                                    runCatching {
                                        context.startActivity(voiceController.createInstallVoicesIntent())
                                    }.onFailure {
                                        voiceController.reportError("Open Android Settings → Text-to-speech to install extra HD voices.")
                                    }
                                },
                                onUpdatePersonaPitch = { persona, pitch ->
                                    voiceController.updateCustomPitchOverrides(
                                        uiState.personaVoicePitchOverrides + (persona.name to pitch)
                                    )
                                    onUpdatePersonaPitch(persona, pitch)
                                },
                                onPreviewVoiceAtPitch = { persona, pitch ->
                                    voiceController.previewPersonaVoice(
                                        persona = persona,
                                        customPitchOverride = pitch,
                                        forceRestart = true
                                    )
                                },
                                onApplyMaxContrastPitches = onApplyMaxContrastPitches,
                                onResetVoicePitches = onResetVoicePitches
                            )
                        }
                    } else {
                        val activeProfile = uiState.activePersonaProfile
                        if (activeProfile != null) {
                            item(key = "behavioral_profile_${activeProject.id}_${selectedPersona.name}") {
                                StakeholderBehavioralProfileCard(profile = activeProfile)
                            }
                        }
                    }

                    // Compact Phase Stage Goal
                    item(key = "discovery_goal_${uiState.chatRoomMode.name}_${selectedPersona.name}_${uiState.currentProjectPhase.name}") {
                        DiscoveryStageGoalCallout(
                            phase = uiState.currentProjectPhase,
                            goalCopy = if (isRoundtable) uiState.currentRoundtableGoal else uiState.currentPhaseGoal
                        )
                    }

                    if (messages.isEmpty() && !uiState.isSendingMessage) {
                        item(key = "empty_chat_prompt_${uiState.chatRoomMode.name}_${selectedPersona.name}") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_empty_thread_prompt")
                            ) {
                                Text(
                                    text = if (isRoundtable) {
                                        "No roundtable messages yet. Ask a question below or expand Suggested Questions to start alignment."
                                    } else {
                                        "Start interviewing ${selectedPersona.personName} (${selectedPersona.title}). Type or speak a question below, or open Suggested Questions."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else if (messages.isNotEmpty()) {
                        item(key = "session_timestamp_${uiState.chatRoomMode.name}") {
                            val firstTime = remember(messages.first().timestampMillis) {
                                SimpleDateFormat("h:mm a", Locale.getDefault())
                                    .format(Date(messages.first().timestampMillis))
                            }
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "TODAY $firstTime".uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        items(messages, key = { it.id }) { message ->
                            val messagePersona = StakeholderPersona.entries.firstOrNull {
                                it.name == message.personaKey
                            } ?: selectedPersona
                            CupertinoChatMessageItem(
                                message = message,
                                persona = messagePersona,
                                showRoleBadge = isRoundtable,
                                bubbleMaxWidth = bubbleMaxWidth,
                                mentorModeEnabled = uiState.mentorModeEnabled,
                                isSpeakingThisMessage = voiceState.speakingMessageId == message.id,
                                onToggleSpeak = {
                                    voiceController.speakStakeholderReply(
                                        messageId = message.id,
                                        text = message.text,
                                        persona = messagePersona,
                                        mood = StakeholderMood.entries.firstOrNull {
                                            it.label.equals(message.moodTag, ignoreCase = true)
                                        }
                                    )
                                },
                                onTogglePinDecision = {
                                    onToggleDecisionPin(activeProject.id, messagePersona.name, message.id)
                                }
                            )
                        }
                    }

                    if (uiState.isSendingMessage) {
                        item(key = "typing_indicator") {
                            if (isRoundtable) {
                                RoundtableTypingBubble(
                                    activeCount = uiState.roundtableParticipants.size,
                                    activeParticipants = uiState.roundtableParticipants
                                )
                            } else {
                                StakeholderTypingBubble(persona = selectedPersona)
                            }
                        }
                    }

                    // Collapsible Suggested Questions (collapsed by default to prioritise readable messages)
                    item(key = "discovery_probes_${uiState.chatRoomMode.name}_${selectedPersona.name}_${uiState.currentProjectPhase.name}") {
                        RecommendedDiscoveryProbesSection(
                            phase = uiState.currentProjectPhase,
                            probes = if (isRoundtable) uiState.currentRoundtableProbes else uiState.currentPhaseProbes,
                            askedTexts = messages
                                .filter { it.sender == MessageSender.USER }
                                .map { it.text }
                                .toSet(),
                            enabled = !uiState.isSendingMessage,
                            onSelectProbe = { question ->
                                if (isRoundtable) onSendRoundtableMessage(question) else onSendMessage(question)
                            }
                        )
                    }
                }

                LiveSpeakerBanner(
                    voiceState = voiceState,
                    onStopSpeaking = { voiceController.stopSpeaking() },
                    personaPitchOverrides = uiState.personaVoicePitchOverrides
                )

                AnimatedVisibility(visible = voiceState.isListening) {
                    ListeningIndicatorBar(
                        partialText = voiceState.partialTranscript,
                        onStop = { voiceController.stopListening() }
                    )
                }

                if (isRoundtable) {
                    RoundtableMentionBar(
                        activeParticipants = uiState.roundtableParticipants,
                        onInsertMention = { mention ->
                            inputText = if (inputText.isBlank()) mention else "$inputText $mention"
                        }
                    )
                }

                if (isGuidedDiscoveryActive && messages.isNotEmpty() && onWriteDiscoveryNotes != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(
                            0.5.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (isTwoPane) 24.dp else 16.dp,
                                vertical = 6.dp
                            )
                            .testTag("chat_guided_discovery_banner")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.chat_guided_ready_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(R.string.chat_guided_ready_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = onWriteDiscoveryNotes,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("chat_write_discovery_notes_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EditNote,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.guided_discovery_write_notes_cta),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Apple Messages Minimalist Pill Input Bar
                CupertinoChatInputBar(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = when {
                        voiceState.isListening -> "Listening..."
                        isRoundtable -> stringResource(R.string.roundtable_input_placeholder)
                        else -> "Ask ${selectedPersona.personName}..."
                    },
                    isListening = voiceState.isListening,
                    isSending = uiState.isSendingMessage,
                    onMicClick = { handleMicTap() },
                    onSendClick = {
                        if (inputText.isNotBlank() && !uiState.isSendingMessage) {
                            voiceController.stopListening()
                            if (isRoundtable) {
                                onSendRoundtableMessage(inputText)
                            } else {
                                onSendMessage(inputText)
                            }
                            inputText = ""
                        }
                    },
                    horizontalPadding = if (isTwoPane) 24.dp else 16.dp
                )
            }
        }

        if (isTwoPane) {
            Row(modifier = Modifier.fillMaxSize()) {
                ChatTabletSidebar(
                    project = activeProject,
                    phase = uiState.currentProjectPhase,
                    chatRoomMode = uiState.chatRoomMode,
                    seatedCount = uiState.roundtableParticipants.size,
                    selectedPersona = selectedPersona,
                    speakingPersona = voiceState.speakingPersona,
                    stakeholderProfiles = uiState.stakeholderProfiles,
                    autoSpeakEnabled = uiState.autoSpeakEnabled,
                    mentorModeEnabled = uiState.mentorModeEnabled,
                    onSelectChatRoomMode = onSelectChatRoomMode,
                    onSelectPersona = onSelectPersona,
                    onPreviewVoice = { persona -> voiceController.previewPersonaVoice(persona) },
                    onToggleAutoSpeak = { enabled ->
                        if (!enabled) voiceController.stopSpeaking()
                        onToggleAutoSpeak(enabled)
                    },
                    onToggleMentorMode = onToggleMentorMode,
                    modifier = Modifier
                        .width(316.dp)
                        .fillMaxHeight()
                )
                VerticalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                chatThreadPane(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                ) {
                    // Compact Meeting Context Header + Presence Carousel
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.tertiary)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeProject.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = uiState.currentProjectPhase.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.testTag("chat_project_phase_label")
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Voice Sync Circular Button
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable {
                                            val next = !uiState.autoSpeakEnabled
                                            if (!next) voiceController.stopSpeaking()
                                            onToggleAutoSpeak(next)
                                        }
                                        .testTag("auto_speak_toggle"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (uiState.autoSpeakEnabled) {
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (uiState.autoSpeakEnabled) {
                                                    Icons.AutoMirrored.Rounded.VolumeUp
                                                } else {
                                                    Icons.AutoMirrored.Rounded.VolumeOff
                                                },
                                                contentDescription = stringResource(R.string.action_toggle_auto_speak),
                                                tint = if (uiState.autoSpeakEnabled) {
                                                    MaterialTheme.colorScheme.tertiary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }

                                // Mentor Guidance Circular Button
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable { onToggleMentorMode(!uiState.mentorModeEnabled) }
                                        .testTag("mentor_mode_toggle"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (uiState.mentorModeEnabled) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Psychology,
                                                contentDescription = stringResource(R.string.mentor_mode_label),
                                                tint = if (uiState.mentorModeEnabled) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Mode Toggle: 1:1 Interview vs. All-Hands Stakeholder Table
                        ChatRoomModeSegmentedControl(
                            selectedMode = uiState.chatRoomMode,
                            seatedCount = uiState.roundtableParticipants.size,
                            onSelectMode = onSelectChatRoomMode
                        )

                        // In 1:1 mode, show individual Stakeholder Presence Carousel with distinct voice tags
                        if (!isRoundtable) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(StakeholderPersona.entries, key = { it.name }) { persona ->
                                    val isSelected = persona == selectedPersona
                                    StakeholderPresenceCard(
                                        persona = persona,
                                        behavioralProfile = uiState.stakeholderProfiles[persona],
                                        isSelected = isSelected,
                                        isSpeaking = voiceState.speakingPersona == persona,
                                        onClick = { onSelectPersona(persona) },
                                        onPreviewVoice = { voiceController.previewPersonaVoice(persona) }
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    chatThreadPane(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun StakeholderPresenceCard(
    persona: StakeholderPersona,
    behavioralProfile: StakeholderBehavioralProfile?,
    isSelected: Boolean,
    isSpeaking: Boolean,
    onClick: () -> Unit,
    onPreviewVoice: () -> Unit
) {
    val voiceProfile = voiceProfileFor(persona)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            isSpeaking -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            isSelected -> MaterialTheme.colorScheme.surfaceContainer
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = when {
            isSpeaking -> BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary)
            isSelected -> BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            else -> null
        },
        modifier = Modifier
            .alpha(if (isSelected || isSpeaking) 1f else 0.76f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("persona_chip_${persona.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            StakeholderAvatar(
                persona = persona,
                size = 38.dp,
                isActive = isSelected || isSpeaking,
                isSpeaking = isSpeaking
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = persona.personName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = persona.shortName.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = if (isSpeaking) "Speaking…" else voiceProfile.voiceTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isSpeaking) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 148.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSpeaking) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                    .clickable(onClick = onPreviewVoice)
                    .testTag("preview_voice_1on1_${persona.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "${stringResource(R.string.action_preview_voice)} for ${persona.personName}",
                    tint = if (isSpeaking) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun StakeholderBehavioralProfileCard(
    profile: StakeholderBehavioralProfile
) {
    var expanded by rememberSaveable(profile.persona.name) {
        mutableStateOf(ChatLayoutDefaults.BEHAVIORAL_PROFILE_EXPANDED_BY_DEFAULT)
    }

    val rapportColor = when (profile.rapportTier) {
        RapportTier.HIGH_TRUST -> MaterialTheme.colorScheme.tertiary
        RapportTier.COLLABORATIVE -> MaterialTheme.colorScheme.primary
        RapportTier.GUARDED -> MaterialTheme.colorScheme.secondary
    }
    val rapportContainer = when (profile.rapportTier) {
        RapportTier.HIGH_TRUST -> MaterialTheme.colorScheme.tertiaryContainer
        RapportTier.COLLABORATIVE -> MaterialTheme.colorScheme.primaryContainer
        RapportTier.GUARDED -> MaterialTheme.colorScheme.secondaryContainer
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { expanded = !expanded }
            .testTag("behavioral_profile_card_${profile.persona.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${profile.persona.shortName} Behavioral Profile & Collaboration",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!expanded) {
                        Text(
                            text = profile.archetype.shortBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = stringResource(R.string.behavioral_profile_expand_desc),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = profile.archetype.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                    .testTag("behavioral_archetype_badge")
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = rapportContainer
                        ) {
                            Text(
                                text = "${profile.rapportTier.label} ${profile.rapportScore}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = rapportColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                    .testTag("behavioral_rapport_badge")
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (profile.rapportScore / 100f).coerceIn(0f, 1f) },
                        color = rapportColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                    Text(
                        text = profile.currentStance,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    BehavioralDetailRow(
                        label = stringResource(R.string.behavioral_profile_style_label),
                        value = profile.communicationStyle
                    )
                    BehavioralDetailRow(
                        label = stringResource(R.string.behavioral_profile_focus_label),
                        value = profile.primaryFocus
                    )
                    BehavioralDetailRow(
                        label = stringResource(R.string.behavioral_profile_watchout_label),
                        value = profile.watchOutTrigger
                    )
                    BehavioralDetailRow(
                        label = stringResource(R.string.behavioral_profile_trust_label),
                        value = profile.trustBuilderHint
                    )
                }
            }
        }
    }
}

@Composable
private fun BehavioralDetailRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(68.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DiscoveryStageGoalCallout(
    phase: ProjectPhase,
    goalCopy: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_phase_goal_card")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Flag,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(19.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${phase.displayName} Stage Goal",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = goalCopy,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CupertinoChatMessageItem(
    message: ChatMessage,
    persona: StakeholderPersona,
    showRoleBadge: Boolean,
    bubbleMaxWidth: Dp,
    mentorModeEnabled: Boolean,
    isSpeakingThisMessage: Boolean,
    onToggleSpeak: () -> Unit,
    onTogglePinDecision: () -> Unit
) {
    val isUser = message.sender == MessageSender.USER

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (isUser) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.widthIn(max = bubbleMaxWidth)
            ) {
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = 18.dp,
                        bottomEnd = 4.dp
                    ),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(end = 4.dp)
                ) {
                    Text(
                        text = "Delivered",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.widthIn(max = bubbleMaxWidth)
            ) {
                StakeholderAvatar(
                    persona = persona,
                    size = 32.dp,
                    isActive = isSpeakingThisMessage,
                    isSpeaking = isSpeakingThisMessage,
                    showStatusDot = isSpeakingThisMessage,
                    modifier = Modifier.padding(bottom = 30.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(start = 6.dp)
                    ) {
                        Text(
                            text = persona.personName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSpeakingThisMessage) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = if (showRoleBadge || isSpeakingThisMessage) FontWeight.SemiBold else FontWeight.Normal
                        )
                        if (showRoleBadge) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = if (isSpeakingThisMessage) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            ) {
                                Text(
                                    text = persona.shortName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSpeakingThisMessage) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (!message.moodTag.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                            ) {
                                Text(
                                    text = message.moodTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = 4.dp,
                            bottomEnd = 18.dp
                        ),
                        color = if (isSpeakingThisMessage) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        border = if (isSpeakingThisMessage) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                        } else {
                            null
                        }
                    ) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                        )
                    }

                    // Inline Speak & Pin Decision Controls
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(start = 2.dp, top = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onToggleSpeak)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("speak_message_${message.id}")
                        ) {
                            Icon(
                                imageVector = if (isSpeakingThisMessage) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (isSpeakingThisMessage) {
                                    stringResource(R.string.action_stop_speaking)
                                } else {
                                    stringResource(R.string.action_speak_response)
                                },
                                tint = if (isSpeakingThisMessage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isSpeakingThisMessage) "Stop" else "Listen",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSpeakingThisMessage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onTogglePinDecision)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("chat_pin_decision_${message.id}")
                        ) {
                            Icon(
                                imageVector = if (message.isDecisionPinned) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (message.isDecisionPinned) {
                                    stringResource(R.string.action_unpin_decision)
                                } else {
                                    stringResource(R.string.action_pin_decision)
                                },
                                tint = if (message.isDecisionPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (message.isDecisionPinned) "Decision Pinned" else "Pin Decision",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (message.isDecisionPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (message.isDecisionPinned) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Senior BA Tactical Insight Card (Cupertino Indigo Secondary Container)
            if (mentorModeEnabled && !message.mentorTip.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        .testTag("mentor_tip_card_${message.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(19.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "SENIOR BA TACTICAL INSIGHT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondary
                                ) {
                                    Text(
                                        text = "Mentor Tip",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = message.mentorTip,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecommendedDiscoveryProbesSection(
    phase: ProjectPhase,
    probes: List<String>,
    askedTexts: Set<String>,
    enabled: Boolean,
    onSelectProbe: (String) -> Unit
) {
    if (probes.isEmpty()) return
    var expanded by rememberSaveable(phase.name, probes.firstOrNull()) {
        mutableStateOf(ChatLayoutDefaults.SUGGESTED_QUESTIONS_EXPANDED_BY_DEFAULT)
    }
    val remainingCount = probes.count { !askedTexts.contains(it) }
    val letters = listOf("A", "B", "C")

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ChatLayoutDefaults.INPUT_ACTION_MIN_TOUCH_TARGET_DP.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("toggle_suggested_questions"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QuestionAnswer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Suggested ${phase.displayName} Questions",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = "$remainingCount/${probes.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse suggested questions" else "Expand suggested questions",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    probes.forEachIndexed { idx, question ->
                        val alreadyAsked = askedTexts.contains(question)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .alpha(if (alreadyAsked) 0.45f else 1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = enabled && !alreadyAsked) { onSelectProbe(question) }
                                .testTag("starter_question_$idx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = letters.getOrElse(idx) { "${idx + 1}" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = question,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Ask question",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CupertinoChatInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isListening: Boolean,
    isSending: Boolean,
    onMicClick: () -> Unit,
    onSendClick: () -> Unit,
    horizontalPadding: Dp
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(ChatLayoutDefaults.INPUT_ACTION_MIN_TOUCH_TARGET_DP.dp)
                            .clip(CircleShape)
                            .background(
                                if (isListening) MaterialTheme.colorScheme.error else Color.Transparent
                            )
                            .clickable(onClick = onMicClick)
                            .testTag("voice_input_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = if (isListening) {
                                stringResource(R.string.action_stop_voice_input)
                            } else {
                                stringResource(R.string.action_voice_input)
                            },
                            tint = if (isListening) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ChatLayoutDefaults.INPUT_ACTION_MIN_TOUCH_TARGET_DP.dp)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = value,
                            onValueChange = onValueChange,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { onSendClick() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_message_input")
                        )
                    }

                    val canSend = value.isNotBlank() && !isSending
                    Box(
                        modifier = Modifier
                            .size(ChatLayoutDefaults.INPUT_ACTION_MIN_TOUCH_TARGET_DP.dp)
                            .clip(CircleShape)
                            .clickable(enabled = canSend, onClick = onSendClick)
                            .testTag("send_message_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (canSend) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = stringResource(R.string.action_send_message),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatTabletSidebar(
    project: BAProject,
    phase: ProjectPhase,
    chatRoomMode: ChatRoomMode,
    seatedCount: Int,
    selectedPersona: StakeholderPersona,
    speakingPersona: StakeholderPersona?,
    stakeholderProfiles: Map<StakeholderPersona, StakeholderBehavioralProfile>,
    autoSpeakEnabled: Boolean,
    mentorModeEnabled: Boolean,
    onSelectChatRoomMode: (ChatRoomMode) -> Unit,
    onSelectPersona: (StakeholderPersona) -> Unit,
    onPreviewVoice: (StakeholderPersona) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onToggleMentorMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCollaborationScores by rememberSaveable(project.id) {
        mutableStateOf(ChatLayoutDefaults.COLLABORATION_SCORES_EXPANDED_BY_DEFAULT)
    }
    LazyColumn(
        modifier = modifier.background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiary)
                    )
                    Text(
                        text = phase.shortLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("chat_project_phase_label")
                    )
                }
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        item {
            ChatRoomModeSegmentedControl(
                selectedMode = chatRoomMode,
                seatedCount = seatedCount,
                onSelectMode = onSelectChatRoomMode
            )
        }

        item { HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant) }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showCollaborationScores = !showCollaborationScores }
                    .padding(vertical = 4.dp)
                    .testTag("sidebar_toggle_profiles"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "STAKEHOLDERS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (showCollaborationScores) "Hide Scores" else "Scores",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (showCollaborationScores) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        items(StakeholderPersona.entries, key = { it.name }) { persona ->
            val isSelected = chatRoomMode == ChatRoomMode.ONE_ON_ONE && persona == selectedPersona
            val isSpeaking = speakingPersona == persona
            val count = (project.chatsByPersona[persona.name]?.size ?: 0) +
                project.roundtableMessages.count { it.personaKey == persona.name }
            val profile = voiceProfileFor(persona)
            val behavioral = stakeholderProfiles[persona]
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = when {
                    isSpeaking -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    isSelected -> MaterialTheme.colorScheme.surfaceContainerLowest
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    width = if (isSelected || isSpeaking) 1.dp else 0.5.dp,
                    color = if (isSelected || isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectPersona(persona) }
                    .testTag("persona_chip_${persona.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StakeholderAvatar(
                        persona = persona,
                        size = 38.dp,
                        isActive = isSelected || isSpeaking,
                        isSpeaking = isSpeaking
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = persona.personName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                isSpeaking -> "Speaking · ${profile.voiceTag}"
                                showCollaborationScores && behavioral != null -> "${persona.shortName} · ${behavioral.archetype.label}"
                                else -> "${persona.shortName} · ${profile.voiceTag}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (showCollaborationScores && behavioral != null) {
                            Text(
                                text = "${behavioral.rapportTier.label} (${behavioral.rapportScore}%)" +
                                    if (count > 0) " · $count msgs" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (behavioral.rapportTier == RapportTier.HIGH_TRUST) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                },
                                maxLines = 1
                            )
                        } else if (count > 0) {
                            Text(
                                text = "$count logged exchanges",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                maxLines = 1
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSpeaking) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                            .clickable { onPreviewVoice(persona) }
                            .testTag("sidebar_preview_voice_${persona.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "${stringResource(R.string.action_preview_voice)} for ${persona.personName}",
                            tint = if (isSpeaking) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        item { HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant) }

        item {
            Text(
                text = "MEETING CONTROLS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (autoSpeakEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = stringResource(R.string.action_toggle_auto_speak),
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Voice Sync",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Switch(
                            checked = autoSpeakEnabled,
                            onCheckedChange = onToggleAutoSpeak,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.tertiary
                            ),
                            modifier = Modifier.testTag("auto_speak_toggle")
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = stringResource(R.string.mentor_mode_label),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "BA Mentor",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Switch(
                            checked = mentorModeEnabled,
                            onCheckedChange = onToggleMentorMode,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("mentor_mode_toggle")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StakeholderTypingBubble(persona: StakeholderPersona) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StakeholderAvatar(
            persona = persona,
            size = 28.dp,
            isActive = true,
            showStatusDot = false
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${persona.personName} is responding...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ListeningIndicatorBar(
    partialText: String,
    onStop: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .alpha(pulseAlpha)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = partialText.ifBlank { "Listening… speak your BA question" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Stop",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onStop)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
