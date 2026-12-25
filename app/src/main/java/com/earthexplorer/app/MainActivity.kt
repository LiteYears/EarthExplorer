package com.earthexplorer.app

import android.content.ComponentCallbacks2
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.earthexplorer.app.favorites.FavoritesViewModel
import com.earthexplorer.app.history.HistoryViewModel
import com.earthexplorer.app.navigation.EarthNavHost
import com.earthexplorer.app.navigation.Screen
import com.earthexplorer.app.presentation.explore.ExploreViewModel
import com.earthexplorer.app.settings.SettingsViewModel
import com.earthexplorer.app.ui.theme.EarthExplorerTheme
import com.earthexplorer.app.utils.SystemUiController
import com.earthexplorer.app.webview.EarthWebViewManager
import kotlinx.coroutines.flow.first

class MainActivity : ComponentActivity() {

    private lateinit var webViewManager: EarthWebViewManager

    private val viewModelFactory by lazy {
        EarthViewModelFactory((application as EarthExplorerApp).container)
    }

    private val exploreViewModel: ExploreViewModel by viewModels { viewModelFactory }
    private val favoritesViewModel: FavoritesViewModel by viewModels { viewModelFactory }
    private val historyViewModel: HistoryViewModel by viewModels { viewModelFactory }
    private val settingsViewModel: SettingsViewModel by viewModels { viewModelFactory }

    override fun onCreate(savedInstanceState: Bundle?) {
        runCatching { installSplashScreen() }.onFailure { setTheme(R.style.Theme_EarthExplorer) }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as EarthExplorerApp).container
        webViewManager = EarthWebViewManager(
            context = this,
            isNetworkAvailable = { container.networkMonitor.checkCurrentlyOnline() },
            onLocationVisited = { snapshot -> exploreViewModel.recordVisit(snapshot) },
            onFallbackNotice = { msg -> exploreViewModel.emitMessage(msg) }
        )
        webViewManager.onRestoreState(savedInstanceState)

        setContent {
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
            val isFullscreen by exploreViewModel.isFullscreen.collectAsStateWithLifecycle()
            val customView by webViewManager.customFullscreenView.collectAsStateWithLifecycle()
            val snapshot by webViewManager.snapshot.collectAsStateWithLifecycle()
            val canGoBackWeb by webViewManager.canGoBackInWebView.collectAsStateWithLifecycle()
            val isOnline by container.networkMonitor.isOnline.collectAsStateWithLifecycle()
            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Explore.route

            // Apply initial start-fullscreen preference once on cold start
            var appliedInitialFullscreen by rememberSaveable { mutableStateOf(savedInstanceState != null) }
            LaunchedEffect(Unit) {
                if (!appliedInitialFullscreen) {
                    val savedPrefs = container.settingsRepository.settings.first()
                    if (savedPrefs.startFullscreen) {
                        exploreViewModel.setFullscreen(true)
                    }
                    appliedInitialFullscreen = true
                }
            }

            // React live to user preferences for system bars, wake lock, and orientation
            LaunchedEffect(isFullscreen, customView) {
                SystemUiController.setFullscreen(
                    activity = this@MainActivity,
                    enabled = isFullscreen || customView != null
                )
            }

            LaunchedEffect(settings.keepScreenAwake) {
                SystemUiController.setKeepScreenAwake(this@MainActivity, settings.keepScreenAwake)
            }

            LaunchedEffect(settings.landscapeExploration) {
                SystemUiController.setLandscapePreferred(
                    this@MainActivity,
                    settings.landscapeExploration
                )
            }

            // Unified back navigation handling for fullscreen custom view, immersive mode, and WebView history
            BackHandler(
                enabled = customView != null ||
                    isFullscreen ||
                    (currentRoute == Screen.Explore.route && (snapshot.canPrev || canGoBackWeb))
            ) {
                when {
                    customView != null -> webViewManager.hideCustomFullscreenView()
                    isFullscreen -> exploreViewModel.setFullscreen(false)
                    currentRoute == Screen.Explore.route -> {
                        if (!webViewManager.goBack()) {
                            finish()
                        }
                    }
                }
            }

            EarthExplorerTheme(amoledTheme = settings.amoledTheme) {
                EarthNavHost(
                    navController = navController,
                    webViewManager = webViewManager,
                    exploreViewModel = exploreViewModel,
                    favoritesViewModel = favoritesViewModel,
                    historyViewModel = historyViewModel,
                    settingsViewModel = settingsViewModel,
                    isOnline = isOnline
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        webViewManager.onResume()
    }

    override fun onPause() {
        webViewManager.onPause()
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webViewManager.onSaveState(outState)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            webViewManager.onLowMemory()
        }
    }

    override fun onDestroy() {
        webViewManager.destroy()
        super.onDestroy()
    }
}
