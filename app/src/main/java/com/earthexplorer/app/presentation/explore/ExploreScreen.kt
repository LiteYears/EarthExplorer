package com.earthexplorer.app.presentation.explore

import android.content.Intent
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.earthexplorer.app.ai.AiGuideSheet
import com.earthexplorer.app.domain.model.AppSettings
import com.earthexplorer.app.domain.model.ExplorerError
import com.earthexplorer.app.presentation.discovery.DiscoverySheet
import com.earthexplorer.app.ui.components.ExplorerErrorOverlay
import com.earthexplorer.app.ui.components.GlassSurface
import com.earthexplorer.app.ui.theme.AuroraTeal
import com.earthexplorer.app.ui.theme.AuroraTealContainer
import com.earthexplorer.app.ui.theme.AuroraTealDeep
import com.earthexplorer.app.ui.theme.GlassBorder
import com.earthexplorer.app.ui.theme.GlassDark
import com.earthexplorer.app.ui.theme.HorizonAmber
import com.earthexplorer.app.ui.theme.SurfaceObsidian
import com.earthexplorer.app.ui.theme.TextOnAccent
import com.earthexplorer.app.ui.theme.TextPrimary
import com.earthexplorer.app.ui.theme.TextSecondary
import com.earthexplorer.app.utils.FeedbackHelper
import com.earthexplorer.app.webview.EarthWebViewManager
import kotlinx.coroutines.delay

