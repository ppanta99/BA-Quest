package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.example.ui.theme.BAQuestRadii
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.baQuestColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun rememberReduceMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

@Composable
private fun rememberIsSceneAnimating(isPageActive: Boolean, reduceMotion: Boolean): Boolean {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    return isPageActive && !reduceMotion && lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
}

@Composable
private fun rememberGentlePulse(animating: Boolean, durationMillis: Int = 2600): Float {
    if (!animating) return 0.5f
    val transition = rememberInfiniteTransition(label = "onboarding_pulse")
    val value by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_value"
    )
    return value
}

/**
 * Official 4-color Google "G" emblem rendered cleanly on Canvas for Google Sign-In branding.
 */
@Composable
fun GoogleGLogoBadge(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = w * 0.21f
        val inset = strokeWidth / 2f
        val arcSize = Size(w - strokeWidth, h - strokeWidth)
        val topLeft = Offset(inset, inset)

        // Blue (right & middle bar)
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -10f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Green (bottom)
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Yellow (left)
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 145f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Red (top)
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 215f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Horizontal crossbar
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(w * 0.50f, h * 0.50f),
            end = Offset(w * 0.94f, h * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt
        )
    }
}

/**
 * Slide 1: From Zero to Hero — ascending steps, progressing learner, and glowing summit star.
 */
@Composable
fun ZeroToHeroIllustration(
    isPageActive: Boolean,
    reduceMotion: Boolean,
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    val animating = rememberIsSceneAnimating(isPageActive, reduceMotion)
    var triggered by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(isPageActive, reduceMotion) {
        if (reduceMotion) {
            triggered = true
        } else if (isPageActive) {
            delay(80L)
            triggered = true
        }
    }

    val progress by animateFloatAsState(
        targetValue = if (triggered) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 950, easing = FastOutSlowInEasing),
        label = "zero_to_hero_progress"
    )
    val pulse = rememberGentlePulse(animating = animating, durationMillis = 2400)

    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val secondary = MaterialTheme.colorScheme.secondary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val surfaceCard = MaterialTheme.colorScheme.surfaceContainerLowest

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(224.dp)
            .clearAndSetSemantics { contentDescription = contentDescriptionText }
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.52f, size.height * 0.48f),
                        radius = size.minDimension * 0.58f
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
            val w = size.width
            val h = size.height
            val baseBottom = h * 0.88f

            // Four ascending steps
            val stepCount = 4
            val stepW = w * 0.17f
            val stepGap = w * 0.03f
            val startX = w * 0.11f
            val stepHeights = listOf(h * 0.18f, h * 0.32f, h * 0.47f, h * 0.63f)

            for (i in 0 until stepCount) {
                val reveal = ((progress * 1.4f) - i * 0.12f).coerceIn(0f, 1f)
                val x = startX + i * (stepW + stepGap)
                val targetH = stepHeights[i] * (0.4f + 0.6f * reveal)
                val stepColor = when (i) {
                    0 -> primaryContainer
                    1 -> primary.copy(alpha = 0.28f)
                    2 -> primary.copy(alpha = 0.56f)
                    else -> primary
                }
                drawRoundRect(
                    color = stepColor,
                    topLeft = Offset(x, baseBottom - targetH),
                    size = Size(stepW, targetH),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }

            // Dotted upward trajectory arc
            val arcPath = Path().apply {
                moveTo(startX + stepW * 0.5f, baseBottom - stepHeights[0] - h * 0.14f)
                quadraticTo(
                    w * 0.45f,
                    h * 0.18f,
                    startX + 3 * (stepW + stepGap) + stepW * 0.5f,
                    baseBottom - stepHeights[3] - h * 0.10f
                )
            }
            drawPath(
                path = arcPath,
                color = secondary.copy(alpha = 0.45f * progress),
                style = Stroke(
                    width = 4f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f))
                )
            )

            // Minimalist learner character progressing from step 1 up towards step 3
            val charProgress = progress.coerceIn(0f, 1f)
            val charX = startX + (0.5f + 1.95f * charProgress) * (stepW + stepGap) + stepW * 0.48f
            val stepSupportY = baseBottom - (stepHeights[0] + (stepHeights[2] - stepHeights[0]) * charProgress)
            val bobOffset = if (animating) sin(pulse * PI.toFloat()) * 4f else 0f
            val charFootY = stepSupportY - 4f - bobOffset

            // Shadow under learner
            drawOval(
                color = primary.copy(alpha = 0.18f),
                topLeft = Offset(charX - 18f, stepSupportY - 6f),
                size = Size(36f, 9f)
            )
            // Legs
            drawLine(
                color = onSurface,
                start = Offset(charX - 6f, charFootY - 18f),
                end = Offset(charX - 10f, charFootY),
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = onSurface,
                start = Offset(charX + 6f, charFootY - 18f),
                end = Offset(charX + 11f, charFootY),
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )
            // Torso
            drawRoundRect(
                color = primary,
                topLeft = Offset(charX - 13f, charFootY - 48f),
                size = Size(26f, 32f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            // Head
            drawCircle(
                color = surfaceCard,
                radius = 12f,
                center = Offset(charX, charFootY - 62f)
            )
            drawCircle(
                color = onSurface,
                radius = 12f,
                center = Offset(charX, charFootY - 62f),
                style = Stroke(width = 3.5f)
            )

            // Glowing Achievement Star above the top step
            val starReveal = ((progress - 0.3f) / 0.7f).coerceIn(0f, 1f)
            val starCenter = Offset(
                x = startX + 3 * (stepW + stepGap) + stepW * 0.5f,
                y = baseBottom - stepHeights[3] - h * 0.18f - (if (animating) pulse * 5f else 0f)
            )
            if (starReveal > 0f) {
                val glowRadius = (36f + pulse * 14f) * starReveal
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ChampionGold.copy(alpha = 0.42f * starReveal),
                            primary.copy(alpha = 0.14f * starReveal),
                            Color.Transparent
                        ),
                        center = starCenter,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = starCenter
                )
                drawStar(
                    center = starCenter,
                    outerRadius = 21f * (0.6f + 0.4f * starReveal),
                    innerRadius = 9.5f * (0.6f + 0.4f * starReveal),
                    color = ChampionGold.copy(alpha = starReveal)
                )
            }
        }
    }
}

