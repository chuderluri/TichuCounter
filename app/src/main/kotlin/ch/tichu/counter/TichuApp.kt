package ch.tichu.counter

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ch.tichu.counter.core.domain.usecase.preferences.ObservePreferencesUseCase
import ch.tichu.counter.core.domain.usecase.preferences.UpdatePreferencesUseCase
import ch.tichu.counter.core.ui.navigation.BugReportRoute
import ch.tichu.counter.core.ui.navigation.GameDetailRoute
import ch.tichu.counter.core.ui.navigation.GameListRoute
import ch.tichu.counter.core.ui.navigation.GameSetupRoute
import ch.tichu.counter.core.ui.navigation.GroupCreateRoute
import ch.tichu.counter.core.ui.navigation.GroupEditRoute
import ch.tichu.counter.core.ui.navigation.HomeRoute
import ch.tichu.counter.core.ui.navigation.LeaderboardRoute
import ch.tichu.counter.core.ui.navigation.PlayerEditRoute
import ch.tichu.counter.core.ui.navigation.PlayerListRoute
import ch.tichu.counter.core.ui.navigation.RulesRoute
import ch.tichu.counter.core.ui.navigation.ScoringRoute
import ch.tichu.counter.core.ui.navigation.SettingsRoute
import ch.tichu.counter.core.ui.navigation.SwapPlayerRoute
import ch.tichu.counter.core.ui.util.ScreenshotHolder
import ch.tichu.counter.core.ui.util.captureCurrentView
import ch.tichu.counter.feature.bugreport.navigation.bugreportGraph
import ch.tichu.counter.feature.game.navigation.gameGraph
import ch.tichu.counter.feature.groups.navigation.groupsGraph
import ch.tichu.counter.feature.history.navigation.historyGraph
import ch.tichu.counter.feature.players.navigation.playersGraph
import ch.tichu.counter.feature.rules.navigation.rulesGraph
import ch.tichu.counter.feature.scoring.navigation.scoringGraph
import ch.tichu.counter.feature.settings.navigation.settingsGraph
import ch.tichu.counter.feature.statistics.navigation.statisticsGraph
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private data class BottomDestination<T : Any>(
    val route: T,
    @androidx.annotation.StringRes val labelRes: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

@Composable
fun TichuApp(
    navController: NavHostController = rememberNavController(),
    viewModel: AppViewModel = hiltViewModel(),
) {
    val onboardingDone by viewModel.onboardingDone.collectAsStateWithLifecycle()
    if (onboardingDone == null) return
    val context = LocalContext.current
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val showBottomBar = destination?.isBottomDestination() == true
    val bottomDestinations = remember {
        listOf(
            BottomDestination(HomeRoute, R.string.app_nav_play, Icons.Default.PlayArrow),
            BottomDestination(PlayerListRoute, R.string.app_nav_players, Icons.Default.Group),
            BottomDestination(GameListRoute, R.string.app_nav_history, Icons.Default.History),
            BottomDestination(LeaderboardRoute, R.string.app_nav_stats, Icons.Default.BarChart),
            BottomDestination(RulesRoute, R.string.app_nav_rules, Icons.Default.MenuBook),
        )
    }
    val onBugReport = {
        ScreenshotHolder.bitmap = captureCurrentView(context)
        navController.navigate(BugReportRoute) { launchSingleTop = true }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomDestinations.forEach { item ->
                        val label = stringResource(item.labelRes)
                        NavigationBarItem(
                            selected = destination.hasRoute(item.route::class),
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(HomeRoute) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = label) },
                            label = { Text(label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier.padding(padding),
        ) {
            groupsGraph(
                onNavigateBack = { navController.popBackStack() },
                onBugReport = onBugReport,
            )
            gameGraph(
                onNavigateToSetup = { abandon -> navController.navigate(GameSetupRoute(abandon)) },
                onNavigateToScoring = { gameId ->
                    navController.navigate(ScoringRoute(gameId.value)) {
                        // The line-up is in the event log now, so the setup screen must not stay
                        // on the back stack - "back" from a running game has to reach Home.
                        popUpTo<GameSetupRoute> { inclusive = true }
                    }
                },
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onNavigateBack = { navController.popBackStack() },
                onShowMessage = {},
                onBugReport = onBugReport,
            )
            playersGraph(
                onNavigateToEdit = { personId -> navController.navigate(PlayerEditRoute(personId.value)) },
                onNavigateToGroupCreate = { navController.navigate(GroupCreateRoute) },
                onNavigateToGroupEdit = { groupId -> navController.navigate(GroupEditRoute(groupId.value)) },
                onNavigateBack = { navController.popBackStack() },
                onBugReport = onBugReport,
            )
            scoringGraph(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToSwap = { gameId, seat -> navController.navigate(SwapPlayerRoute(gameId.value, seat.name)) },
                onNavigateToSetup = { navController.navigate(GameSetupRoute()) },
                onNavigateHome = { navController.navigate(HomeRoute) { popUpTo(HomeRoute) { inclusive = false } } },
                onNavigateToScoring = { gameId -> navController.navigate(ScoringRoute(gameId.value)) },
                onBugReport = onBugReport,
            )
            historyGraph(
                onNavigateToDetail = { gameId -> navController.navigate(GameDetailRoute(gameId.value)) },
                onNavigateBack = { navController.popBackStack() },
                onBugReport = onBugReport,
            )
            statisticsGraph(
                onBugReport = onBugReport,
            )
            settingsGraph(
                onNavigateBack = { navController.popBackStack() },
                onBugReport = onBugReport,
            )
            bugreportGraph(
                onNavigateBack = { navController.popBackStack() },
            )
            rulesGraph(
                onBugReport = onBugReport,
            )
        }
    }
}

@HiltViewModel
class AppViewModel @Inject constructor(
    observePreferences: ObservePreferencesUseCase,
    private val updatePreferences: UpdatePreferencesUseCase,
) : ViewModel() {
    val onboardingDone: StateFlow<Boolean?> = observePreferences()
        .map { it.onboardingDone }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch {
            if (!observePreferences().first().onboardingDone) {
                updatePreferences.setOnboardingDone(true)
            }
        }
    }
}

private fun NavDestination.isBottomDestination(): Boolean = hasRoute<HomeRoute>() || hasRoute<PlayerListRoute>() || hasRoute<GameListRoute>() || hasRoute<LeaderboardRoute>() || hasRoute<RulesRoute>()
