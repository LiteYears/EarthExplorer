package com.earthexplorer.app.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Snackbar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import com.earthexplorer.app.favorites.FavoritesScreen
import com.earthexplorer.app.favorites.FavoritesViewModel
import com.earthexplorer.app.history.HistoryScreen
import com.earthexplorer.app.history.HistoryViewModel
import com.earthexplorer.app.presentation.explore.ExploreScreen
import com.earthexplorer.app.presentation.explore.ExploreViewModel
import com.earthexplorer.app.settings.AboutScreen
import com.earthexplorer.app.settings.SettingsScreen
import com.earthexplorer.app.settings.SettingsViewModel
import com.earthexplorer.app.ui.theme.AuroraTeal
import com.earthexplorer.app.ui.theme.SurfaceElevated
import com.earthexplorer.app.ui.theme.TextPrimary
import com.earthexplorer.app.webview.EarthWebViewManager
import kotlinx.coroutines.flow.merge

@Composable
fun EarthNavHost(
    navController: NavHostController,
    webViewManager: EarthWebViewManager,
    exploreViewModel: ExploreViewModel,
    favoritesViewModel: FavoritesViewModel,
    historyViewModel: HistoryViewModel,
    settingsViewModel: SettingsViewModel,
    isOnline: Boolean
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Explore.route
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val isFullscreen by exploreViewModel.isFullscreen.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val navigateToTab: (Screen) -> Unit = { target ->
        if (target.route == Screen.Explore.route) {
            navController.popBackStack(Screen.Explore.route, inclusive = false)
        } else {
            navController.navigate(target.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val openLocationInExplore: (String) -> Unit = { url ->
        exploreViewModel.setFullscreen(false)
        webViewManager.loadUrl(url)
        navController.popBackStack(Screen.Explore.route, inclusive = false)
    }

    // Pause WebView JS polling when not actively viewing the Explore tab
    LaunchedEffect(currentRoute) {
        if (currentRoute == Screen.Explore.route) {
            webViewManager.startPolling()
        } else {
            webViewManager.stopPolling()
            if (isFullscreen) {
                exploreViewModel.setFullscreen(false)
            }
        }
    }

    // Collect unified feedback events into a single sleek snackbar host
    LaunchedEffect(exploreViewModel, favoritesViewModel, historyViewModel, settingsViewModel) {
        merge(
            exploreViewModel.events,
            favoritesViewModel.events,
            historyViewModel.events,
            settingsViewModel.events
        ).collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val showBottomBar = !isFullscreen && currentRoute != Screen.About.route

    Scaffold(
        containerColor = Color.Black,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(
                        bottom = when {
                            showBottomBar && currentRoute == Screen.Explore.route -> 170.dp
                            showBottomBar -> 92.dp
                            else -> 20.dp
                        }
                    )
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SurfaceElevated,
                    contentColor = TextPrimary,
                    actionColor = AuroraTeal
                )
            }
        }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Single persistent ExploreScreen kept alive underneath so switching tabs never reloads Street View
            ExploreScreen(
                webViewManager = webViewManager,
                viewModel = exploreViewModel,
                settings = settings,
                isOnline = isOnline,
                onOpenSettings = { navigateToTab(Screen.Settings) },
                modifier = Modifier.fillMaxSize()
            )

            // Navigation overlay for secondary tabs (Explore route renders transparent over persistent WebView)
            NavHost(
                navController = navController,
                startDestination = Screen.Explore.route,
                enterTransition = { fadeIn(tween(180)) },
                exitTransition = { fadeOut(tween(140)) },
                popEnterTransition = { fadeIn(tween(160)) },
                popExitTransition = { fadeOut(tween(140)) }
            ) {
                composable(Screen.Explore.route) {
                    Spacer(modifier = Modifier.fillMaxSize())
                }

                composable(Screen.Favorites.route) {
                    OverlayScreenHost {
                        FavoritesScreen(
                            viewModel = favoritesViewModel,
                            onOpenLocation = openLocationInExplore,
                            onGoExplore = { navigateToTab(Screen.Explore) }
                        )
                    }
                }

                composable(Screen.History.route) {
                    OverlayScreenHost {
                        HistoryScreen(
                            viewModel = historyViewModel,
                            onOpenLocation = openLocationInExplore,
                            onGoExplore = { navigateToTab(Screen.Explore) }
                        )
                    }
                }

                composable(Screen.Settings.route) {
                    OverlayScreenHost {
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            onClearBrowsingData = {
                                webViewManager.clearBrowsingData()
                            },
                            onOpenAbout = {
                                navController.navigate(Screen.About.route) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                }

                composable(Screen.About.route) {
                    OverlayScreenHost {
                        AboutScreen(
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }

            // Sleek floating bottom navigation bar (hidden completely in fullscreen and About)
            AnimatedVisibility(
                visible = showBottomBar,
                enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 2 },
                exit = fadeOut(tween(150)) + slideOutVertically(tween(160)) { it / 2 },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                EarthBottomBar(
                    currentRoute = currentRoute,
                    solidBacking = currentRoute != Screen.Explore.route,
                    onNavigate = navigateToTab
                )
            }
        }
    }
}

@Composable
private fun OverlayScreenHost(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        content()
    }
}
