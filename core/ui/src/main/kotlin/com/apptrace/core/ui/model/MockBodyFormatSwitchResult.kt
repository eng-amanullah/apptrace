package com.apptrace.core.ui.model

/** Result of switching between mock response body formats in a mock editor. */
data class MockBodyFormatSwitchResult(
    val format: MockBodyFormat,
    val body: String,
    val status: String,
    val lastJsonBody: String,
    val lastNonEmptyStatus: String,
)
