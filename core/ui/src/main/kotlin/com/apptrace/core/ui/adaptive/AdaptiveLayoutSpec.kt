package com.apptrace.core.ui.adaptive

/** Primary navigation mode based on available screen real estate. */
enum class AppTraceNavigationMode {
    /** Compact bottom bar (< 600dp). */
    BOTTOM_BAR,

    /** Compact side rail for medium screens / foldables (600–839dp). */
    NAVIGATION_RAIL,

    /** Full persistent sidebar for expanded/large displays (>= 840dp). */
    PERSISTENT_SIDEBAR,
}

/** Multi-pane inspector display mode. */
enum class AppTraceInspectorLayoutMode {
    /** Single full-screen pane with backstack navigation (Compact). */
    SINGLE_PANE,

    /** Dual pane: List (40%) + Detail (60%) side-by-side (Medium/Expanded). */
    DUAL_PANE,

    /** Multi pane: List (30%) + Detail (45%) + Preview/Console (25%) (Large). */
    MULTI_PANE,
}

/** Resolves navigation mode from [AppTraceWindowWidthClass]. */
fun navigationModeFor(widthClass: AppTraceWindowWidthClass): AppTraceNavigationMode = when (widthClass) {
    AppTraceWindowWidthClass.COMPACT -> AppTraceNavigationMode.BOTTOM_BAR
    AppTraceWindowWidthClass.MEDIUM -> AppTraceNavigationMode.NAVIGATION_RAIL
    AppTraceWindowWidthClass.EXPANDED, AppTraceWindowWidthClass.LARGE -> AppTraceNavigationMode.PERSISTENT_SIDEBAR
}

/** Resolves inspector layout mode from [AppTraceWindowWidthClass]. */
fun inspectorLayoutModeFor(widthClass: AppTraceWindowWidthClass): AppTraceInspectorLayoutMode = when (widthClass) {
    AppTraceWindowWidthClass.COMPACT -> AppTraceInspectorLayoutMode.SINGLE_PANE
    AppTraceWindowWidthClass.MEDIUM, AppTraceWindowWidthClass.EXPANDED -> AppTraceInspectorLayoutMode.DUAL_PANE
    AppTraceWindowWidthClass.LARGE -> AppTraceInspectorLayoutMode.MULTI_PANE
}
