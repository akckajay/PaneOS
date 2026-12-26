package com.paneos.app.apps

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize

/**
 * Contract implemented by every PaneOS application.
 */
interface PaneApp {
    val id: String
    val title: String
    val icon: @Composable () -> Unit
    val defaultSize: DpSize
    val minimumSize: DpSize
    val content: @Composable (windowId: String) -> Unit
}
