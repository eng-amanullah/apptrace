package com.apptrace.interfaces.simple.util

/**
 * Interface-local constants scoped strictly to the AppTrace Simple module so shared
 * modules stay completely unaware of individual inspector interfaces.
 */
object SimpleConstants {
    const val TAB_LIVE = 0
    const val TAB_TOOLS = 1
    const val TAB_SETTINGS = 2

    const val NAV_BOTTOM = 0
    const val NAV_TOP = 1

    const val STORAGE_TAB_PREFS = 0
    const val STORAGE_TAB_SQLITE = 1

    const val DEFAULT_MOCK_RESPONSE = "{\"mocked\":true,\"status\":\"ok\"}"
    const val PREFS_NAME = "apptrace_simple_prefs"
    const val KEY_NAV_MODE = "nav_mode"
    const val KEY_ENV_PRESET = "api_env_preset"

    val MOCK_STATUS_PRESETS: List<Int> = listOf(200, 400, 404, 500)
    val MOCK_DELAY_PRESETS_MS: List<Long> = listOf(0L, 500L, 2_000L)
    val ENV_PRESETS: List<String> = listOf("Staging", "Prod", "Local")
}
