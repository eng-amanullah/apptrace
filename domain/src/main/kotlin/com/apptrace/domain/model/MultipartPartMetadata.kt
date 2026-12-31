package com.apptrace.domain.model

import kotlinx.serialization.Serializable

/** Lightweight metadata extracted from a single part of a multipart HTTP request. */
@Serializable
data class MultipartPartMetadata(
    val fieldName: String? = null,
    val filename: String? = null,
    val contentType: String? = null,
    val sizeBytes: Long = 0L,
)
