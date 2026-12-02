package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.JobReadyRoadmapSnapshot
import com.example.data.model.WorkplaceInboxPreviewItem
import com.example.ui.theme.BAQuestBorders
import com.example.ui.theme.BAQuestRadii
import com.example.ui.theme.BAQuestSpacing
import com.example.ui.theme.BAQuestTouchTargets
import com.example.viewmodel.BAQuestUiState

/**
 * Logical expandable groups inside the BA Quest Material 3 navigation drawer.
 */
enum class DrawerGroupId {
    WORKSPACE,
    LEARNING,
    CAREER,
    SETTINGS
}

/**
 * Only verified, implemented secondary destinations and global actions are modeled in the drawer
 * catalog, avoiding duplication with the 4 primary bottom-navigation tabs (Home, Workspace, Chat, Kanban).
 * Non-route actions (theme toggle) leave `route = null`.
 */
data class DrawerDestinationSpec(
    val id: String,
    val group: DrawerGroupId,
    val route: String?,
    val testTag: String
)

object DrawerNavigationCatalog {
    val destinations: List<DrawerDestinationSpec> = listOf(
        // Main Workspace (secondary workspace features not in bottom navigation)
        DrawerDestinationSpec("meeting_log", DrawerGroupId.WORKSPACE, "meeting_log", "drawer_item_meeting_log"),
        DrawerDestinationSpec("project_history", DrawerGroupId.WORKSPACE, "project_history", "drawer_item_project_history"),
        // Learning & Practice (with consolidated AI Mentor destination)
        DrawerDestinationSpec("ba_lifecycle", DrawerGroupId.LEARNING, "ba_lifecycle", "drawer_item_lifecycle"),
        DrawerDestinationSpec("quiz", DrawerGroupId.LEARNING, "quiz", "drawer_item_quiz"),
        DrawerDestinationSpec("ai_mentor", DrawerGroupId.LEARNING, "assistant", "drawer_item_ai_mentor"),
        // My Career
        DrawerDestinationSpec("job_ready_roadmap", DrawerGroupId.CAREER, "job_ready_roadmap", "drawer_item_roadmap"),
        DrawerDestinationSpec("profile", DrawerGroupId.CAREER, "profile", "drawer_item_profile"),
        DrawerDestinationSpec("badges", DrawerGroupId.CAREER, "badges", "drawer_item_badges"),
        // Settings & Support
        DrawerDestinationSpec("settings", DrawerGroupId.SETTINGS, "settings", "drawer_item_settings"),
        DrawerDestinationSpec("theme_toggle", DrawerGroupId.SETTINGS, null, "drawer_item_theme_toggle")
    )

    fun destinationsFor(group: DrawerGroupId): List<DrawerDestinationSpec> =
        destinations.filter { it.group == group }

    fun groupForRoute(route: String): DrawerGroupId? =
        destinations.firstOrNull { it.route == route }?.group
}

/**
 * Organized, compact Material 3 Hamburger Navigation Drawer.
 * Surfaces secondary features without duplicating primary bottom-navigation tabs,
 * consolidates AI Assistant + BA Tips into AI Mentor, and preserves 48dp accessible touch targets.
 */
