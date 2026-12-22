package com.earthexplorer.app.domain.model

data class AppSettings(
    val amoledTheme: Boolean = true,
    val landscapeExploration: Boolean = false,
    val startFullscreen: Boolean = false,
    val keepScreenAwake: Boolean = true,
    val soundFeedback: Boolean = false,
    val hapticFeedback: Boolean = true
)
