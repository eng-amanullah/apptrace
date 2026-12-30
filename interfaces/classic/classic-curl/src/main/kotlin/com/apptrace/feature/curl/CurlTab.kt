package com.apptrace.feature.curl

import androidx.compose.runtime.Composable
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.curl.ui.CurlScreen
import com.apptrace.feature.inspector.mvi.InspectorIntent

/** Entry point for the dedicated cURL bottom tab module (`:feature:curl`). */
@Composable
fun CurlTab(
    palette: AppTracePalette,
    groupSavedCurls: Boolean = false,
    initialTabIndex: Int = 0,
    searchQuery: String = "",
    pendingCurlCommand: String? = null,
    onTabChanged: (Int) -> Unit = {},
    onCurlCommandConsumed: () -> Unit = {},
    onIntent: (InspectorIntent) -> Unit = {},
) {
    CurlScreen(
        palette = palette,
        groupSavedCurls = groupSavedCurls,
        initialTabIndex = initialTabIndex,
        searchQuery = searchQuery,
        pendingCurlCommand = pendingCurlCommand,
        onTabChanged = onTabChanged,
        onCurlCommandConsumed = onCurlCommandConsumed,
        onIntent = onIntent,
    )
}