/**
 * Slide 2: Enter Your Virtual Workplace — modern office dashboard, charts, project brief, and alert pill.
 */
@Composable
fun VirtualWorkplaceIllustration(
    isPageActive: Boolean,
    reduceMotion: Boolean,
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    val animating = rememberIsSceneAnimating(isPageActive, reduceMotion)
    var triggered by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(isPageActive, reduceMotion) {
        if (reduceMotion) {
            triggered = true
        } else if (isPageActive) {
            delay(80L)
            triggered = true
        }
    }

    val chartProgress by animateFloatAsState(
        targetValue = if (triggered) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 850, easing = FastOutSlowInEasing),
        label = "workplace_chart_progress"
    )
    val pulse = rememberGentlePulse(animating = animating, durationMillis = 2800)
    val floatY = if (animating) (pulse - 0.5f) * 6f else 0f

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val success = MaterialTheme.baQuestColors.success

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(224.dp)
            .clearAndSetSemantics { contentDescription = contentDescriptionText }
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = 0.13f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.minDimension * 0.6f
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Main Dashboard Screen
        Surface(
            shape = RoundedCornerShape(BAQuestRadii.card),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 2.dp,
            modifier = Modifier
                .width(236.dp)
                .height(152.dp)
                .offset(y = (floatY * 0.4f).dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).background(primary, CircleShape))
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(7.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(4.dp))
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                // Animated Dashboard Bars + Trend Line
                Canvas(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                    val bars = listOf(0.42f, 0.68f, 0.54f, 0.92f)
                    val barW = size.width * 0.13f
                    val gap = size.width * 0.08f
                    val startX = size.width * 0.08f
                    bars.forEachIndexed { idx, ratio ->
                        val animRatio = ratio * ((chartProgress * 1.25f) - idx * 0.08f).coerceIn(0f, 1f)
                        val barH = size.height * animRatio
                        val x = startX + idx * (barW + gap)
                        drawRoundRect(
                            color = if (idx == 3) primary else primary.copy(alpha = 0.25f + idx * 0.15f),
                            topLeft = Offset(x, size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                    }
                    // Trend line
                    if (chartProgress > 0.2f) {
                        val lineAlpha = ((chartProgress - 0.2f) / 0.8f).coerceIn(0f, 1f)
                        drawLine(
                            color = success.copy(alpha = lineAlpha),
                            start = Offset(startX + barW * 0.5f, size.height * 0.65f),
                            end = Offset(startX + 3 * (barW + gap) + barW * 0.5f, size.height * 0.14f),
                            strokeWidth = 4.5f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(4.dp))
                    )
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(8.dp)
                            .background(secondary.copy(alpha = 0.28f), RoundedCornerShape(4.dp))
                    )
                }
            }
        }

        // Floating Project Notification Pill (top-right)
        AnimatedVisibility(
            visible = triggered,
            enter = fadeIn(tween(450, delayMillis = 150)) + scaleIn(tween(450, delayMillis = 150), initialScale = 0.88f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 18.dp, top = 12.dp)
                .offset(y = (-floatY).dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "New Project Brief",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Floating Business Document Card (bottom-left)
        AnimatedVisibility(
            visible = triggered,
            enter = fadeIn(tween(450, delayMillis = 250)) + scaleIn(tween(450, delayMillis = 250), initialScale = 0.9f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, bottom = 10.dp)
                .offset(y = (floatY * 0.8f).dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "FinTech Scope",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "KPIs & Constraints",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Slide 3: Think Like a Business Analyst — stakeholder dialogue converting into structured requirements.
 */
@Composable
fun ThinkLikeBAIllustration(
    isPageActive: Boolean,
    reduceMotion: Boolean,
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    val animating = rememberIsSceneAnimating(isPageActive, reduceMotion)
    var step by remember { mutableStateOf(if (reduceMotion) 3 else 0) }
    LaunchedEffect(isPageActive, reduceMotion) {
        if (reduceMotion) {
            step = 3
        } else if (isPageActive) {
            if (step == 0) {
                delay(120L)
                step = 1
                delay(280L)
                step = 2
                delay(280L)
                step = 3
            }
        }
    }

    val connectorProgress by animateFloatAsState(
        targetValue = if (step >= 3) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 650, easing = FastOutSlowInEasing),
        label = "req_connector"
    )
    val pulse = rememberGentlePulse(animating = animating, durationMillis = 2500)
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val success = MaterialTheme.baQuestColors.success

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(224.dp)
            .clearAndSetSemantics { contentDescription = contentDescriptionText }
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.52f),
                        radius = size.minDimension * 0.6f
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top row: Stakeholder + Animated Conversation Bubbles + Analyst
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Stakeholder avatar node
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, secondary.copy(alpha = 0.35f)),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "PM",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = secondary
                        )
                    }
                }

                // Conversation bubbles between characters
                Column(
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AnimatedVisibility(
                        visible = step >= 1,
                        enter = fadeIn(tween(300)) + scaleIn(tween(300), initialScale = 0.9f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = "“Checkout drops 30% on mobile…”",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = step >= 2,
                        enter = fadeIn(tween(300)) + scaleIn(tween(300), initialScale = 0.9f),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "“Let’s isolate root cause & KPIs.”",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // BA avatar node
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "BA",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            // Connecting data flow line from dialogue into Requirements Document
            Canvas(modifier = Modifier.width(180.dp).height(26.dp)) {
                val midX = size.width * 0.5f
                val lineHeight = size.height * connectorProgress
                drawLine(
                    color = primary.copy(alpha = 0.65f),
                    start = Offset(midX, 0f),
                    end = Offset(midX, lineHeight),
                    strokeWidth = 4f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                    cap = StrokeCap.Round
                )
                if (connectorProgress > 0.25f) {
                    val dotY = if (animating) size.height * (0.2f + 0.7f * pulse) else size.height * 0.6f
                    drawCircle(
                        color = primary,
                        radius = 5.5f,
                        center = Offset(midX, dotY.coerceAtMost(lineHeight))
                    )
                }
            }

            // Resulting Requirements & Process Document
            Surface(
                shape = RoundedCornerShape(BAQuestRadii.card),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (step >= 3) primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .width(252.dp)
                    .alpha(0.35f + 0.65f * connectorProgress)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Workspaces,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Requirements & Flow",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = success,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "REQ-01",
                                style = MaterialTheme.typography.labelSmall,
                                color = primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "Guest 1-tap checkout flow",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Slide 4: Build Skills. Unlock Success. — XP progress, sequential badges, trophy, and project experience folder.
 */
@Composable
fun BuildSkillsIllustration(
    isPageActive: Boolean,
    reduceMotion: Boolean,
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    val animating = rememberIsSceneAnimating(isPageActive, reduceMotion)
    var revealCount by remember { mutableStateOf(if (reduceMotion) 3 else 0) }
    LaunchedEffect(isPageActive, reduceMotion) {
        if (reduceMotion) {
            revealCount = 3
        } else if (isPageActive) {
            if (revealCount == 0) {
                delay(100L)
                revealCount = 1
                delay(220L)
                revealCount = 2
                delay(220L)
                revealCount = 3
            }
        }
    }

    val xpFill by animateFloatAsState(
        targetValue = if (revealCount >= 1) 0.78f else 0.08f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 900, easing = FastOutSlowInEasing),
        label = "xp_fill"
    )
    val pulse = rememberGentlePulse(animating = animating, durationMillis = 2500)
    val primary = MaterialTheme.colorScheme.primary
    val success = MaterialTheme.baQuestColors.success

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(224.dp)
            .clearAndSetSemantics { contentDescription = contentDescriptionText }
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.minDimension * 0.6f
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(BAQuestRadii.card),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.width(268.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: Trophy + Experience Folder
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(
                                    color = ChampionGold.copy(alpha = 0.16f + (if (animating) pulse * 0.10f else 0.04f)),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = ChampionGold,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Skill Progression",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Starter -> Enterprise",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderCopy,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.padding(7.dp).size(18.dp)
                        )
                    }
                }

                // Animated XP progress bar
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "BA Experience",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${(xpFill * 100).toInt()}% to next tier",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = primary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(999.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(xpFill)
                                .height(10.dp)
                                .background(
                                    brush = Brush.horizontalGradient(listOf(primary, MaterialTheme.colorScheme.secondary)),
                                    shape = RoundedCornerShape(999.dp)
                                )
                        )
                    }
                }

                // Three achievement medallions revealed sequentially
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val badges = listOf(
                        Triple(Icons.Rounded.Verified, "Discovery", primary),
                        Triple(Icons.Rounded.AutoGraph, "Analysis", success),
                        Triple(Icons.Rounded.Star, "Mastery", ChampionGold)
                    )
                    badges.forEachIndexed { index, (icon, label, tint) ->
                        val visible = revealCount >= index + 1
                        AnimatedVisibility(
                            visible = visible,
                            enter = fadeIn(tween(280)) + scaleIn(tween(280), initialScale = 0.8f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.8.dp, tint.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        if (!visible) {
                            Spacer(modifier = Modifier.width(72.dp).height(28.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Slide 5: Your Future Starts Today — compact briefcase, glowing emblem, and subtle blue particles
 * leaving generous vertical room for the authentication buttons.
 */
@Composable
fun FutureCareerIllustration(
    isPageActive: Boolean,
    reduceMotion: Boolean,
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    val animating = rememberIsSceneAnimating(isPageActive, reduceMotion)
    var triggered by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(isPageActive, reduceMotion) {
        if (reduceMotion) {
            triggered = true
        } else if (isPageActive) {
            delay(50L)
            triggered = true
        }
    }

    val enterScale by animateFloatAsState(
        targetValue = if (triggered) 1f else 0.86f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 550, easing = FastOutSlowInEasing),
        label = "briefcase_scale"
    )
    val pulse = rememberGentlePulse(animating = animating, durationMillis = 2600)
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val onSurface = MaterialTheme.colorScheme.onSurface
    val surfaceCard = MaterialTheme.colorScheme.surfaceContainerLowest

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(142.dp)
            .clearAndSetSemantics { contentDescription = contentDescriptionText }
            .drawBehind {
                val glowRadius = size.minDimension * (0.56f + (if (animating) pulse * 0.08f else 0.03f))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.20f),
                            primary.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.52f),
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = Offset(size.width * 0.5f, size.height * 0.52f)
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(164.dp, 132.dp)) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.56f

            // Subtle blue accent particles
            val particles = listOf(
                Offset(w * 0.16f, h * 0.28f) to 5f,
                Offset(w * 0.84f, h * 0.22f) to 6f,
                Offset(w * 0.12f, h * 0.72f) to 4f,
                Offset(w * 0.88f, h * 0.74f) to 4.5f,
                Offset(w * 0.30f, h * 0.16f) to 3.5f
            )
            particles.forEachIndexed { index, (pos, radius) ->
                val drift = if (animating) sin((pulse + index * 0.2f) * PI.toFloat()) * 4f else 0f
                drawCircle(
                    color = primary.copy(alpha = 0.35f + (index % 2) * 0.2f),
                    radius = radius * enterScale,
                    center = Offset(pos.x, pos.y + drift)
                )
            }

            // Briefcase handle
            val handleW = w * 0.24f * enterScale
            val handleH = h * 0.14f * enterScale
            drawRoundRect(
                color = onSurface.copy(alpha = 0.85f),
                topLeft = Offset(cx - handleW / 2f, cy - h * 0.34f * enterScale),
                size = Size(handleW, handleH),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(width = 7f)
            )

            // Briefcase body
            val caseW = w * 0.62f * enterScale
            val caseH = h * 0.48f * enterScale
            val caseTop = cy - caseH * 0.46f
            val caseLeft = cx - caseW / 2f
            drawRoundRect(
                color = primary,
                topLeft = Offset(caseLeft, caseTop),
                size = Size(caseW, caseH),
                cornerRadius = CornerRadius(20f, 20f)
            )
            // Upper flap line
            drawLine(
                color = primaryContainer.copy(alpha = 0.55f),
                start = Offset(caseLeft + 10f, caseTop + caseH * 0.36f),
                end = Offset(caseLeft + caseW - 10f, caseTop + caseH * 0.36f),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
            // Center clasp
            drawRoundRect(
                color = ChampionGold,
                topLeft = Offset(cx - 10f, caseTop + caseH * 0.30f),
                size = Size(20f, 14f),
                cornerRadius = CornerRadius(5f, 5f)
            )

            // Glowing achievement star emblem at top-right corner of briefcase
            val badgeCenter = Offset(caseLeft + caseW - 6f, caseTop + 4f)
            drawCircle(
                color = surfaceCard,
                radius = 20f * enterScale,
                center = badgeCenter
            )
            drawCircle(
                color = ChampionGold.copy(alpha = 0.22f),
                radius = 20f * enterScale,
                center = badgeCenter
            )
            drawStar(
                center = badgeCenter,
                outerRadius = 12f * enterScale,
                innerRadius = 5.5f * enterScale,
                color = ChampionGold
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color
) {
    val path = Path()
    val points = 5
    val angleStep = (PI / points).toFloat()
    var angle = (-PI / 2.0).toFloat()
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + cos(angle) * r
        val y = center.y + sin(angle) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        angle += angleStep
    }
    path.close()
    drawPath(path = path, color = color)
}
