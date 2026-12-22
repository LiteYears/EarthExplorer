package com.earthexplorer.app.domain.model

sealed class ExplorerError(
    val title: String,
    val message: String,
    val canOpenSiteControls: Boolean = false
) {
    data object NoInternet : ExplorerError(
        title = "No internet connection",
        message = "Reconnect to Wi-Fi or mobile data to load Street View panoramas."
    )

    data object WebsiteUnavailable : ExplorerError(
        title = "MapCrunch unavailable",
        message = "The exploration service could not be reached right now. Please try again shortly."
    )

    data object LoadTimeout : ExplorerError(
        title = "Connection timed out",
        message = "Street View took too long to respond. Retry to reload the scene."
    )

    data class PageLoadFailed(val detail: String) : ExplorerError(
        title = "Unable to load view",
        message = detail.ifBlank { "A page loading error occurred. Try reloading." }
    )

    data class InitFailed(val detail: String) : ExplorerError(
        title = "WebView unavailable",
        message = detail.ifBlank { "Android System WebView could not initialize on this device." }
    )

    data object RendererTerminated : ExplorerError(
        title = "Display paused",
        message = "System memory ran low and paused the Street View renderer. Tap retry to restore."
    )

    data object ActionUnsupported : ExplorerError(
        title = "Control unavailable",
        message = "Use MapCrunch's own controls inside the page to trigger this action.",
        canOpenSiteControls = true
    )
}

data class MapCrunchSnapshot(
    val pageUrl: String = "",
    val permalink: String = "",
    val address: String = "",
    val isBusy: Boolean = false,
    val canPrev: Boolean = false,
    val canNext: Boolean = false,
    val isStealth: Boolean = false,
    val isUrban: Boolean = false,
    val isIndoor: Boolean = false,
    val activeCountries: Set<String> = emptySet(),
    val controlsReady: Boolean = false
)

data class JsDialogRequest(
    val id: Long,
    val message: String,
    val isConfirm: Boolean
)
