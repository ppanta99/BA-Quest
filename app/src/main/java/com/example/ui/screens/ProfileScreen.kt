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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BAProject
import com.example.data.model.BARank
import com.example.data.model.KanbanColumn
import com.example.data.model.MoSCoWPriority
import com.example.data.model.ProjectDifficulty
import com.example.data.model.ProjectExecutiveSummary
import com.example.data.model.ProjectSummaryGenerator
import com.example.data.model.QuizAttempt
import com.example.ui.components.MilestoneBadgesCard
import com.example.ui.components.difficultyAccentColor
import com.example.ui.components.horizontalScreenPadding
import com.example.ui.components.widthClassFor
import com.example.viewmodel.BAQuestUiState
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

/**
 * Personal User Profile Screen:
 * - Owns Google account identity & Sign Out
 * - Owns User BA Level (1–100), XP, Complexity Tier Ladder (driving generated project size),
 *   and User Profile Level Badges (Levels 10–100 + "Passed the BA Quest!" champion trophy)
 * - Owns Complete Project History with instant Executive Project Summarizer for any previous project.
 */
@Composable
fun ProfileScreen(
    uiState: BAQuestUiState,
    onOpenProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onReplayBadge: (Int) -> Unit,
    onSignOut: () -> Unit,
    onCopySummaryToast: () -> Unit,
    focusProjectHistory: Boolean = false,
    modifier: Modifier = Modifier
) {
    var summarizedProject by remember { mutableStateOf<BAProject?>(null) }
    var pendingDeleteProject by remember { mutableStateOf<BAProject?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(focusProjectHistory) {
        if (focusProjectHistory) {
            listState.scrollToItem(4)
        }
    }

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
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 780.dp),
                contentPadding = PaddingValues(horizontal = hPadding, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Personal Account / Guest Header Card
                item(key = "user_account_header") {
                    UserAccountCard(
                        displayName = uiState.userDisplayName,
                        email = uiState.userEmail,
                        photoUrl = uiState.userPhotoUrl,
                        isGuestMode = uiState.isGuestMode,
                        isCloudSynced = uiState.isCloudSynced,
                        onSignOut = onSignOut
                    )
                }

                // 2. User Profile BA Level & Project Complexity Ladder
                item(key = "user_level_complexity") {
                    UserLevelAndComplexityCard(
                        rank = uiState.currentRank,
                        totalXp = uiState.totalXp
                    )
                }

                // 3. User Profile Level Badges (Levels 10–100 + Passed BA Quest Trophy)
                // Strictly owned by the User Profile — NOT individual projects!
                item(key = "user_profile_level_badges") {
                    MilestoneBadgesCard(
                        rank = uiState.currentRank,
                        unlockedMilestoneLevels = uiState.unlockedMilestoneLevels,
                        hasPassedBAQuest = uiState.hasPassedBAQuest,
                        onReplayBadge = onReplayBadge
                    )
                }

                // 4. Portfolio Metrics Strip
                item(key = "portfolio_stats") {
                    UserPortfolioStatsCard(
                        projects = uiState.projects,
                        quizAttempts = uiState.quizAttempts
                    )
                }

                // 5. Complete Project History Header
                item(key = "project_history_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.profile_history_overline),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Project History (${uiState.projects.size})",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Summarize,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Tap Summarize",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                if (uiState.projects.isEmpty()) {
                    item(key = "empty_history") {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                            ),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = "No projects in your history yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Generate your first simulation on the Home tab — every project you work on is automatically saved here for review and executive summaries.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = uiState.projects,
                        key = { it.id }
                    ) { project ->
                        val isActive = project.id == uiState.activeProject?.id
                        val summaryPreview = remember(project, uiState.quizAttempts) {
                            ProjectSummaryGenerator.summarize(project, uiState.quizAttempts)
                        }
                        ProjectHistoryItemCard(
                            project = project,
                            summary = summaryPreview,
                            isActive = isActive,
                            onSummarize = { summarizedProject = project },
                            onOpen = { onOpenProject(project.id) },
                            onDelete = { pendingDeleteProject = project }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    summarizedProject?.let { project ->
        val executiveSummary = remember(project, uiState.quizAttempts) {
            ProjectSummaryGenerator.summarize(project, uiState.quizAttempts)
        }
        ProjectSummaryDialog(
            summary = executiveSummary,
            onDismiss = { summarizedProject = null },
            onOpenProject = {
                summarizedProject = null
                onOpenProject(project.id)
            },
            onCopiedReport = onCopySummaryToast
        )
    }

    pendingDeleteProject?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProject = null },
            title = { Text("Delete Project?") },
            text = {
                Text(
                    "Remove \"${target.title}\" and its conversations, stories, and notes? Your personal XP and unlocked Level Badges will remain safe."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteProject = null
                        onDeleteProject(target.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("profile_confirm_delete_project_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteProject = null },
                    modifier = Modifier.testTag("profile_cancel_delete_project_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun UserAccountCard(
    displayName: String,
    email: String?,
    photoUrl: String?,
    isGuestMode: Boolean,
    isCloudSynced: Boolean,
    onSignOut: () -> Unit
) {
    val initials = remember(displayName) {
        displayName.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "BA" }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                if (!photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = stringResource(R.string.profile_avatar_desc),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!email.isNullOrBlank()) {
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (isGuestMode) Icons.Rounded.PhoneAndroid else Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = if (isGuestMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = when {
                            isGuestMode -> "Guest Mode · Saved on device"
                            isCloudSynced -> "Google Account · Cloud Synced"
                            else -> "Google Account · Syncing..."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isGuestMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = if (isGuestMode) Icons.AutoMirrored.Rounded.Login else Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = stringResource(
                        if (isGuestMode) R.string.action_switch_to_google else R.string.action_sign_out
                    ),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isGuestMode) "Google Sign-In" else stringResource(R.string.action_sign_out),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun UserLevelAndComplexityCard(
    rank: BARank,
    totalXp: Int
) {
    val currentDiff = rank.currentDifficulty
    val tierAccent = difficultyAccentColor(currentDiff.tier)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.profile_level_overline),
                        style = MaterialTheme.typography.labelSmall,
                        color = tierAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Level ${rank.level} · ${rank.title}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = tierAccent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "$totalXp XP",
                        style = MaterialTheme.typography.labelMedium,
                        color = tierAccent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { rank.progressFor(totalXp) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = tierAccent,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                strokeCap = StrokeCap.Round
            )

            Text(
                text = if (rank.isQuestPassed) {
                    "You reached Level 100 and unlocked flagship Capstone projects across every domain!"
                } else {
                    "Your User Profile level controls project scale: every time you level up into a higher tier, new projects automatically generate larger scope & more stories (${rank.nextLevelXp - totalXp} XP to Level ${rank.level + 1})."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Complexity Tier Ladder
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ProjectDifficulty.entries.forEach { diff ->
                    val unlocked = rank.level >= diff.minLevel
                    val isCurrent = diff == currentDiff
                    val accent = difficultyAccentColor(diff.tier)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isCurrent) {
                            accent.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = if (isCurrent) BorderStroke(1.dp, accent) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (unlocked) accent else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${diff.label} (Lvl ${diff.minLevel}–${diff.maxLevel})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
                                )
                                Text(
                                    text = "${diff.targetStoryCount} stories · ${diff.summaryDescription}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isCurrent) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = accent
                                ) {
                                    Text(
                                        text = "ACTIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserPortfolioStatsCard(
    projects: List<BAProject>,
    quizAttempts: List<QuizAttempt>
) {
    val totalDoneStories = projects.sumOf { p -> p.userStories.count { it.column == KanbanColumn.DONE } }
    val totalStories = projects.sumOf { it.userStories.size }
    val avgQuizPct = if (quizAttempts.isNotEmpty()) {
        quizAttempts.map { it.score * 100f / it.totalQuestions.coerceAtLeast(1) }.average().roundToInt()
    } else {
        0
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ProfileStatTile(
            label = "Projects",
            value = "${projects.size}",
            modifier = Modifier.weight(1f)
        )
        ProfileStatTile(
            label = "Stories Done",
            value = "$totalDoneStories/$totalStories",
            modifier = Modifier.weight(1f)
        )
        ProfileStatTile(
            label = "Quizzes",
            value = if (quizAttempts.isEmpty()) "0" else "${quizAttempts.size} · $avgQuizPct%",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ProfileStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ProjectHistoryItemCard(
    project: BAProject,
    summary: ProjectExecutiveSummary,
    isActive: Boolean,
    onSummarize: () -> Unit,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val diffAccent = difficultyAccentColor(project.difficultyTier)
    val dateLabel = remember(project.createdAtMillis) {
        DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(project.createdAtMillis))
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 0.5.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_project_card_${project.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = diffAccent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = project.difficultyLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = diffAccent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = project.domain,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (isActive) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "ACTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("delete_history_project_${project.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete project from history",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${project.companyName} · Started $dateLabel · ${summary.statusLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Project Progress Milestones compact pills (Requirements / Design / Testing)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                summary.milestoneSnapshots.forEach { m ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (m.achieved) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${m.percent}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (m.achieved) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = m.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            LinearProgressIndicator(
                progress = { summary.overallCompletionPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                strokeCap = StrokeCap.Round
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSummarize,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("summarize_project_${project.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Summarize,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_summarize_project),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onOpen,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("open_history_project_${project.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isActive) "Resume" else "Open",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun ProjectSummaryDialog(
    summary: ProjectExecutiveSummary,
    onDismiss: () -> Unit,
    onOpenProject: () -> Unit,
    onCopiedReport: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val diffAccent = difficultyAccentColor(summary.difficultyTier)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 680.dp)
                .padding(vertical = 20.dp)
                .testTag("project_summary_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.project_summary_dialog_overline),
                            style = MaterialTheme.typography.labelSmall,
                            color = diffAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = summary.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${summary.companyName} · ${summary.domain} · ${summary.difficultyLabel} · ${summary.statusLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_project_summary_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close_summary)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)

                // Scrollable Executive Report Content
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Executive Overview
                    SummarySectionBox(
                        icon = Icons.Rounded.Description,
                        title = "Executive Overview"
                    ) {
                        Text(
                            text = summary.executiveOverview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Business Objective
                    SummarySectionBox(
                        icon = Icons.Rounded.TrackChanges,
                        title = "Business Objective"
                    ) {
                        Text(
                            text = summary.businessGoal,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Project Progress Milestones (Requirements / Design / Testing)
                    SummarySectionBox(
                        icon = Icons.Rounded.FactCheck,
                        title = "Project Progress Milestones (${summary.overallCompletionPercent}%)"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            summary.milestoneSnapshots.forEach { row ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = row.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (row.achieved) "100% · Achieved" else "${row.percent}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (row.achieved) {
                                                MaterialTheme.colorScheme.tertiary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { row.percent / 100f },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                        color = if (row.achieved) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        strokeCap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }

                    // Requirements Confirmation & BA Analysis
                    SummarySectionBox(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Requirements Confirmation & BA Analysis"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Baseline Status: ${if (summary.requirementsConfirmed) "Confirmed & Locked" else "Pending Confirmation"} (${summary.requirementsReviewedCount}/${summary.requirementsTotalCount} items reviewed)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (summary.requirementsConfirmed) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Root Cause / Problem: ${summary.problemStatementSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Risks & Assumptions: ${summary.riskAndAssumptionSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            val hasMoscow = summary.moscowBreakdown.values.any { it.isNotEmpty() }
                            if (hasMoscow) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "MoSCoW Scope Prioritization:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                MoSCoWPriority.entries.forEach { priority ->
                                    val stories = summary.moscowBreakdown[priority].orEmpty()
                                    if (stories.isNotEmpty()) {
                                        Text(
                                            text = "• ${priority.label}: ${stories.joinToString("; ")}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Delivery, Stakeholders & Quiz Metrics
                    SummarySectionBox(
                        icon = Icons.Rounded.Groups,
                        title = "Delivery, Stakeholders & Assessment"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = "• Stories Delivered: ${summary.storiesDone} / ${summary.storiesTotal} (${summary.storyPointsDone} / ${summary.storyPointsTotal} pts)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "• Stakeholders Consulted: ${summary.stakeholdersInterviewedCount} / 4 (${summary.totalConversationTurns} dialogue turns)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "• Best Scenario Quiz: ${summary.bestQuizScoreLabel ?: "Not attempted yet"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Pinned Stakeholder Decisions
                    if (summary.pinnedDecisions.isNotEmpty()) {
                        SummarySectionBox(
                            icon = Icons.Rounded.PendingActions,
                            title = "Key Pinned Decisions (${summary.pinnedDecisions.size})"
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                summary.pinnedDecisions.forEach { decision ->
                                    Text(
                                        text = "• $decision",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Actionable BA Takeaways
                    SummarySectionBox(
                        icon = Icons.Rounded.Lightbulb,
                        title = "Key BA Takeaways"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            summary.keyTakeaways.forEach { takeaway ->
                                Text(
                                    text = "• $takeaway",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)

                // Footer Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(summary.formattedShareReport))
                            onCopiedReport()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("copy_project_summary_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_copy_summary))
                    }

                    Button(
                        onClick = onOpenProject,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("summary_open_project_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_open_project))
                    }
                }
            }
        }
    }
}

@Composable
private fun SummarySectionBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            content()
        }
    }
}
