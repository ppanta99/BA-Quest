package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.BARank
import com.example.data.model.BadgePalette
import com.example.data.model.MilestoneBadge
import com.example.data.model.MilestoneProgression
import com.example.data.model.ProjectDifficulty
import com.example.ui.theme.BadgeAmber
import com.example.ui.theme.BadgeCobalt
import com.example.ui.theme.BadgeCoral
import com.example.ui.theme.BadgeCrimson
import com.example.ui.theme.BadgeEmerald
import com.example.ui.theme.BadgeIndigo
import com.example.ui.theme.BadgeSky
import com.example.ui.theme.BadgeTeal
import com.example.ui.theme.BadgeViolet
import com.example.ui.theme.CelebrationScrim
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.ChampionGoldDeep
import com.example.ui.theme.ChampionGoldLight
import com.example.ui.voice.CelebrationSoundPlayer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun badgeAccentColor(palette: BadgePalette): Color = when (palette) {
    BadgePalette.EMERALD -> BadgeEmerald
    BadgePalette.SKY -> BadgeSky
    BadgePalette.COBALT -> BadgeCobalt
    BadgePalette.INDIGO -> BadgeIndigo
    BadgePalette.VIOLET -> BadgeViolet
    BadgePalette.AMBER -> BadgeAmber
    BadgePalette.CORAL -> BadgeCoral
    BadgePalette.TEAL -> BadgeTeal
    BadgePalette.CRIMSON -> BadgeCrimson
    BadgePalette.CHAMPION_GOLD -> ChampionGold
}

fun difficultyAccentColor(tier: Int): Color = when (tier) {
    1 -> BadgeEmerald
    2 -> BadgeSky
    3 -> BadgeCobalt
    4 -> BadgeAmber
    else -> ChampionGold
}

private fun badgeIconForLevel(level: Int): ImageVector = when {
    level >= 100 -> Icons.Rounded.EmojiEvents
    level >= 80 -> Icons.Rounded.WorkspacePremium
    level >= 50 -> Icons.Rounded.MilitaryTech
    level >= 30 -> Icons.Rounded.Verified
    else -> Icons.Rounded.Star
}

private data class ConfettiParticle(
    val startXFraction: Float,
    val phaseOffset: Float,
    val speed: Float,
    val swayAmplitude: Float,
    val widthDp: Float,
    val heightDp: Float,
    val spinSpeed: Float,
    val colorIndex: Int
)

/**
 * Full-screen animated celebration modal triggered every 10 levels (Levels 10..90) and with
 * an elevated Grand Victory presentation at Level 100 ("Passed the BA Quest!").
 * Automatically plays a synthesized celebratory chime/fanfare when opened.
 */
