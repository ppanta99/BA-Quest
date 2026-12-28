package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ViewKanban
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.ViewKanban
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.model.ChatRoomMode
import com.example.data.model.ConfusionActionTarget
import com.example.data.model.ConfusionTipOption
import com.example.data.model.CurrentMission
import com.example.data.model.CurrentMissionResolver
import com.example.data.model.FirstTimeDiscoveryPolicy
import com.example.data.model.JobReadyRoadmapEngine
import com.example.data.model.MissionDestination
import com.example.data.model.StakeholderPersona
import com.example.data.model.WorkplaceInboxPreviewItem
import com.example.ui.auth.signOutFromGoogle
import com.example.ui.components.BAConfusionHelperDialog
import com.example.ui.components.BAQuestNavigationDrawerContent
import com.example.ui.components.MilestoneCelebrationDialog
import com.example.ui.components.RequirementsAnalysisWorkbenchDialog
import com.example.ui.components.WorkplaceAlertsSheet
import com.example.ui.components.widthClassFor
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BALifecycleStudioScreen
import com.example.ui.screens.BadgesAchievementsScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.FirstTimeDiscoveryChoiceScreen
import com.example.ui.screens.GuidedDiscoveryScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.JobReadyRoadmapScreen
import com.example.ui.screens.KanbanScreen
import com.example.ui.screens.MeetingLogScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WorkspaceScreen
import com.example.viewmodel.BAQuestUiState
import com.example.viewmodel.BAQuestViewModel
import kotlinx.coroutines.launch

internal object BAQuestRoutes {
    const val HOME = "home"
    const val WORKSPACE = "workspace"
    const val CHAT = "chat"
    const val KANBAN = "kanban"
    const val ASSISTANT = "assistant"
    const val PROFILE = "profile"
    const val PROJECT_HISTORY = "project_history"
    const val LIFECYCLE = "ba_lifecycle"
    const val MEETING_LOG = "meeting_log"
    const val QUIZ = "quiz"
    const val BADGES = "badges"
    const val SETTINGS = "settings"
    const val ROADMAP = "job_ready_roadmap"
    const val GUIDED_DISCOVERY = "guided_discovery"
    const val GUIDED_TRAVEL_CASE = "guided_travel_case"
    const val AI_SCENARIO_GENERATOR = "ai_scenario_generator"
    const val REUSABLE_SCENARIO = "reusable_scenario"

    val primaryTabRoutes: List<String> = BAQuestTab.entries.map { it.route }
    val secondaryRoutes: Set<String> = setOf(
        ASSISTANT,
        PROFILE,
        PROJECT_HISTORY,
        LIFECYCLE,
        MEETING_LOG,
        QUIZ,
        BADGES,
        SETTINGS,
        ROADMAP,
        GUIDED_DISCOVERY,
        GUIDED_TRAVEL_CASE,
        AI_SCENARIO_GENERATOR,
        REUSABLE_SCENARIO
    )
    val allRegisteredRoutes: Set<String> = primaryTabRoutes.toSet() + secondaryRoutes
}

/**
 * Simplified 4-destination primary Bottom Navigation / Navigation Rail (Phase 2, Task 2.4):
 * Home, Workspace, Chat, Kanban.
 * AI Quiz and Profile live in the navigation drawer; Meeting Log is preserved through Workspace.
 */
