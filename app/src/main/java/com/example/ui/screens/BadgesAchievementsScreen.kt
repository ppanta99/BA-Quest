package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.KanbanColumn
import com.example.data.model.ProjectProgressEngine
import com.example.ui.components.MilestoneBadgesCard
import com.example.ui.components.horizontalScreenPadding
import com.example.ui.components.widthClassFor
import com.example.ui.theme.BAQuestRadii
import com.example.ui.theme.BAQuestSpacing
import com.example.viewmodel.BAQuestUiState

private data class SkillAchievementItem(
    val id: String,
    val title: String,
    val requirement: String,
    val isEarned: Boolean,
    val progressLabel: String
)

/**
 * Dedicated Badges & Achievements screen accessible through the Hamburger Navigation Drawer (Section 30).
 * Displays Current Level, XP progression, Earned & Locked Milestone Badges (10–100),
 * and practical BA skill accomplishments derived strictly from real completed learner work.
 */
@Composable
fun BadgesAchievementsScreen(
    uiState: BAQuestUiState,
    onReplayBadge: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val skillAchievements = remember(uiState.projects, uiState.quizAttempts, uiState.totalXp) {
        val totalProjects = uiState.projects.size
        val totalInterviewed = uiState.projects.sumOf { ProjectProgressEngine.countStakeholdersConsulted(it) }
        val totalPinnedDecisions = uiState.projects.sumOf { ProjectProgressEngine.countPinnedDecisions(it) }
        val confirmedBaselines = uiState.projects.count { it.analysisWorkspace.isRequirementsConfirmed }
        val doneStories = uiState.projects.sumOf { proj ->
            proj.userStories.count { it.column == KanbanColumn.DONE }
        }
        val completedLifecycleSteps = uiState.projects.sumOf { it.analysisWorkspace.completedLifecycleSteps.size }
        val passedQuizzes = uiState.quizAttempts.count { attempt ->
            attempt.totalQuestions > 0 && attempt.score.toFloat() / attempt.totalQuestions.toFloat() >= 0.8f
        }

        listOf(
            SkillAchievementItem(
                id = "ach_starter_spark",
                title = "Starter Spark",
                requirement = "Start your first simulated BA project.",
                isEarned = totalProjects >= 1,
                progressLabel = "${totalProjects.coerceAtMost(1)}/1 project"
            ),
            SkillAchievementItem(
                id = "ach_stakeholder_interviewer",
                title = "Stakeholder Interviewer",
                requirement = "Consult at least 4 stakeholders across your projects.",
                isEarned = totalInterviewed >= 4,
                progressLabel = "${totalInterviewed.coerceAtMost(4)}/4 interviews"
            ),
            SkillAchievementItem(
                id = "ach_decision_scribe",
                title = "Decision Scribe",
                requirement = "Pin at least 3 key stakeholder decisions in Meeting Logs.",
                isEarned = totalPinnedDecisions >= 3,
                progressLabel = "${totalPinnedDecisions.coerceAtMost(3)}/3 decisions"
            ),
            SkillAchievementItem(
                id = "ach_requirements_specialist",
                title = "Requirements Baseline Owner",
                requirement = "Approve a validated requirements baseline after stakeholder discovery.",
                isEarned = confirmedBaselines >= 1,
                progressLabel = "${confirmedBaselines.coerceAtMost(1)}/1 baseline"
            ),
            SkillAchievementItem(
                id = "ach_lifecycle_practitioner",
                title = "End-to-End BA Practitioner",
                requirement = "Complete at least 6 interactive steps in the BA Lifecycle Studio.",
                isEarned = completedLifecycleSteps >= 6,
                progressLabel = "${completedLifecycleSteps.coerceAtMost(6)}/6 steps"
            ),
            SkillAchievementItem(
                id = "ach_agile_delivery",
                title = "Agile Delivery Guide",
                requirement = "Verify and release at least 3 user stories through Quality Gates to Done.",
                isEarned = doneStories >= 3,
                progressLabel = "${doneStories.coerceAtMost(3)}/3 stories"
            ),
            SkillAchievementItem(
                id = "ach_quiz_scholar",
                title = "Competency Challenger",
                requirement = "Score 80% or higher on an AI project scenario quiz.",
                isEarned = passedQuizzes >= 1,
                progressLabel = "${passedQuizzes.coerceAtMost(1)}/1 high score"
            )
        )
    }

    val earnedSkillsCount = skillAchievements.count { it.isEarned }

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
                    .testTag("badges_achievements_list"),
                contentPadding = PaddingValues(horizontal = hPadding, vertical = BAQuestSpacing.md),
                verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.section)
            ) {
                // 1. Current Level & XP Progression Summary
                item(key = "badges_level_summary") {
                    Card(
                        shape = RoundedCornerShape(BAQuestRadii.card),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(BAQuestSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "LEVEL ${uiState.currentRank.level} / 100",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = uiState.currentRank.title,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${uiState.totalXp} XP",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { uiState.currentRank.progressFor(uiState.totalXp) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                strokeCap = StrokeCap.Round
                            )

                            Text(
                                text = if (uiState.currentRank.isQuestPassed) {
                                    "You have reached Level 100 and earned every level milestone badge."
                                } else {
                                    "${uiState.currentRank.nextLevelXp - uiState.totalXp} XP remaining to reach Level ${uiState.currentRank.level + 1}."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 2. Earned & Locked Level Milestone Badges (10–100 + Champion Trophy)
                item(key = "badges_level_grid") {
                    MilestoneBadgesCard(
                        rank = uiState.currentRank,
                        unlockedMilestoneLevels = uiState.unlockedMilestoneLevels,
                        hasPassedBAQuest = uiState.hasPassedBAQuest,
                        onReplayBadge = onReplayBadge
                    )
                }

                // 3. Practical BA Skill Accomplishments
                item(key = "skill_achievements_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Practical BA Accomplishments",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$earnedSkillsCount/${skillAchievements.size} earned",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                items(skillAchievements, key = { it.id }) { achievement ->
                    Card(
                        shape = RoundedCornerShape(BAQuestRadii.button),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(
                            width = if (achievement.isEarned) 1.dp else 0.5.dp,
                            color = if (achievement.isEarned) {
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(achievement.id)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (achievement.isEarned) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (achievement.isEarned) {
                                            Icons.Rounded.CheckCircle
                                        } else {
                                            Icons.Rounded.Lock
                                        },
                                        contentDescription = if (achievement.isEarned) "Earned" else "Locked",
                                        tint = if (achievement.isEarned) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = achievement.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = achievement.requirement,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = achievement.progressLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (achievement.isEarned) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Honest disclaimer per Section 30
                item(key = "badges_disclaimer") {
                    Text(
                        text = "In-app badges and achievements recognize simulated Business Analysis practice inside BA Quest and are not externally accredited certifications.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }

                item { Spacer(modifier = Modifier.height(BAQuestSpacing.sm)) }
            }
        }
    }
}