@Composable
fun MilestoneCelebrationDialog(
    badge: MilestoneBadge,
    onDismiss: () -> Unit
) {
    val accent = badgeAccentColor(badge.palette)
    var entered by remember(badge.level) { mutableStateOf(false) }

    LaunchedEffect(badge.level) {
        entered = true
        CelebrationSoundPlayer.playMilestoneCelebration(isGrandVictory = badge.isGrandVictory)
    }

    DisposableEffect(badge.level) {
        onDispose {
            CelebrationSoundPlayer.stop()
        }
    }

    val badgeScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.35f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "milestone_badge_scale"
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "milestone_card_alpha"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "celebration_loop")
    val confettiPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (badge.isGrandVictory) 3200 else 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_fall_phase"
    )
    val haloPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_pulse"
    )
    val rayRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sunburst_rotation"
    )

    val particles = remember(badge.level) {
        val count = if (badge.isGrandVictory) 46 else 28
        List(count) { idx ->
            val seed = (idx * 37 + badge.level * 13) % 97
            ConfettiParticle(
                startXFraction = ((idx * 19 + 7) % 100) / 100f,
                phaseOffset = (seed % 100) / 100f,
                speed = 0.7f + (seed % 7) * 0.12f,
                swayAmplitude = 12f + (idx % 5) * 7f,
                widthDp = 6f + (idx % 3) * 2.5f,
                heightDp = 10f + (idx % 4) * 3f,
                spinSpeed = 120f + (idx % 6) * 45f,
                colorIndex = idx
            )
        }
    }

    val confettiColors = remember(accent, badge.isGrandVictory) {
        if (badge.isGrandVictory) {
            listOf(ChampionGold, ChampionGoldLight, BadgeEmerald, BadgeSky, BadgeCoral, Color.White)
        } else {
            listOf(accent, ChampionGold, BadgeSky, BadgeEmerald, BadgeViolet, Color.White)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CelebrationScrim)
                .testTag(if (badge.isGrandVictory) "grand_victory_celebration_dialog" else "milestone_badge_celebration_dialog"),
            contentAlignment = Alignment.Center
        ) {
            // Animated Confetti Canvas Layer
            Canvas(modifier = Modifier.fillMaxSize()) {
                particles.forEach { p ->
                    val progress = (confettiPhase * p.speed + p.phaseOffset) % 1f
                    val y = -40f + progress * (size.height + 80f)
                    val sway = sin((progress * 2f * PI).toFloat() + p.phaseOffset * 6f) * p.swayAmplitude.dp.toPx()
                    val x = (p.startXFraction * size.width + sway).coerceIn(0f, size.width)
                    val color = confettiColors[p.colorIndex % confettiColors.size]
                    val alpha = (1f - (progress - 0.8f).coerceAtLeast(0f) / 0.2f).coerceIn(0f, 0.92f)
                    val wPx = p.widthDp.dp.toPx()
                    val hPx = p.heightDp.dp.toPx()

                    rotate(degrees = progress * p.spinSpeed, pivot = Offset(x, y)) {
                        drawRoundRect(
                            color = color.copy(alpha = alpha),
                            topLeft = Offset(x - wPx / 2f, y - hPx / 2f),
                            size = Size(wPx, hPx),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                    }
                }
            }

            // Celebration Card
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                border = BorderStroke(
                    width = if (badge.isGrandVictory) 2.dp else 1.25.dp,
                    color = if (badge.isGrandVictory) ChampionGold else accent.copy(alpha = 0.65f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = cardAlpha }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Top Milestone Pill
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (badge.isGrandVictory) {
                            ChampionGold.copy(alpha = 0.18f)
                        } else {
                            accent.copy(alpha = 0.14f)
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (badge.isGrandVictory) ChampionGoldDeep else accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (badge.isGrandVictory) {
                                    stringResource(R.string.quest_complete_overline)
                                } else {
                                    "LEVEL ${badge.level} BADGE UNLOCKED"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (badge.isGrandVictory) ChampionGoldDeep else accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Animated Metallic Badge Medallion with Halo & Sunburst Rays
                    Box(
                        modifier = Modifier
                            .size(152.dp)
                            .graphicsLayer {
                                scaleX = badgeScale
                                scaleY = badgeScale
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val maxRadius = size.minDimension / 2f

                            // Rotating sunburst rays
                            rotate(degrees = rayRotation, pivot = center) {
                                val rayCount = if (badge.isGrandVictory) 16 else 12
                                for (i in 0 until rayCount) {
                                    val angleRad = (i * (360f / rayCount)) * (PI / 180.0)
                                    val inner = maxRadius * 0.54f
                                    val outer = maxRadius * (if (i % 2 == 0) 0.96f else 0.80f) * haloPulse.coerceAtMost(1.04f)
                                    drawLine(
                                        color = accent.copy(alpha = if (badge.isGrandVictory) 0.34f else 0.22f),
                                        start = Offset(
                                            center.x + (cos(angleRad) * inner).toFloat(),
                                            center.y + (sin(angleRad) * inner).toFloat()
                                        ),
                                        end = Offset(
                                            center.x + (cos(angleRad) * outer).toFloat(),
                                            center.y + (sin(angleRad) * outer).toFloat()
                                        ),
                                        strokeWidth = if (badge.isGrandVictory) 4.dp.toPx() else 3.dp.toPx()
                                    )
                                }
                            }

                            // Pulsing outer halo ring
                            drawCircle(
                                color = accent.copy(alpha = 0.24f),
                                radius = maxRadius * 0.72f * haloPulse,
                                center = center,
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }

                        // Core Emblem Circle
                        Box(
                            modifier = Modifier
                                .size(106.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = if (badge.isGrandVictory) {
                                            listOf(ChampionGoldLight, ChampionGold, ChampionGoldDeep)
                                        } else {
                                            listOf(accent.copy(alpha = 0.82f), accent)
                                        }
                                    )
                                )
                                .border(
                                    width = 3.dp,
                                    color = if (badge.isGrandVictory) ChampionGoldLight else Color.White.copy(alpha = 0.85f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = badgeIconForLevel(badge.level),
                                    contentDescription = badge.title,
                                    tint = Color.White,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "LVL ${badge.level}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    // Congratulatory Headline + Badge Title
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = badge.congratulationHeadline,
                            style = if (badge.isGrandVictory) {
                                MaterialTheme.typography.headlineMedium
                            } else {
                                MaterialTheme.typography.titleLarge
                            },
                            color = if (badge.isGrandVictory) ChampionGoldDeep else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("celebration_headline_text")
                        )
                        Text(
                            text = badge.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = badge.congratulationMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Unlocked Complexity Callout
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = badge.unlockedComplexityNote,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }

                    // Actions: Replay Sound + Primary Continue CTA
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                CelebrationSoundPlayer.playMilestoneCelebration(isGrandVictory = badge.isGrandVictory)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("celebration_replay_sound_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VolumeUp,
                                contentDescription = stringResource(R.string.action_replay_celebration_sound),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.action_replay_sound))
                        }

                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (badge.isGrandVictory) ChampionGoldDeep else accent,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("celebration_continue_button")
                        ) {
                            Text(
                                text = if (badge.isGrandVictory) {
                                    stringResource(R.string.action_claim_champion)
                                } else {
                                    stringResource(R.string.action_continue_quest)
                                },
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact BA Mastery & Badge Shelf card displayed on ProjectsScreen.
 * Shows the progressive difficulty ladder (Starter -> Capstone), next 10-level badge countdown,
 * earned milestone badges (tappable to replay animation + sound), and a persistent gold
 * "Passed the BA Quest!" champion banner once Level 100 is reached.
 */
@Composable
fun MilestoneBadgesCard(
    rank: BARank,
    unlockedMilestoneLevels: List<Int>,
    hasPassedBAQuest: Boolean,
    onReplayBadge: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val unlockedSet = remember(unlockedMilestoneLevels, rank.level) {
        unlockedMilestoneLevels.toSet() + MilestoneProgression.milestoneLevels.filter { it <= rank.level }
    }
    val questPassed = hasPassedBAQuest || rank.isQuestPassed
    val currentDifficulty = rank.currentDifficulty
    val nextMilestone = rank.nextMilestoneLevel

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("milestone_badges_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(
            width = if (questPassed) 1.25.dp else 0.5.dp,
            color = if (questPassed) ChampionGold else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Persistent Gold Grand Victory Banner once Level 100 is achieved
            if (questPassed) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ChampionGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onReplayBadge(MilestoneProgression.MAX_LEVEL) }
                        .testTag("passed_ba_quest_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(ChampionGold),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = stringResource(R.string.passed_ba_quest_title),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.passed_ba_quest_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = ChampionGoldDeep,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = stringResource(R.string.passed_ba_quest_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.action_replay_celebration_sound),
                            tint = ChampionGoldDeep,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Header Row: Badge Shelf Title + Earned Counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MilitaryTech,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.milestone_badges_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (nextMilestone != null) {
                                val levelsLeft = nextMilestone - rank.level
                                val unit = if (levelsLeft == 1) "level" else "levels"
                                "Next badge at Level $nextMilestone ($levelsLeft $unit to go)"
                            } else {
                                "All 10 badges earned · Level 100 Master!"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${unlockedSet.size} / ${MilestoneProgression.allBadges.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Progressive Project Complexity Ladder Strip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PROJECT COMPLEXITY",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${currentDifficulty.shortBadge} · ${currentDifficulty.targetStoryCount} stories",
                            style = MaterialTheme.typography.labelSmall,
                            color = difficultyAccentColor(currentDifficulty.tier),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ProjectDifficulty.entries.forEach { tier ->
                            val reached = rank.level >= tier.minLevel
                            val isCurrent = tier == currentDifficulty
                            val tierColor = difficultyAccentColor(tier.tier)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = when {
                                    isCurrent -> tierColor
                                    reached -> tierColor.copy(alpha = 0.22f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = tier.label.take(5),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        isCurrent -> Color.White
                                        reached -> tierColor
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip,
                                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = currentDifficulty.summaryDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Horizontal Scrollable Row of Every-10-Level Milestone Badges (Lvl 10..Lvl 100)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(MilestoneProgression.allBadges, key = { it.level }) { badge ->
                    val isUnlocked = badge.level in unlockedSet
                    val accent = badgeAccentColor(badge.palette)

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isUnlocked) {
                            accent.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (isUnlocked) 1.dp else 0.5.dp,
                            color = if (isUnlocked) accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .width(92.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = isUnlocked) { onReplayBadge(badge.level) }
                            .testTag("milestone_badge_tile_${badge.level}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isUnlocked) accent else MaterialTheme.colorScheme.surfaceContainerHigh
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isUnlocked) badgeIconForLevel(badge.level) else Icons.Rounded.Lock,
                                    contentDescription = if (isUnlocked) {
                                        "Replay ${badge.title} celebration"
                                    } else {
                                        "Locked Level ${badge.level} badge"
                                    },
                                    tint = if (isUnlocked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Text(
                                text = "Lvl ${badge.level}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUnlocked) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = badge.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUnlocked) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
