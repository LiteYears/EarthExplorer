package com.earthexplorer.app.presentation.explore

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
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
    val view = LocalView.current
    val isLoading by webViewManager.isLoading.collectAsState()
    val progress by webViewManager.progress.collectAsState()
    val error by webViewManager.error.collectAsState()
    val snapshot by webViewManager.snapshot.collectAsState()
    val customView by webViewManager.customFullscreenView.collectAsState()
    val jsDialog by webViewManager.jsDialog.collectAsState()
    val canGoBackWeb by webViewManager.canGoBackInWebView.collectAsState()

    val isFullscreen by viewModel.isFullscreen.collectAsState()
    val showDiscovery by viewModel.showDiscoverySheet.collectAsState()
    val showAiSheet by viewModel.showAiSheet.collectAsState()
    val aiConfig by viewModel.aiConfig.collectAsState()
    val aiMetadata by viewModel.aiMetadata.collectAsState()
    val aiStatus by viewModel.aiStatus.collectAsState()
    val aiFollowUps by viewModel.aiFollowUps.collectAsState()
    val isAskingFollowUp by viewModel.isAskingFollowUp.collectAsState()
    val favoriteUrls by viewModel.favoriteUrls.collectAsState()
    val recentFavorites by viewModel.recentFavorites.collectAsState()
    val recentHistory by viewModel.recentHistory.collectAsState()

    val openAiGuide: (Boolean) -> Unit = { forceRegenerate ->
        viewModel.beginReadingAiMetadata()
        webViewManager.readDetailedMetadata { metadata ->
            viewModel.explainWithMetadata(metadata, forceRegenerate = forceRegenerate)
        }
    }

    val currentUrl = snapshot.permalink.ifBlank { snapshot.pageUrl }
    val isCurrentFavorite = currentUrl.isNotBlank() && currentUrl in favoriteUrls
    val canNavigateBack = snapshot.canPrev || canGoBackWeb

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

        // Subtle top/bottom vignettes when controls are visible to elevate floating glass legibility
        AnimatedVisibility(
            visible = !isFullscreen && error == null,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.58f), Color.Transparent)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.70f))
                            )
                        )
                )
            }
        }

        // Top floating navigation & location info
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
                    // Brand pill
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
                            Column {
                                Text(
                                    text = "Earth Explorer",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Quick top actions: AI Guide + Discover + Settings
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (aiConfig.enabled) {
                            TopGlassIconButton(
                                icon = Icons.Rounded.AutoAwesome,
                                contentDescription = "Explain with AI",
                                tint = AuroraTeal,
                                onClick = {
                                    FeedbackHelper.performSuccess(
                                        view, settings.hapticFeedback, settings.soundFeedback
                                    )
                                    openAiGuide(false)
                                }
                            )
                        }
                        TopGlassIconButton(
                            icon = Icons.Rounded.Explore,
                            contentDescription = "Discover",
                            onClick = {
                                FeedbackHelper.performTap(
                                    view, settings.hapticFeedback, settings.soundFeedback
                                )
                                viewModel.setDiscoverySheetVisible(true)
                            }
                        )
                        TopGlassIconButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            onClick = {
                                FeedbackHelper.performTap(
                                    view, settings.hapticFeedback, settings.soundFeedback
                                )
                                onOpenSettings()
                            }
                        )
                    }
                }

                // Minimal location chip shown only when MapCrunch exposes real location info
                AnimatedVisibility(
                    visible = snapshot.address.isNotBlank() || !isOnline,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(180))
                ) {
                    GlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        containerColor = GlassDark.copy(alpha = 0.80f),
                        borderColor = if (isOnline) GlassBorder else HorizonAmber.copy(alpha = 0.45f)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 7.dp),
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
                                overflow = TextOverflow.Ellipsis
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

        // Floating bottom exploration control deck (positioned gracefully above the bottom nav bar)
        AnimatedVisibility(
            visible = !isFullscreen && error == null,
            enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 2 },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp, start = 16.dp, end = 16.dp)
        ) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                containerColor = GlassDark.copy(alpha = 0.88f),
                borderColor = GlassBorder
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 9.dp),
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
                        }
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
                        }
                    )

                    // Primary hero RANDOM action
                    Box(
                        modifier = Modifier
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
                            .padding(horizontal = 20.dp, vertical = 12.dp),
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
                        }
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
                        }
                    )
                }
            }
        }

        // Fullscreen mode: all native UI hidden; corner tap reveals exit chip briefly
        if (isFullscreen && customView == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(56.dp)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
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
                    .padding(16.dp)
            ) {
                GlassSurface(
                    shape = CircleShape,
                    containerColor = GlassDark.copy(alpha = 0.85f),
                    borderColor = GlassBorder
                ) {
                    Row(
                        modifier = Modifier
                            .clickable {
                                FeedbackHelper.performTap(
                                    view, settings.hapticFeedback, settings.soundFeedback
                                )
                                viewModel.setFullscreen(false)
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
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
                    webViewManager.reload()
                    webViewManager.toggleSiteOptions()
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
                onCopied = { viewModel.emitMessage("Explanation copied to clipboard") }
            )
        }
    }
}

@Composable
private fun TopGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = TextPrimary,
    onClick: () -> Unit
) {
    GlassSurface(
        shape = CircleShape,
        containerColor = GlassDark,
        borderColor = GlassBorder
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clickable(onClick = onClick),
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
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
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
