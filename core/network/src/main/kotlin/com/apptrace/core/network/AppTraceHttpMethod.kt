package com.apptrace.core.network

import java.util.Locale

/**
 * AppTrace-owned HTTP method rules replacing internal `okhttp3.internal.http.HttpMethod`
 * to maintain stability across OkHttp versions.
 */
object AppTraceHttpMethod {
    fun permitsRequestBody(method: String): Boolean {
        val m = method.uppercase(Locale.US)
        return m != "GET" && m != "HEAD"
    }

    fun requiresRequestBody(method: String): Boolean {
        val m = method.uppercase(Locale.US)
        return m == "POST" || m == "PUT" || m == "PATCH" || m == "PROPPATCH" || m == "REPORT"
    }

    fun isStateChanging(method: String): Boolean {
        val m = method.uppercase(Locale.US)
        return m == "POST" || m == "PUT" || m == "PATCH" || m == "DELETE"
    }
}