@Composable
fun BAQuestNavigationDrawerContent(
    uiState: BAQuestUiState,
    roadmapSnapshot: JobReadyRoadmapSnapshot,
    currentRoute: String,
    isDarkTheme: Boolean,
    appVersionLabel: String,
    onNavigateMeetingLog: () -> Unit,
    onNavigateProjectHistory: () -> Unit,
    onNavigateLifecycle: () -> Unit,
    onNavigateQuiz: () -> Unit,
    onNavigateAssistant: () -> Unit,
    onNavigateRoadmap: () -> Unit,
    onNavigateProfile: () -> Unit,
    onNavigateBadges: () -> Unit,
    onNavigateSettings: () -> Unit,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var workspaceExpanded by rememberSaveable { mutableStateOf(true) }
    var learningExpanded by rememberSaveable { mutableStateOf(true) }
    var careerExpanded by rememberSaveable { mutableStateOf(true) }
    var settingsExpanded by rememberSaveable { mutableStateOf(true) }

    val userInitials = remember(uiState.userDisplayName) {
        uiState.userDisplayName.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "BA" }
    }

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        drawerContentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .widthIn(min = BAQuestTouchTargets.DrawerMinWidth, max = BAQuestTouchTargets.DrawerMaxWidth)
            .testTag("ba_navigation_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // 1. Profile Overview Header + Preserved Project Context
            Surface(
                shape = RoundedCornerShape(BAQuestRadii.card),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(BAQuestBorders.Hairline, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(BAQuestRadii.card))
                    .clickable(onClick = onNavigateProfile)
                    .testTag("drawer_profile_overview")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = userInitials,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                                if (!uiState.userPhotoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = uiState.userPhotoUrl,
                                        contentDescription = stringResource(R.string.profile_avatar_desc),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.userDisplayName.ifBlank { "Business Analyst" },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (uiState.isGuestMode) {
                                    "${uiState.currentRank.title} · Guest (Local)"
                                } else {
                                    uiState.currentRank.title
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = stringResource(R.string.action_open_profile),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Compact Level & XP Progress
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Level ${uiState.currentRank.level} / 100",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (uiState.currentRank.isQuestPassed) {
                                    "${uiState.totalXp} XP · Max"
                                } else {
                                    "${uiState.totalXp} / ${uiState.currentRank.nextLevelXp} XP"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { uiState.currentRank.progressFor(uiState.totalXp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(BAQuestRadii.pill)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeCap = StrokeCap.Round
                        )
                    }

                    // Active Project Context Pill (shows current simulation stays preserved)
                    Surface(
                        shape = RoundedCornerShape(BAQuestRadii.chip),
                        color = if (uiState.activeProject != null) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("drawer_active_project_context")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = if (uiState.activeProject != null) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = uiState.activeProject?.let { project ->
                                    stringResource(R.string.drawer_context_active_project, project.title)
                                } ?: stringResource(R.string.drawer_context_no_project),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (uiState.activeProject != null) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // 2. Main Workspace Group
            DrawerGroupHeader(
                title = stringResource(R.string.drawer_section_workspace),
                expanded = workspaceExpanded,
                onToggle = { workspaceExpanded = !workspaceExpanded },
                testTag = "drawer_group_workspace"
            )
            AnimatedVisibility(visible = workspaceExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    DrawerNavRow(
                        label = stringResource(R.string.drawer_item_meeting_log),
                        icon = Icons.Rounded.AutoStories,
                        selected = currentRoute == "meeting_log",
                        onClick = onNavigateMeetingLog,
                        testTag = "drawer_item_meeting_log"
                    )
                    DrawerNavRow(
                        label = stringResource(R.string.drawer_item_project_history),
                        icon = Icons.Rounded.History,
                        selected = currentRoute == "project_history",
                        badgeText = "${uiState.projects.size}",
                        onClick = onNavigateProjectHistory,
                        testTag = "drawer_item_project_history"
                    )
                }
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            // 3. Learning & Practice Group
            DrawerGroupHeader(
                title = stringResource(R.string.drawer_section_learning),
                expanded = learningExpanded,
                onToggle = { learningExpanded = !learningExpanded },
                testTag = "drawer_group_learning"
            )
            AnimatedVisibility(visible = learningExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    DrawerNavRow(
                        label = stringResource(R.string.lifecycle_studio_title),
                        icon = Icons.Rounded.Route,
                        selected = currentRoute == "ba_lifecycle",
                        onClick = onNavigateLifecycle,
                        testTag = "drawer_item_lifecycle"
                    )
                    DrawerNavRow(
                        label = stringResource(R.string.quiz_screen_title),
                        icon = Icons.Rounded.Quiz,
                        selected = currentRoute == "quiz",
                        onClick = onNavigateQuiz,
                        testTag = "drawer_item_quiz"
                    )
                    DrawerNavRow(
                        label = stringResource(R.string.drawer_item_assistant),
                        icon = Icons.Rounded.AutoAwesome,
                        selected = currentRoute == "assistant",
                        onClick = onNavigateAssistant,
                        testTag = "drawer_item_ai_mentor"
                    )
                }
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            // 4. My Career Group
            DrawerGroupHeader(
                title = stringResource(R.string.drawer_section_career),
                expanded = careerExpanded,
                onToggle = { careerExpanded = !careerExpanded },
                testTag = "drawer_group_career"
            )
            AnimatedVisibility(visible = careerExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    DrawerNavRow(
                        label = stringResource(R.string.roadmap_screen_title),
                        icon = Icons.Rounded.Flag,
                        selected = currentRoute == "job_ready_roadmap",
                        badgeText = stringResource(
                            R.string.drawer_roadmap_progress_badge,
                            roadmapSnapshot.currentActiveStage.stageNumber,
                            roadmapSnapshot.overallReadinessPercent
                        ),
                        adaptiveBadgeLayout = true,
                        onClick = onNavigateRoadmap,
                        testTag = "drawer_item_roadmap"
                    )
                    DrawerNavRow(
                        label = stringResource(R.string.profile_title),
                        icon = Icons.Rounded.Person,
                        selected = currentRoute == "profile",
                        onClick = onNavigateProfile,
                        testTag = "drawer_item_profile"
                    )
                    DrawerNavRow(
                        label = stringResource(R.string.badges_screen_title),
                        icon = Icons.Rounded.EmojiEvents,
                        selected = currentRoute == "badges",
                        badgeText = "${uiState.unlockedMilestoneLevels.size}/10",
                        onClick = onNavigateBadges,
                        testTag = "drawer_item_badges"
                    )
                }
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            // 5. Settings & Support Group
            DrawerGroupHeader(
                title = stringResource(R.string.drawer_section_settings),
                expanded = settingsExpanded,
                onToggle = { settingsExpanded = !settingsExpanded },
                testTag = "drawer_group_settings"
            )
            AnimatedVisibility(visible = settingsExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    DrawerNavRow(
                        label = stringResource(R.string.settings_screen_title),
                        icon = Icons.Rounded.Settings,
                        selected = currentRoute == "settings",
                        onClick = onNavigateSettings,
                        testTag = "drawer_item_settings"
                    )
                    DrawerNavRow(
                        label = stringResource(
                            if (isDarkTheme) R.string.drawer_item_theme_light else R.string.drawer_item_theme_dark
                        ),
                        icon = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        selected = false,
                        onClick = onToggleTheme,
                        testTag = "drawer_item_theme_toggle"
                    )
                }
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            // 6. Bottom Menu Section (Sign Out or Switch to Google + App Version + Branding)
            DrawerNavRow(
                label = stringResource(
                    if (uiState.isGuestMode) R.string.action_switch_to_google else R.string.action_sign_out
                ),
                icon = if (uiState.isGuestMode) Icons.AutoMirrored.Rounded.Login else Icons.AutoMirrored.Rounded.Logout,
                selected = false,
                isDestructive = !uiState.isGuestMode,
                onClick = { showSignOutConfirm = true },
                testTag = "drawer_item_sign_out"
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.drawer_brand_tagline),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Learn. Practise. Become. · $appVersionLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = {
                Text(
                    if (uiState.isGuestMode) "Sign In with Google?" else "Sign Out?"
                )
            },
            text = {
                Text(
                    if (uiState.isGuestMode) {
                        "Your local guest projects, XP, and level badges stay saved on this device and will transfer if you sign in with Google."
                    } else {
                        "Your projects, conversations, XP, and level badges remain safely synced to your Google account."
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
                    modifier = Modifier.testTag("drawer_confirm_sign_out_button")
                ) {
                    Text(
                        stringResource(
                            if (uiState.isGuestMode) R.string.action_switch_to_google else R.string.action_sign_out
                        )
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSignOutConfirm = false },
                    modifier = Modifier.testTag("drawer_cancel_sign_out_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DrawerGroupHeader(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BAQuestTouchTargets.MinTarget)
            .clip(RoundedCornerShape(BAQuestRadii.chip))
            .clickable(onClick = onToggle)
            .semantics {
                stateDescription = if (expanded) "Expanded" else "Collapsed"
            }
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
        Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = if (expanded) "Collapse $title" else "Expand $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun DrawerNavRow(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    badgeText: String? = null,
    isDestructive: Boolean = false,
    adaptiveBadgeLayout: Boolean = false
) {
    val contentTint = when {
        isDestructive -> MaterialTheme.colorScheme.error
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val iconTint = when {
        isDestructive -> MaterialTheme.colorScheme.error
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val fullA11yDescription = remember(label, badgeText) {
        if (badgeText.isNullOrBlank()) label else "$label, $badgeText"
    }

    if (!adaptiveBadgeLayout) {
        Surface(
            selected = selected,
            onClick = onClick,
            shape = RoundedCornerShape(BAQuestRadii.button),
            color = containerColor,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = BAQuestTouchTargets.MinTarget)
                .semantics(mergeDescendants = true) {
                    role = Role.Tab
                    contentDescription = fullA11yDescription
                }
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentTint,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (badgeText != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    DrawerNavBadge(
                        text = badgeText,
                        selected = selected
                    )
                }
            }
        }
        return
    }

    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelMeasureStyle = MaterialTheme.typography.labelLarge.copy(
        fontWeight = FontWeight.SemiBold
    )
    val badgeMeasureStyle = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.SemiBold
    )
    val labelWidthPx = remember(label, labelMeasureStyle, density.fontScale, density.density) {
        textMeasurer.measure(text = label, style = labelMeasureStyle, maxLines = 1).size.width
    }
    val badgeWidthPx = remember(badgeText, badgeMeasureStyle, density.fontScale, density.density) {
        if (badgeText != null) {
            textMeasurer.measure(text = badgeText, style = badgeMeasureStyle, maxLines = 1).size.width
        } else {
            0
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val availableSingleLinePx = with(density) {
            val horizontalChrome = if (badgeText != null) 88.dp else 60.dp
            (maxWidth - horizontalChrome).coerceAtLeast(0.dp).toPx()
        }
        val shouldStack = (badgeText != null && labelWidthPx + badgeWidthPx > availableSingleLinePx) ||
            labelWidthPx > availableSingleLinePx ||
            density.fontScale >= 1.3f

        Surface(
            selected = selected,
            onClick = onClick,
            shape = RoundedCornerShape(BAQuestRadii.button),
            color = containerColor,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = BAQuestTouchTargets.MinTarget)
                .semantics(mergeDescendants = true) {
                    role = Role.Tab
                    contentDescription = fullA11yDescription
                }
                .testTag(testTag)
        ) {
            if (!shouldStack) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = contentTint,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (badgeText != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        DrawerNavBadge(
                            text = badgeText,
                            selected = selected
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = contentTint,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                        badgeText?.let { count ->
                            DrawerNavBadge(
                                text = count,
                                selected = selected,
                                allowWrap = true
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerNavBadge(
    text: String,
    selected: Boolean,
    allowWrap: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(BAQuestRadii.pill),
        color = if (selected) {
            MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontWeight = FontWeight.SemiBold,
            maxLines = if (allowWrap) Int.MAX_VALUE else 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

/**
 * Clean Workplace Alerts & Guidance Bottom Sheet opened from the minimal TopAppBar notification bell.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkplaceAlertsSheet(
    items: List<WorkplaceInboxPreviewItem>,
    onDismiss: () -> Unit,
    onSelectItem: (WorkplaceInboxPreviewItem) -> Unit,
    onOpenConfusionTips: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = BAQuestRadii.sheet, topEnd = BAQuestRadii.sheet)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = BAQuestSpacing.md)
                .padding(bottom = BAQuestSpacing.section),
            verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BAQuestSpacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsNone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Workplace Updates",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenConfusionTips()
                    },
                    modifier = Modifier.testTag("alerts_open_tips_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("BA Tips")
                }
            }

            if (items.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(BAQuestRadii.card),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "You're all caught up. Generate or open a project to receive stakeholder messages and project gate alerts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(BAQuestSpacing.md)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.sm)) {
                    items.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(BAQuestRadii.button),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(BAQuestBorders.Hairline, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(BAQuestRadii.button))
                                .clickable {
                                    onDismiss()
                                    onSelectItem(item)
                                }
                                .testTag("alert_sheet_item_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (item.isUnread) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        )
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${item.sender} · ${item.roleTag}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = item.timeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = item.previewText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(BAQuestRadii.button),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BAQuestTouchTargets.MinTarget)
            ) {
                Text("Close")
            }
        }
    }
}
