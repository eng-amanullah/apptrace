package com.apptrace.interfaces.simple.navigation

import com.apptrace.feature.inspector.navigation.InspectorRoute

/**
 * Interface-local routes scoped strictly to `:interfaces:simple`.
 * Handled inside [com.apptrace.interfaces.simple.SimpleInspectorInterfacePlugin] so adding or
 * removing the Simple interface never requires modifying shared route definitions.
 */
data class SimpleCurlRunnerRoute(
    val initialCommand: String = "",
) : InspectorRoute

data object SimpleLogsRoute : InspectorRoute

data object SimpleLeaksRoute : InspectorRoute

data object SimplePerformanceRoute : InspectorRoute

data object SimpleFeatureFlagsRoute : InspectorRoute

data class SimpleStorageBrowserRoute(
    val initialTab: Int = 0,
) : InspectorRoute
