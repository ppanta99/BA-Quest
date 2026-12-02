package com.example.ui.screens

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChatRoomMode
import com.example.data.model.StakeholderPersona
import com.example.ui.components.StakeholderAvatar
import com.example.ui.voice.MAX_VOICE_PITCH
import com.example.ui.voice.MIN_VOICE_PITCH
import com.example.ui.voice.VoiceUiState
import com.example.ui.voice.formatPitchMultiplier
import com.example.ui.voice.pitchToneLabel
import com.example.ui.voice.resolveEffectivePitch
import com.example.ui.voice.voiceProfileFor
import com.example.viewmodel.RapportTier
import com.example.viewmodel.StakeholderBehavioralProfile

/**
 * Cupertino-style segmented switch between 1:1 Stakeholder Interviews and the
 * All-Hands Roundtable where all stakeholders and the user BA collaborate on one table.
 */
@Composable
fun ChatRoomModeSegmentedControl(
    selectedMode: ChatRoomMode,
    seatedCount: Int,
    onSelectMode: (ChatRoomMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_room_mode_switch")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            ChatRoomMode.entries.forEach { mode ->
                val selected = mode == selectedMode
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    shadowElevation = if (selected) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onSelectMode(mode) }
                        .testTag("chat_mode_${mode.name.lowercase()}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (mode == ChatRoomMode.ROUNDTABLE) {
                                Icons.Rounded.Groups
                            } else {
                                Icons.Rounded.Person
                            },
                            contentDescription = null,
                            tint = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (mode == ChatRoomMode.ROUNDTABLE) {
                                stringResource(R.string.mode_roundtable)
                            } else {
                                stringResource(R.string.mode_one_on_one)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (mode == ChatRoomMode.ROUNDTABLE) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                }
                            ) {
                                Text(
                                    text = "$seatedCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive Conference Table showing all 4 project stakeholders seated together with
 * distinct voice profiles, live active-speaker pulse, seat toggle, 1-tap voice preview,
 * and an expandable Voice Pitch Mixer to dynamically tune each stakeholder's synthesis pitch.
 */
@Composable
fun StakeholderConferenceTableCard(
    projectTitle: String,
    activeParticipants: Set<StakeholderPersona>,
    speakingPersona: StakeholderPersona?,
    speakingMessageId: String?,
    personaPitchOverrides: Map<String, Float>,
    hasDistinctDeviceVoices: Boolean,
    assignedVoiceLabels: Map<String, String> = emptyMap(),
    totalAvailableVoices: Int = 0,
    stakeholderProfiles: Map<StakeholderPersona, StakeholderBehavioralProfile> = emptyMap(),
    onToggleParticipant: (StakeholderPersona) -> Unit,
    onPreviewVoice: (StakeholderPersona) -> Unit,
    onCyclePersonaVoice: (StakeholderPersona) -> Unit = {},
    onInstallHdVoices: () -> Unit = {},
    onUpdatePersonaPitch: (StakeholderPersona, Float) -> Unit,
    onPreviewVoiceAtPitch: (StakeholderPersona, Float) -> Unit,
    onApplyMaxContrastPitches: () -> Unit,
    onResetVoicePitches: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showTableSeats by rememberSaveable { mutableStateOf(ChatLayoutDefaults.ROUNDTABLE_TABLE_EXPANDED_BY_DEFAULT) }
    var showPitchMixer by rememberSaveable { mutableStateOf(false) }
    val hasCustomPitches = personaPitchOverrides.isNotEmpty()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("roundtable_conference_table")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showTableSeats = !showTableSeats },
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
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Project Roundtable",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${activeParticipants.size}/4 seated · $projectTitle",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Toggle pill for the dynamic Voice Pitch Mixer
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = when {
                        showPitchMixer -> MaterialTheme.colorScheme.primary
                        hasCustomPitches -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainer
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { showPitchMixer = !showPitchMixer }
                        .testTag("toggle_voice_pitch_mixer")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.voice_pitch_button),
                            tint = when {
                                showPitchMixer -> MaterialTheme.colorScheme.onPrimary
                                hasCustomPitches -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.voice_pitch_button),
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                showPitchMixer -> MaterialTheme.colorScheme.onPrimary
                                hasCustomPitches -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                Icon(
                    imageVector = if (showTableSeats) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (showTableSeats) "Collapse roundtable participants" else "Expand roundtable participants",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Collapsible 2x2 Conference Table Grid
            AnimatedVisibility(visible = showTableSeats) {
                val topRow = listOf(StakeholderPersona.BUSINESS_STAKEHOLDER, StakeholderPersona.PRODUCT_OWNER)
                val bottomRow = listOf(StakeholderPersona.SOFTWARE_DEVELOPER, StakeholderPersona.QA_TESTER)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        topRow.forEach { persona ->
                            val activePitch = resolveEffectivePitch(
                                persona = persona,
                                customOverrides = personaPitchOverrides,
                                hasDistinctDeviceVoices = hasDistinctDeviceVoices
                            )
                            TableStakeholderSeat(
                                persona = persona,
                                isSeated = persona in activeParticipants,
                                isSpeaking = speakingPersona == persona,
                                isPreviewing = speakingMessageId == "voice_preview_${persona.name}",
                                effectivePitch = activePitch,
                                isPitchCustomized = personaPitchOverrides.containsKey(persona.name),
                                voiceLabel = assignedVoiceLabels[persona.name],
                                behavioralProfile = stakeholderProfiles[persona],
                                onToggleSeat = { onToggleParticipant(persona) },
                                onPreviewVoice = { onPreviewVoice(persona) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        bottomRow.forEach { persona ->
                            val activePitch = resolveEffectivePitch(
                                persona = persona,
                                customOverrides = personaPitchOverrides,
                                hasDistinctDeviceVoices = hasDistinctDeviceVoices
                            )
                            TableStakeholderSeat(
                                persona = persona,
                                isSeated = persona in activeParticipants,
                                isSpeaking = speakingPersona == persona,
                                isPreviewing = speakingMessageId == "voice_preview_${persona.name}",
                                effectivePitch = activePitch,
                                isPitchCustomized = personaPitchOverrides.containsKey(persona.name),
                                voiceLabel = assignedVoiceLabels[persona.name],
                                behavioralProfile = stakeholderProfiles[persona],
                                onToggleSeat = { onToggleParticipant(persona) },
                                onPreviewVoice = { onPreviewVoice(persona) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Expandable Human Voice Studio Panel
            AnimatedVisibility(visible = showPitchMixer) {
                VoicePitchMixerPanel(
                    personaPitchOverrides = personaPitchOverrides,
                    hasDistinctDeviceVoices = hasDistinctDeviceVoices,
                    assignedVoiceLabels = assignedVoiceLabels,
                    totalAvailableVoices = totalAvailableVoices,
                    speakingPersona = speakingPersona,
                    speakingMessageId = speakingMessageId,
                    onCyclePersonaVoice = onCyclePersonaVoice,
                    onInstallHdVoices = onInstallHdVoices,
                    onUpdatePersonaPitch = onUpdatePersonaPitch,
                    onPreviewVoiceAtPitch = onPreviewVoiceAtPitch,
                    onApplyMaxContrastPitches = onApplyMaxContrastPitches,
                    onResetVoicePitches = onResetVoicePitches
                )
            }
        }
    }
}

@Composable
private fun VoicePitchMixerPanel(
    personaPitchOverrides: Map<String, Float>,
    hasDistinctDeviceVoices: Boolean,
    assignedVoiceLabels: Map<String, String>,
    totalAvailableVoices: Int,
    speakingPersona: StakeholderPersona?,
    speakingMessageId: String?,
    onCyclePersonaVoice: (StakeholderPersona) -> Unit,
    onInstallHdVoices: () -> Unit,
    onUpdatePersonaPitch: (StakeholderPersona, Float) -> Unit,
    onPreviewVoiceAtPitch: (StakeholderPersona, Float) -> Unit,
    onApplyMaxContrastPitches: () -> Unit,
    onResetVoicePitches: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("voice_pitch_mixer_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.voice_pitch_mixer_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.voice_pitch_mixer_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onApplyMaxContrastPitches)
                            .testTag("voice_pitch_max_contrast")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.voice_pitch_max_contrast),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (personaPitchOverrides.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onResetVoicePitches)
                                .testTag("voice_pitch_reset")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = stringResource(R.string.voice_pitch_reset),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.voice_pitch_reset),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

            StakeholderPersona.entries.forEach { persona ->
                val pitch = resolveEffectivePitch(
                    persona = persona,
                    customOverrides = personaPitchOverrides,
                    hasDistinctDeviceVoices = hasDistinctDeviceVoices
                )
                val isCustomized = personaPitchOverrides.containsKey(persona.name)
                val isSpeaking = speakingPersona == persona
                val isPreviewing = speakingMessageId == "voice_preview_${persona.name}"
                val firstName = persona.personName.substringBefore(" ")
                val voiceBadge = assignedVoiceLabels[persona.name] ?: voiceProfileFor(persona).voiceTag

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StakeholderAvatar(
                            persona = persona,
                            size = 28.dp,
                            isActive = true,
                            isSpeaking = isSpeaking,
                            showStatusDot = false
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = firstName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                Text(
                                    text = persona.shortName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = voiceBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = when {
                                isSpeaking || isCustomized -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerHighest
                            }
                        ) {
                            Text(
                                text = "${formatPitchMultiplier(pitch)} · ${pitchToneLabel(pitch)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isSpeaking || isCustomized -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (totalAvailableVoices > 1) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    .clickable { onCyclePersonaVoice(persona) }
                                    .testTag("cycle_voice_${persona.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = "${stringResource(R.string.voice_cycle_next)} for ${persona.personName}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isPreviewing || isSpeaking) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    }
                                )
                                .clickable { onPreviewVoiceAtPitch(persona, pitch) }
                                .testTag("mixer_preview_${persona.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPreviewing) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "${stringResource(R.string.action_preview_voice)} for ${persona.personName}",
                                tint = if (isPreviewing || isSpeaking) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    var latestDraggedPitch by remember(persona, pitch) { mutableFloatStateOf(pitch) }
                    Slider(
                        value = latestDraggedPitch,
                        onValueChange = { updated ->
                            latestDraggedPitch = updated
                            onUpdatePersonaPitch(persona, updated)
                        },
                        onValueChangeFinished = { onPreviewVoiceAtPitch(persona, latestDraggedPitch) },
                        valueRange = MIN_VOICE_PITCH..MAX_VOICE_PITCH,
                        steps = 19,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(30.dp)
                            .testTag("pitch_slider_${persona.name.lowercase()}")
                    )
                }
            }

            if (totalAvailableVoices < 4) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onInstallHdVoices)
                        .testTag("install_hd_voices_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = stringResource(R.string.voice_install_hd),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Want even richer human voices? Tap to download free HD voices on your phone.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TableStakeholderSeat(
    persona: StakeholderPersona,
    isSeated: Boolean,
    isSpeaking: Boolean,
    isPreviewing: Boolean,
    effectivePitch: Float,
    isPitchCustomized: Boolean,
    voiceLabel: String? = null,
    behavioralProfile: StakeholderBehavioralProfile? = null,
    onToggleSeat: () -> Unit,
    onPreviewVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = voiceProfileFor(persona)
    val firstName = persona.personName.substringBefore(" ")
    val subtitleCopy = when {
        isSpeaking -> "Speaking · ${voiceLabel ?: profile.voiceTag}"
        isPitchCustomized -> "${formatPitchMultiplier(effectivePitch)} · ${pitchToneLabel(effectivePitch)}"
        !voiceLabel.isNullOrBlank() -> voiceLabel
        else -> profile.voiceTag
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = when {
            isSpeaking -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            isSeated -> MaterialTheme.colorScheme.surfaceContainerLow
            else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = if (isSpeaking) 1.5.dp else 0.5.dp,
            color = if (isSpeaking) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier
            .alpha(if (isSeated || isSpeaking) 1f else 0.55f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggleSeat)
            .testTag("roundtable_seat_${persona.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StakeholderAvatar(
                persona = persona,
                size = 40.dp,
                isActive = isSeated || isSpeaking,
                isSpeaking = isSpeaking,
                showStatusDot = true
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = firstName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = persona.shortName,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSpeaking) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
                Text(
                    text = subtitleCopy,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isSpeaking || isPitchCustomized -> MaterialTheme.colorScheme.primary
                        behavioralProfile?.rapportTier == RapportTier.HIGH_TRUST -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = if (isSpeaking || isPitchCustomized) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Dedicated 1-tap voice preview button so users can hear each stakeholder's unique voice
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        if (isPreviewing || isSpeaking) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        }
                    )
                    .clickable(onClick = onPreviewVoice)
                    .testTag("preview_voice_${persona.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPreviewing) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "${stringResource(R.string.action_preview_voice)} for ${persona.personName}",
                    tint = if (isPreviewing || isSpeaking) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Live Now-Speaking banner that clearly shows WHICH stakeholder is currently speaking
 * aloud, their role, their voice timbre, and sequence progress (e.g., Speaker 2 of 3).
 */
@Composable
fun LiveSpeakerBanner(
    voiceState: VoiceUiState,
    onStopSpeaking: () -> Unit,
    personaPitchOverrides: Map<String, Float> = emptyMap(),
    modifier: Modifier = Modifier
) {
    val activeSpeaker = voiceState.speakingPersona
    AnimatedVisibility(visible = activeSpeaker != null, modifier = modifier) {
        if (activeSpeaker != null) {
            val infiniteTransition = rememberInfiniteTransition(label = "speaker_pulse")
            val pulseAlpha by infiniteTransition.animateFloat(
                initialValue = 0.45f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 550),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "speaker_alpha"
            )
            val profile = voiceProfileFor(activeSpeaker)
            val activePitch = resolveEffectivePitch(
                persona = activeSpeaker,
                customOverrides = personaPitchOverrides,
                hasDistinctDeviceVoices = voiceState.hasDistinctDeviceVoices
            )
            val queueSuffix = if (voiceState.queueTotal > 1) {
                " · ${voiceState.queuePosition}/${voiceState.queueTotal}"
            } else {
                ""
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_speaker_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        StakeholderAvatar(
                            persona = activeSpeaker,
                            size = 34.dp,
                            isActive = true,
                            isSpeaking = true,
                            showStatusDot = false
                        )
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(17.dp)
                                .alpha(pulseAlpha)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${activeSpeaker.personName} (${activeSpeaker.shortName}) is speaking$queueSuffix",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val voiceLabel = voiceState.assignedVoiceLabels[activeSpeaker.name] ?: profile.voiceTag
                            val moodSuffix = voiceState.speakingMoodLabel?.let { " · $it" }.orEmpty()
                            Text(
                                text = "$voiceLabel$moodSuffix · ${formatPitchMultiplier(activePitch)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onStopSpeaking)
                            .testTag("stop_live_speaker_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = stringResource(R.string.action_stop_speaking),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Stop",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Quick @mention chips above the Roundtable input bar so the BA can address everyone
 * or direct a prompt to a specific stakeholder at the table.
 */
@Composable
fun RoundtableMentionBar(
    activeParticipants: Set<StakeholderPersona>,
    onInsertMention: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item(key = "mention_all") {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onInsertMention("@All ") }
                    .testTag("mention_chip_all")
            ) {
                Text(
                    text = "@All",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
        items(
            StakeholderPersona.entries.filter { it in activeParticipants },
            key = { it.name }
        ) { persona ->
            val firstName = persona.personName.substringBefore(" ")
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onInsertMention("@$firstName ") }
                    .testTag("mention_chip_${firstName.lowercase()}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(start = 5.dp, end = 10.dp, top = 4.dp, bottom = 4.dp)
                ) {
                    StakeholderAvatar(
                        persona = persona,
                        size = 20.dp,
                        isActive = true,
                        showStatusDot = false
                    )
                    Text(
                        text = "@$firstName · ${persona.shortName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun RoundtableTypingBubble(
    activeCount: Int,
    activeParticipants: Set<StakeholderPersona> = StakeholderPersona.entries.toSet(),
    modifier: Modifier = Modifier
) {
    val seatedPersonas = StakeholderPersona.entries.filter { it in activeParticipants }.take(4)
    val stackWidth = if (seatedPersonas.isEmpty()) 28.dp else (24 + (seatedPersonas.size - 1) * 14).dp

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(stackWidth)
                .height(26.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            seatedPersonas.forEachIndexed { index, persona ->
                StakeholderAvatar(
                    persona = persona,
                    size = 24.dp,
                    isActive = true,
                    showStatusDot = false,
                    modifier = Modifier.offset(x = (index * 14).dp)
                )
            }
        }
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
                    text = "$activeCount stakeholders are weighing in around the table...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
