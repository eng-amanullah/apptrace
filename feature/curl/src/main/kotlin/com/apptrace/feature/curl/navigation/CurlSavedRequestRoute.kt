package com.apptrace.feature.curl.navigation

import com.apptrace.feature.inspector.navigation.InspectorRoute

data class CurlSavedRequestRoute(
    val id: Long,
    val command: String,
    val state: String,
    val updatedAtMillis: Long,
) : InspectorRoute
