package com.apptrace.feature.inspector.model

import androidx.compose.ui.graphics.vector.ImageVector

/** Item data representation in the Device Studio "More Tools" sheet. */
internal data class StudioMoreToolItem(
    val key: String,
    val label: String,
    val description: String,
    val icon: ImageVector,
    val selected: Boolean = false,
)