@Composable
fun ExploreScreen(
    webViewManager: EarthWebViewManager,
    viewModel: ExploreViewModel,
    settings: AppSettings,
    isOnline: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isLoading by webViewManager.isLoading.collectAsStateWithLifecycle()
    val progress by webViewManager.progress.collectAsStateWithLifecycle()
    val error by webViewManager.error.collectAsStateWithLifecycle()
    val snapshot by webViewManager.snapshot.collectAsStateWithLifecycle()
    val customView by webViewManager.customFullscreenView.collectAsStateWithLifecycle()
    val jsDialog by webViewManager.jsDialog.collectAsStateWithLifecycle()
    val canGoBackWeb by webViewManager.canGoBackInWebView.collectAsStateWithLifecycle()
    val isRawChromeVisible by webViewManager.isRawChromeVisible.collectAsStateWithLifecycle()

    val isFullscreen by viewModel.isFullscreen.collectAsStateWithLifecycle()
    val showDiscovery by viewModel.showDiscoverySheet.collectAsStateWithLifecycle()
    val showAiSheet by viewModel.showAiSheet.collectAsStateWithLifecycle()
    val aiConfig by viewModel.aiConfig.collectAsStateWithLifecycle()
    val aiMetadata by viewModel.aiMetadata.collectAsStateWithLifecycle()
    val aiStatus by viewModel.aiStatus.collectAsStateWithLifecycle()
    val aiFollowUps by viewModel.aiFollowUps.collectAsStateWithLifecycle()
    val isAskingFollowUp by viewModel.isAskingFollowUp.collectAsStateWithLifecycle()
    val favoriteUrls by viewModel.favoriteUrls.collectAsStateWithLifecycle()
    val recentFavorites by viewModel.recentFavorites.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()

    val openAiGuide: (Boolean) -> Unit = { forceRegenerate ->
        viewModel.beginReadingAiMetadata()
        webViewManager.readDetailedMetadata { metadata ->
            viewModel.explainWithMetadata(metadata, forceRegenerate = forceRegenerate)
        }
    }

    val currentUrl = snapshot.permalink.ifBlank { snapshot.pageUrl }
    val isCurrentFavorite = currentUrl.isNotBlank() && currentUrl in favoriteUrls
    val canNavigateBack = snapshot.canPrev || canGoBackWeb

    val shareCurrentLocation: () -> Unit = {
        val shareText = buildString {
            if (snapshot.address.isNotBlank()) {
                append(snapshot.address)
                if (currentUrl.isNotBlank()) append("\n")
            }
            if (currentUrl.isNotBlank()) {
                append(currentUrl)
            } else {
                append("https://www.mapcrunch.com/")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Earth Explorer Location")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share location"))
        }.onFailure {
            viewModel.emitMessage("Unable to open share sheet.")
        }
    }

    // Keep Google Street View's bottom compass/zoom positioned cleanly above floating controls
    LaunchedEffect(isFullscreen, isLoading) {
        if (!isLoading) {
            webViewManager.setFullscreenChromeOffset(isFullscreen)
        }
    }

    // In fullscreen mode, all native UI is hidden; a brief non-intrusive exit chip appears
    // for 2 seconds when entering fullscreen and on edge tap so users never get trapped.
    var showFullscreenExitHint by remember { mutableStateOf(false) }
    LaunchedEffect(isFullscreen) {
        if (isFullscreen) {
            showFullscreenExitHint = true
            delay(2200L)
            showFullscreenExitHint = false
        } else {
            showFullscreenExitHint = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Persistent single WebView hosting MapCrunch + Street View
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                FrameLayout(ctx).apply {
                    setBackgroundColor(android.graphics.Color.BLACK)
                    webViewManager.getOrCreateWebView()?.let { wv ->
                        (wv.parent as? ViewGroup)?.removeView(wv)
                        addView(
                            wv,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                }
            },
            update = { container ->
                val activeWebView = webViewManager.getOrCreateWebView()
                if (activeWebView != null && activeWebView.parent !== container) {
                    container.removeAllViews()
                    (activeWebView.parent as? ViewGroup)?.removeView(activeWebView)
                    container.addView(
                        activeWebView,
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    )
                }
            }
        )

        // Subtle edge vignettes so floating pills stay legible while keeping the panorama bright and open
        AnimatedVisibility(
            visible = !isFullscreen && error == null,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.24f), Color.Transparent)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.42f))
                            )
                        )
                )
            }
        }

        // Top floating header: uncluttered brand pill + Discover & Share actions
        AnimatedVisibility(
            visible = !isFullscreen && error == null,
            enter = fadeIn(tween(200)) + slideInVertically(tween(220)) { -it / 2 },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        containerColor = GlassDark,
                        borderColor = GlassBorder
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(
                                        Brush.linearGradient(listOf(AuroraTeal, AuroraTealDeep)),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = TextOnAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = "Earth Explorer",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TopGlassIconButton(
                            icon = Icons.Rounded.Share,
                            contentDescription = "Share location",
                            onClick = {
                                FeedbackHelper.performTap(
                                    view, settings.hapticFeedback, settings.soundFeedback
                                )
                                shareCurrentLocation()
                            },
                            testTag = "share_location_button"
                        )
                        TopGlassIconButton(
                            icon = Icons.Rounded.Explore,
                            contentDescription = "Discover",
                            onClick = {
                                FeedbackHelper.performTap(
                                    view, settings.hapticFeedback, settings.soundFeedback
                                )
                                viewModel.setDiscoverySheetVisible(true)
                            },
                            testTag = "discover_button"
                        )
                    }
                }

                // Tappable location chip — opens AI Guide when enabled
                AnimatedVisibility(
                    visible = snapshot.address.isNotBlank() || !isOnline,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(180))
                ) {
                    GlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        containerColor = GlassDark.copy(alpha = 0.86f),
                        borderColor = if (isOnline) GlassBorder else HorizonAmber.copy(alpha = 0.45f)
                    ) {
                        Row(
                            modifier = Modifier
                                .clickable(enabled = isOnline && aiConfig.enabled) {
                                    FeedbackHelper.performTap(
                                        view, settings.hapticFeedback, settings.soundFeedback
                                    )
                                    openAiGuide(false)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = if (isOnline) AuroraTeal else HorizonAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (!isOnline) {
                                    "Offline — waiting for connection"
                                } else {
                                    snapshot.address
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 280.dp)
                            )
                        }
                    }
                }

                // Minimal loading progress indicator
                AnimatedVisibility(
                    visible = isLoading,
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(220))
                ) {
                    LinearProgressIndicator(
                        progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .clip(CircleShape),
                        color = AuroraTeal,
                        trackColor = Color.White.copy(alpha = 0.14f)
                    )
                }
            }
        }

        // Bottom stack: AI Guide button anchored on the LEFT above the control deck,
        // both properly cleared above the system nav bar AND floating bottom navigation bar.
        AnimatedVisibility(
            visible = !isFullscreen && error == null,
            enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 2 },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 86.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (aiConfig.enabled) {
                    GlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        containerColor = GlassDark.copy(alpha = 0.92f),
                        borderColor = AuroraTeal.copy(alpha = 0.50f),
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .clickable {
                                    FeedbackHelper.performSuccess(
                                        view, settings.hapticFeedback, settings.soundFeedback
                                    )
                                    openAiGuide(false)
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("ai_guide_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .background(AuroraTealContainer, CircleShape)
                                    .border(1.dp, AuroraTeal.copy(alpha = 0.45f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Explain with AI",
                                    tint = AuroraTeal,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "AI Guide",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }

                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    containerColor = GlassDark.copy(alpha = 0.92f),
                    borderColor = GlassBorder
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ControlIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Previous location",
                            enabled = canNavigateBack,
                            tint = if (canNavigateBack) TextPrimary else TextSecondary.copy(alpha = 0.4f),
                            onClick = {
                                FeedbackHelper.performTap(
                                    view, settings.hapticFeedback, settings.soundFeedback
                                )
                                webViewManager.goBack()
                            },
                            testTag = "prev_location_button"
                        )

                        ControlIconButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "Refresh",
                            enabled = true,
                            tint = TextPrimary,
                            onClick = {
                                FeedbackHelper.performTap(
                                    view, settings.hapticFeedback, settings.soundFeedback
                                )
                                webViewManager.reload()
                            },
                            testTag = "refresh_location_button"
                        )

                        // Primary hero RANDOM action
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(AuroraTeal, AuroraTealDeep))
                                )
                                .clickable {
                                    FeedbackHelper.performSuccess(
                                        view, settings.hapticFeedback, settings.soundFeedback
                                    )
                                    webViewManager.triggerRandom()
                                }
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                                .testTag("random_location_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (snapshot.isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = TextOnAccent,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Casino,
                                        contentDescription = "Random location",
                                        tint = TextOnAccent,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Text(
                                    text = "RANDOM",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextOnAccent
                                )
                            }
                        }

                        ControlIconButton(
                            icon = if (isCurrentFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isCurrentFavorite) "Remove favorite" else "Save favorite",
                            enabled = true,
                            tint = if (isCurrentFavorite) HorizonAmber else TextPrimary,
                            onClick = {
                                FeedbackHelper.performSuccess(
                                    view, settings.hapticFeedback, settings.soundFeedback
                                )
                                viewModel.toggleFavorite(snapshot)
                            },
                            testTag = "toggle_favorite_button"
                        )

                        ControlIconButton(
                            icon = Icons.Rounded.Fullscreen,
                            contentDescription = "Enter fullscreen",
                            enabled = true,
                            tint = TextPrimary,
                            onClick = {
                                FeedbackHelper.performTap(
                                    view, settings.hapticFeedback, settings.soundFeedback
                                )
                                viewModel.setFullscreen(true)
                            },
                            testTag = "enter_fullscreen_button"
                        )
                    }
                }
            }
        }

        // Fullscreen mode: all native UI hidden; corner tap reveals exit chip briefly
        if (isFullscreen && customView == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(12.dp)
                    .size(56.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        showFullscreenExitHint = !showFullscreenExitHint
                    }
            )
            AnimatedVisibility(
                visible = showFullscreenExitHint,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(300)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp)
            ) {
                GlassSurface(
                    shape = CircleShape,
                    containerColor = GlassDark.copy(alpha = 0.88f),
                    borderColor = GlassBorder
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable {
                                FeedbackHelper.performTap(
                                    view, settings.hapticFeedback, settings.soundFeedback
                                )
                                viewModel.setFullscreen(false)
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("exit_fullscreen_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FullscreenExit,
                            contentDescription = "Exit fullscreen",
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Exit",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Error overlay with retry & MapCrunch options fallback
        val activeError = error ?: if (!isOnline && !snapshot.controlsReady && !isLoading) {
            ExplorerError.NoInternet
        } else {
            null
        }
        if (activeError != null) {
            ExplorerErrorOverlay(
                error = activeError,
                onRetry = { webViewManager.reload() },
                onOpenSiteControls = {
                    webViewManager.reloadAndRevealSiteControls()
                }
            )
        }

        // Fullscreen HTML5 custom view (e.g., Street View fullscreen button inside page)
        customView?.let { fsView ->
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        (fsView.parent as? ViewGroup)?.removeView(fsView)
                        addView(
                            fsView,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                },
                onRelease = { container -> container.removeAllViews() }
            )
        }

        // Native dark-themed dialog for JavaScript alert/confirm requests
        jsDialog?.let { request ->
            AlertDialog(
                onDismissRequest = { webViewManager.resolveJsDialog(false) },
                containerColor = SurfaceObsidian,
                title = {
                    Text(
                        text = "MapCrunch",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                },
                text = {
                    Text(
                        text = request.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = { webViewManager.resolveJsDialog(true) }) {
                        Text("OK", color = AuroraTeal)
                    }
                },
                dismissButton = if (request.isConfirm) {
                    {
                        TextButton(onClick = { webViewManager.resolveJsDialog(false) }) {
                            Text("Cancel", color = TextSecondary)
                        }
                    }
                } else null
            )
        }

        // Discovery Modal Sheet
        if (showDiscovery) {
            DiscoverySheet(
                snapshot = snapshot,
                recentHistory = recentHistory,
                savedFavorites = recentFavorites,
                isRawChromeVisible = isRawChromeVisible,
                onDismiss = { viewModel.setDiscoverySheetVisible(false) },
                onExploreWorldwide = { webViewManager.exploreWorldwide() },
                onSelectCountry = { country ->
                    webViewManager.focusCountryAndExplore(country.code)
                    viewModel.emitMessage("Exploring ${country.name}")
                },
                onOpenLocation = { url -> webViewManager.loadUrl(url) },
                onToggleUrban = { webViewManager.toggleOption("cities") },
                onToggleIndoor = { webViewManager.toggleOption("inside") },
                onToggleStealth = { webViewManager.toggleOption("stealth") },
                onToggleRawChrome = {
                    val nowVisible = webViewManager.toggleRawChrome()
                    viewModel.emitMessage(
                        if (nowVisible) "Showing MapCrunch web controls" else "Clean full-bleed view restored"
                    )
                },
                onOpenSiteOptions = { webViewManager.toggleSiteOptions() }
            )
        }

        // AI Location Guide Modal Sheet
        if (showAiSheet) {
            AiGuideSheet(
                config = aiConfig,
                metadata = aiMetadata,
                status = aiStatus,
                followUps = aiFollowUps,
                isAskingFollowUp = isAskingFollowUp,
                onDismiss = { viewModel.dismissAiSheet() },
                onRegenerate = { openAiGuide(true) },
                onAskFollowUp = { q -> viewModel.askAiFollowUp(q) },
                onOpenSettings = onOpenSettings,
                onCopied = { viewModel.emitMessage("Explanation copied to clipboard") },
                onErrorNotice = { msg -> viewModel.emitMessage(msg) }
            )
        }
    }
}

@Composable
private fun TopGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = TextPrimary,
    testTag: String,
    onClick: () -> Unit
) {
    GlassSurface(
        shape = CircleShape,
        containerColor = GlassDark,
        borderColor = GlassBorder
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(44.dp)
                .clickable(onClick = onClick)
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ControlIconButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}
