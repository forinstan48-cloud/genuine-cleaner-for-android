package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppTab
import com.example.model.ShizukuState
import com.example.ui.components.StatusPill
import com.example.ui.screens.AppGuardScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DebloatScreen
import com.example.ui.screens.TuneUpScreen
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CoreTuneTheme
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.CoreTuneViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            CoreTuneTheme {
                CoreTuneApp()
            }
        }
    }
}

private data class NavItemSpec(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_ITEMS = listOf(
    NavItemSpec(
        tab = AppTab.DASHBOARD,
        label = "Dashboard",
        selectedIcon = Icons.Rounded.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard"
    ),
    NavItemSpec(
        tab = AppTab.TUNE_UP,
        label = "Tune-Up",
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_tune_up"
    ),
    NavItemSpec(
        tab = AppTab.APP_GUARD,
        label = "App Guard",
        selectedIcon = Icons.Rounded.Security,
        unselectedIcon = Icons.Outlined.Security,
        testTag = "nav_app_guard"
    ),
    NavItemSpec(
        tab = AppTab.DEBLOAT,
        label = "Debloat",
        selectedIcon = Icons.Rounded.CleaningServices,
        unselectedIcon = Icons.Outlined.CleaningServices,
        testTag = "nav_debloat"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoreTuneApp(
    viewModel: CoreTuneViewModel = viewModel()
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val shizukuState by viewModel.shizukuState.collectAsStateWithLifecycle()
    val deviceInfo by viewModel.deviceInfo.collectAsStateWithLifecycle()
    val summary by viewModel.optimizationSummary.collectAsStateWithLifecycle()
    val lastFiveCommands by viewModel.lastFiveCommands.collectAsStateWithLifecycle()
    val tuneUpState by viewModel.tuneUpState.collectAsStateWithLifecycle()
    val artLiveProgress by viewModel.artLiveProgressLine.collectAsStateWithLifecycle()
    val terminalLines by viewModel.terminalLines.collectAsStateWithLifecycle()

    val appGuardApps by viewModel.filteredAppGuardApps.collectAsStateWithLifecycle()
    val appGuardSearch by viewModel.appGuardSearch.collectAsStateWithLifecycle()
    val appGuardFilter by viewModel.appGuardFilter.collectAsStateWithLifecycle()
    val isLoadingApps by viewModel.isLoadingApps.collectAsStateWithLifecycle()

    val debloatApps by viewModel.filteredDebloatApps.collectAsStateWithLifecycle()
    val debloatSearch by viewModel.debloatSearch.collectAsStateWithLifecycle()
    val debloatFilter by viewModel.debloatFilter.collectAsStateWithLifecycle()
    val isLoadingSystemApps by viewModel.isLoadingSystemApps.collectAsStateWithLifecycle()

    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (shizukuState) {
                                            is ShizukuState.Connected -> EmeraldOk
                                            ShizukuState.PermissionRequired -> AmberWarn
                                            else -> CoralDanger
                                        }
                                    )
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = when (selectedTab) {
                                    AppTab.DASHBOARD -> "CoreTune"
                                    AppTab.TUNE_UP -> "System Tune-Up"
                                    AppTab.APP_GUARD -> "App Guard"
                                    AppTab.DEBLOAT -> "OEM Debloater"
                                },
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary
                            )
                        }
                    },
                    actions = {
                        val (pillLabel, pillBg, pillFg) = when (val s = shizukuState) {
                            is ShizukuState.Connected -> Triple(
                                if (s.isRoot) "ROOT" else "ADB",
                                EmeraldContainer,
                                EmeraldOk
                            )
                            ShizukuState.PermissionRequired -> Triple("AUTH", AmberContainer, AmberWarn)
                            ShizukuState.Disconnected -> Triple("OFFLINE", CoralContainer, CoralDanger)
                            ShizukuState.NotInstalled -> Triple("NO SHIZUKU", CoralContainer, CoralDanger)
                        }
                        StatusPill(
                            label = pillLabel,
                            containerColor = pillBg,
                            contentColor = pillFg,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = SlateSurface,
                        titleContentColor = TextPrimary
                    )
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = SlateSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = selectedTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = CyanContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextMuted
                                )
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
                if (useNavigationRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = SlateSurface
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = selectedTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = CyanContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (selectedTab) {
                        AppTab.DASHBOARD -> DashboardScreen(
                            deviceInfo = deviceInfo,
                            shizukuState = shizukuState,
                            summary = summary,
                            lastFiveCommands = lastFiveCommands,
                            onRequestPermission = viewModel::requestShizukuPermission,
                            onOpenShizuku = viewModel::openShizukuApp,
                            onRefreshConnection = viewModel::refreshShizukuConnection,
                            onNavigateTab = viewModel::selectTab
                        )

                        AppTab.TUNE_UP -> TuneUpScreen(
                            shizukuState = shizukuState,
                            tuneUpState = tuneUpState,
                            artLiveProgressLine = artLiveProgress,
                            terminalLines = terminalLines,
                            onRunArtCompile = viewModel::runArtAppCompiler,
                            onRunFstrim = viewModel::runFlashTrim,
                            onToggleFreezer = viewModel::toggleFreezer,
                            onProbeSystemState = viewModel::probeSystemTuneUpState,
                            onSetAnimationScale = viewModel::setAnimationScale,
                            onClearTerminal = viewModel::clearTerminal,
                            onBackToDashboard = { viewModel.selectTab(AppTab.DASHBOARD) }
                        )

                        AppTab.APP_GUARD -> AppGuardScreen(
                            shizukuState = shizukuState,
                            apps = appGuardApps,
                            searchQuery = appGuardSearch,
                            selectedFilter = appGuardFilter,
                            isLoading = isLoadingApps,
                            onSearchChange = viewModel::updateAppGuardSearch,
                            onFilterChange = viewModel::updateAppGuardFilter,
                            onRefreshOps = viewModel::refreshAppOpsBatch,
                            onToggleRunInBackground = viewModel::toggleRunAnyInBackground,
                            onToggleWakeLock = viewModel::toggleWakeLock,
                            onForceStop = viewModel::forceStopApp,
                            onInspectApp = viewModel::inspectSingleAppOps,
                            onBackToDashboard = { viewModel.selectTab(AppTab.DASHBOARD) }
                        )

                        AppTab.DEBLOAT -> DebloatScreen(
                            shizukuState = shizukuState,
                            systemApps = debloatApps,
                            searchQuery = debloatSearch,
                            selectedFilter = debloatFilter,
                            isLoading = isLoadingSystemApps,
                            onSearchChange = viewModel::updateDebloatSearch,
                            onFilterChange = viewModel::updateDebloatFilter,
                            onTogglePackageFreeze = viewModel::toggleSystemPackageFreeze,
                            onBackToDashboard = { viewModel.selectTab(AppTab.DASHBOARD) }
                        )
                    }
                }
            }
        }
    }
}
