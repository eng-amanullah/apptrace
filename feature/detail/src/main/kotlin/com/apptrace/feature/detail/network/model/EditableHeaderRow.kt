package com.apptrace.feature.detail.network.model

/** Data holder for an editable header key/value pair in Network Replay. */
internal data class EditableHeaderRow(
    val id: Long,
    var key: String,
    var value: String,
)
