package com.apptrace.feature.detail.network.util

import com.apptrace.core.common.extensions.countMatchesIgnoreCase
import com.apptrace.domain.model.NetworkLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pure calculation helper that counts search query occurrences across request, response, and headers.
 */
internal object NetworkDetailSearchCounter {

    suspend fun countMatches(
        log: NetworkLog,
        currentTabIndex: Int,
        trimmedQuery: String,
        activeVisibleCharCap: Int,
    ): Int = withContext(context = Dispatchers.Default) {
        if (trimmedQuery.isEmpty()) return@withContext 0

        val compactQuery = trimmedQuery.replace(regex = Regex(pattern = "\\s*:\\s*"), replacement = ":")

        fun String.countFlexible(): Int {
            val exact = countMatchesIgnoreCase(query = trimmedQuery)
            if (exact > 0 || compactQuery == trimmedQuery) return exact
            return countMatchesIgnoreCase(query = compactQuery)
        }

        fun String?.scoped(): String {
            if (this.isNullOrEmpty()) return ""
            return if (length > activeVisibleCharCap) {
                substring(startIndex = 0, endIndex = activeVisibleCharCap)
            } else {
                this
            }
        }

        when (currentTabIndex) {
            1 -> {
                var total = 0
                log.requestHeaders.forEach { (k, v) ->
                    total += k.countFlexible()
                    total += v.countFlexible()
                }
                total += log.requestBody.scoped().countFlexible()
                total
            }

            2 -> {
                var total = 0
                log.responseHeaders.forEach { (k, v) ->
                    total += k.countFlexible()
                    total += v.countFlexible()
                }
                total += log.responseBody.scoped().countFlexible()
                total += log.error?.countFlexible() ?: 0
                total
            }

            else -> {
                var total = 0
                total += log.method.countFlexible()
                total += log.url.countFlexible()
                total += log.statusCode?.toString()?.countFlexible() ?: 0
                total += log.statusMessage?.countFlexible() ?: 0
                log.requestHeaders.forEach { (k, v) ->
                    total += k.countFlexible()
                    total += v.countFlexible()
                }
                log.responseHeaders.forEach { (k, v) ->
                    total += k.countFlexible()
                    total += v.countFlexible()
                }
                total += log.requestBody.scoped().countFlexible()
                total += log.responseBody.scoped().countFlexible()
                total += log.error?.countFlexible() ?: 0
                total
            }
        }
    }
}
