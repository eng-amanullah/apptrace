package com.apptrace.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.apptrace.core.ui.R

/**
 * Returns a localized summary string for a parsed [CompactJsonTreeIndex] root node
 * (e.g. "3 keys", "1 object", "4 items"), or `null` when [index] is null or empty.
 */
@Composable
fun rememberCompactJsonSummary(index: CompactJsonTreeIndex?): String? {
    if (index == null || index.nodeCount <= 0) return null
    val isRootObj = index.isObject(index = 0)
    val rootCount = index.childCount(index = 0)
    val isRootObjArray = !isRootObj && index.isObjectArray(index = 0)
    return when {
        isRootObj && rootCount == 1 -> stringResource(id = R.string.apptrace_json_key_singular)
        isRootObj -> stringResource(id = R.string.apptrace_db_keys_count, rootCount)
        isRootObjArray && rootCount == 1 -> stringResource(id = R.string.apptrace_json_object_singular)
        isRootObjArray -> stringResource(id = R.string.apptrace_json_objects_count, rootCount)
        rootCount == 1 -> stringResource(id = R.string.apptrace_json_item_singular)
        else -> stringResource(id = R.string.apptrace_db_items_count, rootCount)
    }
}
