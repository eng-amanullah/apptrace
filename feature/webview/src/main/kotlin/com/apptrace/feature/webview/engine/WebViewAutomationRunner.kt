package com.apptrace.feature.webview.engine

import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.feature.webview.model.WebViewAutomationResult
import com.apptrace.feature.webview.model.WebViewAutomationScenario
import com.apptrace.feature.webview.model.WebViewAutomationStep
import com.apptrace.feature.webview.model.WebViewAutomationStepResult
import com.apptrace.feature.webview.model.WebViewAutomationStepType
import com.apptrace.feature.webview.model.WebViewConsoleEntry
import com.apptrace.feature.webview.model.WebViewConsoleLevel
import com.apptrace.feature.webview.model.WebViewMockExecution
import com.apptrace.feature.webview.model.WebViewSession

/**
 * Deterministic assertion runner executing [WebViewAutomationScenario] checks against
 * captured session telemetry (plus optional live actions when a WebView is attached).
 */
object WebViewAutomationRunner {

    fun defaultScenarios(): List<WebViewAutomationScenario> = listOf(
        WebViewAutomationScenario(
            id = "sc_health_check",
            name = "Session Health & Console Check",
            description = "Verifies current URL is non-empty and no console errors occurred.",
            steps = listOf(
                WebViewAutomationStep(
                    id = "s1",
                    type = WebViewAutomationStepType.ASSERT_URL_CONTAINS,
                    target = "http",
                ),
                WebViewAutomationStep(
                    id = "s2",
                    type = WebViewAutomationStepType.ASSERT_NO_CONSOLE_ERRORS,
                    target = "",
                ),
            ),
        ),
        WebViewAutomationScenario(
            id = "sc_mock_verify",
            name = "Mock Interception Verification",
            description = "Confirms at least one WebView request matched an active mock rule.",
            steps = listOf(
                WebViewAutomationStep(
                    id = "s1",
                    type = WebViewAutomationStepType.ASSERT_MOCK_HIT,
                    target = "",
                ),
            ),
        ),
    )

    fun evaluate(
        scenario: WebViewAutomationScenario,
        session: WebViewSession,
        consoleEntries: List<WebViewConsoleEntry>,
        mockHistory: List<WebViewMockExecution>,
        onNavigate: ((String) -> Unit)? = null,
        onEvalJs: ((String) -> Unit)? = null,
    ): WebViewAutomationResult {
        val start = System.currentTimeMillis()
        val sessionConsole = consoleEntries.filter { it.sessionId == session.id }
        val sessionMocks = mockHistory.filter { it.sessionId == session.id }

        val stepResults = scenario.steps.map { step ->
            when (step.type) {
                WebViewAutomationStepType.NAVIGATE -> {
                    if (onNavigate != null && step.target.isNotBlank()) {
                        onNavigate(step.target)
                        WebViewAutomationStepResult(step.id, "Navigate ${step.target}", true, "Navigation triggered")
                    } else {
                        WebViewAutomationStepResult(step.id, "Navigate ${step.target}", false, "No live WebView attached")
                    }
                }
                WebViewAutomationStepType.EVAL_JS -> {
                    if (onEvalJs != null && step.target.isNotBlank()) {
                        onEvalJs(step.target)
                        WebViewAutomationStepResult(step.id, "Evaluate JS", true, "Dispatched script")
                    } else {
                        WebViewAutomationStepResult(step.id, "Evaluate JS", false, "No live WebView attached")
                    }
                }
                WebViewAutomationStepType.ASSERT_URL_CONTAINS -> {
                    val ok = session.currentUrl.containsIgnoreCase(other = step.target)
                    WebViewAutomationStepResult(
                        stepId = step.id,
                        stepLabel = "URL contains '${step.target}'",
                        passed = ok,
                        detail = if (ok) "Matched ${session.currentUrl}" else "Current URL: ${session.currentUrl.ifBlank { "(empty)" }}",
                    )
                }
                WebViewAutomationStepType.ASSERT_TITLE_CONTAINS -> {
                    val ok = session.title.containsIgnoreCase(other = step.target)
                    WebViewAutomationStepResult(
                        stepId = step.id,
                        stepLabel = "Title contains '${step.target}'",
                        passed = ok,
                        detail = if (ok) "Matched ${session.title}" else "Current title: ${session.title.ifBlank { "(empty)" }}",
                    )
                }
                WebViewAutomationStepType.ASSERT_NO_CONSOLE_ERRORS -> {
                    val errors = sessionConsole.filter { it.level == WebViewConsoleLevel.ERROR }
                    val ok = errors.isEmpty()
                    WebViewAutomationStepResult(
                        stepId = step.id,
                        stepLabel = "No console errors",
                        passed = ok,
                        detail = if (ok) {
                            "0 console errors"
                        } else {
                            "${errors.size} error(s): ${errors.firstOrNull()?.message.orEmpty().take(80)}"
                        },
                    )
                }
                WebViewAutomationStepType.ASSERT_MOCK_HIT -> {
                    val hits = if (step.target.isBlank()) {
                        sessionMocks
                    } else {
                        sessionMocks.filter { it.url.containsIgnoreCase(other = step.target) }
                    }
                    val ok = hits.isNotEmpty()
                    WebViewAutomationStepResult(
                        stepId = step.id,
                        stepLabel = "Mock rule hit${if (step.target.isNotBlank()) " (${step.target})" else ""}",
                        passed = ok,
                        detail = if (ok) "${hits.size} matching mock hit(s)" else "0 mock hits recorded",
                    )
                }
            }
        }

        val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(0L)
        return WebViewAutomationResult(
            scenarioId = scenario.id,
            scenarioName = scenario.name,
            sessionId = session.id,
            passed = stepResults.all { it.passed },
            durationMs = elapsed,
            stepResults = stepResults,
        )
    }
}
