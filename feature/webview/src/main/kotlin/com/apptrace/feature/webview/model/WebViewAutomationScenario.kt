package com.apptrace.feature.webview.model

import kotlinx.serialization.Serializable

/** Supported verification step types in [WebViewAutomationScenario]. */
@Serializable
enum class WebViewAutomationStepType {
    NAVIGATE,
    EVAL_JS,
    ASSERT_URL_CONTAINS,
    ASSERT_TITLE_CONTAINS,
    ASSERT_NO_CONSOLE_ERRORS,
    ASSERT_MOCK_HIT,
}

/** Single step executed by [com.apptrace.feature.webview.engine.WebViewAutomationRunner]. */
@Serializable
data class WebViewAutomationStep(
    val id: String,
    val type: WebViewAutomationStepType,
    val target: String,
    val expected: String = "",
)

/** Repeatable test scenario bound to a WebView session. */
@Serializable
data class WebViewAutomationScenario(
    val id: String,
    val name: String,
    val description: String,
    val steps: List<WebViewAutomationStep>,
)
