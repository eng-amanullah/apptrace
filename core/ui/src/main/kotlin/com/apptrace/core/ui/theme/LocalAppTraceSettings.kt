package com.apptrace.core.ui.theme

import androidx.compose.runtime.compositionLocalOf
import com.apptrace.domain.model.AppTraceSettings

/**
 * Provides live [AppTraceSettings] across the entire Device Studio UI tree.
 */
val LocalAppTraceSettings = compositionLocalOf { AppTraceSettings() }
