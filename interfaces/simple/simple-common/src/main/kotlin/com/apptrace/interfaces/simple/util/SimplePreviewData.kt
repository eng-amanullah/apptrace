package com.apptrace.interfaces.simple.util

import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType

/**
 * Deterministic preview fixtures for AppTrace Simple composables and screens.
 */
object SimplePreviewData {
    val nowMs: Long = System.currentTimeMillis()

    val timeoutLog = NetworkLog(
        id = "log_timeout",
        method = "POST",
        url = "https://api.shop.io/v2/payments/confirm",
        requestTimeMillis = nowMs - 8_000L,
        responseTimeMillis = nowMs - 6_580L,
        durationMs = 1_420L,
        statusCode = 504,
        statusMessage = "Timeout",
        requestHeaders = mapOf("content-type" to "application/json", "authorization" to "Bearer ••••••"),
        responseHeaders = mapOf(
            "content-type" to "application/json",
            "x-request-id" to "req_7190ab",
            "cf-ray" to "8f12c091a-SIN",
            "cache-control" to "no-store",
        ),
        requestBody = "{\n  \"order_id\": \"ord_44291\",\n  \"amount\": 4900,\n  \"currency\": \"USD\"\n}",
        responseBody = "{\n  \"error\": \"gateway_timeout\",\n  \"message\": \"Upstream Stripe node did not respond within 1400ms\",\n  \"retryable\": true,\n  \"trace_id\": \"tr_88a91c02\"\n}",
        requestSizeBytes = 640L,
        responseSizeBytes = 1_820L,
        contentType = "application/json",
    )

    val okLog = NetworkLog(
        id = "log_ok",
        method = "GET",
        url = "https://api.shop.io/v2/user/profile",
        requestTimeMillis = nowMs - 20_000L,
        responseTimeMillis = nowMs - 19_916L,
        durationMs = 84L,
        statusCode = 200,
        statusMessage = "OK",
        responseBody = "{ \"id\": \"usr_9821\", \"tier\": \"pro\" }",
        responseSizeBytes = 420L,
        contentType = "application/json",
    )

    val crashEvent = TraceEvent(
        id = "ev_crash",
        type = TraceEventType.CRASH,
        title = "NullPointerException",
        subtitle = "CartFragment.kt:142",
        meta = "Crash",
        timestampMillis = nowMs - 12_000L,
        details = "Attempt to invoke virtual method 'getPrice()' on a null object reference",
    )

    val analyticsEvent = TraceEvent(
        id = "ev_mixpanel",
        type = TraceEventType.EVENT,
        title = "checkout_started",
        subtitle = "cart_total: 49.00 · currency: \"USD\" · items: 2",
        meta = "Mixpanel",
        timestampMillis = nowMs - 28_000L,
    )

    val logs = listOf(timeoutLog, okLog)
    val events = listOf(crashEvent, analyticsEvent)

    val mockRules = listOf(
        MockRule(
            id = "mock_1",
            method = "POST",
            pathPattern = "/v2/payments/confirm",
            statusCode = 200,
            enabled = true,
        ),
        MockRule(
            id = "mock_2",
            method = "GET",
            pathPattern = "/v2/promo/banner",
            statusCode = 404,
            enabled = false,
        ),
    )

    val dbTables = listOf(
        DbTable(
            name = "app_prefs",
            type = DbStoreType.SHARED_PREFS,
            rows = List(size = 14) { idx -> mapOf("key" to "pref_$idx", "value" to "val_$idx") },
            updatedAtMillis = nowMs - 30_000L,
        ),
        DbTable(
            name = "orders",
            type = DbStoreType.SQLITE,
            rows = List(size = 24) { idx -> mapOf("id" to "$idx") },
            updatedAtMillis = nowMs - 60_000L,
        ),
        DbTable(
            name = "users",
            type = DbStoreType.ROOM,
            rows = List(size = 8) { idx -> mapOf("id" to "$idx") },
            updatedAtMillis = nowMs - 90_000L,
        ),
    )
}
