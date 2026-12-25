package com.earthexplorer.app.webview

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.net.http.SslError
import android.webkit.CookieManager
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import com.earthexplorer.app.data.MapCrunchUrlValidator
import com.earthexplorer.app.domain.model.ExplorerError
import com.earthexplorer.app.domain.model.JsDialogRequest
import com.earthexplorer.app.domain.model.MapCrunchSnapshot
import com.earthexplorer.app.domain.model.ViewMetadata
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Owns and manages a single reusable WebView instance across Compose recompositions,
 * navigation tabs, and configuration changes to minimize memory usage and avoid reloads.
 */
class EarthWebViewManager(
    private val context: Context,
    private val isNetworkAvailable: () -> Boolean,
    private val onLocationVisited: (MapCrunchSnapshot) -> Unit,
    private val onFallbackNotice: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private val webViewContext = android.content.MutableContextWrapper(context)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val dialogIdCounter = AtomicLong(1L)

    private var webView: WebView? = null
    private var savedBundle: Bundle? = null
    private var pendingJsResult: JsResult? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var hasLoadedInitialUrl = false
    private var pendingRandomOnFinish = false
    private var pendingRevealChromeOnFinish = false
    private var randomRetryAttempts = 0

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _progress = MutableStateFlow(0)
    val progress: StateFlow<Int> = _progress.asStateFlow()

    private val _error = MutableStateFlow<ExplorerError?>(null)
    val error: StateFlow<ExplorerError?> = _error.asStateFlow()

    private val _snapshot = MutableStateFlow(MapCrunchSnapshot())
    val snapshot: StateFlow<MapCrunchSnapshot> = _snapshot.asStateFlow()

    private val _customFullscreenView = MutableStateFlow<View?>(null)
    val customFullscreenView: StateFlow<View?> = _customFullscreenView.asStateFlow()

    private val _jsDialog = MutableStateFlow<JsDialogRequest?>(null)
    val jsDialog: StateFlow<JsDialogRequest?> = _jsDialog.asStateFlow()

    private val _canGoBackInWebView = MutableStateFlow(false)
    val canGoBackInWebView: StateFlow<Boolean> = _canGoBackInWebView.asStateFlow()

    private val _isRawChromeVisible = MutableStateFlow(false)
    val isRawChromeVisible: StateFlow<Boolean> = _isRawChromeVisible.asStateFlow()

    private val timeoutRunnable = Runnable {
        if (_isLoading.value) {
            _isLoading.value = false
            _error.value = if (isNetworkAvailable()) {
                ExplorerError.LoadTimeout
            } else {
                ExplorerError.NoInternet
            }
        }
    }

    private var pollingActive = false
    private val snapshotPollRunnable = object : Runnable {
        override fun run() {
            if (!pollingActive) return
            refreshSnapshot()
            mainHandler.postDelayed(this, SNAPSHOT_POLL_INTERVAL_MS)
        }
    }

    fun getOrCreateWebView(initialUrl: String = MapCrunchUrlValidator.HOME_URL): WebView? {
        webView?.let { existing ->
            (existing.parent as? ViewGroup)?.removeView(existing)
            return existing
        }

        return try {
            val created = WebView(webViewContext).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(Color.BLACK)
                overScrollMode = View.OVER_SCROLL_NEVER
                isFocusable = true
                isFocusableInTouchMode = true
                configureSettings(this)
                configureCookies(this)
                webViewClient = createWebViewClient()
                webChromeClient = createWebChromeClient()
            }
            webView = created
            _error.value = null

            val restored = savedBundle?.let { bundle ->
                created.restoreState(bundle) != null
            } ?: false

            if (!restored && !hasLoadedInitialUrl) {
                loadUrl(initialUrl)
            } else if (restored) {
                hasLoadedInitialUrl = true
                _isLoading.value = false
                refreshSnapshot()
            }

            created
        } catch (t: Throwable) {
            _isLoading.value = false
            _error.value = ExplorerError.InitFailed(t.localizedMessage.orEmpty())
            null
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureSettings(target: WebView) {
        target.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            loadWithOverviewMode = true
            useWideViewPort = true
            setSupportZoom(true)
            builtInZoomControls = false
            displayZoomControls = false
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = false
            allowContentAccess = false
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            saveFormData = false
            safeBrowsingEnabled = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = "$userAgentString EarthExplorerAndroid/1.0"
        }
    }

    private fun configureCookies(target: WebView) {
        runCatching {
            CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(target, true)
            }
        }
    }

    private fun createWebViewClient(): WebViewClient = object : WebViewClient() {

        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            super.onPageStarted(view, url, favicon)
            cancelPendingJsDialog()
            _error.value = null
            _isLoading.value = true
            _progress.value = 10
            _canGoBackInWebView.value = view?.canGoBack() == true
            scheduleTimeout()
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            cancelTimeout()
            _isLoading.value = false
            _progress.value = 100
            _canGoBackInWebView.value = view?.canGoBack() == true
            if (!url.isNullOrBlank()) {
                _snapshot.value = _snapshot.value.copy(pageUrl = url)
            }
            if (pendingRevealChromeOnFinish) {
                pendingRevealChromeOnFinish = false
                revealWebChrome()
            } else if (!_isRawChromeVisible.value) {
                injectCleanChrome()
            }
            refreshSnapshot(recordVisit = true)
            if (pendingRandomOnFinish) {
                pendingRandomOnFinish = false
                mainHandler.postDelayed({ triggerRandom(isRetry = true) }, 900L)
            }
            // Schedule follow-up chrome hiding + snapshots as Street View finishes initializing
            mainHandler.postDelayed({
                if (!_isRawChromeVisible.value) injectCleanChrome()
            }, 800L)
            mainHandler.postDelayed({
                if (!_isRawChromeVisible.value) injectCleanChrome()
                refreshSnapshot(recordVisit = true)
            }, 1800L)
            mainHandler.postDelayed({
                if (!_isRawChromeVisible.value) injectCleanChrome()
                refreshSnapshot(recordVisit = true)
            }, 3200L)
        }

        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            val uri = request?.url ?: return false
            if (!request.isForMainFrame) return false

            if (MapCrunchUrlValidator.isAllowedInWebView(uri)) {
                return false
            }

            if (MapCrunchUrlValidator.isSafeExternalUri(uri)) {
                openExternalLink(uri)
            }
            return true
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?
        ) {
            super.onReceivedError(view, request, error)
            if (request?.isForMainFrame != true) return
            cancelTimeout()
            _isLoading.value = false

            val errorCode = error?.errorCode ?: WebViewClient.ERROR_UNKNOWN
            _error.value = when {
                !isNetworkAvailable() ||
                    errorCode == WebViewClient.ERROR_HOST_LOOKUP ||
                    errorCode == WebViewClient.ERROR_CONNECT -> ExplorerError.NoInternet
                errorCode == WebViewClient.ERROR_TIMEOUT -> ExplorerError.LoadTimeout
                else -> ExplorerError.PageLoadFailed(error?.description?.toString().orEmpty())
            }
        }

        override fun onReceivedHttpError(
            view: WebView?,
            request: WebResourceRequest?,
            errorResponse: WebResourceResponse?
        ) {
            super.onReceivedHttpError(view, request, errorResponse)
            if (request?.isForMainFrame != true) return
            val statusCode = errorResponse?.statusCode ?: return
            if (statusCode >= 500 || statusCode == 404 || statusCode == 403) {
                cancelTimeout()
                _isLoading.value = false
                _error.value = ExplorerError.WebsiteUnavailable
            }
        }

        override fun onReceivedSslError(
            view: WebView?,
            handler: SslErrorHandler?,
            error: SslError?
        ) {
            handler?.cancel()
            cancelTimeout()
            _isLoading.value = false
            _error.value = ExplorerError.PageLoadFailed("Secure connection failed (certificate error).")
        }

        override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
            cancelTimeout()
            stopPolling()
            mainHandler.removeCallbacksAndMessages(null)
            cancelPendingJsDialog()
            randomRetryAttempts = 0
            pendingRandomOnFinish = false
            pendingRevealChromeOnFinish = false
            _isLoading.value = false
            _customFullscreenView.value = null
            _error.value = ExplorerError.RendererTerminated
            webView?.let { dead ->
                (dead.parent as? ViewGroup)?.removeView(dead)
                runCatching { dead.destroy() }
            }
            webView = null
            hasLoadedInitialUrl = false
            return true
        }
    }

    private fun createWebChromeClient(): WebChromeClient = object : WebChromeClient() {

        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            super.onProgressChanged(view, newProgress)
            _progress.value = newProgress
            if (newProgress >= 95 && _isLoading.value) {
                _isLoading.value = false
                cancelTimeout()
                injectCleanChrome()
            }
        }

        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
            if (_customFullscreenView.value != null) {
                callback?.onCustomViewHidden()
                return
            }
            customViewCallback = callback
            _customFullscreenView.value = view
        }

        override fun onHideCustomView() {
            hideCustomFullscreenView()
        }

        override fun onJsAlert(
            view: WebView?,
            url: String?,
            message: String?,
            result: JsResult?
        ): Boolean {
            pendingJsResult?.cancel()
            pendingJsResult = result
            _jsDialog.value = JsDialogRequest(
                id = dialogIdCounter.incrementAndGet(),
                message = message.orEmpty(),
                isConfirm = false
            )
            return true
        }

        override fun onJsConfirm(
            view: WebView?,
            url: String?,
            message: String?,
            result: JsResult?
        ): Boolean {
            pendingJsResult?.cancel()
            pendingJsResult = result
            _jsDialog.value = JsDialogRequest(
                id = dialogIdCounter.incrementAndGet(),
                message = message.orEmpty(),
                isConfirm = true
            )
            return true
        }

        override fun onJsPrompt(
            view: WebView?,
            url: String?,
            message: String?,
            defaultValue: String?,
            result: JsPromptResult?
        ): Boolean {
            // Cancel unexpected JS prompts so embedded web content cannot block interaction
            result?.cancel()
            return true
        }
    }

    private fun cancelPendingJsDialog() {
        pendingJsResult?.cancel()
        pendingJsResult = null
        _jsDialog.value = null
    }

    fun resolveJsDialog(confirmed: Boolean) {
        val result = pendingJsResult
        pendingJsResult = null
        _jsDialog.value = null
        if (confirmed) result?.confirm() else result?.cancel()
    }

    fun hideCustomFullscreenView() {
        val callback = customViewCallback
        customViewCallback = null
        _customFullscreenView.value = null
        runCatching { callback?.onCustomViewHidden() }
    }

    fun loadUrl(rawUrl: String) {
        val normalized = MapCrunchUrlValidator.normalizeUrl(rawUrl)
        if (normalized == null) {
            onFallbackNotice("That saved link is not a valid MapCrunch URL.")
            return
        }
        if (!isNetworkAvailable()) {
            _isLoading.value = false
            _error.value = ExplorerError.NoInternet
            return
        }
        val target = webView
        if (target == null) {
            hasLoadedInitialUrl = false
            getOrCreateWebView(normalized)
            return
        }
        _error.value = null
        _isLoading.value = true
        _progress.value = 5
        hasLoadedInitialUrl = true
        scheduleTimeout()
        target.loadUrl(normalized)
    }

    fun reload() {
        randomRetryAttempts = 0
        pendingRandomOnFinish = false
        if (!isNetworkAvailable()) {
            _isLoading.value = false
            _error.value = ExplorerError.NoInternet
            return
        }
        val target = webView
        if (target == null) {
            val lastUrl = _snapshot.value.permalink.ifBlank { _snapshot.value.pageUrl }
                .ifBlank { MapCrunchUrlValidator.HOME_URL }
            getOrCreateWebView(lastUrl)
            return
        }
        _error.value = null
        _isLoading.value = true
        _progress.value = 10
        scheduleTimeout()
        val current = target.url
        if (current.isNullOrBlank() || current == "about:blank") {
            target.loadUrl(MapCrunchUrlValidator.HOME_URL)
        } else {
            target.reload()
        }
    }

    fun triggerRandom(isRetry: Boolean = false) {
        val target = webView
        if (target == null) {
            pendingRandomOnFinish = true
            reload()
            return
        }
        if (!isNetworkAvailable()) {
            _error.value = ExplorerError.NoInternet
            return
        }
        if (!isRetry) {
            randomRetryAttempts = 0
        }
        target.evaluateJavascript(MapCrunchScripts.TRIGGER_RANDOM) { raw ->
            when (raw?.trim('"')) {
                "clicked" -> {
                    randomRetryAttempts = 0
                    pendingRandomOnFinish = false
                    _snapshot.value = _snapshot.value.copy(isBusy = true)
                    mainHandler.postDelayed({
                        injectCleanChrome()
                        refreshSnapshot(recordVisit = true)
                    }, 1400L)
                    mainHandler.postDelayed({
                        injectCleanChrome()
                        refreshSnapshot(recordVisit = true)
                    }, 3200L)
                }
                "busy" -> {
                    randomRetryAttempts = 0
                    onFallbackNotice("Finding a new Street View location…")
                }
                "no_pano", "unavailable", "null", null -> {
                    when (randomRetryAttempts) {
                        0 -> {
                            // First miss: page may still be finishing async init — retry silently
                            randomRetryAttempts = 1
                            _snapshot.value = _snapshot.value.copy(isBusy = true)
                            mainHandler.postDelayed({ triggerRandom(isRetry = true) }, 850L)
                        }
                        1 -> {
                            // Second miss: reload fresh MapCrunch home cleanly and auto-trigger random once ready
                            randomRetryAttempts = 2
                            pendingRandomOnFinish = true
                            _snapshot.value = _snapshot.value.copy(isBusy = true)
                            onFallbackNotice("Reloading Street View…")
                            loadUrl(MapCrunchUrlValidator.HOME_URL)
                        }
                        else -> {
                            // Final fallback: reveal raw website controls so user is never trapped on a hidden button
                            randomRetryAttempts = 0
                            pendingRandomOnFinish = false
                            _snapshot.value = _snapshot.value.copy(isBusy = false)
                            revealWebChrome()
                            onFallbackNotice("Showing MapCrunch controls — tap Go! to continue.")
                        }
                    }
                }
                else -> {
                    revealWebChrome()
                    onFallbackNotice("Showing MapCrunch controls — tap Go! to continue.")
                }
            }
        }
    }

    fun goBack(): Boolean {
        val target = webView ?: return false
        if (_customFullscreenView.value != null) {
            hideCustomFullscreenView()
            return true
        }
        if (_snapshot.value.canPrev) {
            target.evaluateJavascript(MapCrunchScripts.TRIGGER_PREV) { raw ->
                if (raw?.trim('"') == "clicked") {
                    mainHandler.postDelayed({ refreshSnapshot(recordVisit = true) }, 900L)
                } else if (target.canGoBack()) {
                    target.goBack()
                }
            }
            return true
        }
        if (target.canGoBack()) {
            target.goBack()
            _canGoBackInWebView.value = target.canGoBack()
            return true
        }
        return false
    }

    fun toggleSiteOptions() {
        webView?.evaluateJavascript(MapCrunchScripts.TOGGLE_SITE_OPTIONS_WITH_OVERLAY) { raw ->
            if (raw?.trim('"') != "clicked") {
                revealWebChrome()
                onFallbackNotice("Showing MapCrunch controls.")
            }
        }
    }

    fun revealWebChrome() {
        _isRawChromeVisible.value = true
        webView?.evaluateJavascript(MapCrunchScripts.REVEAL_WEB_CHROME, null)
    }

    fun restoreCleanChrome() {
        _isRawChromeVisible.value = false
        webView?.evaluateJavascript(MapCrunchScripts.RESTORE_CLEAN_CHROME) {
            injectCleanChrome()
        }
    }

    fun toggleRawChrome(): Boolean {
        return if (_isRawChromeVisible.value) {
            restoreCleanChrome()
            false
        } else {
            revealWebChrome()
            true
        }
    }

    fun reloadAndRevealSiteControls() {
        pendingRevealChromeOnFinish = true
        _isRawChromeVisible.value = true
        reload()
    }

    fun injectCleanChrome() {
        if (_isRawChromeVisible.value) return
        val target = webView ?: return
        val currentUrl = target.url.orEmpty()
        val host = runCatching { Uri.parse(currentUrl).host }.getOrNull()
        if (!MapCrunchUrlValidator.isMapCrunchHost(host)) return
        target.evaluateJavascript(MapCrunchScripts.INJECT_CLEAN_CHROME, null)
    }

    fun setFullscreenChromeOffset(isFullscreen: Boolean) {
        val offsetPx = if (isFullscreen) 18 else 210
        webView?.evaluateJavascript(MapCrunchScripts.setBottomControlOffset(offsetPx), null)
    }

    fun toggleOption(elementId: String) {
        webView?.evaluateJavascript(MapCrunchScripts.toggleOption(elementId)) { raw ->
            if (raw?.trim('"') == "unavailable") {
                onFallbackNotice("Option unavailable right now. Use Site Options inside the page.")
            } else {
                refreshSnapshot()
            }
        }
    }

    fun focusCountryAndExplore(countryCode: String) {
        val target = webView
        if (target == null) {
            onFallbackNotice("Load MapCrunch first to choose a country.")
            return
        }
        if (!isNetworkAvailable()) {
            _error.value = ExplorerError.NoInternet
            return
        }
        target.evaluateJavascript(MapCrunchScripts.focusCountryAndExplore(countryCode)) { raw ->
            when (raw?.trim('"')) {
                "clicked" -> {
                    _snapshot.value = _snapshot.value.copy(isBusy = true)
                    mainHandler.postDelayed({
                        if (!_isRawChromeVisible.value) injectCleanChrome()
                        refreshSnapshot(recordVisit = true)
                    }, 1600L)
                    mainHandler.postDelayed({
                        if (!_isRawChromeVisible.value) injectCleanChrome()
                        refreshSnapshot(recordVisit = true)
                    }, 3400L)
                }
                "selected" -> refreshSnapshot()
                else -> {
                    onFallbackNotice("Country selector unavailable. Opening MapCrunch options.")
                    toggleSiteOptions()
                }
            }
        }
    }

    fun exploreWorldwide() {
        val target = webView ?: return
        if (!isNetworkAvailable()) {
            _error.value = ExplorerError.NoInternet
            return
        }
        target.evaluateJavascript(MapCrunchScripts.SELECT_ALL_AND_EXPLORE) { raw ->
            if (raw?.trim('"') == "clicked") {
                _snapshot.value = _snapshot.value.copy(isBusy = true)
                mainHandler.postDelayed({ refreshSnapshot(recordVisit = true) }, 1500L)
                mainHandler.postDelayed({ refreshSnapshot(recordVisit = true) }, 3200L)
            } else {
                triggerRandom()
            }
        }
    }

    fun refreshSnapshot(recordVisit: Boolean = false) {
        val target = webView ?: return
        val currentUrl = target.url.orEmpty()
        if (currentUrl.isBlank() || currentUrl == "about:blank") return
        val host = runCatching { Uri.parse(currentUrl).host }.getOrNull()
        if (!MapCrunchUrlValidator.isMapCrunchHost(host)) return

        target.evaluateJavascript(MapCrunchScripts.READ_SNAPSHOT) { raw ->
            if (raw.isNullOrBlank() || raw == "null") return@evaluateJavascript
            val parsed = runCatching {
                val jsonText = JSONObject("{\"v\":$raw}").getString("v")
                val obj = JSONObject(jsonText)
                val countries = mutableSetOf<String>()
                val arr = obj.optJSONArray("activeCountries")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val code = arr.optString(i)
                        if (code.isNotBlank()) countries.add(code.lowercase())
                    }
                }
                MapCrunchSnapshot(
                    pageUrl = obj.optString("pageUrl", currentUrl),
                    permalink = MapCrunchUrlValidator.normalizeUrl(obj.optString("permalink")) ?: "",
                    address = obj.optString("address").trim(),
                    isBusy = obj.optBoolean("isBusy", false),
                    canPrev = obj.optBoolean("canPrev", false),
                    canNext = obj.optBoolean("canNext", false),
                    isStealth = obj.optBoolean("isStealth", false),
                    isUrban = obj.optBoolean("isUrban", false),
                    isIndoor = obj.optBoolean("isIndoor", false),
                    activeCountries = countries,
                    controlsReady = obj.optBoolean("controlsReady", false)
                )
            }.getOrNull() ?: return@evaluateJavascript

            val previous = _snapshot.value
            _snapshot.value = parsed
            _canGoBackInWebView.value = target.canGoBack()

            val effectiveUrl = parsed.permalink.ifBlank { parsed.pageUrl }
            val addressChanged = parsed.address.isNotBlank() && parsed.address != previous.address
            val urlChanged = effectiveUrl.isNotBlank() && effectiveUrl != previous.permalink.ifBlank { previous.pageUrl }
            if ((recordVisit || addressChanged || urlChanged) && effectiveUrl.isNotBlank()) {
                onLocationVisited(parsed)
            }
        }
    }

    fun readDetailedMetadata(onResult: (ViewMetadata) -> Unit) {
        val target = webView
        val fallback = snapshot.value.let { snap ->
            ViewMetadata(
                pageUrl = snap.pageUrl,
                permalink = snap.permalink,
                address = snap.address,
                activeCountries = snap.activeCountries,
                isStealth = snap.isStealth,
                isUrban = snap.isUrban,
                isIndoor = snap.isIndoor
            )
        }
        if (target == null) {
            onResult(fallback)
            return
        }
        val currentUrl = target.url.orEmpty()
        val host = runCatching { Uri.parse(currentUrl).host }.getOrNull()
        if (!MapCrunchUrlValidator.isMapCrunchHost(host)) {
            onResult(fallback)
            return
        }

        target.evaluateJavascript(MapCrunchScripts.READ_DETAILED_METADATA) { raw ->
            if (raw.isNullOrBlank() || raw == "null") {
                onResult(fallback)
                return@evaluateJavascript
            }
            val parsed = runCatching {
                val jsonText = JSONObject("{\"v\":$raw}").getString("v")
                val obj = JSONObject(jsonText)
                val countries = mutableSetOf<String>()
                val arr = obj.optJSONArray("activeCountries")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val code = arr.optString(i)
                        if (code.isNotBlank()) countries.add(code.lowercase())
                    }
                }
                fun optNullableDouble(key: String): Double? =
                    if (obj.isNull(key)) null else obj.optDouble(key).takeIf { !it.isNaN() && !it.isInfinite() }

                ViewMetadata(
                    pageUrl = obj.optString("pageUrl", currentUrl),
                    permalink = MapCrunchUrlValidator.normalizeUrl(obj.optString("permalink")) ?: "",
                    address = obj.optString("address").trim(),
                    locationDescription = obj.optString("locationDescription").trim(),
                    latitude = optNullableDouble("latitude"),
                    longitude = optNullableDouble("longitude"),
                    heading = optNullableDouble("heading"),
                    pitch = optNullableDouble("pitch"),
                    zoom = optNullableDouble("zoom"),
                    panoId = obj.optString("panoId").trim(),
                    captureDate = obj.optString("captureDate").trim(),
                    copyright = obj.optString("copyright").trim(),
                    isViewOfTheDay = obj.optBoolean("isViewOfTheDay", false),
                    viewOfTheDayTitle = obj.optString("viewOfTheDayTitle").trim(),
                    viewOfTheDayDate = obj.optString("viewOfTheDayDate").trim(),
                    discoveredBy = obj.optString("discoveredBy").trim(),
                    activeCountries = countries,
                    isStealth = obj.optBoolean("isStealth", false),
                    isUrban = obj.optBoolean("isUrban", false),
                    isIndoor = obj.optBoolean("isIndoor", false)
                )
            }.getOrDefault(fallback)

            onResult(parsed)
        }
    }

    fun startPolling() {
        if (pollingActive) return
        pollingActive = true
        mainHandler.removeCallbacks(snapshotPollRunnable)
        mainHandler.postDelayed(snapshotPollRunnable, 1200L)
    }

    fun stopPolling() {
        pollingActive = false
        mainHandler.removeCallbacks(snapshotPollRunnable)
    }

    fun onResume() {
        webView?.onResume()
        startPolling()
    }

    fun onPause() {
        stopPolling()
        webView?.onPause()
    }

    fun onSaveState(outState: Bundle) {
        val bundle = Bundle()
        webView?.saveState(bundle)
        savedBundle = bundle
        outState.putBundle(STATE_WEBVIEW_BUNDLE, bundle)
    }

    fun onRestoreState(savedInstanceState: Bundle?) {
        savedBundle = savedInstanceState?.getBundle(STATE_WEBVIEW_BUNDLE)
    }

    fun clearBrowsingData() {
        cancelPendingJsDialog()
        hideCustomFullscreenView()
        randomRetryAttempts = 0
        pendingRandomOnFinish = false
        pendingRevealChromeOnFinish = false
        _isRawChromeVisible.value = false
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
            webView?.clearCache(true)
            webView?.clearFormData()
            webView?.clearHistory()
        }
        hasLoadedInitialUrl = false
        savedBundle = null
        _snapshot.value = MapCrunchSnapshot()
        loadUrl(MapCrunchUrlValidator.HOME_URL)
    }

    fun onLowMemory() {
        runCatching { webView?.clearCache(false) }
    }

    fun destroy() {
        cancelTimeout()
        stopPolling()
        mainHandler.removeCallbacksAndMessages(null)
        cancelPendingJsDialog()
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
        _customFullscreenView.value = null
        webView?.let { target ->
            target.stopLoading()
            (target.parent as? ViewGroup)?.removeView(target)
            runCatching { target.destroy() }
        }
        webView = null
        webViewContext.baseContext = appContext
    }

    private fun openExternalLink(uri: Uri) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            onFallbackNotice("No app found to open this external link.")
        }
    }

    private fun scheduleTimeout() {
        cancelTimeout()
        mainHandler.postDelayed(timeoutRunnable, LOAD_TIMEOUT_MS)
    }

    private fun cancelTimeout() {
        mainHandler.removeCallbacks(timeoutRunnable)
    }

    private companion object {
        const val LOAD_TIMEOUT_MS = 25_000L
        const val SNAPSHOT_POLL_INTERVAL_MS = 2_500L
        const val STATE_WEBVIEW_BUNDLE = "earth_explorer_webview_bundle"
    }
}
