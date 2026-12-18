package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.LocalAuthManager
import com.example.auth.LocalUserSession
import com.example.data.local.AnnivDatabase
import com.example.data.local.BirthdayRepository
import com.example.data.model.EventStatus
import com.example.notifications.BirthdayNotificationHelper
import com.example.notifications.BirthdayReminderWorker
import com.example.notifications.ReminderCache
import com.example.ui.components.BrandBirthdayLogoMark
import com.example.ui.screens.AccountOnboardingScreen
import com.example.ui.screens.AgentsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CampaignDetailScreen
import com.example.ui.screens.ContributionsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.RemindersSettingsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AnnivEquipeTheme
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ThemePreferences
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch

private enum class AppTab(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    DASHBOARD(R.string.nav_dashboard, Icons.Filled.Home, Icons.Outlined.Home),
    CONTRIBUTIONS(R.string.nav_contributions, Icons.Filled.Savings, Icons.Outlined.Savings),
    AGENTS(R.string.nav_agents, Icons.Filled.Group, Icons.Outlined.Group),
    REMINDERS(R.string.nav_reminders, Icons.Filled.NotificationsActive, Icons.Outlined.Notifications),
    SETTINGS(R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        BirthdayNotificationHelper.ensureChannels(this)
        setContent {
            val context = LocalContext.current
            val themePreferences = remember(context) { ThemePreferences(context) }
            val themeMode by themePreferences.themeMode.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            AnnivEquipeTheme(darkTheme = darkTheme) {
                AppContent(
                    themeMode = themeMode,
                    onSelectTheme = { themePreferences.setThemeMode(it) }
                )
            }
        }
    }
}

