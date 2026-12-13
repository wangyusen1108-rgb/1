package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.ResponseInspectorSheet
import com.example.ui.screens.CollectionsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EnvironmentsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.ApiPulseTheme
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ApiPulseTheme {
                ApiPulseApp()
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiPulseApp(
    viewModel: MainViewModel = viewModel()
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val secureSettings by viewModel.secureSettings.collectAsStateWithLifecycle()
    val environments by viewModel.environments.collectAsStateWithLifecycle()
    val activeEnv by viewModel.activeEnvironment.collectAsStateWithLifecycle()
    val endpoints by viewModel.endpoints.collectAsStateWithLifecycle()
    val pinnedEndpoints by viewModel.pinnedEndpoints.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val studioState by viewModel.studioState.collectAsStateWithLifecycle()
    val runningEndpointIds by viewModel.runningEndpointIds.collectAsStateWithLifecycle()
    val isTestingEnv by viewModel.isTestingEnv.collectAsStateWithLifecycle()
    val inspectedResponse by viewModel.inspectedResponse.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Handle back navigation when on secondary tabs
    BackHandler(enabled = currentTab != AppTab.DASHBOARD) {
        viewModel.selectTab(AppTab.DASHBOARD)
    }

    val destinations = remember {
        listOf(
            NavDestination(
                tab = AppTab.DASHBOARD,
                labelRes = R.string.nav_dashboard,
                selectedIcon = Icons.Filled.Dashboard,
                unselectedIcon = Icons.Outlined.Dashboard,
                testTag = "nav_dashboard"
            ),
            NavDestination(
                tab = AppTab.STUDIO,
                labelRes = R.string.nav_studio,
                selectedIcon = Icons.Filled.Terminal,
                unselectedIcon = Icons.Outlined.Terminal,
                testTag = "nav_studio"
            ),
            NavDestination(
                tab = AppTab.COLLECTIONS,
                labelRes = R.string.nav_collections,
                selectedIcon = Icons.Filled.Bookmarks,
                unselectedIcon = Icons.Outlined.Bookmarks,
                testTag = "nav_collections"
            ),
            NavDestination(
                tab = AppTab.ENVIRONMENTS,
                labelRes = R.string.nav_environments,
                selectedIcon = Icons.Filled.Dns,
                unselectedIcon = Icons.Outlined.Dns,
                testTag = "nav_environments"
            ),
            NavDestination(
                tab = AppTab.SETTINGS,
                labelRes = R.string.nav_settings,
                selectedIcon = Icons.Filled.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "nav_settings"
            )
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    actions = {
                        if (currentTab != AppTab.SETTINGS) {
                            IconButton(
                                onClick = { viewModel.selectTab(AppTab.SETTINGS) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("topbar_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.nav_settings)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar {
                        destinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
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
                if (useNavRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        destinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()

                    when (currentTab) {
                        AppTab.DASHBOARD -> DashboardScreen(
                            activeEnv = activeEnv,
                            pinnedEndpoints = pinnedEndpoints,
                            totalEndpointsCount = endpoints.size,
                            recentHistory = recentHistory,
                            runningEndpointIds = runningEndpointIds,
                            isTestingEnv = isTestingEnv,
                            onTestEnv = viewModel::testEnvironment,
                            onQuickFillDemoUrl = viewModel::quickConfigureDemoUrl,
                            onOpenEnvironments = {
                                if (activeEnv?.baseUrl.isNullOrBlank()) {
                                    viewModel.selectTab(AppTab.SETTINGS)
                                } else {
                                    viewModel.selectTab(AppTab.ENVIRONMENTS)
                                }
                            },
                            onOpenNewStudio = { viewModel.startNewStudioRequest() },
                            onRunPinned = { viewModel.runPinnedEndpoint(it, openInspectorOnComplete = false) },
                            onInspectPinned = { viewModel.runPinnedEndpoint(it, openInspectorOnComplete = true) },
                            onEditInStudio = viewModel::loadEndpointIntoStudio,
                            modifier = contentModifier
                        )

                        AppTab.STUDIO -> StudioScreen(
                            state = studioState,
                            activeEnv = activeEnv,
                            resolvedPreviewUrl = viewModel.resolvePreviewUrl(
                                baseUrl = activeEnv?.baseUrl.orEmpty(),
                                pathOrUrl = studioState.pathOrUrl,
                                params = studioState.queryParams
                            ),
                            onMethodChange = viewModel::updateStudioMethod,
                            onPathChange = viewModel::updateStudioPath,
                            onQueryParamsChange = viewModel::updateStudioQueryParams,
                            onHeadersChange = viewModel::updateStudioHeaders,
                            onBodyChange = viewModel::updateStudioBody,
                            onFormatBody = viewModel::formatStudioBodyJson,
                            onAuthOverrideChange = viewModel::updateStudioAuthOverride,
                            onSendRequest = viewModel::sendStudioRequest,
                            onSaveEndpoint = viewModel::saveStudioAsEndpoint,
                            onResetNew = viewModel::startNewStudioRequest,
                            modifier = contentModifier
                        )

                        AppTab.COLLECTIONS -> CollectionsScreen(
                            endpoints = endpoints,
                            history = recentHistory,
                            runningEndpointIds = runningEndpointIds,
                            onLoadInStudio = viewModel::loadEndpointIntoStudio,
                            onRunEndpoint = { viewModel.runPinnedEndpoint(it, openInspectorOnComplete = true) },
                            onTogglePin = viewModel::toggleEndpointPin,
                            onDeleteEndpoint = viewModel::deleteEndpoint,
                            onInspectHistory = viewModel::inspectHistoryItem,
                            onReplayHistory = viewModel::loadHistoryIntoStudio,
                            onDeleteHistory = viewModel::deleteHistoryItem,
                            onClearHistory = viewModel::clearHistory,
                            modifier = contentModifier
                        )

                        AppTab.ENVIRONMENTS -> EnvironmentsScreen(
                            environments = environments,
                            isTestingEnv = isTestingEnv,
                            onActivateEnv = viewModel::activateEnvironment,
                            onTestEnv = viewModel::testEnvironment,
                            onSaveEnv = viewModel::saveEnvironment,
                            onDeleteEnv = viewModel::deleteEnvironment,
                            onQuickFillDemoUrl = viewModel::quickConfigureDemoUrl,
                            modifier = contentModifier
                        )

                        AppTab.SETTINGS -> SettingsScreen(
                            settings = secureSettings,
                            isTestingConnection = isTestingEnv,
                            onSaveSettings = viewModel::saveSecureSettings,
                            onTestSettingsConnection = viewModel::testSettingsConnection,
                            onClearApiKey = viewModel::clearSavedApiKey,
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }

    inspectedResponse?.let { (title, result) ->
        ResponseInspectorSheet(
            title = title,
            result = result,
            onDismiss = viewModel::dismissInspectedResponse
        )
    }
}