internal enum class BAQuestTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(BAQuestRoutes.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    WORKSPACE(BAQuestRoutes.WORKSPACE, R.string.nav_workspace, Icons.Rounded.Workspaces, Icons.Outlined.Workspaces),
    CHAT(BAQuestRoutes.CHAT, R.string.nav_chat, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    KANBAN(BAQuestRoutes.KANBAN, R.string.nav_kanban, Icons.Rounded.ViewKanban, Icons.Outlined.ViewKanban)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BAQuestApp(
    uiState: BAQuestUiState,
    isDarkTheme: Boolean,
    viewModel: BAQuestViewModel,
    onExitGuestMode: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: BAQuestTab.HOME.route

    val primaryRoutes = remember { BAQuestRoutes.primaryTabRoutes.toSet() }
    val isPrimaryRoute = currentRoute in primaryRoutes
    val isAssistantRoute = currentRoute == BAQuestRoutes.ASSISTANT

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showOnboardingReplay by remember { mutableStateOf(false) }
    var pendingNavigateToGuidedDiscovery by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val appVersionLabel = remember(context) {
        runCatching {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            "v${pInfo.versionName ?: "1.0"}"
        }.getOrDefault("v1.0")
    }

    val workplaceAlerts = remember(uiState.activeProject, uiState.quizAttempts) {
        CurrentMissionResolver.buildInboxPreview(uiState.activeProject, uiState.quizAttempts)
    }
    val hasUnreadAlerts = workplaceAlerts.any { it.isUnread }

    val roadmapSnapshot = remember(
        uiState.projects,
        uiState.quizAttempts,
        uiState.totalXp,
        uiState.unlockedMilestoneLevels,
        uiState.activeProjectId
    ) {
        JobReadyRoadmapEngine.evaluate(
            projects = uiState.projects,
            quizAttempts = uiState.quizAttempts,
            totalXp = uiState.totalXp,
            unlockedMilestoneLevels = uiState.unlockedMilestoneLevels,
            activeProjectId = uiState.activeProjectId
        )
    }

    // Ensure device Back button closes the navigation drawer smoothly (Section 6.2)
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    LaunchedEffect(uiState.toastMessage) {
        val message = uiState.toastMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.dismissToast()
        }
    }

    fun closeDrawerAnd(action: () -> Unit) {
        scope.launch {
            if (drawerState.isOpen) drawerState.close()
            action()
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateToSecondary(route: String) {
        if (currentRoute != route) {
            navController.navigate(route) {
                launchSingleTop = true
            }
        }
    }

    fun performSignOut() {
        if (uiState.isGuestMode) {
            viewModel.prepareForSignOut()
            onExitGuestMode()
        } else {
            signOutFromGoogle(
                credentialManager = credentialManager,
                scope = scope,
                onBeforeFirebaseSignOut = viewModel::prepareForSignOut
            )
        }
    }

    fun navigateForMissionDestination(
        destination: MissionDestination,
        targetPersona: StakeholderPersona? = null,
        prefillQuestion: String? = null
    ) {
        when (destination) {
            MissionDestination.STAKEHOLDER_CHAT -> {
                viewModel.prepareStakeholderQuestion(
                    persona = targetPersona ?: StakeholderPersona.BUSINESS_STAKEHOLDER,
                    question = prefillQuestion,
                    useRoundtable = false
                )
                navigateToTab(BAQuestTab.CHAT.route)
            }
            MissionDestination.ANALYSIS_WORKBENCH -> {
                navigateToTab(BAQuestTab.WORKSPACE.route)
                viewModel.openAnalysisWorkbench(initialTab = 0)
            }
            MissionDestination.LIFECYCLE_STUDIO -> {
                navigateToSecondary(BAQuestRoutes.LIFECYCLE)
            }
            MissionDestination.MEETING_LOG -> {
                navigateToSecondary(BAQuestRoutes.MEETING_LOG)
            }
            MissionDestination.KANBAN_BOARD -> {
                navigateToTab(BAQuestTab.KANBAN.route)
            }
            MissionDestination.QUIZ -> {
                navigateToSecondary(BAQuestRoutes.QUIZ)
            }
            MissionDestination.START_NEW_PROJECT -> {
                navigateToTab(BAQuestTab.HOME.route)
                viewModel.generateNewProject()
            }
        }
    }

    fun executeMission(mission: CurrentMission) {
        navigateForMissionDestination(
            destination = mission.destination,
            targetPersona = mission.targetPersona,
            prefillQuestion = mission.prefillQuestion
        )
    }

    fun executeInboxItem(item: WorkplaceInboxPreviewItem) {
        navigateForMissionDestination(
            destination = item.destination,
            targetPersona = item.targetPersona
        )
    }

    fun executeActionTarget(target: ConfusionActionTarget, prefillQuestion: String?) {
        viewModel.closeConfusionHelper()
        when (target) {
            ConfusionActionTarget.OPEN_ANALYSIS_WORKBENCH -> {
                navigateToTab(BAQuestTab.WORKSPACE.route)
                viewModel.openAnalysisWorkbench(initialTab = 0)
            }
            ConfusionActionTarget.ASK_BUSINESS_STAKEHOLDER -> {
                viewModel.prepareStakeholderQuestion(
                    persona = StakeholderPersona.BUSINESS_STAKEHOLDER,
                    question = prefillQuestion,
                    useRoundtable = false
                )
                navigateToTab(BAQuestTab.CHAT.route)
            }
            ConfusionActionTarget.ASK_PRODUCT_OWNER -> {
                viewModel.prepareStakeholderQuestion(
                    persona = StakeholderPersona.PRODUCT_OWNER,
                    question = prefillQuestion,
                    useRoundtable = false
                )
                navigateToTab(BAQuestTab.CHAT.route)
            }
            ConfusionActionTarget.ASK_DEVELOPER -> {
                viewModel.prepareStakeholderQuestion(
                    persona = StakeholderPersona.SOFTWARE_DEVELOPER,
                    question = prefillQuestion,
                    useRoundtable = false
                )
                navigateToTab(BAQuestTab.CHAT.route)
            }
            ConfusionActionTarget.ASK_QA_TESTER -> {
                viewModel.prepareStakeholderQuestion(
                    persona = StakeholderPersona.QA_TESTER,
                    question = prefillQuestion,
                    useRoundtable = false
                )
                navigateToTab(BAQuestTab.CHAT.route)
            }
            ConfusionActionTarget.OPEN_ROUNDTABLE -> {
                viewModel.prepareStakeholderQuestion(
                    persona = StakeholderPersona.BUSINESS_STAKEHOLDER,
                    question = prefillQuestion,
                    useRoundtable = true
                )
                navigateToTab(BAQuestTab.CHAT.route)
            }
            ConfusionActionTarget.OPEN_KANBAN -> {
                navigateToTab(BAQuestTab.KANBAN.route)
            }
            ConfusionActionTarget.OPEN_MEETING_LOG -> {
                navigateToSecondary(BAQuestRoutes.MEETING_LOG)
            }
            ConfusionActionTarget.OPEN_QUIZ -> {
                navigateToSecondary(BAQuestRoutes.QUIZ)
            }
            ConfusionActionTarget.CREATE_NEW_PROJECT -> {
                navigateToTab(BAQuestTab.HOME.route)
                viewModel.generateNewProject()
            }
        }
    }

    fun executeConfusionTip(option: ConfusionTipOption) {
        executeActionTarget(option.actionTarget, option.exampleQuestion)
    }

    val topBarTitle = when (currentRoute) {
        BAQuestTab.HOME.route -> stringResource(R.string.home_header_title)
        BAQuestTab.WORKSPACE.route -> stringResource(R.string.workspace_screen_title)
        BAQuestTab.CHAT.route -> stringResource(R.string.nav_chat)
        BAQuestTab.KANBAN.route -> stringResource(R.string.nav_kanban)
        BAQuestRoutes.ASSISTANT -> stringResource(R.string.assistant_title)
        BAQuestRoutes.PROFILE -> stringResource(R.string.profile_title)
        BAQuestRoutes.PROJECT_HISTORY -> stringResource(R.string.drawer_item_project_history)
        BAQuestRoutes.LIFECYCLE -> stringResource(R.string.lifecycle_studio_title)
        BAQuestRoutes.MEETING_LOG -> stringResource(R.string.meeting_log_title)
        BAQuestRoutes.QUIZ -> stringResource(R.string.quiz_screen_title)
        BAQuestRoutes.BADGES -> stringResource(R.string.badges_screen_title)
        BAQuestRoutes.SETTINGS -> stringResource(R.string.settings_screen_title)
        BAQuestRoutes.ROADMAP -> stringResource(R.string.roadmap_screen_title)
        BAQuestRoutes.GUIDED_DISCOVERY -> stringResource(R.string.guided_discovery_title)
        BAQuestRoutes.GUIDED_TRAVEL_CASE -> stringResource(R.string.guided_travel_case_title)
        BAQuestRoutes.AI_SCENARIO_GENERATOR -> stringResource(R.string.ai_scenario_generator_title)
        BAQuestRoutes.REUSABLE_SCENARIO -> stringResource(R.string.reusable_scenario_title)
        else -> stringResource(R.string.home_header_title)
    }

    val showFirstTimeChoice = FirstTimeDiscoveryPolicy.shouldOfferFirstTimeChoice(
        isInitialDataLoaded = uiState.isInitialDataLoaded && uiState.firstMissionChoiceSeenLoaded,
        choiceAlreadyHandled = uiState.firstMissionChoiceSeen,
        projects = uiState.projects,
        totalXp = uiState.totalXp,
        quizAttempts = uiState.quizAttempts,
        unlockedMilestoneLevels = uiState.unlockedMilestoneLevels
    )

    if (showFirstTimeChoice) {
        FirstTimeDiscoveryChoiceScreen(
            isStartingMission = uiState.isGeneratingProject,
            errorMessage = uiState.errorMessage,
            onDismissError = viewModel::dismissError,
            onTryMission = {
                viewModel.startGuidedDiscoveryMission {
                    pendingNavigateToGuidedDiscovery = true
                }
            },
            onSkipToProjects = viewModel::dismissFirstTimeMissionChoice
        )
        return
    }

    LaunchedEffect(pendingNavigateToGuidedDiscovery) {
        if (pendingNavigateToGuidedDiscovery) {
            pendingNavigateToGuidedDiscovery = false
            navigateToSecondary(BAQuestRoutes.GUIDED_DISCOVERY)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isPrimaryRoute || drawerState.isOpen,
        drawerContent = {
            BAQuestNavigationDrawerContent(
                uiState = uiState,
                roadmapSnapshot = roadmapSnapshot,
                currentRoute = currentRoute,
                isDarkTheme = isDarkTheme,
                appVersionLabel = appVersionLabel,
                onNavigateMeetingLog = { closeDrawerAnd { navigateToSecondary(BAQuestRoutes.MEETING_LOG) } },
                onNavigateProjectHistory = { closeDrawerAnd { navigateToSecondary(BAQuestRoutes.PROJECT_HISTORY) } },
                onNavigateLifecycle = { closeDrawerAnd { navigateToSecondary(BAQuestRoutes.LIFECYCLE) } },
                onNavigateQuiz = { closeDrawerAnd { navigateToSecondary(BAQuestRoutes.QUIZ) } },
                onNavigateAssistant = { closeDrawerAnd { navigateToSecondary(BAQuestRoutes.ASSISTANT) } },
                onNavigateRoadmap = { closeDrawerAnd { navigateToSecondary(BAQuestRoutes.ROADMAP) } },
                onNavigateProfile = { closeDrawerAnd { navigateToSecondary(BAQuestRoutes.PROFILE) } },
                onNavigateBadges = { closeDrawerAnd { navigateToSecondary(BAQuestRoutes.BADGES) } },
                onNavigateSettings = { closeDrawerAnd { navigateToSecondary(BAQuestRoutes.SETTINGS) } },
                onToggleTheme = { viewModel.setThemeDark(!isDarkTheme) },
                onSignOut = { closeDrawerAnd { performSignOut() } }
            )
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthClass = widthClassFor(maxWidth)
            val useNavRail = widthClass.isAtLeastMedium

            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                containerColor = MaterialTheme.colorScheme.surface,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    Column {
                        // Minimal, Compact Global Header (Section 6.1 — Fixes BUG-016)
                        TopAppBar(
                            navigationIcon = {
                                if (isPrimaryRoute) {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.testTag("open_drawer_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Menu,
                                            contentDescription = stringResource(R.string.action_open_drawer)
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = {
                                            if (!navController.popBackStack()) {
                                                navigateToTab(BAQuestTab.HOME.route)
                                            }
                                        },
                                        modifier = Modifier.testTag("top_bar_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = stringResource(R.string.action_navigate_back)
                                        )
                                    }
                                }
                            },
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = topBarTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    // Compact Level Indicator pill only on primary screens (no large XP bar in header)
                                    if (isPrimaryRoute) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                        ) {
                                            Text(
                                                text = "Lvl ${uiState.currentRank.level}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            },
                            actions = {
                                if (isAssistantRoute && uiState.activeAssistantMessages.isNotEmpty()) {
                                    IconButton(
                                        onClick = viewModel::clearAssistantHistory,
                                        modifier = Modifier.testTag("clear_assistant_chat_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteSweep,
                                            contentDescription = stringResource(R.string.action_clear_chat)
                                        )
                                    }
                                }
                                if (isPrimaryRoute) {
                                    IconButton(
                                        onClick = { showNotificationsSheet = true },
                                        modifier = Modifier.testTag("open_notifications_button")
                                    ) {
                                        Box {
                                            Icon(
                                                imageVector = if (hasUnreadAlerts) {
                                                    Icons.Rounded.Notifications
                                                } else {
                                                    Icons.Rounded.NotificationsNone
                                                },
                                                contentDescription = stringResource(R.string.action_open_notifications),
                                                tint = if (hasUnreadAlerts) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                            if (hasUnreadAlerts) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.error)
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                },
                bottomBar = {
                    // Simplified 4-Tab Bottom Navigation — Hidden on focused secondary routes (Section 7)
                    if (!useNavRail && isPrimaryRoute) {
                        Column {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                tonalElevation = 0.dp
                            ) {
                                BAQuestTab.entries.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes),
                                                modifier = Modifier.size(22.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        ),
                                        modifier = Modifier.testTag("nav_tab_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail && isPrimaryRoute) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(modifier = Modifier.size(12.dp))
                            BAQuestTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier.testTag("nav_rail_${tab.route}")
                                )
                            }
                        }
                        VerticalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }

                    NavHost(
                        navController = navController,
                        startDestination = BAQuestTab.HOME.route,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(BAQuestTab.HOME.route) {
                            val travelState by viewModel.travelCaseController.state.collectAsState()
                            HomeDashboardScreen(
                                uiState = uiState,
                                roadmapSnapshot = roadmapSnapshot,
                                onSelectDomain = viewModel::selectDomainHint,
                                onGenerateProject = viewModel::generateNewProject,
                                onSelectProject = viewModel::selectProject,
                                onDismissError = viewModel::dismissError,
                                onOpenWorkspace = { navigateToTab(BAQuestTab.WORKSPACE.route) },
                                onExecuteMission = { mission -> executeMission(mission) },
                                onOpenRoadmap = { navigateToSecondary(BAQuestRoutes.ROADMAP) },
                                onOpenGuidedDiscovery = {
                                    viewModel.openGuidedDiscoveryBrief()
                                    navigateToSecondary(BAQuestRoutes.GUIDED_DISCOVERY)
                                },
                                travelCaseTitle = travelState.travelCase?.title,
                                travelCaseNextTaskLabel = travelState.nextTask?.let { "${it.stageLabel}: ${it.title}" },
                                travelCaseWhyChanged = travelState.nextTask?.whyChanged,
                                onOpenGuidedTravelCase = { navigateToSecondary(BAQuestRoutes.GUIDED_TRAVEL_CASE) },
                                onOpenAiScenarioGenerator = { navigateToSecondary(BAQuestRoutes.AI_SCENARIO_GENERATOR) }
                            )
                        }
                        composable(BAQuestTab.WORKSPACE.route) {
                            WorkspaceScreen(
                                uiState = uiState,
                                onSelectProject = viewModel::selectProject,
                                onDeleteProject = viewModel::deleteProject,
                                onGenerateProject = viewModel::generateNewProject,
                                onDismissError = viewModel::dismissError,
                                onOpenLifecycleStudio = { navigateToSecondary(BAQuestRoutes.LIFECYCLE) },
                                onOpenAnalysisWorkbench = viewModel::openAnalysisWorkbench,
                                onOpenChat = {
                                    viewModel.selectChatRoomMode(ChatRoomMode.ONE_ON_ONE)
                                    navigateToTab(BAQuestTab.CHAT.route)
                                },
                                onOpenRoundtable = {
                                    viewModel.openRoundtableForProject()
                                    navigateToTab(BAQuestTab.CHAT.route)
                                },
                                onOpenMeetingLog = { navigateToSecondary(BAQuestRoutes.MEETING_LOG) },
                                onOpenKanban = { navigateToTab(BAQuestTab.KANBAN.route) },
                                onNavigateHome = { navigateToTab(BAQuestTab.HOME.route) }
                            )
                        }
                        composable(BAQuestTab.CHAT.route) {
                            ChatScreen(
                                uiState = uiState,
                                onSelectPersona = viewModel::selectPersona,
                                onSelectChatRoomMode = viewModel::selectChatRoomMode,
                                onToggleRoundtableParticipant = viewModel::toggleRoundtableParticipant,
                                onToggleMentorMode = viewModel::toggleMentorMode,
                                onToggleAutoSpeak = viewModel::toggleAutoSpeak,
                                onUpdatePersonaPitch = viewModel::updatePersonaVoicePitch,
                                onApplyMaxContrastPitches = viewModel::applyDistinctPitchPreset,
                                onResetVoicePitches = viewModel::resetAllVoicePitches,
                                onSendMessage = viewModel::sendChatMessage,
                                onSendRoundtableMessage = viewModel::sendRoundtableMessage,
                                onToggleDecisionPin = viewModel::toggleDecisionPin,
                                onOpenMeetingLog = { navigateToSecondary(BAQuestRoutes.MEETING_LOG) },
                                onDismissError = viewModel::dismissError,
                                onNavigateToProjects = { navigateToTab(BAQuestTab.HOME.route) },
                                onConsumeChatDraft = viewModel::consumeChatDraft,
                                isGuidedDiscoveryActive = uiState.isGuidedDiscoveryActive,
                                onWriteDiscoveryNotes = {
                                    viewModel.openGuidedDiscoveryNotes()
                                    navigateToSecondary(BAQuestRoutes.GUIDED_DISCOVERY)
                                }
                            )
                        }
                        composable(BAQuestTab.KANBAN.route) {
                            val travelState by viewModel.travelCaseController.state.collectAsState()
                            val hasTravelBoard = travelState.progress.scopeApproved && travelState.progress.sprintStarted
                            var showTravelBoard by remember(hasTravelBoard, uiState.activeProject == null) {
                                mutableStateOf(hasTravelBoard && uiState.activeProject == null)
                            }
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (hasTravelBoard) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        androidx.compose.material3.FilterChip(
                                            selected = !showTravelBoard,
                                            onClick = { showTravelBoard = false },
                                            label = { Text("Standard Project") },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                        androidx.compose.material3.FilterChip(
                                            selected = showTravelBoard,
                                            onClick = { showTravelBoard = true },
                                            label = { Text("Travel Case (Offline)") },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                if (hasTravelBoard && showTravelBoard) {
                                    com.example.ui.components.TravelKanbanBoardView(
                                        controller = viewModel.travelCaseController,
                                        onOpenTravelCase = { navigateToSecondary(BAQuestRoutes.GUIDED_TRAVEL_CASE) },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    KanbanScreen(
                                        uiState = uiState,
                                        onAddStory = viewModel::addUserStory,
                                        onAddAcceptanceCriterion = viewModel::addAcceptanceCriterion,
                                        onMoveStory = viewModel::moveStoryToColumn,
                                        onDeleteStory = viewModel::deleteUserStory,
                                        onOpenStakeholderChat = { persona ->
                                            viewModel.selectPersona(persona)
                                            navigateToTab(BAQuestTab.CHAT.route)
                                        },
                                        onOpenMeetingLog = { navigateToSecondary(BAQuestRoutes.MEETING_LOG) },
                                        onNavigateToProjects = { navigateToTab(BAQuestTab.HOME.route) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        composable(BAQuestRoutes.MEETING_LOG) {
                            MeetingLogScreen(
                                uiState = uiState,
                                onToggleDecisionPin = viewModel::toggleDecisionPin,
                                onSaveDecisionNote = viewModel::saveDecisionNote,
                                onContinueInChat = { projectId, persona ->
                                    viewModel.openStakeholderChat(projectId, persona)
                                    navController.popBackStack()
                                    navigateToTab(BAQuestTab.CHAT.route)
                                },
                                onNavigateToProjects = {
                                    navController.popBackStack()
                                    navigateToTab(BAQuestTab.HOME.route)
                                }
                            )
                        }
                        composable(BAQuestRoutes.QUIZ) {
                            QuizScreen(
                                uiState = uiState,
                                onGenerateQuiz = viewModel::generateQuizForActiveProject,
                                onSelectOption = viewModel::selectQuizOption,
                                onAdvanceQuiz = viewModel::advanceQuiz,
                                onExitQuiz = viewModel::exitQuiz,
                                onDismissError = viewModel::dismissError,
                                onNavigateToProjects = {
                                    navController.popBackStack()
                                    navigateToTab(BAQuestTab.HOME.route)
                                }
                            )
                        }
                        composable(BAQuestRoutes.ASSISTANT) {
                            AssistantScreen(
                                uiState = uiState,
                                onSelectMode = viewModel::selectAssistantMode,
                                onSendMessage = viewModel::sendAssistantMessage,
                                onOpenTipsGuide = viewModel::openConfusionHelper,
                                onDismissError = viewModel::dismissError
                            )
                        }
                        composable(BAQuestRoutes.PROFILE) {
                            ProfileScreen(
                                uiState = uiState,
                                onOpenProject = { projectId ->
                                    viewModel.selectProject(projectId)
                                    navController.popBackStack()
                                    navigateToTab(BAQuestTab.HOME.route)
                                },
                                onDeleteProject = viewModel::deleteProject,
                                onReplayBadge = viewModel::replayMilestoneBadge,
                                onSignOut = { performSignOut() },
                                onCopySummaryToast = {
                                    viewModel.showToast("Executive project summary copied to clipboard")
                                },
                                focusProjectHistory = false
                            )
                        }
                        composable(BAQuestRoutes.PROJECT_HISTORY) {
                            ProfileScreen(
                                uiState = uiState,
                                onOpenProject = { projectId ->
                                    viewModel.selectProject(projectId)
                                    navController.popBackStack()
                                    navigateToTab(BAQuestTab.HOME.route)
                                },
                                onDeleteProject = viewModel::deleteProject,
                                onReplayBadge = viewModel::replayMilestoneBadge,
                                onSignOut = { performSignOut() },
                                onCopySummaryToast = {
                                    viewModel.showToast("Executive project summary copied to clipboard")
                                },
                                focusProjectHistory = true
                            )
                        }
                        composable(BAQuestRoutes.BADGES) {
                            BadgesAchievementsScreen(
                                uiState = uiState,
                                onReplayBadge = viewModel::replayMilestoneBadge
                            )
                        }
                        composable(BAQuestRoutes.SETTINGS) {
                            SettingsScreen(
                                uiState = uiState,
                                isDarkTheme = isDarkTheme,
                                appVersionLabel = appVersionLabel,
                                onSetThemeDark = viewModel::setThemeDark,
                                onToggleAutoSpeak = viewModel::toggleAutoSpeak,
                                onReplayOnboarding = { showOnboardingReplay = true },
                                onSignOut = { performSignOut() }
                            )
                        }
                        composable(BAQuestRoutes.LIFECYCLE) {
                            val travelState by viewModel.travelCaseController.state.collectAsState()
                            BALifecycleStudioScreen(
                                uiState = uiState,
                                onGenerateProject = viewModel::generateNewProject,
                                onSubmitDecision = viewModel::submitLifecycleDecision,
                                onSaveUserNote = viewModel::saveLifecycleUserNote,
                                onSaveLabEntry = viewModel::saveLifecycleLabEntry,
                                onCompleteStep = viewModel::completeLifecycleStep,
                                onExecuteRedirect = { redirect ->
                                    executeActionTarget(redirect.target, redirect.prefillQuestion)
                                },
                                onNavigateToProjects = {
                                    navController.popBackStack()
                                    navigateToTab(BAQuestTab.HOME.route)
                                },
                                onExecuteMission = { mission -> executeMission(mission) },
                                onDismissCompletionFeedback = viewModel::dismissLifecycleCompletionFeedback,
                                travelCaseTitle = travelState.travelCase?.title,
                                travelCaseNextTaskLabel = travelState.nextTask?.let { "${it.stageLabel}: ${it.title}" },
                                travelCaseWhyChanged = travelState.nextTask?.whyChanged,
                                onOpenGuidedTravelCase = { navigateToSecondary(BAQuestRoutes.GUIDED_TRAVEL_CASE) }
                            )
                        }
                        composable(BAQuestRoutes.ROADMAP) {
                            JobReadyRoadmapScreen(
                                roadmap = roadmapSnapshot,
                                isGuestMode = uiState.isGuestMode,
                                isCloudSynced = uiState.isCloudSynced,
                                errorMessage = uiState.errorMessage,
                                onDismissError = viewModel::dismissError,
                                onNavigateHome = {
                                    navController.popBackStack()
                                    navigateToTab(BAQuestTab.HOME.route)
                                },
                                onExecuteDestination = { destination, persona ->
                                    navigateForMissionDestination(
                                        destination = destination,
                                        targetPersona = persona
                                    )
                                }
                            )
                        }
                        composable(BAQuestRoutes.GUIDED_DISCOVERY) {
                            GuidedDiscoveryScreen(
                                project = uiState.activeProject,
                                quizAttempts = uiState.quizAttempts,
                                stage = uiState.guidedDiscoveryStage,
                                feedbackState = uiState.guidedDiscoveryFeedbackState,
                                onStartInterview = { brief ->
                                    viewModel.prepareStakeholderQuestion(
                                        persona = brief.targetPersona,
                                        question = null,
                                        useRoundtable = false
                                    )
                                    navigateToTab(BAQuestTab.CHAT.route)
                                },
                                onOpenNotesStage = viewModel::openGuidedDiscoveryNotes,
                                onOpenBriefStage = viewModel::openGuidedDiscoveryBrief,
                                onSaveProblemStatement = viewModel::saveDiscoveryProblemStatement,
                                onRequestMentorFeedback = viewModel::requestDiscoveryMentorFeedback,
                                onDismissFeedbackError = viewModel::clearDiscoveryFeedbackState,
                                onContinueToNextTask = { mission ->
                                    viewModel.exitGuidedDiscovery()
                                    navigateForMissionDestination(
                                        destination = mission.destination,
                                        targetPersona = mission.targetPersona,
                                        prefillQuestion = mission.prefillQuestion
                                    )
                                },
                                onExitToHome = {
                                    viewModel.exitGuidedDiscovery()
                                    navController.popBackStack(BAQuestTab.HOME.route, inclusive = false)
                                    navigateToTab(BAQuestTab.HOME.route)
                                }
                            )
                        }
                        composable(BAQuestRoutes.GUIDED_TRAVEL_CASE) {
                            com.example.ui.screens.GuidedTravelCaseScreen(
                                controller = viewModel.travelCaseController,
                                onExitHome = {
                                    navController.popBackStack(BAQuestTab.HOME.route, inclusive = false)
                                    navigateToTab(BAQuestTab.HOME.route)
                                },
                                onOpenSharedKanban = {
                                    navController.popBackStack(BAQuestTab.HOME.route, inclusive = false)
                                    navigateToTab(BAQuestTab.KANBAN.route)
                                }
                            )
                        }
                        composable(BAQuestRoutes.AI_SCENARIO_GENERATOR) {
                            val appCtx = androidx.compose.ui.platform.LocalContext.current.applicationContext
                            var debugOverrideOn by remember {
                                mutableStateOf(com.example.data.remote.OneShotDebugGate.isTemporarilyEnabled(appCtx))
                            }
                            com.example.ui.screens.ScenarioGenerationScreen(
                                userKey = viewModel.scenarioOwnerUserKey,
                                store = viewModel.scenarioGenerationStore,
                                generator = viewModel.oneShotScenarioGenerator,
                                isLiveEnabled = viewModel.oneShotScenarioProvider.isLiveProviderEnabled,
                                isDebugOverrideSupported = com.example.data.remote.OneShotDebugGate.isOverrideSupported(),
                                debugOverrideEnabled = debugOverrideOn,
                                onSetDebugOverride = { enabled ->
                                    com.example.data.remote.OneShotDebugGate.setTemporarilyEnabled(appCtx, enabled)
                                    debugOverrideOn = com.example.data.remote.OneShotDebugGate.isTemporarilyEnabled(appCtx)
                                },
                                onOpenGeneratedScenario = { scenarioId ->
                                    if (viewModel.reusableScenarioController.openScenario(viewModel.scenarioOwnerUserKey, scenarioId)) {
                                        navigateToSecondary(BAQuestRoutes.REUSABLE_SCENARIO)
                                    }
                                },
                                onOpenOfflineTravelCase = { navigateToSecondary(BAQuestRoutes.GUIDED_TRAVEL_CASE) }
                            )
                        }
                        composable(BAQuestRoutes.REUSABLE_SCENARIO) {
                            com.example.ui.screens.ReusableScenarioScreen(
                                controller = viewModel.reusableScenarioController,
                                onExit = {
                                    navController.popBackStack(BAQuestTab.HOME.route, inclusive = false)
                                    navigateToTab(BAQuestTab.HOME.route)
                                }
                            )
                        }
                    }
                }
            }

            // Workplace Updates & Alerts Bottom Sheet (Top-right Notification icon)
            if (showNotificationsSheet) {
                WorkplaceAlertsSheet(
                    items = workplaceAlerts,
                    onDismiss = { showNotificationsSheet = false },
                    onSelectItem = { item -> executeInboxItem(item) },
                    onOpenConfusionTips = { viewModel.openConfusionHelper() }
                )
            }

            // Requirements Confirmation & BA Analysis Workbench Dialog
            val activeProject = uiState.activeProject
            if (uiState.showAnalysisWorkbench && activeProject != null) {
                RequirementsAnalysisWorkbenchDialog(
                    project = activeProject,
                    initialTab = uiState.analysisWorkbenchInitialTab,
                    onDismiss = viewModel::closeAnalysisWorkbench,
                    onSetRequirementStatus = viewModel::setRequirementReviewStatus,
                    onConfirmAllPending = viewModel::confirmAllPendingRequirements,
                    onSetStoryMoSCoW = viewModel::setStoryMoSCoW,
                    onSaveAnalysisNotes = viewModel::saveAnalysisNotes,
                    onConfirmBaseline = viewModel::confirmRequirementsBaseline,
                    onAskStakeholder = { persona, question ->
                        viewModel.prepareStakeholderQuestion(
                            persona = persona,
                            question = question,
                            useRoundtable = false
                        )
                        navigateToTab(BAQuestTab.CHAT.route)
                    },
                    onExecuteConfusionTip = { option -> executeConfusionTip(option) }
                )
            }

            // Always-Available BA Confusion Helper & Tips Dialog (via Drawer & Alerts Sheet)
            if (uiState.showConfusionHelper) {
                BAConfusionHelperDialog(
                    project = activeProject,
                    onDismiss = viewModel::closeConfusionHelper,
                    onExecuteTip = { option -> executeConfusionTip(option) }
                )
            }

            // Global User Profile Milestone Badge (every 10 levels) & Level 100 Celebration Overlay
            uiState.activeCelebration?.let { celebrationBadge ->
                MilestoneCelebrationDialog(
                    badge = celebrationBadge,
                    onDismiss = viewModel::dismissCurrentCelebration
                )
            }
        }
    }

    if (showOnboardingReplay) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxSize()
        ) {
            AuthScreen(
                onAuthSuccess = {},
                isReplayMode = true,
                onCloseReplay = { showOnboardingReplay = false }
            )
        }
    }
}
