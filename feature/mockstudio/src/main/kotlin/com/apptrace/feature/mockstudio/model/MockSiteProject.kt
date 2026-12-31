package com.apptrace.feature.mockstudio.model

import com.apptrace.core.common.constants.AppTraceConstants
import kotlinx.serialization.Serializable

/** Complete configuration and content metadata for a local mock website project. */
@Serializable
data class MockSiteProject(
    val id: String,
    val name: String,
    val sourceType: MockSiteSourceType,
    val entryFile: String = AppTraceConstants.MOCK_STUDIO_DEFAULT_ENTRY_FILE,
    val originMode: MockSiteOriginMode = MockSiteOriginMode.VIRTUAL_HTTPS_ASSET_LOADER,
    val spaFallbackEnabled: Boolean = true,
    val blockExternalNetwork: Boolean = false,
    val pages: List<MockSitePage> = emptyList(),
    val scenarios: List<MockSiteScenario> = emptyList(),
    val sourceUrl: String = "",
    val lastImportReport: MockSiteImportReport? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)