@Composable
fun AppContent(
    themeMode: AppThemeMode,
    onSelectTheme: (AppThemeMode) -> Unit,
) {
    val context = LocalContext.current
    val db = remember(context) { AnnivDatabase.getInstance(context) }
    val authManager = remember(context, db) { LocalAuthManager(context, db.annivDao()) }
    val session by authManager.session.collectAsStateWithLifecycle()

    val activeSession = session
    if (activeSession == null) {
        AuthScreen(
            authManager = authManager,
            onAuthSuccess = {}
        )
    } else {
        key(activeSession.userId) {
            AuthenticatedWorkspace(
                db = db,
                authManager = authManager,
                session = activeSession,
                themeMode = themeMode,
                onSelectTheme = onSelectTheme,
                onSignOut = {
                    ReminderCache.clearAll(context)
                    authManager.signOut()
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthenticatedWorkspace(
    db: AnnivDatabase,
    authManager: LocalAuthManager,
    session: LocalUserSession,
    themeMode: AppThemeMode,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: MainViewModel = viewModel(
        key = session.userId,
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    repository = BirthdayRepository(db.annivDao(), session.userId),
                    currentUserId = session.userId
                )
            }
        }
    )

    val overviewState by viewModel.overviewState.collectAsStateWithLifecycle()
    val selectedEventId by viewModel.selectedEventId.collectAsStateWithLifecycle()
    val selectedContributionsState by viewModel.selectedContributionsState.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(AppTab.DASHBOARD) }
    var openAddAgentInitially by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        BirthdayReminderWorker.scheduleDaily(context)
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(overviewState) {
        val data = (overviewState as? UiState.Success)?.data ?: return@LaunchedEffect
        ReminderCache.saveSnapshot(context, data.settings, data.agents)
    }

    val selectedEvent = (overviewState as? UiState.Success)?.data?.events?.firstOrNull {
        it.id == selectedEventId
    }

    if (currentTab != AppTab.DASHBOARD && selectedEvent == null) {
        BackHandler { currentTab = AppTab.DASHBOARD }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when (val ui = overviewState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Chargement de votre espace équipe...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Impossible de charger les données",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = ui.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Button(onClick = onSignOut) {
                            Text("Se reconnecter")
                        }
                    }
                }
            }

            is UiState.Success -> {
                val overview = ui.data
                if (overview.needsOnboarding) {
                    AccountOnboardingScreen(
                        session = session,
                        onCompleteSetup = { initialSettings ->
                            viewModel.saveSettings(initialSettings)
                        },
                        onSwitchAccount = onSignOut
                    )
                } else if (selectedEvent != null) {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets.safeDrawing
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding)) {
                            CampaignDetailScreen(
                                event = selectedEvent,
                                contributionsState = selectedContributionsState,
                                allAgents = overview.agents,
                                settings = overview.settings,
                                onBack = { viewModel.selectEvent(null) },
                                onToggleContribution = { contrib, paid, method, note, all ->
                                    viewModel.toggleContribution(selectedEvent, contrib, paid, method, note, all)
                                },
                                onMarkAllPaid = { all ->
                                    viewModel.markAllPaid(selectedEvent, all)
                                },
                                onSyncAgents = {
                                    val agent = overview.agents.firstOrNull { it.id == selectedEvent.agentId }
                                    if (agent != null) {
                                        viewModel.openOrSyncCampaign(agent, overview.agents, overview.settings)
                                    }
                                },
                                onUpdateEventDetails = { gift, party, amount, all ->
                                    viewModel.updateEventDetails(selectedEvent, gift, party, amount, all)
                                },
                                onCloseCampaign = {
                                    viewModel.updateEventStatus(selectedEvent.id, EventStatus.CELEBRATED)
                                }
                            )
                        }
                    }
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 600.dp
                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            contentWindowInsets = WindowInsets.safeDrawing,
                            topBar = {
                                TopAppBar(
                                    title = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            BrandBirthdayLogoMark(size = 30.dp)
                                            Text(
                                                text = stringResource(currentTab.titleRes),
                                                style = MaterialTheme.typography.titleLarge
                                            )
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.background
                                    )
                                )
                            },
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar {
                                        AppTab.entries.forEach { tab ->
                                            val selected = currentTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { currentTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = stringResource(tab.titleRes)
                                                    )
                                                },
                                                label = { Text(stringResource(tab.titleRes)) }
                                            )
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
                                if (useRail) {
                                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                                        Spacer(modifier = Modifier.weight(0.1f))
                                        AppTab.entries.forEach { tab ->
                                            val selected = currentTab == tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { currentTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = stringResource(tab.titleRes)
                                                    )
                                                },
                                                label = { Text(stringResource(tab.titleRes)) }
                                            )
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }

                                Box(modifier = Modifier.weight(1f)) {
                                    when (currentTab) {
                                        AppTab.DASHBOARD -> DashboardScreen(
                                            overview = overview,
                                            onOpenCampaign = { event -> viewModel.selectEvent(event.id) },
                                            onStartCampaignForAgent = { agent ->
                                                viewModel.openOrSyncCampaign(
                                                    agent = agent,
                                                    allAgents = overview.agents,
                                                    settings = overview.settings,
                                                    openDetailOnSuccess = true
                                                )
                                            },
                                            onGoToAgents = { currentTab = AppTab.AGENTS },
                                            onGoToContributions = { currentTab = AppTab.CONTRIBUTIONS },
                                            onGoToReminders = { currentTab = AppTab.REMINDERS },
                                            onGoToSettings = { currentTab = AppTab.SETTINGS },
                                            onAddFirstAgent = {
                                                openAddAgentInitially = true
                                                currentTab = AppTab.AGENTS
                                            }
                                        )

                                        AppTab.CONTRIBUTIONS -> ContributionsScreen(
                                            events = overview.events,
                                            agents = overview.agents,
                                            settings = overview.settings,
                                            onSelectEvent = { event -> viewModel.selectEvent(event.id) },
                                            onOpenCampaignForAgent = { agent ->
                                                viewModel.openOrSyncCampaign(
                                                    agent = agent,
                                                    allAgents = overview.agents,
                                                    settings = overview.settings,
                                                    openDetailOnSuccess = true
                                                )
                                            }
                                        )

                                        AppTab.AGENTS -> AgentsScreen(
                                            agents = overview.agents,
                                            showAddDialogInitially = openAddAgentInitially,
                                            onConsumeInitialDialog = { openAddAgentInitially = false },
                                            onSaveAgent = { agent, isEdit -> viewModel.addOrUpdateAgent(agent, isEdit) },
                                            onDeleteAgent = { agent -> viewModel.deleteAgent(agent) },
                                            onOpenCampaignForAgent = { agent ->
                                                viewModel.openOrSyncCampaign(
                                                    agent = agent,
                                                    allAgents = overview.agents,
                                                    settings = overview.settings,
                                                    openDetailOnSuccess = true
                                                )
                                            }
                                        )

                                        AppTab.REMINDERS -> RemindersSettingsScreen(
                                            settings = overview.settings,
                                            agents = overview.agents,
                                            onSaveSettings = { newSettings ->
                                                viewModel.saveSettings(newSettings)
                                            },
                                            onTestNotificationFeedback = { feedback ->
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    snackbarHostState.showSnackbar(feedback)
                                                }
                                            }
                                        )

                                        AppTab.SETTINGS -> SettingsScreen(
                                            session = session,
                                            overview = overview,
                                            themeMode = themeMode,
                                            onSelectTheme = onSelectTheme,
                                            onChangePassword = { currentPwd, newPwd ->
                                                authManager.changePassword(session.userId, currentPwd, newPwd)
                                            },
                                            onDeleteAccount = { pwd ->
                                                val res = authManager.deleteAccount(session.userId, pwd)
                                                if (res.isSuccess) {
                                                    ReminderCache.clearAll(context)
                                                }
                                                res
                                            },
                                            onSetAllAgentsActive = { active ->
                                                viewModel.setAllAgentsActive(active)
                                            },
                                            onCloseAllCampaigns = {
                                                viewModel.closeAllActiveCampaigns()
                                            },
                                            onClearCampaigns = {
                                                viewModel.clearCampaignsAndContributions()
                                            },
                                            onClearAllWorkspaceData = {
                                                viewModel.clearAllWorkspaceData {
                                                    ReminderCache.saveSnapshot(
                                                        context,
                                                        overview.settings,
                                                        emptyList()
                                                    )
                                                }
                                            },
                                            onShowFeedback = { msg ->
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    snackbarHostState.showSnackbar(msg)
                                                }
                                            },
                                            onSignOut = onSignOut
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
}
