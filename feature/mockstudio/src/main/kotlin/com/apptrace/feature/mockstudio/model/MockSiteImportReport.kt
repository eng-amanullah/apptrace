package com.apptrace.feature.mockstudio.model

import kotlinx.serialization.Serializable

/** Detailed diagnostic report emitted after a ZIP or URL import attempt. */
@Serializable
data class MockSiteImportReport(
    val source: String,
    val entryFile: String = "",
    val importedFiles: List<String> = emptyList(),
    val skippedFiles: List<String> = emptyList(),
    val missingReferences: List<String> = emptyList(),
    val spaHints: List<String> = emptyList(),
    val limitations: List<String> = emptyList(),
    val totalBytes: Long = 0L,
    val succeeded: Boolean = true,
    val errorMessage: String? = null,
)
