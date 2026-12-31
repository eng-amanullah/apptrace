package com.apptrace.feature.mockstudio.model

import kotlinx.serialization.Serializable

/** Scenario profile pairing a mock site with simulated status/latency/offline behavior. */
@Serializable
data class MockSiteScenario(
    val id: String,
    val name: String,
    val description: String,
    val defaultStatusCode: Int = 200,
    val delayMs: Long = 0L,
    val simulateOffline: Boolean = false,
    val active: Boolean = false,
)
