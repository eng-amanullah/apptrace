package com.apptrace.core.ui.common

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.snapshots.SnapshotStateMap

/**
 * Saver for keyed expansion state that must survive tab changes and navigation.
 */
object SaveableBooleanMap {
    val saver: Saver<SnapshotStateMap<String, Boolean>, HashMap<String, Boolean>> = Saver(
        save = { state -> HashMap(state) },
        restore = { saved -> mutableStateMapOf<String, Boolean>().apply { putAll(saved) } },
    )
}
