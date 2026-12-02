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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BAProject
import com.example.data.model.StakeholderPersona
import com.example.ui.components.NoActiveProjectPlaceholder
import com.example.ui.components.horizontalScreenPadding
import com.example.ui.components.widthClassFor
import com.example.viewmodel.BAQuestUiState

private enum class LogFilterMode {
    ALL,
    DECISIONS
}

@Composable
fun MeetingLogScreen(
    uiState: BAQuestUiState,
    onToggleDecisionPin: (projectId: String, personaKey: String, messageId: String) -> Unit,
    onSaveDecisionNote: (projectId: String, personaKey: String, messageId: String, note: String) -> Unit,
    onContinueInChat: (projectId: String, persona: StakeholderPersona) -> Unit,
    onNavigateToProjects: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.projects.isEmpty()) {
        NoActiveProjectPlaceholder(
            featureTitle = stringResource(R.string.meeting_log_title),
            featureHint = "Generate a project and interview stakeholders to automatically record searchable transcripts and pin key decisions.",
            onNavigateToProjects = onNavigateToProjects,
            modifier = modifier
        )
        return
    }

    var selectedLogProjectId by rememberSaveable(uiState.activeProject?.id) {
        mutableStateOf(uiState.activeProject?.id ?: uiState.projects.first().id)
    }
    val selectedProject = uiState.projects.firstOrNull { it.id == selectedLogProjectId }
        ?: uiState.activeProject
        ?: uiState.projects.first()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterMode by rememberSaveable { mutableStateOf(LogFilterMode.ALL) }
    var selectedPersonaFilter by rememberSaveable { mutableStateOf<StakeholderPersona?>(null) }
    var newestFirst by rememberSaveable { mutableStateOf(true) }
    var editingEntry by remember { mutableStateOf<MeetingLogEntry?>(null) }

    val allEntries = remember(selectedProject.id, selectedProject.chatsByPersona, selectedProject.roundtableMessages, newestFirst) {
        buildMeetingLogEntries(selectedProject, newestFirst = newestFirst)
    }
    val pinnedCount = remember(allEntries) { allEntries.count { it.isDecisionPinned } }
    val interviewedPersonas = remember(allEntries) { allEntries.map { it.persona }.toSet() }
    val pendingPersonas = remember(interviewedPersonas) {
        StakeholderPersona.entries.filterNot { it in interviewedPersonas }
    }

    val filteredEntries = remember(allEntries, searchQuery, filterMode, selectedPersonaFilter) {
        allEntries.filter { entry ->
            val matchesFilter = when (filterMode) {
                LogFilterMode.ALL -> true
                LogFilterMode.DECISIONS -> entry.isDecisionPinned
            }
            val matchesPersona = selectedPersonaFilter == null || entry.persona == selectedPersonaFilter
            matchesFilter && matchesPersona && entry.matchesQuery(searchQuery)
        }
    }

    val groupedByDay = remember(filteredEntries) {
        filteredEntries.groupBy { formatMeetingDayHeader(it.timestampMillis) }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val widthClass = widthClassFor(maxWidth)
        val isTwoPane = widthClass.isTabletOrExpanded

        if (isTwoPane) {
            Row(modifier = Modifier.fillMaxSize()) {
                MeetingLogSidebarPane(
                    projects = uiState.projects,
                    selectedProject = selectedProject,
                    totalInteractions = allEntries.size,
                    pinnedDecisions = pinnedCount,
                    interviewedCount = interviewedPersonas.size,
                    filterMode = filterMode,
                    selectedPersonaFilter = selectedPersonaFilter,
                    allEntries = allEntries,
                    onSelectProject = { selectedLogProjectId = it },
                    onSelectFilterMode = { filterMode = it },
                    onSelectPersonaFilter = { selectedPersonaFilter = it },
                    modifier = Modifier
                        .width(320.dp)
                        .fillMaxHeight()
                )
                VerticalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                MeetingLogTimelinePane(
                    project = selectedProject,
                    groupedEntries = groupedByDay,
                    totalEntriesCount = allEntries.size,
                    pendingPersonas = pendingPersonas,
                    searchQuery = searchQuery,
                    newestFirst = newestFirst,
                    hasActiveFilters = searchQuery.isNotBlank() || filterMode == LogFilterMode.DECISIONS || selectedPersonaFilter != null,
                    onSearchChange = { searchQuery = it },
                    onToggleSort = { newestFirst = !newestFirst },
                    onClearFilters = {
                        searchQuery = ""
                        filterMode = LogFilterMode.ALL
                        selectedPersonaFilter = null
                    },
                    onTogglePin = { entry ->
                        onToggleDecisionPin(entry.projectId, entry.persona.name, entry.targetMessageId)
                    },
                    onEditNote = { entry -> editingEntry = entry },
                    onContinueInChat = { persona -> onContinueInChat(selectedProject.id, persona) },
                    contentPaddingHorizontal = 24.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        } else {
            val hPadding = horizontalScreenPadding(widthClass)
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(horizontal = hPadding, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "log_summary_header") {
                        MeetingLogHeaderCard(
                            project = selectedProject,
                            totalInteractions = allEntries.size,
                            pinnedDecisions = pinnedCount,
                            interviewedCount = interviewedPersonas.size,
                            newestFirst = newestFirst,
                            onToggleSort = { newestFirst = !newestFirst }
                        )
                    }

                    if (uiState.projects.size > 1) {
                        item(key = "log_project_selector") {
                            ProjectLogSelectorStrip(
                                projects = uiState.projects,
                                selectedProjectId = selectedProject.id,
                                onSelectProject = { selectedLogProjectId = it }
                            )
                        }
                    }

                    item(key = "log_spotlight_search") {
                        SpotlightSearchBar(
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it }
                        )
                    }

                    item(key = "log_filter_pills") {
                        MeetingLogFilterStrip(
                            filterMode = filterMode,
                            selectedPersonaFilter = selectedPersonaFilter,
                            allCount = allEntries.size,
                            decisionsCount = pinnedCount,
                            entries = allEntries,
                            onSelectFilterMode = { filterMode = it },
                            onSelectPersonaFilter = { selectedPersonaFilter = it }
                        )
                    }

                    if (allEntries.isEmpty()) {
                        item(key = "log_empty_no_chats") {
                            EmptyMeetingLogCard(
                                projectTitle = selectedProject.title,
                                onStartInterview = {
                                    onContinueInChat(selectedProject.id, StakeholderPersona.BUSINESS_STAKEHOLDER)
                                }
                            )
                        }
                    } else if (filteredEntries.isEmpty()) {
                        item(key = "log_empty_filtered") {
                            NoMatchingLogCard(
                                onClearFilters = {
                                    searchQuery = ""
                                    filterMode = LogFilterMode.ALL
                                    selectedPersonaFilter = null
                                }
                            )
                        }
                    } else {
                        groupedByDay.forEach { (dayLabel, dayEntries) ->
                            item(key = "day_header_$dayLabel") {
                                DaySectionDivider(dayLabel = dayLabel, count = dayEntries.size)
                            }
                            items(dayEntries, key = { it.id }) { entry ->
                                MeetingLogEntryCard(
                                    entry = entry,
                                    onTogglePin = {
                                        onToggleDecisionPin(entry.projectId, entry.persona.name, entry.targetMessageId)
                                    },
                                    onEditNote = { editingEntry = entry },
                                    onContinueInChat = { onContinueInChat(selectedProject.id, entry.persona) }
                                )
                            }
                        }
                    }

                    // Stakeholder Discovery Pipeline (un-interviewed stakeholders)
                    if (pendingPersonas.isNotEmpty()) {
                        item(key = "pipeline_header") {
                            StakeholderPipelineSectionHeader(pendingCount = pendingPersonas.size)
                        }
                        items(pendingPersonas, key = { "pending_${it.name}" }) { persona ->
                            PendingStakeholderPipelineCard(
                                persona = persona,
                                onPrepareQuestions = { onContinueInChat(selectedProject.id, persona) }
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }
            }
        }
    }

    val entryForDialog = editingEntry
    if (entryForDialog != null) {
        DecisionNoteDialog(
            entry = entryForDialog,
            onDismiss = { editingEntry = null },
            onSave = { note ->
                onSaveDecisionNote(
                    entryForDialog.projectId,
                    entryForDialog.persona.name,
                    entryForDialog.targetMessageId,
                    note
                )
                editingEntry = null
            }
        )
    }
}

@Composable
private fun MeetingLogHeaderCard(
    project: BAProject,
    totalInteractions: Int,
    pinnedDecisions: Int,
    interviewedCount: Int,
    newestFirst: Boolean,
    onToggleSort: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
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
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiary)
                            )
                            Text(
                                text = "ACTIVE REQUIREMENT DISCOVERY",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${project.companyName} · ${project.domain}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleSort)
                        .testTag("meeting_log_sort_toggle")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = if (newestFirst) "Sorted newest first" else "Sorted oldest first",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CupertinoLogStatTile(
                    value = "$totalInteractions",
                    label = if (totalInteractions == 1) "Interaction" else "Interactions",
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                CupertinoLogStatTile(
                    value = "$pinnedDecisions",
                    label = "Key Decisions",
                    valueColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                CupertinoLogStatTile(
                    value = "$interviewedCount/4",
                    label = "Stakeholders",
                    valueColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CupertinoLogStatTile(
    value: String,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = valueColor,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SpotlightSearchBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = stringResource(R.string.meeting_log_search_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meeting_log_search_input")
                )
            }
            if (searchQuery.isNotEmpty()) {
                IconButton(
                    onClick = { onSearchChange("") },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MeetingLogFilterStrip(
    filterMode: LogFilterMode,
    selectedPersonaFilter: StakeholderPersona?,
    allCount: Int,
    decisionsCount: Int,
    entries: List<MeetingLogEntry>,
    onSelectFilterMode: (LogFilterMode) -> Unit,
    onSelectPersonaFilter: (StakeholderPersona?) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "filter_all") {
            HighContrastFilterPill(
                label = "All ($allCount)",
                selected = filterMode == LogFilterMode.ALL && selectedPersonaFilter == null,
                onClick = {
                    onSelectFilterMode(LogFilterMode.ALL)
                    onSelectPersonaFilter(null)
                },
                modifier = Modifier.testTag("log_filter_all")
            )
        }
        item(key = "filter_decisions") {
            HighContrastFilterPill(
                label = "Decisions ($decisionsCount)",
                selected = filterMode == LogFilterMode.DECISIONS,
                showBookmark = true,
                onClick = {
                    onSelectFilterMode(
                        if (filterMode == LogFilterMode.DECISIONS) LogFilterMode.ALL else LogFilterMode.DECISIONS
                    )
                },
                modifier = Modifier.testTag("log_filter_decisions")
            )
        }
        items(StakeholderPersona.entries, key = { it.name }) { persona ->
            val count = entries.count { it.persona == persona }
            HighContrastFilterPill(
                label = "${persona.displayName} ($count)",
                selected = selectedPersonaFilter == persona,
                onClick = {
                    onSelectPersonaFilter(if (selectedPersonaFilter == persona) null else persona)
                },
                modifier = Modifier.testTag("log_filter_${persona.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun HighContrastFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showBookmark: Boolean = false
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (showBookmark) {
                Icon(
                    imageVector = Icons.Rounded.Bookmark,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ProjectLogSelectorStrip(
    projects: List<BAProject>,
    selectedProjectId: String,
    onSelectProject: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "PROJECT ARCHIVE",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(projects, key = { it.id }) { project ->
                val selected = project.id == selectedProjectId
                val totalMsgs = project.chatsByPersona.values.sumOf { it.size } + project.roundtableMessages.size
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = if (selected) null else BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelectProject(project.id) }
                        .testTag("log_project_chip_${project.id}")
                ) {
                    Text(
                        text = "${project.title} ($totalMsgs)",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .widthIn(max = 200.dp)
                            .padding(horizontal = 13.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StakeholderPipelineSectionHeader(pendingCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, start = 2.dp, end = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Stakeholder Discovery Pipeline",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = "$pendingCount Pending",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun MeetingLogSidebarPane(
    projects: List<BAProject>,
    selectedProject: BAProject,
    totalInteractions: Int,
    pinnedDecisions: Int,
    interviewedCount: Int,
    filterMode: LogFilterMode,
    selectedPersonaFilter: StakeholderPersona?,
    allEntries: List<MeetingLogEntry>,
    onSelectProject: (String) -> Unit,
    onSelectFilterMode: (LogFilterMode) -> Unit,
    onSelectPersonaFilter: (StakeholderPersona?) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(R.string.meeting_log_overline),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.meeting_log_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CupertinoLogStatTile(
                    value = "$totalInteractions",
                    label = "Logs",
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                CupertinoLogStatTile(
                    value = "$pinnedDecisions",
                    label = "Decisions",
                    valueColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                CupertinoLogStatTile(
                    value = "$interviewedCount/4",
                    label = "Roles",
                    valueColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item { HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant) }

        item {
            Text(
                text = "PROJECTS (${projects.size})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(projects, key = { it.id }) { project ->
            val isSelected = project.id == selectedProject.id
            val projectMsgCount = project.chatsByPersona.values.sumOf { it.size } + project.roundtableMessages.size
            val projectDecisions = project.chatsByPersona.values.flatten().count { it.isDecisionPinned } +
                project.roundtableMessages.count { it.isDecisionPinned }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectProject(project.id) }
                    .testTag("log_sidebar_project_${project.id}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${project.domain} · $projectMsgCount msgs · $projectDecisions pinned",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item { HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant) }

        item {
            Text(
                text = "FILTER BY VIEW",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SidebarFilterRow(
                    label = "All Interactions",
                    count = allEntries.size,
                    selected = filterMode == LogFilterMode.ALL && selectedPersonaFilter == null,
                    onClick = {
                        onSelectFilterMode(LogFilterMode.ALL)
                        onSelectPersonaFilter(null)
                    }
                )
                SidebarFilterRow(
                    label = "Pinned Decisions",
                    count = pinnedDecisions,
                    selected = filterMode == LogFilterMode.DECISIONS,
                    onClick = {
                        onSelectFilterMode(
                            if (filterMode == LogFilterMode.DECISIONS) LogFilterMode.ALL else LogFilterMode.DECISIONS
                        )
                    }
                )
                StakeholderPersona.entries.forEach { persona ->
                    val count = allEntries.count { it.persona == persona }
                    SidebarFilterRow(
                        label = "${persona.personName} (${persona.shortName})",
                        count = count,
                        selected = selectedPersonaFilter == persona,
                        onClick = {
                            onSelectPersonaFilter(if (selectedPersonaFilter == persona) null else persona)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SidebarFilterRow(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MeetingLogTimelinePane(
    project: BAProject,
    groupedEntries: Map<String, List<MeetingLogEntry>>,
    totalEntriesCount: Int,
    pendingPersonas: List<StakeholderPersona>,
    searchQuery: String,
    newestFirst: Boolean,
    hasActiveFilters: Boolean,
    onSearchChange: (String) -> Unit,
    onToggleSort: () -> Unit,
    onClearFilters: () -> Unit,
    onTogglePin: (MeetingLogEntry) -> Unit,
    onEditNote: (MeetingLogEntry) -> Unit,
    onContinueInChat: (StakeholderPersona) -> Unit,
    contentPaddingHorizontal: Dp,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = contentPaddingHorizontal, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "tablet_log_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = project.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${project.companyName} · ${project.domain}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleSort)
                            .testTag("meeting_log_sort_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Toggle sort order",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (newestFirst) "Newest" else "Oldest",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                SpotlightSearchBar(
                    searchQuery = searchQuery,
                    onSearchChange = onSearchChange
                )
            }
        }

        if (totalEntriesCount == 0) {
            item(key = "tablet_empty_no_chats") {
                EmptyMeetingLogCard(
                    projectTitle = project.title,
                    onStartInterview = { onContinueInChat(StakeholderPersona.BUSINESS_STAKEHOLDER) }
                )
            }
        } else if (groupedEntries.isEmpty() && hasActiveFilters) {
            item(key = "tablet_empty_filtered") {
                NoMatchingLogCard(onClearFilters = onClearFilters)
            }
        } else {
            groupedEntries.forEach { (dayLabel, dayEntries) ->
                item(key = "tablet_day_$dayLabel") {
                    DaySectionDivider(dayLabel = dayLabel, count = dayEntries.size)
                }
                items(dayEntries, key = { it.id }) { entry ->
                    MeetingLogEntryCard(
                        entry = entry,
                        onTogglePin = { onTogglePin(entry) },
                        onEditNote = { onEditNote(entry) },
                        onContinueInChat = { onContinueInChat(entry.persona) }
                    )
                }
            }
        }

        if (pendingPersonas.isNotEmpty()) {
            item(key = "tablet_pipeline_header") {
                StakeholderPipelineSectionHeader(pendingCount = pendingPersonas.size)
            }
            items(pendingPersonas, key = { "tablet_pending_${it.name}" }) { persona ->
                PendingStakeholderPipelineCard(
                    persona = persona,
                    onPrepareQuestions = { onContinueInChat(persona) }
                )
            }
        }
    }
}

@Composable
private fun DaySectionDivider(dayLabel: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, start = 4.dp, end = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = dayLabel.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "$count ${if (count == 1) "entry" else "entries"}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EmptyMeetingLogCard(
    projectTitle: String,
    onStartInterview: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.EventNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = "No Meetings Logged Yet",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Every interview with stakeholders for $projectTitle is automatically saved here so you can search transcripts and pin key project decisions.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onStartInterview,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("log_start_interview_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Forum,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Start Stakeholder Interview")
            }
        }
    }
}

@Composable
private fun NoMatchingLogCard(onClearFilters: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "No matching interactions",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Try adjusting your search keywords, stakeholder filter, or pinned decisions filter.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            TextButton(onClick = onClearFilters) {
                Text("Clear Filters")
            }
        }
    }
}
