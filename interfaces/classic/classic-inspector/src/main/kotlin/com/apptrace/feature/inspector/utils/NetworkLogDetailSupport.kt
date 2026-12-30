package com.apptrace.feature.inspector.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import com.apptrace.core.common.extensions.redactKeysCaseInsensitive
import com.apptrace.core.common.utils.UrlUtils
import com.apptrace.domain.model.NetworkLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Shared network detail hydration, header redaction, and off-main-thread export helpers
 * reused by both Classic and Simple request detail screens.
 */
data class HydratedNetworkLog(
    val log: NetworkLog,
    val isLoadingBodies: Boolean,
)

/** Hydrates lazy-loaded request/response bodies off-screen and tracks loading shimmer state. */
@Suppress("ProduceStateDoesNotAssignValue")
@Composable
fun rememberHydratedNetworkLog(
    log: NetworkLog,
    loadBodies: (suspend (NetworkLog) -> NetworkLog)?,
): HydratedNetworkLog {
    val needsHydration = loadBodies != null && (log.requestBody == null || log.responseBody == null)
    val state by produceState(
        initialValue = HydratedNetworkLog(log = log, isLoadingBodies = needsHydration),
        key1 = log.id,
        key2 = log.requestBody?.length,
        key3 = log.responseBody?.length,
    ) {
        value = if (loadBodies != null && (log.requestBody == null || log.responseBody == null)) {
            HydratedNetworkLog(log = loadBodies(log), isLoadingBodies = false)
        } else {
            HydratedNetworkLog(log = log, isLoadingBodies = false)
        }
    }
    return state
}

/** Applies configured case-insensitive header redaction rules to [log]. */
fun redactNetworkLogHeaders(
    log: NetworkLog,
    redactSensitiveHeaders: Boolean,
    redactedHeaders: Set<String>,
): NetworkLog = if (redactSensitiveHeaders && redactedHeaders.isNotEmpty()) {
    log.copy(
        requestHeaders = log.requestHeaders.redactKeysCaseInsensitive(
            keysToRedact = redactedHeaders,
        ),
        responseHeaders = log.responseHeaders.redactKeysCaseInsensitive(
            keysToRedact = redactedHeaders,
        ),
    )
} else {
    log
}

/** Remembers a header-redacted copy of [log] using the configured redaction set. */
@Composable
fun rememberRedactedNetworkLog(
    log: NetworkLog,
    redactSensitiveHeaders: Boolean,
    redactedHeaders: Set<String>,
): NetworkLog = remember(
    key1 = log,
    key2 = redactSensitiveHeaders,
    key3 = redactedHeaders,
) {
    redactNetworkLogHeaders(
        log = log,
        redactSensitiveHeaders = redactSensitiveHeaders,
        redactedHeaders = redactedHeaders,
    )
}

/** Returns the endpoint path without query parameters, matching Classic mock matching rules. */
fun stripEndpointQuery(log: NetworkLog): String = UrlUtils.stripQuery(path = log.path)

/** Formats full request/response share text off the main thread. */
suspend fun buildNetworkShareText(log: NetworkLog): String = withContext(context = Dispatchers.Default) {
    log.toShareText()
}

/** Formats a cURL snippet off the main thread so multi-MB bodies never stall the UI thread. */
suspend fun buildNetworkCurlText(log: NetworkLog): String = withContext(context = Dispatchers.Default) {
    log.toCurl()
}
