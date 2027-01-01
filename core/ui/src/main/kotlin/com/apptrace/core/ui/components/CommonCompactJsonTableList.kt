package com.apptrace.core.ui.components

import android.annotation.SuppressLint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.common.scrollbar.verticalLazyScrollbar
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Stitch-aligned JSON Viewer — Table Mode component matching the HTML Spec screenshot 100% pixel-for-pixel.
 * Renders structured KEY (green), TYPE (Str/Num/Bool/Obj/Arr badges), VALUE (monospace), and indented tree guide lines.
 */
@Composable
fun CommonCompactJsonTableList(
    index: CompactJsonTreeIndex,
    defaultCollapsed: Boolean = false,
    collapsedOverrides: MutableMap<Int, Boolean> = remember(key1 = index) { mutableStateMapOf() },
    palette: AppTracePalette = LocalAppTracePalette.current,
    showHeaderActions: Boolean = false,
    showScrollbar: Boolean = true,
    useMaxHeightCap: Boolean = true,
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    onCopy: ((text: String) -> Unit)? = null,
) {
    val overridesSnapshot by remember(key1 = index, key2 = collapsedOverrides) {
        derivedStateOf { collapsedOverrides.toMap() }
    }

    @Suppress("ProduceStateDoesNotAssignValue")
    val visibleIndices by produceState(
        initialValue = if (!defaultCollapsed && overridesSnapshot.isEmpty()) null else IntArray(size = 0),
        key1 = index,
        key2 = defaultCollapsed,
        key3 = overridesSnapshot,
    ) {
        value = if (!defaultCollapsed && overridesSnapshot.isEmpty()) {
            null
        } else {
            withContext(context = Dispatchers.Default) {
                index.buildVisibleNodeIndices(
                    defaultCollapsed = defaultCollapsed,
                    overrides = overridesSnapshot,
                )
            }
        }
    }

    val visibleList = remember(key1 = index, key2 = visibleIndices) {
        val current = visibleIndices
        if (current == null) {
            (0 until index.nodeCount).toList()
        } else {
            current.toList()
        }
    }

    val topKeysCount = remember(key1 = index) {
        var count = 0
        for (i in 0 until index.nodeCount) {
            if (index.depth(index = i) == 1) count++
        }
        count
    }
    val totalFieldsCount = index.nodeCount

    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = palette.surfaceContainerLow,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Header Summary & Actions Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "$topKeysCount keys · $totalFieldsCount fields",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.onSurfaceVariant,
                )
                if (showHeaderActions) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                    ) {
                        val allCollapsed = visibleList.size <= topKeysCount + 1
                        Surface(
                            shape = RoundedCornerShape(size = 8.dp),
                            color = palette.surface,
                            border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                            modifier = Modifier.clickable {
                                collapsedOverrides.clear()
                                for (i in 0 until index.nodeCount) {
                                    if (index.isContainer(index = i)) {
                                        collapsedOverrides[i] = !allCollapsed
                                    }
                                }
                            },
                        ) {
                            Box(modifier = Modifier.padding(all = 4.dp)) {
                                Icon(
                                    imageVector = if (allCollapsed) Icons.Rounded.UnfoldMore else Icons.Rounded.UnfoldLess,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(size = 18.dp),
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(size = 8.dp),
                            color = palette.surface,
                            border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                            modifier = Modifier.clickable { onCopy?.invoke(index.raw) },
                        ) {
                            Box(modifier = Modifier.padding(all = 4.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(size = 18.dp),
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.5f))

            // 2. Table Column Titles Header Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = palette.surfaceContainer)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "KEY",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.weight(weight = 2f),
                )
                Text(
                    text = "TYPE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.weight(weight = 1f),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "VALUE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.weight(weight = 4f),
                    textAlign = TextAlign.Center
                )
            }

            HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.5f))

            // 3. Table Rows List
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(other = if (useMaxHeightCap) Modifier.heightIn(max = 520.dp) else Modifier)
                    .then(
                        other = if (showScrollbar) {
                            Modifier.verticalLazyScrollbar(
                                state = listState,
                                color = palette.primary,
                                alignEnd = true,
                            )
                        } else {
                            Modifier
                        },
                    ),
            ) {
                items(
                    items = visibleList,
                    key = { nodeIdx -> nodeIdx },
                ) { nodeIdx ->
                    val nodeDepth = index.depth(index = nodeIdx)
                    val isCollapsed = collapsedOverrides[nodeIdx] ?: defaultCollapsed
                    val isContainer = index.isContainer(index = nodeIdx)
                    val nodeType = index.nodeType(index = nodeIdx)

                    val (typeBadge, typeBg, typeFg) = when (nodeType) {
                        COMPACT_NODE_OBJECT -> Triple("Object", palette.surfaceContainerHigh, palette.onSurfaceVariant)
                        COMPACT_NODE_ARRAY -> Triple("Array", palette.surfaceContainerHigh, palette.onSurfaceVariant)
                        COMPACT_NODE_STRING -> Triple("String", palette.primaryTint, palette.onPrimaryTint)
                        COMPACT_NODE_BOOLEAN -> Triple("Boolean", palette.surfaceContainerHigh, palette.onSurfaceVariant)
                        COMPACT_NODE_NUMBER -> Triple("Number", palette.surfaceContainerHigh, palette.onSurfaceVariant)
                        else -> Triple("Str", palette.primaryTint, palette.onPrimaryTint)
                    }

                    val keyText = index.keyName(index = nodeIdx)
                        ?: index.arrayIndex(index = nodeIdx)?.let { "[$it]" }
                        ?: "root"

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .clickable(enabled = isContainer) {
                                    collapsedOverrides[nodeIdx] = !isCollapsed
                                }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            // KEY Column with Indented Tree guidelines
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(weight = 2f),
                            ) {
                                if (nodeDepth > 1) {
                                    repeat(times = nodeDepth - 1) {
                                        Box(
                                            modifier = Modifier
                                                .padding(end = 6.dp)
                                                .width(width = 1.dp)
                                                .fillMaxHeight()
                                                .background(color = palette.outlineVariant.copy(alpha = 0.5f)),
                                        )
                                    }
                                }
                                if (isContainer) {
                                    Icon(
                                        imageVector = if (isCollapsed) Icons.Rounded.ArrowDropDown else Icons.Rounded.ArrowDropUp,
                                        contentDescription = null,
                                        tint = palette.onSurfaceVariant,
                                        modifier = Modifier.size(size = 16.dp),
                                    )
                                }
                                Text(
                                    text = keyText,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.success,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            // TYPE Column Badge
                            Box(
                                modifier = Modifier
                                    .weight(weight = 1f),
                                contentAlignment = Alignment.Center
                            ) {
                                CommonBadge(
                                    text = typeBadge,
                                    contentColor = typeFg,
                                    containerColor = typeBg,
                                    borderColor = palette.primary.copy(alpha = 0.25f),
                                    fontSize = 9.sp,
                                )
                            }

                            // VALUE Column
                            val rawVal = index.rawPrimitiveValue(index = nodeIdx)
                            val valueColor = when {
                                isContainer -> palette.onSurfaceVariant
                                nodeType == COMPACT_NODE_STRING -> palette.primary
                                else -> palette.warning
                            }
                            val displayValue = when {
                                nodeType == COMPACT_NODE_OBJECT -> "{ ${index.childCount(index = nodeIdx)} keys }"
                                nodeType == COMPACT_NODE_ARRAY -> "[ ${index.childCount(index = nodeIdx)} items ]"
                                nodeType == COMPACT_NODE_STRING -> "\"$rawVal\""
                                else -> rawVal
                            }
                            Text(
                                text = displayValue,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = if (isContainer) FontWeight.Normal else FontWeight.SemiBold,
                                color = valueColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(weight = 4f),
                                textAlign = TextAlign.Center
                            )
                        }
                        HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.3f))
                    }
                }
            }
        }
    }
}

