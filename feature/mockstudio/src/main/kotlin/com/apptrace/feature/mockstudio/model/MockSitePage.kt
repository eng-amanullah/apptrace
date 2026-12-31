package com.apptrace.feature.mockstudio.model

import kotlinx.serialization.Serializable

/** Single page/route within a [MockSiteProject]. */
@Serializable
data class MockSitePage(
    val id: String,
    val routePath: String,
    val title: String,
    val components: List<MockSiteComponent> = emptyList(),
)
