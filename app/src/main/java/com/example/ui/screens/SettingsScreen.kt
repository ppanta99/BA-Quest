package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.horizontalScreenPadding
import com.example.ui.components.widthClassFor
import com.example.ui.theme.BAQuestRadii
import com.example.ui.theme.BAQuestSpacing
import com.example.ui.theme.BAQuestTouchTargets
import com.example.viewmodel.BAQuestUiState

/**
 * Dedicated Settings & Support screen accessible from the Hamburger Drawer (Section 6.3).
 * Houses Appearance (Light/Dark), Voice Playback preferences, Cloud Sync & Account info,
 * Privacy & Synthetic Data guidance, and About BA Quest.
 */
@Composable
fun SettingsScreen(
    uiState: BAQuestUiState,
    isDarkTheme: Boolean,
    appVersionLabel: String,
    onSetThemeDark: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onReplayOnboarding: () -> Unit = {},
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSignOutConfirm by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val widthClass = widthClassFor(maxWidth)
        val hPadding = horizontalScreenPadding(widthClass)

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("settings_screen_list"),
                contentPadding = PaddingValues(horizontal = hPadding, vertical = BAQuestSpacing.md),
                verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.section)
            ) {
                // 1. Appearance & Audio Preferences
                item(key = "settings_preferences") {
                    SettingsGroupCard(title = "Appearance & Simulation Preferences") {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.DarkMode,
                            title = "Dark Mode",
                            subtitle = "Use dark surfaces for comfortable low-light study sessions.",
                            checked = isDarkTheme,
                            onCheckedChange = onSetThemeDark,
                            testTag = "settings_dark_mode_switch"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsSwitchRow(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            title = "Auto-Speak Stakeholder Replies",
                            subtitle = "Automatically read stakeholder interview messages aloud using distinct voices.",
                            checked = uiState.autoSpeakEnabled,
                            onCheckedChange = onToggleAutoSpeak,
                            testTag = "settings_auto_speak_switch"
                        )
                    }
                }

                // 2. Account & Storage
                item(key = "settings_account") {
                    SettingsGroupCard(title = if (uiState.isGuestMode) "Account & Local Storage" else "Account & Cloud Sync") {
                        SettingsInfoRow(
                            icon = if (uiState.isGuestMode) Icons.Rounded.PhoneAndroid else Icons.Rounded.CloudDone,
                            title = if (uiState.isGuestMode) {
                                "${uiState.userDisplayName} (Local Device)"
                            } else {
                                uiState.userDisplayName.ifBlank { "Google Account" }
                            },
                            subtitle = if (uiState.isGuestMode) {
                                "Guest Mode · ${uiState.projects.size} projects saved locally on this device"
                            } else {
                                buildString {
                                    val email = uiState.userEmail
                                    if (!email.isNullOrBlank()) {
                                        append(email)
                                        append(" · ")
                                    }
                                    append(
                                        if (uiState.isCloudSynced) {
                                            "Cloud synced (${uiState.projects.size} projects saved)"
                                        } else {
                                            "Syncing account data..."
                                        }
                                    )
                                }
                            }
                        )
                    }
                }

                // 3. Privacy & Data Safety (Section 40)
                item(key = "settings_privacy") {
                    SettingsGroupCard(title = "Privacy & Simulation Safety") {
                        SettingsInfoRow(
                            icon = Icons.Rounded.Shield,
                            title = "Synthetic Training Data",
                            subtitle = "All simulated companies, stakeholders, and healthcare/finance figures are synthetic. Please avoid entering real confidential company or personal customer data."
                        )
                    }
                }

                // 4. Help & Guidance — Replay Onboarding Tour
                item(key = "settings_help") {
                    SettingsGroupCard(title = stringResource(R.string.settings_help_section_title)) {
                        SettingsActionRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = stringResource(R.string.settings_replay_onboarding_title),
                            subtitle = stringResource(R.string.settings_replay_onboarding_subtitle),
                            onClick = onReplayOnboarding,
                            testTag = "settings_replay_onboarding_button"
                        )
                    }
                }

                // 5. About BA Quest
                item(key = "settings_about") {
                    SettingsGroupCard(title = "About") {
                        SettingsInfoRow(
                            icon = Icons.Rounded.Info,
                            title = stringResource(R.string.drawer_brand_tagline),
                            subtitle = "Learn. Practise. Become. · Version $appVersionLabel"
                        )
                    }
                }

                // 5. Sign Out / Switch to Google Action
                item(key = "settings_sign_out") {
                    OutlinedButton(
                        onClick = { showSignOutConfirm = true },
                        shape = RoundedCornerShape(BAQuestRadii.button),
                        border = BorderStroke(
                            1.dp,
                            if (uiState.isGuestMode) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                            }
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (uiState.isGuestMode) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = BAQuestTouchTargets.MinTarget)
                            .testTag("settings_sign_out_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isGuestMode) Icons.AutoMirrored.Rounded.Login else Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(BAQuestSpacing.sm))
                        Text(
                            stringResource(
                                if (uiState.isGuestMode) R.string.action_switch_to_google else R.string.action_sign_out
                            )
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(BAQuestSpacing.sm)) }
            }
        }
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = {
                Text(if (uiState.isGuestMode) "Sign In with Google?" else "Sign Out?")
            },
            text = {
                Text(
                    if (uiState.isGuestMode) {
                        "Your local guest projects, XP, and unlocked badges stay saved on this device and will transfer if you sign in with Google."
                    } else {
                        "Your projects, conversations, XP, and unlocked badges remain safely synced to your Google account."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    colors = if (uiState.isGuestMode) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    },
                    modifier = Modifier.testTag("settings_confirm_sign_out_button")
                ) {
                    Text(
                        stringResource(
                            if (uiState.isGuestMode) R.string.action_switch_to_google else R.string.action_sign_out
                        )
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.sm)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        Card(
            shape = RoundedCornerShape(BAQuestRadii.card),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = BAQuestSpacing.md, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingsInfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = BAQuestSpacing.md, vertical = 14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(22.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BAQuestTouchTargets.MinTarget)
            .clickable(onClick = onClick)
            .padding(horizontal = BAQuestSpacing.md, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}
