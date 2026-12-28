package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GuidedTravelPhase5Engine
import com.example.data.model.TravelCasePackage
import com.example.data.model.TravelCaseUserProgress
import com.example.data.model.TravelSkillDebrief
import com.example.ui.theme.BadgeEmerald
import java.io.OutputStreamWriter

/**
 * Privacy-safe plain-text Portfolio Summary preview, clipboard copy, and Android SAF file save.
 * Zero broad storage permissions, zero auto-upload/sharing, and strictly excludes account details,
 * private notes, raw transcripts, and hidden case facts by default.
 */
@Composable
fun TravelPhase5PortfolioView(
    pkg: TravelCasePackage,
    progress: TravelCaseUserProgress,
    debrief: TravelSkillDebrief,
    onPortfolioSaved: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var includePrivateNotes by remember { mutableStateOf(false) }
    var includeRawTranscripts by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(true) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val summaryText = remember(
        pkg.id,
        progress,
        debrief,
        includePrivateNotes,
        includeRawTranscripts
    ) {
        GuidedTravelPhase5Engine.buildPortfolioSummary(
            pkg = pkg,
            progress = progress,
            debrief = debrief,
            includePrivateNotes = includePrivateNotes,
            includeRawTranscripts = includeRawTranscripts
        )
    }

    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri == null) {
            statusMessage = "Save cancelled — nothing was saved or shared."
            return@rememberLauncherForActivityResult
        }
        val saved = runCatching {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                OutputStreamWriter(stream, Charsets.UTF_8).use { writer ->
                    writer.write(summaryText)
                }
            } != null
        }.getOrDefault(false)

        if (saved) {
            onPortfolioSaved()
            statusMessage = "Saved plain-text summary to the location you chose."
        } else {
            statusMessage = "Could not write the file to the chosen location."
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("travel_portfolio_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Portfolio Summary",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = GuidedTravelPhase5Engine.PORTFOLIO_LABEL,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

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
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Built only from your recorded work. Account details, private notes, raw transcripts, and hidden case facts stay excluded unless you opt in below. Nothing is uploaded automatically.",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Checkbox(
                    checked = includePrivateNotes,
                    onCheckedChange = { includePrivateNotes = it },
                    modifier = Modifier.testTag("portfolio_toggle_private_notes")
                )
                Text(
                    text = "Include private notes & assumptions (off by default)",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Checkbox(
                    checked = includeRawTranscripts,
                    onCheckedChange = { includeRawTranscripts = it },
                    modifier = Modifier.testTag("portfolio_toggle_raw_transcripts")
                )
                Text(
                    text = "Include raw interview transcripts (off by default)",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedButton(
                onClick = { showPreview = !showPreview },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("portfolio_toggle_preview")
            ) {
                Text(if (showPreview) "Hide Preview" else "Preview Exact Summary Text")
            }

            if (showPreview) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("portfolio_preview_surface")
                ) {
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier
                            .padding(12.dp)
                            .horizontalScroll(rememberScrollState())
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("BA Quest Portfolio Summary", summaryText))
                        statusMessage = "Copied exact preview text to clipboard."
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("portfolio_copy_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy summary")
                }

                Button(
                    onClick = {
                        createDocLauncher.launch("ba_quest_${pkg.id}_portfolio_summary.txt")
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("portfolio_save_button")
                ) {
                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save as text")
                }
            }

            statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelSmall,
                    color = BadgeEmerald,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("portfolio_status_message")
                )
            }

            if (progress.portfolioLastSavedAtMillis > 0L) {
                Text(
                    text = "Local export recorded (no upload performed).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