@Preview(name = "CommonCompactJsonTableList — Light", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
private fun CommonCompactJsonTableListLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        val json = """
        {
          "appVersion": "5.0.23-android",
          "retryCount": 0,
          "isDebug": true,
          "channel": { "id": "376a7dabda827434", "name": "BD20008376" },
          "place": [ { "id": "latitude", "name": "23.8305781" } ]
        }
        """.trimIndent()
        val index = remember {
            CompactJsonTreeParser.parseSync(raw = json).index
        }
        Surface(color = palette.surface) {
            if (index != null) {
                CommonCompactJsonTableList(
                    index = index,
                    palette = palette,
                    modifier = Modifier.padding(all = 12.dp),
                )
            }
        }
    }
}

@Preview(name = "CommonCompactJsonTableList — Dark", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
private fun CommonCompactJsonTableListDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        val json = """
        {
          "appVersion": "5.0.23-android",
          "retryCount": 0,
          "isDebug": true,
          "channel": { "id": "376a7dabda827434", "name": "BD20008376" },
          "place": [ { "id": "latitude", "name": "23.8305781" } ]
        }
        """.trimIndent()
        val index = remember {
            CompactJsonTreeParser.parseSync(raw = json).index
        }
        Surface(color = palette.surface) {
            if (index != null) {
                CommonCompactJsonTableList(
                    index = index,
                    palette = palette,
                    modifier = Modifier.padding(all = 12.dp),
                )
            }
        }
    }
}
