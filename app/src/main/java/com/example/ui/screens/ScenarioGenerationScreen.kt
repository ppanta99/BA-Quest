package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.GenerationRequestRecord
import com.example.data.local.ScenarioGenerationStore
import com.example.data.model.GeneratedScenarioMeta
import com.example.data.remote.OneShotGenerationResult
import com.example.data.remote.OneShotScenarioGenerator
import com.example.ui.theme.BadgeEmerald
import kotlinx.coroutines.launch

private val AI_INDUSTRY_OPTIONS = listOf(
    "Warehouse & Inventory",
    "Healthcare Intake",
    "Retail Fulfilment",
    "Banking Operations",
    "Public Services",
    "Energy & Utilities"
)

private val AI_DIFFICULTY_OPTIONS = listOf("Starter", "Intermediate", "Advanced")

/**
 * Dedicated screen for Phase 6 One-Shot AI Scenario Generation.
 *
 * Clearly distinguishes offline bundled projects from internet-created AI scenarios.
 * Live AI generation stays disabled by default until approved for a live device test.
 * Never sends account details, private notes, transcripts, or previous project content.
 */
@Composable
fun ScenarioGenerationScreen(
    userKey: String,
    store: ScenarioGenerationStore,
    generator: OneShotScenarioGenerator,
    isLiveEnabled: Boolean,
    onOpenGeneratedScenario: (String) -> Unit,
    onOpenOfflineTravelCase: () -> Unit,
    isDebugOverrideSupported: Boolean = false,
    debugOverrideEnabled: Boolean = false,
    onSetDebugOverride: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val diagnostics by generator.diagnostics.collectAsStateWithLifecycle()
    val effectiveLiveEnabled = isLiveEnabled || (isDebugOverrideSupported && debugOverrideEnabled)
    var selectedIndustry by remember { mutableStateOf(AI_INDUSTRY_OPTIONS.first()) }
    var selectedDifficulty by remember { mutableStateOf(AI_DIFFICULTY_OPTIONS.first()) }
    var fictionalTopic by remember { mutableStateOf("") }
    var isRequestRunning by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var validationErrors by remember { mutableStateOf<List<String>>(emptyList()) }
    var interruptedRecord by remember { mutableStateOf<GenerationRequestRecord?>(null) }
    var savedScenarios by remember(userKey) { mutableStateOf<List<GeneratedScenarioMeta>>(emptyList()) }

    LaunchedEffect(userKey) {
        interruptedRecord = store.reconcileInterruptedRequests(userKey)
        savedScenarios = store.listUserScenarios(userKey)
        generator.refreshDiagnostics(userKey)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("ai_scenario_generator_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "gen_header") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                            Text(
                                text = "Generate a New Project with AI",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Creating a new scenario requires internet access and makes at most one AI request. Once validated and saved locally, the entire five-stage project plays offline with zero extra AI calls.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Privacy guarantee: Only fictional industry, difficulty, and topic inputs are sent. Account details, private notes, transcripts, and prior projects are never included.",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }

            if (!effectiveLiveEnabled) {
                item(key = "gen_disabled_notice") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().testTag("ai_gen_live_disabled_notice")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Live AI generation is off by default",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "This build keeps live model requests disabled until you approve a live device test. Existing offline projects stay fully playable below.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            if (isDebugOverrideSupported) {
                item(key = "gen_debug_controls") {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.tertiary),
                        modifier = Modifier.fillMaxWidth().testTag("ai_gen_debug_panel")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "DEBUG BUILD ONLY · Supervised Test Controls",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = "Temporary live test override",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (debugOverrideEnabled) "ON for this debug device only. Turn off after testing." else "OFF by default. Release builds cannot enable this.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = debugOverrideEnabled,
                                    onCheckedChange = { onSetDebugOverride(it) },
                                    enabled = !isRequestRunning,
                                    modifier = Modifier.testTag("ai_gen_debug_override_switch")
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.fillMaxWidth().testTag("ai_gen_debug_diagnostics")
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Generation Call Counter (metadata only — no prompts, responses, or personal data)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Actual calls (this session): ${diagnostics.sessionProviderCalls}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "Actual calls (persisted across restarts): ${diagnostics.persistedProviderCalls}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "Last request ID: ${diagnostics.lastRequestId ?: "None"}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "Last result: ${diagnostics.lastStatus} (${diagnostics.lastResultCategory})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            interruptedRecord?.let { rec ->
                item(key = "gen_interrupted") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().testTag("ai_gen_interrupted_notice")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Previous Request Interrupted", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(rec.failureReason ?: "An earlier request did not finish. No automatic retry was sent.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item(key = "gen_form") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("1. Choose Fictional Industry", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AI_INDUSTRY_OPTIONS) { industry ->
                                FilterChip(
                                    selected = selectedIndustry == industry,
                                    onClick = { selectedIndustry = industry },
                                    enabled = !isRequestRunning,
                                    label = { Text(industry) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        Text("2. Choose Difficulty", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AI_DIFFICULTY_OPTIONS.forEach { diff ->
                                FilterChip(
                                    selected = selectedDifficulty == diff,
                                    onClick = { selectedDifficulty = diff },
                                    enabled = !isRequestRunning,
                                    label = { Text(diff) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = fictionalTopic,
                            onValueChange = { fictionalTopic = it },
                            label = { Text("Optional fictional topic (no personal or real client data)") },
                            enabled = !isRequestRunning,
                            modifier = Modifier.fillMaxWidth().testTag("ai_gen_topic_input")
                        )

                        Button(
                            onClick = {
                                if (isRequestRunning) return@Button
                                isRequestRunning = true
                                statusMessage = null
                                validationErrors = emptyList()
                                scope.launch {
                                    when (val res = generator.generateOnce(userKey, selectedIndustry, selectedDifficulty, fictionalTopic)) {
                                        is OneShotGenerationResult.Success -> {
                                            savedScenarios = store.listUserScenarios(userKey)
                                            statusMessage = "Validated & saved offline: ${res.meta.title} (request ${res.requestId})."
                                            isRequestRunning = false
                                        }
                                        is OneShotGenerationResult.Failure -> {
                                            statusMessage = res.reason
                                            validationErrors = res.validationErrors
                                            isRequestRunning = false
                                        }
                                    }
                                }
                            },
                            enabled = !isRequestRunning && effectiveLiveEnabled,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ai_gen_submit_button")
                        ) {
                            if (isRequestRunning) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generating once...")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (effectiveLiveEnabled) "Create One-Shot Scenario (Internet)" else "Live AI Generation Disabled")
                            }
                        }
                    }
                }
            }

            statusMessage?.let { msg ->
                item(key = "gen_status") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (validationErrors.isNotEmpty() || msg.contains("failed", true) || msg.contains("disabled", true)) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                        } else {
                            BadgeEmerald.copy(alpha = 0.14f)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("ai_gen_status_banner")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(msg, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                            validationErrors.take(5).forEach { err ->
                                Text("• $err", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = onOpenOfflineTravelCase,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Text("Play Offline Harbour Trail Travel Instead")
                            }
                        }
                    }
                }
            }

            // Clearly labelled Offline Bundled Project fallback
            item(key = "gen_offline_fallback") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = BadgeEmerald, modifier = Modifier.size(18.dp))
                            Text("Offline Project (Always Available)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Harbour Trail Travel and Meadowbrook Clinic work completely offline with zero AI requests.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onOpenOfflineTravelCase,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ai_gen_open_offline_button")
                        ) {
                            Icon(Icons.Rounded.Route, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Offline Guided Project")
                        }
                    }
                }
            }

            // Saved AI-generated offline projects for this user
            if (savedScenarios.isNotEmpty()) {
                item(key = "gen_saved_header") {
                    Text(
                        text = "Your Saved Offline Scenarios (${savedScenarios.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(savedScenarios, key = { it.scenarioId }) { meta ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(meta.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${meta.companyName} · ${meta.industry} · ${meta.difficulty} · Offline Snapshot",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { onOpenGeneratedScenario(meta.scenarioId) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play Offline")
                            }
                        }
                    }
                }
            }
        }
    }
}
